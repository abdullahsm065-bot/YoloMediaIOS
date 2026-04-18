package com.yolomedia.ui.safe

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.yolomedia.R
import com.yolomedia.data.repository.SafeRepository
import com.yolomedia.databinding.ActivitySafeFolderBinding
import kotlinx.coroutines.launch

/**
 * Lists media inside a single Safe folder. Thumbnails are rendered from the
 * internal files directly (they're not indexed by MediaStore, since the Safe
 * sits behind a `.nomedia` marker).
 */
class SafeFolderDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySafeFolderBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySafeFolderBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val id = intent.getStringExtra(EXTRA_ID) ?: run { finish(); return }
        val name = intent.getStringExtra(EXTRA_NAME) ?: getString(R.string.safe_title)
        binding.title.text = name
        binding.btnBack.setOnClickListener { finish() }

        val adapter = SafeMediaAdapter()
        binding.recycler.layoutManager = GridLayoutManager(this, 3)
        binding.recycler.adapter = adapter

        lifecycleScope.launch {
            val list = SafeRepository(this@SafeFolderDetailActivity).listMedia(id)
            adapter.submit(list)
            binding.empty.visibility = if (list.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
        }
    }

    companion object {
        private const val EXTRA_ID = "id"
        private const val EXTRA_NAME = "name"

        fun start(context: Context, id: String, name: String) {
            context.startActivity(
                Intent(context, SafeFolderDetailActivity::class.java)
                    .putExtra(EXTRA_ID, id).putExtra(EXTRA_NAME, name)
            )
        }
    }
}
