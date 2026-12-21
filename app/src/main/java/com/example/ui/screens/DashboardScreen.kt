package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import com.example.R
import com.example.core.DateUtils
import com.example.data.local.*
import com.example.ui.RazaberryViewModel
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay

object Routes {
    const val DASHBOARD = "dashboard"
    const val ROUTINE = "routine"
    const val TIMELINE = "timeline"
    const val STUDY = "study"
    const val WORKOUT = "workout"
    const val HABITS = "habits"
    const val MY_YEAR = "my_year"
    const val JOURNAL = "journal"
    const val FRIENDS = "friends"
    const val COMMUNITY = "community"
    const val CYCLE = "cycle"
    const val SETTINGS = "settings"
}

private val DAILY_QUOTES = listOf(
    "Discipline is choosing what you want most over what you want now.",
    "Small consistent reps compound faster than rare heroic sprints.",
    "Protect your energy anchors: sleep, deep study, and 5:00 PM training.",
    "Win the morning, guard the afternoon, reflect quietly at night.",
    "Poise is built in tiny unglamorous micro-habits nobody applauds."
)

@Composable
fun DashboardScreen(
    vm: RazaberryViewModel,
    onNavigate: (String) -> Unit
) {
    val profile by vm.profile.collectAsState()
    val dateIso by vm.selectedDateIso.collectAsState()
    val routineBlocks by vm.selectedDayBlocks.collectAsState()
    val studyItems by vm.studyItems.collectAsState()
    val workoutDays by vm.workoutDays.collectAsState()
    val haradaHabits by vm.haradaHabits.collectAsState()
    val haradaChecks by vm.haradaChecks.collectAsState()
    val resolutions by vm.resolutions.collectAsState()
    val friends by vm.friends.collectAsState()
    val communityPosts by vm.communityPosts.collectAsState()
    val templates by vm.templates.collectAsState()
    val xpHistory by vm.recentXpHistory.collectAsState()
    val cycleLogs by vm.cycleLogs.collectAsState()
    val aiError by vm.aiErrorMessage.collectAsState()
    val context = LocalContext.current

    val today = DateUtils.todayIso()
    val quote = remember(today) { DAILY_QUOTES[kotlin.math.abs(today.hashCode()) % DAILY_QUOTES.size] }
    val todayDayIdx = DateUtils.dayOfWeekIndexMondayZero(dateIso)
    val todayWorkout = workoutDays.find { it.dayIndex == todayDayIdx } ?: workoutDays.firstOrNull()
    val rank = DateUtils.computeRank(profile.totalXp)

    // KPI computations
    val routineTotal = routineBlocks.size.coerceAtLeast(1)
    val routineDone = routineBlocks.count { it.isCompleted }
    val routinePct = (routineDone * 100) / routineTotal

    val todayHabitDone = haradaChecks.count { it.dateIso == today && (it.status == "DONE" || it.status == "PARTIAL") }
    val activeYearGoals = resolutions.filter { it.year == profile.activeYear && (!it.isAiSuggestion || it.suggestionState == "Accepted") }
    val goalsPct = if (activeYearGoals.isEmpty()) 0 else activeYearGoals.map { it.progressPct }.average().toInt()
    val pendingAiGoals = resolutions.count { it.isAiSuggestion && it.suggestionState == "Pending" }

    // Spotlight current / next block
    val nowMin = DateUtils.currentMinutesOfDay()
    val spotlightBlock = routineBlocks.firstOrNull { !it.isCompleted && !it.isSkipped && it.endMin >= nowMin }
        ?: routineBlocks.firstOrNull { !it.isCompleted && !it.isSkipped }
        ?: routineBlocks.firstOrNull()

    // Live timer tick
    var secondsTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            secondsTick = (secondsTick + 1) % 60
        }
    }

    // Reschedule dialog state
    var rescheduleTarget by remember { mutableStateOf<RoutineBlockEntity?>(null) }
    var rescheduleSlots by remember { mutableStateOf<List<Pair<Int, Int>>>(emptyList()) }
    LaunchedEffect(rescheduleTarget) {
        rescheduleTarget?.let { rescheduleSlots = vm.getRescheduleSlots(it) }
    }

    // Journal quick state
    var winText by remember { mutableStateOf("") }
    var leakText by remember { mutableStateOf("") }

    // Save template dialog
    var showSaveTemplate by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 820.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. GLOBAL COMMAND CENTER HERO HEADER
            item {
                DashboardHeroHeader(
                    profile = profile,
                    dateIso = dateIso,
                    rank = rank,
                    quote = quote,
                    onEditOnboarding = { vm.openOnboarding() },
                    onShare = { vm.openShareModal() },
                    onToggleFriendView = { vm.toggleFriendViewMode() },
                    onModeSelected = { vm.setTemplateMode(it) },
                    onOpenCommunity = { onNavigate(Routes.COMMUNITY) }
                )
            }

            // 2. TOP 4-CARD KPI STRIP
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMiniCard(
                        label = "Routine",
                        value = "$routinePct%",
                        sub = "$routineDone/${routineBlocks.size} done",
                        accent = OrangeVibrant,
                        onClick = { onNavigate(Routes.ROUTINE) },
                        modifier = Modifier.weight(1f)
                    )
                    KpiMiniCard(
                        label = "Workout",
                        value = if (todayWorkout?.isCompleted == true) "Done" else if (todayWorkout?.isRestDay == true) "Rest" else "5 PM",
                        sub = todayWorkout?.focus?.take(10) ?: "Ready",
                        accent = OrangeBright,
                        onClick = { onNavigate(Routes.WORKOUT) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMiniCard(
                        label = "Harada",
                        value = "$todayHabitDone/${haradaHabits.size}",
                        sub = "Check-ins today",
                        accent = OrangePeach,
                        onClick = { onNavigate(Routes.HABITS) },
                        modifier = Modifier.weight(1f)
                    )
                    KpiMiniCard(
                        label = "${profile.activeYear} Goals",
                        value = "$goalsPct%",
                        sub = "${activeYearGoals.size} active",
                        accent = SuccessEmerald,
                        onClick = { onNavigate(Routes.MY_YEAR) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (aiError != null) {
                item {
                    AiNoticeBanner(text = aiError!!)
                }
            }

            // Responsive 2-column asymmetric workspace on tablet/wide; 1-column stacked on mobile
            if (isWide) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1.15f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            OutletDailyRoutine(
                                spotlightBlock = spotlightBlock,
                                secondsTick = secondsTick,
                                routineBlocks = routineBlocks,
                                profile = profile,
                                onToggleComplete = { vm.toggleBlockComplete(it) },
                                onSkip = {
                                    vm.skipBlock(it)
                                    rescheduleTarget = it
                                },
                                onCompare = { onNavigate(Routes.FRIENDS) },
                                onViewAll = { onNavigate(Routes.ROUTINE) }
                            )
                            OutletTimeline(
                                routineBlocks = routineBlocks,
                                studyItems = studyItems,
                                onViewAll = { onNavigate(Routes.TIMELINE) }
                            )
                            OutletStudyHub(
                                studyItems = studyItems,
                                onViewAll = { onNavigate(Routes.STUDY) }
                            )
                            OutletWorkout(
                                profile = profile,
                                todayWorkout = todayWorkout,
                                onLogWorkout = { todayWorkout?.let { vm.logWorkoutDay(it, 5) } },
                                onViewAll = { onNavigate(Routes.WORKOUT) }
                            )
                        }
                        Column(
                            modifier = Modifier.weight(0.95f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            OutletHarada(
                                centralGoal = profile.haradaCentralGoal,
                                habits = haradaHabits,
                                checks = haradaChecks,
                                todayIso = today,
                                onCycleCheck = { hid, d -> vm.cycleHabitCheck(hid, d) },
                                onViewAll = { onNavigate(Routes.HABITS) }
                            )
                            OutletFriends(
                                inviteCode = profile.inviteCode,
                                friends = friends,
                                onCopyCode = {
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cb.setPrimaryClip(ClipData.newPlainText("RAZABERRY Code", profile.inviteCode))
                                    vm.showToast("Invite code copied: ${profile.inviteCode}")
                                },
                                onViewAll = { onNavigate(Routes.FRIENDS) }
                            )
                            OutletCommunity(
                                profile = profile,
                                friends = friends,
                                posts = communityPosts,
                                onReact = { p, t -> vm.togglePostReaction(p, t) },
                                onChangeVisibility = { vm.setShareVisibility(it) },
                                onViewAll = { onNavigate(Routes.COMMUNITY) }
                            )
                            OutletMyYear(
                                activeYear = profile.activeYear,
                                goals = activeYearGoals,
                                pendingSuggestions = pendingAiGoals,
                                onSelectYear = { vm.setActiveYear(it) },
                                onViewAll = { onNavigate(Routes.MY_YEAR) }
                            )
                            OutletTemplates(
                                templates = templates,
                                activeMode = profile.templateMode,
                                onApply = { vm.applyTemplate(it) },
                                onSaveCurrent = { showSaveTemplate = true },
                                onViewAll = { onNavigate(Routes.SETTINGS) }
                            )
                            OutletJournalAnalytics(
                                xpHistory = xpHistory,
                                winText = winText,
                                leakText = leakText,
                                onWinChange = { winText = it },
                                onLeakChange = { leakText = it },
                                onSaveQuick = {
                                    if (winText.isNotBlank() || leakText.isNotBlank()) {
                                        vm.saveJournal(winText, leakText, "Focused", 4, "Quick log from Dashboard")
                                        winText = ""
                                        leakText = ""
                                    }
                                },
                                onViewAll = { onNavigate(Routes.JOURNAL) }
                            )
                            // OUTLET 11: STRICTLY GENDER-GATED (Female only!)
                            if (profile.gender == "Female") {
                                OutletCycleTracker(
                                    profile = profile,
                                    dateIso = dateIso,
                                    cycleLogs = cycleLogs,
                                    onToggleAutoAdjust = { vm.setAutoAdjustCycle(it) },
                                    onQuickLog = { flow ->
                                        vm.saveCycleLog(dateIso, flow, 2, 3, "Calm", profile.commonSymptoms, "Quick log from Dashboard")
                                    },
                                    onViewAll = { onNavigate(Routes.CYCLE) }
                                )
                            }
                        }
                    }
                }
            } else {
                // Mobile 1-column stacked collapsible outlets
                item {
                    OutletDailyRoutine(
                        spotlightBlock = spotlightBlock,
                        secondsTick = secondsTick,
                        routineBlocks = routineBlocks,
                        profile = profile,
                        onToggleComplete = { vm.toggleBlockComplete(it) },
                        onSkip = {
                            vm.skipBlock(it)
                            rescheduleTarget = it
                        },
                        onCompare = { onNavigate(Routes.FRIENDS) },
                        onViewAll = { onNavigate(Routes.ROUTINE) }
                    )
                }
                item {
                    OutletTimeline(
                        routineBlocks = routineBlocks,
                        studyItems = studyItems,
                        onViewAll = { onNavigate(Routes.TIMELINE) }
                    )
                }
                item {
                    OutletStudyHub(
                        studyItems = studyItems,
                        onViewAll = { onNavigate(Routes.STUDY) }
                    )
                }
                item {
                    OutletWorkout(
                        profile = profile,
                        todayWorkout = todayWorkout,
                        onLogWorkout = { todayWorkout?.let { vm.logWorkoutDay(it, 5) } },
                        onViewAll = { onNavigate(Routes.WORKOUT) }
                    )
                }
                item {
                    OutletHarada(
                        centralGoal = profile.haradaCentralGoal,
                        habits = haradaHabits,
                        checks = haradaChecks,
                        todayIso = today,
                        onCycleCheck = { hid, d -> vm.cycleHabitCheck(hid, d) },
                        onViewAll = { onNavigate(Routes.HABITS) }
                    )
                }
                item {
                    OutletFriends(
                        inviteCode = profile.inviteCode,
                        friends = friends,
                        onCopyCode = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("RAZABERRY Code", profile.inviteCode))
                            vm.showToast("Invite code copied: ${profile.inviteCode}")
                        },
                        onViewAll = { onNavigate(Routes.FRIENDS) }
                    )
                }
                item {
                    OutletCommunity(
                        profile = profile,
                        friends = friends,
                        posts = communityPosts,
                        onReact = { p, t -> vm.togglePostReaction(p, t) },
                        onChangeVisibility = { vm.setShareVisibility(it) },
                        onViewAll = { onNavigate(Routes.COMMUNITY) }
                    )
                }
                item {
                    OutletMyYear(
                        activeYear = profile.activeYear,
                        goals = activeYearGoals,
                        pendingSuggestions = pendingAiGoals,
                        onSelectYear = { vm.setActiveYear(it) },
                        onViewAll = { onNavigate(Routes.MY_YEAR) }
                    )
                }
                item {
                    OutletTemplates(
                        templates = templates,
                        activeMode = profile.templateMode,
                        onApply = { vm.applyTemplate(it) },
                        onSaveCurrent = { showSaveTemplate = true },
                        onViewAll = { onNavigate(Routes.SETTINGS) }
                    )
                }
                item {
                    OutletJournalAnalytics(
                        xpHistory = xpHistory,
                        winText = winText,
                        leakText = leakText,
                        onWinChange = { winText = it },
                        onLeakChange = { leakText = it },
                        onSaveQuick = {
                            if (winText.isNotBlank() || leakText.isNotBlank()) {
                                vm.saveJournal(winText, leakText, "Focused", 4, "Quick log from Dashboard")
                                winText = ""
                                leakText = ""
                            }
                        },
                        onViewAll = { onNavigate(Routes.JOURNAL) }
                    )
                }
                // OUTLET 11: STRICTLY HIDDEN/UNMOUNTED WHEN gender != "Female"
                if (profile.gender == "Female") {
                    item {
                        OutletCycleTracker(
                            profile = profile,
                            dateIso = dateIso,
                            cycleLogs = cycleLogs,
                            onToggleAutoAdjust = { vm.setAutoAdjustCycle(it) },
                            onQuickLog = { flow ->
                                vm.saveCycleLog(dateIso, flow, 2, 3, "Calm", profile.commonSymptoms, "Quick log from Dashboard")
                            },
                            onViewAll = { onNavigate(Routes.CYCLE) }
                        )
                    }
                }
            }
        }
    }

    // Smart Reschedule Slot Picker Dialog
    rescheduleTarget?.let { target ->
        RescheduleDialog(
            block = target,
            slots = rescheduleSlots,
            onDismiss = { rescheduleTarget = null },
            onPick = { s, e ->
                vm.rescheduleBlock(target, s, e)
                rescheduleTarget = null
            }
        )
    }

    if (showSaveTemplate) {
        SaveTemplateDialog(
            onDismiss = { showSaveTemplate = false },
            onSave = { name, scope ->
                vm.saveCurrentAsTemplate(name, scope)
                showSaveTemplate = false
            }
        )
    }
}

@Composable
private fun DashboardHeroHeader(
    profile: UserProfileEntity,
    dateIso: String,
    rank: String,
    quote: String,
    onEditOnboarding: () -> Unit,
    onShare: () -> Unit,
    onToggleFriendView: () -> Unit,
    onModeSelected: (String) -> Unit,
    onOpenCommunity: () -> Unit
) {
    val accent = LocalRazaberryAccent.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = ObsidianCard,
        border = BorderStroke(1.2.dp, accent.primary.copy(alpha = accent.borderGlowAlpha))
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_dashboard_hero),
                contentDescription = "Razaberry command center banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(24.dp)),
                alpha = 0.42f
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(accent.primary.copy(alpha = accent.ambientGlowAlpha), Color.Transparent),
                            radius = 650f
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(ObsidianBg.copy(alpha = 0.9f), ObsidianBg.copy(alpha = 0.52f), Color.Transparent)
                        )
                    )
            )
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "RAZABERRY LIFEOS",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent.bright,
                            letterSpacing = 1.4.sp
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${DateUtils.greetingForNow()}, ${profile.name}",
                            style = MaterialTheme.typography.headlineLarge,
                            color = WarmTextPrimary
                        )
                        Text(
                            text = "${DateUtils.formatFullDisplay(dateIso)} · ${profile.collegeCourse}",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmTextSecondary
                        )
                    }
                    OutlinedButton(
                        onClick = onEditOnboarding,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, accent.primary.copy(alpha = accent.borderGlowAlpha)),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("edit_onboarding_btn")
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = accent.bright, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Setup", style = MaterialTheme.typography.labelLarge, color = accent.soft)
                    }
                }

                // Motivational quote
                Text(
                    text = "“$quote”",
                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                    color = accent.glowHighlight.copy(alpha = 0.85f)
                )

                // Live Gamification & Action Pills Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatPill("${profile.streakDays}d Streak", Icons.Rounded.LocalFireDepartment, accent.primary, onClick = onOpenCommunity)
                    StatPill("${profile.totalXp} XP", Icons.Rounded.Bolt, WarningAmber, onClick = onOpenCommunity)
                    StatPill(rank, Icons.Rounded.EmojiEvents, accent.soft, onClick = onOpenCommunity)
                    StatPill("Share", Icons.Rounded.Share, accent.bright, onClick = onShare)
                    StatPill(
                        label = if (profile.friendViewMode) "Friend View" else "My View",
                        icon = Icons.Rounded.People,
                        tint = if (profile.friendViewMode) FriendBlueSoft else WarmTextSecondary,
                        containerColor = if (profile.friendViewMode) FriendBlueBg else ObsidianCardHigh.copy(alpha = 0.8f),
                        onClick = onToggleFriendView
                    )
                }

                // 3-Mode Template Studio Switcher (AI / Premade / Custom)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianBg.copy(alpha = 0.65f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("AI", "Premade", "Custom").forEach { mode ->
                        val selected = profile.templateMode == mode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onModeSelected(mode) }
                                .testTag("template_mode_${mode.lowercase()}"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) accent.primary else Color.Transparent
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                Text(
                                    text = "$mode Mode",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) Color(0xFF1A0A00) else WarmTextSecondary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiMiniCard(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(accent))
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun OutletDailyRoutine(
    spotlightBlock: RoutineBlockEntity?,
    secondsTick: Int,
    routineBlocks: List<RoutineBlockEntity>,
    profile: UserProfileEntity,
    onToggleComplete: (RoutineBlockEntity) -> Unit,
    onSkip: (RoutineBlockEntity) -> Unit,
    onCompare: () -> Unit,
    onViewAll: () -> Unit
) {
    SectionOutletCard(
        outletTag = "daily_routine",
        title = "Daily Routine & Scheduler",
        subtitle = "Breaks: ${profile.studyBreakMins}m study · ${profile.recoveryBreakMins}m rec · ${profile.postCollegeUnwindMins}m unwind",
        icon = Icons.Rounded.Schedule,
        onViewAll = onViewAll
    ) {
        if (spotlightBlock != null) {
            val glowState = LocalRazaberryAccent.current
            val minsLeft = (spotlightBlock.endMin - DateUtils.currentMinutesOfDay()).coerceAtLeast(0)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = glowState.darkContainer.copy(alpha = 0.55f + (glowState.glowIntensity * 0.2f)),
                border = BorderStroke(1.dp, glowState.primary.copy(alpha = glowState.borderGlowAlpha))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("NOW / NEXT SPOTLIGHT", style = MaterialTheme.typography.labelSmall, color = glowState.soft)
                        Text(
                            text = if (minsLeft > 0) "${minsLeft}m:${String.format("%02d", (59 - secondsTick))}" else "Up Next",
                            style = MaterialTheme.typography.labelMedium,
                            color = glowState.bright
                        )
                    }
                    Text(spotlightBlock.title, style = MaterialTheme.typography.titleMedium, color = WarmTextPrimary)
                    Text(
                        "${DateUtils.formatMinutes12h(spotlightBlock.startMin)} – ${DateUtils.formatMinutes12h(spotlightBlock.endMin)} · +${spotlightBlock.xpValue} XP",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmTextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onToggleComplete(spotlightBlock) },
                            modifier = Modifier.weight(1f).testTag("spotlight_complete_btn")
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (spotlightBlock.isCompleted) "Done" else "Complete")
                        }
                        OutlinedButton(
                            onClick = { onSkip(spotlightBlock) },
                            modifier = Modifier.weight(1f).testTag("spotlight_skip_btn")
                        ) {
                            Icon(Icons.Rounded.FastForward, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Skip & Move")
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        // Compact ordered checklist preview
        routineBlocks.take(5).forEach { block ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onToggleComplete(block) }
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (block.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (block.isCompleted) "Completed" else "Incomplete",
                    tint = if (block.isCompleted) SuccessEmerald else categoryColor(block.category),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    DateUtils.formatMinutes12h(block.startMin),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(64.dp)
                )
                Text(
                    block.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        textDecoration = if (block.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (block.isSkipped) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        OutlinedButton(onClick = onCompare, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Compare Side-by-Side with Friend")
        }
    }
}

@Composable
private fun OutletTimeline(
    routineBlocks: List<RoutineBlockEntity>,
    studyItems: List<StudyItemEntity>,
    onViewAll: () -> Unit
) {
    val examCount = studyItems.count { it.itemType == "Exam" }
    SectionOutletCard(
        outletTag = "timeline",
        title = "Multi-Week Timeline",
        subtitle = "Routine, Study & Workout density · $examCount exams ahead",
        icon = Icons.Rounded.ViewTimeline,
        accentColor = OrangeBright,
        onViewAll = onViewAll
    ) {
        val rows = listOf("Routine" to OrangeVibrant, "Study" to OrangePeach, "Workout" to SuccessEmerald)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { (label, color) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(58.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { idx, _ ->
                            val filled = when (label) {
                                "Routine" -> true
                                "Study" -> idx in 0..5
                                else -> idx in listOf(0, 1, 3, 4, 5)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (filled) color.copy(alpha = if (idx == 4 && label == "Study") 1f else 0.72f) else MaterialTheme.colorScheme.surfaceContainerHighest)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OutletStudyHub(
    studyItems: List<StudyItemEntity>,
    onViewAll: () -> Unit
) {
    val nextExam = studyItems.filter { it.itemType == "Exam" }.minByOrNull { it.dateIso }
    val daysToExam = nextExam?.let { DateUtils.daysBetween(DateUtils.todayIso(), it.dateIso).coerceAtLeast(0) }
    SectionOutletCard(
        outletTag = "study",
        title = "Study & Timetable Hub",
        subtitle = "${studyItems.size} active classes & exams parsed",
        icon = Icons.Rounded.MenuBook,
        accentColor = OrangeDeep,
        onViewAll = onViewAll,
        viewAllLabel = "Upload"
    ) {
        if (nextExam != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ErrorDarkBg.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("NEXT EXAM COUNTDOWN", style = MaterialTheme.typography.labelSmall, color = ErrorCoral)
                        Text(nextExam.title, style = MaterialTheme.typography.titleSmall, color = WarmTextPrimary)
                        Text("${DateUtils.formatShortDisplay(nextExam.dateIso)} · ${nextExam.startTime}", style = MaterialTheme.typography.bodySmall, color = WarmTextSecondary)
                    }
                    Text("${daysToExam}d", style = MaterialTheme.typography.headlineMedium, color = ErrorCoral)
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        studyItems.take(3).forEach { item ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("${item.courseCode} · ${item.title}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(DateUtils.formatMonthDay(item.dateIso), style = MaterialTheme.typography.labelSmall, color = OrangePeach)
            }
        }
    }
}

@Composable
private fun OutletWorkout(
    profile: UserProfileEntity,
    todayWorkout: WorkoutDayEntity?,
    onLogWorkout: () -> Unit,
    onViewAll: () -> Unit
) {
    val menstrualSoft = profile.gender == "Female" && profile.autoAdjustByCycle && SeedData.isInMenstrualPhase(profile, DateUtils.todayIso())
    SectionOutletCard(
        outletTag = "workout",
        title = "Fitness Centre",
        subtitle = profile.workoutGeneratorMode,
        icon = Icons.Rounded.FitnessCenter,
        accentColor = OrangeBright,
        onViewAll = onViewAll
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        if (menstrualSoft) "Gentle Low-Impact Flow" else todayWorkout?.focus ?: "Evening Workout",
                        style = MaterialTheme.typography.titleSmall,
                        color = WarmTextPrimary
                    )
                    Text(
                        DateUtils.formatMinutes12h(DateUtils.parseTimeToMinutes(profile.workoutStartTime, 1020)),
                        style = MaterialTheme.typography.labelMedium,
                        color = OrangeBright
                    )
                }
                Text(
                    if (menstrualSoft) "Cycle-sync active: yoga/walk instead of heavy HIIT" else "Targets: ${todayWorkout?.muscleGroups ?: "Full Body"} · ${todayWorkout?.durationMin ?: 75} min",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (menstrualSoft) CycleRoseSoft else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onLogWorkout,
                    modifier = Modifier.fillMaxWidth().testTag("dashboard_log_workout_btn")
                ) {
                    Icon(if (todayWorkout?.isCompleted == true) Icons.Rounded.CheckCircle else Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (todayWorkout?.isCompleted == true) "Session Logged (+25 XP)" else "Start / Log Session (+25 XP)")
                }
            }
        }
    }
}

@Composable
private fun OutletHarada(
    centralGoal: String,
    habits: List<HaradaHabitEntity>,
    checks: List<HaradaCheckEntity>,
    todayIso: String,
    onCycleCheck: (Int, String) -> Unit,
    onViewAll: () -> Unit
) {
    val pillars = listOf("Environment", "Social Warmth", "Communication", "Character", "Study", "Fitness", "Sleep", "Mindset")
    SectionOutletCard(
        outletTag = "habits",
        title = "Harada Open Window 64",
        subtitle = centralGoal,
        icon = Icons.Rounded.GridView,
        accentColor = OrangePeach,
        onViewAll = onViewAll
    ) {
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            pillars.forEach { p ->
                Surface(shape = RoundedCornerShape(8.dp), color = OrangeSubtleSurface) {
                    Text(p, style = MaterialTheme.typography.labelSmall, color = OrangePeach, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        habits.take(4).forEach { h ->
            val st = checks.find { it.habitId == h.id && it.dateIso == todayIso }?.status ?: "NONE"
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(h.title, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("2m: ${h.fallback2Min}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                FilledTonalIconButton(
                    onClick = { onCycleCheck(h.id, todayIso) },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = when (st) {
                            "DONE" -> SuccessDarkBg
                            "PARTIAL" -> WarningDarkBg
                            "MISSED" -> ErrorDarkBg
                            else -> MaterialTheme.colorScheme.surfaceContainerHighest
                        }
                    )
                ) {
                    Text(
                        text = when (st) {
                            "DONE" -> "✓"
                            "PARTIAL" -> "△"
                            "MISSED" -> "×"
                            else -> "·"
                        },
                        color = when (st) {
                            "DONE" -> SuccessEmerald
                            "PARTIAL" -> WarningAmber
                            "MISSED" -> ErrorCoral
                            else -> WarmTextSecondary
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun OutletFriends(
    inviteCode: String,
    friends: List<FriendEntity>,
    onCopyCode: () -> Unit,
    onViewAll: () -> Unit
) {
    val accepted = friends.filter { it.status == "Accepted" }
    val pending = friends.count { it.status == "Pending" }
    SectionOutletCard(
        outletTag = "friends",
        title = "Friend Sync & Compare",
        subtitle = "${accepted.size} connected · $pending pending",
        icon = Icons.Rounded.People,
        accentColor = FriendBlue,
        onViewAll = onViewAll
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Code: $inviteCode", style = MaterialTheme.typography.labelMedium, color = FriendBlueSoft)
            TextButton(onClick = onCopyCode, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp), tint = FriendBlueSoft)
                Spacer(Modifier.width(4.dp))
                Text("Copy", color = FriendBlueSoft)
            }
        }
        accepted.take(2).forEach { f ->
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(SuccessEmerald))
                Spacer(Modifier.width(8.dp))
                Text(f.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text(f.currentActivity, style = MaterialTheme.typography.labelSmall, color = FriendBlueSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun OutletCommunity(
    profile: UserProfileEntity,
    friends: List<FriendEntity>,
    posts: List<CommunityPostEntity>,
    onReact: (CommunityPostEntity, String) -> Unit,
    onChangeVisibility: (String) -> Unit,
    onViewAll: () -> Unit
) {
    val leaderboard = remember(profile.totalXp, friends) {
        val entries = mutableListOf(Triple(profile.name + " (You)", profile.totalXp, profile.streakDays))
        friends.filter { it.status == "Accepted" }.forEach { entries.add(Triple(it.name, it.xp, it.streak)) }
        entries.sortedByDescending { it.second }.take(3)
    }
    SectionOutletCard(
        outletTag = "community",
        title = "Community & Leaderboard",
        subtitle = "Visibility: ${profile.shareVisibility}",
        icon = Icons.Rounded.Leaderboard,
        accentColor = OrangeVibrant,
        onViewAll = onViewAll
    ) {
        leaderboard.forEachIndexed { idx, (name, xp, streak) ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("#${idx + 1}  $name", style = MaterialTheme.typography.bodySmall, color = if (idx == 0) OrangePeach else MaterialTheme.colorScheme.onSurface)
                Text("$xp XP · ${streak}d", style = MaterialTheme.typography.labelSmall, color = OrangeBright)
            }
        }
        posts.firstOrNull()?.let { post ->
            Spacer(Modifier.height(8.dp))
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("${post.authorName} · ${post.activityTag}", style = MaterialTheme.typography.labelSmall, color = OrangeBright)
                    Text(post.content, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { onReact(post, "fire") }, modifier = Modifier.heightIn(min = 48.dp)) { Text("🔥 ${post.fireCount}") }
                        TextButton(onClick = { onReact(post, "clap") }, modifier = Modifier.heightIn(min = 48.dp)) { Text("👏 ${post.clapCount}") }
                        TextButton(onClick = { onReact(post, "flex") }, modifier = Modifier.heightIn(min = 48.dp)) { Text("💪 ${post.flexCount}") }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
            listOf("Public", "Friends", "Private").forEach { vis ->
                FilterChip(
                    selected = profile.shareVisibility == vis,
                    onClick = { onChangeVisibility(vis) },
                    label = { Text(vis) }
                )
            }
        }
    }
}

@Composable
private fun OutletMyYear(
    activeYear: Int,
    goals: List<ResolutionEntity>,
    pendingSuggestions: Int,
    onSelectYear: (Int) -> Unit,
    onViewAll: () -> Unit
) {
    SectionOutletCard(
        outletTag = "my_year",
        title = "My Year Resolutions",
        subtitle = "$pendingSuggestions AI suggestions waiting",
        icon = Icons.Rounded.Flag,
        accentColor = SuccessEmerald,
        onViewAll = onViewAll
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(2027, 2028, 2029, 2030).forEach { yr ->
                FilterChip(selected = activeYear == yr, onClick = { onSelectYear(yr) }, label = { Text("$yr") })
            }
        }
        Spacer(Modifier.height(8.dp))
        goals.take(3).forEach { g ->
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(g.title, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text("${g.progressPct}%", style = MaterialTheme.typography.labelSmall, color = OrangePeach)
                }
                Spacer(Modifier.height(4.dp))
                OrangeProgressBar(g.progressPct / 100f, heightDp = 6)
            }
        }
    }
}

@Composable
private fun OutletTemplates(
    templates: List<TemplatePresetEntity>,
    activeMode: String,
    onApply: (TemplatePresetEntity) -> Unit,
    onSaveCurrent: () -> Unit,
    onViewAll: () -> Unit
) {
    SectionOutletCard(
        outletTag = "templates",
        title = "Template Studio",
        subtitle = "Active mode: $activeMode · ${templates.size} saved presets",
        icon = Icons.Rounded.Layers,
        accentColor = OrangeBright,
        onViewAll = onViewAll
    ) {
        templates.take(2).forEach { t ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${t.name} (${t.mode})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text(t.summary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                TextButton(onClick = { onApply(t) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Apply")
                }
            }
        }
        OutlinedButton(onClick = onSaveCurrent, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Save Current as Template")
        }
    }
}

@Composable
private fun OutletJournalAnalytics(
    xpHistory: List<XpHistoryEntity>,
    winText: String,
    leakText: String,
    onWinChange: (String) -> Unit,
    onLeakChange: (String) -> Unit,
    onSaveQuick: () -> Unit,
    onViewAll: () -> Unit
) {
    SectionOutletCard(
        outletTag = "journal",
        title = "Journal & Analytics",
        subtitle = "7-day XP & nightly win/leak reflection",
        icon = Icons.Rounded.Analytics,
        accentColor = OrangeVibrant,
        onViewAll = onViewAll
    ) {
        XpAnalyticsChart(history = xpHistory, heightDp = 120)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = winText,
            onValueChange = onWinChange,
            label = { Text("1 Small Win today") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = leakText,
            onValueChange = onLeakChange,
            label = { Text("1 Tiny Leak to fix") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Button(onClick = onSaveQuick, modifier = Modifier.fillMaxWidth()) {
            Text("Save Reflection (+10 XP)")
        }
    }
}

@Composable
private fun OutletCycleTracker(
    profile: UserProfileEntity,
    dateIso: String,
    cycleLogs: List<CycleLogEntity>,
    onToggleAutoAdjust: (Boolean) -> Unit,
    onQuickLog: (String) -> Unit,
    onViewAll: () -> Unit
) {
    SectionOutletCard(
        outletTag = "cycle",
        title = "RAZABERRY HER",
        subtitle = "Optional & strictly private — never shared with friends",
        icon = Icons.Rounded.Favorite,
        accentColor = CycleRose,
        onViewAll = onViewAll
    ) {
        Text(
            "Your comfort takes priority over generic predictions. Open RAZABERRY HER for your private wellness calendar, daily check-in, and optional lighter schedule mode.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = onViewAll,
            colors = ButtonDefaults.buttonColors(containerColor = CycleRose, contentColor = ObsidianBg),
            modifier = Modifier.fillMaxWidth().testTag("open_razaberry_her_btn")
        ) {
            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Open RAZABERRY HER")
        }
    }
}

@Composable
fun RescheduleDialog(
    block: RoutineBlockEntity,
    slots: List<Pair<Int, Int>>,
    onDismiss: () -> Unit,
    onPick: (Int, Int) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Smart Reschedule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Move '${block.title}' to an open slot without shifting the rest of your day or breaking your streak:", style = MaterialTheme.typography.bodySmall)
                slots.forEach { (s, e) ->
                    OutlinedButton(
                        onClick = { onPick(s, e) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("${DateUtils.formatMinutes12h(s)} – ${DateUtils.formatMinutes12h(e)}")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Keep Skipped") }
        }
    )
}

@Composable
private fun SaveTemplateDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var scope by remember { mutableStateOf("Timetable") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save Current as Template") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Template Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Timetable", "Workout", "Harada").forEach { s ->
                        FilterChip(selected = scope == s, onClick = { scope = s }, label = { Text(s) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name.ifBlank { "My $scope Preset" }, scope) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
