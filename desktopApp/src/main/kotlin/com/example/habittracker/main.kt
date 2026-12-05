package com.example.habittracker

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindow
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.habittracker.di.startDesktopKoin
import com.example.habittracker.ui.EditSession
import java.util.prefs.Preferences

fun main() {
    startDesktopKoin()
    application {
        val preferences = Preferences.userRoot().node("com.example.habittracker")
        val width = preferences.getDouble("width", 960.0)
        val height = preferences.getDouble("height", 720.0)
        val savedX = preferences.getDouble("x", Double.NaN)
        val savedY = preferences.getDouble("y", Double.NaN)
        val state = rememberWindowState(
            width = width.dp,
            height = height.dp,
            position = if (savedX.isNaN()) {
                WindowPosition.PlatformDefault
            } else {
                WindowPosition(savedX.dp, savedY.dp)
            },
        )
        var confirmClose by remember { mutableStateOf(false) }
        fun saveAndExit() {
            preferences.putDouble("width", state.size.width.value.toDouble())
            preferences.putDouble("height", state.size.height.value.toDouble())
            val position = state.position
            if (position is WindowPosition.Absolute) {
                preferences.putDouble("x", position.x.value.toDouble())
                preferences.putDouble("y", position.y.value.toDouble())
            }
            exitApplication()
        }
        Window(
            onCloseRequest = {
                if (EditSession.unsaved) confirmClose = true else saveAndExit()
            },
            state = state,
            title = "Habit Tracker",
        ) {
            App()
        }
        if (confirmClose) {
            DialogWindow(onCloseRequest = { confirmClose = false }, title = "Discard unsaved habit?") {
                Row {
                    Button(onClick = { confirmClose = false }) { Text("Keep editing") }
                    Button(onClick = {
                        EditSession.unsaved = false
                        saveAndExit()
                    }) { Text("Discard") }
                }
            }
        }
    }
}
