package com.example.frisbeetraining.domain

import java.time.LocalDate

enum class MissionType { GYM, FIELD, RECOVERY, TOURNAMENT }

data class ExerciseTemplate(val name: String, val targetSets: Int, val targetReps: String)

data class DailyMission(
    val phase: Int,
    val title: String,
    val description: String,
    val type: MissionType,
    val exercises: List<ExerciseTemplate> = emptyList()
)

object TrainingEngine {

    fun getCurrentPhase(date: LocalDate = LocalDate.now()): Int {
        return when (date.monthValue) {
            10, 11 -> 1
            12, 1 -> 2
            2, 3 -> 3
            4 -> 4
            5, 6 -> 5
            else -> 6
        }
    }

    fun getTodaysMission(date: LocalDate = LocalDate.now(), readiness: ReadinessLevel = ReadinessLevel.UNKNOWN, daysUntilNextTournament: Int? = null): DailyMission {
        val phase = getCurrentPhase(date)
        val dayOfWeek = date.dayOfWeek.value

        val baseMission = when (dayOfWeek) {
            // ... (keep your existing dayOfWeek mapping here!) ...
            1 -> DailyMission(phase, "Heavy Lower Body", "Focus on eccentric braking strength for deceleration mechanics.", MissionType.GYM, listOf(
                ExerciseTemplate("Trap Bar Deadlift", 4, "5 reps @ 80% 1RM"),
                ExerciseTemplate("Bulgarian Split Squats", 3, "8 reps / leg"),
                ExerciseTemplate("Nordic Hamstring Curls", 3, "6 reps (Eccentric focus)")
            ))
            2 -> DailyMission(phase, "Uni Indoors / Track", "High-intensity multidirectional cutting. Focus on 45° plants.", MissionType.FIELD)
            3 -> DailyMission(phase, "Active Recovery", "Light mobility, foam rolling, and biomechanical maintenance.", MissionType.RECOVERY)
            4 -> DailyMission(phase, "Contrast Gym (Power)", "Rate of Force Development (RFD) focus. Move weight fast.", MissionType.GYM, listOf(
                ExerciseTemplate("Heavy Squat -> Box Jump", 3, "3 Squats -> 30s rest -> 3 Jumps"),
                ExerciseTemplate("Single-leg Calf Raises", 3, "12 reps (Ankle stiffness)"),
                ExerciseTemplate("Pallof Press", 3, "10 reps / side")
            ))
            5 -> DailyMission(phase, "COD Field Session", "Partner-resisted decelerations and Reactive L-Drills. 1:4 Work:Rest ratio.", MissionType.FIELD)
            6 -> DailyMission(phase, "Town Team / Rest", "Match day or complete physical rest.", MissionType.TOURNAMENT)
            else -> DailyMission(phase, "Match Day / Rest", "Focus on technical execution and injury avoidance.", MissionType.TOURNAMENT)
        }

        // Apply Biometric Readiness overrides
        var finalMission = when (readiness) {
            // ... (keep your existing readiness overrides here!) ...
            ReadinessLevel.HIGH_RISK -> {
                if (baseMission.type == MissionType.GYM) {
                    baseMission.copy(
                        title = "${baseMission.title} (DELOAD)",
                        description = "CRITICAL: Sleep < 6.5h. CNS is under-recovered. Scale down weights by 15%.",
                        exercises = baseMission.exercises.map { it.copy(targetReps = "Light load, -15% weight") }
                    )
                } else if (baseMission.type == MissionType.FIELD) {
                    baseMission.copy(
                        title = "Active Recovery (OVERRIDE)",
                        description = "CRITICAL: High injury risk detected. Do not sprint today. Swap field session for foam rolling.",
                        type = MissionType.RECOVERY,
                        exercises = emptyList()
                    )
                } else baseMission
            }
            ReadinessLevel.FATIGUED -> {
                if (baseMission.type == MissionType.FIELD || baseMission.type == MissionType.GYM) {
                    baseMission.copy(description = "WARNING: RHR elevated (+5 bpm). Systemic fatigue detected. Cap RPE at 7 today.")
                } else baseMission
            }
            ReadinessLevel.PRIME -> {
                if (baseMission.type == MissionType.RECOVERY) {
                    DailyMission(
                        phase = phase,
                        title = "Bonus: CNS Primed Speed Work",
                        description = "You are in Prime Readiness. Optional: Swap for a Max Velocity Sprint session.",
                        type = MissionType.FIELD,
                        exercises = listOf(ExerciseTemplate("Flying 30m Sprints", 5, "1 rep (Full 3min rest)"))
                    )
                } else baseMission
            }
            else -> baseMission
        }

        // --- NEW: CALENDAR TAPER OVERRIDE ---
        if (daysUntilNextTournament != null && daysUntilNextTournament in 1..2) {
            finalMission = finalMission.copy(
                title = "Pre-Tournament Taper",
                description = "CALENDAR OVERRIDE: You have a major event in $daysUntilNextTournament days. Drop all heavy volume. Central Nervous System priming only.",
                type = MissionType.RECOVERY,
                exercises = listOf(
                    ExerciseTemplate("Light Foam Rolling", 1, "10 mins"),
                    ExerciseTemplate("Band Activations", 2, "15 reps"),
                    ExerciseTemplate("Visualization & Gameplan", 1, "15 mins")
                )
            )
        }

        return finalMission
    }
}