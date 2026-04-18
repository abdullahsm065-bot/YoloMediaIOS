package com.yolomedia.ui.gallery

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
import com.yolomedia.R
import com.yolomedia.YoloMediaApp
import com.yolomedia.databinding.FragmentGalleryBinding
import com.yolomedia.ui.main.MainActivity
import com.yolomedia.util.PermissionUtils
import com.yolomedia.viewmodel.GalleryViewModel
import kotlinx.coroutines.launch

class GalleryFragment : Fragment() {

    private var _binding: FragmentGalleryBinding? = null
    private val binding get() = _binding!!
    private val vm: GalleryViewModel by viewModels()
    private val prefs get() = YoloMediaApp.get().prefs

    private lateinit var adapter: ImageAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentGalleryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.title.text = getString(R.string.tab_gallery)
        adapter = ImageAdapter { position, image ->
            val uris = vm.images.value.map { it.uri }
            startActivity(ImageViewerActivity.intent(requireContext(), uris, position))
        }
        binding.recycler.layoutManager = GridLayoutManager(requireContext(), if (prefs.useGrid) 3 else 1)
        binding.recycler.adapter = adapter

        binding.emptyButton.setOnClickListener {
            (activity as? MainActivity)?.requestMediaPermissions()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.images.collect {
                    adapter.submit(it)
                    binding.emptyGroup.visibility =
                        if (it.isEmpty() && PermissionUtils.hasMediaPermissions(requireContext())) View.VISIBLE else View.GONE
                } }
                launch { vm.loading.collect {
                    binding.loading.visibility = if (it) View.VISIBLE else View.GONE
                } }
            }
        }
        refresh()
    }

    fun onPermissionsChanged() = refresh()

    private fun refresh() {
        if (!PermissionUtils.hasMediaPermissions(requireContext())) {
            binding.emptyGroup.visibility = View.VISIBLE
            binding.emptyText.text = getString(R.string.empty_permission)
            binding.emptyButton.visibility = View.VISIBLE
            return
        }
        binding.emptyText.text = getString(R.string.empty_no_images)
        binding.emptyButton.visibility = View.GONE
        vm.load()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
