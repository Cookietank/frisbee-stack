package com.example.frisbeetraining.domain

import com.example.frisbeetraining.data.local.entity.HealthMetricEntity

enum class ReadinessLevel { PRIME, NORMAL, FATIGUED, HIGH_RISK, UNKNOWN }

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

        return if (sleepHours > 0 && sleepHours < 6.5) {
            ReadinessLevel.HIGH_RISK
        } else if (rhrSpike >= 5.0) {
            ReadinessLevel.FATIGUED
        } else if (sleepHours >= 8.0) {
            ReadinessLevel.PRIME
        } else {
            ReadinessLevel.NORMAL
        }
    }
}