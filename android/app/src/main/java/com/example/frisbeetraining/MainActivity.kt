package com.example.frisbeetraining

import android.os.Bundle
import androidx.activity.ComponentActivity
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
import com.example.frisbeetraining.ui.theme.FrisbeeTrainingTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            FrisbeeTrainingTheme {
                // Navigation state (schedule, logger, or gamification)
                var currentScreen by remember { mutableStateOf("schedule") }

                Box(modifier = Modifier.fillMaxSize()) {

                    // Show the active screen
                    when (currentScreen) {
                        "schedule" -> ScheduleScreen()
                        "logger" -> WorkoutLoggerScreen(onBackNav = { currentScreen = "schedule" })
                        "gamification" -> GamificationScreen(onBackNav = { currentScreen = "schedule" })
                    }

                    // Floating buttons at the bottom of the main schedule screen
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
                            ) {
                                Text("Log Workout")
                            }

                            Button(
                                onClick = { currentScreen = "gamification" },
                                modifier = Modifier.weight(1f).height(56.dp)
                            ) {
                                Text("Nutrition & XP")
                            }
                        }
                    }
                }
            }
        }
    }
}