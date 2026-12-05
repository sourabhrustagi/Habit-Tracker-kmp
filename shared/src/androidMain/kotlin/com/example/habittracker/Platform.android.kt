package com.example.habittracker

import android.os.Build
import android.provider.Settings

actual fun platformName(): String = "Android ${Build.VERSION.SDK_INT}"

actual fun platformInfo(): PlatformInfo = PlatformInfo(osName = "Android")

actual fun isHighContrastEnabled(): Boolean {
    val activity = AndroidEntry.activity ?: return false
    return Settings.Secure.getInt(activity.contentResolver, "high_text_contrast_enabled", 0) == 1
}
