package com.yolomedia.ui.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.yolomedia.R
import com.yolomedia.YoloMediaApp
import com.yolomedia.data.model.BottomBarStyle
import com.yolomedia.data.model.SortOrder
import com.yolomedia.data.model.ThemeMode
import com.yolomedia.databinding.FragmentSettingsBinding
import com.yolomedia.ui.theme.ThemeManager
import com.yolomedia.util.Haptics

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!
    private val prefs get() = YoloMediaApp.get().prefs

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        bindTheme(); bindBar(); bindSort(); bindToggles(); bindAccent()
    }

    private fun bindTheme() {
        binding.themeSegment.setItems(
            listOf(
                getString(R.string.settings_theme_system),
                getString(R.string.settings_theme_light),
                getString(R.string.settings_theme_dark)
            ),
            selected = prefs.themeMode.ordinal
        ) { idx, view ->
            Haptics.tap(view)
            val mode = ThemeMode.values()[idx]
            prefs.themeMode = mode
            ThemeManager.apply(mode)
        }
    }

    private fun bindBar() {
        binding.barSegment.setItems(
            listOf(
                getString(R.string.settings_bar_floating),
                getString(R.string.settings_bar_compact),
                getString(R.string.settings_bar_fixed)
            ),
            selected = prefs.bottomBarStyle.ordinal
        ) { idx, view ->
            Haptics.tap(view)
            prefs.bottomBarStyle = BottomBarStyle.values()[idx]
        }
    }

    private fun bindSort() {
        binding.sortSegment.setItems(
            listOf(
                getString(R.string.settings_sort_name),
                getString(R.string.settings_sort_date),
                getString(R.string.settings_sort_size)
            ),
            selected = prefs.sortOrder.ordinal
        ) { idx, view ->
            Haptics.tap(view)
            prefs.sortOrder = SortOrder.values()[idx]
        }
    }

    private fun bindToggles() {
        binding.toggleGrid.apply { setLabel(getString(R.string.settings_grid_toggle)); setChecked(prefs.useGrid) { prefs.useGrid = it } }
        binding.toggleAnimations.apply { setLabel(getString(R.string.settings_animations)); setChecked(prefs.animationsEnabled) { prefs.animationsEnabled = it } }
        binding.toggleHaptics.apply { setLabel(getString(R.string.settings_haptics)); setChecked(prefs.hapticsEnabled) { prefs.hapticsEnabled = it } }
        binding.toggleSounds.apply { setLabel(getString(R.string.settings_sounds)); setChecked(prefs.soundsEnabled) { prefs.soundsEnabled = it } }
    }

    private fun bindAccent() {
        val presets = intArrayOf(
            0xFF2F80ED.toInt(), 0xFF4AA3FF.toInt(), 0xFF7C5CFF.toInt(),
            0xFFFF5C8A.toInt(), 0xFF26D3B4.toInt(), 0xFFFFB020.toInt()
        )
        binding.accentRow.setColors(presets, prefs.accentColor) { color ->
            prefs.accentColor = color
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
