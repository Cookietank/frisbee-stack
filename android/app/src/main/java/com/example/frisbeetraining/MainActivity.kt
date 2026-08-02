package com.example.frisbeetraining

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.frisbeetraining.domain.DailyCoachWorker
import com.example.frisbeetraining.ui.calendar.CalendarScreen
import com.example.frisbeetraining.ui.gamification.GamificationScreen
import com.example.frisbeetraining.ui.logger.HistoryScreen
import com.example.frisbeetraining.ui.logger.MissionDetailScreen
import com.example.frisbeetraining.ui.schedule.ScheduleScreen
import com.example.frisbeetraining.ui.settings.SettingsScreen
import com.example.frisbeetraining.domain.DailyMission

import com.example.frisbeetraining.ui.targets.GoldenTargetsScreen
import com.example.frisbeetraining.ui.theme.FrisbeeTrainingTheme
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Removed enableEdgeToEdge() to fix top bar spacing issue

        // Initialize the periodic background coach
        val workManager = WorkManager.getInstance(this)
        val coachRequest = PeriodicWorkRequestBuilder<DailyCoachWorker>(4, TimeUnit.HOURS).build()
        workManager.enqueueUniquePeriodicWork(
            "DAILY_COACH",
            ExistingPeriodicWorkPolicy.KEEP,
            coachRequest,
        )

        setContent {
            FrisbeeTrainingTheme {
                var currentScreen by remember { mutableStateOf("home") }

                // Request push notification permissions on Android 13+
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val permissionLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.RequestPermission()
                    ) { }
                    LaunchedEffect(Unit) {
                        permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }
                }

                // Prevent physical back-button from closing the app unless on home screen
                if (currentScreen != "home") {
                    BackHandler { currentScreen = "home" }
                }

                Scaffold(
                    bottomBar = {
                        // Hide bottom navigation when actively logging a workout or in settings
                        if ((currentScreen != "logger") && (currentScreen != "settings")) {
                            NavigationBar {
                                NavigationBarItem(
                                    icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                                    label = { Text("Home", maxLines = 1) },
                                    selected = currentScreen == "home",
                                    onClick = { currentScreen = "home" }
                                )
                                NavigationBarItem(
                                    icon = { Icon(Icons.Default.Star, contentDescription = "Targets") },
                                    label = { Text("Targets", maxLines = 1) },
                                    selected = currentScreen == "targets",
                                    onClick = { currentScreen = "targets" }
                                )
                                NavigationBarItem(
                                    icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = "History") },
                                    label = { Text("History", maxLines = 1) },
                                    selected = currentScreen == "history",
                                    onClick = { currentScreen = "history" }
                                )
                                NavigationBarItem(
                                    icon = { Icon(Icons.Default.Favorite, contentDescription = "Health") },
                                    label = { Text("Health", maxLines = 1) },
                                    selected = currentScreen == "health",
                                    onClick = { currentScreen = "health" }
                                )
                                NavigationBarItem(
                                    icon = { Icon(Icons.Default.DateRange, contentDescription = "Calendar") },
                                    label = { Text("Calendar", maxLines = 1) }, // WAS: Schedule
                                    selected = currentScreen == "calendar",
                                    onClick = { currentScreen = "calendar" }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    // Main Routing Box
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        var activeMission by remember { mutableStateOf<com.example.frisbeetraining.domain.DailyMission?>(null) }
                        var activeExistingWorkout by remember { mutableStateOf<com.example.frisbeetraining.data.local.entity.WorkoutEntity?>(null) }
                        var activeIsToday by remember { mutableStateOf(true) } // <--- NEW STATE

                        when (currentScreen) {
                            "home" -> ScheduleScreen(
                                onOpenSettings = { currentScreen = "settings" },
                                onOpenMission = { mission, existingWk, isToday -> // <--- CATCH IT HERE
                                    activeMission = mission
                                    activeExistingWorkout = existingWk
                                    activeIsToday = isToday
                                    currentScreen = "mission_detail"
                                }
                            )
                            "mission_detail" -> activeMission?.let { mission ->
                                MissionDetailScreen(
                                    mission = mission,
                                    existingWorkout = activeExistingWorkout,
                                    isToday = activeIsToday, // <--- PASS IT DOWN
                                    onBackNav = { currentScreen = "home" }
                                )
                            }
                            "targets" -> GoldenTargetsScreen()
                            "history" -> HistoryScreen()
                            "health" -> GamificationScreen(onBackNav = { currentScreen = "home" })
                            "calendar" -> CalendarScreen()
                            "settings" -> SettingsScreen(onBackNav = { currentScreen = "home" })
                        }
                    }
                }
            }
        }
    }
}