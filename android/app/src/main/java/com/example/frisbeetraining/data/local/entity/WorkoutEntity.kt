package com.example.frisbeetraining.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName
import java.util.Date
import java.util.UUID

@Entity(tableName = "workout_sessions")
data class WorkoutEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val phase: Int,
    val name: String,

    @SerializedName("date")  // <--- ADD THIS
    val workoutDate: Date,

    val rpe: Int?,
    val notes: String?,
    val createdAt: Date = Date(),
    val updatedAt: Date = Date(),
    val deletedAt: Date? = null
)