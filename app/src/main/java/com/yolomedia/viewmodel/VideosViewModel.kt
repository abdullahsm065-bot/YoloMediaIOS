package com.yolomedia.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yolomedia.YoloMediaApp
import com.yolomedia.data.model.VideoFolder
import com.yolomedia.data.model.VideoItem
import com.yolomedia.data.repository.MediaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class VideosViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = MediaRepository(app)
    private val prefs = YoloMediaApp.get().prefs

    private val _folders = MutableStateFlow<List<VideoFolder>>(emptyList())
    val folders: StateFlow<List<VideoFolder>> = _folders

    private val _videos = MutableStateFlow<List<VideoItem>>(emptyList())
    val videos: StateFlow<List<VideoItem>> = _videos

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading

    fun loadFolders() = viewModelScope.launch {
        _loading.value = true
        _folders.value = repo.loadVideoFolders(prefs.reelFolders, prefs.sortOrder)
        _loading.value = false
    }

    fun loadVideos(path: String) = viewModelScope.launch {
        _loading.value = true
        _videos.value = repo.loadVideosInFolder(path, prefs.sortOrder)
        _loading.value = false
    }

    fun toggleReel(path: String) {
        prefs.toggleReelFolder(path)
        loadFolders()
    }

    fun reelFolders() = prefs.reelFolders
}
