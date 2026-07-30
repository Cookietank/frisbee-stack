package com.example.frisbeetraining.domain

import com.example.frisbeetraining.data.local.entity.HealthMetricEntity
import kotlin.math.roundToInt

enum class ReadinessLevel { PRIME, NORMAL, FATIGUED, HIGH_RISK, UNKNOWN }

data class MacroTarget(val calories: Int, val proteinGrams: Int, val advice: String)

object SportsScienceEngine {

    fun evaluateReadiness(recentMetrics: List<HealthMetricEntity>): ReadinessLevel {
        if (recentMetrics.isEmpty()) return ReadinessLevel.UNKNOWN

        val today = recentMetrics.first()
        val previousDays = recentMetrics.drop(1)

        val sleepHours = (today.sleepMinutes ?: 0) / 60.0f

        val validPreviousRhr = previousDays.mapNotNull { it.restingHeartRate }
        val baselineRhr = if (validPreviousRhr.isNotEmpty()) validPreviousRhr.average() else (today.restingHeartRate?.toDouble() ?: 60.0)

        val todayRhr = today.restingHeartRate?.toDouble() ?: baselineRhr
        val rhrSpike = todayRhr - baselineRhr

        return if ((sleepHours > 0) && (sleepHours < 6.5)) {
            ReadinessLevel.HIGH_RISK
        } else if (rhrSpike >= 5.0) {
            ReadinessLevel.FATIGUED
        } else if (sleepHours >= 8.0) {
            ReadinessLevel.PRIME
        } else {
            ReadinessLevel.NORMAL
        }
    }

    // Dynamic Macronutrient Cycling based on the day's physical output
    fun getDailyMacroTargets(missionType: MissionType, bodyWeightKg: Float = 75f): MacroTarget {
        return when (missionType) {
            MissionType.TEAM_TRAINING, MissionType.FIELD -> MacroTarget(
                calories = 3200,
                proteinGrams = (bodyWeightKg * 2.0f).roundToInt(),
                advice = "High output day. Prioritize carbohydrates pre- and post-session to fuel repeat sprint ability.",
            )
            MissionType.GYM -> MacroTarget(
                calories = 3000,
                proteinGrams = (bodyWeightKg * 2.2f).roundToInt(),
                advice = "Tissue breakdown day. Elite protein intake required for muscle protein synthesis (MPS)."
            )
            MissionType.RECOVERY -> MacroTarget(
                calories = 2700,
                proteinGrams = (bodyWeightKg * 1.8f).roundToInt(),
                advice = "Maintenance calories. Slightly higher healthy fats, drop the carbs."
            )
            MissionType.TOURNAMENT -> MacroTarget(
                calories = 3800,
                proteinGrams = (bodyWeightKg * 2.0f).roundToInt(),
                advice = "GAME DAY. Maximum carbohydrate load. Hydrate aggressively."
            )
        }
    }
}