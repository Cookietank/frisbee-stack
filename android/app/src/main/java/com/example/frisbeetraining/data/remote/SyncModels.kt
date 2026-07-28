package com.example.frisbeetraining.data.remote

import com.example.frisbeetraining.data.local.entity.ExerciseSetEntity
import com.example.frisbeetraining.data.local.entity.GamificationEntity
import com.example.frisbeetraining.data.local.entity.HealthMetricEntity
import com.example.frisbeetraining.data.local.entity.NutritionEntity
import com.example.frisbeetraining.data.local.entity.WorkoutEntity

// This matches the exact JSON expected by our Node.js POST /push route
data class SyncPayload(
    val workouts: List<WorkoutEntity> = emptyList(),
    val sets: List<ExerciseSetEntity> = emptyList(),
    val healthMetrics: List<HealthMetricEntity> = emptyList(),
    val nutritionLogs: List<NutritionEntity> = emptyList(),
    val gamificationProfiles: List<GamificationEntity> = emptyList()
)

data class SyncPullResponse(
    val timestamp: String,
    val data: SyncPayload
)

data class SyncPushResponse(
    val success: Boolean,
    val timestamp: String
)