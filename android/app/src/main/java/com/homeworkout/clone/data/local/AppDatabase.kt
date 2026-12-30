package com.homeworkout.clone.data.local

import androidx.room.Database
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "cached_workouts")
data class CachedWorkoutEntity(
    @PrimaryKey val id: Int,
    val slug: String,
    val title: String,
    val subtitle: String?,
    val focusSlug: String?,
    val categorySlug: String?,
    val difficulty: Int,
    val estimatedDurationSec: Int,
    val estimatedCalories: Int,
    val exerciseCount: Int,
    val coverImageUrl: String?,
    val isFeatured: Boolean
)

@Entity(tableName = "cached_exercises")
data class CachedExerciseEntity(
    @PrimaryKey val id: Int,
    val slug: String,
    val name: String,
    val focusSlug: String,
    val primaryMuscle: String,
    val defaultMode: String,
    val defaultValue: Int,
    val secPerRep: Double,
    val metValue: Double,
    val difficulty: Int,
    val isJumping: Boolean,
    val isUnilateral: Boolean,
    val animationUrl: String?,
    val tips: String?,
    val breathingGuide: String?
)

@Entity(tableName = "sync_outbox")
data class SyncOutboxEntity(
    @PrimaryKey val clientMutationId: String,
    val entityType: String,
    val payloadJson: String,
    val createdAtMs: Long,
    val attempts: Int = 0
)

@Entity(tableName = "local_reminders")
data class LocalReminderEntity(
    @PrimaryKey val id: String,
    val label: String,
    val timeHhmm: String,
    val daysMask: Int,
    val enabled: Boolean,
    val updatedAtMs: Long
)

@Dao
interface CatalogDao {
    @Query("SELECT * FROM cached_workouts ORDER BY difficulty ASC, id ASC")
    fun observeWorkouts(): Flow<List<CachedWorkoutEntity>>

    @Query("SELECT * FROM cached_workouts WHERE focusSlug = :focus AND difficulty = :difficulty ORDER BY id ASC")
    fun observeWorkoutsByFocus(focus: String, difficulty: Int): Flow<List<CachedWorkoutEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkouts(items: List<CachedWorkoutEntity>)

    @Query("SELECT * FROM cached_exercises ORDER BY name ASC")
    fun observeExercises(): Flow<List<CachedExerciseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExercises(items: List<CachedExerciseEntity>)
}

@Dao
interface OutboxDao {
    @Query("SELECT * FROM sync_outbox ORDER BY createdAtMs ASC LIMIT 100")
    suspend fun pendingBatch(): List<SyncOutboxEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun enqueue(item: SyncOutboxEntity)

    @Query("DELETE FROM sync_outbox WHERE clientMutationId IN (:ids)")
    suspend fun markSynced(ids: List<String>)
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM local_reminders WHERE enabled = 1")
    suspend fun getEnabledReminders(): List<LocalReminderEntity>

    @Query("SELECT * FROM local_reminders ORDER BY timeHhmm ASC")
    fun observeAll(): Flow<List<LocalReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: LocalReminderEntity)

    @Query("DELETE FROM local_reminders WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Database(
    entities = [
        CachedWorkoutEntity::class,
        CachedExerciseEntity::class,
        SyncOutboxEntity::class,
        LocalReminderEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun catalogDao(): CatalogDao
    abstract fun outboxDao(): OutboxDao
    abstract fun reminderDao(): ReminderDao
}
