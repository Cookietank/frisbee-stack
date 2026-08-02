package com.example.frisbeetraining.ui.schedule

import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.work.*
import com.example.frisbeetraining.data.sync.SyncPrefs
import com.example.frisbeetraining.data.sync.SyncWorker
import com.example.frisbeetraining.domain.CalendarEngine
import com.example.frisbeetraining.domain.DailyMission
import com.example.frisbeetraining.domain.EventType
import com.example.frisbeetraining.domain.FrisbeeEvent
import com.example.frisbeetraining.domain.MissionType
import com.example.frisbeetraining.domain.ReadinessLevel
import com.example.frisbeetraining.domain.SportsScienceEngine
import com.example.frisbeetraining.domain.Team
import com.example.frisbeetraining.domain.TrainingEngine
import com.example.frisbeetraining.domain.WeeklyTraining
import com.example.frisbeetraining.sensors.HealthConnectManager
import com.example.frisbeetraining.ui.logger.WorkoutLoggerViewModel
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
    viewModel: WorkoutLoggerViewModel = viewModel(),
    onOpenSettings: () -> Unit = {},
    // NEW: Add a Boolean to tell the Router if this is today's mission
    onOpenMission: (DailyMission, com.example.frisbeetraining.data.local.entity.WorkoutEntity?, Boolean) -> Unit = { _, _, _ -> }
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val healthConnectManager = remember { HealthConnectManager(context) }
    val prefs = remember { SyncPrefs(context) }
    val workManager = remember { WorkManager.getInstance(context) }
    val gson = remember { Gson() }

    // --- LOAD DYNAMIC PREFERENCES ---
    val weeklyTrainings by remember {
        mutableStateOf(
            try {
                val json = prefs.prefs.getString("WEEKLY_SCHEDULE", "[]")
                val type = object : TypeToken<List<WeeklyTraining>>() {}.type
                gson.fromJson<List<WeeklyTraining>>(json, type) ?: emptyList()
            } catch (_: Exception) { emptyList() }
        )
    }

    val exerciseSwaps by remember {
        mutableStateOf(
            try {
                val json = prefs.prefs.getString("EXERCISE_SWAPS", "{}")
                val type = object : TypeToken<Map<String, String>>() {}.type
                gson.fromJson<Map<String, String>>(json, type) ?: emptyMap()
            } catch (_: Exception) { emptyMap() }
        )
    }

    // --- TELEMETRY INDICATORS ---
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

    var lastSyncTimestamp by remember { mutableStateOf(prefs.getLastSyncTimestamp()) }
    var lastSyncDisplay by remember { mutableStateOf("Checking...") }
    val listener = remember {
        android.content.SharedPreferences.OnSharedPreferenceChangeListener { sharedPrefs, key ->
            if (key == "LAST_SYNC_TIME") lastSyncTimestamp = sharedPrefs.getString(key, "1970-01-01T00:00:00.000Z") ?: "1970-01-01T00:00:00.000Z"
        }
    }

    DisposableEffect(context) {
        prefs.prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    LaunchedEffect(lastSyncTimestamp) {
        if (lastSyncTimestamp.startsWith("1970")) lastSyncDisplay = "Never Synced"
        else {
            try {
                val formatter = DateTimeFormatter.ofPattern("MMM dd, HH:mm:ss").withZone(ZoneId.systemDefault())
                lastSyncDisplay = formatter.format(Instant.parse(lastSyncTimestamp))
            } catch (_: Exception) { lastSyncDisplay = "Unknown" }
        }
    }

    // --- DATA FETCHING ---
    var permissionsChecked by remember { mutableStateOf(false) }
    var permissionsGranted by remember { mutableStateOf(false) }
    var upcomingEvents by remember { mutableStateOf<List<FrisbeeEvent>>(emptyList()) }
    val recentMetrics by viewModel.recentHealthMetrics.collectAsState()

    val permissionLauncher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { granted ->
        if (granted.containsAll(healthConnectManager.permissions)) {
            permissionsGranted = true
            coroutineScope.launch {
                val data = healthConnectManager.syncHistoricalData(14)
                if (data.isNotEmpty()) viewModel.backfillHealthMetrics(data)
            }
        }
    }

    LaunchedEffect(Unit) {
        coroutineScope.launch { com.example.frisbeetraining.domain.ExerciseLibrary.syncExternalDataset(context) }
        if (healthConnectManager.hasAllPermissions()) {
            permissionsGranted = true
            val data = healthConnectManager.syncHistoricalData(14)
            if (data.isNotEmpty()) viewModel.backfillHealthMetrics(data)
        }
        permissionsChecked = true

        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED) {
            withContext(Dispatchers.IO) {
                upcomingEvents = CalendarEngine.fetchUpcomingFrisbeeEvents(context)
            }
        }

        val syncReq = OneTimeWorkRequestBuilder<SyncWorker>().setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
        workManager.enqueueUniqueWork("MASTER_SYNC_JOB", ExistingWorkPolicy.APPEND_OR_REPLACE, syncReq)
    }

    // --- PULL TO REFRESH ---
    var isRefreshing by remember { mutableStateOf(false) }
    val onRefresh: () -> Unit = {
        isRefreshing = true
        coroutineScope.launch {
            val syncReq = OneTimeWorkRequestBuilder<SyncWorker>().setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
            workManager.enqueueUniqueWork("MASTER_SYNC_JOB", ExistingWorkPolicy.APPEND_OR_REPLACE, syncReq)
            delay(1500.milliseconds)
            isRefreshing = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("GB U24 Pathway", fontWeight = FontWeight.Bold) },
                actions = { Button(onClick = onOpenSettings, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)) { Text("Settings") } },
                windowInsets = WindowInsets(0.dp),
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {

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

                    // --- 7-DAY HORIZON LOOP ---
                    val readiness = SportsScienceEngine.evaluateReadiness(recentMetrics)
                    val pastWorkouts by viewModel.activeWorkouts.collectAsState()

                    PullToRefreshBox(isRefreshing = isRefreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (permissionsChecked && !permissionsGranted) {
                                item {
                                    Button(onClick = { permissionLauncher.launch(healthConnectManager.permissions) }, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                                        Text("Authorize Pixel Watch Sync")
                                    }
                                }
                            }

                            for (i in 0..6) {
                                item {
                                    val targetDate = LocalDate.now().plusDays(i.toLong())

                                    // 1. Normal Tournaments/Games Taper
                                    val nextEvent = upcomingEvents.firstOrNull {
                                        (it.type == EventType.TOURNAMENT || it.type == EventType.GAME) && !it.date.isBefore(targetDate)
                                    }
                                    val daysUntilNextTournament = nextEvent?.let { ChronoUnit.DAYS.between(targetDate, it.date).toInt() }

                                    // 2. EXCLUSIVE GB TRIAL EXTRACTOR
                                    val nextGbTrial = upcomingEvents.firstOrNull {
                                        it.type == EventType.TRIAL && it.title.contains("GB", ignoreCase = true) && !it.date.isBefore(targetDate)
                                    }
                                    val daysUntilGbTrial = nextGbTrial?.let { ChronoUnit.DAYS.between(targetDate, it.date).toInt() }

                                    // 3. THE MISSING FIX: Extract the location for today's specific GCal event!
                                    val eventsToday = upcomingEvents.filter { it.date == targetDate }
                                    val gcalLocation = eventsToday.firstOrNull { !it.location.isNullOrBlank() }?.location

                                    val dayReadiness = if (i == 0) readiness else ReadinessLevel.NORMAL

                                    // 4. Pass EVERYTHING into the Engine
                                    val mission = TrainingEngine.getTodaysMission(
                                        date = targetDate,
                                        readiness = dayReadiness,
                                        daysUntilNextTournament = daysUntilNextTournament,
                                        daysUntilGbTrial = daysUntilGbTrial,
                                        weeklyTrainings = weeklyTrainings,
                                        exerciseSwaps = exerciseSwaps,
                                        gcalLocation = gcalLocation,
                                        pastWorkouts = pastWorkouts
                                    )

                                    val isToday = i == 0
                                    val headerText = if (isToday) "TODAY'S MISSION" else targetDate.format(DateTimeFormatter.ofPattern("EEEE, MMM dd")).uppercase()

                                    val existingWorkout = pastWorkouts.find {
                                        val wDate = it.workoutDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate()
                                        wDate == targetDate
                                    }

                                    MissionCard(
                                        mission = mission,
                                        isToday = isToday,
                                        dateLabel = headerText,
                                        isCompleted = existingWorkout != null,
                                        onClick = {
                                            // FIX: Allow clicking any day, and pass the isToday boolean!
                                            onOpenMission(mission, existingWorkout, isToday)
                                        }
                                    )
                                }
                            }
                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            }
        }
    }
}

@Composable
fun MissionCard(mission: DailyMission, isToday: Boolean, dateLabel: String, isCompleted: Boolean, onClick: () -> Unit) {
    val (bgColor, textColor) = when (mission.team) {
        Team.SHEFFIELD_STEAL -> Pair(Color(0xFF8B0000), Color.White)
        Team.OXFORD_UNI -> Pair(Color(0xFF002147), Color.White)
        Team.OXFORD_TOWN -> Pair(Color(0xFFFFB3B3), Color(0xFF4A0000))
        Team.GB -> Pair(Color(0xFF00247D), Color.White)
        else -> {
            if (isToday) Pair(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
            else Pair(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    // MAP THE ICON!
    val typeIcon = when (mission.type) {
        MissionType.GYM -> Icons.Default.FitnessCenter
        MissionType.RECOVERY -> Icons.Default.Bedtime
        MissionType.FIELD -> Icons.AutoMirrored.Filled.DirectionsRun
        MissionType.TEAM_TRAINING -> Icons.Default.Groups
        MissionType.TOURNAMENT -> Icons.Default.EmojiEvents
    }

    Card(modifier = Modifier.fillMaxWidth().clickable { onClick() }, colors = CardDefaults.cardColors(containerColor = bgColor)) {
        Column(modifier = Modifier.padding(if (isToday) 20.dp else 16.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {

                // ADD THE GREEN CHECKMARK!
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(dateLabel, style = MaterialTheme.typography.labelLarge, color = if (isToday) textColor else textColor.copy(alpha = 0.7f), fontWeight = FontWeight.Black)
                    if (isCompleted) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.Default.CheckCircle, contentDescription = "Completed", tint = Color(0xFF4ADE80), modifier = Modifier.size(16.dp))
                    }
                }

                Icon(typeIcon, contentDescription = mission.type.name, tint = textColor, modifier = Modifier.size(24.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(mission.title, style = if (isToday) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = textColor)
            Spacer(modifier = Modifier.height(4.dp))
            Text(mission.description, style = MaterialTheme.typography.bodyMedium, color = textColor.copy(alpha = 0.8f))

            if (mission.exercises.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text("Regiment:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge, color = textColor)
                mission.exercises.forEach { ex ->
                    Text("• ${ex.name} (${ex.targetReps})", style = MaterialTheme.typography.bodySmall, color = textColor)
                }
            }
        }
    }
}