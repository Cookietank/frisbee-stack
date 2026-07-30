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

        // 2. Evening Accountability
        if (eveningEnabled && hour in 19..21) {
            val dao = AppDatabase.getDatabase(context).frisbeeDao()
            val activeWorkouts = dao.getAllActiveWorkouts().firstOrNull() ?: emptyList()

            val loggedToday = activeWorkouts.any {
                val workoutDate = it.workoutDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate()
                workoutDate == LocalDate.now()
            }

            if (!loggedToday) {
                sendNotification(
                    title = "Incomplete Mission!",
                    message = "You haven't logged '${mission.title}' yet. Stay disciplined for the GB U24 Pathway."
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
            .setSmallIcon(android.R.drawable.ic_popup_reminder) // Default Android icon
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        // Use a static ID (1) so we just update the same notification rather than spamming the user
        notificationManager.notify(1, builder.build())
    }
}