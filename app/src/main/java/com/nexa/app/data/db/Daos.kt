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

    @Query("SELECT * FROM categories ORDER BY isSystem DESC, name ASC")
    suspend fun getAll(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(category: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(categories: List<CategoryEntity>)

    @Query("DELETE FROM categories WHERE id = :id AND isSystem = 0")
    suspend fun deleteCustom(id: String)

    @Query("DELETE FROM categories WHERE isSystem = 0")
    suspend fun deleteAllCustom()
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY isPinned DESC, sortOrder ASC, createdAtEpochMs ASC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY isPinned DESC, sortOrder ASC, createdAtEpochMs ASC")
    suspend fun getAll(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tasks: List<TaskEntity>)

    @Query("UPDATE tasks SET categoryId = :fallbackCategoryId WHERE categoryId = :deletedCategoryId")
    suspend fun reassignCategory(deletedCategoryId: String, fallbackCategoryId: String = "cat_general")

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM tasks")
    suspend fun deleteAll()
}

@Dao
interface SubtaskDao {
    @Query("SELECT * FROM subtasks ORDER BY sortOrder ASC")
    fun observeAll(): Flow<List<SubtaskEntity>>

    @Query("SELECT * FROM subtasks ORDER BY sortOrder ASC")
    suspend fun getAll(): List<SubtaskEntity>

    @Query("SELECT * FROM subtasks WHERE taskId = :taskId ORDER BY sortOrder ASC")
    suspend fun getForTask(taskId: String): List<SubtaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(subtask: SubtaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(subtasks: List<SubtaskEntity>)

    @Query("DELETE FROM subtasks WHERE taskId = :taskId")
    suspend fun deleteForTask(taskId: String)

    @Query("DELETE FROM subtasks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM subtasks")
    suspend fun deleteAll()
}

@Dao
interface TaskCompletionDao {
    @Query("SELECT * FROM task_completions")
    fun observeAll(): Flow<List<TaskCompletionEntity>>

    @Query("SELECT * FROM task_completions")
    suspend fun getAll(): List<TaskCompletionEntity>

    @Query("SELECT * FROM task_completions WHERE taskId = :taskId AND date = :date LIMIT 1")
    suspend fun get(taskId: String, date: String): TaskCompletionEntity?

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
    suspend fun getAll(): List<TaskDayNoteEntity>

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
    @Query("SELECT * FROM task_history ORDER BY timestampEpochMs DESC")
    fun observeAll(): Flow<List<TaskHistoryEntity>>

    @Query("SELECT * FROM task_history WHERE taskId = :taskId ORDER BY timestampEpochMs DESC")
    fun observeForTask(taskId: String): Flow<List<TaskHistoryEntity>>

    @Query("SELECT * FROM task_history ORDER BY timestampEpochMs DESC")
    suspend fun getAll(): List<TaskHistoryEntity>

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

    @Query("SELECT * FROM daily_notes ORDER BY date DESC")
    suspend fun getAll(): List<DailyNoteEntity>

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

    @Query("SELECT * FROM personal_notes ORDER BY isPinned DESC, updatedAtEpochMs DESC")
    suspend fun getAll(): List<PersonalNoteEntity>

    @Query("SELECT * FROM personal_notes WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PersonalNoteEntity?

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
    @Query("SELECT * FROM goals ORDER BY targetDate ASC, createdAtEpochMs ASC")
    fun observeAll(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals ORDER BY targetDate ASC, createdAtEpochMs ASC")
    suspend fun getAll(): List<GoalEntity>

    @Query("SELECT * FROM goals WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): GoalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(goal: GoalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(goals: List<GoalEntity>)

    @Query("UPDATE goals SET categoryId = :fallbackCategoryId WHERE categoryId = :deletedCategoryId")
    suspend fun reassignCategory(deletedCategoryId: String, fallbackCategoryId: String = "cat_general")

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM goals")
    suspend fun deleteAll()
}

@Dao
interface GoalMilestoneDao {
    @Query("SELECT * FROM goal_milestones ORDER BY sortOrder ASC")
    fun observeAll(): Flow<List<GoalMilestoneEntity>>

    @Query("SELECT * FROM goal_milestones ORDER BY sortOrder ASC")
    suspend fun getAll(): List<GoalMilestoneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(milestone: GoalMilestoneEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(milestones: List<GoalMilestoneEntity>)

    @Query("DELETE FROM goal_milestones WHERE goalId = :goalId")
    suspend fun deleteForGoal(goalId: String)

    @Query("DELETE FROM goal_milestones WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM goal_milestones")
    suspend fun deleteAll()
}

@Dao
interface DetoxHabitDao {
    @Query("SELECT * FROM detox_habits ORDER BY createdAtEpochMs ASC")
    fun observeAll(): Flow<List<DetoxHabitEntity>>

    @Query("SELECT * FROM detox_habits ORDER BY createdAtEpochMs ASC")
    suspend fun getAll(): List<DetoxHabitEntity>

    @Query("SELECT * FROM detox_habits WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DetoxHabitEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(habit: DetoxHabitEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(habits: List<DetoxHabitEntity>)

    @Query("DELETE FROM detox_habits WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM detox_habits")
    suspend fun deleteAll()
}

@Dao
interface DetoxLogDao {
    @Query("SELECT * FROM detox_logs ORDER BY timestampEpochMs DESC")
    fun observeAll(): Flow<List<DetoxLogEntity>>

    @Query("SELECT * FROM detox_logs ORDER BY timestampEpochMs DESC")
    suspend fun getAll(): List<DetoxLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: DetoxLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<DetoxLogEntity>)

    @Query("DELETE FROM detox_logs")
    suspend fun deleteAll()
}

@Dao
interface DailyAnchorDao {
    @Query("SELECT * FROM daily_anchors ORDER BY sortOrder ASC")
    fun observeAll(): Flow<List<DailyAnchorEntity>>

    @Query("SELECT * FROM daily_anchors ORDER BY sortOrder ASC")
    suspend fun getAll(): List<DailyAnchorEntity>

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
    suspend fun get(): LegacyMetadataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(meta: LegacyMetadataEntity)

    @Query("DELETE FROM legacy_metadata")
    suspend fun deleteAll()
}
