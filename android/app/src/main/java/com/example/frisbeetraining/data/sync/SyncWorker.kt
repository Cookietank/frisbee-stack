package com.example.frisbeetraining.data.sync

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.frisbeetraining.data.local.AppDatabase
import com.example.frisbeetraining.data.remote.*
import com.google.gson.GsonBuilder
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

            // --- PHASE A: PUSH ---
            val workoutsToPush = dao.getWorkoutsModifiedSince(lastSyncDate)
            val setsToPush = dao.getSetsModifiedSince(lastSyncDate)
            val metricsToPush = dao.getMetricsModifiedSince(lastSyncDate)
            val nutritionToPush = dao.getNutritionModifiedSince(lastSyncDate)
            val gamificationToPush = dao.getGamificationModifiedSince(lastSyncDate)
            val targetsToPush = dao.getGoldenTargetsModifiedSince(lastSyncDate)
            val calendarToPush = dao.getCalendarEventsModifiedSince(lastSyncDate)

            val settingsToPush = listOf(
                AppSettingPayload("WEEKLY_SCHEDULE", prefs.prefs.getString("WEEKLY_SCHEDULE", "[]") ?: "[]", Date()),
                AppSettingPayload("EXERCISE_SWAPS", prefs.prefs.getString("EXERCISE_SWAPS", "{}") ?: "{}", Date())
            )

            if (workoutsToPush.isNotEmpty() || setsToPush.isNotEmpty() || metricsToPush.isNotEmpty() ||
                nutritionToPush.isNotEmpty() || gamificationToPush.isNotEmpty() || targetsToPush.isNotEmpty() || calendarToPush.isNotEmpty() || settingsToPush.isNotEmpty()) {

                val payload = SyncPayload(
                    workoutsToPush, setsToPush, metricsToPush, nutritionToPush, gamificationToPush, targetsToPush, calendarToPush, settingsToPush
                )

                // GOD MODE TELEMETRY: Save the EXACT payload as a JSON string
                val gson = com.google.gson.GsonBuilder().setDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").setPrettyPrinting().create()
                prefs.prefs.edit().putString("LAST_PUSH_PAYLOAD", gson.toJson(payload)).apply()

                val pushRes = api.pushData(payload)

                if (!pushRes.isSuccessful) {
                    prefs.prefs.edit().putString("LAST_SYNC_ERROR", "Server responded with HTTP ${pushRes.code()}").apply()
                    return Result.retry()
                }
            }
            // --- PHASE B: PULL ---
            val pullRes = api.pullData(lastSyncStr)

            if (pullRes.isSuccessful && pullRes.body() != null) {
                val serverData = pullRes.body()!!

                dao.upsertWorkouts(serverData.data.workouts)
                dao.upsertExerciseSets(serverData.data.sets)
                dao.upsertHealthMetrics(serverData.data.healthMetrics)
                dao.upsertNutritionLogs(serverData.data.nutritionLogs)
                dao.upsertGamificationProfiles(serverData.data.gamificationProfiles)
                dao.upsertGoldenTargets(serverData.data.goldenTargets)
                dao.upsertCalendarEvents(serverData.data.calendarEvents)

                // Save synced App Settings back to SharedPrefs
                serverData.data.appSettings.forEach { setting ->
                    prefs.prefs.edit().putString(setting.id, setting.value).apply()
                }

                prefs.updateLastSyncTimestamp(serverData.timestamp)
                prefs.prefs.edit().putString("LAST_SYNC_ERROR", "None").apply()

                Result.success()
            } else {
                prefs.prefs.edit().putString("LAST_SYNC_ERROR", "Pull failed with HTTP ${pullRes.code()}").apply()
                Result.retry()
            }

        } catch (e: Exception) {
            prefs.prefs.edit().putString("LAST_SYNC_ERROR", e.message ?: e.toString()).apply()
            Result.retry()
        }
    }
}