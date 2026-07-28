package com.example.frisbeetraining.data.sync

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.frisbeetraining.data.local.AppDatabase
import com.example.frisbeetraining.data.remote.RetrofitClient
import com.example.frisbeetraining.data.remote.SyncPayload
import java.time.Instant
import java.util.Date

class SyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        Log.d("SyncWorker", "Initiating offline sync cycle...")

        val db = AppDatabase.getDatabase(applicationContext)
        val dao = db.frisbeeDao()
        val prefs = SyncPrefs(applicationContext)
        val api = RetrofitClient.getApi(applicationContext)

        return try {
            val lastSyncStr = prefs.getLastSyncTimestamp()
            val lastSyncDate = Date.from(Instant.parse(lastSyncStr))

            // ==========================================
            // PHASE A: PUSH LOCAL CHANGES TO SERVER
            // ==========================================
            val workoutsToPush = dao.getWorkoutsModifiedSince(lastSyncDate)
            val setsToPush = dao.getSetsModifiedSince(lastSyncDate)
            val metricsToPush = dao.getMetricsModifiedSince(lastSyncDate)
            val nutritionToPush = dao.getNutritionModifiedSince(lastSyncDate)
            val gamificationToPush = dao.getGamificationModifiedSince(lastSyncDate)

            if (workoutsToPush.isNotEmpty() || setsToPush.isNotEmpty() ||
                metricsToPush.isNotEmpty() || nutritionToPush.isNotEmpty() || gamificationToPush.isNotEmpty()) {

                val payload = SyncPayload(
                    workouts = workoutsToPush,
                    sets = setsToPush,
                    healthMetrics = metricsToPush,
                    nutritionLogs = nutritionToPush,
                    gamificationProfiles = gamificationToPush
                )

                val pushRes = api.pushData(payload)

                if (!pushRes.isSuccessful) {
                    Log.e("SyncWorker", "Push failed. Server responded: ${pushRes.code()}")
                    return Result.retry()
                }
                Log.d("SyncWorker", "Successfully pushed local changes to server.")
            }

            // ==========================================
            // PHASE B: PULL REMOTE CHANGES FROM SERVER
            // ==========================================
            val pullRes = api.pullData(lastSyncStr)

            if (pullRes.isSuccessful && pullRes.body() != null) {
                val serverData = pullRes.body()!!

                dao.upsertWorkouts(serverData.data.workouts)
                dao.upsertExerciseSets(serverData.data.sets)
                dao.upsertHealthMetrics(serverData.data.healthMetrics)
                dao.upsertNutritionLogs(serverData.data.nutritionLogs)
                dao.upsertGamificationProfiles(serverData.data.gamificationProfiles)

                prefs.updateLastSyncTimestamp(serverData.timestamp)

                Log.d("SyncWorker", "Sync complete! New timestamp locked: ${serverData.timestamp}")
                prefs.prefs.edit().putString("LAST_SYNC_ERROR", "None").apply()
                Result.success()
            } else {
                Log.e("SyncWorker", "Pull failed. Server responded: ${pullRes.code()}")
                Result.retry()
            }

        } catch (e: Exception) {
            Log.e("SyncWorker", "Sync exception: ${e.message}")

            // Save the exact crash error so we can read it on the Settings screen!
            val errorMessage = e.message ?: e.toString()
            prefs.prefs.edit().putString("LAST_SYNC_ERROR", errorMessage).apply()

            Result.retry()
        }
    }
}