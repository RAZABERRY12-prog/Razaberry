package com.example.data.local

import com.example.core.DateUtils
import org.json.JSONArray
import org.json.JSONObject

object SeedData {
    suspend fun populateIfEmpty(dao: RazaberryDao) {
        if (dao.getProfileOnce() != null) return
        val today = DateUtils.todayIso()
        val profile = UserProfileEntity(
            lastPeriodStartIso = DateUtils.addDaysIso(today, -2)
        )
        dao.upsertProfile(profile)
        seedAllModules(dao, profile, today)
    }

    suspend fun resetDemoData(dao: RazaberryDao) {
        val today = DateUtils.todayIso()
        dao.clearRoutineBlocks()
        dao.clearStudyItems()
        dao.clearWorkoutDays()
        dao.clearExercises()
        dao.clearWorkoutLogs()
        dao.clearHaradaChecks()
        dao.clearHaradaHabits()
        dao.clearResolutions()
        dao.clearJournalEntries()
        dao.clearFriends()
        dao.clearCommunityPosts()
        dao.clearTemplates()
        dao.clearCycleLogs()
        dao.clearXpHistory()
        val profile = UserProfileEntity(
            lastPeriodStartIso = DateUtils.addDaysIso(today, -2),
            onboardingCompleted = false
        )
        dao.upsertProfile(profile)
        seedAllModules(dao, profile, today)
    }

    private suspend fun seedAllModules(dao: RazaberryDao, profile: UserProfileEntity, today: String) {
        // Study items (sample 1st-year CSE timetable & upcoming exams)
        val studyItems = listOf(
            StudyItemEntity(
                title = "Engineering Physics",
                courseCode = "PHY-101",
                itemType = "Class",
                dayOfWeek = "Mon",
                dateIso = today,
                startTime = "09:00",
                endTime = "10:15",
                priority = "High",
                roomOrTopic = "Hall B-204 · Optics & Waves"
            ),
            StudyItemEntity(
                title = "C Programming & Lab",
                courseCode = "CSE-102",
                itemType = "Class",
                dayOfWeek = "Mon",
                dateIso = today,
                startTime = "10:30",
                endTime = "12:30",
                priority = "High",
                roomOrTopic = "Lab 3 · Pointers & Arrays"
            ),
            StudyItemEntity(
                title = "Calculus & Linear Algebra",
                courseCode = "MAT-101",
                itemType = "Class",
                dayOfWeek = "Tue",
                dateIso = DateUtils.addDaysIso(today, 1),
                startTime = "09:30",
                endTime = "11:00",
                priority = "Medium",
                roomOrTopic = "Room A-112 · Eigenvalues"
            ),
            StudyItemEntity(
                title = "Digital Logic Mid-Sem",
                courseCode = "ECE-104",
                itemType = "Exam",
                dayOfWeek = "Exact",
                dateIso = DateUtils.addDaysIso(today, 4),
                startTime = "10:00",
                endTime = "12:00",
                priority = "High",
                roomOrTopic = "Main Exam Hall · K-Maps & Flip-Flops"
            ),
            StudyItemEntity(
                title = "Engineering Physics Quiz",
                courseCode = "PHY-101",
                itemType = "Exam",
                dayOfWeek = "Exact",
                dateIso = DateUtils.addDaysIso(today, 7),
                startTime = "11:00",
                endTime = "12:00",
                priority = "High",
                roomOrTopic = "Hall B-204 · Quantum Basics"
            ),
            StudyItemEntity(
                title = "Quick Revision: K-Maps",
                courseCode = "ECE-104",
                itemType = "Revision",
                dayOfWeek = "Exact",
                dateIso = DateUtils.addDaysIso(today, 2),
                startTime = "19:00",
                endTime = "19:45",
                priority = "High",
                roomOrTopic = "Active recall flashcards"
            )
        )
        dao.insertStudyItems(studyItems)

        // Initial daily routine for today (plus next 2 days for Timeline richness)
        dao.insertRoutineBlocks(buildSmartDailyRoutine(profile, today, studyItems, isSeedCompleted = true))
        dao.insertRoutineBlocks(buildSmartDailyRoutine(profile, DateUtils.addDaysIso(today, 1), studyItems, isSeedCompleted = false))
        dao.insertRoutineBlocks(buildSmartDailyRoutine(profile, DateUtils.addDaysIso(today, 2), studyItems, isSeedCompleted = false))

        // Workout 7-Day Split
        dao.insertWorkoutDays(buildWorkoutSplit(profile.workoutSplit, profile.workoutDurationMins))

        // Exercise Library (all 7 muscle groups)
        dao.insertExercises(defaultExercises())

        // Workout Logs (past week)
        dao.insertWorkoutLog(WorkoutLogEntity(dateIso = DateUtils.addDaysIso(today, -6), focus = "Upper Body A", durationMin = 65, exercisesDone = 5, xpEarned = 25, splitType = profile.workoutSplit))
        dao.insertWorkoutLog(WorkoutLogEntity(dateIso = DateUtils.addDaysIso(today, -4), focus = "Lower Body A", durationMin = 70, exercisesDone = 5, xpEarned = 25, splitType = profile.workoutSplit))
        dao.insertWorkoutLog(WorkoutLogEntity(dateIso = DateUtils.addDaysIso(today, -2), focus = "Upper Body B", durationMin = 68, exercisesDone = 6, xpEarned = 25, splitType = profile.workoutSplit))

        // Harada Open Window 64 Starter Habits (8 pillars)
        val habits = listOf(
            // Environment & Order
            HaradaHabitEntity(pillar = "Environment", title = "Pick up 1 stray item crossing rooms", fallback2Min = "Move 1 object to its home", sortOrder = 1),
            HaradaHabitEntity(pillar = "Environment", title = "Align shoes & bag neatly at door", fallback2Min = "Line up shoes only", sortOrder = 2),
            HaradaHabitEntity(pillar = "Environment", title = "Wipe phone & keyboard daily", fallback2Min = "Quick 15s phone wipe", sortOrder = 3),
            HaradaHabitEntity(pillar = "Environment", title = "Clear 1 digital clutter item while loading", fallback2Min = "Delete 1 old screenshot", sortOrder = 4),
            // Social Warmth / Micro-Manners
            HaradaHabitEntity(pillar = "Social Warmth", title = "Greet service staff warmly", fallback2Min = "Eye contact & thank you", sortOrder = 1),
            HaradaHabitEntity(pillar = "Social Warmth", title = "Close doors quietly behind you", fallback2Min = "Hold handle while closing", sortOrder = 2),
            HaradaHabitEntity(pillar = "Social Warmth", title = "Pass the spotlight when someone is interrupted", fallback2Min = "Ask them to finish point", sortOrder = 3),
            HaradaHabitEntity(pillar = "Social Warmth", title = "Send 1 zero-ask appreciation message", fallback2Min = "Short thank-you text", sortOrder = 4),
            // Communication
            HaradaHabitEntity(pillar = "Communication", title = "Cut filler openers ('just', 'um', 'sorry')", fallback2Min = "Start 1 sentence cleanly", sortOrder = 1),
            HaradaHabitEntity(pillar = "Communication", title = "Name the feeling, not the accusation", fallback2Min = "Use 1 'I feel' phrase", sortOrder = 2),
            HaradaHabitEntity(pillar = "Communication", title = "Take a 3-second pause before replying", fallback2Min = "1 slow breath before speaking", sortOrder = 3),
            HaradaHabitEntity(pillar = "Communication", title = "Verbally confirm key takeaways", fallback2Min = "Paraphrase 1 action item", sortOrder = 4),
            // Character & Luck / Poise
            HaradaHabitEntity(pillar = "Character", title = "Pick up 1 piece of litter daily", fallback2Min = "Bin 1 desk scrap", sortOrder = 1),
            HaradaHabitEntity(pillar = "Character", title = "Doorway posture check", fallback2Min = "Roll shoulders back once", sortOrder = 2),
            HaradaHabitEntity(pillar = "Character", title = "Arrive 5 minutes early", fallback2Min = "Leave 2 min sooner", sortOrder = 3),
            HaradaHabitEntity(pillar = "Character", title = "Log 1 Small Win + 1 Tiny Leak nightly", fallback2Min = "1-line journal note", sortOrder = 4),
            // Study
            HaradaHabitEntity(pillar = "Study", title = "Active recall 15 mins before phone", fallback2Min = "Recall 3 formulas aloud", sortOrder = 1),
            HaradaHabitEntity(pillar = "Study", title = "Review today's lecture notes", fallback2Min = "Skim headings for 2 min", sortOrder = 2),
            // Fitness
            HaradaHabitEntity(pillar = "Fitness", title = "Show up for 5:00 PM workout block", fallback2Min = "5-min mobility flow", sortOrder = 1),
            HaradaHabitEntity(pillar = "Fitness", title = "Hit 2.5L water intake", fallback2Min = "1 full glass on wake-up", sortOrder = 2),
            // Sleep
            HaradaHabitEntity(pillar = "Sleep", title = "Screens off 30 min before bedtime", fallback2Min = "Enable night filter at 10 PM", sortOrder = 1),
            HaradaHabitEntity(pillar = "Sleep", title = "Wake at 6:30 AM without snooze", fallback2Min = "Sit upright in 10 seconds", sortOrder = 2),
            // Mindset
            HaradaHabitEntity(pillar = "Mindset", title = "Solve 1 coding problem calmly", fallback2Min = "Read & outline 1 problem", sortOrder = 1),
            HaradaHabitEntity(pillar = "Mindset", title = "Read 10 pages of non-fiction", fallback2Min = "Read 1 full page", sortOrder = 2)
        )
        dao.insertHaradaHabits(habits)

        // Seed past 7 days of checkmarks for immediate matrix vibrancy
        val checks = mutableListOf<HaradaCheckEntity>()
        for (hIndex in habits.indices) {
            val hid = hIndex + 1
            for (d in 1..6) {
                val date = DateUtils.addDaysIso(today, -d)
                val status = when {
                    (hIndex + d) % 5 == 0 -> "PARTIAL"
                    (hIndex + d) % 7 == 0 -> "MISSED"
                    else -> "DONE"
                }
                checks.add(HaradaCheckEntity(habitId = hid, dateIso = date, status = status))
            }
            if (hIndex < 6) {
                checks.add(HaradaCheckEntity(habitId = hid, dateIso = today, status = "DONE"))
            }
        }
        dao.insertHaradaChecks(checks)

        // My Year Resolutions (multi-year 2027 & 2028, plus pending AI suggestions)
        dao.insertResolutions(
            listOf(
                ResolutionEntity(
                    year = 2027,
                    category = "Academics",
                    title = "Finish Year 1 with 9.0+ CGPA",
                    why = "Build rock-solid CS & math fundamentals early.",
                    baseline = "8.2 mock average",
                    target = "9.0+ CGPA",
                    deadline = "2027-05-30",
                    milestones = "Sem 1 exams, Lab mastery, Mid-sem revision sprints",
                    weeklyActions = "2x active recall blocks + past paper Sunday",
                    priority = "High",
                    progressPct = 42,
                    status = "Active"
                ),
                ResolutionEntity(
                    year = 2027,
                    category = "Programming/Tech",
                    title = "Solve 250 DSA Problems in C++/Kotlin",
                    why = "Interview fluency and sharper algorithmic thinking.",
                    baseline = "28 solved",
                    target = "250 solved",
                    deadline = "2027-11-15",
                    milestones = "50 Arrays/Strings, 100 Trees/Graphs, 250 DP",
                    weeklyActions = "5 problems per week during tech block",
                    priority = "High",
                    progressPct = 24,
                    status = "Active"
                ),
                ResolutionEntity(
                    year = 2027,
                    category = "Fitness",
                    title = "Hit 180 Evening Workouts at 5:00 PM",
                    why = "Lifelong stamina, posture, and mental resilience.",
                    baseline = "3 days/week",
                    target = "4–5 days/week · 180 logs",
                    deadline = "2027-12-31",
                    milestones = "30-day streak, 10 strict pull-ups, 100 logs",
                    weeklyActions = "Upper/Lower split Mon/Tue/Thu/Fri at 5:00 PM",
                    priority = "High",
                    progressPct = 31,
                    status = "Active"
                ),
                ResolutionEntity(
                    year = 2027,
                    category = "AI",
                    title = "Ship 3 Practical AI Mini-Apps",
                    why = "Learn applied ML engineering by shipping real tools.",
                    baseline = "0 deployed apps",
                    target = "3 polished builds",
                    deadline = "2027-10-01",
                    milestones = "CLI helper, Study summarizer, Portfolio app",
                    weeklyActions = "4 hrs weekend project sprint",
                    priority = "Medium",
                    progressPct = 18,
                    status = "Active"
                ),
                ResolutionEntity(
                    year = 2027,
                    category = "Communication",
                    title = "Eliminate Filler Words in Presentations",
                    why = "Speak with crisp confidence and presence.",
                    baseline = "Frequent 'um/like' fillers",
                    target = "Clean 3-sec pause habit",
                    deadline = "2027-08-30",
                    milestones = "Record 5 practice talks, lead 1 lab demo",
                    weeklyActions = "Daily Harada pause & takeaway confirm",
                    priority = "Medium",
                    progressPct = 55,
                    status = "Active"
                ),
                ResolutionEntity(
                    year = 2027,
                    category = "Fintech & Entrepreneurship",
                    title = "Read 12 Finance & Startup Biographies",
                    why = "Develop compounding financial literacy.",
                    baseline = "1 book done",
                    target = "12 books + notes",
                    deadline = "2027-12-20",
                    milestones = "1 book per month",
                    weeklyActions = "10 pages before sleep",
                    priority = "Low",
                    progressPct = 15,
                    status = "Active"
                ),
                // AI Suggestions (Sample placeholder — user accepts/edits/rejects)
                ResolutionEntity(
                    year = 2027,
                    category = "Discipline",
                    title = "Protect 90-Min Phone-Free Deep Work",
                    why = "Sample suggestion: eliminates context-switching before exams.",
                    baseline = "35 min focus avg",
                    target = "90 min uninterrupted",
                    deadline = "2027-04-01",
                    milestones = "Week 1: 45m, Week 4: 75m, Week 8: 90m",
                    weeklyActions = "Leave phone outside room during morning study",
                    priority = "High",
                    progressPct = 0,
                    status = "Active",
                    isAiSuggestion = true,
                    suggestionState = "Pending"
                ),
                ResolutionEntity(
                    year = 2027,
                    category = "Reading",
                    title = "Keep a 1-Page Sunday Synthesis Note",
                    why = "Sample suggestion: turn raw reading into lasting ideas.",
                    baseline = "Ad-hoc highlights",
                    target = "48 weekly syntheses",
                    deadline = "2027-12-28",
                    milestones = "12 notes per quarter",
                    weeklyActions = "20 min Sunday evening reflection",
                    priority = "Medium",
                    progressPct = 0,
                    status = "Active",
                    isAiSuggestion = true,
                    suggestionState = "Pending"
                ),
                ResolutionEntity(
                    year = 2028,
                    category = "Leadership",
                    title = "Mentor 5 Incoming Freshers in CSE",
                    why = "Give back and reinforce foundational knowledge.",
                    baseline = "Solo learner",
                    target = "Host bi-weekly study circle",
                    deadline = "2028-11-30",
                    milestones = "Form group, run 10 sessions",
                    weeklyActions = "1 hr Friday mentoring",
                    priority = "Medium",
                    progressPct = 10,
                    status = "Active"
                )
            )
        )

        // Journal entries
        dao.upsertJournalEntry(
            JournalEntryEntity(
                dateIso = today,
                smallWin = "Finished C pointers lab 20 minutes early and kept the evening 5 PM gym slot locked.",
                tinyLeak = "Checked notifications right after lunch for 18 minutes before resetting.",
                mood = "Focused",
                energy = 4,
                notes = "Morning active recall felt sharp."
            )
        )
        dao.upsertJournalEntry(
            JournalEntryEntity(
                dateIso = DateUtils.addDaysIso(today, -1),
                smallWin = "Walked in 5 min early to Physics and sat front row.",
                tinyLeak = "Delayed sleep by 25 min scrolling tech threads.",
                mood = "Steady",
                energy = 3,
                notes = "Need tighter screen-off buffer at 10:30 PM."
            )
        )

        // Friends (Simulated accounts for zero-backend Side-by-Side Comparison)
        val aaravSchedule = JSONArray().apply {
            put(blockJson("Wake & Mobility", 420, 480, "Hygiene"))
            put(blockJson("College Lectures", 540, 900, "College"))
            put(blockJson("Free Unwind", 900, 960, "Free"))
            put(blockJson("DSA Study Sprint", 960, 1020, "Study"))
            put(blockJson("Evening Gym", 1020, 1095, "Workout"))
            put(blockJson("Dinner & Chill", 1200, 1260, "Free"))
            put(blockJson("Sleep", 1380, 1439, "Sleep"))
        }.toString()

        val mayaSchedule = JSONArray().apply {
            put(blockJson("Morning Run", 405, 450, "Workout"))
            put(blockJson("Engineering Labs", 540, 930, "College"))
            put(blockJson("Coffee Break", 930, 990, "Break"))
            put(blockJson("Physics Revision", 990, 1050, "Study"))
            put(blockJson("Evening Yoga", 1050, 1110, "Workout"))
            put(blockJson("Sleep", 1365, 1439, "Sleep"))
        }.toString()

        val kabirSchedule = JSONArray().apply {
            put(blockJson("College", 570, 930, "College"))
            put(blockJson("Free", 930, 1020, "Free"))
            put(blockJson("Gym", 1020, 1110, "Workout"))
        }.toString()

        dao.insertFriends(
            listOf(
                FriendEntity(
                    code = "RAZA-204",
                    name = "Aarav Verma",
                    course = "CSE · Year 1",
                    status = "Accepted",
                    currentActivity = "Studying C Pointers",
                    xp = 610,
                    streak = 9,
                    scheduleJson = aaravSchedule
                ),
                FriendEntity(
                    code = "RAZA-319",
                    name = "Maya Nair",
                    course = "ECE · Year 1",
                    status = "Accepted",
                    currentActivity = "Reviewing Digital Logic",
                    xp = 540,
                    streak = 7,
                    scheduleJson = mayaSchedule
                ),
                FriendEntity(
                    code = "RAZA-412",
                    name = "Kabir Sharma",
                    course = "AI & DS · Year 2",
                    status = "Pending",
                    currentActivity = "Planning evening split",
                    xp = 390,
                    streak = 4,
                    scheduleJson = kabirSchedule
                )
            )
        )

        // Community Feed Posts
        dao.insertCommunityPosts(
            listOf(
                CommunityPostEntity(
                    authorName = "Aarav Verma",
                    authorHandle = "@aarav_cse",
                    timeAgo = "18m ago",
                    activityTag = "Workout Locked",
                    content = "Locked in my 5:00 PM Upper Body session early and cleared 2 pointers lab drills right after. 9-day streak alive!",
                    visibility = "Friends",
                    xpBadge = 45,
                    fireCount = 12,
                    clapCount = 8,
                    flexCount = 6
                ),
                CommunityPostEntity(
                    authorName = "Maya Nair",
                    authorHandle = "@maya_ece",
                    timeAgo = "1h ago",
                    activityTag = "Timetable Parsed",
                    content = "Uploaded my Mid-Sem sheet — K-Maps exam countdown is at 4 days. Swapped tonight's extra scrolling for a 45m active recall sprint.",
                    visibility = "Public",
                    xpBadge = 30,
                    fireCount = 9,
                    clapCount = 14,
                    flexCount = 4
                ),
                CommunityPostEntity(
                    authorName = "Zoya Khan",
                    authorHandle = "@zoya_build",
                    timeAgo = "3h ago",
                    activityTag = "Harada 64",
                    content = "Day 14 of zero-ask appreciations and doorway posture checks. Tiny micro-habits change the whole room vibe.",
                    visibility = "Public",
                    xpBadge = 20,
                    fireCount = 16,
                    clapCount = 11,
                    flexCount = 5
                ),
                CommunityPostEntity(
                    authorName = "Rohan Mehta",
                    authorHandle = "@rohan_lifts",
                    timeAgo = "5h ago",
                    activityTag = "Streak Bonus",
                    content = "Hit 5 consecutive days of finishing 3+ routine blocks before 7 PM. Feeling calm heading into quiz week.",
                    visibility = "Public",
                    xpBadge = 30,
                    fireCount = 7,
                    clapCount = 5,
                    flexCount = 9
                )
            )
        )

        // Template Studio Presets
        dao.insertTemplates(
            listOf(
                TemplatePresetEntity(
                    name = "1st-Year CSE Balanced Day",
                    scope = "Timetable",
                    mode = "AI",
                    summary = "Protects 9:00–3:30 college, 5:00 PM 75m gym, and evening active recall.",
                    configDetail = "Wake 06:30 · Study 2.5h · Workout 17:00 (75m) · Sleep 23:00"
                ),
                TemplatePresetEntity(
                    name = "Exam Week Sprint",
                    scope = "Timetable",
                    mode = "Premade",
                    summary = "Short 30m high-yield blocks with 10m breaks and lighter mobility.",
                    configDetail = "Wake 06:00 · Study 4.0h · Workout 17:30 (45m) · Sleep 22:45"
                ),
                TemplatePresetEntity(
                    name = "4-Day Upper / Lower Aesthetic",
                    scope = "Workout",
                    mode = "Premade",
                    summary = "Balanced strength & posture split with built-in Wed & Sun recovery.",
                    configDetail = "Mon Upper · Tue Lower · Thu Upper · Fri Lower · Sat Core/Cardio"
                ),
                TemplatePresetEntity(
                    name = "Poise & Focus Core 24",
                    scope = "Harada",
                    mode = "Custom",
                    summary = "Environment, micro-manners, communication pauses, and nightly win/leak.",
                    configDetail = "8 Pillars · 2-min fallback enabled · 30-day matrix"
                )
            )
        )

        // Sample Cycle Log (hidden completely when gender != "Female")
        dao.insertCycleLogs(
            listOf(
                CycleLogEntity(
                    dateIso = DateUtils.addDaysIso(today, -1),
                    flow = "Medium",
                    painLevel = 2,
                    energyLevel = 3,
                    mood = "Calm",
                    symptoms = "Mild cramps, Fatigue",
                    notes = "Switched to light stretching & shorter study blocks."
                )
            )
        )

        // 7-day XP & completion history for Canvas analytics chart
        val history = listOf(
            XpHistoryEntity(DateUtils.addDaysIso(today, -6), 65, 5),
            XpHistoryEntity(DateUtils.addDaysIso(today, -5), 80, 6),
            XpHistoryEntity(DateUtils.addDaysIso(today, -4), 95, 7),
            XpHistoryEntity(DateUtils.addDaysIso(today, -3), 50, 4),
            XpHistoryEntity(DateUtils.addDaysIso(today, -2), 110, 8),
            XpHistoryEntity(DateUtils.addDaysIso(today, -1), 75, 6),
            XpHistoryEntity(today, 95, 6)
        )
        dao.insertXpHistories(history)
    }

    private fun blockJson(title: String, startMin: Int, endMin: Int, category: String): JSONObject =
        JSONObject().apply {
            put("title", title)
            put("startMin", startMin)
            put("endMin", endMin)
            put("category", category)
        }

    fun isInMenstrualPhase(profile: UserProfileEntity, dateIso: String): Boolean {
        if (profile.gender != "Female") return false
        val day = getCycleDay(profile, dateIso)
        return day in 1..profile.periodDurationDays
    }

    fun getCycleDay(profile: UserProfileEntity, dateIso: String): Int {
        val len = profile.cycleLengthDays.coerceIn(21, 40)
        val diff = DateUtils.daysBetween(profile.lastPeriodStartIso, dateIso)
        val mod = ((diff % len) + len) % len
        return mod + 1
    }

    fun getCyclePhase(profile: UserProfileEntity, dateIso: String): String {
        val day = getCycleDay(profile, dateIso)
        val periodEnd = profile.periodDurationDays.coerceIn(2, 9)
        val ovStart = (profile.cycleLengthDays / 2) - 1
        return when {
            day <= periodEnd -> "Menstrual"
            day < ovStart -> "Follicular"
            day <= ovStart + 2 -> "Ovulatory"
            else -> "Luteal"
        }
    }

    fun buildSmartDailyRoutine(
        profile: UserProfileEntity,
        dateIso: String,
        studyItems: List<StudyItemEntity>,
        isSeedCompleted: Boolean = false
    ): List<RoutineBlockEntity> {
        val blocks = mutableListOf<RoutineBlockEntity>()
        val wake = DateUtils.parseTimeToMinutes(profile.wakeUpTime, 390)
        val bed = DateUtils.parseTimeToMinutes(profile.bedtime, 1380)
        val colStart = DateUtils.parseTimeToMinutes(profile.collegeStart, 540)
        val colEnd = DateUtils.parseTimeToMinutes(profile.collegeEnd, 930)
        val workoutStart = DateUtils.parseTimeToMinutes(profile.workoutStartTime, 1020)
        val workoutDur = profile.workoutDurationMins.coerceIn(30, 120)
        val commute = profile.commuteMins.coerceIn(0, 90)
        val dinner = DateUtils.parseTimeToMinutes(profile.dinnerTime, 1200)
        val menstrualSoft = profile.gender == "Female" && profile.autoAdjustByCycle && isInMenstrualPhase(profile, dateIso)
        val studyBlockLen = if (menstrualSoft) 30 else 50
        val breakLen = if (menstrualSoft) (profile.recoveryBreakMins + 10).coerceAtMost(35) else profile.studyBreakMins.coerceIn(5, 30)

        var order = 0
        fun add(
            title: String,
            start: Int,
            end: Int,
            category: String,
            protected: Boolean = false,
            fromUpload: Boolean = false,
            xp: Int = 10,
            notes: String = "",
            completed: Boolean = false
        ) {
            val safeStart = start.coerceIn(0, 1435)
            val safeEnd = end.coerceIn(safeStart + 5, 1440)
            blocks.add(
                RoutineBlockEntity(
                    dateIso = dateIso,
                    title = title,
                    startMin = safeStart,
                    endMin = safeEnd,
                    category = category,
                    isProtected = protected,
                    isFromUpload = fromUpload,
                    xpValue = xp,
                    notes = notes,
                    isCompleted = completed,
                    orderIndex = order++
                )
            )
        }

        val nowMin = DateUtils.currentMinutesOfDay()
        // Morning
        add("Wake Up & Hydrate", wake, wake + 15, "Wake", notes = "500ml water + natural light", completed = isSeedCompleted && wake + 15 <= nowMin)
        add("Hygiene & Morning Prep", wake + 15, wake + 40, "Hygiene", completed = isSeedCompleted && wake + 40 <= nowMin)
        add("Mobility & Posture Reset", wake + 40, wake + 55, "Mobility", notes = if (menstrualSoft) "Gentle hip & back stretches" else "Thoracic opener + hip flow", completed = isSeedCompleted && wake + 55 <= nowMin)
        add("Breakfast", wake + 55, wake + 80, "Meal", completed = isSeedCompleted && wake + 80 <= nowMin)

        // Morning active recall if gap before commute
        val commuteStart = (colStart - commute).coerceAtLeast(wake + 80)
        if (commuteStart - (wake + 80) >= 25) {
            add("Quick Revision & Flashcards", wake + 80, commuteStart - 5, "Study", xp = 20, notes = "Active recall before classes", completed = isSeedCompleted && commuteStart <= nowMin)
        }
        if (commute > 0) {
            add("Commute to Campus", commuteStart, colStart, "Commute", protected = true, notes = "Podcast or quiet reflection")
        }

        // Check uploaded study items matching this exact date or weekday
        val dayShort = DateUtils.dayOfWeekShort(dateIso)
        val dayClasses = studyItems.filter {
            it.dateIso == dateIso || (it.dayOfWeek.equals(dayShort, ignoreCase = true) && it.itemType == "Class")
        }.sortedBy { DateUtils.parseTimeToMinutes(it.startTime, 540) }

        if (dayClasses.isNotEmpty()) {
            dayClasses.forEach { item ->
                val s = DateUtils.parseTimeToMinutes(item.startTime, colStart)
                val e = DateUtils.parseTimeToMinutes(item.endTime, s + 60)
                val cat = when (item.itemType) {
                    "Exam" -> "Exam"
                    "Revision" -> "Study"
                    else -> "College"
                }
                add(
                    title = "${item.courseCode}: ${item.title}",
                    start = s,
                    end = e,
                    category = cat,
                    protected = item.itemType != "Revision",
                    fromUpload = true,
                    xp = if (item.itemType == "College" || item.itemType == "Class") 10 else 20,
                    notes = item.roomOrTopic
                )
            }
            // Add protected college buffer if needed for remaining day window
            val lastClassEnd = dayClasses.maxOfOrNull { DateUtils.parseTimeToMinutes(it.endTime, colEnd) } ?: colEnd
            if (colEnd - lastClassEnd >= 45) {
                add("Campus Labs / Study Block", lastClassEnd + 10, colEnd, "College", protected = true, notes = "Protected college hours")
            }
        } else {
            add("College Lectures & Labs", colStart, colEnd, "College", protected = true, notes = "Protected schedule anchor")
        }

        // Commute home + post-college unwind
        val afterCol = colEnd
        if (commute > 0) {
            add("Commute Home", afterCol, afterCol + commute, "Commute", protected = true)
        }
        val unwindStart = afterCol + commute
        val unwindEnd = (unwindStart + profile.postCollegeUnwindMins.coerceIn(15, 90)).coerceAtMost(workoutStart - 5)
        if (unwindEnd - unwindStart >= 15) {
            add(
                title = if (menstrualSoft) "Rest, Hydration & Gentle Unwind" else "Post-College Unwind & Snack",
                start = unwindStart,
                end = unwindEnd,
                category = "Break",
                notes = "Decompress before evening training"
            )
        }

        // Evening Workout (default 5:00 PM for 1-1.5 hrs!)
        val actualWorkoutTitle = if (menstrualSoft) "Low-Impact Flow / Recovery Walk" else "Evening Workout (${profile.workoutSplit})"
        val actualWorkoutDur = if (menstrualSoft) 40 else workoutDur
        add(
            title = actualWorkoutTitle,
            start = workoutStart,
            end = workoutStart + actualWorkoutDur,
            category = "Workout",
            xp = 25,
            notes = if (menstrualSoft) "Cycle-sync softened: stretch, walk, no forced HIIT" else "Warm-up + core lifts + cool-down"
        )

        // Post-workout recovery + dinner + study/tech blocks
        var cursor = workoutStart + actualWorkoutDur
        val recEnd = (cursor + profile.recoveryBreakMins.coerceIn(15, 45)).coerceAtMost(dinner)
        if (recEnd - cursor >= 10) {
            add("Shower & Recovery Buffer", cursor, recEnd, "Break", notes = "Protein & hydration reset")
            cursor = recEnd
        }

        // Fit Tech Skill or Study sprint before dinner if space
        if (dinner - cursor >= studyBlockLen) {
            add(
                title = if (menstrualSoft) "Light Study Sprint" else "Deep Study & Quick Revision",
                start = cursor,
                end = cursor + studyBlockLen,
                category = "Study",
                xp = 20,
                notes = if (menstrualSoft) "25-30m gentle block with extra break" else "Active recall + spaced repetition"
            )
            cursor += studyBlockLen
        }

        // Dinner
        val dStart = maxOf(dinner, cursor)
        add("Dinner & Family Time", dStart, dStart + 40, "Meal")
        cursor = dStart + 40

        // Evening Tech / Personal Dev before wind-down
        if (bed - cursor >= studyBlockLen + 45) {
            add("Tech Skills / Coding Sprint", cursor, cursor + studyBlockLen, "Tech", xp = 20, notes = "DSA practice or AI mini-project")
            cursor += studyBlockLen
            add("Short Reset Break", cursor, cursor + breakLen, "Break")
            cursor += breakLen
        }
        if (bed - cursor >= 55) {
            add("Personal Dev & Reading", cursor, cursor + 35, "Personal", notes = "10 pages non-fiction / soft skills")
            cursor += 35
        }
        if (bed - cursor >= 20) {
            add("Nightly Reflection & Next-Day Prep", cursor, bed - 10, "Reflection", notes = "Log 1 Small Win + 1 Tiny Leak")
        }
        add("Sleep & Recovery", bed, 1439, "Sleep", protected = true, notes = "Protected sleep anchor")

        return blocks.sortedBy { it.startMin }
    }

    fun buildWorkoutSplit(splitType: String, durationMin: Int): List<WorkoutDayEntity> {
        val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        return when {
            splitType.contains("PPL", ignoreCase = true) -> listOf(
                WorkoutDayEntity(dayIndex = 0, dayName = days[0], focus = "Push (Strength)", splitType = splitType, muscleGroups = "Chest · Shoulders · Triceps", warmup = "5m arm circles + band pull-aparts", cooldown = "5m chest & shoulder stretch", durationMin = durationMin),
                WorkoutDayEntity(dayIndex = 1, dayName = days[1], focus = "Pull (Posture)", splitType = splitType, muscleGroups = "Back · Biceps · Rear Delts", warmup = "5m scapular shrugs + cat-cow", cooldown = "5m dead hang + lat stretch", durationMin = durationMin),
                WorkoutDayEntity(dayIndex = 2, dayName = days[2], focus = "Legs & Core", splitType = splitType, muscleGroups = "Quads · Hamstrings · Core", warmup = "6m goblet squat pry + hip swings", cooldown = "6m quad & hamstring stretch", durationMin = durationMin),
                WorkoutDayEntity(dayIndex = 3, dayName = days[3], focus = "Active Recovery", splitType = splitType, muscleGroups = "Mobility · Walking", warmup = "5m easy walk", cooldown = "10m foam roll", isRestDay = true, durationMin = 30),
                WorkoutDayEntity(dayIndex = 4, dayName = days[4], focus = "Push (Hypertrophy)", splitType = splitType, muscleGroups = "Chest · Lateral Delts · Arms", warmup = "5m shoulder rotations", cooldown = "5m deep stretch", durationMin = durationMin),
                WorkoutDayEntity(dayIndex = 5, dayName = days[5], focus = "Pull + Legs Combo", splitType = splitType, muscleGroups = "Back · Glutes · Core", warmup = "5m world's greatest stretch", cooldown = "5m breathing reset", durationMin = durationMin),
                WorkoutDayEntity(dayIndex = 6, dayName = days[6], focus = "Full Rest Day", splitType = splitType, muscleGroups = "Recovery", warmup = "Light walk", cooldown = "Stretch if stiff", isRestDay = true, durationMin = 0)
            )
            splitType.contains("3-Day", ignoreCase = true) || splitType.contains("Full-Body", ignoreCase = true) -> listOf(
                WorkoutDayEntity(dayIndex = 0, dayName = days[0], focus = "Full Body A", splitType = splitType, muscleGroups = "Chest · Back · Quads · Core", warmup = "6m dynamic mobility", cooldown = "5m static stretch", durationMin = durationMin),
                WorkoutDayEntity(dayIndex = 1, dayName = days[1], focus = "Rest & Mobility", splitType = splitType, muscleGroups = "Recovery", warmup = "Easy walk", cooldown = "Hip opener", isRestDay = true, durationMin = 20),
                WorkoutDayEntity(dayIndex = 2, dayName = days[2], focus = "Full Body B", splitType = splitType, muscleGroups = "Shoulders · Glutes · Arms", warmup = "6m band warm-up", cooldown = "5m breathing", durationMin = durationMin),
                WorkoutDayEntity(dayIndex = 3, dayName = days[3], focus = "Rest Day", splitType = splitType, muscleGroups = "Recovery", warmup = "None", cooldown = "Light stretch", isRestDay = true, durationMin = 0),
                WorkoutDayEntity(dayIndex = 4, dayName = days[4], focus = "Full Body C", splitType = splitType, muscleGroups = "Push · Pull · Legs · Core", warmup = "6m jump rope or march", cooldown = "6m stretch", durationMin = durationMin),
                WorkoutDayEntity(dayIndex = 5, dayName = days[5], focus = "Cardio / Sports", splitType = splitType, muscleGroups = "Conditioning · Core", warmup = "5m jog", cooldown = "5m calves/hamstrings", durationMin = 45),
                WorkoutDayEntity(dayIndex = 6, dayName = days[6], focus = "Full Rest Day", splitType = splitType, muscleGroups = "Recovery", warmup = "None", cooldown = "Hydrate", isRestDay = true, durationMin = 0)
            )
            else -> listOf(
                WorkoutDayEntity(dayIndex = 0, dayName = days[0], focus = "Upper Body A", splitType = splitType, muscleGroups = "Chest · Back · Shoulders", warmup = "5m arm circles + band pull-aparts", cooldown = "5m doorway chest & lat stretch", durationMin = durationMin, isCompleted = true),
                WorkoutDayEntity(dayIndex = 1, dayName = days[1], focus = "Lower Body A", splitType = splitType, muscleGroups = "Quads · Glutes · Core", warmup = "6m hip circles + bodyweight squats", cooldown = "5m quad/hamstring stretch", durationMin = durationMin),
                WorkoutDayEntity(dayIndex = 2, dayName = days[2], focus = "Active Recovery", splitType = splitType, muscleGroups = "Mobility · Posture · Walk", warmup = "10m incline walk", cooldown = "10m spinal mobility", isRestDay = true, durationMin = 30),
                WorkoutDayEntity(dayIndex = 3, dayName = days[3], focus = "Upper Body B", splitType = splitType, muscleGroups = "Back · Chest · Arms", warmup = "5m scapular push-ups", cooldown = "5m forearm & triceps stretch", durationMin = durationMin),
                WorkoutDayEntity(dayIndex = 4, dayName = days[4], focus = "Lower Body B", splitType = splitType, muscleGroups = "Hamstrings · Calves · Core", warmup = "6m glute bridges + leg swings", cooldown = "5m pigeon & calf stretch", durationMin = durationMin),
                WorkoutDayEntity(dayIndex = 5, dayName = days[5], focus = "Core & Conditioning", splitType = splitType, muscleGroups = "Core · Full Body", warmup = "5m jumping jacks", cooldown = "5m box breathing", durationMin = 45),
                WorkoutDayEntity(dayIndex = 6, dayName = days[6], focus = "Full Rest Day", splitType = splitType, muscleGroups = "Recovery & Meal Prep", warmup = "None", cooldown = "Gentle stretch", isRestDay = true, durationMin = 0)
            )
        }
    }

    private fun defaultExercises(): List<ExerciseEntity> = listOf(
        // Chest
        ExerciseEntity(
            muscleGroup = "Chest",
            name = "Push-Ups",
            description = "Foundational horizontal press building chest, front delts, and core bracing.",
            formCues = "Hands slightly wider than shoulders, squeeze glutes, lower chest until elbows hit ~45°.",
            commonMistakes = "Sagging lower back or flaring elbows to 90°.",
            beginnerMod = "Perform hands elevated on a sturdy bench or wall.",
            equipment = "Bodyweight",
            safetyNote = "Stop if sharp front-shoulder pinching occurs.",
            setsReps = "3 × 10–15",
            restSec = 60
        ),
        ExerciseEntity(
            muscleGroup = "Chest",
            name = "Dumbbell Bench Press",
            description = "Joint-friendly pressing movement for balanced left/right chest strength.",
            formCues = "Plant feet flat, retract shoulder blades, control 2-second lowering.",
            commonMistakes = "Bouncing weights off the chest or arching excessively.",
            beginnerMod = "Use light dumbbells on the floor (floor press) to limit depth.",
            equipment = "Dumbbells & Bench",
            safetyNote = "Use a neutral grip if wrists or shoulders feel tender.",
            setsReps = "3 × 8–12",
            restSec = 90
        ),
        // Back
        ExerciseEntity(
            muscleGroup = "Back",
            name = "Lat Pulldown",
            description = "Builds upper-back width and prepares you for strict pull-ups.",
            formCues = "Grip just outside shoulders, pull elbows down toward ribs, pause at collarbone.",
            commonMistakes = "Swinging torso backwards with momentum.",
            beginnerMod = "Use lighter load and focus on full shoulder stretch at top.",
            equipment = "Cable Machine",
            safetyNote = "Never pull behind the neck.",
            setsReps = "3 × 10–12",
            restSec = 75
        ),
        ExerciseEntity(
            muscleGroup = "Back",
            name = "One-Arm Dumbbell Row",
            description = "Unilateral pull fixing desk posture and strengthening mid-back.",
            formCues = "Brace free hand on bench, keep spine neutral, drive elbow to hip.",
            commonMistakes = "Twisting the torso to heave heavier weight.",
            beginnerMod = "Use chest-supported incline row with light dumbbells.",
            equipment = "Dumbbells",
            safetyNote = "Keep lower back flat throughout the set.",
            setsReps = "3 × 10 / side",
            restSec = 60
        ),
        // Shoulders
        ExerciseEntity(
            muscleGroup = "Shoulders",
            name = "Dumbbell Lateral Raise",
            description = "Isolates side delts for balanced aesthetic shoulder width.",
            formCues = "Lead with elbows slightly forward, lift to shoulder height with control.",
            commonMistakes = "Shrugging traps up or using too much momentum.",
            beginnerMod = "Perform seated with light weights (2–4 kg).",
            equipment = "Dumbbells",
            safetyNote = "Keep thumbs slightly up to open shoulder space.",
            setsReps = "3 × 12–15",
            restSec = 60
        ),
        ExerciseEntity(
            muscleGroup = "Shoulders",
            name = "Seated Dumbbell Overhead Press",
            description = "Builds vertical pressing strength and overhead stability.",
            formCues = "Tuck ribs down, press slightly in front of ears, lock out softly.",
            commonMistakes = "Flaring lower ribs and hyperextending the back.",
            beginnerMod = "Alternate arms or use lighter weight with back support.",
            equipment = "Dumbbells",
            safetyNote = "Skip heavy loading if experiencing neck or shoulder pain.",
            setsReps = "3 × 8–10",
            restSec = 90
        ),
        // Arms
        ExerciseEntity(
            muscleGroup = "Arms",
            name = "Hammer Curls",
            description = "Targets biceps and brachialis for arm shape and grip strength.",
            formCues = "Neutral palms facing each other, pin elbows close to ribs.",
            commonMistakes = "Rocking shoulders forward at the top.",
            beginnerMod = "Perform alternating reps slowly.",
            equipment = "Dumbbells",
            safetyNote = "Avoid locking wrists back under fatigue.",
            setsReps = "3 × 10–12",
            restSec = 60
        ),
        ExerciseEntity(
            muscleGroup = "Arms",
            name = "Triceps Rope Pushdown",
            description = "Smooth cable isolation for the back of the arms.",
            formCues = "Keep elbows glued to sides, spread rope gently at the bottom.",
            commonMistakes = "Leaning body weight over the rope.",
            beginnerMod = "Use light tension band attached to a door anchor.",
            equipment = "Cable / Band",
            safetyNote = "Control the return to protect elbow tendons.",
            setsReps = "3 × 12–15",
            restSec = 60
        ),
        // Legs
        ExerciseEntity(
            muscleGroup = "Legs",
            name = "Goblet Squat",
            description = "Beginner-friendly squat reinforcing upright torso and ankle mobility.",
            formCues = "Hold dumbbell at chest, push knees gently out, sit between hips.",
            commonMistakes = "Heels lifting off floor or knees caving inward.",
            beginnerMod = "Squat to a box or chair for consistent depth.",
            equipment = "Dumbbell / Bodyweight",
            safetyNote = "Stop above any depth that causes sharp knee discomfort.",
            setsReps = "3 × 10–12",
            restSec = 90
        ),
        ExerciseEntity(
            muscleGroup = "Legs",
            name = "Romanian Deadlift (DB)",
            description = "Strengthens hamstrings, glutes, and lower-back posture.",
            formCues = "Soft bend in knees, push hips straight back, keep weights hugging thighs.",
            commonMistakes = "Rounding upper or lower back to chase deeper range.",
            beginnerMod = "Practice bodyweight hip hinge with a dowel or broomstick.",
            equipment = "Dumbbells",
            safetyNote = "Only lower until you feel a hamstring stretch with a flat back.",
            setsReps = "3 × 10",
            restSec = 90
        ),
        // Core
        ExerciseEntity(
            muscleGroup = "Core",
            name = "Forearm Plank",
            description = "Anti-extension core staple supporting posture and heavy lifts.",
            formCues = "Elbows under shoulders, tuck pelvis lightly, breathe steadily.",
            commonMistakes = "Holding breath or letting hips drop.",
            beginnerMod = "Perform knees down on a mat for 20–30s intervals.",
            equipment = "Mat",
            safetyNote = "Stop set immediately if lower back aches.",
            setsReps = "3 × 40s",
            restSec = 45
        ),
        ExerciseEntity(
            muscleGroup = "Core",
            name = "Dead Bug",
            description = "Spine-safe coordination drill targeting deep abdominal stability.",
            formCues = "Press lower back firmly into mat, extend opposite arm & leg slowly.",
            commonMistakes = "Letting lower back arch off the floor.",
            beginnerMod = "Extend only legs while keeping arms steady.",
            equipment = "Mat",
            safetyNote = "Great low-impact option on recovery or menstrual days.",
            setsReps = "3 × 8 / side",
            restSec = 45
        ),
        // Full Body
        ExerciseEntity(
            muscleGroup = "Full Body",
            name = "Kettlebell / DB Thruster",
            description = "Time-efficient squat-to-press conditioning move.",
            formCues = "Smoothly transfer leg drive into overhead press without pausing awkwardly.",
            commonMistakes = "Pressing too early before hips extend.",
            beginnerMod = "Use light bodyweight squat + reach overhead.",
            equipment = "Dumbbells",
            safetyNote = "Skip high-rep speed work on low-energy or recovery days.",
            setsReps = "3 × 10",
            restSec = 75
        ),
        ExerciseEntity(
            muscleGroup = "Full Body",
            name = "Brisk Recovery Walk & Stretch",
            description = "Gentle low-impact movement promoting blood flow and recovery.",
            formCues = "Relax shoulders, nasal breathe, finish with 5m calf & hip stretches.",
            commonMistakes = "Walking hunched over a phone screen.",
            beginnerMod = "Start with 15 minutes indoors or outdoors.",
            equipment = "None",
            safetyNote = "Ideal active recovery and cycle-friendly alternative.",
            setsReps = "1 × 25–35 min",
            restSec = 0
        )
    )
}
