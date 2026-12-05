package com.example.habittracker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.habittracker.data.HabitRepository
import com.example.habittracker.data.OfflineException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private data class RefreshStatus(val loading: Boolean = true, val error: String? = null)

class HabitViewModel(private val repository: HabitRepository) : ViewModel() {
    private val refreshStatus = MutableStateFlow(RefreshStatus())
    private val offline = MutableStateFlow(repository.isOffline())
    private var refreshJob: Job? = null

    // The state is derived from its sources, so it is never set by hand and cannot drift from them.
    val state: StateFlow<HabitUiState> =
        combine(repository.observe(), refreshStatus, offline) { habits, refresh, offline ->
            HabitUiState(
                habits = when {
                    habits.isNotEmpty() -> HabitListState.Content(habits)
                    refresh.loading -> HabitListState.Loading
                    refresh.error != null -> HabitListState.Error(refresh.error)
                    else -> HabitListState.Empty
                },
                offline = offline,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HabitUiState(offline = offline.value))

    init {
        refresh()
    }

    fun refresh() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            refreshStatus.value = RefreshStatus()
            refreshStatus.value = try {
                repository.refresh()
                RefreshStatus(loading = false)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                RefreshStatus(loading = false, error = error.message ?: "offline")
            }
        }
    }

    fun retry() {
        viewModelScope.launch {
            repository.retry()
            refresh()
        }
    }

    fun add(name: String, cadence: String, reminderEpochMillis: Long?, pledgeMinor: Long, currencyCode: String) {
        viewModelScope.launch {
            try {
                repository.add(name, cadence, reminderEpochMillis, pledgeMinor, currencyCode)
            } catch (_: OfflineException) {
                // Already saved and in the outbox; Retry sends it.
            }
        }
    }

    fun checkIn(habitId: String) {
        viewModelScope.launch { repository.checkIn(habitId) }
    }

    fun setOffline(value: Boolean) {
        repository.setOffline(value)
        offline.value = value
    }
}
