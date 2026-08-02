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
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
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
        val prefs = context.getSharedPreferences("frisbee_settings", Context.MODE_PRIVATE)
        val dao = AppDatabase.getDatabase(context).frisbeeDao()

        val morningEnabled = prefs.getBoolean("MORNING_NOTIF_ENABLED", true)
        val eveningEnabled = prefs.getBoolean("EVENING_NOTIF_ENABLED", true)

        // 1. Fetch Weekly Schedule
        val gson = Gson()
        val json = prefs.getString("WEEKLY_SCHEDULE", "[]")
        val type = object : TypeToken<List<WeeklyTraining>>() {}.type
        val weeklyTrainings: List<WeeklyTraining> = try { gson.fromJson(json, type) ?: emptyList() } catch(e:Exception){ emptyList() }

        // 2. Fetch Readiness
        val recentMetrics = dao.getRecentHealthMetricsSnapshot()
        val readiness = SportsScienceEngine.evaluateReadiness(recentMetrics)

        // 3. Get the PERFECT context-aware mission
        val mission = TrainingEngine.getTodaysMission(
            date = LocalDate.now(),
            readiness = readiness,
            weeklyTrainings = weeklyTrainings
        )

        // Morning Notification
        if (morningEnabled && hour in 8..10) {
            sendNotification("Today's Mission: ${mission.title}", mission.description)
        }

        // Evening Accountability
        if (eveningEnabled && hour in 19..21) {
            val activeWorkouts = dao.getAllActiveWorkouts().firstOrNull() ?: emptyList()
            val loggedToday = activeWorkouts.any {
                val workoutDate = it.workoutDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate()
                workoutDate == LocalDate.now()
            }
            if (!loggedToday) {
                sendNotification("Incomplete Mission!", "You haven't logged '${mission.title}' yet. Stay disciplined.")
            }
        }

        return Result.success()
    }

    private fun sendNotification(title: String, message: String) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "coach_channel"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notificationManager.createNotificationChannel(NotificationChannel(channelId, "Daily Coach", NotificationManager.IMPORTANCE_DEFAULT))
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification_frisbee) // Uses your custom icon
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        notificationManager.notify(1, builder.build())
    }
}