package com.example.frisbeetraining.ui.settings

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import com.example.frisbeetraining.R
import com.example.frisbeetraining.data.remote.RetrofitClient
import com.example.frisbeetraining.data.sync.SyncWorker
import com.example.frisbeetraining.domain.Team
import com.example.frisbeetraining.domain.TrainingFocus
import com.example.frisbeetraining.domain.WeeklyTraining
import com.example.frisbeetraining.sensors.HealthConnectManager
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.launch
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBackNav: () -> Unit) {
    var currentView by remember { mutableStateOf("menu") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when(currentView) {
                            "network" -> "Network & Diagnostics"
                            "permissions" -> "App Permissions"
                            "notifications" -> "Notifications"
                            "team_schedule" -> "Team Schedule"
                            "glossary" -> "Sports Science"
                            else -> "Settings"
                        },
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    if (currentView == "menu") {
                        IconButton(onClick = onBackNav) { Icon(Icons.Default.Close, contentDescription = "Close Settings") }
                    } else {
                        IconButton(onClick = { currentView = "menu" }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                    }
                },
                windowInsets = WindowInsets(0.dp),
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (currentView) {
                "menu" -> SettingsMenu(onNavigate = { currentView = it })
                "network" -> NetworkAndDiagnosticsView()
                "permissions" -> PermissionsView()
                "notifications" -> NotificationsView()
                "team_schedule" -> TeamScheduleView()
                "glossary" -> GlossaryView()
            }
        }
    }
}

@Composable
fun SettingsMenu(onNavigate: (String) -> Unit) {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { MenuButton("Weekly Team Schedule", Icons.Default.DateRange) { onNavigate("team_schedule") } }
        item { MenuButton("Network & Diagnostics", Icons.Default.CloudSync) { onNavigate("network") } } // <--- MERGED
        item { MenuButton("App Permissions", Icons.Default.Lock) { onNavigate("permissions") } }
        item { MenuButton("Notifications & Coach", Icons.Default.Notifications) { onNavigate("notifications") } }
        item { MenuButton("Sports Science Glossary", Icons.Default.Info) { onNavigate("glossary") } }
    }
}

@Composable
fun MenuButton(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(16.dp))
            Text(title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun NetworkAndDiagnosticsView() {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("frisbee_settings", Context.MODE_PRIVATE)
    val coroutineScope = rememberCoroutineScope()

    var ipAddress by remember { mutableStateOf(prefs.getString("TAILSCALE_IP", "100.x.x.x:3000") ?: "") }
    var testResult by remember { mutableStateOf("Idle") }
    var savedError by remember { mutableStateOf(prefs.getString("LAST_SYNC_ERROR", "None") ?: "None") }
    var payloadJson by remember { mutableStateOf(prefs.getString("LAST_PUSH_PAYLOAD", "No payload generated yet.") ?: "") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {

        // --- NETWORK INPUT ---
        Text("Network Configuration", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
            value = ipAddress,
            onValueChange = { ipAddress = it },
            label = { Text("PC Tailscale IP & Port") },
            placeholder = { Text("100.x.x.x:3000") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Button(
            onClick = {
                prefs.edit().putString("TAILSCALE_IP", ipAddress).apply()
                RetrofitClient.reset() // <--- FIX: Forces Android to clear the poisoned network cache!
                Toast.makeText(context, "IP Saved & Network Reset!", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Save IP Address") }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))

        // --- MANUAL SYNC OPS ---
        Text("Manual Operations", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    testResult = "Standard Sync Queued..."
                    val wm = WorkManager.getInstance(context)
                    val req = OneTimeWorkRequestBuilder<SyncWorker>().setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
                    wm.enqueueUniqueWork("MASTER_SYNC_JOB", ExistingWorkPolicy.APPEND_OR_REPLACE, req)
                },
                modifier = Modifier.weight(1f)
            ) { Text("Standard Sync", maxLines = 1) }

            Button(
                onClick = {
                    prefs.edit().putString("LAST_SYNC_TIME", "1970-01-01T00:00:00.000Z").apply()
                    testResult = "Full Resync Queued..."
                    val wm = WorkManager.getInstance(context)
                    val req = OneTimeWorkRequestBuilder<SyncWorker>().setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
                    wm.enqueueUniqueWork("MASTER_SYNC_JOB", ExistingWorkPolicy.APPEND_OR_REPLACE, req)
                    Toast.makeText(context, "Clock reset to 1970", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) { Text("Nuke & Resync", maxLines = 1) }
        }

        Button(
            onClick = {
                savedError = prefs.getString("LAST_SYNC_ERROR", "None") ?: "None"
                payloadJson = prefs.getString("LAST_PUSH_PAYLOAD", "No payload generated yet.") ?: ""
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
        ) { Text("Refresh Telemetry View") }

        // --- ERROR STATUS ---
        if (savedError != "None") {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer), modifier = Modifier.fillMaxWidth()) {
                Text("Last Worker Crash:\n$savedError", modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onErrorContainer, fontWeight = FontWeight.Bold)
            }
        } else if (testResult != "Idle") {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
                Text("Status: $testResult", modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
            }
        }

        // --- PAYLOAD VIEWER ---
        Text("Last PUSH Payload Generator", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Text(
                text = payloadJson,
                modifier = Modifier.padding(16.dp),
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.labelSmall
            )
        }
        Spacer(modifier = Modifier.height(80.dp))
    }
}
@Composable
fun PermissionsView() {
    val context = LocalContext.current
    val healthManager = remember { HealthConnectManager(context) }
    var healthStatus by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { healthStatus = healthManager.hasAllPermissions() }
    val calendarStatus = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
    val notifStatus = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else { NotificationManagerCompat.from(context).areNotificationsEnabled() }

    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PermissionRow(icon = Icons.Default.Favorite, title = "Health Connect API", isGranted = healthStatus)
        PermissionRow(icon = Icons.Default.DateRange, title = "Native Calendar Data", isGranted = calendarStatus)
        PermissionRow(icon = Icons.Default.Notifications, title = "Push Notifications", isGranted = notifStatus)
    }
}

@Composable
fun PermissionRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, isGranted: Boolean) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(16.dp))
            Text(title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Icon(
                if (isGranted) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null,
                tint = if (isGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
fun NotificationsView() {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("frisbee_settings", Context.MODE_PRIVATE)
    var morningNotif by remember { mutableStateOf(prefs.getBoolean("MORNING_NOTIF_ENABLED", true)) }
    var eveningNotif by remember { mutableStateOf(prefs.getBoolean("EVENING_NOTIF_ENABLED", true)) }

    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Morning Mission Brief (8 AM)", fontWeight = FontWeight.Medium)
                    Switch(checked = morningNotif, onCheckedChange = { morningNotif = it; prefs.edit().putBoolean("MORNING_NOTIF_ENABLED", it).apply() })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Evening Accountability (7 PM)", fontWeight = FontWeight.Medium)
                    Switch(checked = eveningNotif, onCheckedChange = { eveningNotif = it; prefs.edit().putBoolean("EVENING_NOTIF_ENABLED", it).apply() })
                }
            }
        }
        Button(
            onClick = {
                val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channelId = "coach_channel"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    notificationManager.createNotificationChannel(NotificationChannel(channelId, "Daily Coach", NotificationManager.IMPORTANCE_DEFAULT))
                }
                val builder = NotificationCompat.Builder(context, channelId)
                    .setSmallIcon(com.example.frisbeetraining.R.drawable.ic_notification_frisbee)
                    .setContentTitle("Test: Mission Brief")
                    .setContentText("This is a test of the automated coach system.")
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .setAutoCancel(true)
                notificationManager.notify(999, builder.build())
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Send Test Notification") }
    }
}

@Composable
fun DiagnosticsView() {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("frisbee_settings", Context.MODE_PRIVATE)
    var testResult by remember { mutableStateOf("Idle") }
    var savedError by remember { mutableStateOf(prefs.getString("LAST_SYNC_ERROR", "None") ?: "None") }
    var payloadJson by remember { mutableStateOf(prefs.getString("LAST_PUSH_PAYLOAD", "No payload generated yet.") ?: "") }
    val coroutineScope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {

        Text("Manual Operations", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    testResult = "Standard Sync Queued..."
                    val wm = WorkManager.getInstance(context)
                    val req = OneTimeWorkRequestBuilder<SyncWorker>().setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
                    wm.enqueueUniqueWork("MASTER_SYNC_JOB", ExistingWorkPolicy.APPEND_OR_REPLACE, req)
                },
                modifier = Modifier.weight(1f)
            ) { Text("Standard Sync", maxLines = 1) }

            Button(
                onClick = {
                    prefs.edit().putString("LAST_SYNC_TIME", "1970-01-01T00:00:00.000Z").apply()
                    testResult = "Full Resync Queued..."
                    val wm = WorkManager.getInstance(context)
                    val req = OneTimeWorkRequestBuilder<SyncWorker>().setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
                    wm.enqueueUniqueWork("MASTER_SYNC_JOB", ExistingWorkPolicy.APPEND_OR_REPLACE, req)
                    Toast.makeText(context, "Clock reset to 1970", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) { Text("Nuke & Resync", maxLines = 1) }
        }

        Button(
            onClick = {
                savedError = prefs.getString("LAST_SYNC_ERROR", "None") ?: "None"
                payloadJson = prefs.getString("LAST_PUSH_PAYLOAD", "No payload generated yet.") ?: ""
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
        ) { Text("Refresh Telemetry View") }

        if (savedError != "None") {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer), modifier = Modifier.fillMaxWidth()) {
                Text("Last Worker Crash: $savedError", modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onErrorContainer, fontWeight = FontWeight.Bold)
            }
        }

        Text("Last PUSH Payload Generator", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Text(
                text = payloadJson,
                modifier = Modifier.padding(16.dp),
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.labelSmall
            )
        }
        Spacer(modifier = Modifier.height(80.dp))
    }
}

@Composable
fun GlossaryView() {
    LazyColumn(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlossaryTerm("RHR (Resting Heart Rate)", "The number of heartbeats per minute while at complete rest. Spikes >5bpm indicate CNS fatigue, illness, or under-recovery.")
                    GlossaryTerm("CNS (Central Nervous System)", "The command center. Heavy lifting and sprinting tax the CNS long before muscles fail. Fatigue here causes decreased coordination and increases non-contact injury risk.")
                    GlossaryTerm("RFD (Rate of Force Development)", "How fast you can recruit muscle fibers to produce max force. Critical for jumping and multidirectional cutting.")
                    GlossaryTerm("Eccentric Braking", "The lengthening of a muscle under load. In frisbee, deceleration forces reach 6x body mass in 25ms. This requires massive eccentric tolerance.")
                    GlossaryTerm("RPE (Rate of Perceived Exertion)", "A 1-10 scale of how hard a session felt. 10 is absolute max effort, 7 is leaving a few reps in the tank.")
                    GlossaryTerm("Deload", "A planned reduction in volume or intensity (-15%) to allow the CNS and soft tissue to fully heal before the next training block.")
                }
            }
        }
    }
}

@Composable
fun GlossaryTerm(term: String, definition: String) {
    Column {
        Text(term, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
        Text(definition, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun TeamScheduleView() {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("frisbee_settings", Context.MODE_PRIVATE)
    val gson = remember { Gson() }

    var weeklySchedule by remember {
        mutableStateOf(
            try {
                val json = prefs.getString("WEEKLY_SCHEDULE", "[]")
                val type = object : TypeToken<List<WeeklyTraining>>() {}.type
                gson.fromJson<List<WeeklyTraining>>(json, type) ?: emptyList()

            } catch(e: Exception) { emptyList() }
        )
    }

    val daysOfWeek = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

    Column(modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Weekly Team Trainings", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
        Text("Set your recurring practices. Add multiple sessions per day and set priority (1 is highest).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)

        daysOfWeek.forEachIndexed { index, dayName ->
            val dayNum = index + 1
            // Get all trainings for this specific day and sort by priority
            val dayTrainings = weeklySchedule.filter { it.dayOfWeek == dayNum }.sortedBy { it.priority ?: 1 }

            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {

                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(dayName, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

                        // ADD NEW SESSION BUTTON
                        TextButton(onClick = {
                            val newSession = WeeklyTraining(
                                id = UUID.randomUUID().toString(),
                                dayOfWeek = dayNum, team = Team.OXFORD_UNI, startTime = "18:00", endTime = "20:00",
                                focus = TrainingFocus.GENERAL, isIndoor = false, priority = dayTrainings.size + 1
                            )
                            weeklySchedule = weeklySchedule + newSession
                        }) { Text("+ Add Session") }
                    }

                    // Render each training session for this day
                    if (dayTrainings.isEmpty()) {
                        Text("No sessions scheduled.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                    } else {
                        dayTrainings.forEach { training ->
                            TrainingEditRow(
                                training = training,
                                onUpdate = { updated ->
                                    weeklySchedule = weeklySchedule.map { if (it.id == updated.id) updated else it }
                                },
                                onDelete = { deletedId ->
                                    weeklySchedule = weeklySchedule.filter { it.id != deletedId }
                                }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.1f))
                        }
                    }

                    // SAVE BUTTON
                    Button(
                        onClick = {
                            prefs.edit().putString("WEEKLY_SCHEDULE", gson.toJson(weeklySchedule)).apply()
                            Toast.makeText(context, "Saved $dayName", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    ) { Text("Save Day") }
                }
            }
        }
        Spacer(modifier = Modifier.height(80.dp))
    }
}

@Composable
fun TrainingEditRow(training: WeeklyTraining, onUpdate: (WeeklyTraining) -> Unit, onDelete: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 4.dp)) {

        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // Priority & Team Selector
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Text("P${training.priority ?: 1}", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 8.dp))

                // Simple click-to-cycle Team selector
                TextButton(onClick = {
                    val nextTeam = when(training.team) {
                        Team.OXFORD_UNI -> Team.OXFORD_TOWN
                        Team.OXFORD_TOWN -> Team.SHEFFIELD_STEAL
                        Team.SHEFFIELD_STEAL -> Team.GB
                        else -> Team.OXFORD_UNI
                    }
                    onUpdate(training.copy(team = nextTeam))
                }) {
                    Text(training.team.name.replace("_", " "), fontWeight = FontWeight.Bold)
                }
            }

            IconButton(onClick = { onDelete(training.id) }) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = training.startTime, onValueChange = { onUpdate(training.copy(startTime = it)) }, label = { Text("Start") }, modifier = Modifier.weight(1f), singleLine = true)
            OutlinedTextField(value = training.endTime, onValueChange = { onUpdate(training.copy(endTime = it)) }, label = { Text("End") }, modifier = Modifier.weight(1f), singleLine = true)
        }

        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // Environment Toggle
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Indoor", style = MaterialTheme.typography.labelSmall)
                Switch(checked = training.isIndoor ?: false, onCheckedChange = { onUpdate(training.copy(isIndoor = it)) }, modifier = Modifier.padding(horizontal = 4.dp))
            }

            // Focus Cycler
            TextButton(onClick = {
                val nextFocus = when(training.focus ?: TrainingFocus.GENERAL) {
                    TrainingFocus.GENERAL -> TrainingFocus.SCRIM_TIME
                    TrainingFocus.SCRIM_TIME -> TrainingFocus.SKILLS
                    TrainingFocus.SKILLS -> TrainingFocus.PICKUP
                    TrainingFocus.PICKUP -> TrainingFocus.GENERAL
                }
                onUpdate(training.copy(focus = nextFocus))
            }) {
                Text("Focus: ${training.focus?.name ?: "GENERAL"}", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}