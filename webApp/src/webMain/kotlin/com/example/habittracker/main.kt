package com.example.habittracker

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.example.habittracker.di.startWebKoin

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    startWebKoin()
    ComposeViewport {
        App()
    }
}
