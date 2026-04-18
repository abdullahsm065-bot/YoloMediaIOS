package com.yolomedia.data.repository

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import com.yolomedia.data.model.ImageItem
import com.yolomedia.data.model.SortOrder
import com.yolomedia.data.model.VideoFolder
import com.yolomedia.data.model.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Reads videos and images from MediaStore and groups them by folder. */
class MediaRepository(private val context: Context) {

    suspend fun loadVideoFolders(
        reelFolderPaths: Set<String>,
        sort: SortOrder
    ): List<VideoFolder> = withContext(Dispatchers.IO) {
        val all = queryVideos()
        val grouped = all.groupBy { it.folderPath }
        grouped.map { (path, items) ->
            val sorted = items.sortedByDescending { it.dateAddedSec }
            VideoFolder(
                path = path,
                name = sorted.first().folderName,
                count = sorted.size,
                latestThumbUri = sorted.first().uri,
                isReelFolder = reelFolderPaths.contains(path)
            )
        }.sortFolders(sort)
    }

    suspend fun loadVideosInFolder(
        folderPath: String,
        sort: SortOrder
    ): List<VideoItem> = withContext(Dispatchers.IO) {
        queryVideos(folderPath).sorted(sort)
    }

    suspend fun loadAllReelVideos(
        reelFolderPaths: Set<String>,
        sort: SortOrder
    ): List<VideoItem> = withContext(Dispatchers.IO) {
        queryVideos()
            .filter { reelFolderPaths.contains(it.folderPath) }
            .sorted(sort)
    }

    suspend fun loadImages(sort: SortOrder): List<ImageItem> = withContext(Dispatchers.IO) {
        queryImages().sortedImages(sort)
    }

    // ------------------------------------------------------------------
    // Raw MediaStore queries

    private fun queryVideos(folderPath: String? = null): List<VideoItem> {
        val uri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DATA,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME
        )
        val out = ArrayList<VideoItem>()
        context.contentResolver.query(
            uri, projection, null, null,
            "${MediaStore.Video.Media.DATE_ADDED} DESC"
        )?.use { c ->
            val iId = c.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val iData = c.getColumnIndexOrThrow(MediaStore.Video.Media.DATA)
            val iName = c.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val iDur = c.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val iSize = c.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
            val iDate = c.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
            val iBucket = c.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            while (c.moveToNext()) {
                val data = c.getString(iData) ?: continue
                val parent = File(data).parentFile ?: continue
                if (folderPath != null && parent.absolutePath != folderPath) continue
                val id = c.getLong(iId)
                out += VideoItem(
                    id = id,
                    uri = ContentUris.withAppendedId(uri, id),
                    path = data,
                    name = c.getString(iName) ?: parent.name,
                    durationMs = c.getLong(iDur),
                    sizeBytes = c.getLong(iSize),
                    dateAddedSec = c.getLong(iDate),
                    folderPath = parent.absolutePath,
                    folderName = c.getString(iBucket) ?: parent.name
                )
            }
        }
        return out
    }

    private fun queryImages(): List<ImageItem> {
        val uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DATA,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME
        )
        val out = ArrayList<ImageItem>()
        context.contentResolver.query(
            uri, projection, null, null,
            "${MediaStore.Images.Media.DATE_ADDED} DESC"
        )?.use { c ->
            val iId = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val iData = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATA)
            val iName = c.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val iSize = c.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
            val iDate = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
            val iBucket = c.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
            while (c.moveToNext()) {
                val data = c.getString(iData) ?: continue
                val parent = File(data).parentFile ?: continue
                val id = c.getLong(iId)
                out += ImageItem(
                    id = id,
                    uri = ContentUris.withAppendedId(uri, id),
                    path = data,
                    name = c.getString(iName) ?: parent.name,
                    sizeBytes = c.getLong(iSize),
                    dateAddedSec = c.getLong(iDate),
                    folderPath = parent.absolutePath,
                    folderName = c.getString(iBucket) ?: parent.name
                )
            }
        }
        return out
    }

    private fun List<VideoItem>.sorted(sort: SortOrder): List<VideoItem> = when (sort) {
        SortOrder.NAME_ASC -> sortedBy { it.name.lowercase() }
        SortOrder.DATE_DESC -> sortedByDescending { it.dateAddedSec }
        SortOrder.SIZE_DESC -> sortedByDescending { it.sizeBytes }
    }

    @JvmName("sortedImages")
    private fun List<ImageItem>.sortedImages(sort: SortOrder): List<ImageItem> = when (sort) {
        SortOrder.NAME_ASC -> sortedBy { it.name.lowercase() }
        SortOrder.DATE_DESC -> sortedByDescending { it.dateAddedSec }
        SortOrder.SIZE_DESC -> sortedByDescending { it.sizeBytes }
    }

    private fun List<VideoFolder>.sortFolders(sort: SortOrder): List<VideoFolder> = when (sort) {
        SortOrder.NAME_ASC -> sortedBy { it.name.lowercase() }
        SortOrder.DATE_DESC -> sortedByDescending { it.count }
        SortOrder.SIZE_DESC -> sortedByDescending { it.count }
    }
}
