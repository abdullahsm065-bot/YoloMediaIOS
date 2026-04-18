package com.yolomedia.ui.gallery

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.bumptech.glide.Glide
import com.yolomedia.databinding.ActivityImageViewerBinding
import com.yolomedia.ui.widgets.ZoomableImageView

class ImageViewerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityImageViewerBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityImageViewerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        @Suppress("UNCHECKED_CAST")
        val uris = intent.getParcelableArrayListExtra<Uri>(EXTRA_URIS) ?: arrayListOf()
        val startIndex = intent.getIntExtra(EXTRA_INDEX, 0)

        binding.pager.adapter = Adapter(uris)
        binding.pager.setCurrentItem(startIndex, false)
        binding.btnBack.setOnClickListener { finish() }
    }

    private class Adapter(private val uris: List<Uri>) : RecyclerView.Adapter<Adapter.VH>() {
        class VH(val view: ZoomableImageView) : RecyclerView.ViewHolder(view)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val view = ZoomableImageView(parent.context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
            return VH(view)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            Glide.with(holder.view).load(uris[position]).into(holder.view)
        }

        override fun getItemCount() = uris.size
    }

    companion object {
        private const val EXTRA_URIS = "uris"
        private const val EXTRA_INDEX = "index"

        fun intent(context: Context, uris: List<Uri>, index: Int): Intent =
            Intent(context, ImageViewerActivity::class.java)
                .putParcelableArrayListExtra(EXTRA_URIS, ArrayList(uris))
                .putExtra(EXTRA_INDEX, index)
    }
}
