package com.example.frisbeetraining.ui.gamification

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.frisbeetraining.data.local.AppDatabase
import com.example.frisbeetraining.data.local.entity.GamificationEntity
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

    // Expose the profile to the UI as a StateFlow
    val gamificationProfile: StateFlow<GamificationEntity?> = dao.getGamificationProfile()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        // Ensure a profile exists when the app starts
        viewModelScope.launch {
            if (dao.getGamificationProfile().firstOrNull() == null) {
                dao.upsertGamification(GamificationEntity())
            }
        }
    }

    fun logNutritionAndGainXp(calories: Int?, protein: Float?) {
        viewModelScope.launch {
            // 1. Log the Nutrition
            val nutritionId = UUID.randomUUID().toString()
            val newNutrition = NutritionEntity(
                id = nutritionId,
                nutritionDate = Date(),
                calories = calories,
                proteinGrams = protein
            )
            dao.upsertNutrition(newNutrition)

            // 2. Award XP (Gamification Logic)
            val currentProfile = dao.getGamificationProfile().firstOrNull() ?: GamificationEntity()

            val xpReward = 50 // 50 XP for logging a meal
            val newXp = currentProfile.currentXp + xpReward

            // Level up every 1000 XP
            val newLevel = (newXp / 1000) + 1

            val updatedProfile = currentProfile.copy(
                currentXp = newXp,
                currentLevel = newLevel,
                lastActiveDate = Date(),
                updatedAt = Date()
            )

            dao.upsertGamification(updatedProfile)

            // 3. Trigger Sync
            triggerSync()
        }
    }

    private fun triggerSync() {
        val syncConstraints = androidx.work.Constraints.Builder()
            .setRequiredNetworkType(androidx.work.NetworkType.CONNECTED)
            .build()

        val syncRequest = androidx.work.OneTimeWorkRequestBuilder<com.example.frisbeetraining.data.sync.SyncWorker>()
            .setConstraints(syncConstraints)
            .build()

        // FIX: Replaces anonymous enqueues with a single named unique job
        workManager.enqueueUniqueWork("MASTER_SYNC_JOB", androidx.work.ExistingWorkPolicy.REPLACE, syncRequest)
    }
}