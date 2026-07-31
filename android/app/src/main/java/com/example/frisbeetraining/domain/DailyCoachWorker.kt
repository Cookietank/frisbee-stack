package com.example.frisbeetraining.domain

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.frisbeetraining.MainActivity
import com.example.frisbeetraining.R
import com.example.frisbeetraining.data.local.AppDatabase
import kotlinx.coroutines.flow.firstOrNull
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class DailyCoachWorker(
    private val context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val hour = LocalTime.now().hour
        val mission = TrainingEngine.getTodaysMission()
        val prefs = context.getSharedPreferences("frisbee_settings", Context.MODE_PRIVATE)

        val morningEnabled = prefs.getBoolean("MORNING_NOTIF_ENABLED", true)
        val eveningEnabled = prefs.getBoolean("EVENING_NOTIF_ENABLED", true)

        // 1. Morning Notification
        if (morningEnabled && hour in 8..10) {
            sendNotification(
                title = "Today's Mission: ${mission.title}",
                message = mission.description
            )
        }

        // 2. Evening Accountability (Between 7 PM and 9 PM)
        if (eveningEnabled && hour in 19..21) {
            val dao = AppDatabase.getDatabase(context).frisbeeDao()
            val activeWorkouts = dao.getAllActiveWorkouts().firstOrNull() ?: emptyList()

            val loggedToday = activeWorkouts.any {
                val workoutDate = it.workoutDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate()
                workoutDate == LocalDate.now()
            }

            if (!loggedToday) {
                // THE PENALTY: Deduct 50 XP and reset the streak!
                val currentProfile = dao.getGamificationProfile().firstOrNull()
                if (currentProfile != null) {
                    val penalizedProfile = currentProfile.copy(
                        currentXp = maxOf(0, currentProfile.currentXp - 50),
                        currentStreak = 0, // Streak broken!
                        updatedAt = java.util.Date()
                    )
                    dao.upsertGamification(penalizedProfile)

                    // Force the penalty to sync to the PC immediately
                    val workManager = androidx.work.WorkManager.getInstance(context)
                    val syncReq = androidx.work.OneTimeWorkRequestBuilder<com.example.frisbeetraining.data.sync.SyncWorker>()
                        .setConstraints(androidx.work.Constraints.Builder().setRequiredNetworkType(androidx.work.NetworkType.CONNECTED).build())
                        .build()
                    workManager.enqueueUniqueWork("MASTER_SYNC_JOB", androidx.work.ExistingWorkPolicy.APPEND_OR_REPLACE, syncReq)
                }

                sendNotification(
                    title = "Streak Broken (-50 XP)",
                    message = "You didn't log '${mission.title}' today. Discipline is the only way to the GB squad. Rest up and hit it tomorrow."
                )
            }
        }

        return Result.success()
    }

    private fun sendNotification(title: String, message: String) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "coach_channel"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Daily Coach", NotificationManager.IMPORTANCE_DEFAULT)
            notificationManager.createNotificationChannel(channel)
        }

        // Clicking the notification opens the app!
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)

        val builder = NotificationCompat.Builder(context, channelId)
            // FIX: Use your brand new custom notification silhouette!
            .setSmallIcon(R.drawable.ic_notification_frisbee)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        notificationManager.notify(1, builder.build())
    }
}