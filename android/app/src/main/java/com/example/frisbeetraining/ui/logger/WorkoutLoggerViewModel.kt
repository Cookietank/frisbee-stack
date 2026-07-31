package com.example.frisbeetraining.ui.logger

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.*
import com.example.frisbeetraining.data.local.AppDatabase
import com.example.frisbeetraining.data.local.entity.WorkoutEntity
import com.example.frisbeetraining.data.sync.SyncWorker
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.firstOrNull
import java.util.Date
import java.util.UUID

class WorkoutLoggerViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.getDatabase(application).frisbeeDao()
    private val workManager = WorkManager.getInstance(application)

    // Expose all active workouts for the new History Screen
    val activeWorkouts: StateFlow<List<WorkoutEntity>> = dao.getAllActiveWorkouts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Expose metrics for the dynamic Training Engine
    val recentHealthMetrics: StateFlow<List<com.example.frisbeetraining.data.local.entity.HealthMetricEntity>> = dao.getRecentHealthMetrics()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveWorkout(name: String, phase: Int, rpe: Int, notes: String) {
        viewModelScope.launch {
            val newWorkout = WorkoutEntity(
                id = UUID.randomUUID().toString(),
                phase = phase,
                name = name,
                workoutDate = Date(),
                rpe = rpe,
                notes = notes
            )
            dao.upsertWorkout(newWorkout)
            triggerSync()
        }
    }

    // HISTORY ACTION: Edit an existing workout
    fun updateWorkout(workout: WorkoutEntity, newName: String, newPhase: Int, newRpe: Int, newNotes: String) {
        viewModelScope.launch {
            val updated = workout.copy(
                name = newName,
                phase = newPhase,
                rpe = newRpe,
                notes = newNotes,
                updatedAt = Date()
            )
            dao.upsertWorkout(updated)
            triggerSync()
        }
    }

    // HISTORY ACTION: Soft Delete
    fun deleteWorkout(workout: WorkoutEntity) {
        viewModelScope.launch {
            val deleted = workout.copy(
                deletedAt = Date(), // This flags it for deletion on the PC
                updatedAt = Date()
            )
            dao.upsertWorkout(deleted)
            triggerSync()
        }
    }

    fun backfillHealthMetrics(metrics: List<com.example.frisbeetraining.sensors.DailyHealthData>) {
        viewModelScope.launch {
            metrics.forEach { data ->
                val dateStr = data.date.toString()
                val metricId = "metric_$dateStr" // Deterministic ID ensures we OVERWRITE today's row, not duplicate it!

                val newMetric = com.example.frisbeetraining.data.local.entity.HealthMetricEntity(
                    id = metricId,
                    metricDate = java.sql.Date.valueOf(dateStr),
                    restingHeartRate = data.rhr,
                    sleepMinutes = data.sleepMinutes,
                    activeCalories = data.activeCalories,
                    updatedAt = Date()
                )
                dao.upsertHealthMetric(newMetric)
            }
            triggerSync()
        }
    }

    private fun triggerSync() {
        val syncConstraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val syncRequest = OneTimeWorkRequestBuilder<SyncWorker>().setConstraints(syncConstraints).build()
        workManager.enqueueUniqueWork("MASTER_SYNC_JOB", ExistingWorkPolicy.APPEND_OR_REPLACE, syncRequest)
    }
    // Fetch PB from SQLite
    suspend fun getPbForExercise(name: String): Float? {
        return dao.getMaxWeightForExercise(name)
    }

    // --- 1RM ESTIMATOR ---
    suspend fun getEstimated1Rm(exerciseName: String): Float? {
        val workouts = dao.getAllActiveWorkouts().firstOrNull() ?: emptyList()
        val allSets = mutableListOf<com.example.frisbeetraining.data.local.entity.ExerciseSetEntity>()
        for (w in workouts) {
            allSets.addAll(dao.getSetsForWorkout(w.id).firstOrNull() ?: emptyList())
        }

        val filteredSets = allSets.filter { it.exerciseName == exerciseName && it.weight != null && it.reps != null }

        if (filteredSets.isEmpty()) return null

        // Brzycki Formula: Weight * (36 / (37 - Reps))
        val max1Rm = filteredSets.maxOfOrNull {
            it.weight!! * (36f / (37f - it.reps!!))
        }

        return max1Rm?.let { kotlin.math.round(it * 10) / 10f } // Round to 1 decimal place
    }

    // Save the entire completed mission
    fun saveStructuredWorkout(
        mission: com.example.frisbeetraining.domain.DailyMission,
        rpe: Int,
        notes: String,
        loggedSets: List<com.example.frisbeetraining.data.local.entity.ExerciseSetEntity>,
        existingWorkoutId: String? = null // <--- NEW PARAMETER
    ) {
        viewModelScope.launch {
            val workoutId = existingWorkoutId ?: UUID.randomUUID().toString()

            val newWorkout = WorkoutEntity(
                id = workoutId,
                phase = mission.phase,
                name = mission.title,
                workoutDate = Date(),
                rpe = rpe,
                notes = notes,
                updatedAt = Date()
            )
            dao.upsertWorkout(newWorkout)

            // If we are EDITING, soft-delete the old sets so we can replace them securely!
            if (existingWorkoutId != null) {
                dao.softDeleteSetsForWorkout(existingWorkoutId)
            }

            // Link all sets to this workout and save them
            val setsToSave = loggedSets.map { it.copy(workoutSessionId = workoutId, updatedAt = Date()) }
            for (set in setsToSave) {
                dao.upsertExerciseSet(set)
            }

            triggerSync()
        }
    }

    // ADD THIS HELPER FUNCTION to fetch sets when we open the edit screen
    suspend fun getSetsForWorkoutSync(workoutId: String): List<com.example.frisbeetraining.data.local.entity.ExerciseSetEntity> {
        return dao.getSetsForWorkout(workoutId).firstOrNull() ?: emptyList()
    }
}
