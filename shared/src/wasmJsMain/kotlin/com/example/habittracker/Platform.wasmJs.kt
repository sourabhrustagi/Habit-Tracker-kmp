package com.example.habittracker

actual fun platformName(): String = "Web with Kotlin/Wasm"

actual fun platformInfo(): PlatformInfo = PlatformInfo(osName = "WebAssembly")

actual fun isHighContrastEnabled(): Boolean = false
