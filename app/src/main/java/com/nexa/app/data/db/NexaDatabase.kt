package com.nexa.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CategoryEntity::class,
        TaskEntity::class,
        SubtaskEntity::class,
        TaskCompletionEntity::class,
        TaskDayNoteEntity::class,
        TaskHistoryEntity::class,
        DailyNoteEntity::class,
        PersonalNoteEntity::class,
        GoalEntity::class,
        GoalMilestoneEntity::class,
        DetoxHabitEntity::class,
        DetoxLogEntity::class,
        DailyAnchorEntity::class,
        LegacyMetadataEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class NexaDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun taskDao(): TaskDao
    abstract fun subtaskDao(): SubtaskDao
    abstract fun taskCompletionDao(): TaskCompletionDao
    abstract fun taskDayNoteDao(): TaskDayNoteDao
    abstract fun taskHistoryDao(): TaskHistoryDao
    abstract fun dailyNoteDao(): DailyNoteDao
    abstract fun personalNoteDao(): PersonalNoteDao
    abstract fun goalDao(): GoalDao
    abstract fun goalMilestoneDao(): GoalMilestoneDao
    abstract fun detoxDao(): DetoxDao
    abstract fun dailyAnchorDao(): DailyAnchorDao
    abstract fun legacyMetadataDao(): LegacyMetadataDao

    companion object {
        const val CURRENT_SCHEMA_VERSION = 1

        // Explicit migration registry — NEVER call fallbackToDestructiveMigration()
        val ALL_MIGRATIONS: Array<Migration> = arrayOf(
            // Future schema upgrades register explicit SQL migrations here (e.g., MIGRATION_1_2)
        )

        @Volatile
        private var INSTANCE: NexaDatabase? = null

        fun getInstance(context: Context): NexaDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NexaDatabase::class.java,
                    "nexa_offline.db"
                )
                    .addMigrations(*ALL_MIGRATIONS)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
