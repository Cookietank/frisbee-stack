package com.example.frisbeetraining.data.remote

import com.example.frisbeetraining.data.local.entity.*

data class AppSettingPayload(val id: String, val value: String, val updatedAt: java.util.Date)

data class SyncPayload(
    val workouts: List<WorkoutEntity> = emptyList(),
    val sets: List<ExerciseSetEntity> = emptyList(),
    val healthMetrics: List<HealthMetricEntity> = emptyList(),
    val nutritionLogs: List<NutritionEntity> = emptyList(),
    val gamificationProfiles: List<GamificationEntity> = emptyList(),
    val goldenTargets: List<GoldenTargetEntity> = emptyList(),  // NEW
    val calendarEvents: List<CalendarEventEntity> = emptyList(), // NEW
    val appSettings: List<AppSettingPayload> = emptyList() // NEW
)

data class SyncPullResponse(
    val timestamp: String,
    val data: SyncPayload
)

data class SyncPushResponse(
    val success: Boolean,
    val timestamp: String
)

