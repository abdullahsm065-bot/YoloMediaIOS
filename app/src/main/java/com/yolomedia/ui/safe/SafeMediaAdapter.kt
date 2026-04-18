package com.yolomedia.ui.safe

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.yolomedia.data.model.SafeMedia
import com.yolomedia.databinding.ItemSafeMediaBinding
import java.io.File

class SafeMediaAdapter : RecyclerView.Adapter<SafeMediaAdapter.VH>() {
    private val items = mutableListOf<SafeMedia>()

    fun submit(list: List<SafeMedia>) {
        items.clear(); items.addAll(list); notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemSafeMediaBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        Glide.with(holder.b.thumb).load(File(item.filePath)).centerCrop().into(holder.b.thumb)
        holder.b.videoBadge.visibility = if (item.isVideo) View.VISIBLE else View.GONE
    }

    override fun getItemCount() = items.size

    class VH(val b: ItemSafeMediaBinding) : RecyclerView.ViewHolder(b.root)
}
