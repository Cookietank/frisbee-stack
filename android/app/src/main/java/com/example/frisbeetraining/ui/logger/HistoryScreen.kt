package com.example.frisbeetraining.ui.logger

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.frisbeetraining.data.local.entity.WorkoutEntity
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(viewModel: WorkoutLoggerViewModel = viewModel()) {
    val workouts by viewModel.activeWorkouts.collectAsState()

    var workoutToEdit by remember { mutableStateOf<WorkoutEntity?>(null) }
    var workoutToDelete by remember { mutableStateOf<WorkoutEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0.dp),
                title = { Text("Gym Log History", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (workouts.isEmpty()) {
                item {
                    Text(
                        "No workouts logged yet.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(workouts) { w ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // DYNAMIC ICON SELECTOR
                                val icon = when {
                                    w.name.contains("Lower", ignoreCase = true) || w.name.contains("Power", ignoreCase = true) -> Icons.Default.FitnessCenter
                                    w.name.contains("Track", ignoreCase = true) || w.name.contains("Field", ignoreCase = true) -> Icons.AutoMirrored.Filled.DirectionsRun
                                    w.name.contains("Recovery", ignoreCase = true) -> Icons.Default.Healing
                                    w.name.contains("Tournament", ignoreCase = true) || w.name.contains("Match", ignoreCase = true) -> Icons.Default.EmojiEvents
                                    else -> Icons.AutoMirrored.Filled.Assignment
                                }

                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                            shape = MaterialTheme.shapes.medium
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        icon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        w.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "Phase ${w.phase} | RPE ${w.rpe}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    val df = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                                    Text(
                                        df.format(w.workoutDate),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                Row {
                                    IconButton(onClick = { workoutToEdit = w }) {
                                        Icon(
                                            Icons.Default.Edit,
                                            "Edit",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = { workoutToDelete = w }) {
                                        Icon(
                                            Icons.Default.Delete,
                                            "Delete",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                            if (!w.notes.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = w.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // --- EDIT DIALOG ---
    workoutToEdit?.let { w ->
        var editName by remember { mutableStateOf(w.name) }
        var editPhase by remember { mutableStateOf(w.phase.toString()) }
        var editRpe by remember { mutableStateOf(w.rpe?.toString() ?: "") }
        var editNotes by remember { mutableStateOf(w.notes ?: "") }

        AlertDialog(
            onDismissRequest = { workoutToEdit = null },
            title = { Text("Edit Workout") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = editPhase,
                        onValueChange = { editPhase = it },
                        label = { Text("Phase") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = editRpe,
                        onValueChange = { editRpe = it },
                        label = { Text("RPE") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = editNotes,
                        onValueChange = { editNotes = it },
                        label = { Text("Notes") }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateWorkout(
                        w,
                        editName,
                        editPhase.toIntOrNull() ?: 1,
                        editRpe.toIntOrNull() ?: 5,
                        editNotes
                    )
                    workoutToEdit = null
                }) { Text("Save Changes") }
            },
            dismissButton = { TextButton(onClick = { workoutToEdit = null }) { Text("Cancel") } }
        )
    }

    // --- DELETE DIALOG ---
    workoutToDelete?.let { w ->
        AlertDialog(
            onDismissRequest = { workoutToDelete = null },
            title = { Text("Delete Workout?") },
            text = { Text("Are you sure you want to delete '${w.name}'? This will sync to the server.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteWorkout(w)
                        workoutToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { workoutToDelete = null }) { Text("Cancel") } }
        )
    }
}
