package com.yolomedia.data.model

import android.net.Uri
import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class VideoItem(
    val id: Long,
    val uri: Uri,
    val path: String,
    val name: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val folderPath: String,
    val folderName: String
) : Parcelable

@Parcelize
data class VideoFolder(
    val path: String,
    val name: String,
    val count: Int,
    val latestThumbUri: Uri?,
    val isReelFolder: Boolean
) : Parcelable

@Parcelize
data class ImageItem(
    val id: Long,
    val uri: Uri,
    val path: String,
    val name: String,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val folderPath: String,
    val folderName: String
) : Parcelable

@Parcelize
data class SafeFolder(
    val id: String,
    val name: String,
    val createdAtMs: Long,
    val isReelFolder: Boolean,
    val videoCount: Int,
    val imageCount: Int
) : Parcelable

@Parcelize
data class SafeMedia(
    val id: String,
    val folderId: String,
    val displayName: String,
    val filePath: String,
    val isVideo: Boolean,
    val sizeBytes: Long,
    val addedAtMs: Long
) : Parcelable

enum class SortOrder { NAME_ASC, DATE_DESC, SIZE_DESC }
enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class BottomBarStyle { FLOATING, COMPACT, FIXED }
