package com.yolomedia.data.repository

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.yolomedia.data.model.SafeFolder
import com.yolomedia.data.model.SafeMedia
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * File-based Safe vault. All media is moved into the app's internal storage
 * under `files/safe/<folderId>/` and hidden via a `.nomedia` marker so the
 * system gallery never indexes it.
 *
 * Metadata (folder names, reel flags, original filenames) is kept in a plain
 * JSON sidecar at `files/safe/index.json`.
 */
class SafeRepository(private val context: Context) {

    private val rootDir: File = File(context.filesDir, "safe").apply {
        if (!exists()) mkdirs()
        // Hide Safe content from any media scanner that walks the filesystem.
        File(this, ".nomedia").createNewFile()
    }
    private val indexFile = File(rootDir, "index.json")

    suspend fun listFolders(reelIds: Set<String>): List<SafeFolder> =
        withContext(Dispatchers.IO) {
            val index = readIndex()
            index.folders.map { f ->
                val dir = File(rootDir, f.id)
                var videos = 0
                var images = 0
                dir.listFiles()?.forEach {
                    val meta = f.items[it.name] ?: return@forEach
                    if (meta.video) videos++ else images++
                }
                SafeFolder(
                    id = f.id,
                    name = f.name,
                    createdAtMs = f.createdAtMs,
                    isReelFolder = reelIds.contains(f.id),
                    videoCount = videos,
                    imageCount = images
                )
            }.sortedByDescending { it.createdAtMs }
        }

    suspend fun createFolder(name: String): SafeFolder = withContext(Dispatchers.IO) {
        val index = readIndex()
        val folder = IndexFolder(
            id = UUID.randomUUID().toString(),
            name = name,
            createdAtMs = System.currentTimeMillis(),
            items = HashMap()
        )
        File(rootDir, folder.id).mkdirs()
        index.folders += folder
        writeIndex(index)
        SafeFolder(folder.id, folder.name, folder.createdAtMs, false, 0, 0)
    }

    suspend fun deleteFolder(id: String) = withContext(Dispatchers.IO) {
        val index = readIndex()
        index.folders.removeAll { it.id == id }
        File(rootDir, id).deleteRecursively()
        writeIndex(index)
    }

    suspend fun listMedia(folderId: String): List<SafeMedia> = withContext(Dispatchers.IO) {
        val index = readIndex()
        val folder = index.folders.firstOrNull { it.id == folderId } ?: return@withContext emptyList()
        val dir = File(rootDir, folderId)
        (dir.listFiles() ?: emptyArray()).mapNotNull { file ->
            val meta = folder.items[file.name] ?: return@mapNotNull null
            SafeMedia(
                id = file.name,
                folderId = folderId,
                displayName = meta.originalName,
                filePath = file.absolutePath,
                isVideo = meta.video,
                sizeBytes = file.length(),
                addedAtMs = meta.addedAtMs
            )
        }.sortedByDescending { it.addedAtMs }
    }

    /**
     * Moves the given source file into [folderId]. The original file is
     * deleted if writable (scoped-storage access permitting). Returns the
     * internal path inside the vault.
     */
    suspend fun importFile(
        folderId: String,
        sourceFile: File,
        isVideo: Boolean
    ): SafeMedia = withContext(Dispatchers.IO) {
        val index = readIndex()
        val folder = index.folders.first { it.id == folderId }
        val dir = File(rootDir, folderId).apply { mkdirs() }
        val internalName = UUID.randomUUID().toString() + if (isVideo) ".v" else ".p"
        val dest = File(dir, internalName)
        sourceFile.copyTo(dest, overwrite = true)
        runCatching { sourceFile.delete() }

        folder.items[internalName] = IndexItem(
            originalName = sourceFile.name,
            video = isVideo,
            addedAtMs = System.currentTimeMillis()
        )
        writeIndex(index)

        SafeMedia(
            id = internalName,
            folderId = folderId,
            displayName = sourceFile.name,
            filePath = dest.absolutePath,
            isVideo = isVideo,
            sizeBytes = dest.length(),
            addedAtMs = folder.items[internalName]!!.addedAtMs
        )
    }

    suspend fun deleteMedia(folderId: String, id: String) = withContext(Dispatchers.IO) {
        val index = readIndex()
        val folder = index.folders.firstOrNull { it.id == folderId } ?: return@withContext
        File(rootDir, "$folderId/$id").delete()
        folder.items.remove(id)
        writeIndex(index)
    }

    /** Returns a content:// URI for the given Safe file — used only when the
     *  vault is unlocked. External apps get read-only access via FileProvider. */
    fun uriFor(file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    // --- Index persistence ------------------------------------------------

    private class IndexRoot(val folders: MutableList<IndexFolder> = mutableListOf())
    private class IndexFolder(
        val id: String,
        var name: String,
        val createdAtMs: Long,
        val items: HashMap<String, IndexItem>
    )
    private class IndexItem(
        val originalName: String,
        val video: Boolean,
        val addedAtMs: Long
    )

    private fun readIndex(): IndexRoot {
        if (!indexFile.exists()) return IndexRoot()
        return runCatching {
            val json = JSONObject(indexFile.readText())
            val folders = json.optJSONArray("folders") ?: JSONArray()
            val list = mutableListOf<IndexFolder>()
            for (i in 0 until folders.length()) {
                val fj = folders.getJSONObject(i)
                val items = HashMap<String, IndexItem>()
                val itemsJ = fj.optJSONObject("items")
                itemsJ?.keys()?.forEach { key ->
                    val ij = itemsJ.getJSONObject(key)
                    items[key] = IndexItem(
                        originalName = ij.optString("n"),
                        video = ij.optBoolean("v"),
                        addedAtMs = ij.optLong("t")
                    )
                }
                list += IndexFolder(
                    id = fj.getString("id"),
                    name = fj.getString("name"),
                    createdAtMs = fj.optLong("t"),
                    items = items
                )
            }
            IndexRoot(list)
        }.getOrElse { IndexRoot() }
    }

    private fun writeIndex(index: IndexRoot) {
        val root = JSONObject()
        val folders = JSONArray()
        index.folders.forEach { f ->
            val fj = JSONObject()
            fj.put("id", f.id)
            fj.put("name", f.name)
            fj.put("t", f.createdAtMs)
            val items = JSONObject()
            f.items.forEach { (k, v) ->
                val ij = JSONObject()
                ij.put("n", v.originalName)
                ij.put("v", v.video)
                ij.put("t", v.addedAtMs)
                items.put(k, ij)
            }
            fj.put("items", items)
            folders.put(fj)
        }
        root.put("folders", folders)
        indexFile.writeText(root.toString())
    }
}
