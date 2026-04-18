package com.yolomedia.ui.safe

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.yolomedia.data.model.SafeFolder
import com.yolomedia.databinding.ItemSafeFolderBinding
import com.yolomedia.util.Haptics

class SafeFolderAdapter(
    private val onClick: (SafeFolder) -> Unit,
    private val onLongClick: (SafeFolder) -> Unit
) : RecyclerView.Adapter<SafeFolderAdapter.VH>() {

    private val items = mutableListOf<SafeFolder>()

    fun submit(list: List<SafeFolder>) {
        val diff = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize() = items.size
            override fun getNewListSize() = list.size
            override fun areItemsTheSame(a: Int, b: Int) = items[a].id == list[b].id
            override fun areContentsTheSame(a: Int, b: Int) = items[a] == list[b]
        })
        items.clear(); items.addAll(list); diff.dispatchUpdatesTo(this)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = VH(
        ItemSafeFolderBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position])
    override fun getItemCount() = items.size

    inner class VH(val b: ItemSafeFolderBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(f: SafeFolder) {
            b.name.text = f.name
            b.counts.text = "${f.videoCount} videos · ${f.imageCount} photos"
            b.reelBadge.visibility = if (f.isReelFolder) View.VISIBLE else View.GONE
            b.root.setOnClickListener { Haptics.tap(it); onClick(f) }
            b.root.setOnLongClickListener { Haptics.tap(it); onLongClick(f); true }
        }
    }
}
