package com.example.frisbeetraining.ui.calendar

import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.frisbeetraining.domain.CalendarEngine
import com.example.frisbeetraining.domain.FrisbeeEvent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen() {
    val context = LocalContext.current

    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED)
    }
    var upcomingEvents by remember { mutableStateOf<List<FrisbeeEvent>>(emptyList()) }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        hasPermission = isGranted
        if (isGranted) {
            upcomingEvents = CalendarEngine.fetchUpcomingFrisbeeEvents(context)
        }
    }

    // Auto-fetch if we already have permission
    LaunchedEffect(hasPermission) {
        if (hasPermission) {
            upcomingEvents = CalendarEngine.fetchUpcomingFrisbeeEvents(context)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Schedule & Goals", fontWeight = FontWeight.Bold) },
                windowInsets = WindowInsets(0.dp),
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Upcoming Frisbee Events", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleLarge)
            Text("Auto-synced from your phone's native calendar.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)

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
            } else if (upcomingEvents.isEmpty()) {
                Text("No upcoming BUCs games, trials, or tournaments detected in the next 30 days.", color = MaterialTheme.colorScheme.secondary)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(upcomingEvents) { event ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = if (event.daysAway <= 3) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer)
                        ) {
                            Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(event.title, fontWeight = FontWeight.Bold, color = if (event.daysAway <= 3) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer)
                                    Text(event.date.toString(), style = MaterialTheme.typography.bodySmall, color = if (event.daysAway <= 3) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("${event.daysAway}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                                    Text("Days", style = MaterialTheme.typography.labelSmall)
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