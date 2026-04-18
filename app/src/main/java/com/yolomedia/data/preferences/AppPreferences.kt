package com.yolomedia.data.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.yolomedia.data.model.BottomBarStyle
import com.yolomedia.data.model.SortOrder
import com.yolomedia.data.model.ThemeMode
import java.security.MessageDigest

/**
 * Persistent app settings. PIN hash and biometric flags are stored in an
 * [EncryptedSharedPreferences] instance; everything else uses a plain
 * SharedPreferences file for speed.
 */
class AppPreferences(context: Context) {

    private val plain: SharedPreferences =
        context.getSharedPreferences(FILE_PLAIN, Context.MODE_PRIVATE)

    private val secure: SharedPreferences = runCatching {
        val key = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            FILE_SECURE,
            key,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }.getOrElse { context.getSharedPreferences(FILE_SECURE, Context.MODE_PRIVATE) }

    var themeMode: ThemeMode
        get() = ThemeMode.valueOf(plain.getString(K_THEME, ThemeMode.SYSTEM.name)!!)
        set(value) = plain.edit { putString(K_THEME, value.name) }

    var accentColor: Int
        get() = plain.getInt(K_ACCENT, 0xFF2F80ED.toInt())
        set(value) = plain.edit { putInt(K_ACCENT, value) }

    var useGrid: Boolean
        get() = plain.getBoolean(K_USE_GRID, true)
        set(value) = plain.edit { putBoolean(K_USE_GRID, value) }

    var animationsEnabled: Boolean
        get() = plain.getBoolean(K_ANIMATIONS, true)
        set(value) = plain.edit { putBoolean(K_ANIMATIONS, value) }

    var hapticsEnabled: Boolean
        get() = plain.getBoolean(K_HAPTICS, true)
        set(value) = plain.edit { putBoolean(K_HAPTICS, value) }

    var soundsEnabled: Boolean
        get() = plain.getBoolean(K_SOUNDS, false)
        set(value) = plain.edit { putBoolean(K_SOUNDS, value) }

    var bottomBarStyle: BottomBarStyle
        get() = BottomBarStyle.valueOf(plain.getString(K_BAR_STYLE, BottomBarStyle.FLOATING.name)!!)
        set(value) = plain.edit { putString(K_BAR_STYLE, value.name) }

    var sortOrder: SortOrder
        get() = SortOrder.valueOf(plain.getString(K_SORT, SortOrder.DATE_DESC.name)!!)
        set(value) = plain.edit { putString(K_SORT, value.name) }

    /** Folders (by absolute path) the user has tagged as Reel folders. */
    var reelFolders: Set<String>
        get() = plain.getStringSet(K_REELS, emptySet()) ?: emptySet()
        set(value) = plain.edit { putStringSet(K_REELS, value) }

    fun toggleReelFolder(path: String) {
        val set = reelFolders.toMutableSet()
        if (!set.add(path)) set.remove(path)
        reelFolders = set
    }

    /** Safe folder IDs tagged as reel folders. */
    var safeReelFolders: Set<String>
        get() = plain.getStringSet(K_SAFE_REELS, emptySet()) ?: emptySet()
        set(value) = plain.edit { putStringSet(K_SAFE_REELS, value) }

    fun toggleSafeReelFolder(id: String) {
        val set = safeReelFolders.toMutableSet()
        if (!set.add(id)) set.remove(id)
        safeReelFolders = set
    }

    /** Recently viewed video paths (most-recent first, max 20). */
    var recentVideos: List<String>
        get() = plain.getString(K_RECENT, "")?.split('\u0001')?.filter { it.isNotEmpty() } ?: emptyList()
        set(value) = plain.edit { putString(K_RECENT, value.take(20).joinToString("\u0001")) }

    fun pushRecent(path: String) {
        recentVideos = (listOf(path) + recentVideos.filter { it != path }).take(20)
    }

    // --- Safe auth ---
    var pinHash: String?
        get() = secure.getString(K_PIN_HASH, null)
        set(value) = secure.edit { putString(K_PIN_HASH, value) }

    var biometricEnabled: Boolean
        get() = secure.getBoolean(K_BIO, false)
        set(value) = secure.edit { putBoolean(K_BIO, value) }

    fun hasPin(): Boolean = !pinHash.isNullOrEmpty()

    fun setPin(pin: String) {
        pinHash = sha256(pin)
    }

    fun verifyPin(pin: String): Boolean = pinHash == sha256(pin)

    private fun sha256(s: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(s.toByteArray())
            .joinToString("") { "%02x".format(it) }

    companion object {
        private const val FILE_PLAIN = "yolo_prefs"
        private const val FILE_SECURE = "yolo_secure"

        private const val K_THEME = "theme"
        private const val K_ACCENT = "accent"
        private const val K_USE_GRID = "use_grid"
        private const val K_ANIMATIONS = "animations"
        private const val K_HAPTICS = "haptics"
        private const val K_SOUNDS = "sounds"
        private const val K_BAR_STYLE = "bar_style"
        private const val K_SORT = "sort"
        private const val K_REELS = "reel_folders"
        private const val K_SAFE_REELS = "safe_reel_folders"
        private const val K_RECENT = "recent_videos"
        private const val K_PIN_HASH = "pin_hash"
        private const val K_BIO = "biometric"
    }
}
