package com.yolomedia.ui.videos

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.yolomedia.data.model.VideoFolder
import com.yolomedia.databinding.ItemVideoFolderBinding
import com.yolomedia.util.Haptics

class VideoFolderAdapter(
    private val onClick: (VideoFolder) -> Unit,
    private val onLongClick: (VideoFolder) -> Unit
) : RecyclerView.Adapter<VideoFolderAdapter.VH>() {

    private val items = mutableListOf<VideoFolder>()

    fun submit(list: List<VideoFolder>) {
        val diff = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize() = items.size
            override fun getNewListSize() = list.size
            override fun areItemsTheSame(a: Int, b: Int) = items[a].path == list[b].path
            override fun areContentsTheSame(a: Int, b: Int) = items[a] == list[b]
        })
        items.clear(); items.addAll(list); diff.dispatchUpdatesTo(this)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = VH(
        ItemVideoFolderBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position])
    override fun getItemCount() = items.size

    inner class VH(val b: ItemVideoFolderBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(folder: VideoFolder) {
            b.name.text = folder.name
            b.count.text = "${folder.count} videos"
            b.reelBadge.visibility = if (folder.isReelFolder) android.view.View.VISIBLE else android.view.View.GONE
            Glide.with(b.thumb).load(folder.latestThumbUri).centerCrop().into(b.thumb)
            b.root.setOnClickListener { Haptics.tap(it); onClick(folder) }
            b.root.setOnLongClickListener { Haptics.tap(it); onLongClick(folder); true }
        }
    }
}
