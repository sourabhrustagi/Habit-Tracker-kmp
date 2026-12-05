package com.example.habittracker

import web.navigator.navigator

actual fun platformName(): String {
    val userAgent = navigator.userAgent
    val browserList = listOf("Chrome", "Firefox", "Safari", "Edge")
    val browser = userAgent.findAnyOf(browserList, ignoreCase = true)
        ?.let { (start) -> userAgent.substring(start).substringBefore(" ") }
        ?: "browser"
    return "Web $browser"
}

actual fun platformInfo(): PlatformInfo = PlatformInfo(osName = navigator.platform)

actual fun isHighContrastEnabled(): Boolean = false
