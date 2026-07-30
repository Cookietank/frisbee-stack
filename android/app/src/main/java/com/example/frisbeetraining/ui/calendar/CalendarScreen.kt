package com.example.frisbeetraining.ui.calendar

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.frisbeetraining.domain.CalendarEngine
import com.example.frisbeetraining.domain.EventType
import com.example.frisbeetraining.domain.FrisbeeEvent
import com.example.frisbeetraining.domain.Team
import com.example.frisbeetraining.domain.WeeklyTraining
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(viewModel: CalendarViewModel = viewModel()) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("frisbee_settings", Context.MODE_PRIVATE) }
    val gson = remember { Gson() }

    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED)
    }
    var upcomingEvents by remember { mutableStateOf<List<FrisbeeEvent>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var selectedFilter by remember { mutableStateOf(prefs.getString("CALENDAR_FILTER", "ALL") ?: "ALL") }

    // Load Settings to Cross-Reference Colors
    val weeklyTrainings by remember {
        mutableStateOf(
            try {
                val json = prefs.getString("WEEKLY_SCHEDULE", "[]")
                val type = object : TypeToken<List<WeeklyTraining>>() {}.type
                gson.fromJson<List<WeeklyTraining>>(json, type) ?: emptyList()
            } catch (_: Exception) { emptyList() }
        )
    }

    fun loadEvents() {
        if (!hasPermission) return
        isLoading = true
        kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
            val events = CalendarEngine.fetchUpcomingFrisbeeEvents(context)

            // Save to SQLite & Queue Tailscale Sync
            viewModel.syncNativeCalendar(context)

            withContext(Dispatchers.Main) {
                upcomingEvents = events
                isLoading = false
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        hasPermission = isGranted
        if (isGranted) loadEvents()
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission) loadEvents()
    }

    val filteredEvents = upcomingEvents.filter { selectedFilter == "ALL" || it.type.name == selectedFilter }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Google Calendar Sync", fontWeight = FontWeight.Bold) },
                windowInsets = WindowInsets(0.dp), // FIX FOR TOP BAR GAP
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            if (!hasPermission) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Calendar Access Required", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("To dynamically alter your training program before tournaments, the app needs to read your local calendar.", style = MaterialTheme.typography.bodyMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { permissionLauncher.launch(android.Manifest.permission.READ_CALENDAR) }) {
                            Text("Grant Permission")
                        }
                    }
                }
            } else {
                // --- PERSISTENT FILTERS ---
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                ) {
                    val filters = listOf("ALL" to "All Events", "TOURNAMENT" to "Tournaments", "TRIAL" to "Trials", "GAME" to "Games", "TRAINING" to "Training")
                    items(filters) { (filterKey, filterLabel) ->
                        FilterChip(
                            selected = selectedFilter == filterKey,
                            onClick = {
                                selectedFilter = filterKey
                                prefs.edit { putString("CALENDAR_FILTER", filterKey) }
                            },
                            label = { Text(filterLabel, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }

                // --- EVENTS LIST ---
                if (isLoading) {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (filteredEvents.isEmpty()) {
                    Text("No upcoming events found for this filter.", color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = 16.dp))
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(filteredEvents) { event ->
                            val isUrgent = event.daysAway <= 3

                            // INFER THE TEAM FROM TITLE OR SETTINGS!
                            val dayOfWeek = event.date.dayOfWeek.value
                            val teamSetting = weeklyTrainings.find { it.dayOfWeek == dayOfWeek }?.team
                            val titleLower = event.title.lowercase()

                            val inferredTeam = when {
                                titleLower.contains("steal") -> Team.SHEFFIELD_STEAL
                                titleLower.contains("uni") -> Team.OXFORD_UNI
                                titleLower.contains("town") -> Team.OXFORD_TOWN
                                titleLower.contains("gb") -> Team.GB
                                event.type == EventType.TRAINING || event.type == EventType.GAME -> teamSetting ?: Team.NONE
                                else -> Team.NONE
                            }

                            // ASSIGN THE COLORS
                            val (bgColor, textColor) = when (inferredTeam) {
                                Team.SHEFFIELD_STEAL -> Pair(Color(0xFF8B0000), Color.White)
                                Team.OXFORD_UNI -> Pair(Color(0xFF002147), Color.White)
                                Team.OXFORD_TOWN -> Pair(Color(0xFFFFB3B3), Color(0xFF4A0000))
                                Team.GB -> Pair(Color(0xFF00247D), Color.White)
                                else -> {
                                    if (isUrgent) Pair(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
                                    else Pair(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }

                            // ASSIGN THE ICON
                            val icon = when (event.type) {
                                EventType.TOURNAMENT -> Icons.Default.EmojiEvents
                                EventType.TRIAL -> Icons.AutoMirrored.Filled.DirectionsRun
                                EventType.GAME -> Icons.Default.PlayArrow
                                EventType.TRAINING -> Icons.Default.FitnessCenter
                                else -> Icons.Default.Event
                            }

                            Card(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    // DEEP LINK: Open native Google Calendar app to this specific event
                                    val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, event.id)
                                    val intent = Intent(Intent.ACTION_VIEW).setData(uri)
                                    context.startActivity(intent)
                                },
                                colors = CardDefaults.cardColors(containerColor = bgColor)
                            ) {
                                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    // Icon Column
                                    Box(
                                        modifier = Modifier.size(48.dp).background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.2f), shape = MaterialTheme.shapes.medium),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(icon, contentDescription = null, tint = textColor)
                                    }

                                    Spacer(modifier = Modifier.width(16.dp))

                                    // Details Column
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(event.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = textColor, maxLines = 1, overflow = TextOverflow.Ellipsis)

                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                                            Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(14.dp), tint = textColor.copy(alpha = 0.8f))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(event.date.toString(), style = MaterialTheme.typography.bodySmall, color = textColor.copy(alpha = 0.8f))

                                            if (event.durationMinutes != null) {
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(14.dp), tint = textColor.copy(alpha = 0.8f))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("${event.durationMinutes}m", style = MaterialTheme.typography.bodySmall, color = textColor.copy(alpha = 0.8f))
                                            }
                                        }

                                        if (!event.location.isNullOrBlank()) {
                                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                                                Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(14.dp), tint = textColor.copy(alpha = 0.8f))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(event.location, style = MaterialTheme.typography.bodySmall, color = textColor.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }

                                    // Days Away Column
                                    Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(start = 8.dp)) {
                                        Text("${event.daysAway}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black, color = textColor)
                                        Text("Days", style = MaterialTheme.typography.labelSmall, color = textColor.copy(alpha = 0.8f))
                                    }
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(80.dp)) }
                    }
                }
            }
        }
    }
}