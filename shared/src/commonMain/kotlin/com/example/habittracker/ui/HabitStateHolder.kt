package com.example.habittracker.ui

import com.example.habittracker.data.HabitRepository
import com.example.habittracker.data.OfflineException
import com.example.habittracker.model.Habit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface HabitListState {
    data object Loading : HabitListState
    data object Empty : HabitListState
    data class Content(val habits: List<Habit>) : HabitListState
    data class Error(val message: String) : HabitListState
}

class HabitStateHolder(
    private val repository: HabitRepository,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow<HabitListState>(HabitListState.Loading)
    val state: StateFlow<HabitListState> = _state.asStateFlow()
    private var loadJob: Job? = null

    fun refresh() {
        loadJob?.cancel()
        loadJob = scope.launch {
            _state.value = HabitListState.Loading
            var failure: String? = null
            try {
                repository.refresh()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                failure = error.message ?: "offline"
            }
            // The database is the source of truth: an error shows only when there is nothing cached.
            repository.observe().collect { habits ->
                _state.value = when {
                    habits.isNotEmpty() -> HabitListState.Content(habits)
                    failure != null -> HabitListState.Error(failure)
                    else -> HabitListState.Empty
                }
            }
        }
    }

    fun retry() {
        scope.launch {
            repository.retry()
            refresh()
        }
    }

    fun add(name: String, cadence: String, reminderEpochMillis: Long?, pledgeMinor: Long, currencyCode: String) {
        scope.launch {
            try {
                repository.add(name, cadence, reminderEpochMillis, pledgeMinor, currencyCode)
            } catch (error: OfflineException) {
                if (_state.value is HabitListState.Loading) {
                    _state.value = HabitListState.Error(error.message ?: "offline")
                }
            }
        }
    }

    fun checkIn(habitId: String) {
        scope.launch { repository.checkIn(habitId) }
    }

    fun setOffline(offline: Boolean) {
        repository.setOffline(offline)
    }

    fun dispose() {
        loadJob?.cancel()
    }
}
