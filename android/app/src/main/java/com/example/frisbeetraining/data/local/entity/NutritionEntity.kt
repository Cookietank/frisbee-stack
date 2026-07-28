package com.example.frisbeetraining.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date
import java.util.UUID

@Entity(tableName = "nutrition_logs")
data class NutritionEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val nutritionDate: Date,
    val calories: Int?,
    val proteinGrams: Float?,
    val createdAt: Date = Date(),
    val updatedAt: Date = Date(),
    val deletedAt: Date? = null
)