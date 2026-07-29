package com.example.frisbeetraining.ui.targets

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

data class BenchmarkTarget(
    val id: String,
    val name: String,
    val gbTargetStr: String,
    val isLowerBetter: Boolean,
    val targetValue: Float
)

val gbBenchmarks = listOf(
    BenchmarkTarget("vert", "Vertical Jump", "> 28 inches", false, 28f),
    BenchmarkTarget("sprint", "30m Sprint", "< 4.10s", true, 4.10f),
    BenchmarkTarget("pro_agility", "Pro-Agility (5-10-5)", "< 4.40s", true, 4.40f),
    BenchmarkTarget("shuttle", "155s Shuttle", "< 135s", true, 135f)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoldenTargetsScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("frisbee_benchmarks", Context.MODE_PRIVATE) }

    // State to force UI recomposition when values update
    var refreshTrigger by remember { mutableStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0.dp),
                title = { Text("GB Golden Targets", fontWeight = FontWeight.Bold) },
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
            Text("Benchmark Testing", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleLarge)
            Text("These are the absolute physical standards expected by the GB U24 Selectors.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
            Spacer(modifier = Modifier.height(8.dp))

            gbBenchmarks.forEach { benchmark ->
                // Read current PB from SharedPreferences
                val currentPbStr = prefs.getString(benchmark.id, "") ?: ""
                var inputVal by remember(refreshTrigger) { mutableStateOf(currentPbStr) }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(benchmark.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            Text("Target: ${benchmark.gbTargetStr}", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = inputVal,
                                onValueChange = { inputVal = it },
                                label = { Text("Current PB") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            Button(
                                onClick = {
                                    prefs.edit().putString(benchmark.id, inputVal).apply()
                                    refreshTrigger++ // Force UI update
                                },
                                modifier = Modifier.padding(top = 8.dp)
                            ) {
                                Text("Save")
                            }
                        }

                        // Progress Indicator
                        val currentVal = inputVal.toFloatOrNull()
                        if (currentVal != null) {
                            Spacer(modifier = Modifier.height(12.dp))

                            val isPassing = if (benchmark.isLowerBetter) currentVal <= benchmark.targetValue else currentVal >= benchmark.targetValue

                            // Simple math for progress bar (cap between 0.0 and 1.0)
                            val progress = if (benchmark.isLowerBetter) {
                                (benchmark.targetValue / currentVal).coerceIn(0f, 1f)
                            } else {
                                (currentVal / benchmark.targetValue).coerceIn(0f, 1f)
                            }

                            Text(
                                text = if (isPassing) "✅ ELITE STANDARD MET" else "Keep pushing.",
                                color = if (isPassing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium
                            )
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth().height(8.dp).padding(top = 4.dp),
                                color = if (isPassing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(80.dp)) // Leave room for Bottom Nav
        }
    }
}