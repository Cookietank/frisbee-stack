package com.example.frisbeetraining.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.frisbeetraining.data.local.entity.ExerciseSetEntity
import com.example.frisbeetraining.data.local.entity.GamificationEntity
import com.example.frisbeetraining.data.local.entity.HealthMetricEntity
import com.example.frisbeetraining.data.local.entity.NutritionEntity
import com.example.frisbeetraining.data.local.entity.WorkoutEntity

@Database(
    entities = [
        WorkoutEntity::class,
        ExerciseSetEntity::class,
        HealthMetricEntity::class,
        NutritionEntity::class,       // Phase 6
        GamificationEntity::class     // Phase 6
    ],
    version = 2,                      // Upgraded Version!
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun frisbeeDao(): FrisbeeDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "frisbee_training_database",
                )
                    .fallbackToDestructiveMigration() // Safely rebuilds the tables for Version 2
                    .build().also { INSTANCE = it }
            }
        }
    }
}