package com.example.frisbeetraining.ui.targets

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.*
import com.example.frisbeetraining.data.local.AppDatabase
import com.example.frisbeetraining.data.local.entity.GoldenTargetEntity
import com.example.frisbeetraining.data.sync.SyncWorker
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Date
import java.util.UUID

class GoldenTargetsViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.getDatabase(application).frisbeeDao()
    private val workManager = WorkManager.getInstance(application)

    val targets: StateFlow<List<GoldenTargetEntity>> = dao.getAllGoldenTargets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveTarget(metricId: String, value: Float) {
        viewModelScope.launch {
            // Find existing target so we overwrite it instead of duplicating
            val existing = dao.getAllGoldenTargets().firstOrNull()?.find { it.metricId == metricId }

            val entity = GoldenTargetEntity(
                id = existing?.id ?: UUID.randomUUID().toString(),
                metricId = metricId,
                value = value,
                targetDate = Date(),
                updatedAt = Date()
            )
            dao.upsertGoldenTarget(entity)
            triggerSync()
        }
    }

    private fun triggerSync() {
        val syncConstraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val syncRequest = OneTimeWorkRequestBuilder<SyncWorker>().setConstraints(syncConstraints).build()
        workManager.enqueueUniqueWork("MASTER_SYNC_JOB", ExistingWorkPolicy.REPLACE, syncRequest)
    }
}