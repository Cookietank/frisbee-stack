package com.example.frisbeetraining.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.Date
import java.util.UUID

@Entity(
    tableName = "exercise_sets",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutSessionId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("workoutSessionId")],
)
data class ExerciseSetEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val workoutSessionId: String,
    val exerciseName: String,
    val weight: Float?,
    val reps: Int?,
    val durationSeconds: Int?,
    val createdAt: Date = Date(),
    val updatedAt: Date = Date(),
    val deletedAt: Date? = null,
)