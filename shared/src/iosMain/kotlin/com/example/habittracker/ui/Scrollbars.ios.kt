package com.example.habittracker.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
actual fun DesktopListScrollbar(state: LazyListState, modifier: Modifier) = Unit

@Composable
actual fun DesktopScrollScrollbar(state: ScrollState, modifier: Modifier) = Unit
