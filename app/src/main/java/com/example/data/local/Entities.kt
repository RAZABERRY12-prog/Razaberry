package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val name: String = "Yusuf",
    val inviteCode: String = "RAZA-108",
    val age: Int = 19,
    val collegeCourse: String = "B.Tech CSE · Year 1",
    val gender: String = "Male", // "Male" | "Female" | "Prefer not to say"
    val fitnessLevel: String = "Beginner", // "Beginner" | "Intermediate" | "Advanced"
    val goalsSummary: String = "Master DSA, build AI & fintech projects, stay consistent at 5 PM gym, sharpen poise",
    val limitations: String = "",
    // Daily Schedule Inputs
    val wakeUpTime: String = "06:30",
    val bedtime: String = "23:00",
    val collegeStart: String = "09:00",
    val collegeEnd: String = "15:30",
    val commuteMins: Int = 30,
    val breakfastTime: String = "07:45",
    val lunchTime: String = "13:00",
    val dinnerTime: String = "20:00",
    val workoutStartTime: String = "17:00",
    val workoutDurationMins: Int = 75,
    val studyHoursPerDay: Float = 2.5f,
    val personalDevHoursPerDay: Float = 1.0f,
    val freeTimeHoursPerDay: Float = 1.5f,
    val recurringCommitments: String = "Evening walk, Friday lab review",
    // Fitness Preferences
    val fitnessLocation: String = "Both", // "Home" | "Gym" | "Both"
    val equipment: String = "Dumbbells, Pull-up bar, Mat, Cable machine",
    val workoutSplit: String = "4-Day Upper/Lower",
    val workoutGeneratorMode: String = "Smart Week Analyzer", // "Smart Week Analyzer" | "Custom + Recovery" | "Premade Split" | "Aesthetic Focus"
    val restDaysCsv: String = "Wed,Sun",
    val enjoyedExercises: String = "Push-ups, Goblet Squats, Lat Pulldown, Plank",
    val avoidedExercises: String = "Behind-neck press",
    // Break Defaults
    val studyBreakMins: Int = 10,
    val recoveryBreakMins: Int = 20,
    val postCollegeUnwindMins: Int = 45,
    // App Preferences
    val onboardingCompleted: Boolean = true,
    val darkMode: Boolean = true,
    val templateMode: String = "AI", // "AI" | "Premade" | "Custom"
    val autoAdjustByCycle: Boolean = true,
    val shareVisibility: String = "Friends", // "Public" | "Friends" | "Private"
    val activeYear: Int = 2027,
    // Gamification
    val totalXp: Int = 485,
    val streakDays: Int = 6,
    val lastBonusDateIso: String = "",
    // Cycle Tracker Baseline (STRICTLY used only when gender == "Female")
    val lastPeriodStartIso: String = "2026-12-18",
    val cycleLengthDays: Int = 28,
    val periodDurationDays: Int = 5,
    val commonSymptoms: String = "Fatigue, Mild cramps, Low focus",
    // Harada Central Goal
    val haradaCentralGoal: String = "Become a disciplined, high-output CSE builder & athlete",
    // Friend View Demo Toggle
    val friendViewMode: Boolean = false,
    val activeFriendId: Int = 1,
    // Dark-Mode Theme Glow Customization
    val accentPreset: String = "ORANGE", // "ORANGE" | "AMBER" | "CRIMSON" | "COPPER"
    val accentGlowIntensity: Float = 0.7f
)

@Entity(tableName = "routine_blocks")
data class RoutineBlockEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val dateIso: String,
    val title: String,
    val startMin: Int,
    val endMin: Int,
    val category: String, // "Wake" | "Hygiene" | "Mobility" | "Meal" | "Commute" | "College" | "Exam" | "Study" | "Tech" | "Workout" | "Break" | "Personal" | "Reflection" | "Sleep" | "Free"
    val isCompleted: Boolean = false,
    val isSkipped: Boolean = false,
    val isProtected: Boolean = false,
    val isFromUpload: Boolean = false,
    val xpValue: Int = 10,
    val notes: String = "",
    val orderIndex: Int = 0
)

@Entity(tableName = "study_items")
data class StudyItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val courseCode: String,
    val itemType: String, // "Class" | "Exam" | "Revision"
    val dayOfWeek: String, // "Mon".."Sun" or "Exact"
    val dateIso: String, // Exact YYYY-MM-DD when applicable
    val startTime: String, // HH:mm
    val endTime: String, // HH:mm
    val priority: String, // "High" | "Medium" | "Low"
    val roomOrTopic: String = "",
    val isCompleted: Boolean = false,
    val isFromAi: Boolean = false,
    val sourceFile: String = ""
)

@Entity(tableName = "workout_days")
data class WorkoutDayEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val dayIndex: Int, // 0=Mon..6=Sun
    val dayName: String,
    val focus: String,
    val splitType: String,
    val muscleGroups: String,
    val warmup: String,
    val cooldown: String,
    val isRestDay: Boolean = false,
    val isCompleted: Boolean = false,
    val durationMin: Int = 75,
    val notes: String = ""
)

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val muscleGroup: String, // "Chest" | "Back" | "Shoulders" | "Arms" | "Legs" | "Core" | "Full Body"
    val name: String,
    val description: String,
    val formCues: String,
    val commonMistakes: String,
    val beginnerMod: String,
    val equipment: String,
    val safetyNote: String,
    val setsReps: String,
    val restSec: Int,
    val isCompletedToday: Boolean = false,
    val loggedWeight: String = ""
)

@Entity(tableName = "workout_logs")
data class WorkoutLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val dateIso: String,
    val focus: String,
    val durationMin: Int,
    val exercisesDone: Int,
    val xpEarned: Int,
    val splitType: String
)

@Entity(tableName = "harada_habits")
data class HaradaHabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val pillar: String, // "Environment" | "Social Warmth" | "Communication" | "Character" | "Study" | "Fitness" | "Sleep" | "Mindset"
    val title: String,
    val fallback2Min: String,
    val sortOrder: Int = 0
)

@Entity(tableName = "harada_checks")
data class HaradaCheckEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val habitId: Int,
    val dateIso: String,
    val status: String // "DONE" | "PARTIAL" | "MISSED"
)

@Entity(tableName = "resolutions")
data class ResolutionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val year: Int,
    val category: String,
    val title: String,
    val why: String,
    val baseline: String,
    val target: String,
    val deadline: String,
    val milestones: String,
    val weeklyActions: String,
    val priority: String, // "High" | "Medium" | "Low"
    val progressPct: Int,
    val status: String, // "Active" | "Completed" | "Paused"
    val isAiSuggestion: Boolean = false,
    val suggestionState: String = "Accepted" // "Accepted" | "Pending" | "Rejected"
)

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val dateIso: String,
    val smallWin: String,
    val tinyLeak: String,
    val mood: String,
    val energy: Int, // 1..5
    val notes: String = ""
)

@Entity(tableName = "friends")
data class FriendEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val code: String,
    val name: String,
    val course: String,
    val status: String, // "Accepted" | "Pending"
    val currentActivity: String,
    val xp: Int,
    val streak: Int,
    // JSON array of {"title","startMin","endMin","category"}
    val scheduleJson: String
)

@Entity(tableName = "community_posts")
data class CommunityPostEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val authorName: String,
    val authorHandle: String,
    val isUser: Boolean = false,
    val timeAgo: String,
    val activityTag: String,
    val content: String,
    val visibility: String, // "Public" | "Friends" | "Private"
    val xpBadge: Int = 0,
    val fireCount: Int = 0,
    val clapCount: Int = 0,
    val flexCount: Int = 0,
    val userReactedFire: Boolean = false,
    val userReactedClap: Boolean = false,
    val userReactedFlex: Boolean = false
)

@Entity(tableName = "template_presets")
data class TemplatePresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val scope: String, // "Timetable" | "Workout" | "Harada"
    val mode: String, // "AI" | "Premade" | "Custom"
    val summary: String,
    val configDetail: String
)

@Entity(tableName = "cycle_logs")
data class CycleLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val dateIso: String,
    val flow: String, // "None" | "Light" | "Medium" | "Heavy"
    val painLevel: Int, // 1..5
    val energyLevel: Int, // 1..5
    val mood: String,
    val symptoms: String,
    val notes: String = ""
)

@Entity(tableName = "xp_history")
data class XpHistoryEntity(
    @PrimaryKey val dateIso: String,
    val xpEarned: Int,
    val tasksCompleted: Int
)
