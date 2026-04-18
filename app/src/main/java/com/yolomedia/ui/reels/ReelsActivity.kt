package com.yolomedia.ui.reels

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.viewpager2.widget.ViewPager2
import com.yolomedia.data.model.VideoItem
import com.yolomedia.data.repository.MediaRepository
import com.yolomedia.databinding.ActivityReelsBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Vertical reel feed. Uses [ViewPager2] in VERTICAL orientation; the adapter
 * keeps off-screen pages minimal (setOffscreenPageLimit = 1) so only the
 * current + next/previous players are active. Each page is a VideoView with
 * auto-play on attach and auto-pause when scrolled away.
 */
class ReelsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReelsBinding
    private lateinit var adapter: ReelPagerAdapter
    private val videos = mutableListOf<VideoItem>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReelsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val folderPath = intent.getStringExtra(EXTRA_FOLDER_PATH)
        val safePath = intent.getStringExtra(EXTRA_SAFE_PATH)

        adapter = ReelPagerAdapter(
            onItemAction = ::handleAction,
            getItem = { idx -> videos.getOrNull(idx) }
        )
        binding.pager.orientation = ViewPager2.ORIENTATION_VERTICAL
        binding.pager.adapter = adapter
        binding.pager.offscreenPageLimit = 1

        binding.pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                adapter.onActivePage(position)
            }
        })

        binding.btnBack.setOnClickListener { finish() }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                val list = withContext(Dispatchers.IO) {
                    when {
                        !folderPath.isNullOrEmpty() -> MediaRepository(this@ReelsActivity)
                            .loadVideosInFolder(folderPath, com.yolomedia.data.model.SortOrder.DATE_DESC)
                        !safePath.isNullOrEmpty() -> loadSafeAsReels(safePath)
                        else -> emptyList()
                    }
                }
                videos.clear(); videos.addAll(list)
                adapter.submit(list)
                if (list.isEmpty()) {
                    binding.empty.visibility = View.VISIBLE
                } else {
                    binding.empty.visibility = View.GONE
                    binding.pager.postDelayed({ adapter.onActivePage(0) }, 50)
                }
            }
        }
    }

    private fun loadSafeAsReels(folderId: String): List<VideoItem> {
        val repo = com.yolomedia.data.repository.SafeRepository(this)
        // Build VideoItem from Safe files for reuse of the same pager/adapter.
        return runCatching {
            val list = kotlinx.coroutines.runBlocking { repo.listMedia(folderId) }
            list.filter { it.isVideo }.map { sm ->
                VideoItem(
                    id = sm.id.hashCode().toLong(),
                    uri = Uri.fromFile(java.io.File(sm.filePath)),
                    path = sm.filePath,
                    name = sm.displayName,
                    durationMs = 0L,
                    sizeBytes = sm.sizeBytes,
                    dateAddedSec = sm.addedAtMs / 1000,
                    folderPath = folderId,
                    folderName = folderId
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun handleAction(action: ReelPagerAdapter.Action, item: VideoItem) {
        when (action) {
            ReelPagerAdapter.Action.DELETE -> {
                // MediaStore deletion requires extra permission flows; we stub it.
                videos.removeAll { it.uri == item.uri }
                adapter.submit(videos)
            }
            ReelPagerAdapter.Action.SHARE -> {
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "video/*"
                    putExtra(Intent.EXTRA_STREAM, item.uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(Intent.createChooser(share, null))
            }
            ReelPagerAdapter.Action.DETAILS -> {
                android.app.AlertDialog.Builder(this)
                    .setTitle(item.name)
                    .setMessage("Path: ${item.path}\nSize: ${com.yolomedia.util.FormatUtils.fileSize(item.sizeBytes)}")
                    .setPositiveButton(android.R.string.ok, null)
                    .show()
            }
            ReelPagerAdapter.Action.UNTAG -> {
                com.yolomedia.YoloMediaApp.get().prefs.toggleReelFolder(item.folderPath)
                finish()
            }
        }
    }

    override fun onPause() {
        super.onPause()
        adapter.pauseAll()
    }

    override fun onResume() {
        super.onResume()
        adapter.onActivePage(binding.pager.currentItem)
    }

    companion object {
        private const val EXTRA_FOLDER_PATH = "folder_path"
        private const val EXTRA_SAFE_PATH = "safe_path"

        fun intent(context: Context, folderPath: String) =
            Intent(context, ReelsActivity::class.java).putExtra(EXTRA_FOLDER_PATH, folderPath)

        fun intentForSafe(context: Context, folderId: String) =
            Intent(context, ReelsActivity::class.java).putExtra(EXTRA_SAFE_PATH, folderId)
    }
}
