package com.example.frisbeetraining.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName
import java.util.Date

// FIX: Removed the unique index so recurring Google Calendar events don't crash SQLite!
@Entity(tableName = "calendar_events")
data class CalendarEventEntity(
    @PrimaryKey val id: String, // We will manually set this to be deterministic
    val nativeEventId: String,
    val title: String,
    @SerializedName("date") val eventDate: Date,
    val location: String?,
    val durationMinutes: Int?,
    val type: String,
    val createdAt: Date = Date(),
    val updatedAt: Date = Date(),
    val deletedAt: Date? = null
)