package com.example.frisbeetraining.ui.logger

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.frisbeetraining.data.local.entity.ExerciseSetEntity
import com.example.frisbeetraining.domain.TrainingEngine
import java.util.Date
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutLoggerScreen(
    viewModel: WorkoutLoggerViewModel = viewModel(),
    onBackNav: () -> Unit
) {
    val context = LocalContext.current
    val mission = TrainingEngine.getTodaysMission()

    // State for overall RPE
    var rpeString by remember { mutableStateOf("5") }

    // State dictionary to hold the weight/reps user types in for each structured exercise
    // Key: Exercise Name, Value: Pair of (Weight String, Reps String)
    val exerciseInputs = remember { mutableStateMapOf<String, Pair<String, String>>() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Log: ${mission.title}", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Session RPE (1-10)", fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = rpeString,
                onValueChange = { rpeString = it },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            if (mission.exercises.isNotEmpty()) {
                Text("Structured Exercises", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)

                // Dynamically generate input fields based on the TrainingEngine template!
                mission.exercises.forEach { ex ->
                    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(ex.name, fontWeight = FontWeight.Bold)
                            Text("Target: ${ex.targetReps}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                                OutlinedTextField(
                                    value = exerciseInputs[ex.name]?.first ?: "",
                                    onValueChange = { exerciseInputs[ex.name] = Pair(it, exerciseInputs[ex.name]?.second ?: "") },
                                    label = { Text("Weight (kg)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = exerciseInputs[ex.name]?.second ?: "",
                                    onValueChange = { exerciseInputs[ex.name] = Pair(exerciseInputs[ex.name]?.first ?: "", it) },
                                    label = { Text("Reps Done") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                            }
                        }
                    }
                }
            } else {
                // If it's a field or rest day, no structured sets required!
                Text("No structured gym exercises today. Just log the RPE to mark it complete!", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    val rpe = rpeString.toIntOrNull() ?: 5

                    // Convert the user's text inputs into actual SQLite ExerciseSetEntity objects
                    val loggedSets = exerciseInputs.mapNotNull { (exName, inputPair) ->
                        val weight = inputPair.first.toFloatOrNull()
                        val reps = inputPair.second.toIntOrNull()
                        if (weight != null || reps != null) {
                            ExerciseSetEntity(
                                id = UUID.randomUUID().toString(),
                                workoutSessionId = "", // Assigned in the ViewModel later
                                exerciseName = exName,
                                weight = weight,
                                reps = reps,
                                durationSeconds = null,
                                createdAt = Date(),
                                updatedAt = Date()
                            )
                        } else null
                    }

                    viewModel.saveStructuredWorkout(mission, rpe, loggedSets)
                    Toast.makeText(context, "Mission Accomplished!", Toast.LENGTH_SHORT).show()
                    onBackNav()
                },
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Text("Complete Mission & Sync", style = MaterialTheme.typography.titleMedium)
            }

            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}