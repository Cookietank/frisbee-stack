package com.example.frisbeetraining.sensors

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Instant
import java.time.temporal.ChronoUnit

class HealthConnectManager(context: Context) {

    // Ensure Health Connect is actually installed on the phone
    private val isAvailable = HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
    private val healthConnectClient by lazy { HealthConnectClient.getOrCreate(context) }

    // The specific data points we need from the Pixel Watch
    val permissions = setOf(
        HealthPermission.getReadPermission(RestingHeartRateRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class)
    )

    suspend fun hasAllPermissions(): Boolean {
        if (!isAvailable) return false
        val granted = healthConnectClient.permissionController.getGrantedPermissions()
        return granted.containsAll(permissions)
    }

    suspend fun readYesterdayMetrics(): BiometricSummary? {
        if (!isAvailable || !hasAllPermissions()) return null

        // Look at the last 24 hours of data
        val endTime = Instant.now()
        val startTime = endTime.minus(24, ChronoUnit.HOURS)
        val timeRangeFilter = TimeRangeFilter.between(startTime, endTime)

        // 1. Read Resting Heart Rate
        val rhrRequest = ReadRecordsRequest(RestingHeartRateRecord::class, timeRangeFilter)
        val rhrResponse = healthConnectClient.readRecords(rhrRequest)
        val latestRhr = rhrResponse.records.lastOrNull()?.beatsPerMinute?.toInt()

        // 2. Read Sleep (Summing up total duration in minutes)
        val sleepRequest = ReadRecordsRequest(SleepSessionRecord::class, timeRangeFilter)
        val sleepResponse = healthConnectClient.readRecords(sleepRequest)
        val totalSleepMinutes = sleepResponse.records.sumOf {
            ChronoUnit.MINUTES.between(it.startTime, it.endTime)
        }.toInt()

        // 3. Read Active Calories (Summing up total burn)
        val calorieRequest = ReadRecordsRequest(ActiveCaloriesBurnedRecord::class, timeRangeFilter)
        val calorieResponse = healthConnectClient.readRecords(calorieRequest)
        val totalCalories = calorieResponse.records.sumOf {
            it.energy.inKilocalories
        }.toInt()

        return BiometricSummary(
            rhr = latestRhr,
            sleepMinutes = if (totalSleepMinutes > 0) totalSleepMinutes else null,
            activeCalories = if (totalCalories > 0) totalCalories else null
        )
    }
}

// Simple data class to hold the read values
data class BiometricSummary(
    val rhr: Int?,
    val sleepMinutes: Int?,
    val activeCalories: Int?
)