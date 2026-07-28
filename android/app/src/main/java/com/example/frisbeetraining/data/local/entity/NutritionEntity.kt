package com.example.frisbeetraining.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName
import java.util.Date
import java.util.UUID

@Entity(tableName = "nutrition_logs")
data class NutritionEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),

    @SerializedName("date")  // <--- ADD THIS
    val nutritionDate: Date,

    val calories: Int?,
    val proteinGrams: Float?,
    val createdAt: Date = Date(),
    val updatedAt: Date = Date(),
    val deletedAt: Date? = null
)