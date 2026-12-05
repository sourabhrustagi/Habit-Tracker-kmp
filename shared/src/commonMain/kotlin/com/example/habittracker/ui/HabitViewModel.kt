package com.example.habittracker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.habittracker.data.HabitRepository

class HabitViewModel(repository: HabitRepository) : ViewModel() {
    private val holder = HabitStateHolder(repository, viewModelScope)
    val state = holder.state

    init {
        holder.refresh()
    }

    fun refresh() = holder.refresh()
    fun retry() = holder.retry()
    fun add(name: String, cadence: String, reminderEpochMillis: Long?, pledgeMinor: Long, currencyCode: String) =
        holder.add(name, cadence, reminderEpochMillis, pledgeMinor, currencyCode)
    fun checkIn(habitId: String) = holder.checkIn(habitId)
    fun setOffline(offline: Boolean) = holder.setOffline(offline)
}
