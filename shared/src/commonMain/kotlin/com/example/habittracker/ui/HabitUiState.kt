package com.example.habittracker.ui

import com.example.habittracker.model.Habit

sealed interface HabitListState {
    data object Loading : HabitListState
    data object Empty : HabitListState
    data class Content(val habits: List<Habit>) : HabitListState
    data class Error(val message: String) : HabitListState
}

/** Everything the screen needs from the ViewModel, in one immutable value. */
data class HabitUiState(
    val habits: HabitListState = HabitListState.Loading,
    val offline: Boolean = false,
)
