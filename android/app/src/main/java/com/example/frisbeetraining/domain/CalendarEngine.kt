package com.example.frisbeetraining.domain

import android.content.Context
import android.provider.CalendarContract
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

enum class EventType { TOURNAMENT, TRIAL, GAME, TRAINING, OTHER }

data class FrisbeeEvent(
    val id: Long,
    val title: String,
    val date: LocalDate,
    val daysAway: Int,
    val location: String?,
    val durationMinutes: Int?,
    val type: EventType
)

object CalendarEngine {

    fun fetchUpcomingFrisbeeEvents(context: Context): List<FrisbeeEvent> {
        val events = mutableListOf<FrisbeeEvent>()

        val projection = arrayOf(
            CalendarContract.Events._ID,
            CalendarContract.Events.TITLE,
            CalendarContract.Events.DTSTART,
            CalendarContract.Events.DTEND,
            CalendarContract.Events.EVENT_LOCATION
        )

        val now = System.currentTimeMillis()
        // Look up to 1 year ahead so we never miss a major tournament
        val oneYearLater = now + (365L * 24 * 60 * 60 * 1000)

        val selection = "${CalendarContract.Events.DTSTART} >= ? AND ${CalendarContract.Events.DTSTART} <= ?"
        val selectionArgs = arrayOf(now.toString(), oneYearLater.toString())

        try {
            context.contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                "${CalendarContract.Events.DTSTART} ASC"
            )?.use { cursor ->
                val idIndex = cursor.getColumnIndexOrThrow(CalendarContract.Events._ID)
                val titleIndex = cursor.getColumnIndexOrThrow(CalendarContract.Events.TITLE)
                val dtStartIndex = cursor.getColumnIndexOrThrow(CalendarContract.Events.DTSTART)
                val dtEndIndex = cursor.getColumnIndexOrThrow(CalendarContract.Events.DTEND)
                val locIndex = cursor.getColumnIndexOrThrow(CalendarContract.Events.EVENT_LOCATION)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idIndex)
                    val title = cursor.getString(titleIndex) ?: ""
                    val dtStart = cursor.getLong(dtStartIndex)
                    val dtEnd = cursor.getLong(dtEndIndex)
                    val location = cursor.getString(locIndex)

                    val titleLower = title.lowercase()

                    val type = when {
                        titleLower.contains("tournament") || titleLower.contains("tourney") -> EventType.TOURNAMENT
                        titleLower.contains("trial") -> EventType.TRIAL
                        titleLower.contains("bucs") || titleLower.contains("game") || titleLower.contains("match") -> EventType.GAME
                        titleLower.contains("training") || titleLower.contains("practice") -> EventType.TRAINING
                        else -> EventType.OTHER
                    }

                    // Only process if it's a frisbee event
                    if (type != EventType.OTHER || titleLower.contains("frisbee")) {
                        val eventDate = Instant.ofEpochMilli(dtStart).atZone(ZoneId.systemDefault()).toLocalDate()
                        val daysAway = ChronoUnit.DAYS.between(LocalDate.now(), eventDate).toInt()

                        val duration = if (dtEnd > dtStart) ((dtEnd - dtStart) / 60000).toInt() else null

                        if (daysAway >= 0) {
                            // Infinite horizon for Tournaments and Trials. 30 days for regular games/training.
                            if ((type == EventType.TOURNAMENT || type == EventType.TRIAL) || daysAway <= 30) {
                                events.add(
                                    FrisbeeEvent(id, title, eventDate, daysAway, location, duration, type)
                                )
                            }
                        }
                    }
                }
            }
        } catch (e: SecurityException) {
            return emptyList()
        }

        return events.distinctBy { it.title + it.date.toString() }.sortedBy { it.daysAway }
    }
}