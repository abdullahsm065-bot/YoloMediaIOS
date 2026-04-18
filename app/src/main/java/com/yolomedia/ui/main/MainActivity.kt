package com.yolomedia.ui.main

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import com.yolomedia.R
import com.yolomedia.YoloMediaApp
import com.yolomedia.data.model.BottomBarStyle
import com.yolomedia.databinding.ActivityMainBinding
import com.yolomedia.ui.gallery.GalleryFragment
import com.yolomedia.ui.safe.SafeFragment
import com.yolomedia.ui.settings.SettingsFragment
import com.yolomedia.ui.videos.VideosFragment
import com.yolomedia.ui.widgets.GlassBottomNav
import com.yolomedia.util.Haptics

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val prefs get() = YoloMediaApp.get().prefs

    private val requestPermissions = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { bindCurrentFragment() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val sys = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.fragmentContainer.updatePadding(top = sys.top)
            binding.bottomNav.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                bottomMargin = sys.bottom + when (prefs.bottomBarStyle) {
                    BottomBarStyle.FLOATING -> (18 * resources.displayMetrics.density).toInt()
                    else -> 0
                }
            }
            insets
        }

        binding.bottomNav.setStyle(prefs.bottomBarStyle)
        binding.bottomNav.setAccent(prefs.accentColor)
        binding.bottomNav.setItems(
            listOf(
                GlassBottomNav.Item(R.drawable.ic_videos, getString(R.string.tab_videos)),
                GlassBottomNav.Item(R.drawable.ic_gallery, getString(R.string.tab_gallery)),
                GlassBottomNav.Item(R.drawable.ic_safe, getString(R.string.tab_safe)),
                GlassBottomNav.Item(R.drawable.ic_settings, getString(R.string.tab_settings))
            ),
            initialIndex = 0
        )
        binding.bottomNav.onSelected = { index ->
            show(index)
            Haptics.select(binding.bottomNav)
        }

        if (savedInstanceState == null) {
            show(0)
        }

        maybeRequestPermissions()
    }

    override fun onResume() {
        super.onResume()
        // Apply any settings changes made while the fragment was detached.
        binding.bottomNav.setStyle(prefs.bottomBarStyle)
        binding.bottomNav.setAccent(prefs.accentColor)
    }

    private fun show(index: Int) {
        val tag = "tab_$index"
        val existing = supportFragmentManager.findFragmentByTag(tag)
        val fragment: Fragment = existing ?: when (index) {
            0 -> VideosFragment()
            1 -> GalleryFragment()
            2 -> SafeFragment()
            else -> SettingsFragment()
        }
        supportFragmentManager.beginTransaction()
            .setCustomAnimations(R.anim.fade_in, R.anim.fade_out)
            .replace(R.id.fragment_container, fragment, tag)
            .commit()
    }

    private fun bindCurrentFragment() {
        val current = supportFragmentManager.findFragmentById(R.id.fragment_container)
        (current as? VideosFragment)?.onPermissionsChanged()
        (current as? GalleryFragment)?.onPermissionsChanged()
    }

    fun requestMediaPermissions() = maybeRequestPermissions()

    private fun maybeRequestPermissions() {
        val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        requestPermissions.launch(perms)
    }
}
