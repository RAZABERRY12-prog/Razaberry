package com.example.data

import com.example.core.DateUtils
import com.example.data.local.*
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray

data class FriendBlock(
    val title: String,
    val startMin: Int,
    val endMin: Int,
    val category: String
)

data class MutualFreeSlot(
    val startMin: Int,
    val endMin: Int,
    val label: String
)

class RazaberryRepository(private val dao: RazaberryDao) {

    val profile: Flow<UserProfileEntity?> = dao.observeProfile()
    val allRoutineBlocks: Flow<List<RoutineBlockEntity>> = dao.observeAllRoutineBlocks()
    val studyItems: Flow<List<StudyItemEntity>> = dao.observeStudyItems()
    val workoutDays: Flow<List<WorkoutDayEntity>> = dao.observeWorkoutDays()
    val exercises: Flow<List<ExerciseEntity>> = dao.observeExercises()
    val workoutLogs: Flow<List<WorkoutLogEntity>> = dao.observeWorkoutLogs()
    val haradaHabits: Flow<List<HaradaHabitEntity>> = dao.observeHaradaHabits()
    val haradaChecks: Flow<List<HaradaCheckEntity>> = dao.observeHaradaChecks()
    val resolutions: Flow<List<ResolutionEntity>> = dao.observeResolutions()
    val journalEntries: Flow<List<JournalEntryEntity>> = dao.observeJournalEntries()
    val friends: Flow<List<FriendEntity>> = dao.observeFriends()
    val communityPosts: Flow<List<CommunityPostEntity>> = dao.observeCommunityPosts()
    val templates: Flow<List<TemplatePresetEntity>> = dao.observeTemplates()
    val cycleLogs: Flow<List<CycleLogEntity>> = dao.observeCycleLogs()
    val recentXpHistory: Flow<List<XpHistoryEntity>> = dao.observeRecentXpHistory()

    fun observeRoutineForDate(dateIso: String): Flow<List<RoutineBlockEntity>> =
        dao.observeRoutineForDate(dateIso)

    suspend fun ensureSeeded() {
        SeedData.populateIfEmpty(dao)
    }

    suspend fun resetAllDemoData() {
        SeedData.resetDemoData(dao)
    }

    suspend fun saveProfileAndRecalculate(profile: UserProfileEntity, targetDateIso: String, regenerateWorkout: Boolean = false) {
        dao.upsertProfile(profile)
        val study = dao.getStudyItemsOnce()
        // Recalculate targetDateIso and today cleanly
        val dates = listOf(DateUtils.todayIso(), targetDateIso).distinct()
        dates.forEach { d ->
            dao.deleteRoutineForDate(d)
            dao.insertRoutineBlocks(SeedData.buildSmartDailyRoutine(profile, d, study, isSeedCompleted = false))
        }
        if (regenerateWorkout) {
            dao.clearWorkoutDays()
            dao.insertWorkoutDays(SeedData.buildWorkoutSplit(profile.workoutSplit, profile.workoutDurationMins))
        }
    }

    suspend fun updateProfileOnly(profile: UserProfileEntity) {
        dao.upsertProfile(profile)
    }

    suspend fun regenerateRoutineForDate(dateIso: String) {
        val profile = dao.getProfileOnce() ?: return
        val study = dao.getStudyItemsOnce()
        dao.deleteRoutineForDate(dateIso)
        dao.insertRoutineBlocks(SeedData.buildSmartDailyRoutine(profile, dateIso, study, isSeedCompleted = false))
    }

    suspend fun ensureRoutineExistsForDate(dateIso: String) {
        val existing = dao.getRoutineForDateOnce(dateIso)
        if (existing.isEmpty()) {
            val profile = dao.getProfileOnce() ?: return
            val study = dao.getStudyItemsOnce()
            dao.insertRoutineBlocks(SeedData.buildSmartDailyRoutine(profile, dateIso, study, isSeedCompleted = false))
        }
    }

    /**
     * Exact bidirectional XP update with 3+ task full-day streak bonus (+30 XP).
     * Unchecking accurately subtracts XP so users cannot farm points.
     */
    suspend fun toggleRoutineBlockComplete(block: RoutineBlockEntity): String {
        val nowCompleted = !block.isCompleted
        val updated = block.copy(isCompleted = nowCompleted, isSkipped = if (nowCompleted) false else block.isSkipped)
        dao.updateRoutineBlock(updated)

        val delta = if (nowCompleted) block.xpValue else -block.xpValue
        val messageParts = mutableListOf<String>()
        messageParts.add(if (nowCompleted) "+${block.xpValue} XP · Completed" else "-${block.xpValue} XP · Unchecked")

        val dayBlocks = dao.getRoutineForDateOnce(block.dateIso)
        val completedCount = dayBlocks.count { it.isCompleted }
        val profile = dao.getProfileOnce() ?: return messageParts.joinToString()

        var totalDelta = delta
        var bonusDate = profile.lastBonusDateIso
        if (nowCompleted && completedCount >= 3 && profile.lastBonusDateIso != block.dateIso) {
            totalDelta += 30
            bonusDate = block.dateIso
            messageParts.add("+30 XP Streak Bonus!")
        } else if (!nowCompleted && completedCount < 3 && profile.lastBonusDateIso == block.dateIso) {
            totalDelta -= 30
            bonusDate = ""
            messageParts.add("-30 XP Bonus reversed")
        }

        applyXpDelta(profile, bonusDate, block.dateIso, totalDelta, if (nowCompleted) 1 else -1)
        return messageParts.joinToString(" · ")
    }

    private suspend fun applyXpDelta(
        profile: UserProfileEntity,
        newBonusDate: String,
        dateIso: String,
        xpDelta: Int,
        taskDelta: Int
    ) {
        val newTotal = (profile.totalXp + xpDelta).coerceAtLeast(0)
        dao.upsertProfile(profile.copy(totalXp = newTotal, lastBonusDateIso = newBonusDate))
        val hist = dao.getXpHistoryForDate(dateIso) ?: XpHistoryEntity(dateIso, 0, 0)
        dao.upsertXpHistory(
            hist.copy(
                xpEarned = (hist.xpEarned + xpDelta).coerceAtLeast(0),
                tasksCompleted = (hist.tasksCompleted + taskDelta).coerceAtLeast(0)
            )
        )
    }

    suspend fun findRescheduleSlots(block: RoutineBlockEntity): List<Pair<Int, Int>> {
        val dayBlocks = dao.getRoutineForDateOnce(block.dateIso)
            .filter { it.id != block.id && !it.isSkipped }
            .sortedBy { it.startMin }
        val duration = (block.endMin - block.startMin).coerceIn(15, 120)
        val slots = mutableListOf<Pair<Int, Int>>()
        var cursor = maxOf(block.endMin, 390)
        val dayEnd = 1380

        for (b in dayBlocks) {
            if (b.endMin <= cursor) continue
            if (b.startMin - cursor >= duration) {
                slots.add(cursor to (cursor + duration))
                if (slots.size >= 4) break
            }
            cursor = maxOf(cursor, b.endMin + 5)
        }
        if (slots.size < 4 && dayEnd - cursor >= duration) {
            slots.add(cursor to (cursor + duration))
        }
        if (slots.isEmpty()) {
            // Suggest clean evening buffer fallback
            slots.add(1230 to (1230 + duration).coerceAtMost(1420))
            slots.add(1290 to (1290 + duration).coerceAtMost(1430))
        }
        return slots
    }

    suspend fun rescheduleBlock(block: RoutineBlockEntity, newStart: Int, newEnd: Int) {
        dao.updateRoutineBlock(
            block.copy(
                startMin = newStart,
                endMin = newEnd,
                isSkipped = false,
                notes = "${block.notes.ifBlank { "" }} [Rescheduled]".trim()
            )
        )
    }

    suspend fun skipBlock(block: RoutineBlockEntity) {
        dao.updateRoutineBlock(block.copy(isSkipped = true, isCompleted = false))
    }

    suspend fun addRoutineBlock(block: RoutineBlockEntity) {
        dao.insertRoutineBlock(block)
    }

    suspend fun updateRoutineBlock(block: RoutineBlockEntity) {
        dao.updateRoutineBlock(block)
    }

    suspend fun deleteRoutineBlock(block: RoutineBlockEntity) {
        dao.deleteRoutineBlock(block)
    }

    // Study & Timetable Injection
    suspend fun saveStudyItemsAndInject(items: List<StudyItemEntity>, targetDateIso: String, replaceAiForDate: Boolean = false) {
        if (replaceAiForDate) {
            dao.clearAiStudyForDate(targetDateIso)
        }
        dao.insertStudyItems(items)
        val profile = dao.getProfileOnce() ?: return
        val allStudy = dao.getStudyItemsOnce()
        dao.deleteRoutineForDate(targetDateIso)
        dao.insertRoutineBlocks(SeedData.buildSmartDailyRoutine(profile, targetDateIso, allStudy, isSeedCompleted = false))
    }

    suspend fun replaceRoutineWithAiPlan(
        targetDateIso: String,
        studyItems: List<StudyItemEntity>,
        aiBlocks: List<RoutineBlockEntity>
    ) {
        if (studyItems.isNotEmpty()) {
            dao.clearAiStudyForDate(targetDateIso)
            dao.insertStudyItems(studyItems)
        }
        if (aiBlocks.isNotEmpty()) {
            dao.deleteRoutineForDate(targetDateIso)
            dao.insertRoutineBlocks(aiBlocks.sortedBy { it.startMin })
        }
    }

    suspend fun addStudyItem(item: StudyItemEntity) {
        dao.insertStudyItem(item)
        regenerateRoutineForDate(item.dateIso)
    }

    suspend fun toggleStudyItemComplete(item: StudyItemEntity): String {
        val nowDone = !item.isCompleted
        dao.updateStudyItem(item.copy(isCompleted = nowDone))
        val profile = dao.getProfileOnce() ?: return ""
        val delta = if (nowDone) 20 else -20
        applyXpDelta(profile, profile.lastBonusDateIso, item.dateIso, delta, if (nowDone) 1 else -1)
        return if (nowDone) "+20 XP · Study completed" else "-20 XP · Study unchecked"
    }

    suspend fun deleteStudyItem(item: StudyItemEntity) {
        dao.deleteStudyItem(item)
    }

    // Workout
    suspend fun regenerateWorkoutSplit(splitType: String, mode: String) {
        val profile = dao.getProfileOnce() ?: return
        dao.upsertProfile(profile.copy(workoutSplit = splitType, workoutGeneratorMode = mode))
        dao.clearWorkoutDays()
        dao.insertWorkoutDays(SeedData.buildWorkoutSplit(splitType, profile.workoutDurationMins))
    }

    suspend fun toggleExerciseDone(exercise: ExerciseEntity) {
        dao.updateExercise(exercise.copy(isCompletedToday = !exercise.isCompletedToday))
    }

    suspend fun updateExerciseWeight(exercise: ExerciseEntity, weight: String) {
        dao.updateExercise(exercise.copy(loggedWeight = weight))
    }

    suspend fun logWorkoutSession(day: WorkoutDayEntity, exercisesDone: Int): String {
        val today = DateUtils.todayIso()
        val profile = dao.getProfileOnce() ?: return ""
        val nowCompleted = !day.isCompleted
        dao.updateWorkoutDay(day.copy(isCompleted = nowCompleted))
        val xp = if (nowCompleted) 25 else -25
        if (nowCompleted) {
            dao.insertWorkoutLog(
                WorkoutLogEntity(
                    dateIso = today,
                    focus = day.focus,
                    durationMin = day.durationMin,
                    exercisesDone = exercisesDone,
                    xpEarned = 25,
                    splitType = day.splitType
                )
            )
            // Cross-module sync: update active Fitness resolutions in My Year!
            val fitRes = dao.getActiveFitnessResolutions()
            fitRes.forEach { res ->
                dao.updateResolution(res.copy(progressPct = (res.progressPct + 2).coerceAtMost(100)))
            }
            dao.resetExerciseCheckmarks()
        }
        applyXpDelta(profile, profile.lastBonusDateIso, today, xp, if (nowCompleted) 1 else -1)
        return if (nowCompleted) "+25 XP · Workout logged & Fitness goal synced!" else "-25 XP · Workout unchecked"
    }

    // Harada Habits & 30-Day Matrix
    suspend fun cycleHaradaCheck(habitId: Int, dateIso: String): String {
        val existing = dao.getHaradaCheck(habitId, dateIso)
        val oldStatus = existing?.status ?: "NONE"
        val newStatus = when (oldStatus) {
            "NONE" -> "DONE"
            "DONE" -> "PARTIAL"
            "PARTIAL" -> "MISSED"
            else -> "NONE"
        }
        val oldXp = statusXp(oldStatus)
        val newXp = statusXp(newStatus)
        val delta = newXp - oldXp

        dao.upsertHaradaCheck(
            HaradaCheckEntity(
                id = existing?.id ?: 0,
                habitId = habitId,
                dateIso = dateIso,
                status = newStatus
            )
        )
        val profile = dao.getProfileOnce() ?: return ""
        if (delta != 0) {
            applyXpDelta(profile, profile.lastBonusDateIso, dateIso, delta, if (delta > 0) 1 else 0)
        }
        val symbol = when (newStatus) {
            "DONE" -> "✓ Done (+10 XP)"
            "PARTIAL" -> "△ 2-min fallback (+5 XP)"
            "MISSED" -> "× Missed"
            else -> "Cleared"
        }
        return "$symbol"
    }

    private fun statusXp(status: String): Int = when (status) {
        "DONE" -> 10
        "PARTIAL" -> 5
        else -> 0
    }

    suspend fun addHaradaHabit(pillar: String, title: String, fallback2Min: String) {
        dao.insertHaradaHabit(HaradaHabitEntity(pillar = pillar, title = title, fallback2Min = fallback2Min))
    }

    suspend fun deleteHaradaHabit(habit: HaradaHabitEntity) {
        dao.deleteHaradaHabit(habit)
    }

    // Resolutions
    suspend fun saveResolution(resolution: ResolutionEntity) {
        if (resolution.id == 0) dao.insertResolution(resolution) else dao.updateResolution(resolution)
    }

    suspend fun insertSuggestedResolutions(list: List<ResolutionEntity>) {
        dao.insertResolutions(list)
    }

    suspend fun deleteResolution(resolution: ResolutionEntity) {
        dao.deleteResolution(resolution)
    }

    // Journal
    suspend fun saveJournalEntry(entry: JournalEntryEntity): String {
        val existing = dao.getJournalForDate(entry.dateIso)
        dao.upsertJournalEntry(entry.copy(id = existing?.id ?: entry.id))
        if (existing == null) {
            val profile = dao.getProfileOnce() ?: return "Reflection saved"
            applyXpDelta(profile, profile.lastBonusDateIso, entry.dateIso, 10, 1)
            return "+10 XP · Nightly reflection saved"
        }
        return "Reflection updated"
    }

    // Friends
    suspend fun addFriendByCode(code: String, name: String, course: String) {
        val cleanCode = code.trim().uppercase().ifBlank { "RAZA-${(500..999).random()}" }
        val defaultJson = JSONArray().apply {
            put(org.json.JSONObject().put("title", "College Classes").put("startMin", 540).put("endMin", 930).put("category", "College"))
            put(org.json.JSONObject().put("title", "Free Break").put("startMin", 930).put("endMin", 1020).put("category", "Free"))
            put(org.json.JSONObject().put("title", "Evening Workout").put("startMin", 1020).put("endMin", 1095).put("category", "Workout"))
        }.toString()
        dao.insertFriend(
            FriendEntity(
                code = cleanCode,
                name = name.ifBlank { "Friend ($cleanCode)" },
                course = course.ifBlank { "CSE Peer" },
                status = "Pending",
                currentActivity = "Syncing schedule",
                xp = 320,
                streak = 3,
                scheduleJson = defaultJson
            )
        )
    }

    suspend fun acceptFriend(friend: FriendEntity) {
        dao.updateFriend(friend.copy(status = "Accepted"))
    }

    suspend fun declineFriend(friend: FriendEntity) {
        dao.deleteFriend(friend)
    }

    suspend fun updateFriendSchedule(friend: FriendEntity, blocks: List<FriendBlock>) {
        val arr = JSONArray()
        blocks.sortedBy { it.startMin }.forEach { b ->
            arr.put(
                org.json.JSONObject()
                    .put("title", b.title)
                    .put("startMin", b.startMin)
                    .put("endMin", b.endMin)
                    .put("category", b.category)
            )
        }
        dao.updateFriend(friend.copy(scheduleJson = arr.toString()))
    }

    fun parseFriendBlocks(json: String): List<FriendBlock> {
        val out = mutableListOf<FriendBlock>()
        runCatching {
            val arr = JSONArray(json)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                out.add(
                    FriendBlock(
                        title = o.optString("title", "Block"),
                        startMin = o.optInt("startMin", 540),
                        endMin = o.optInt("endMin", 600),
                        category = o.optString("category", "Free")
                    )
                )
            }
        }
        return out.sortedBy { it.startMin }
    }

    fun computeMutualFreeTime(myBlocks: List<RoutineBlockEntity>, friendBlocks: List<FriendBlock>): List<MutualFreeSlot> {
        val myOpen = myBlocks.filter { it.category in listOf("Free", "Break", "Workout") }
        val frOpen = friendBlocks.filter { it.category in listOf("Free", "Break", "Workout") }
        val overlaps = mutableListOf<MutualFreeSlot>()
        for (m in myOpen) {
            for (f in frOpen) {
                val s = maxOf(m.startMin, f.startMin)
                val e = minOf(m.endMin, f.endMin)
                if (e - s >= 20) {
                    val label = if (m.category == "Workout" && f.category == "Workout") "Mutual Gym" else "Mutual Free"
                    overlaps.add(MutualFreeSlot(s, e, label))
                }
            }
        }
        return overlaps.distinctBy { "${it.startMin}-${it.endMin}" }.sortedBy { it.startMin }
    }

    // Community
    suspend fun createCommunityPost(content: String, activityTag: String, visibility: String) {
        val profile = dao.getProfileOnce() ?: return
        dao.insertCommunityPost(
            CommunityPostEntity(
                authorName = profile.name,
                authorHandle = "@${profile.name.lowercase().replace(" ", "_")}",
                isUser = true,
                timeAgo = "Just now",
                activityTag = activityTag,
                content = content,
                visibility = visibility,
                xpBadge = 10,
                fireCount = 1
            )
        )
    }

    suspend fun toggleReaction(post: CommunityPostEntity, type: String) {
        val updated = when (type) {
            "fire" -> post.copy(
                userReactedFire = !post.userReactedFire,
                fireCount = (post.fireCount + if (!post.userReactedFire) 1 else -1).coerceAtLeast(0)
            )
            "clap" -> post.copy(
                userReactedClap = !post.userReactedClap,
                clapCount = (post.clapCount + if (!post.userReactedClap) 1 else -1).coerceAtLeast(0)
            )
            else -> post.copy(
                userReactedFlex = !post.userReactedFlex,
                flexCount = (post.flexCount + if (!post.userReactedFlex) 1 else -1).coerceAtLeast(0)
            )
        }
        dao.updateCommunityPost(updated)
    }

    // Templates
    suspend fun saveTemplate(template: TemplatePresetEntity) {
        dao.insertTemplate(template)
    }

    suspend fun applyTemplate(template: TemplatePresetEntity) {
        val profile = dao.getProfileOnce() ?: return
        when (template.scope) {
            "Timetable" -> {
                val updated = profile.copy(templateMode = template.mode)
                saveProfileAndRecalculate(updated, DateUtils.todayIso())
            }
            "Workout" -> {
                val split = when {
                    template.name.contains("PPL", true) -> "6-Day PPL"
                    template.name.contains("3-Day", true) -> "3-Day Full-Body"
                    else -> "4-Day Upper/Lower"
                }
                regenerateWorkoutSplit(split, if (template.mode == "Premade") "Premade Split" else template.mode)
            }
            else -> {
                dao.upsertProfile(profile.copy(templateMode = template.mode))
            }
        }
    }

    // Cycle Logs
    suspend fun saveCycleLog(log: CycleLogEntity) {
        val existing = dao.getCycleLogForDate(log.dateIso)
        dao.upsertCycleLog(log.copy(id = existing?.id ?: 0))
    }
}
