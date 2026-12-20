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
    abstract fun detoxHabitDao(): DetoxHabitDao
    abstract fun detoxLogDao(): DetoxLogDao
    abstract fun dailyAnchorDao(): DailyAnchorDao
    abstract fun legacyMetadataDao(): LegacyMetadataDao

    companion object {
        const val DB_NAME = "nexa_offline.db"

        val ALL_MIGRATIONS: Array<Migration> = emptyArray()

        @Volatile
        private var INSTANCE: NexaDatabase? = null

        fun getInstance(context: Context): NexaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): NexaDatabase {
            return Room.databaseBuilder(context, NexaDatabase::class.java, DB_NAME)
                .addMigrations(*ALL_MIGRATIONS)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        db.execSQL(
                            "INSERT OR IGNORE INTO categories (id, name, colorHex, isSystem) VALUES ('cat_general', 'General', '#4C8BF5', 1)"
                        )
                        db.execSQL(
                            "INSERT OR IGNORE INTO categories (id, name, colorHex, isSystem) VALUES ('cat_unscheduled', 'Unscheduled', '#F59E0B', 1)"
                        )
                    }
                })
                .build()
        }
    }
}
