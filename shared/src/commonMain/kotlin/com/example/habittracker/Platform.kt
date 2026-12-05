package com.example.habittracker

data class PlatformInfo(val osName: String)

expect fun platformName(): String

expect fun platformInfo(): PlatformInfo

expect fun isHighContrastEnabled(): Boolean
