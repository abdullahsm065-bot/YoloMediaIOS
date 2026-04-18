package com.yolomedia.util

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import com.yolomedia.YoloMediaApp

object Haptics {
    fun tap(view: View) {
        if (!YoloMediaApp.get().prefs.hapticsEnabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
        } else {
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        }
    }

    fun select(view: View) {
        if (!YoloMediaApp.get().prefs.hapticsEnabled) return
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }
}
