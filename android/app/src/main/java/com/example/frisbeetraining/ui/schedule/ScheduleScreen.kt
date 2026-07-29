package com.example.frisbeetraining.ui.schedule

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.example.frisbeetraining.data.sync.SyncPrefs
import com.example.frisbeetraining.data.sync.SyncWorker
import com.example.frisbeetraining.sensors.HealthConnectManager
import com.example.frisbeetraining.ui.logger.WorkoutLoggerViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class TrainingPhase(val phaseNumber: Int, val title: String, val dates: String, val goal: String, val isCurrent: Boolean = false)

val macrocycles = listOf(
    TrainingPhase(1, "Force Base & Tissue Resilience", "Oct - Dec", "Build structural tolerance for heavy indoor cutting and eccentric braking strength.", isCurrent = true),
    TrainingPhase(2, "Max Strength & Raw Velocity", "Dec - Jan", "Absolute strength peak and max velocity speed mechanics. No academic load."),
    TrainingPhase(3, "Explosive Power & COD", "Jan - Mar", "Convert raw strength into RFD. Focus on plant-and-cut mechanics."),
    TrainingPhase(4, "RSA & Power Endurance", "Mar - Apr", "Condition the body to repeat explosive efforts without accumulating debilitating fatigue.")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
    viewModel: WorkoutLoggerViewModel = viewModel(),
    onOpenSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val healthConnectManager = remember { HealthConnectManager(context) }
    val prefs = remember { SyncPrefs(context) }
    val workManager = remember { WorkManager.getInstance(context) }

    // 1. LIVE NETWORK INDICATOR
    val workInfos by workManager.getWorkInfosForUniqueWorkFlow("MASTER_SYNC_JOB").collectAsState(initial = emptyList())
    val activeSync = workInfos.firstOrNull()

    var syncStatusText by remember { mutableStateOf("Idle") }
    LaunchedEffect(activeSync?.state) {
        syncStatusText = when (activeSync?.state) {
            WorkInfo.State.ENQUEUED -> "Waiting for Network..."
            WorkInfo.State.RUNNING -> "Syncing..."
            WorkInfo.State.SUCCEEDED -> "Sync Complete!"
            WorkInfo.State.FAILED -> "Sync Failed"
            else -> "Idle"
        }
    }

    // 2. LIVE SYNC TIME LISTENER
    var lastSyncTimestamp by remember { mutableStateOf(prefs.getLastSyncTimestamp()) }
    var lastSyncDisplay by remember { mutableStateOf("Checking...") }

    val listener = remember {
        android.content.SharedPreferences.OnSharedPreferenceChangeListener { sharedPrefs, key ->
            if (key == "LAST_SYNC_TIME") {
                lastSyncTimestamp = sharedPrefs.getString(key, "1970-01-01T00:00:00.000Z") ?: "1970-01-01T00:00:00.000Z"
            }
        }
    }

    DisposableEffect(context) {
        prefs.prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    LaunchedEffect(lastSyncTimestamp) {
        if (lastSyncTimestamp.startsWith("1970")) {
            lastSyncDisplay = "Never Synced"
        } else {
            try {
                val formatter = DateTimeFormatter.ofPattern("MMM dd, HH:mm:ss").withZone(ZoneId.systemDefault())
                lastSyncDisplay = formatter.format(Instant.parse(lastSyncTimestamp))
            } catch (e: Exception) {
                lastSyncDisplay = "Unknown"
            }
        }
    }

    var permissionsChecked by remember { mutableStateOf(false) }
    var permissionsGranted by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { granted ->
        if (granted.containsAll(healthConnectManager.permissions)) {
            permissionsGranted = true
            coroutineScope.launch {
                val data = healthConnectManager.readYesterdayMetrics()
                if (data != null) viewModel.saveHealthMetrics(data.rhr, data.sleepMinutes, data.activeCalories)
            }
        }
    }

    // THE MISSING LAUNCHED EFFECT: Fixes flashing button & triggers auto-sync!
    LaunchedEffect(Unit) {
        if (healthConnectManager.hasAllPermissions()) {
            permissionsGranted = true
            val data = healthConnectManager.readYesterdayMetrics()
            if (data != null) viewModel.saveHealthMetrics(data.rhr, data.sleepMinutes, data.activeCalories)
        }
        permissionsChecked = true

        val syncReq = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        workManager.enqueueUniqueWork("MASTER_SYNC_JOB", ExistingWorkPolicy.REPLACE, syncReq)
    }

    // 3. PULL TO REFRESH
    var isRefreshing by remember { mutableStateOf(false) }
    val onRefresh: () -> Unit = {
        isRefreshing = true
        coroutineScope.launch {
            val syncReq = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            workManager.enqueueUniqueWork("MASTER_SYNC_JOB", ExistingWorkPolicy.REPLACE, syncReq)
            delay(1500) // Visual buffer
            isRefreshing = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0.dp),
                title = { Text("GB U24 Pathway", fontWeight = FontWeight.Bold) },
                actions = { Button(onClick = onOpenSettings) { Text("Settings") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {

            // --- LIVE TELEMETRY BAR ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Network Status", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(syncStatusText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = if (syncStatusText == "Syncing...") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Last PC Sync", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(lastSyncDisplay, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }

            // --- MAIN LIST WITH PULL TO REFRESH ---
            // ... inside your PullToRefreshBox ...
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (permissionsChecked && !permissionsGranted) {
                        item {
                            Button(
                                onClick = { permissionLauncher.launch(healthConnectManager.permissions) },
                                modifier = Modifier.fillMaxWidth().height(56.dp)
                            ) { Text("Authorize Pixel Watch Sync") }
                        }
                    }

                    item {
                        Text("TODAY'S MISSION", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                    }

                    // --- THE DAILY MISSION CARD ---
                    item {
                        val recentMetrics by viewModel.recentHealthMetrics.collectAsState()
                        val readiness = com.example.frisbeetraining.domain.SportsScienceEngine.evaluateReadiness(recentMetrics)

                        // Native Calendar Fetch!
                        var daysUntilEvent by remember { mutableStateOf<Int?>(null) }
                        LaunchedEffect(Unit) {
                            // Only try to read the calendar if the user granted permission on the Schedule tab!
                            if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_CALENDAR) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                                val events = com.example.frisbeetraining.domain.CalendarEngine.fetchUpcomingFrisbeeEvents(context)
                                daysUntilEvent = events.firstOrNull()?.daysAway
                            }
                        }

                        val todayMission = com.example.frisbeetraining.domain.TrainingEngine.getTodaysMission(
                            readiness = readiness,
                            daysUntilNextTournament = daysUntilEvent
                        )

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Phase ${todayMission.phase}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                    Text(todayMission.type.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(todayMission.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(todayMission.description, style = MaterialTheme.typography.bodyMedium)

                                if (todayMission.exercises.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text("Regiment:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                                    todayMission.exercises.forEach { ex ->
                                        Text("• ${ex.name} (${ex.targetReps})", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }

                    // Leave space for bottom nav
                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            }
        }
    }
}

@Composable
fun PhaseCard(phase: TrainingPhase) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = if (phase.isCurrent) 8.dp else 2.dp),
        colors = CardDefaults.cardColors(containerColor = if (phase.isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("PHASE ${phase.phaseNumber}: ${phase.title}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(phase.dates, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            Spacer(modifier = Modifier.height(8.dp))
            Text(phase.goal, style = MaterialTheme.typography.bodyMedium)
        }
    }
}