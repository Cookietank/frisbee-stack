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
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class DailyHealthData(
    val date: LocalDate,
    val rhr: Int?,
    val sleepMinutes: Int?,
    val activeCalories: Int?
)

class HealthConnectManager(context: Context) {

    private val isAvailable = HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
    private val healthConnectClient by lazy { HealthConnectClient.getOrCreate(context) }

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

    // NEW: Pulls the last 14 days and groups the data by day!
    suspend fun syncHistoricalData(daysBack: Int = 14): List<DailyHealthData> {
        if (!isAvailable || !hasAllPermissions()) return emptyList()

        val endTime = Instant.now()
        val startTime = endTime.minus(daysBack.toLong(), ChronoUnit.DAYS)
        val timeRangeFilter = TimeRangeFilter.between(startTime, endTime)

        // Fetch all raw data for the last 14 days
        val rhrRecords = healthConnectClient.readRecords(ReadRecordsRequest(RestingHeartRateRecord::class, timeRangeFilter)).records
        val sleepRecords = healthConnectClient.readRecords(ReadRecordsRequest(SleepSessionRecord::class, timeRangeFilter)).records
        val calorieRecords = healthConnectClient.readRecords(ReadRecordsRequest(ActiveCaloriesBurnedRecord::class, timeRangeFilter)).records

        // Temporary bucketing classes
        class MutableDailyData(val date: LocalDate) {
            val rhrList = mutableListOf<Int>()
            var sleepMinutes = 0
            var calories = 0
        }
        val dailyDataMap = mutableMapOf<LocalDate, MutableDailyData>()

        // Group RHR
        rhrRecords.forEach { record ->
            val date = record.time.atZone(ZoneId.systemDefault()).toLocalDate()
            val data = dailyDataMap.getOrPut(date) { MutableDailyData(date) }
            data.rhrList.add(record.beatsPerMinute.toInt())
        }

        // Group Sleep
        sleepRecords.forEach { record ->
            val date = record.endTime.atZone(ZoneId.systemDefault()).toLocalDate()
            val data = dailyDataMap.getOrPut(date) { MutableDailyData(date) }
            data.sleepMinutes += ChronoUnit.MINUTES.between(record.startTime, record.endTime).toInt()
        }

        // Group Calories
        calorieRecords.forEach { record ->
            val date = record.endTime.atZone(ZoneId.systemDefault()).toLocalDate()
            val data = dailyDataMap.getOrPut(date) { MutableDailyData(date) }
            data.calories += record.energy.inKilocalories.toInt()
        }

        // Convert to finalized list
        return dailyDataMap.values.map {
            DailyHealthData(
                date = it.date,
                rhr = if (it.rhrList.isNotEmpty()) it.rhrList.average().toInt() else null,
                sleepMinutes = if (it.sleepMinutes > 0) it.sleepMinutes else null,
                activeCalories = if (it.calories > 0) it.calories else null
            )
        }.sortedByDescending { it.date }
    }
}