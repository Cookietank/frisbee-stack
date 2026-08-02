package com.example.frisbeetraining.domain

import java.time.LocalDate
import java.util.UUID

enum class MissionType { GYM, FIELD, RECOVERY, TOURNAMENT, TEAM_TRAINING }
enum class Team { SHEFFIELD_STEAL, OXFORD_UNI, OXFORD_TOWN, GB, NONE }
enum class TrainingFocus { SCRIM_TIME, SKILLS, PICKUP, GENERAL }

data class ExerciseTemplate(val name: String, val targetSets: Int, val targetReps: String)

data class WeeklyTraining(
    val id: String = UUID.randomUUID().toString(),
    val dayOfWeek: Int,
    val team: Team,
    val startTime: String,
    val endTime: String,
    val focus: TrainingFocus? = TrainingFocus.GENERAL,
    val isIndoor: Boolean? = false,
    val priority: Int? = 1
)

data class DailyMission(
    val phase: Int,
    val title: String,
    val description: String,
    val type: MissionType,
    val team: Team = Team.NONE,
    val exercises: List<ExerciseTemplate> = emptyList()
)

object OxfordTermEngine {
    fun isTermTime(date: LocalDate): Boolean {
        val hilary26 = LocalDate.of(2026, 1, 18)..LocalDate.of(2026, 3, 14)
        val trinity26 = LocalDate.of(2026, 4, 26)..LocalDate.of(2026, 6, 20)
        val michaelmas26 = LocalDate.of(2026, 10, 11)..LocalDate.of(2026, 12, 5)
        val hilary27 = LocalDate.of(2027, 1, 17)..LocalDate.of(2027, 3, 13)
        val trinity27 = LocalDate.of(2027, 4, 25)..LocalDate.of(2027, 6, 19)
        return (date in hilary26) || (date in trinity26) || (date in michaelmas26) || (date in hilary27) || (date in trinity27)
    }
}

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

    fun getTodaysMission(
        date: LocalDate = LocalDate.now(),
        readiness: ReadinessLevel = ReadinessLevel.UNKNOWN,
        daysUntilNextTournament: Int? = null,
        daysUntilGbTrial: Int? = null, // <--- NEW PARAMETER
        weeklyTrainings: List<WeeklyTraining> = emptyList(),
        exerciseSwaps: Map<String, String> = emptyMap(),
        gcalLocation: String? = null,
        pastWorkouts: List<com.example.frisbeetraining.data.local.entity.WorkoutEntity> = emptyList()
    ): DailyMission {
        val phase = getCurrentPhase(date)
        val dayOfWeek = date.dayOfWeek.value
        val isOxfordTerm = OxfordTermEngine.isTermTime(date)

        // 1. FILTER TRAININGS BASED ON LOCATION/TERM TIME
        val activeTrainings = weeklyTrainings.filter { training ->
            if (isOxfordTerm) training.team != Team.SHEFFIELD_STEAL
            else training.team != Team.OXFORD_UNI && training.team != Team.OXFORD_TOWN
        }

        // 2. GET ALL TRAININGS FOR TODAY & SORT BY PRIORITY
        val trainingsToday = activeTrainings.filter { it.dayOfWeek == dayOfWeek }.sortedBy { it.priority ?: 1 }
        val primaryTraining = trainingsToday.firstOrNull()

        // 3. GENERATE BASELINE MISSION
        var baseMission = if (primaryTraining != null) {
            val primaryTeamName = when(primaryTraining.team) {
                Team.SHEFFIELD_STEAL -> "Sheffield Steal"
                Team.OXFORD_UNI -> "Oxford Uni (OW!)"
                Team.OXFORD_TOWN -> "Oxford Town"
                Team.GB -> "GB Squad"
                Team.NONE -> "Team"
            }

            val env = if (primaryTraining.isIndoor == true) "Indoor" else "Outdoor"
            val title = if (trainingsToday.size > 1) "Double Session: $primaryTeamName" else "$primaryTeamName ($env)"

            val descBuilder = StringBuilder()

            // NEW: Inject GCal Location if we have it!
            if (!gcalLocation.isNullOrBlank()) {
                descBuilder.append("\uD83D\uDCCD Location: $gcalLocation\n\n")
            }

            if (trainingsToday.size > 1) descBuilder.append("Multiple sessions detected. Ensure adequate fueling.\n\n")

            trainingsToday.forEach { t ->
                val tName = when(t.team) { Team.SHEFFIELD_STEAL -> "Steal"; Team.OXFORD_UNI -> "Uni"; Team.OXFORD_TOWN -> "Town"; Team.GB -> "GB"; Team.NONE -> "Unknown" }
                val tEnv = if (t.isIndoor == true) "Indoor" else "Outdoor"
                val fStr = when(t.focus ?: TrainingFocus.GENERAL) {
                    TrainingFocus.SCRIM_TIME -> "Scrimmage heavy."
                    TrainingFocus.SKILLS -> "Skills focus."
                    TrainingFocus.PICKUP -> "Pickup flow."
                    TrainingFocus.GENERAL -> "General practice."
                }
                descBuilder.append("• $tName $tEnv (${t.startTime}-${t.endTime}): $fStr\n")
            }

            DailyMission(
                phase = phase,
                title = title,
                description = descBuilder.toString().trim(),
                type = MissionType.TEAM_TRAINING,
                team = primaryTraining.team,
                exercises = emptyList()
            )
        } else {
            // Default Baseline Logic
            when (dayOfWeek) {
                1 -> DailyMission(phase, "Heavy Lower Body", "Focus on eccentric braking strength.", MissionType.GYM, Team.NONE, listOf(
                    ExerciseTemplate("Trap Bar Deadlift", 4, "5 reps @ 80% 1RM"),
                    ExerciseTemplate("Bulgarian Split Squats", 3, "8 reps / leg"),
                    ExerciseTemplate("Nordic Hamstring Curls", 3, "6 reps (Eccentric focus)")
                ))
                2 -> DailyMission(phase, "High-Velocity Sprints", "Max velocity mechanics. Full recovery between reps.", MissionType.FIELD)
                3 -> DailyMission(phase, "Active Recovery", "Light mobility, foam rolling, and biomechanical maintenance.", MissionType.RECOVERY)
                4 -> DailyMission(phase, "Contrast Gym (Power)", "Rate of Force Development (RFD) focus. Move weight fast.", MissionType.GYM, Team.NONE, listOf(
                    ExerciseTemplate("Heavy Squat -> Box Jump", 3, "3 Squats -> 30s rest -> 3 Jumps"),
                    ExerciseTemplate("Single-leg Calf Raises", 3, "12 reps"),
                    ExerciseTemplate("Pallof Press", 3, "10 reps / side")
                ))
                5 -> DailyMission(phase, "COD Field Session", "Partner-resisted decelerations and Reactive L-Drills.", MissionType.FIELD)
                6 -> DailyMission(phase, "Rest / Mobility", "Complete physical rest or light stretching.", MissionType.RECOVERY)
                else -> DailyMission(phase, "Rest Day", "Complete physical rest and mental reset.", MissionType.RECOVERY)
            }

        }

        // 3.7 TOURNAMENT DAY OVERRIDE (If an event is EXACTLY today)
        if (daysUntilNextTournament != null && daysUntilNextTournament == 0) {
            baseMission = DailyMission(
                phase = phase,
                title = "Tournament Day",
                description = "CALENDAR OVERRIDE: Peak performance mode. Execute team strategy. Nutrition and hydration are top priority.",
                type = MissionType.TOURNAMENT,
                team = Team.NONE,
                exercises = emptyList()
            )
        }
        // 3.5 AUTO-REGULATION (Volume Management based on past RPE)
        val lastSameMission = pastWorkouts
            .filter { it.name.contains(baseMission.title.substringBefore(" (")) }
            // FIX: Only evaluate workouts that happened STRICTLY BEFORE the date we are scheduling!
            .filter {
                val workoutDateLocal = it.workoutDate.toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                workoutDateLocal.isBefore(date)
            }
            .maxByOrNull { it.workoutDate }

        if (lastSameMission != null && (lastSameMission.rpe ?: 5) >= 9 && baseMission.exercises.isNotEmpty()) {
            baseMission = baseMission.copy(
                title = "${baseMission.title} (Auto-Regulated)",
                description = "AUTO-REGULATION: You logged an RPE of ${lastSameMission.rpe} last time. Target sets have been reduced by 1 to prevent CNS burnout.\n\n" + baseMission.description,
                exercises = baseMission.exercises.map { ex -> ex.copy(targetSets = maxOf(1, ex.targetSets - 1)) }
            )
        }

        // 4. APPLY BIOMETRIC OVERRIDES (Fixed the primaryTraining reference!)
        var finalMission = when (readiness) {
            ReadinessLevel.HIGH_RISK -> {
                if (baseMission.type == MissionType.GYM) {
                    baseMission.copy(title = "${baseMission.title} (DELOAD)", description = "CRITICAL: Sleep < 6.5h. CNS under-recovered. Scale down weights by 15%.", exercises = baseMission.exercises.map { it.copy(targetReps = "Light load, -15% weight") })
                } else if (baseMission.type == MissionType.FIELD || baseMission.type == MissionType.TEAM_TRAINING) {
                    baseMission.copy(title = "Active Recovery (OVERRIDE)", description = "CRITICAL: High injury risk detected. Do not sprint today. Skip team practice or attend as non-contact only.", type = MissionType.RECOVERY, team = Team.NONE, exercises = emptyList())
                } else baseMission
            }
            ReadinessLevel.FATIGUED -> {
                if (baseMission.type == MissionType.FIELD || baseMission.type == MissionType.GYM || baseMission.type == MissionType.TEAM_TRAINING) {
                    baseMission.copy(description = "WARNING: RHR elevated (+5 bpm). Systemic fatigue detected. Cap RPE at 7 today.\n\n" + baseMission.description)
                } else baseMission
            }
            ReadinessLevel.PRIME -> {
                if (baseMission.type == MissionType.RECOVERY && primaryTraining == null) {
                    DailyMission(phase = phase, title = "Bonus: CNS Primed Speed Work", description = "You are in Prime Readiness. Optional: Swap for a Max Velocity Sprint session.", type = MissionType.FIELD, exercises = listOf(ExerciseTemplate("Flying 30m Sprints", 5, "1 rep (Full 3min rest)")))
                } else baseMission
            }
            else -> baseMission
        }

        // 5. STANDARD TOURNAMENT TAPER
        if (daysUntilNextTournament != null && daysUntilNextTournament in 1..2) {
            finalMission = finalMission.copy(
                title = "Pre-Tournament Taper",
                description = "CALENDAR OVERRIDE: You have an event in $daysUntilNextTournament days. Drop heavy volume.",
                type = MissionType.RECOVERY, team = Team.NONE, exercises = listOf(ExerciseTemplate("Light Foam Rolling", 1, "10 mins"))
            )
        }

        // 6. STRICT GB PEAKING ENGINE (T-21 Days)
        if (daysUntilGbTrial != null) {
            when (daysUntilGbTrial) {
                in 1..2 -> {
                    finalMission = finalMission.copy(
                        title = "GB Trial Taper",
                        description = "GB PEAKING (T-$daysUntilGbTrial): Absolute CNS Washout. No volume.",
                        type = MissionType.RECOVERY, team = Team.NONE, exercises = listOf(ExerciseTemplate("Light Foam Rolling", 1, "10 mins"))
                    )
                }
                in 3..7 -> {
                    if (finalMission.type == MissionType.GYM) {
                        finalMission = finalMission.copy(
                            title = "${finalMission.title} (Peaking Phase)",
                            description = "GB PEAKING (T-$daysUntilGbTrial): Maintain weight to keep CNS firing, but cut volume drastically.",
                            exercises = finalMission.exercises.map { it.copy(targetSets = 2, targetReps = "Maintain weight, cut reps in half") }
                        )
                    }
                }
                in 8..14 -> {
                    if (finalMission.type == MissionType.FIELD) {
                        finalMission = finalMission.copy(
                            title = "GB Benchmark Specificity",
                            description = "GB PEAKING (T-$daysUntilGbTrial): Overwrite standard COD with exact GB U24 testing standards.",
                            exercises = listOf(
                                ExerciseTemplate("30m Sprint", 4, "Max velocity. 3min rest."),
                                ExerciseTemplate("Pro-Agility (5-10-5)", 3, "Max effort directional change"),
                                ExerciseTemplate("155s Shuttle", 2, "Target: < 135s")
                            )
                        )
                    }
                }
                in 15..21 -> {
                    if (finalMission.type == MissionType.GYM) {
                        finalMission = finalMission.copy(
                            description = "GB PEAKING (T-$daysUntilGbTrial): Final overreaching block. Push RPE to 8.5/9.\n\n" + finalMission.description
                        )
                    }
                }
            }
        }

        val finalSwappedExercises = finalMission.exercises.map { ex ->
            val swappedName = exerciseSwaps[ex.name] ?: ex.name
            ex.copy(name = swappedName)
        }

        return finalMission.copy(exercises = finalSwappedExercises)
    }
}