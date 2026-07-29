package com.example.frisbeetraining.domain

import android.content.Context
import android.provider.CalendarContract
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class FrisbeeEvent(
    val title: String,
    val date: LocalDate,
    val daysAway: Int
)

object CalendarEngine {

    // Keywords the app looks for in your local Android calendar
    private val FRISBEE_KEYWORDS = listOf("bucs", "tournament", "trial", "frisbee", "training", "game", "match")

    fun fetchUpcomingFrisbeeEvents(context: Context): List<FrisbeeEvent> {
        val events = mutableListOf<FrisbeeEvent>()

        // The columns we want from the phone's calendar database
        val projection = arrayOf(
            CalendarContract.Events.TITLE,
            CalendarContract.Events.DTSTART
        )

        val now = System.currentTimeMillis()
        val thirtyDaysLater = now + (30L * 24 * 60 * 60 * 1000)

        // Filter: Only events happening between right now and 30 days from now
        val selection = "${CalendarContract.Events.DTSTART} >= ? AND ${CalendarContract.Events.DTSTART} <= ?"
        val selectionArgs = arrayOf(now.toString(), thirtyDaysLater.toString())

        try {
            // Query the phone's native calendar provider
            context.contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                "${CalendarContract.Events.DTSTART} ASC"
            )?.use { cursor ->
                val titleIndex = cursor.getColumnIndexOrThrow(CalendarContract.Events.TITLE)
                val dtStartIndex = cursor.getColumnIndexOrThrow(CalendarContract.Events.DTSTART)

                while (cursor.moveToNext()) {
                    val title = cursor.getString(titleIndex) ?: ""
                    val dtStart = cursor.getLong(dtStartIndex)

                    // Check if it matches our Frisbee keywords
                    val isFrisbeeRelated = FRISBEE_KEYWORDS.any { title.lowercase().contains(it) }

                    if (isFrisbeeRelated) {
                        val eventDate = Instant.ofEpochMilli(dtStart).atZone(ZoneId.systemDefault()).toLocalDate()
                        val daysAway = ChronoUnit.DAYS.between(LocalDate.now(), eventDate).toInt()

                        if (daysAway >= 0) {
                            events.add(FrisbeeEvent(title, eventDate, daysAway))
                        }
                    }
                }
            }
        } catch (e: SecurityException) {
            // This happens if the user hasn't granted the READ_CALENDAR permission yet
            return emptyList()
        }

        // Remove duplicates and sort by soonest
        return events.distinctBy { it.title + it.date.toString() }.sortedBy { it.daysAway }
    }
}