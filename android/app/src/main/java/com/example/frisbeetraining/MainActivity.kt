package com.example.frisbeetraining

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.frisbeetraining.ui.gamification.GamificationScreen
import com.example.frisbeetraining.ui.logger.WorkoutLoggerScreen
import com.example.frisbeetraining.ui.schedule.ScheduleScreen
import com.example.frisbeetraining.ui.settings.SettingsScreen
import com.example.frisbeetraining.ui.theme.FrisbeeTrainingTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            FrisbeeTrainingTheme {
                var currentScreen by remember { mutableStateOf("schedule") }

                // Intercept the physical back swipe to prevent app closure!
                if (currentScreen != "schedule") {
                    BackHandler { currentScreen = "schedule" }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    when (currentScreen) {
                        "schedule" -> ScheduleScreen(onOpenSettings = { currentScreen = "settings" })
                        "logger" -> WorkoutLoggerScreen(onBackNav = { currentScreen = "schedule" })
                        "gamification" -> GamificationScreen(onBackNav = { currentScreen = "schedule" })
                        "settings" -> SettingsScreen(onBackNav = { currentScreen = "schedule" })
                    }

                    if (currentScreen == "schedule") {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Button(
                                onClick = { currentScreen = "logger" },
                                modifier = Modifier.weight(1f).height(56.dp)
                            ) { Text("Log Workout") }

                            Button(
                                onClick = { currentScreen = "gamification" },
                                modifier = Modifier.weight(1f).height(56.dp)
                            ) { Text("Nutrition & XP") }
                        }
                    }
                }
            }
        }
    }
}