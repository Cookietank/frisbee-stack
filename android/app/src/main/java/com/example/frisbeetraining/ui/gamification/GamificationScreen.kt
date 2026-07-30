package com.example.frisbeetraining.ui.gamification

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.frisbeetraining.domain.ReadinessLevel
import com.example.frisbeetraining.domain.SportsScienceEngine

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GamificationScreen(
    viewModel: GamificationViewModel = viewModel(),
    onBackNav: () -> Unit
) {
    val context = LocalContext.current
    val profile by viewModel.gamificationProfile.collectAsState()
    val recentMetrics by viewModel.recentHealthMetrics.collectAsState()

    var caloriesString by remember { mutableStateOf("") }
    var proteinString by remember { mutableStateOf("") }

    val readiness = SportsScienceEngine.evaluateReadiness(recentMetrics)

    val (insightTitle, insightText, insightIsWarning) = when (readiness) {
        ReadinessLevel.HIGH_RISK -> Triple("CRITICAL: HIGH INJURY RISK", "Central Nervous System under-recovered. Deceleration mechanics compromised.", true)
        ReadinessLevel.FATIGUED -> Triple("WARNING: CNS FATIGUE", "Resting Heart Rate spiked. Systemic fatigue detected. Avoid max velocity sprints.", true)
        ReadinessLevel.PRIME -> Triple("PRIME READINESS", "Excellent recovery. Tissue resilience and RFD are primed. Clear to push limits.", false)
        ReadinessLevel.NORMAL -> Triple("NORMAL READINESS", "Recovery is within normal baseline ranges. Proceed with standard programming.", false)
        ReadinessLevel.UNKNOWN -> Triple("AWAITING DATA", "Sync your Pixel Watch on the Home tab to unlock readiness insights.", false)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0.dp),
                title = { Text("Health & XP", fontWeight = FontWeight.Bold) },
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

            // --- HEADER ---
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("PLAYER LEVEL ${profile?.currentLevel ?: 1}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Spacer(modifier = Modifier.height(8.dp))
                    val xp = profile?.currentXp ?: 0
                    val progress = (xp % 1000) / 1000f
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(12.dp), color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Total XP: $xp | Streak: 🔥 ${profile?.currentStreak ?: 0} Days")
                }
            }

            // --- INSIGHT CARD ---
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = if (insightIsWarning) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer)
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (insightIsWarning) Icons.Default.Warning else Icons.Default.CheckCircle,
                        contentDescription = "Insight Icon",
                        tint = if (insightIsWarning) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(insightTitle, fontWeight = FontWeight.Black, color = if (insightIsWarning) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer)
                        Text(insightText, style = MaterialTheme.typography.bodySmall, color = if (insightIsWarning) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                }
            }

            // --- ACHIEVEMENTS GRID ---
            Text("Trophy Case", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                AchievementBadge("First Blood", "Logged your first session.", (profile?.currentXp ?: 0) > 0)
                AchievementBadge("Consistency", "Hit a 3-day streak.", (profile?.currentStreak ?: 0) >= 3)
                AchievementBadge("Elite Standard", "Reached Player Level 5.", (profile?.currentLevel ?: 1) >= 5)
            }

            // --- NUTRITION ---
            Text("Log Daily Nutrition (+XP)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)

            // NEW: DYNAMIC MACRO CYCLING UI
            val todayMission = com.example.frisbeetraining.domain.TrainingEngine.getTodaysMission()
            val macroTargets = SportsScienceEngine.getDailyMacroTargets(todayMission.type)

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Today's Target: ${todayMission.type.name}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Calories: ${macroTargets.calories} kcal", fontWeight = FontWeight.Black)
                        Text("Protein: ${macroTargets.proteinGrams}g+", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(macroTargets.advice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            OutlinedTextField(value = caloriesString, onValueChange = { caloriesString = it }, label = { Text("Total Calories") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = proteinString, onValueChange = { proteinString = it }, label = { Text("Total Protein (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(), singleLine = true)

            Text("Pro Tip: Hitting >${macroTargets.proteinGrams}g protein today yields +100 Bonus XP!", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)

            Button(
                onClick = {
                    val calories = caloriesString.toIntOrNull()
                    val protein = proteinString.toFloatOrNull()
                    if (calories != null || protein != null) {
                        viewModel.logNutritionAndGainXp(calories, protein)
                        // Reward XP based on dynamic target!
                        Toast.makeText(context, if (protein != null && protein >= macroTargets.proteinGrams) "+150 XP! Elite Protein Intake." else "+50 XP! Nutrition Logged.", Toast.LENGTH_SHORT).show()
                        onBackNav()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) { Text("Log Macros & Sync", style = MaterialTheme.typography.titleMedium) }

            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
fun AchievementBadge(title: String, desc: String, isUnlocked: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(100.dp)) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .background(if (isUnlocked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isUnlocked) Icons.Default.Star else Icons.Default.Lock,
                contentDescription = null,
                tint = if (isUnlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(desc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, textAlign = TextAlign.Center, lineHeight = androidx.compose.ui.unit.TextUnit.Unspecified)
    }
}