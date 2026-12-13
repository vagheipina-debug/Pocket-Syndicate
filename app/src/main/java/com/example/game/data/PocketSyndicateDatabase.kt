package com.example.game.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "save_slots")
data class SaveSlotEntity(
    @PrimaryKey val slotKey: String, // "campaign" or "daily_rush"
    val snapshotJson: String,
    val dayNumber: Int,
    val venueTitle: String,
    val cash: Int,
    val phaseName: String,
    val updatedAtMs: Long
)

@Entity(tableName = "daily_scores")
data class DailyScoreEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateSeed: String,
    val score: Int,
    val cashEarned: Int,
    val gossipGenerated: Int,
    val brawls: Int,
    val recordedAtMs: Long
)

@Entity(tableName = "telemetry_records")
data class TelemetryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayNumber: Int,
    val durationSeconds: Long,
    val hadBrawl: Boolean,
    val plainNoodlesUsed: Int,
    val turnsTaken: Int,
    val recordedAtMs: Long
)

@Entity(tableName = "app_prefs")
data class AppPreferencesEntity(
    @PrimaryKey val id: Int = 1,
    val hapticsEnabled: Boolean = true,
    val lowVfxBatterySaver: Boolean = false,
    val dailyModeUnlocked: Boolean = false,
    val highestDayReached: Int = 1
)

@Dao
interface SaveSlotDao {
    @Query("SELECT * FROM save_slots WHERE slotKey = :slotKey LIMIT 1")
    fun observeSlot(slotKey: String): Flow<SaveSlotEntity?>

    @Query("SELECT * FROM save_slots WHERE slotKey = :slotKey LIMIT 1")
    suspend fun getSlot(slotKey: String): SaveSlotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSlot(slot: SaveSlotEntity)

    @Query("DELETE FROM save_slots WHERE slotKey = :slotKey")
    suspend fun deleteSlot(slotKey: String)
}

@Dao
interface DailyScoreDao {
    @Query("SELECT * FROM daily_scores ORDER BY score DESC, recordedAtMs DESC LIMIT 30")
    fun observeTopScores(): Flow<List<DailyScoreEntity>>

    @Query("SELECT * FROM daily_scores WHERE dateSeed = :dateSeed ORDER BY score DESC LIMIT 15")
    fun observeScoresForDate(dateSeed: String): Flow<List<DailyScoreEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScore(score: DailyScoreEntity)
}

@Dao
interface TelemetryDao {
    @Query("SELECT * FROM telemetry_records ORDER BY recordedAtMs DESC LIMIT 100")
    fun observeRecentTelemetry(): Flow<List<TelemetryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: TelemetryEntity)
}

@Dao
interface AppPreferencesDao {
    @Query("SELECT * FROM app_prefs WHERE id = 1 LIMIT 1")
    fun observePreferences(): Flow<AppPreferencesEntity?>

    @Query("SELECT * FROM app_prefs WHERE id = 1 LIMIT 1")
    suspend fun getPreferences(): AppPreferencesEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPreferences(prefs: AppPreferencesEntity)
}

@Database(
    entities = [
        SaveSlotEntity::class,
        DailyScoreEntity::class,
        TelemetryEntity::class,
        AppPreferencesEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PocketSyndicateDatabase : RoomDatabase() {
    abstract fun saveSlotDao(): SaveSlotDao
    abstract fun dailyScoreDao(): DailyScoreDao
    abstract fun telemetryDao(): TelemetryDao
    abstract fun appPreferencesDao(): AppPreferencesDao

    companion object {
        @Volatile
        private var INSTANCE: PocketSyndicateDatabase? = null

        fun getInstance(context: Context): PocketSyndicateDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PocketSyndicateDatabase::class.java,
                    "pocket_syndicate.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
