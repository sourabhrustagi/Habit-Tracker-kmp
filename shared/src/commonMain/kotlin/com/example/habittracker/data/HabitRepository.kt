package com.example.habittracker.data

import com.example.habittracker.model.CheckIn
import com.example.habittracker.model.Habit
import com.example.habittracker.signPayload
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

interface HabitRepository {
    fun observe(): Flow<List<Habit>>
    fun observeCheckIns(habitId: String): Flow<List<CheckIn>>
    suspend fun refresh()
    suspend fun add(
        name: String,
        cadence: String,
        reminderEpochMillis: Long?,
        pledgeMinor: Long,
        currencyCode: String,
    )
    suspend fun checkIn(habitId: String)
    suspend fun retry()
    fun setOffline(offline: Boolean)
    fun isOffline(): Boolean
}

class DefaultHabitRepository(
    private val cache: HabitCache,
    private val api: HabitApi,
    private val network: MockNetwork,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val retryDelayMs: Long = 50,
    private val ids: () -> String = { newId() },
) : HabitRepository {
    override fun observe(): Flow<List<Habit>> = cache.observe().flowOn(dispatcher)

    override fun observeCheckIns(habitId: String): Flow<List<CheckIn>> =
        cache.observeCheckIns(habitId).flowOn(dispatcher)

    override suspend fun refresh() = withContext(dispatcher) {
        val remote = api.fetch()
        cache.replaceAll(remote.map { it.copy(synced = true) })
    }

    override suspend fun add(
        name: String,
        cadence: String,
        reminderEpochMillis: Long?,
        pledgeMinor: Long,
        currencyCode: String,
    ) = withContext(dispatcher) {
        val habit = Habit(
            id = ids(),
            name = name.trim(),
            cadence = cadence,
            reminderEpochMillis = reminderEpochMillis,
            pledgeMinor = pledgeMinor,
            currencyCode = currencyCode,
            synced = false,
        )
        cache.insert(habit)
        cache.enqueue(habit.id)
        deliver(habit)
    }

    override suspend fun checkIn(habitId: String) = withContext(dispatcher) {
        val day = Clock.System.now().toLocalDateTime(TimeZone.UTC).date.toEpochDays()
        cache.addCheckIn(CheckIn(ids(), habitId, day))
    }

    override suspend fun retry() = withContext(dispatcher) {
        var wait = retryDelayMs
        for (row in cache.outbox()) {
            val habit = cache.pending().find { it.id == row.habitId } ?: continue
            var attempt = 0
            while (attempt < 3) {
                try {
                    deliver(habit)
                    break
                } catch (_: OfflineException) {
                    attempt += 1
                    cache.bump(habit.id)
                    delay(wait)
                    wait = (wait * 2).coerceAtMost(2_000)
                }
            }
        }
    }

    override fun setOffline(offline: Boolean) {
        network.offline = offline
    }

    override fun isOffline(): Boolean = network.offline

    private suspend fun deliver(habit: Habit) {
        val signature = signPayload(habit.id.encodeToByteArray())
        try {
            api.send(habit, signature)
            cache.markSynced(habit.id)
        } catch (error: OfflineException) {
            throw error
        }
    }
}

fun newId(): String {
    val now = Clock.System.now().toEpochMilliseconds()
    return "$now-${kotlin.random.Random.nextInt(1_000_000)}"
}
