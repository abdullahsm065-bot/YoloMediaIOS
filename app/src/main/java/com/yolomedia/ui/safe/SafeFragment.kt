package com.yolomedia.ui.safe

import android.app.AlertDialog
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import com.yolomedia.R
import com.yolomedia.YoloMediaApp
import com.yolomedia.data.model.SafeFolder
import com.yolomedia.databinding.FragmentSafeBinding
import com.yolomedia.ui.reels.ReelsActivity
import com.yolomedia.util.Haptics
import com.yolomedia.viewmodel.SafeViewModel
import kotlinx.coroutines.launch

class SafeFragment : Fragment() {

    private var _binding: FragmentSafeBinding? = null
    private val binding get() = _binding!!
    private val vm: SafeViewModel by viewModels()
    private val prefs get() = YoloMediaApp.get().prefs

    private lateinit var adapter: SafeFolderAdapter
    private var currentFolderId: String? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSafeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.title.text = getString(R.string.safe_title)
        adapter = SafeFolderAdapter(
            onClick = { openFolder(it) },
            onLongClick = { toggleReel(it) }
        )
        binding.recycler.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.recycler.adapter = adapter

        binding.btnUnlock.setOnClickListener { attemptUnlock() }
        binding.btnAdd.setOnClickListener { addFolderDialog() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.unlocked.collect { onUnlockChanged(it) } }
                launch { vm.folders.collect { adapter.submit(it); updateEmptyState(it.isEmpty()) } }
            }
        }
    }

    private fun onUnlockChanged(unlocked: Boolean) {
        binding.lockedGroup.visibility = if (unlocked) View.GONE else View.VISIBLE
        binding.unlockedGroup.visibility = if (unlocked) View.VISIBLE else View.GONE
        if (unlocked) vm.loadFolders()
    }

    private fun updateEmptyState(empty: Boolean) {
        binding.emptyText.visibility = if (empty) View.VISIBLE else View.GONE
    }

    private fun attemptUnlock() {
        Haptics.tap(binding.btnUnlock)
        if (!prefs.hasPin()) { createPinDialog() ; return }
        // Try biometric first if available
        val bm = BiometricManager.from(requireContext())
        val canBio = bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
            BiometricManager.BIOMETRIC_SUCCESS && prefs.biometricEnabled
        if (canBio) promptBiometric() else promptPinEntry()
    }

    private fun promptBiometric() {
        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(requireContext()),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    vm.markUnlocked()
                }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    promptPinEntry()
                }
            }
        )
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.safe_title))
                .setSubtitle(getString(R.string.safe_use_biometric))
                .setNegativeButtonText(getString(android.R.string.cancel))
                .build()
        )
    }

    private fun promptPinEntry() {
        val input = EditText(requireContext()).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.safe_enter_pin)
            .setView(input)
            .setPositiveButton(R.string.safe_unlock) { _, _ ->
                if (prefs.verifyPin(input.text.toString())) vm.markUnlocked()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun createPinDialog() {
        val input1 = EditText(requireContext()).apply { inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD; hint = "Enter new PIN" }
        val input2 = EditText(requireContext()).apply { inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD; hint = "Confirm PIN" }
        val container = android.widget.LinearLayout(requireContext()).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            val p = (20 * resources.displayMetrics.density).toInt()
            setPadding(p, p / 2, p, p / 2)
            addView(input1); addView(input2)
        }
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.safe_set_pin)
            .setView(container)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val a = input1.text.toString(); val b = input2.text.toString()
                if (a.length >= 4 && a == b) {
                    prefs.setPin(a)
                    prefs.biometricEnabled = BiometricManager.from(requireContext())
                        .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
                        BiometricManager.BIOMETRIC_SUCCESS
                    vm.markUnlocked()
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun addFolderDialog() {
        val input = EditText(requireContext()).apply { hint = getString(R.string.safe_folder_name_hint) }
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.safe_new_folder)
            .setView(input)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val name = input.text.toString().trim().ifEmpty { "Folder" }
                vm.createFolder(name)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun openFolder(folder: SafeFolder) {
        if (folder.isReelFolder) {
            startActivity(ReelsActivity.intentForSafe(requireContext(), folder.id))
            return
        }
        currentFolderId = folder.id
        SafeFolderDetailActivity.start(requireContext(), folder.id, folder.name)
    }

    private fun toggleReel(folder: SafeFolder) = vm.toggleReel(folder.id)

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
