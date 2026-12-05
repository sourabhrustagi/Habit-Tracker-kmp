package com.example.habittracker.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.example.habittracker.db.HabitDatabase
import com.example.habittracker.model.CheckIn as ModelCheckIn
import com.example.habittracker.model.Habit as ModelHabit
import com.example.habittracker.model.OutboxRow
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SqlHabitCache(
    private val database: HabitDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : HabitCache {
    private val queries = database.habitQueries

    override fun observe(): Flow<List<ModelHabit>> =
        queries.selectAll().asFlow().mapToList(dispatcher).map { rows -> rows.map { it.toModel() } }

    override fun observeCheckIns(habitId: String): Flow<List<ModelCheckIn>> =
        queries.selectCheckIns(habitId).asFlow().mapToList(dispatcher).map { rows ->
            rows.map { ModelCheckIn(it.id, it.habitId, it.epochDay) }
        }

    // ponytail: server-side deletes are not propagated; add tombstones when the API can delete.
    override fun merge(habits: List<ModelHabit>) {
        database.transaction {
            val unsent = pending().map { it.id }.toSet()
            habits.filterNot { it.id in unsent }.forEach { insert(it) }
        }
    }

    override fun insert(habit: ModelHabit) {
        queries.insertHabit(
            id = habit.id,
            name = habit.name,
            cadence = habit.cadence,
            reminderEpochMillis = habit.reminderEpochMillis,
            pledgeMinor = habit.pledgeMinor,
            currencyCode = habit.currencyCode,
            synced = if (habit.synced) 1L else 0L,
        )
    }

    override fun markSynced(id: String) {
        queries.markSynced(id)
        queries.deleteOutbox(id)
    }

    override fun pending(): List<ModelHabit> = queries.selectPending().executeAsList().map { it.toModel() }

    override fun addCheckIn(checkIn: ModelCheckIn) {
        queries.insertCheckIn(checkIn.id, checkIn.habitId, checkIn.epochDay)
    }

    override fun outbox(): List<OutboxRow> =
        queries.selectOutbox().executeAsList().map { OutboxRow(it.id, it.habitId, it.attempts) }

    override fun insertPending(habit: ModelHabit) {
        database.transaction {
            insert(habit)
            queries.insertOutbox(habit.id, habit.id, 0)
        }
    }

    override fun dropOutbox(habitId: String) {
        queries.deleteOutbox(habitId)
    }

    override fun bump(habitId: String) {
        queries.bumpAttempt(habitId)
    }

    override fun clear() {
        database.transaction {
            queries.deleteAllHabits()
            queries.deleteAllCheckIns()
            queries.deleteAllOutbox()
        }
    }
}

private fun com.example.habittracker.db.Habit.toModel() = ModelHabit(
    id = id,
    name = name,
    cadence = cadence,
    reminderEpochMillis = reminderEpochMillis,
    pledgeMinor = pledgeMinor,
    currencyCode = currencyCode,
    synced = synced != 0L,
)
