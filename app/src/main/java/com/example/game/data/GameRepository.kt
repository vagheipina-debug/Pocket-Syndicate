package com.example.game.data

import com.example.game.model.GameMode
import com.example.game.model.GameSnapshot
import com.example.game.model.ShiftSummary
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class TelemetryAggregate(
    val completedDays: Int = 0,
    val avgDurationSeconds: Int = 0,
    val brawlRatePercent: Int = 0,
    val plainNoodlesRatePercent: Int = 0
)

class GameRepository(private val db: PocketSyndicateDatabase) {
    companion object {
        const val SLOT_CAMPAIGN = "campaign"
        const val SLOT_DAILY = "daily_rush"
    }

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val snapshotAdapter = moshi.adapter(GameSnapshot::class.java)

    val campaignSlotFlow: Flow<SaveSlotEntity?> = db.saveSlotDao().observeSlot(SLOT_CAMPAIGN)
    val dailySlotFlow: Flow<SaveSlotEntity?> = db.saveSlotDao().observeSlot(SLOT_DAILY)
    val topDailyScoresFlow: Flow<List<DailyScoreEntity>> = db.dailyScoreDao().observeTopScores()
    val preferencesFlow: Flow<AppPreferencesEntity> = db.appPreferencesDao().observePreferences()
        .map { it ?: AppPreferencesEntity() }

    val telemetryAggregateFlow: Flow<TelemetryAggregate> = db.telemetryDao().observeRecentTelemetry()
        .map { rows ->
            if (rows.isEmpty()) {
                TelemetryAggregate()
            } else {
                val avgDur = rows.map { it.durationSeconds }.average().toInt()
                val brawlPct = ((rows.count { it.hadBrawl } * 100.0) / rows.size).toInt()
                val totalTurns = rows.sumOf { it.turnsTaken }.coerceAtLeast(1)
                val totalPlain = rows.sumOf { it.plainNoodlesUsed }
                val plainPct = ((totalPlain * 100.0) / totalTurns).toInt()
                TelemetryAggregate(
                    completedDays = rows.size,
                    avgDurationSeconds = avgDur,
                    brawlRatePercent = brawlPct,
                    plainNoodlesRatePercent = plainPct
                )
            }
        }

    fun observeTodayDailyScores(dateSeed: String): Flow<List<DailyScoreEntity>> =
        db.dailyScoreDao().observeScoresForDate(dateSeed)

    suspend fun saveSnapshot(snapshot: GameSnapshot) {
        val slotKey = if (snapshot.mode == GameMode.CAMPAIGN) SLOT_CAMPAIGN else SLOT_DAILY
        val json = snapshotAdapter.toJson(snapshot)
        db.saveSlotDao().upsertSlot(
            SaveSlotEntity(
                slotKey = slotKey,
                snapshotJson = json,
                dayNumber = snapshot.dayNumber,
                venueTitle = snapshot.venueTier.title,
                cash = snapshot.cash,
                phaseName = snapshot.phase.name,
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun loadSnapshot(slotKey: String): GameSnapshot? {
        val entity = db.saveSlotDao().getSlot(slotKey) ?: return null
        return runCatching { snapshotAdapter.fromJson(entity.snapshotJson) }.getOrNull()
    }

    suspend fun clearSlot(slotKey: String) {
        db.saveSlotDao().deleteSlot(slotKey)
    }

    suspend fun recordCompletedShift(summary: ShiftSummary, dailyDateSeed: String?) {
        if (summary.mode == GameMode.DAILY_RUSH && dailyDateSeed != null) {
            db.dailyScoreDao().insertScore(
                DailyScoreEntity(
                    dateSeed = dailyDateSeed,
                    score = summary.dailyScore,
                    cashEarned = summary.cashEarned,
                    gossipGenerated = summary.gossipGenerated,
                    brawls = summary.brawls,
                    recordedAtMs = System.currentTimeMillis()
                )
            )
        } else {
            db.telemetryDao().insertRecord(
                TelemetryEntity(
                    dayNumber = summary.dayNumber,
                    durationSeconds = summary.durationSeconds,
                    hadBrawl = summary.endedByBrawl || summary.brawls > 0,
                    plainNoodlesUsed = summary.plainNoodlesUsed,
                    turnsTaken = summary.turnsTaken,
                    recordedAtMs = System.currentTimeMillis()
                )
            )
            val current = db.appPreferencesDao().getPreferences() ?: AppPreferencesEntity()
            val unlockedDaily = current.dailyModeUnlocked || summary.dayNumber >= 2
            val highest = maxOf(current.highestDayReached, summary.dayNumber)
            db.appPreferencesDao().upsertPreferences(
                current.copy(
                    dailyModeUnlocked = unlockedDaily,
                    highestDayReached = highest
                )
            )
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        val current = db.appPreferencesDao().getPreferences() ?: AppPreferencesEntity()
        db.appPreferencesDao().upsertPreferences(current.copy(hapticsEnabled = enabled))
    }

    suspend fun setLowVfxBatterySaver(enabled: Boolean) {
        val current = db.appPreferencesDao().getPreferences() ?: AppPreferencesEntity()
        db.appPreferencesDao().upsertPreferences(current.copy(lowVfxBatterySaver = enabled))
    }
}
