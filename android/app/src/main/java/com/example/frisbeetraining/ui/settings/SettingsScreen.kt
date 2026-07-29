package com.example.frisbeetraining.ui.settings

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.frisbeetraining.data.remote.RetrofitClient
import com.example.frisbeetraining.data.sync.SyncWorker
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBackNav: () -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val prefs = context.getSharedPreferences("frisbee_settings", Context.MODE_PRIVATE)

    var ipAddress by remember { mutableStateOf(prefs.getString("TAILSCALE_IP", "") ?: "") }
    var testResult by remember { mutableStateOf("Idle") }
    val savedError = prefs.getString("LAST_SYNC_ERROR", "None")

    Scaffold(
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0.dp),
                title = { Text("App Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackNav) {
                        Icon(Icons.Default.Close, contentDescription = "Close Settings")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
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
            Text("Network Configuration", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)

            OutlinedTextField(
                value = ipAddress,
                onValueChange = { ipAddress = it },
                label = { Text("PC Tailscale IP & Port") }, // Updated label
                placeholder = { Text("100.x.x.x:3001") }, // Updated placeholder
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Button(
                onClick = {
                    prefs.edit().putString("TAILSCALE_IP", ipAddress).apply()
                    Toast.makeText(context, "IP Saved!", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save IP Address")
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text("Sync Diagnostics", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)

            Button(
                onClick = {
                    testResult = "Pinging Server..."
                    coroutineScope.launch {
                        try {
                            val api = RetrofitClient.getApi(context)
                            // We ping the PULL endpoint with a default date just to see if it responds
                            val res = api.pullData("2020-01-01T00:00:00.000Z")
                            if (res.isSuccessful) {
                                testResult = "SUCCESS! Server reached."

                                // Since it succeeded, trigger the actual Background Worker to do a full sync!
                                val workManager = WorkManager.getInstance(context)
                                val syncReq = OneTimeWorkRequestBuilder<SyncWorker>()
                                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                                    .build()
                                workManager.enqueue(syncReq)

                            } else {
                                testResult = "ERROR: Server rejected ping (${res.code()})"
                            }
                        } catch (e: Exception) {
                            testResult = "NETWORK ERROR: ${e.message}"
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Force Manual Sync & Test Connection")
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Text(
                    text = "Status: $testResult",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            if (savedError != "None") {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Text(
                        text = "Last Background Crash: $savedError",
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
    }
}