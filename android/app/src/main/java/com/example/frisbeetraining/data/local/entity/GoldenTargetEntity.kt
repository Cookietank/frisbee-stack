package com.example.frisbeetraining.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName
import java.util.Date
import java.util.UUID

@Entity(tableName = "golden_targets", indices = [Index(value = ["metricId"], unique = true)])
data class GoldenTargetEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val metricId: String,
    val value: Float,
    @SerializedName("date") val targetDate: Date = Date(),
    val createdAt: Date = Date(),
    val updatedAt: Date = Date(),
    val deletedAt: Date? = null
)