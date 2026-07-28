package com.example.frisbeetraining.ui.gamification

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GamificationScreen(
    viewModel: GamificationViewModel = viewModel(),
    onBackNav: () -> Unit
) {
    val context = LocalContext.current
    val profile by viewModel.gamificationProfile.collectAsState()

    var caloriesString by remember { mutableStateOf("") }
    var proteinString by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nutrition & Stats", fontWeight = FontWeight.Bold) },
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

            // --- GAMIFICATION HEADER ---
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "PLAYER LEVEL ${profile?.currentLevel ?: 1}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    val xp = profile?.currentXp ?: 0
                    val progress = (xp % 1000) / 1000f
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(12.dp),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Total XP: $xp | Streak: ${profile?.currentStreak ?: 0} Days")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text("Log Daily Nutrition (+50 XP)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)

            // --- NUTRITION INPUTS ---
            OutlinedTextField(
                value = caloriesString,
                onValueChange = { caloriesString = it },
                label = { Text("Total Calories (e.g., 3200)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = proteinString,
                onValueChange = { proteinString = it },
                label = { Text("Total Protein in grams (e.g., 160)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = {
                    val calories = caloriesString.toIntOrNull()
                    val protein = proteinString.toFloatOrNull()

                    if (calories != null || protein != null) {
                        viewModel.logNutritionAndGainXp(calories, protein)
                        Toast.makeText(context, "+50 XP! Nutrition Logged.", Toast.LENGTH_SHORT).show()
                        onBackNav()
                    } else {
                        Toast.makeText(context, "Enter calories or protein.", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Text("Log Macros & Sync", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}