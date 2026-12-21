package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RazaberryDao {
    // Profile
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun getProfileOnce(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    // Routine Blocks
    @Query("SELECT * FROM routine_blocks WHERE dateIso = :dateIso ORDER BY startMin ASC, orderIndex ASC")
    fun observeRoutineForDate(dateIso: String): Flow<List<RoutineBlockEntity>>

    @Query("SELECT * FROM routine_blocks ORDER BY dateIso DESC, startMin ASC")
    fun observeAllRoutineBlocks(): Flow<List<RoutineBlockEntity>>

    @Query("SELECT * FROM routine_blocks WHERE dateIso = :dateIso ORDER BY startMin ASC")
    suspend fun getRoutineForDateOnce(dateIso: String): List<RoutineBlockEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutineBlock(block: RoutineBlockEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutineBlocks(blocks: List<RoutineBlockEntity>)

    @Update
    suspend fun updateRoutineBlock(block: RoutineBlockEntity)

    @Delete
    suspend fun deleteRoutineBlock(block: RoutineBlockEntity)

    @Query("DELETE FROM routine_blocks WHERE dateIso = :dateIso")
    suspend fun deleteRoutineForDate(dateIso: String)

    @Query("DELETE FROM routine_blocks WHERE dateIso = :dateIso AND isProtected = 0")
    suspend fun deleteUnprotectedRoutineForDate(dateIso: String)

    // Study Items
    @Query("SELECT * FROM study_items ORDER BY dateIso ASC, startTime ASC")
    fun observeStudyItems(): Flow<List<StudyItemEntity>>

    @Query("SELECT * FROM study_items ORDER BY dateIso ASC, startTime ASC")
    suspend fun getStudyItemsOnce(): List<StudyItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudyItem(item: StudyItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudyItems(items: List<StudyItemEntity>)

    @Update
    suspend fun updateStudyItem(item: StudyItemEntity)

    @Delete
    suspend fun deleteStudyItem(item: StudyItemEntity)

    @Query("DELETE FROM study_items WHERE isFromAi = 1 AND dateIso = :dateIso")
    suspend fun clearAiStudyForDate(dateIso: String)

    // Workout Days
    @Query("SELECT * FROM workout_days ORDER BY dayIndex ASC")
    fun observeWorkoutDays(): Flow<List<WorkoutDayEntity>>

    @Query("DELETE FROM workout_days")
    suspend fun clearWorkoutDays()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutDays(days: List<WorkoutDayEntity>)

    @Update
    suspend fun updateWorkoutDay(day: WorkoutDayEntity)

    // Exercises
    @Query("SELECT * FROM exercises ORDER BY muscleGroup ASC, name ASC")
    fun observeExercises(): Flow<List<ExerciseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercises(exercises: List<ExerciseEntity>)

    @Update
    suspend fun updateExercise(exercise: ExerciseEntity)

    @Query("UPDATE exercises SET isCompletedToday = 0")
    suspend fun resetExerciseCheckmarks()

    // Workout Logs
    @Query("SELECT * FROM workout_logs ORDER BY dateIso DESC, id DESC")
    fun observeWorkoutLogs(): Flow<List<WorkoutLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutLog(log: WorkoutLogEntity)

    // Harada Habits & Checks
    @Query("SELECT * FROM harada_habits ORDER BY pillar ASC, sortOrder ASC, id ASC")
    fun observeHaradaHabits(): Flow<List<HaradaHabitEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHaradaHabit(habit: HaradaHabitEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHaradaHabits(habits: List<HaradaHabitEntity>)

    @Delete
    suspend fun deleteHaradaHabit(habit: HaradaHabitEntity)

    @Query("SELECT * FROM harada_checks")
    fun observeHaradaChecks(): Flow<List<HaradaCheckEntity>>

    @Query("SELECT * FROM harada_checks WHERE habitId = :habitId AND dateIso = :dateIso LIMIT 1")
    suspend fun getHaradaCheck(habitId: Int, dateIso: String): HaradaCheckEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHaradaCheck(check: HaradaCheckEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHaradaChecks(checks: List<HaradaCheckEntity>)

    // Resolutions
    @Query("SELECT * FROM resolutions ORDER BY year DESC, priority ASC, id ASC")
    fun observeResolutions(): Flow<List<ResolutionEntity>>

    @Query("SELECT * FROM resolutions WHERE category = 'Fitness' AND status = 'Active'")
    suspend fun getActiveFitnessResolutions(): List<ResolutionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResolution(res: ResolutionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResolutions(resList: List<ResolutionEntity>)

    @Update
    suspend fun updateResolution(res: ResolutionEntity)

    @Delete
    suspend fun deleteResolution(res: ResolutionEntity)

    // Journal
    @Query("SELECT * FROM journal_entries ORDER BY dateIso DESC, id DESC")
    fun observeJournalEntries(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE dateIso = :dateIso LIMIT 1")
    suspend fun getJournalForDate(dateIso: String): JournalEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJournalEntry(entry: JournalEntryEntity)

    @Delete
    suspend fun deleteJournalEntry(entry: JournalEntryEntity)

    // Friends
    @Query("SELECT * FROM friends ORDER BY status ASC, name ASC")
    fun observeFriends(): Flow<List<FriendEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFriend(friend: FriendEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFriends(friends: List<FriendEntity>)

    @Update
    suspend fun updateFriend(friend: FriendEntity)

    @Delete
    suspend fun deleteFriend(friend: FriendEntity)

    // Community Posts
    @Query("SELECT * FROM community_posts ORDER BY id DESC")
    fun observeCommunityPosts(): Flow<List<CommunityPostEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCommunityPost(post: CommunityPostEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCommunityPosts(posts: List<CommunityPostEntity>)

    @Update
    suspend fun updateCommunityPost(post: CommunityPostEntity)

    @Delete
    suspend fun deleteCommunityPost(post: CommunityPostEntity)

    // Template Presets
    @Query("SELECT * FROM template_presets ORDER BY id DESC")
    fun observeTemplates(): Flow<List<TemplatePresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(template: TemplatePresetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplates(templates: List<TemplatePresetEntity>)

    @Delete
    suspend fun deleteTemplate(template: TemplatePresetEntity)

    // Cycle Logs
    @Query("SELECT * FROM cycle_logs ORDER BY dateIso DESC")
    fun observeCycleLogs(): Flow<List<CycleLogEntity>>

    @Query("SELECT * FROM cycle_logs WHERE dateIso = :dateIso LIMIT 1")
    suspend fun getCycleLogForDate(dateIso: String): CycleLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCycleLog(log: CycleLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCycleLogs(logs: List<CycleLogEntity>)

    // XP History
    @Query("SELECT * FROM xp_history ORDER BY dateIso DESC LIMIT 14")
    fun observeRecentXpHistory(): Flow<List<XpHistoryEntity>>

    @Query("SELECT * FROM xp_history WHERE dateIso = :dateIso LIMIT 1")
    suspend fun getXpHistoryForDate(dateIso: String): XpHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertXpHistory(entry: XpHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertXpHistories(entries: List<XpHistoryEntity>)

    // Reset helper
    @Query("DELETE FROM routine_blocks")
    suspend fun clearRoutineBlocks()

    @Query("DELETE FROM study_items")
    suspend fun clearStudyItems()

    @Query("DELETE FROM harada_checks")
    suspend fun clearHaradaChecks()

    @Query("DELETE FROM harada_habits")
    suspend fun clearHaradaHabits()

    @Query("DELETE FROM resolutions")
    suspend fun clearResolutions()

    @Query("DELETE FROM journal_entries")
    suspend fun clearJournalEntries()

    @Query("DELETE FROM friends")
    suspend fun clearFriends()

    @Query("DELETE FROM community_posts")
    suspend fun clearCommunityPosts()

    @Query("DELETE FROM template_presets")
    suspend fun clearTemplates()

    @Query("DELETE FROM cycle_logs")
    suspend fun clearCycleLogs()

    @Query("DELETE FROM xp_history")
    suspend fun clearXpHistory()

    @Query("DELETE FROM workout_logs")
    suspend fun clearWorkoutLogs()

    @Query("DELETE FROM exercises")
    suspend fun clearExercises()
}
