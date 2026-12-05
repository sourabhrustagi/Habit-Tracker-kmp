package com.example.habittracker

import platform.UIKit.UIAccessibilityDarkerSystemColorsEnabled
import platform.UIKit.UIDevice

actual fun platformName(): String =
    UIDevice.currentDevice.systemName() + " " + UIDevice.currentDevice.systemVersion

actual fun platformInfo(): PlatformInfo = PlatformInfo(osName = UIDevice.currentDevice.systemName())

actual fun isHighContrastEnabled(): Boolean = UIAccessibilityDarkerSystemColorsEnabled()
