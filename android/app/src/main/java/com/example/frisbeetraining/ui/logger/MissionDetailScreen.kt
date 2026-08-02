package com.example.frisbeetraining.ui.logger

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.frisbeetraining.data.local.entity.ExerciseSetEntity
import com.example.frisbeetraining.data.local.entity.WorkoutEntity
import com.example.frisbeetraining.domain.DailyMission
import com.example.frisbeetraining.domain.ExerciseLibrary
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Date
import java.util.UUID
import kotlin.math.roundToInt
import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest
import coil.util.DebugLogger
import android.util.Log

// Immutable state for the fastest possible UI updates
data class DraftSet(val id: String = UUID.randomUUID().toString(), val weight: String = "", val reps: String = "")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MissionDetailScreen(
    mission: DailyMission,
    existingWorkout: WorkoutEntity? = null,
    isToday: Boolean = true, // <--- NEW PARAMETER
    viewModel: WorkoutLoggerViewModel = viewModel(),
    onBackNav: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("frisbee_settings", Context.MODE_PRIVATE) }
    val gson = remember { Gson() }
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val imageLoader = remember {
        ImageLoader.Builder(context)
            .components {
                if (Build.VERSION.SDK_INT >= 28) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .crossfade(true)
            .logger(DebugLogger())
            .build()
    }

    // --- STATE MANAGEMENT ---
    var rpeString by remember { mutableStateOf(existingWorkout?.rpe?.toString() ?: prefs.getString("DRAFT_RPE", "5") ?: "5") }
    var notesString by remember { mutableStateOf(existingWorkout?.notes ?: prefs.getString("DRAFT_NOTES", "") ?: "") }

    var swaps by remember {
        mutableStateOf(
            try {
                val json = prefs.getString("EXERCISE_SWAPS", "{}")
                val type = object : TypeToken<Map<String, String>>() {}.type
                gson.fromJson<Map<String, String>>(json, type) ?: emptyMap()
            } catch (e: Exception) { emptyMap() }
        )
    }

    val draftSetsMap = remember { mutableStateMapOf<String, List<DraftSet>>() }
    var isDataLoaded by remember { mutableStateOf(false) }
    var showCelebration by remember { mutableStateOf(false) }

    // SILENT BACKGROUND SAVER
    fun saveDraftsAsync() {
        if (existingWorkout != null) return // Don't overwrite drafts with edits of old workouts!

        coroutineScope.launch(Dispatchers.IO) {
            val snapshot = draftSetsMap.toMap()
            prefs.edit {
                putString("DRAFT_RPE", rpeString)
                putString("DRAFT_NOTES", notesString)
                putString("DRAFT_SETS", gson.toJson(snapshot))
            }
        }
    }

    // INITIALIZATION LOGIC (Edit Mode vs Draft Mode)
    LaunchedEffect(mission, existingWorkout) {
        if (existingWorkout != null) {
            val dbSets = viewModel.getSetsForWorkoutSync(existingWorkout.id)
            val tempMap = mutableMapOf<String, MutableList<DraftSet>>()

            dbSets.forEach { set ->
                val list = tempMap.getOrPut(set.exerciseName) { mutableListOf() }
                list.add(DraftSet(weight = set.weight?.toString() ?: "", reps = set.reps?.toString() ?: ""))
            }

            mission.exercises.forEach { ex ->
                val exName = swaps[ex.name] ?: ex.name
                if (!tempMap.containsKey(exName)) tempMap[exName] = mutableListOf(DraftSet())
            }

            draftSetsMap.clear()
            draftSetsMap.putAll(tempMap)
        } else {
            val json = prefs.getString("DRAFT_SETS", "{}")
            val type = object : TypeToken<Map<String, List<DraftSet>>>() {}.type
            val savedDrafts: Map<String, List<DraftSet>> = try { gson.fromJson(json, type) ?: emptyMap() } catch(e:Exception){ emptyMap() }

            draftSetsMap.clear()
            draftSetsMap.putAll(savedDrafts)
            mission.exercises.forEach { ex ->
                val exName = swaps[ex.name] ?: ex.name
                if (!draftSetsMap.containsKey(exName)) draftSetsMap[exName] = listOf(DraftSet())
            }
        }
        isDataLoaded = true
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (!isDataLoaded) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text(if (existingWorkout != null) "Edit Mission" else "Mission Briefing", fontWeight = FontWeight.Bold) },
                        navigationIcon = { IconButton(onClick = onBackNav) { Icon(Icons.Default.Close, contentDescription = "Close") } },
                        windowInsets = WindowInsets(0.dp),
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    )
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .pointerInput(Unit) { detectTapGestures(onTap = { focusManager.clearFocus() }) }
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
            val missionTypeName = mission.type.name.replace("_", " ")
            Text("PHASE ${mission.phase} | $missionTypeName", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Black)
            Text(mission.title, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black)
            Text(mission.description, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.secondary)

            if (mission.exercises.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text("Coaching Regiment", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleLarge)

                mission.exercises.forEach { ex ->
                    val templateName = ex.name
                    val currentExName = swaps[templateName] ?: templateName
                    val info = ExerciseLibrary.getInfo(currentExName)
                    val templateInfo = ExerciseLibrary.getInfo(templateName)

                    var pb by remember { mutableStateOf<Float?>(null) }
                    LaunchedEffect(currentExName) { pb = viewModel.getPbForExercise(currentExName) }

                    var oneRm by remember { mutableStateOf<Float?>(null) }
                    LaunchedEffect(currentExName) { oneRm = viewModel.getEstimated1Rm(currentExName) }

                    if (!draftSetsMap.containsKey(currentExName)) draftSetsMap[currentExName] = listOf(DraftSet())

                    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {

                            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text(currentExName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))

                                // The Swap button is anchored to the TEMPLATE exercise's alternatives!
                                if (templateInfo.alternatives.isNotEmpty()) {
                                    var expanded by remember { mutableStateOf(false) }
                                    Box {
                                        TextButton(onClick = { expanded = true }) { Text("Swap ▼", style = MaterialTheme.typography.labelSmall) }
                                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {

                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        "Original: $templateName",
                                                        color = if (currentExName == templateName) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                        fontWeight = if (currentExName == templateName) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                },
                                                onClick = {
                                                    val newMap = swaps.toMutableMap()
                                                    newMap.remove(templateName)
                                                    swaps = newMap
                                                    prefs.edit { putString("EXERCISE_SWAPS", gson.toJson(newMap)) }
                                                    
                                                    val existingSets = draftSetsMap[currentExName] ?: listOf(DraftSet())
                                                    draftSetsMap.remove(currentExName)
                                                    draftSetsMap[templateName] = existingSets
                                                    saveDraftsAsync()
                                                    expanded = false
                                                }
                                            )

                                            templateInfo.alternatives.forEach { alt ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            alt,
                                                            color = if (currentExName == alt) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                            fontWeight = if (currentExName == alt) FontWeight.Bold else FontWeight.Normal
                                                        )
                                                    },
                                                    onClick = {
                                                        val newMap = swaps.toMutableMap()
                                                        newMap[templateName] = alt
                                                        swaps = newMap
                                                        prefs.edit { putString("EXERCISE_SWAPS", gson.toJson(newMap)) }

                                                        val existingSets = draftSetsMap[currentExName] ?: listOf(DraftSet())
                                                        draftSetsMap.remove(currentExName)
                                                        draftSetsMap[alt] = existingSets
                                                        saveDraftsAsync()
                                                        expanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (info.gifUrl.isNotBlank()) {
                                AsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current)
                                        .data(info.gifUrl)
                                        .crossfade(true)
                                        .listener(
                                            onStart = { Log.d("COIL_DEBUG", "Starting load: ${info.gifUrl}") },
                                            onSuccess = { _, _ -> Log.d("COIL_DEBUG", "Success: ${info.gifUrl}") },
                                            onError = { _, result -> Log.e("COIL_DEBUG", "Error: ${info.gifUrl}", result.throwable) }
                                        )
                                        .build(),
                                    imageLoader = imageLoader,
                                    contentDescription = "Exercise Demonstration",
                                    placeholder = rememberVectorPainter(Icons.Default.Image),
                                    error = rememberVectorPainter(Icons.Default.Error),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(200.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .padding(vertical = 8.dp),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Fit
                                )
                            }

                            Text("Goal: ${ex.targetReps}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Text(info.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                            // SPORTS SCIENCE ADVICE PANEL
                            Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background, shape = MaterialTheme.shapes.small).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Personal Best:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                                    Text(if (pb != null) "${pb}kg" else "No Data Yet", fontWeight = FontWeight.Black, color = if (pb != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary)
                                }

                                val startWeight = if (pb != null && info.startPercentOfPb > 0) "${(pb!! * info.startPercentOfPb).roundToInt()}kg" else "Light Warmup"
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Start Weight (${(info.startPercentOfPb * 100).toInt()}%):", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                                    Text(startWeight, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                                }

                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Rec. Increments:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                                    Text(info.incrementAdvice, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            val setsForThisEx = draftSetsMap[currentExName] ?: emptyList()

                            setsForThisEx.forEachIndexed { index, draftSet ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("Set ${index + 1}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(40.dp))

                                    OutlinedTextField(
                                        value = draftSet.weight,
                                        onValueChange = { newWeight ->
                                            val newList = setsForThisEx.toMutableList()
                                            newList[index] = draftSet.copy(weight = newWeight)
                                            draftSetsMap[currentExName] = newList
                                            saveDraftsAsync()
                                        },
                                        label = { Text("kg") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )

                                    OutlinedTextField(
                                        value = draftSet.reps,
                                        onValueChange = { newReps ->
                                            val newList = setsForThisEx.toMutableList()
                                            newList[index] = draftSet.copy(reps = newReps)
                                            draftSetsMap[currentExName] = newList
                                            saveDraftsAsync()
                                        },
                                        label = { Text("Reps") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )

                                    IconButton(onClick = {
                                        val newList = setsForThisEx.toMutableList()
                                        newList.removeAt(index)
                                        draftSetsMap[currentExName] = newList
                                        saveDraftsAsync()
                                    }) { Icon(Icons.Default.Delete, contentDescription = "Delete Set", tint = MaterialTheme.colorScheme.error) }
                                }
                            }

                            TextButton(onClick = {
                                val newList = setsForThisEx.toMutableList()
                                newList.add(DraftSet())
                                draftSetsMap[currentExName] = newList
                                saveDraftsAsync()
                            }) {
                                Icon(Icons.Default.AddCircle, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Set")
                            }
                        }
                    }
                }
            } else {
                Text("No structured gym exercises today. Just log the RPE to mark it complete!", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
            }

            val canLog = isToday || existingWorkout != null

            if (canLog) {
                // SESSION WRAP UP (Only visible if it's today or a past edit)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Session Wrap-Up", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleLarge)
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(value = rpeString, onValueChange = { rpeString = it; saveDraftsAsync() }, label = { Text("Session RPE (1-10)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(value = notesString, onValueChange = { notesString = it; saveDraftsAsync() }, label = { Text("Notes / Gamification Triggers") }, modifier = Modifier.fillMaxWidth().height(100.dp), maxLines = 4)
                    }
                }

                Button(
                    onClick = {
                        val rpe = rpeString.toIntOrNull() ?: 5
                        val finalSets = mutableListOf<ExerciseSetEntity>()
                        draftSetsMap.forEach { (exName, draftList) ->
                            draftList.forEach { draft ->
                                val weight = draft.weight.toFloatOrNull()
                                val reps = draft.reps.toIntOrNull()
                                if (weight != null || reps != null) {
                                    finalSets.add(
                                        ExerciseSetEntity(
                                            id = UUID.randomUUID().toString(),
                                            workoutSessionId = "",
                                            exerciseName = exName,
                                            weight = weight,
                                            reps = reps,
                                            durationSeconds = null,
                                            createdAt = Date(),
                                            updatedAt = Date()
                                        )
                                    )
                                }
                            }
                        }

                        viewModel.saveStructuredWorkout(mission, rpe, notesString, finalSets, existingWorkout?.id)
                        
                        if (existingWorkout == null) {
                            prefs.edit { remove("DRAFT_RPE"); remove("DRAFT_NOTES"); remove("DRAFT_SETS") }
                            showCelebration = true
                            coroutineScope.launch {
                                kotlinx.coroutines.delay(1500L) // Fixed delay
                                onBackNav()
                            }
                        } else {
                            Toast.makeText(context, "Mission Updated!", Toast.LENGTH_SHORT).show()
                            onBackNav()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) {
                    Text(if (existingWorkout != null) "Update Mission & Sync" else "Complete Mission & Sync", style = MaterialTheme.typography.titleMedium)
                }
            } else {
                // LOOK-AHEAD PREVIEW MESSAGE
                Card(
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Text(
                        text = "This is a preview of a future mission. You can log your results on the actual day.",
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

        // --- FULL SCREEN CELEBRATION OVERLAY ---
        AnimatedVisibility(
            visible = showCelebration,
            enter = slideInVertically(initialOffsetY = { it }, animationSpec = tween(500, easing = EaseOutBack)) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }, animationSpec = tween(500, easing = EaseInBack)) + fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.primary)
                    // Consume touches so user can't tap buttons underneath while animating
                    .pointerInput(Unit) { detectTapGestures { } },
                contentAlignment = Alignment.Center
            ) {
                ConfettiOverlay()

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = "Mission Accomplished",
                        tint = Color.White,
                        modifier = Modifier.size(120.dp)
                    )
                    Text(
                        "Mission Accomplished!",
                        color = Color.White,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Black,
                        fontSize = 32.sp
                    )
                }
            }
        }
    }
}

@Composable
fun ConfettiOverlay() {
    val colors = listOf(Color.Red, Color.Yellow, Color.Green, Color.Blue, Color.Cyan, Color.Magenta)
    
    val particles = remember {
        List(50) {
            Triple(
                (0..100).random() / 100f, // x
                (0..100).random() / 100f, // delay
                colors.random()
            )
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        
        particles.forEach { (xPos, delay, color) ->
            // Simple loop based on time
            val progress = ((System.currentTimeMillis() % 2000) / 2000f + delay) % 1.0f
            val y = progress * h
            val x = xPos * w
            
            drawRect(
                color = color,
                topLeft = androidx.compose.ui.geometry.Offset(x, y),
                size = androidx.compose.ui.geometry.Size(10.dp.toPx(), 10.dp.toPx())
            )
        }
    }
}
