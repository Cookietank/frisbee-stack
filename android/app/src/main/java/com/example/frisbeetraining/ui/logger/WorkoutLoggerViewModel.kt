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

    fun saveHealthMetrics(rhr: Int?, sleepMinutes: Int?, calories: Int?) {
        viewModelScope.launch {
            val newMetric = com.example.frisbeetraining.data.local.entity.HealthMetricEntity(
                id = UUID.randomUUID().toString(),
                metricDate = Date(),
                restingHeartRate = rhr,
                sleepMinutes = sleepMinutes,
                activeCalories = calories
            )
            dao.upsertHealthMetric(newMetric)
            triggerSync()
        }
    }

    private fun triggerSync() {
        val syncConstraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val syncRequest = OneTimeWorkRequestBuilder<SyncWorker>().setConstraints(syncConstraints).build()
        workManager.enqueueUniqueWork("MASTER_SYNC_JOB", ExistingWorkPolicy.REPLACE, syncRequest)
    }
    // --- APP-LED STRUCTURED WORKOUT SAVING ---
    // Takes the DailyMission and a list of sets the user typed in, and saves them all at once.
    fun saveStructuredWorkout(mission: com.example.frisbeetraining.domain.DailyMission, rpe: Int, loggedSets: List<com.example.frisbeetraining.data.local.entity.ExerciseSetEntity>) {
        viewModelScope.launch {
            val workoutId = UUID.randomUUID().toString()

            // 1. Save the Workout Header
            val newWorkout = WorkoutEntity(
                id = workoutId,
                phase = mission.phase,
                name = mission.title,
                workoutDate = Date(),
                rpe = rpe,
                notes = "App-Led Mission Completed"
            )
            dao.upsertWorkout(newWorkout)

            // 2. Map the generated workoutId to the sets and save them
            val setsToSave = loggedSets.map { it.copy(workoutSessionId = workoutId) }
            for (set in setsToSave) {
                dao.upsertExerciseSet(set)
            }

            // 3. Trigger Sync
            triggerSync()
        }
    }
}