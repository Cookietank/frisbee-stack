package com.example.frisbeetraining.ui.logger

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.frisbeetraining.data.local.AppDatabase
import com.example.frisbeetraining.data.local.entity.WorkoutEntity
import com.example.frisbeetraining.data.sync.SyncWorker
import kotlinx.coroutines.launch
import java.util.Date
import java.util.UUID

class WorkoutLoggerViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.getDatabase(application).frisbeeDao()
    private val workManager = WorkManager.getInstance(application)

    fun saveWorkout(name: String, phase: Int, rpe: Int, notes: String) {
        viewModelScope.launch {
            // 1. Generate local UUID (Offline-first architecture)
            val workoutId = UUID.randomUUID().toString()

            val newWorkout = WorkoutEntity(
                id = workoutId,
                phase = phase,
                name = name,
                workoutDate = Date(), // Note: Uses the updated field name
                rpe = rpe,
                notes = notes
            )

            // 2. Save to local SQLite (Instant UX, no loading spinners needed)
            dao.upsertWorkout(newWorkout)

            // 3. Queue the background sync
            triggerSync()
        }
    }
    fun saveHealthMetrics(rhr: Int?, sleepMinutes: Int?, calories: Int?) {
        viewModelScope.launch {
            val metricId = java.util.UUID.randomUUID().toString()

            val newMetric = com.example.frisbeetraining.data.local.entity.HealthMetricEntity(
                id = metricId,
                metricDate = java.util.Date(), // Saved as today's reading
                restingHeartRate = rhr,
                sleepMinutes = sleepMinutes,
                activeCalories = calories
            )

            dao.upsertHealthMetric(newMetric)
            triggerSync() // Immediately fire the background Tailscale push!
        }
    }

    private fun triggerSync() {
        // We tell Android: "Run this sync only when a network is available"
        val syncConstraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val syncRequest = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(syncConstraints)
            .build()

        workManager.enqueue(syncRequest)
    }
}