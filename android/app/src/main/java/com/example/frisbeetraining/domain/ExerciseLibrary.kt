package com.example.frisbeetraining.domain

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ExerciseInfo(
    val name: String,
    val description: String,
    val alternatives: List<String>,
    val startPercentOfPb: Float = 0.50f,
    val incrementAdvice: String = "+ 2.5kg to 5kg per set",
    val gifUrl: String = ""
)

object ExerciseLibrary {
    private var externalExercises: Map<String, String> = emptyMap()
    private const val DATASET_VERSION = 2 // Cache buster for broken paths

    suspend fun syncExternalDataset(context: Context) {
        withContext(Dispatchers.IO) {
            val prefs = context.getSharedPreferences("frisbee_settings", Context.MODE_PRIVATE)
            val currentCachedVersion = prefs.getInt("EXERCISES_DATASET_VER", 0)
            var json = prefs.getString("EXERCISES_DATASET", null)

            // Force refresh if version mismatch (clears old media/ paths)
            if (json == null || currentCachedVersion < DATASET_VERSION) {
                try {
                    json = java.net.URL("https://raw.githubusercontent.com/hasaneyldrm/exercises-dataset/main/data/exercises.json").readText()
                    prefs.edit()
                        .putString("EXERCISES_DATASET", json)
                        .putInt("EXERCISES_DATASET_VER", DATASET_VERSION)
                        .apply()
                } catch (e: Exception) {
                    if (json == null) return@withContext
                }
            }

            try {
                val type = object : com.google.gson.reflect.TypeToken<Map<String, Any>>() {}.type
                val root: Map<String, Any> = com.google.gson.Gson().fromJson(json, type)
                val parsed = root["value"] as? List<Map<String, Any>> ?: emptyList()

                val map = mutableMapOf<String, String>()
                parsed.forEach { item ->
                    val name = (item["name"] as? String)?.lowercase()
                    val gifPath = (item["gif_url"] as? String) ?: (item["gifUrl"] as? String)

                    if (name != null && gifPath != null) {
                        // Repository pattern is videos/ID.gif
                        val cleanPath = gifPath.replace("https://raw.githubusercontent.com/hasaneyldrm/exercises-dataset/main/", "")
                        map[name] = "https://raw.githubusercontent.com/hasaneyldrm/exercises-dataset/main/$cleanPath"
                    }
                }
                externalExercises = map
            } catch (e: Exception) {}
        }
    }

    private val baseExercises = mapOf(
        "Trap Bar Deadlift" to ExerciseInfo(
            name = "Trap Bar Deadlift", description = "Stand inside hex bar, hinge at hips, drive through floor.",
            alternatives = listOf("Barbell Deadlift", "Dumbbell RDL"), startPercentOfPb = 0.60f, incrementAdvice = "+ 5kg to 10kg per set",
            gifUrl = "https://raw.githubusercontent.com/hasaneyldrm/exercises-dataset/main/videos/0811-jQGwmxN.gif"
        ),
        "Bulgarian Split Squats" to ExerciseInfo(
            name = "Bulgarian Split Squats", description = "Rear foot elevated. Drop back knee straight down.",
            alternatives = listOf("Walking Lunges", "Leg Press"), startPercentOfPb = 0.50f, incrementAdvice = "+ 2kg to 4kg per set",
            gifUrl = "https://raw.githubusercontent.com/hasaneyldrm/exercises-dataset/main/videos/0410-qx4fgX7.gif"
        ),
        "Walking Lunges" to ExerciseInfo(
            name = "Walking Lunges", description = "Take large steps forward, dropping back knee towards floor.",
            alternatives = listOf("Bulgarian Split Squats", "Leg Press"), startPercentOfPb = 0.50f, incrementAdvice = "+ 2kg per set",
            gifUrl = "https://raw.githubusercontent.com/hasaneyldrm/exercises-dataset/main/videos/1460-IZVHb27.gif"
        ),
        "Walking Lunge" to ExerciseInfo( // Map singular for dataset matching
            name = "Walking Lunge", description = "Take large steps forward, dropping back knee towards floor.",
            alternatives = listOf("Bulgarian Split Squats", "Leg Press"), startPercentOfPb = 0.50f, incrementAdvice = "+ 2kg per set",
            gifUrl = "https://raw.githubusercontent.com/hasaneyldrm/exercises-dataset/main/videos/1460-IZVHb27.gif"
        ),
        "Nordic Hamstring Curls" to ExerciseInfo(
            name = "Nordic Hamstring Curls", description = "Kneel, anchor feet, slowly lower chest to floor catching yourself.",
            alternatives = listOf("Lying Leg Curls"), startPercentOfPb = 0.0f, incrementAdvice = "Focus on slower eccentric fall.",
            gifUrl = "https://raw.githubusercontent.com/hasaneyldrm/exercises-dataset/main/videos/0016-VedGSby.gif"
        ),
        "Lying Leg Curls" to ExerciseInfo(
            name = "Lying Leg Curls", description = "Lie face down, curl weight towards glutes. Target hamstrings.",
            alternatives = listOf("Nordic Hamstring Curls"), startPercentOfPb = 0.40f, incrementAdvice = "+ 2.5kg per set",
            gifUrl = "https://raw.githubusercontent.com/hasaneyldrm/exercises-dataset/main/videos/0586-17lJ1kr.gif"
        ),
        "Lying Leg Curl" to ExerciseInfo( // Map singular for dataset matching
            name = "Lying Leg Curl", description = "Lie face down, curl weight towards glutes. Target hamstrings.",
            alternatives = listOf("Nordic Hamstring Curls"), startPercentOfPb = 0.40f, incrementAdvice = "+ 2.5kg per set",
            gifUrl = "https://raw.githubusercontent.com/hasaneyldrm/exercises-dataset/main/videos/0586-17lJ1kr.gif"
        ),
        "Dumbbell RDL" to ExerciseInfo(
            name = "Dumbbell RDL", description = "Hinge at hips with dumbbells, keeping back flat and slight knee bend.",
            alternatives = listOf("Barbell Deadlift", "Trap Bar Deadlift"), startPercentOfPb = 0.55f, incrementAdvice = "+ 2.5kg per set",
            gifUrl = "https://raw.githubusercontent.com/hasaneyldrm/exercises-dataset/main/videos/1459-rR0LJzx.gif"
        ),
        "Leg Press" to ExerciseInfo(
            name = "Leg Press", description = "Push platform away with legs. Maintain back contact with seat.",
            alternatives = listOf("Bulgarian Split Squats"), startPercentOfPb = 0.70f, incrementAdvice = "+ 10kg per set",
            gifUrl = "https://raw.githubusercontent.com/hasaneyldrm/exercises-dataset/main/videos/0739-10Z2DXU.gif"
        ),
        "Heavy Squat -> Box Jump" to ExerciseInfo(
            name = "Heavy Squat -> Box Jump", description = "Perform heavy back squat, rack weight, immediately perform max height box jump.",
            alternatives = listOf("Split Squat -> Broad Jump"), startPercentOfPb = 0.65f, incrementAdvice = "+ 5kg per set",
            gifUrl = "https://raw.githubusercontent.com/hasaneyldrm/exercises-dataset/main/videos/0099-gGNQmVt.gif"
        ),
        "Barbell Deadlift" to ExerciseInfo(
            name = "Barbell Deadlift", description = "Conventional deadlift. Build posterior chain max strength.",
            alternatives = listOf("Trap Bar Deadlift", "Dumbbell RDL"), startPercentOfPb = 0.60f, incrementAdvice = "+ 5kg to 10kg per set",
            gifUrl = "https://raw.githubusercontent.com/hasaneyldrm/exercises-dataset/main/videos/0032-ila4NZS.gif"
        )
    )

    fun getInfo(name: String): ExerciseInfo {
        val baseInfo = baseExercises[name] ?: ExerciseInfo(name, "Perform with strict, controlled mechanics.", emptyList())
        val datasetGifUrl = externalExercises[name.lowercase()] ?: baseInfo.gifUrl
        return baseInfo.copy(gifUrl = datasetGifUrl)
    }
}
