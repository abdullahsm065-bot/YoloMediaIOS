package com.yolomedia.ui.gallery

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.yolomedia.data.model.ImageItem
import com.yolomedia.databinding.ItemImageBinding
import com.yolomedia.util.Haptics

class ImageAdapter(
    private val onClick: (position: Int, ImageItem) -> Unit
) : RecyclerView.Adapter<ImageAdapter.VH>() {

    private val items = mutableListOf<ImageItem>()

    fun submit(list: List<ImageItem>) {
        val diff = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize() = items.size
            override fun getNewListSize() = list.size
            override fun areItemsTheSame(a: Int, b: Int) = items[a].id == list[b].id
            override fun areContentsTheSame(a: Int, b: Int) = items[a] == list[b]
        })
        items.clear(); items.addAll(list); diff.dispatchUpdatesTo(this)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = VH(
        ItemImageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        Glide.with(holder.b.image).load(item.uri).centerCrop().into(holder.b.image)
        holder.b.root.setOnClickListener {
            Haptics.tap(it); onClick(holder.bindingAdapterPosition, item)
        }
    }

    override fun getItemCount() = items.size

    class VH(val b: ItemImageBinding) : RecyclerView.ViewHolder(b.root)
}
