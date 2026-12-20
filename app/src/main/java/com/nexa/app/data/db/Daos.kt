package com.nexa.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY isSystem DESC, name ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories")
    suspend fun getAllNow(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(category: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(categories: List<CategoryEntity>)

    @Query("DELETE FROM categories WHERE id = :id AND isSystem = 0")
    suspend fun deleteCustom(id: String)
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY isPinned DESC, sortOrder ASC, createdAtEpochMs ASC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks")
    suspend fun getAllNow(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tasks: List<TaskEntity>)

    @Update
    suspend fun update(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE tasks SET categoryId = :replacementId WHERE categoryId = :oldCategoryId")
    suspend fun reassignCategory(oldCategoryId: String, replacementId: String)

    @Query("DELETE FROM tasks")
    suspend fun deleteAll()
}

@Dao
interface SubtaskDao {
    @Query("SELECT * FROM subtasks ORDER BY sortOrder ASC")
    fun observeAll(): Flow<List<SubtaskEntity>>

    @Query("SELECT * FROM subtasks WHERE taskId = :taskId ORDER BY sortOrder ASC")
    suspend fun getForTask(taskId: String): List<SubtaskEntity>

    @Query("SELECT * FROM subtasks")
    suspend fun getAllNow(): List<SubtaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(subtask: SubtaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(subtasks: List<SubtaskEntity>)

    @Query("DELETE FROM subtasks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM subtasks WHERE taskId = :taskId")
    suspend fun deleteForTask(taskId: String)

    @Query("DELETE FROM subtasks")
    suspend fun deleteAll()
}

@Dao
interface TaskCompletionDao {
    @Query("SELECT * FROM task_completions")
    fun observeAll(): Flow<List<TaskCompletionEntity>>

    @Query("SELECT * FROM task_completions WHERE taskId = :taskId AND date = :date LIMIT 1")
    suspend fun get(taskId: String, date: String): TaskCompletionEntity?

    @Query("SELECT * FROM task_completions")
    suspend fun getAllNow(): List<TaskCompletionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(completion: TaskCompletionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(completions: List<TaskCompletionEntity>)

    @Query("DELETE FROM task_completions")
    suspend fun deleteAll()
}

@Dao
interface TaskDayNoteDao {
    @Query("SELECT * FROM task_day_notes")
    fun observeAll(): Flow<List<TaskDayNoteEntity>>

    @Query("SELECT * FROM task_day_notes")
    suspend fun getAllNow(): List<TaskDayNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: TaskDayNoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(notes: List<TaskDayNoteEntity>)

    @Query("DELETE FROM task_day_notes WHERE taskId = :taskId AND date = :date")
    suspend fun delete(taskId: String, date: String)

    @Query("DELETE FROM task_day_notes")
    suspend fun deleteAll()
}

@Dao
interface TaskHistoryDao {
    @Query("SELECT * FROM task_history WHERE taskId = :taskId ORDER BY timestampEpochMs DESC")
    fun observeForTask(taskId: String): Flow<List<TaskHistoryEntity>>

    @Query("SELECT * FROM task_history ORDER BY timestampEpochMs DESC")
    fun observeAll(): Flow<List<TaskHistoryEntity>>

    @Query("SELECT * FROM task_history ORDER BY timestampEpochMs DESC")
    suspend fun getAllNow(): List<TaskHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: TaskHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<TaskHistoryEntity>)

    @Query("DELETE FROM task_history")
    suspend fun deleteAll()
}

@Dao
interface DailyNoteDao {
    @Query("SELECT * FROM daily_notes ORDER BY date DESC")
    fun observeAll(): Flow<List<DailyNoteEntity>>

    @Query("SELECT * FROM daily_notes")
    suspend fun getAllNow(): List<DailyNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: DailyNoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(notes: List<DailyNoteEntity>)

    @Query("DELETE FROM daily_notes")
    suspend fun deleteAll()
}

@Dao
interface PersonalNoteDao {
    @Query("SELECT * FROM personal_notes ORDER BY isPinned DESC, updatedAtEpochMs DESC")
    fun observeAll(): Flow<List<PersonalNoteEntity>>

    @Query("SELECT * FROM personal_notes")
    suspend fun getAllNow(): List<PersonalNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: PersonalNoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(notes: List<PersonalNoteEntity>)

    @Query("DELETE FROM personal_notes WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM personal_notes")
    suspend fun deleteAll()
}

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals ORDER BY isCompleted ASC, targetDate ASC")
    fun observeAll(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals")
    suspend fun getAllNow(): List<GoalEntity>

    @Query("SELECT * FROM goals WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): GoalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(goal: GoalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(goals: List<GoalEntity>)

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM goals")
    suspend fun deleteAll()
}

@Dao
interface GoalMilestoneDao {
    @Query("SELECT * FROM goal_milestones ORDER BY targetDate ASC, sortOrder ASC")
    fun observeAll(): Flow<List<GoalMilestoneEntity>>

    @Query("SELECT * FROM goal_milestones")
    suspend fun getAllNow(): List<GoalMilestoneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(milestone: GoalMilestoneEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(milestones: List<GoalMilestoneEntity>)

    @Query("DELETE FROM goal_milestones WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM goal_milestones WHERE goalId = :goalId")
    suspend fun deleteForGoal(goalId: String)

    @Query("DELETE FROM goal_milestones")
    suspend fun deleteAll()
}

@Dao
interface DetoxDao {
    @Query("SELECT * FROM detox_habits ORDER BY createdAtEpochMs ASC")
    fun observeHabits(): Flow<List<DetoxHabitEntity>>

    @Query("SELECT * FROM detox_logs ORDER BY timestampEpochMs DESC")
    fun observeLogs(): Flow<List<DetoxLogEntity>>

    @Query("SELECT * FROM detox_habits")
    suspend fun getHabitsNow(): List<DetoxHabitEntity>

    @Query("SELECT * FROM detox_logs")
    suspend fun getLogsNow(): List<DetoxLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabit(habit: DetoxHabitEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabits(habits: List<DetoxHabitEntity>)

    @Query("DELETE FROM detox_habits WHERE id = :id")
    suspend fun deleteHabit(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: DetoxLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogs(logs: List<DetoxLogEntity>)

    @Query("DELETE FROM detox_logs WHERE habitId = :habitId")
    suspend fun deleteLogsForHabit(habitId: String)

    @Query("DELETE FROM detox_habits")
    suspend fun deleteAllHabits()

    @Query("DELETE FROM detox_logs")
    suspend fun deleteAllLogs()
}

@Dao
interface DailyAnchorDao {
    @Query("SELECT * FROM daily_anchors ORDER BY sortOrder ASC")
    fun observeAll(): Flow<List<DailyAnchorEntity>>

    @Query("SELECT * FROM daily_anchors")
    suspend fun getAllNow(): List<DailyAnchorEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(anchor: DailyAnchorEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(anchors: List<DailyAnchorEntity>)

    @Query("DELETE FROM daily_anchors WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM daily_anchors")
    suspend fun deleteAll()
}

@Dao
interface LegacyMetadataDao {
    @Query("SELECT * FROM legacy_metadata WHERE id = 'singleton' LIMIT 1")
    fun observe(): Flow<LegacyMetadataEntity?>

    @Query("SELECT * FROM legacy_metadata WHERE id = 'singleton' LIMIT 1")
    suspend fun getNow(): LegacyMetadataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(metadata: LegacyMetadataEntity)
}
