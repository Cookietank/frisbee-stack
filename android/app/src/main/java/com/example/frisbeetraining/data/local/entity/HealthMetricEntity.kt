package com.example.frisbeetraining.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName
import java.util.Date
import java.util.UUID

@Entity(tableName = "health_metrics")
data class HealthMetricEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),

    @SerializedName("date")  // <--- ADD THIS
    val metricDate: Date,

    val restingHeartRate: Int?,
    val sleepMinutes: Int?,
    val activeCalories: Int?,
    val createdAt: Date = Date(),
    val updatedAt: Date = Date(),
    val deletedAt: Date? = null
)