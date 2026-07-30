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
import com.example.frisbeetraining.data.local.entity.GoldenTargetEntity
import com.example.frisbeetraining.data.local.entity.CalendarEventEntity


@Database(
    entities = [
        WorkoutEntity::class,
        ExerciseSetEntity::class,
        HealthMetricEntity::class,
        NutritionEntity::class,
        GamificationEntity::class,
        GoldenTargetEntity::class,
        CalendarEventEntity::class
    ],
    version = 4,                      // Upgraded Version!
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