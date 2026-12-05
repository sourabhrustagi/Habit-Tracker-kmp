package com.example.habittracker

actual fun platformName(): String = "Java ${System.getProperty("java.version")}"

actual fun platformInfo(): PlatformInfo = PlatformInfo(osName = System.getProperty("os.name"))

actual fun isHighContrastEnabled(): Boolean = false
