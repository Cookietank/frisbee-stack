package com.example.frisbeetraining.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.frisbeetraining.data.local.entity.ExerciseSetEntity
import com.example.frisbeetraining.data.local.entity.GamificationEntity
import com.example.frisbeetraining.data.local.entity.HealthMetricEntity
import com.example.frisbeetraining.data.local.entity.NutritionEntity
import com.example.frisbeetraining.data.local.entity.WorkoutEntity
import com.example.frisbeetraining.data.local.entity.GoldenTargetEntity
import com.example.frisbeetraining.data.local.entity.CalendarEventEntity

import kotlinx.coroutines.flow.Flow
import java.util.Date

@Dao
interface FrisbeeDao {
    // --- UI QUERIES (REACTIVE) ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkout(workout: WorkoutEntity)

    @Query("SELECT * FROM workout_sessions WHERE deletedAt IS NULL ORDER BY workoutDate DESC")
    fun getAllActiveWorkouts(): Flow<List<WorkoutEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExerciseSet(exerciseSet: ExerciseSetEntity)

    @Query("SELECT * FROM exercise_sets WHERE workoutSessionId = :workoutId AND deletedAt IS NULL")
    fun getSetsForWorkout(workoutId: String): Flow<List<ExerciseSetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHealthMetric(healthMetric: HealthMetricEntity)

    @Query("SELECT * FROM health_metrics WHERE deletedAt IS NULL ORDER BY metricDate DESC LIMIT 7")
    fun getRecentHealthMetrics(): Flow<List<HealthMetricEntity>>

    // PHASE 6 UI QUERIES
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNutrition(nutrition: NutritionEntity)

    @Query("SELECT * FROM nutrition_logs WHERE deletedAt IS NULL ORDER BY nutritionDate DESC LIMIT 7")
    fun getRecentNutrition(): Flow<List<NutritionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGamification(profile: GamificationEntity)

    @Query("SELECT * FROM gamification_profile WHERE deletedAt IS NULL LIMIT 1")
    fun getGamificationProfile(): Flow<GamificationEntity?>


    // --- SYNC QUERIES (BACKGROUND PLUMBING) ---
    @Query("SELECT * FROM workout_sessions WHERE updatedAt > :lastSync")
    suspend fun getWorkoutsModifiedSince(lastSync: Date): List<WorkoutEntity>

    @Query("SELECT * FROM exercise_sets WHERE updatedAt > :lastSync")
    suspend fun getSetsModifiedSince(lastSync: Date): List<ExerciseSetEntity>

    @Query("SELECT * FROM health_metrics WHERE updatedAt > :lastSync")
    suspend fun getMetricsModifiedSince(lastSync: Date): List<HealthMetricEntity>

    @Query("SELECT * FROM nutrition_logs WHERE updatedAt > :lastSync")
    suspend fun getNutritionModifiedSince(lastSync: Date): List<NutritionEntity>

    @Query("SELECT * FROM health_metrics WHERE deletedAt IS NULL ORDER BY metricDate DESC LIMIT 7")
    suspend fun getRecentHealthMetricsSnapshot(): List<HealthMetricEntity>

    @Query("SELECT * FROM gamification_profile WHERE updatedAt > :lastSync")
    suspend fun getGamificationModifiedSince(lastSync: Date): List<GamificationEntity>

    // PULL: Bulk insert records coming from the Node.js server
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkouts(workouts: List<WorkoutEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExerciseSets(sets: List<ExerciseSetEntity>)

    @Query("UPDATE exercise_sets SET deletedAt = :date, updatedAt = :date WHERE workoutSessionId = :workoutId AND deletedAt IS NULL")
    suspend fun softDeleteSetsForWorkout(workoutId: String, date: Date = Date())

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHealthMetrics(metrics: List<HealthMetricEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNutritionLogs(logs: List<NutritionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGamificationProfiles(profiles: List<GamificationEntity>)

    // --- WAVE 3 UI QUERIES ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoldenTarget(target: GoldenTargetEntity)

    @Query("SELECT * FROM golden_targets WHERE deletedAt IS NULL")
    fun getAllGoldenTargets(): Flow<List<GoldenTargetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCalendarEvents(events: List<CalendarEventEntity>)

    @Query("SELECT * FROM calendar_events WHERE deletedAt IS NULL")
    fun getAllCalendarEvents(): Flow<List<CalendarEventEntity>>

    @Query("SELECT * FROM calendar_events WHERE deletedAt IS NULL")
    suspend fun getCalendarEventsSnapshot(): List<CalendarEventEntity>

    // --- WAVE 3 SYNC PUSH ---
    @Query("SELECT * FROM golden_targets WHERE updatedAt > :lastSync")
    suspend fun getGoldenTargetsModifiedSince(lastSync: Date): List<GoldenTargetEntity>

    @Query("SELECT * FROM calendar_events WHERE updatedAt > :lastSync")
    suspend fun getCalendarEventsModifiedSince(lastSync: Date): List<CalendarEventEntity>

    // --- WAVE 3 SYNC PULL ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoldenTargets(targets: List<GoldenTargetEntity>)

    // --- WAVE 3 PB TRACKER ---
    @Query("SELECT MAX(weight) FROM exercise_sets WHERE exerciseName = :exerciseName AND deletedAt IS NULL")
    suspend fun getMaxWeightForExercise(exerciseName: String): Float?
}