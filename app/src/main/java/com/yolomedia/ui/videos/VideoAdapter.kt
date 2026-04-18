package com.yolomedia.ui.videos

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.yolomedia.data.model.VideoItem
import com.yolomedia.databinding.ItemVideoBinding
import com.yolomedia.util.FormatUtils
import com.yolomedia.util.Haptics

class VideoAdapter(
    private val onClick: (VideoItem) -> Unit
) : RecyclerView.Adapter<VideoAdapter.VH>() {

    private val items = mutableListOf<VideoItem>()

    fun submit(list: List<VideoItem>) {
        val diff = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize() = items.size
            override fun getNewListSize() = list.size
            override fun areItemsTheSame(a: Int, b: Int) = items[a].id == list[b].id
            override fun areContentsTheSame(a: Int, b: Int) = items[a] == list[b]
        })
        items.clear(); items.addAll(list); diff.dispatchUpdatesTo(this)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = VH(
        ItemVideoBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position])
    override fun getItemCount() = items.size

    inner class VH(val b: ItemVideoBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(v: VideoItem) {
            b.name.text = v.name
            b.duration.text = FormatUtils.duration(v.durationMs)
            b.size.text = FormatUtils.fileSize(v.sizeBytes)
            Glide.with(b.thumb).load(v.uri).centerCrop().into(b.thumb)
            b.root.setOnClickListener { Haptics.tap(it); onClick(v) }
        }
    }
}
