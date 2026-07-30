package com.example.frisbeetraining.domain

data class ExerciseInfo(
    val name: String,
    val description: String,
    val alternatives: List<String>,
    val startPercentOfPb: Float = 0.50f, // Default 50% of PB for warmups
    val incrementAdvice: String = "+ 2.5kg to 5kg per set"
)

object ExerciseLibrary {
    private val exercises = mapOf(
        "Trap Bar Deadlift" to ExerciseInfo(
            name = "Trap Bar Deadlift",
            description = "Stand inside the hex bar, hinge at hips, drive through the floor. Keep chest up.",
            alternatives = listOf("Barbell Deadlift", "Dumbbell RDL", "Kettlebell Squat"),
            startPercentOfPb = 0.60f, // Start at 60% of max
            incrementAdvice = "+ 5kg to 10kg per set"
        ),
        "Bulgarian Split Squats" to ExerciseInfo(
            name = "Bulgarian Split Squats",
            description = "Rear foot elevated. Drop back knee straight down. High eccentric load.",
            alternatives = listOf("Walking Lunges", "Leg Press", "Goblet Squat"),
            startPercentOfPb = 0.50f,
            incrementAdvice = "+ 2kg to 4kg per set"
        ),
        "Nordic Hamstring Curls" to ExerciseInfo(
            name = "Nordic Hamstring Curls",
            description = "Kneel, anchor feet, slowly lower chest to floor catching yourself. Critical for deceleration.",
            alternatives = listOf("Lying Leg Curls", "Romanian Deadlift"),
            startPercentOfPb = 0.0f, // Bodyweight
            incrementAdvice = "Focus on slower eccentric fall rather than weight."
        ),
        "Heavy Squat -> Box Jump" to ExerciseInfo(
            name = "Heavy Squat -> Box Jump",
            description = "Perform heavy back squat, rack weight, immediately perform max height box jump for RFD.",
            alternatives = listOf("Split Squat -> Broad Jump"),
            startPercentOfPb = 0.65f,
            incrementAdvice = "+ 5kg per set (keep bar speed fast)"
        ),
        "Single-leg Calf Raises" to ExerciseInfo(
            name = "Single-leg Calf Raises",
            description = "Hold dumbbell, elevate toe, full stretch and contraction. Build ankle stiffness.",
            alternatives = listOf("Seated Calf Raise", "Pogo Jumps"),
            startPercentOfPb = 0.70f,
            incrementAdvice = "+ 2.5kg per set"
        ),
        "Pallof Press" to ExerciseInfo(
            name = "Pallof Press",
            description = "Anti-rotation core. Press cable/band straight out from chest and hold.",
            alternatives = listOf("Plank", "Russian Twist"),
            startPercentOfPb = 0.50f,
            incrementAdvice = "Move to heavier band/cable plate."
        )
    )

    fun getInfo(name: String) = exercises[name] ?: ExerciseInfo(name, "Perform with strict, controlled mechanics.", emptyList())
}