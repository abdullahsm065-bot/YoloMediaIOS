package com.yolomedia.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yolomedia.YoloMediaApp
import com.yolomedia.data.model.SafeFolder
import com.yolomedia.data.model.SafeMedia
import com.yolomedia.data.repository.SafeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class SafeViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = SafeRepository(app)
    private val prefs = YoloMediaApp.get().prefs

    private val _folders = MutableStateFlow<List<SafeFolder>>(emptyList())
    val folders: StateFlow<List<SafeFolder>> = _folders

    private val _media = MutableStateFlow<List<SafeMedia>>(emptyList())
    val media: StateFlow<List<SafeMedia>> = _media

    private val _unlocked = MutableStateFlow(false)
    val unlocked: StateFlow<Boolean> = _unlocked

    fun lock() { _unlocked.value = false }
    fun markUnlocked() { _unlocked.value = true }

    fun loadFolders() = viewModelScope.launch {
        _folders.value = repo.listFolders(prefs.safeReelFolders)
    }

    fun loadMedia(folderId: String) = viewModelScope.launch {
        _media.value = repo.listMedia(folderId)
    }

    fun createFolder(name: String) = viewModelScope.launch {
        repo.createFolder(name)
        _folders.value = repo.listFolders(prefs.safeReelFolders)
    }

    fun toggleReel(id: String) {
        prefs.toggleSafeReelFolder(id)
        loadFolders()
    }

    fun deleteFolder(id: String) = viewModelScope.launch {
        repo.deleteFolder(id)
        _folders.value = repo.listFolders(prefs.safeReelFolders)
    }
}
