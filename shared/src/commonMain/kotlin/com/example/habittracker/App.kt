package com.example.habittracker

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.habittracker.data.HabitSdk
import com.example.habittracker.ui.HabitListState
import com.example.habittracker.ui.HabitScreen
import com.example.habittracker.ui.HabitViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.mp.KoinPlatform

@Composable
@Preview
fun App(onUnsavedChange: (Boolean) -> Unit = {}) {
    if (KoinPlatform.getKoinOrNull() == null) {
        PreviewApp()
        return
    }
    val viewModel = koinViewModel<HabitViewModel>()
    val sdk = remember { KoinPlatform.getKoin().get<HabitSdk>() }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refresh()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    var language by rememberSaveable { mutableStateOf("en") }
    var dark by rememberSaveable { mutableStateOf(false) }
    val keyBytes = remember { sdk.keyStore.getOrCreateKey().size }
    val state by viewModel.state.collectAsStateWithLifecycle()
    CompositionLocalProvider(LocalAppLocale provides language) {
        HabitScreen(
            state = state.habits,
            language = language,
            dark = dark,
            offline = state.offline,
            platformLine = platformName(),
            osName = platformInfo().osName,
            engineName = sdk.engineName,
            keyBytes = keyBytes,
            onLanguage = { language = it },
            onDark = { dark = it },
            onOffline = viewModel::setOffline,
            onRetry = viewModel::retry,
            onAdd = viewModel::add,
            onCheckIn = viewModel::checkIn,
            onUnlock = { sdk.biometrics.authenticate("Unlock habits") },
            onUnsavedChange = onUnsavedChange,
        )
    }
}

@Composable
private fun PreviewApp() {
    HabitScreen(
        state = HabitListState.Empty,
        language = "en",
        dark = false,
        offline = false,
        platformLine = platformName(),
        osName = platformInfo().osName,
        engineName = "preview",
        keyBytes = 0,
        onLanguage = {},
        onDark = {},
        onOffline = {},
        onRetry = {},
        onAdd = { _, _, _, _, _ -> },
        onCheckIn = {},
        onUnlock = { true },
    )
}
