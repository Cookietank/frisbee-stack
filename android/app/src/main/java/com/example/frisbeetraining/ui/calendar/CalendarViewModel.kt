package com.example.frisbeetraining.ui.calendar

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.*
import com.example.frisbeetraining.data.local.AppDatabase
import com.example.frisbeetraining.data.local.entity.CalendarEventEntity
import com.example.frisbeetraining.data.sync.SyncWorker
import com.example.frisbeetraining.domain.CalendarEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import java.time.ZoneId
import java.util.Date
import java.util.UUID

class CalendarViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.getDatabase(application).frisbeeDao()
    private val workManager = WorkManager.getInstance(application)

    val dbEvents: StateFlow<List<CalendarEventEntity>> = dao.getAllCalendarEvents()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Changed to suspend so we can safely wait for it to finish!
    suspend fun syncNativeCalendar(context: Context) {
        withContext(Dispatchers.IO) {
            try {
                val nativeEvents = CalendarEngine.fetchUpcomingFrisbeeEvents(context)
                val existingEvents = dao.getCalendarEventsSnapshot()

                val entitiesToSave = mutableListOf<CalendarEventEntity>()
                val nativeDeterministicIds = mutableListOf<String>()

                // 1. Process active events from the native calendar
                nativeEvents.forEach { ne ->
                    val deterministicId = "${ne.id}_${ne.date.toEpochDay()}"
                    nativeDeterministicIds.add(deterministicId)

                    val existing = existingEvents.find { it.id == deterministicId }

                    entitiesToSave.add(
                        CalendarEventEntity(
                            id = existing?.id ?: deterministicId,
                            nativeEventId = ne.id.toString(),
                            title = ne.title,
                            eventDate = Date.from(ne.date.atStartOfDay(ZoneId.systemDefault()).toInstant()),
                            location = ne.location,
                            durationMinutes = ne.durationMinutes,
                            type = ne.type.name,
                            updatedAt = Date(),
                            deletedAt = null // Ensure it is marked active!
                        )
                    )
                }

                // 2. GHOSTBUSTER: Find events in SQLite that are no longer in Google Calendar!
                val staleEvents = existingEvents.filter { it.deletedAt == null && it.id !in nativeDeterministicIds }

                staleEvents.forEach { stale ->
                    entitiesToSave.add(
                        stale.copy(
                            updatedAt = Date(),
                            deletedAt = Date() // SOFT DELETE THE GHOST!
                        )
                    )
                }

                if (entitiesToSave.isNotEmpty()) {
                    dao.upsertCalendarEvents(entitiesToSave)
                    triggerSync()
                }

            } catch (e: Exception) {
                val prefs = context.getSharedPreferences("frisbee_settings", Context.MODE_PRIVATE)
                prefs.edit().putString("LAST_SYNC_ERROR", "Calendar Save Error: ${e.message}").apply()
            }
        }
    }

    private fun triggerSync() {
        val syncConstraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val syncRequest = OneTimeWorkRequestBuilder<SyncWorker>().setConstraints(syncConstraints).build()
        workManager.enqueueUniqueWork("MASTER_SYNC_JOB", ExistingWorkPolicy.APPEND_OR_REPLACE, syncRequest)    }
}