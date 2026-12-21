package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.core.DateUtils
import com.example.data.local.ResolutionEntity
import com.example.data.local.RoutineBlockEntity
import com.example.data.local.StudyItemEntity
import com.example.data.local.UserProfileEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "FirebaseAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AiAnalysisResult(
    val summary: String,
    val parsedItems: List<StudyItemEntity>,
    val prioritizedDayBlocks: List<RoutineBlockEntity>
)

interface AiRepository {
    suspend fun analyzeTimetableAndBuildDay(
        fileName: String,
        rawText: String?,
        attachedImage: Bitmap?,
        targetDateIso: String,
        profile: UserProfileEntity
    ): Result<AiAnalysisResult>

    suspend fun generateFullDayBlueprint(
        targetDateIso: String,
        profile: UserProfileEntity,
        existingStudyItems: List<StudyItemEntity>
    ): Result<AiAnalysisResult>

    suspend fun generateResolutionSuggestions(
        activeYear: Int,
        course: String,
        goalsSummary: String
    ): Result<List<ResolutionEntity>>
}

class FirebaseAiRepository : AiRepository {

    private val dayPlanSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Concise priority summary explaining how the day timetable was organized around classes, exams, revision, and the evening workout"),
            "studyItems" to Schema.array(
                description = "Extracted or scheduled classes, exams, and quick revision items for the exact requested date",
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(),
                        "courseCode" to Schema.string(),
                        "itemType" to Schema.enumeration(listOf("Class", "Exam", "Revision")),
                        "startTime" to Schema.string(description = "24-hour HH:mm format"),
                        "endTime" to Schema.string(description = "24-hour HH:mm format"),
                        "priority" to Schema.enumeration(listOf("High", "Medium", "Low")),
                        "roomOrTopic" to Schema.string()
                    )
                )
            ),
            "dayBlocks" to Schema.array(
                description = "Complete conflict-free A-to-Z daily schedule from wake-up to bedtime",
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(),
                        "startTime" to Schema.string(description = "24-hour HH:mm format"),
                        "endTime" to Schema.string(description = "24-hour HH:mm format"),
                        "category" to Schema.enumeration(
                            listOf("Wake", "Hygiene", "Mobility", "Meal", "Commute", "College", "Exam", "Study", "Tech", "Workout", "Break", "Personal", "Reflection", "Sleep", "Free")
                        ),
                        "isProtected" to Schema.boolean(),
                        "isFromUpload" to Schema.boolean(),
                        "guidance" to Schema.string(description = "Actionable step-by-step guidance explaining exactly what to do during this block and why it has this priority")
                    )
                )
            )
        )
    )

    private val resolutionSchema = Schema.obj(
        properties = mapOf(
            "suggestions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "category" to Schema.string(),
                        "title" to Schema.string(),
                        "why" to Schema.string(),
                        "baseline" to Schema.string(),
                        "target" to Schema.string(),
                        "milestones" to Schema.string(),
                        "weeklyActions" to Schema.string(),
                        "priority" to Schema.enumeration(listOf("High", "Medium", "Low"))
                    )
                )
            )
        )
    )

    private fun structuredConfig(schema: Schema, level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryDayModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = structuredConfig(dayPlanSchema, ThinkingLevel.LOW)
        )
    }

    private val fallbackDayModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = structuredConfig(dayPlanSchema, ThinkingLevel.MINIMAL)
        )
    }

    private val primaryResolutionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = structuredConfig(resolutionSchema, ThinkingLevel.LOW)
        )
    }

    private val fallbackResolutionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = structuredConfig(resolutionSchema, ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    override suspend fun analyzeTimetableAndBuildDay(
        fileName: String,
        rawText: String?,
        attachedImage: Bitmap?,
        targetDateIso: String,
        profile: UserProfileEntity
    ): Result<AiAnalysisResult> {
        return try {
            val dayName = DateUtils.dayOfWeekShort(targetDateIso)
            val promptText = buildString {
                appendLine("You are RAZABERRY, a personal development & academic scheduler.")
                appendLine("Target EXACT date: $targetDateIso ($dayName). Do NOT shift items to another date.")
                appendLine("User profile: ${profile.collegeCourse}, Fitness: ${profile.fitnessLevel}, Split: ${profile.workoutSplit}.")
                appendLine("Anchors: Wake ${profile.wakeUpTime}, Bedtime ${profile.bedtime}, College ${profile.collegeStart}-${profile.collegeEnd}, Commute ${profile.commuteMins}m.")
                appendLine("Evening Workout anchor: ${profile.workoutStartTime} for ${profile.workoutDurationMins} minutes.")
                appendLine("Break defaults: ${profile.studyBreakMins}m study break, ${profile.recoveryBreakMins}m recovery, ${profile.postCollegeUnwindMins}m post-college unwind.")
                appendLine("Source file: $fileName.")
                if (!rawText.isNullOrBlank()) {
                    appendLine("Uploaded timetable / exam content:")
                    appendLine(rawText.take(6000))
                } else if (attachedImage != null) {
                    appendLine("Analyze the attached timetable or exam schedule image carefully.")
                }
                appendLine()
                appendLine("Tasks:")
                appendLine("1) Extract every class, exam, and priority revision topic relevant to $targetDateIso ($dayName) into studyItems.")
                appendLine("2) Build a COMPLETE, conflict-free A-to-Z daily timetable in dayBlocks from ${profile.wakeUpTime} (wake-up) to ${profile.bedtime} (sleep), including hygiene, mobility, meals, commute, all uploaded classes/exams (isProtected=true, isFromUpload=true), strategic breaks, focused study & quick revision for highest-priority exams, the ${profile.workoutStartTime} (${profile.workoutDurationMins}m) workout, personal dev, nightly 1 Small Win + 1 Tiny Leak reflection, and sleep.")
                appendLine("3) Make every block's guidance field specific and actionable.")
            }

            val promptContent: Content = if (attachedImage != null) {
                content {
                    image(attachedImage)
                    text(promptText)
                }
            } else {
                content {
                    text(promptText)
                }
            }

            val jsonStr = runWithFallback(primaryDayModel, fallbackDayModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonStr.isBlank()) {
                return Result.failure(IllegalStateException("Gemini returned an empty schedule response."))
            }

            Result.success(parseDayPlanJson(jsonStr, targetDateIso, fileName))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Timetable analysis timed out", e)
            Result.failure(Exception("AI analysis timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Timetable analysis failed", e)
            Result.failure(Exception(e.localizedMessage ?: "Gemini timetable analysis failed."))
        }
    }

    override suspend fun generateFullDayBlueprint(
        targetDateIso: String,
        profile: UserProfileEntity,
        existingStudyItems: List<StudyItemEntity>
    ): Result<AiAnalysisResult> {
        val dayShort = DateUtils.dayOfWeekShort(targetDateIso)
        val relevant = existingStudyItems.filter {
            it.dateIso == targetDateIso || (it.dayOfWeek.equals(dayShort, true) && it.itemType == "Class")
        }
        val upcomingExams = existingStudyItems.filter { it.itemType == "Exam" }.take(5)
        val summaryText = buildString {
            appendLine("Classes/Revision on $targetDateIso ($dayShort):")
            if (relevant.isEmpty()) appendLine("- Use standard college hours ${profile.collegeStart}-${profile.collegeEnd}")
            relevant.forEach { appendLine("- ${it.itemType} [${it.priority}]: ${it.courseCode} ${it.title} ${it.startTime}-${it.endTime} (${it.roomOrTopic})") }
            if (upcomingExams.isNotEmpty()) {
                appendLine("Upcoming exams to prioritize revision for:")
                upcomingExams.forEach { appendLine("- ${it.courseCode} ${it.title} on ${it.dateIso} (${it.roomOrTopic})") }
            }
        }
        return analyzeTimetableAndBuildDay(
            fileName = "daily_blueprint_request",
            rawText = summaryText,
            attachedImage = null,
            targetDateIso = targetDateIso,
            profile = profile
        )
    }

    override suspend fun generateResolutionSuggestions(
        activeYear: Int,
        course: String,
        goalsSummary: String
    ): Result<List<ResolutionEntity>> {
        return try {
            val prompt = """
                Suggest 3 tailored, measurable SMART annual resolutions for year $activeYear for a student in "$course" whose goals are: "$goalsSummary".
                Keep each title crisp, realistic, and motivating. Categories can include Academics, Programming/Tech, AI, Fintech & Entrepreneurship, Finance, Communication, Fitness, Reading, Discipline, Leadership.
            """.trimIndent()

            val jsonStr = runWithFallback(primaryResolutionModel, fallbackResolutionModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonStr.isBlank()) {
                return Result.failure(IllegalStateException("Gemini returned empty suggestions."))
            }

            val root = JSONObject(jsonStr)
            val arr = root.getJSONArray("suggestions")
            val list = (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                ResolutionEntity(
                    year = activeYear,
                    category = o.optString("category", "Discipline"),
                    title = o.optString("title", "Focus Goal"),
                    why = o.optString("why", ""),
                    baseline = o.optString("baseline", "Starting now"),
                    target = o.optString("target", "Measurable completion"),
                    deadline = "$activeYear-12-15",
                    milestones = o.optString("milestones", "Quarterly checkpoints"),
                    weeklyActions = o.optString("weeklyActions", "Weekly review"),
                    priority = o.optString("priority", "Medium"),
                    progressPct = 0,
                    status = "Active",
                    isAiSuggestion = true,
                    suggestionState = "Pending"
                )
            }
            Result.success(list)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Resolution suggestions timed out", e)
            Result.failure(Exception("AI suggestions timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Resolution suggestions failed", e)
            Result.failure(Exception(e.localizedMessage ?: "Failed to load Gemini suggestions."))
        }
    }

    private fun parseDayPlanJson(
        jsonStr: String,
        targetDateIso: String,
        fileName: String
    ): AiAnalysisResult {
        val root = JSONObject(jsonStr)
        val summary = root.optString("summary", "Prioritized A-to-Z plan created for ${DateUtils.formatShortDisplay(targetDateIso)}.")
        val dayName = DateUtils.dayOfWeekShort(targetDateIso)

        val studyArr = root.optJSONArray("studyItems")
        val parsedStudy = mutableListOf<StudyItemEntity>()
        if (studyArr != null) {
            for (i in 0 until studyArr.length()) {
                val o = studyArr.optJSONObject(i) ?: continue
                val type = o.optString("itemType", "Class")
                parsedStudy.add(
                    StudyItemEntity(
                        title = o.optString("title", "Study Item"),
                        courseCode = o.optString("courseCode", "MOD-${101 + i}"),
                        itemType = type,
                        dayOfWeek = if (type == "Class") dayName else "Exact",
                        dateIso = targetDateIso,
                        startTime = o.optString("startTime", "09:00"),
                        endTime = o.optString("endTime", "10:00"),
                        priority = o.optString("priority", if (type == "Exam") "High" else "Medium"),
                        roomOrTopic = o.optString("roomOrTopic", "Prioritized for $targetDateIso"),
                        isFromAi = true,
                        sourceFile = fileName
                    )
                )
            }
        }

        val blocksArr = root.optJSONArray("dayBlocks")
        val parsedBlocks = mutableListOf<RoutineBlockEntity>()
        if (blocksArr != null) {
            for (i in 0 until blocksArr.length()) {
                val o = blocksArr.optJSONObject(i) ?: continue
                val cat = o.optString("category", "Study")
                val s = DateUtils.parseTimeToMinutes(o.optString("startTime", "07:00"), 420)
                val e = DateUtils.parseTimeToMinutes(o.optString("endTime", "08:00"), s + 45).coerceAtLeast(s + 10)
                val xp = when (cat) {
                    "Workout" -> 25
                    "Study", "Tech", "Exam" -> 20
                    else -> 10
                }
                parsedBlocks.add(
                    RoutineBlockEntity(
                        dateIso = targetDateIso,
                        title = o.optString("title", "Routine Block"),
                        startMin = s,
                        endMin = e,
                        category = cat,
                        isProtected = o.optBoolean("isProtected", cat == "Sleep" || cat == "College" || cat == "Exam"),
                        isFromUpload = o.optBoolean("isFromUpload", false),
                        xpValue = xp,
                        notes = o.optString("guidance", ""),
                        orderIndex = i
                    )
                )
            }
        }

        return AiAnalysisResult(
            summary = summary,
            parsedItems = parsedStudy,
            prioritizedDayBlocks = parsedBlocks.sortedBy { it.startMin }
        )
    }
}
