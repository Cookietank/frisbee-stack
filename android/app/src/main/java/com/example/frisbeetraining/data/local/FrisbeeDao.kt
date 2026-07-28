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

    @Query("SELECT * FROM gamification_profile WHERE updatedAt > :lastSync")
    suspend fun getGamificationModifiedSince(lastSync: Date): List<GamificationEntity>

    // PULL: Bulk insert records coming from the Node.js server
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkouts(workouts: List<WorkoutEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExerciseSets(sets: List<ExerciseSetEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHealthMetrics(metrics: List<HealthMetricEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNutritionLogs(logs: List<NutritionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGamificationProfiles(profiles: List<GamificationEntity>)
}