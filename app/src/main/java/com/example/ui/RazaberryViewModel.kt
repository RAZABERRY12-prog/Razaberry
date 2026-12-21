package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.DateUtils
import com.example.data.FriendBlock
import com.example.data.RazaberryRepository
import com.example.data.ai.AiRepository
import com.example.data.ai.FirebaseAiRepository
import com.example.data.local.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class RazaberryViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = RazaberryDatabase.getInstance(application).dao()
    val repository = RazaberryRepository(dao)
    private val aiRepository: AiRepository = FirebaseAiRepository()

    private val _selectedDateIso = MutableStateFlow(DateUtils.todayIso())
    val selectedDateIso: StateFlow<String> = _selectedDateIso.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isAnalyzingTimetable = MutableStateFlow(false)
    val isAnalyzingTimetable: StateFlow<Boolean> = _isAnalyzingTimetable.asStateFlow()

    private val _aiNoticeBanner = MutableStateFlow<String?>(null)
    val aiNoticeBanner: StateFlow<String?> = _aiNoticeBanner.asStateFlow()

    private val _aiErrorMessage = MutableStateFlow<String?>(null)
    val aiErrorMessage: StateFlow<String?> = _aiErrorMessage.asStateFlow()

    private val _lastAiSummary = MutableStateFlow<String?>(null)
    val lastAiSummary: StateFlow<String?> = _lastAiSummary.asStateFlow()

    private val _showOnboardingModal = MutableStateFlow(false)
    val showOnboardingModal: StateFlow<Boolean> = _showOnboardingModal.asStateFlow()

    private val _showShareModal = MutableStateFlow(false)
    val showShareModal: StateFlow<Boolean> = _showShareModal.asStateFlow()

    private val _isGeneratingAiResolutions = MutableStateFlow(false)
    val isGeneratingAiResolutions: StateFlow<Boolean> = _isGeneratingAiResolutions.asStateFlow()

    val profile: StateFlow<UserProfileEntity> = repository.profile
        .filterNotNull()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProfileEntity())

    val selectedDayBlocks: StateFlow<List<RoutineBlockEntity>> = _selectedDateIso
        .flatMapLatest { date -> repository.observeRoutineForDate(date) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allRoutineBlocks: StateFlow<List<RoutineBlockEntity>> = repository.allRoutineBlocks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studyItems: StateFlow<List<StudyItemEntity>> = repository.studyItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val workoutDays: StateFlow<List<WorkoutDayEntity>> = repository.workoutDays
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val exercises: StateFlow<List<ExerciseEntity>> = repository.exercises
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val workoutLogs: StateFlow<List<WorkoutLogEntity>> = repository.workoutLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val haradaHabits: StateFlow<List<HaradaHabitEntity>> = repository.haradaHabits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val haradaChecks: StateFlow<List<HaradaCheckEntity>> = repository.haradaChecks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val resolutions: StateFlow<List<ResolutionEntity>> = repository.resolutions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val journalEntries: StateFlow<List<JournalEntryEntity>> = repository.journalEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val friends: StateFlow<List<FriendEntity>> = repository.friends
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val communityPosts: StateFlow<List<CommunityPostEntity>> = repository.communityPosts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val templates: StateFlow<List<TemplatePresetEntity>> = repository.templates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cycleLogs: StateFlow<List<CycleLogEntity>> = repository.cycleLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentXpHistory: StateFlow<List<XpHistoryEntity>> = repository.recentXpHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            repository.ensureRoutineExistsForDate(_selectedDateIso.value)
        }
    }

    fun selectDate(dateIso: String) {
        _selectedDateIso.value = dateIso
        viewModelScope.launch {
            repository.ensureRoutineExistsForDate(dateIso)
        }
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun openOnboarding() {
        _showOnboardingModal.value = true
    }

    fun closeOnboarding() {
        _showOnboardingModal.value = false
    }

    fun openShareModal() {
        _showShareModal.value = true
    }

    fun closeShareModal() {
        _showShareModal.value = false
    }

    fun toggleDarkMode() {
        viewModelScope.launch {
            val p = profile.value
            repository.updateProfileOnly(p.copy(darkMode = !p.darkMode))
            showToast(if (!p.darkMode) "Dark mode enabled" else "Light mode enabled")
        }
    }

    fun setAccentPreset(presetKey: String, label: String) {
        viewModelScope.launch {
            val p = profile.value
            repository.updateProfileOnly(p.copy(accentPreset = presetKey))
            showToast("Accent glow: $label")
        }
    }

    fun setAccentGlowIntensity(intensity: Float) {
        viewModelScope.launch {
            val clamped = intensity.coerceIn(0.15f, 1.0f)
            repository.updateProfileOnly(profile.value.copy(accentGlowIntensity = clamped))
        }
    }

    fun setTemplateMode(mode: String) {
        viewModelScope.launch {
            repository.updateProfileOnly(profile.value.copy(templateMode = mode))
            showToast("Template mode: $mode")
        }
    }

    fun toggleFriendViewMode() {
        viewModelScope.launch {
            val p = profile.value
            repository.updateProfileOnly(p.copy(friendViewMode = !p.friendViewMode))
            showToast(if (!p.friendViewMode) "Switched to Friend View (demo)" else "Returned to Your View")
        }
    }

    fun setActiveFriend(friendId: Int) {
        viewModelScope.launch {
            repository.updateProfileOnly(profile.value.copy(activeFriendId = friendId))
        }
    }

    fun setActiveYear(year: Int) {
        viewModelScope.launch {
            repository.updateProfileOnly(profile.value.copy(activeYear = year))
        }
    }

    fun setShareVisibility(visibility: String) {
        viewModelScope.launch {
            repository.updateProfileOnly(profile.value.copy(shareVisibility = visibility))
            showToast("Post visibility: $visibility")
        }
    }

    fun setAutoAdjustCycle(enabled: Boolean) {
        viewModelScope.launch {
            val updated = profile.value.copy(autoAdjustByCycle = enabled)
            repository.saveProfileAndRecalculate(updated, _selectedDateIso.value)
            showToast(if (enabled) "Cycle-aware schedule buffers enabled" else "Cycle-aware adjustments paused")
        }
    }

    fun saveProfile(updated: UserProfileEntity, regenerateWorkout: Boolean = false) {
        viewModelScope.launch {
            repository.saveProfileAndRecalculate(updated.copy(onboardingCompleted = true), _selectedDateIso.value, regenerateWorkout)
            _showOnboardingModal.value = false
            showToast("Profile saved & daily routine recalculated!")
        }
    }

    fun applyCloudWorkspaceSnapshot(data: Map<String, Any>) {
        viewModelScope.launch {
            val current = profile.value
            val restored = current.copy(
                name = (data["name"] as? String)?.ifBlank { current.name } ?: current.name,
                inviteCode = (data["inviteCode"] as? String)?.ifBlank { current.inviteCode } ?: current.inviteCode,
                collegeCourse = (data["collegeCourse"] as? String)?.ifBlank { current.collegeCourse } ?: current.collegeCourse,
                wakeUpTime = (data["wakeUpTime"] as? String) ?: current.wakeUpTime,
                bedtime = (data["bedtime"] as? String) ?: current.bedtime,
                collegeStart = (data["collegeStart"] as? String) ?: current.collegeStart,
                collegeEnd = (data["collegeEnd"] as? String) ?: current.collegeEnd,
                workoutStartTime = (data["workoutStartTime"] as? String) ?: current.workoutStartTime,
                workoutDurationMins = (data["workoutDurationMins"] as? Number)?.toInt() ?: current.workoutDurationMins,
                workoutSplit = (data["workoutSplit"] as? String) ?: current.workoutSplit,
                totalXp = maxOf(current.totalXp, (data["totalXp"] as? Number)?.toInt() ?: current.totalXp),
                streakDays = maxOf(current.streakDays, (data["streakDays"] as? Number)?.toInt() ?: current.streakDays),
                accentPreset = (data["accentPreset"] as? String) ?: current.accentPreset,
                accentGlowIntensity = (data["accentGlowIntensity"] as? Number)?.toFloat() ?: current.accentGlowIntensity
            )
            if (restored != current) {
                repository.updateProfileOnly(restored)
            }
        }
    }

    fun resetSetup() {
        viewModelScope.launch {
            repository.resetAllDemoData()
            _selectedDateIso.value = DateUtils.todayIso()
            _showOnboardingModal.value = true
            showToast("Reset to starter data")
        }
    }

    fun toggleBlockComplete(block: RoutineBlockEntity) {
        viewModelScope.launch {
            val msg = repository.toggleRoutineBlockComplete(block)
            showToast(msg)
        }
    }

    fun skipBlock(block: RoutineBlockEntity) {
        viewModelScope.launch {
            repository.skipBlock(block)
            showToast("Marked skipped · no streak penalty")
        }
    }

    suspend fun getRescheduleSlots(block: RoutineBlockEntity): List<Pair<Int, Int>> =
        repository.findRescheduleSlots(block)

    fun rescheduleBlock(block: RoutineBlockEntity, startMin: Int, endMin: Int) {
        viewModelScope.launch {
            repository.rescheduleBlock(block, startMin, endMin)
            showToast("Moved to ${DateUtils.formatMinutes12h(startMin)} without shifting your day")
        }
    }

    fun regenerateTodayRoutine() {
        viewModelScope.launch {
            repository.regenerateRoutineForDate(_selectedDateIso.value)
            showToast("Rebuilt plan for ${DateUtils.formatShortDisplay(_selectedDateIso.value)}")
        }
    }

    fun addCustomRoutineBlock(title: String, startMin: Int, endMin: Int, category: String) {
        viewModelScope.launch {
            repository.addRoutineBlock(
                RoutineBlockEntity(
                    dateIso = _selectedDateIso.value,
                    title = title,
                    startMin = startMin,
                    endMin = endMin,
                    category = category,
                    xpValue = if (category in listOf("Study", "Tech")) 20 else if (category == "Workout") 25 else 10
                )
            )
            showToast("Added block to ${DateUtils.formatShortDisplay(_selectedDateIso.value)}")
        }
    }

    fun syncSharedActivitiesToRoutine(activities: List<com.example.data.connect.SharedActivityDoc>) {
        viewModelScope.launch {
            val allCurrent = allRoutineBlocks.value
            for (act in activities) {
                if (act.id.isBlank() || act.dateIso.isBlank()) continue
                val marker = "[SHARED:${act.id}]"
                val existing = allCurrent.firstOrNull { it.notes.contains(marker) }
                if (act.isMutuallyApproved()) {
                    val subtitle = buildString {
                        append(marker)
                        if (act.location.isNotBlank()) append(" · ${act.location}")
                        if (act.description.isNotBlank()) append(" · ${act.description}")
                    }
                    if (existing == null) {
                        repository.addRoutineBlock(
                            RoutineBlockEntity(
                                dateIso = act.dateIso,
                                title = "🤝 ${act.title}",
                                startMin = act.startMin,
                                endMin = act.endMin,
                                category = act.category.ifBlank { "Study" },
                                isProtected = true,
                                xpValue = 20,
                                notes = subtitle
                            )
                        )
                    } else if (
                        existing.dateIso != act.dateIso ||
                        existing.startMin != act.startMin ||
                        existing.endMin != act.endMin ||
                        existing.title != "🤝 ${act.title}"
                    ) {
                        repository.updateRoutineBlock(
                            existing.copy(
                                dateIso = act.dateIso,
                                title = "🤝 ${act.title}",
                                startMin = act.startMin,
                                endMin = act.endMin,
                                notes = subtitle
                            )
                        )
                    }
                } else if (existing != null && (act.status == "CANCELLED" || act.status == "DECLINED")) {
                    repository.deleteRoutineBlock(existing)
                }
            }
        }
    }

    fun clearAiError() {
        _aiErrorMessage.value = null
    }

    private fun decodeScaledBitmap(uri: Uri, maxDim: Int = 1024): Bitmap? {
        return runCatching {
            val resolver = getApplication<Application>().contentResolver
            val raw = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return null
            val scale = maxDim.toFloat() / maxOf(raw.width, raw.height).coerceAtLeast(1)
            if (scale < 1f) {
                Bitmap.createScaledBitmap(raw, (raw.width * scale).toInt().coerceAtLeast(1), (raw.height * scale).toInt().coerceAtLeast(1), true)
            } else raw
        }.getOrNull()
    }

    // Study & Timetable Upload via live Gemini AI (lands strictly on targetDateIso!)
    fun analyzeAndImportTimetableUri(uri: Uri, displayName: String, targetDateIso: String) {
        viewModelScope.launch {
            _isAnalyzingTimetable.value = true
            _aiErrorMessage.value = null
            val currentProfile = profile.value
            val result = withContext(Dispatchers.IO) {
                val lower = displayName.lowercase()
                val isImage = lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".webp")
                val bitmap = if (isImage) decodeScaledBitmap(uri) else null
                val rawText = if (!isImage) {
                    runCatching {
                        getApplication<Application>().contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                } else null
                aiRepository.analyzeTimetableAndBuildDay(displayName, rawText, bitmap, targetDateIso, currentProfile)
            }
            result.onSuccess { ai ->
                repository.replaceRoutineWithAiPlan(targetDateIso, ai.parsedItems, ai.prioritizedDayBlocks)
                _selectedDateIso.value = targetDateIso
                _lastAiSummary.value = ai.summary
                showToast("Gemini built prioritized A-to-Z plan for ${DateUtils.formatShortDisplay(targetDateIso)}!")
            }.onFailure { err ->
                _aiErrorMessage.value = err.message ?: "Gemini timetable analysis failed."
                showToast("AI analysis failed — check banner")
            }
            _isAnalyzingTimetable.value = false
        }
    }

    fun generateAiFullDayBlueprint(targetDateIso: String) {
        viewModelScope.launch {
            _isAnalyzingTimetable.value = true
            _aiErrorMessage.value = null
            val p = profile.value
            val items = studyItems.value
            val result = aiRepository.generateFullDayBlueprint(targetDateIso, p, items)
            result.onSuccess { ai ->
                repository.replaceRoutineWithAiPlan(targetDateIso, ai.parsedItems, ai.prioritizedDayBlocks)
                _selectedDateIso.value = targetDateIso
                _lastAiSummary.value = ai.summary
                showToast("A-to-Z schedule prioritized for ${DateUtils.formatShortDisplay(targetDateIso)}!")
            }.onFailure { err ->
                _aiErrorMessage.value = err.message ?: "Failed to build A-to-Z AI schedule."
                showToast("AI blueprint failed — check banner")
            }
            _isAnalyzingTimetable.value = false
        }
    }

    fun analyzeSampleCsvOnDate(targetDateIso: String) {
        viewModelScope.launch {
            _isAnalyzingTimetable.value = true
            _aiErrorMessage.value = null
            val sampleCsv = """
                Subject,Code,Start,End,Type,Room
                Data Structures & Algos,CSE-201,09:00,10:15,Class,Hall A-101
                Discrete Mathematics,MAT-202,10:30,11:45,Class,Room B-202
                OS Lab Practical,CSE-205,13:30,15:15,Exam,Lab 2
            """.trimIndent()
            val result = aiRepository.analyzeTimetableAndBuildDay(
                fileName = "semester_timetable.csv",
                rawText = sampleCsv,
                attachedImage = null,
                targetDateIso = targetDateIso,
                profile = profile.value
            )
            result.onSuccess { ai ->
                repository.replaceRoutineWithAiPlan(targetDateIso, ai.parsedItems, ai.prioritizedDayBlocks)
                _selectedDateIso.value = targetDateIso
                _lastAiSummary.value = ai.summary
                showToast("Timetable prioritized onto exact date: ${DateUtils.formatShortDisplay(targetDateIso)}")
            }.onFailure { err ->
                _aiErrorMessage.value = err.message ?: "Failed to analyze sample timetable."
                showToast("AI analysis failed")
            }
            _isAnalyzingTimetable.value = false
        }
    }

    fun analyzePastedTimetableText(text: String, targetDateIso: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            _isAnalyzingTimetable.value = true
            _aiErrorMessage.value = null
            val result = aiRepository.analyzeTimetableAndBuildDay(
                fileName = "pasted_schedule.txt",
                rawText = text,
                attachedImage = null,
                targetDateIso = targetDateIso,
                profile = profile.value
            )
            result.onSuccess { ai ->
                repository.replaceRoutineWithAiPlan(targetDateIso, ai.parsedItems, ai.prioritizedDayBlocks)
                _selectedDateIso.value = targetDateIso
                _lastAiSummary.value = ai.summary
                showToast("Prioritized ${ai.prioritizedDayBlocks.size} A-to-Z blocks for ${DateUtils.formatShortDisplay(targetDateIso)}")
            }.onFailure { err ->
                _aiErrorMessage.value = err.message ?: "Failed to analyze pasted timetable."
                showToast("AI analysis failed")
            }
            _isAnalyzingTimetable.value = false
        }
    }

    fun addManualStudyItem(item: StudyItemEntity) {
        viewModelScope.launch {
            repository.addStudyItem(item)
            showToast("Added '${item.title}' on ${DateUtils.formatShortDisplay(item.dateIso)}")
        }
    }

    fun toggleStudyComplete(item: StudyItemEntity) {
        viewModelScope.launch {
            showToast(repository.toggleStudyItemComplete(item))
        }
    }

    fun deleteStudyItem(item: StudyItemEntity) {
        viewModelScope.launch {
            repository.deleteStudyItem(item)
            showToast("Removed study item")
        }
    }

    // Workout
    fun updateWorkoutSplit(splitType: String, mode: String) {
        viewModelScope.launch {
            repository.regenerateWorkoutSplit(splitType, mode)
            showToast("Updated workout split: $splitType")
        }
    }

    fun toggleExerciseDone(ex: ExerciseEntity) {
        viewModelScope.launch {
            repository.toggleExerciseDone(ex)
        }
    }

    fun updateExerciseWeight(ex: ExerciseEntity, weight: String) {
        viewModelScope.launch {
            repository.updateExerciseWeight(ex, weight)
        }
    }

    fun logWorkoutDay(day: WorkoutDayEntity, exercisesDone: Int) {
        viewModelScope.launch {
            showToast(repository.logWorkoutSession(day, exercisesDone))
        }
    }

    // Harada Habits
    fun cycleHabitCheck(habitId: Int, dateIso: String) {
        viewModelScope.launch {
            showToast(repository.cycleHaradaCheck(habitId, dateIso))
        }
    }

    fun addHaradaHabit(pillar: String, title: String, fallback2Min: String) {
        viewModelScope.launch {
            repository.addHaradaHabit(pillar, title, fallback2Min)
            showToast("Added habit to $pillar")
        }
    }

    fun deleteHaradaHabit(habit: HaradaHabitEntity) {
        viewModelScope.launch {
            repository.deleteHaradaHabit(habit)
            showToast("Removed habit")
        }
    }

    fun updateCentralGoal(goal: String) {
        viewModelScope.launch {
            repository.updateProfileOnly(profile.value.copy(haradaCentralGoal = goal))
            showToast("Updated Harada central goal")
        }
    }

    // Resolutions
    fun saveResolution(res: ResolutionEntity) {
        viewModelScope.launch {
            repository.saveResolution(res)
            showToast(if (res.suggestionState == "Accepted") "Goal saved!" else "Suggestion updated")
        }
    }

    fun deleteResolution(res: ResolutionEntity) {
        viewModelScope.launch {
            repository.deleteResolution(res)
            showToast("Goal deleted")
        }
    }

    fun fetchSampleAiResolutions() {
        viewModelScope.launch {
            _isGeneratingAiResolutions.value = true
            _aiErrorMessage.value = null
            val p = profile.value
            val result = aiRepository.generateResolutionSuggestions(p.activeYear, p.collegeCourse, p.goalsSummary)
            result.onSuccess { items ->
                repository.insertSuggestedResolutions(items)
                showToast("Added ${items.size} Gemini goal suggestions!")
            }.onFailure { err ->
                _aiErrorMessage.value = err.message ?: "Failed to generate goal suggestions."
                showToast("AI suggestion error")
            }
            _isGeneratingAiResolutions.value = false
        }
    }

    // Journal
    fun saveJournal(smallWin: String, tinyLeak: String, mood: String, energy: Int, notes: String) {
        viewModelScope.launch {
            val msg = repository.saveJournalEntry(
                JournalEntryEntity(
                    dateIso = _selectedDateIso.value,
                    smallWin = smallWin,
                    tinyLeak = tinyLeak,
                    mood = mood,
                    energy = energy,
                    notes = notes
                )
            )
            showToast(msg)
        }
    }

    // Friends
    fun addFriend(code: String, name: String, course: String) {
        viewModelScope.launch {
            repository.addFriendByCode(code, name, course)
            showToast("Friend request sent!")
        }
    }

    fun acceptFriend(friend: FriendEntity) {
        viewModelScope.launch {
            repository.acceptFriend(friend)
            showToast("Accepted ${friend.name}!")
        }
    }

    fun declineFriend(friend: FriendEntity) {
        viewModelScope.launch {
            repository.declineFriend(friend)
            showToast("Removed request")
        }
    }

    fun updateFriendBlocks(friend: FriendEntity, blocks: List<FriendBlock>) {
        viewModelScope.launch {
            repository.updateFriendSchedule(friend, blocks)
            showToast("Updated ${friend.name}'s schedule")
        }
    }

    // Community
    fun postToCommunity(content: String, tag: String, visibility: String) {
        viewModelScope.launch {
            repository.createCommunityPost(content, tag, visibility)
            showToast("Posted to Community ($visibility)")
        }
    }

    fun togglePostReaction(post: CommunityPostEntity, type: String) {
        viewModelScope.launch {
            repository.toggleReaction(post, type)
        }
    }

    // Templates
    fun applyTemplate(template: TemplatePresetEntity) {
        viewModelScope.launch {
            repository.applyTemplate(template)
            showToast("Applied '${template.name}'")
        }
    }

    fun saveCurrentAsTemplate(name: String, scope: String) {
        viewModelScope.launch {
            val p = profile.value
            val summary = when (scope) {
                "Workout" -> "${p.workoutSplit} at ${p.workoutStartTime} (${p.workoutDurationMins}m)"
                "Harada" -> "Central goal: ${p.haradaCentralGoal.take(40)}"
                else -> "Wake ${p.wakeUpTime}, College ${p.collegeStart}-${p.collegeEnd}, Gym ${p.workoutStartTime}"
            }
            repository.saveTemplate(
                TemplatePresetEntity(
                    name = name.ifBlank { "My ${scope} Preset" },
                    scope = scope,
                    mode = "Custom",
                    summary = summary,
                    configDetail = "Saved from current profile (${p.templateMode} mode)"
                )
            )
            showToast("Saved template '$name'")
        }
    }

    // Cycle Log (Female-only)
    fun saveCycleLog(dateIso: String, flow: String, pain: Int, energy: Int, mood: String, symptoms: String, notes: String) {
        viewModelScope.launch {
            repository.saveCycleLog(
                CycleLogEntity(
                    dateIso = dateIso,
                    flow = flow,
                    painLevel = pain,
                    energyLevel = energy,
                    mood = mood,
                    symptoms = symptoms,
                    notes = notes
                )
            )
            showToast("Cycle log saved for ${DateUtils.formatShortDisplay(dateIso)}")
        }
    }
}
