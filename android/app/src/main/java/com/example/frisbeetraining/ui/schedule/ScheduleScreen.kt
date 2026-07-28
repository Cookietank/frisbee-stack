package com.example.frisbeetraining.ui.schedule

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.frisbeetraining.sensors.HealthConnectManager
import com.example.frisbeetraining.ui.logger.WorkoutLoggerViewModel
import kotlinx.coroutines.launch

data class TrainingPhase(
    val phaseNumber: Int,
    val title: String,
    val dates: String,
    val goal: String,
    val isCurrent: Boolean = false
)

val macrocycles = listOf(
    TrainingPhase(1, "Force Base & Tissue Resilience", "Oct - Dec (Michaelmas)", "Build structural tolerance for heavy indoor cutting and eccentric braking strength.", isCurrent = true),
    TrainingPhase(2, "Max Strength & Raw Velocity", "Dec - Jan (Xmas Vac)", "Absolute strength peak and max velocity speed mechanics. No academic load."),
    TrainingPhase(3, "Explosive Power & COD", "Jan - Mar (Hilary)", "Convert raw strength into RFD. Focus on 45° and 90° plant-and-cut mechanics."),
    TrainingPhase(4, "RSA & Power Endurance", "Mar - Apr (Easter Vac)", "Condition the body to repeat explosive efforts without accumulating debilitating fatigue."),
    TrainingPhase(5, "Peak In-Season Readiness", "Apr - Jun (Trinity / BUCS)", "Maximum freshness, technical execution, injury avoidance."),
    TrainingPhase(6, "Off-Season Rebuild", "Jun - Sep (Summer Vac)", "Address asymmetries, heal micro-traumas, build up to GB late-year trials.")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
    viewModel: WorkoutLoggerViewModel = viewModel()
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val healthConnectManager = remember { HealthConnectManager(context) }

    // State to track if we need to show the manual sync button
    var permissionsGranted by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        if (granted.containsAll(healthConnectManager.permissions)) {
            permissionsGranted = true
            coroutineScope.launch {
                val data = healthConnectManager.readYesterdayMetrics()
                if (data != null) {
                    viewModel.saveHealthMetrics(data.rhr, data.sleepMinutes, data.activeCalories)
                    Toast.makeText(context, "Pixel Watch Data Auto-Synced!", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            Toast.makeText(context, "Permission denied by user.", Toast.LENGTH_SHORT).show()
        }
    }

    // AUTO-SYNC ON LAUNCH
    // This fires silently in the background every time you open the app!
    LaunchedEffect(Unit) {
        if (healthConnectManager.hasAllPermissions()) {
            permissionsGranted = true
            val data = healthConnectManager.readYesterdayMetrics()
            if (data != null) {
                viewModel.saveHealthMetrics(data.rhr, data.sleepMinutes, data.activeCalories)
                // Note: We don't show a Toast here to keep the UX clean, it just quietly syncs!
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("GB U24 Pathway", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background
        ) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                // Only show this button if permissions aren't granted yet!
                if (!permissionsGranted) {
                    item {
                        Button(
                            onClick = {
                                permissionLauncher.launch(healthConnectManager.permissions)
                            },
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                        ) {
                            Text("Authorize Pixel Watch Sync", style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                item {
                    Text(
                        text = "52-Week Macrocycles",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                items(macrocycles) { phase ->
                    PhaseCard(phase = phase)
                }

                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
    }
}

@Composable
fun PhaseCard(phase: TrainingPhase) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = if (phase.isCurrent) 8.dp else 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (phase.isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "PHASE ${phase.phaseNumber}: ${phase.title}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (phase.isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = phase.dates,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = phase.goal,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}