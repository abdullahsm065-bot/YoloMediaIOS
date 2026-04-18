package com.yolomedia.ui.videos

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.yolomedia.R
import com.yolomedia.YoloMediaApp
import com.yolomedia.data.model.VideoFolder
import com.yolomedia.data.model.VideoItem
import com.yolomedia.databinding.FragmentVideosBinding
import com.yolomedia.ui.main.MainActivity
import com.yolomedia.ui.player.VideoPlayerActivity
import com.yolomedia.ui.reels.ReelsActivity
import com.yolomedia.util.Haptics
import com.yolomedia.util.PermissionUtils
import com.yolomedia.viewmodel.VideosViewModel
import kotlinx.coroutines.launch

class VideosFragment : Fragment() {

    private var _binding: FragmentVideosBinding? = null
    private val binding get() = _binding!!
    private val vm: VideosViewModel by viewModels()
    private val prefs get() = YoloMediaApp.get().prefs

    private var currentFolder: String? = null

    private val folderAdapter = VideoFolderAdapter(
        onClick = { openFolder(it) },
        onLongClick = { toggleReel(it) }
    )
    private val videoAdapter = VideoAdapter { playVideo(it) }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentVideosBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.title.text = getString(R.string.tab_videos)
        binding.recycler.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.recycler.adapter = folderAdapter

        binding.btnBack.setOnClickListener {
            Haptics.tap(it)
            if (currentFolder != null) {
                currentFolder = null
                binding.title.text = getString(R.string.tab_videos)
                binding.btnBack.visibility = View.GONE
                binding.recycler.layoutManager = GridLayoutManager(requireContext(), 2)
                binding.recycler.adapter = folderAdapter
                vm.loadFolders()
            }
        }
        binding.btnBack.visibility = View.GONE

        binding.emptyButton.setOnClickListener {
            (activity as? MainActivity)?.requestMediaPermissions()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.folders.collect { render(it) } }
                launch { vm.videos.collect { if (currentFolder != null) videoAdapter.submit(it) } }
                launch { vm.loading.collect { binding.loading.visibility = if (it) View.VISIBLE else View.GONE } }
            }
        }
        refresh()
    }

    fun onPermissionsChanged() = refresh()

    private fun refresh() {
        if (!PermissionUtils.hasMediaPermissions(requireContext())) {
            showEmpty(getString(R.string.empty_permission), showGrant = true)
            return
        }
        binding.emptyGroup.visibility = View.GONE
        val folder = currentFolder
        if (folder == null) vm.loadFolders() else vm.loadVideos(folder)
    }

    private fun render(list: List<VideoFolder>) {
        if (currentFolder != null) return
        if (list.isEmpty()) {
            showEmpty(getString(R.string.empty_no_videos), showGrant = false)
        } else {
            binding.emptyGroup.visibility = View.GONE
        }
        folderAdapter.submit(list)
    }

    private fun openFolder(folder: VideoFolder) {
        if (folder.isReelFolder) {
            startActivity(ReelsActivity.intent(requireContext(), folder.path))
            return
        }
        currentFolder = folder.path
        binding.title.text = folder.name
        binding.btnBack.visibility = View.VISIBLE
        binding.recycler.layoutManager = LinearLayoutManager(requireContext())
        binding.recycler.adapter = videoAdapter
        vm.loadVideos(folder.path)
    }

    private fun toggleReel(folder: VideoFolder) {
        vm.toggleReel(folder.path)
    }

    private fun playVideo(v: VideoItem) {
        prefs.pushRecent(v.path)
        startActivity(VideoPlayerActivity.intent(requireContext(), v))
    }

    private fun showEmpty(message: String, showGrant: Boolean) {
        binding.emptyGroup.visibility = View.VISIBLE
        binding.emptyText.text = message
        binding.emptyButton.visibility = if (showGrant) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
