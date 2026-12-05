package com.example.habittracker.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
expect fun DesktopListScrollbar(state: LazyListState, modifier: Modifier)

@Composable
expect fun DesktopScrollScrollbar(state: ScrollState, modifier: Modifier)
