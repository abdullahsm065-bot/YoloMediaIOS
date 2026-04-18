package com.yolomedia.ui.reels

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.PopupMenu
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.yolomedia.R
import com.yolomedia.data.model.VideoItem
import com.yolomedia.databinding.ItemReelBinding
import com.yolomedia.util.Haptics

/**
 * ViewHolder-based adapter that manages VideoView lifecycle per page.
 * - `onActivePage` starts playback on the visible holder and pauses all others.
 * - `submit` uses notifyDataSetChanged (RecyclerView in a vertical pager rarely
 *   benefits from DiffUtil here — feed changes are infrequent).
 */
class ReelPagerAdapter(
    private val onItemAction: (Action, VideoItem) -> Unit,
    private val getItem: (Int) -> VideoItem?
) : RecyclerView.Adapter<ReelPagerAdapter.Holder>() {

    enum class Action { DELETE, SHARE, DETAILS, UNTAG }

    private val items = mutableListOf<VideoItem>()
    private val liveHolders = mutableSetOf<Holder>()
    private var activePosition = -1

    fun submit(list: List<VideoItem>) {
        items.clear(); items.addAll(list)
        notifyDataSetChanged()
    }

    fun onActivePage(position: Int) {
        activePosition = position
        liveHolders.forEach { holder ->
            if (holder.bindingAdapterPosition == position) holder.play() else holder.pauseAndRewind()
        }
    }

    fun pauseAll() = liveHolders.forEach { it.pauseAndRewind() }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(ItemReelBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val item = items[position]
        holder.bind(item)
        liveHolders += holder
        if (position == activePosition) holder.play()
    }

    override fun onViewDetachedFromWindow(holder: Holder) {
        super.onViewDetachedFromWindow(holder)
        holder.pauseAndRewind()
    }

    override fun onViewRecycled(holder: Holder) {
        super.onViewRecycled(holder)
        liveHolders -= holder
    }

    override fun getItemCount() = items.size

    inner class Holder(val b: ItemReelBinding) : RecyclerView.ViewHolder(b.root) {

        fun bind(item: VideoItem) {
            b.caption.text = item.name
            Glide.with(b.placeholder).load(item.uri).centerCrop().into(b.placeholder)
            b.videoView.setVideoURI(item.uri)
            b.videoView.setOnPreparedListener { mp ->
                mp.isLooping = true
                if (bindingAdapterPosition == activePosition) {
                    b.videoView.start()
                    b.placeholder.animate().alpha(0f).setDuration(200).start()
                }
            }
            b.root.setOnClickListener { togglePlay() }
            b.btnMore.setOnClickListener { v ->
                Haptics.tap(v)
                val popup = PopupMenu(v.context, v)
                popup.menu.add(0, 1, 0, v.context.getString(R.string.action_delete))
                popup.menu.add(0, 2, 1, v.context.getString(R.string.action_details))
                popup.menu.add(0, 3, 2, v.context.getString(R.string.action_share))
                popup.menu.add(0, 4, 3, v.context.getString(R.string.action_remove_from_reels))
                popup.setOnMenuItemClickListener { mi ->
                    val action = when (mi.itemId) {
                        1 -> Action.DELETE
                        2 -> Action.DETAILS
                        3 -> Action.SHARE
                        4 -> Action.UNTAG
                        else -> null
                    }
                    if (action != null) onItemAction(action, item)
                    true
                }
                popup.show()
            }
        }

        fun play() {
            if (b.videoView.duration >= 0 && !b.videoView.isPlaying) b.videoView.start()
            b.placeholder.animate().alpha(0f).setDuration(200).start()
        }

        fun pauseAndRewind() {
            if (b.videoView.isPlaying) b.videoView.pause()
            runCatching { b.videoView.seekTo(0) }
            b.placeholder.alpha = 1f
        }

        private fun togglePlay() {
            if (b.videoView.isPlaying) b.videoView.pause() else b.videoView.start()
        }
    }
}
