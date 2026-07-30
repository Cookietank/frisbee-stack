package com.example.frisbeetraining.ui.gamification

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.frisbeetraining.data.local.AppDatabase
import com.example.frisbeetraining.data.local.entity.GamificationEntity
import com.example.frisbeetraining.data.local.entity.HealthMetricEntity
import com.example.frisbeetraining.data.local.entity.NutritionEntity
import com.example.frisbeetraining.data.sync.SyncWorker
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Date
import java.util.UUID

class GamificationViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.getDatabase(application).frisbeeDao()
    private val workManager = WorkManager.getInstance(application)

    val gamificationProfile: StateFlow<GamificationEntity?> = dao.getGamificationProfile()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Pull the last 7 days of watch data for sports science analysis
    val recentHealthMetrics: StateFlow<List<HealthMetricEntity>> = dao.getRecentHealthMetrics()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            if (dao.getGamificationProfile().firstOrNull() == null) {
                dao.upsertGamification(GamificationEntity())
            }
        }
    }

    fun logNutritionAndGainXp(calories: Int?, protein: Float?) {
        viewModelScope.launch {
            val newNutrition = NutritionEntity(
                id = UUID.randomUUID().toString(),
                nutritionDate = Date(),
                calories = calories,
                proteinGrams = protein
            )
            dao.upsertNutrition(newNutrition)

            val currentProfile = dao.getGamificationProfile().firstOrNull() ?: GamificationEntity()

            // Baseline XP for logging
            var xpReward = 50

            // BONUS XP: GB U24 Protein Target (1.8g - 2.2g per kg).
            // Assuming ~75kg athlete, target is ~150g+ protein.
            if (protein != null && protein >= 150f) {
                xpReward += 100
            }

            val newXp = currentProfile.currentXp + xpReward
            val newLevel = (newXp / 1000) + 1

            val updatedProfile = currentProfile.copy(
                currentXp = newXp,
                currentLevel = newLevel,
                lastActiveDate = Date(),
                updatedAt = Date()
            )

            dao.upsertGamification(updatedProfile)
            triggerSync()
        }
    }

    private fun triggerSync() {
        val syncConstraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val syncRequest = OneTimeWorkRequestBuilder<SyncWorker>().setConstraints(syncConstraints).build()
        workManager.enqueueUniqueWork("MASTER_SYNC_JOB", ExistingWorkPolicy.APPEND_OR_REPLACE, syncRequest)
    }
}