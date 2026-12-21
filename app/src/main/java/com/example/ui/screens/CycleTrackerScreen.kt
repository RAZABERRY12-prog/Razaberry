package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.DateUtils
import com.example.data.her.*
import com.example.ui.RazaberryViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.components.SectionOutletCard
import com.example.ui.her.HerViewModel
import com.example.ui.theme.*
import com.google.firebase.auth.FirebaseUser

/**
 * RAZABERRY HER — Private Menstrual Cycle & Wellness Intelligence.
 * STRICT GENDER GATE: Only navigable and rendered when profile.gender == "Female".
 * Never assumes every female user menstruates; never shares any data with RAZABERRY CONNECT.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CycleTrackerScreen(
    vm: RazaberryViewModel,
    herVm: HerViewModel?,
    onSignedIn: (FirebaseUser) -> Unit,
    onNavigate: (String) -> Unit = {}
) {
    val profile by vm.profile.collectAsState()
    val dateIso by vm.selectedDateIso.collectAsState()
    val accent = LocalRazaberryAccent.current

    // Strict defensive gender gate
    if (profile.gender != "Female") {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(
                "RAZABERRY HER is only available when Female is selected in your personal settings.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
        return
    }

    if (herVm == null) {
        AuthScreen(onSignedIn = onSignedIn)
        return
    }

    val genderPref by herVm.genderPref.collectAsState()
    val mProfile by herVm.menstrualProfile.collectAsState()
    val cycleRecords by herVm.cycleRecords.collectAsState()
    val periodLogs by herVm.periodLogs.collectAsState()
    val wellnessLogs by herVm.wellnessLogs.collectAsState()
    val prediction by herVm.prediction.collectAsState()
    val prefs by herVm.preferences.collectAsState()
    val insights by herVm.insights.collectAsState()
    val msg by herVm.message.collectAsState()
    val err by herVm.error.collectAsState()

    var activeTab by remember { mutableStateOf("Overview") } // "Overview" | "Calendar" | "Check-in" | "Schedule" | "History"
    var showLighterConfirm by remember { mutableStateOf(false) }
    var showAiConfirm by remember { mutableStateOf(false) }
    var showWipeConfirm by remember { mutableStateOf(false) }
    var showAddRecord by remember { mutableStateOf(false) }
    var editingRecord by remember { mutableStateOf<MenstrualCycleRecordDoc?>(null) }

    LaunchedEffect(msg) {
        msg?.let {
            vm.showToast(it)
            herVm.clearMessage()
        }
    }

    // Opt-in gate (never assume every female user menstruates or wants tracking)
    if (!genderPref.herEnabled) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = CycleRoseBg,
                    border = BorderStroke(1.dp, CycleRose.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("RAZABERRY HER", style = MaterialTheme.typography.headlineMedium, color = CycleRoseSoft, fontWeight = FontWeight.Bold)
                        Text(
                            "Optional, Private Wellness Companion",
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmTextPrimary
                        )
                        Text(
                            "Productivity should adapt to the person, not the other way around. Rest is a valid part of personal development.\n\nThis module is strictly optional — we never assume anyone's menstrual health. All records stay private, owner-only, and completely separate from friend-sharing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CycleRoseSoft.copy(alpha = 0.9f)
                        )
                        Button(
                            onClick = { herVm.setHerEnabled(true) },
                            colors = ButtonDefaults.buttonColors(containerColor = CycleRose, contentColor = ObsidianBg),
                            modifier = Modifier.fillMaxWidth().testTag("enable_her_module_btn")
                        ) {
                            Text("Enable RAZABERRY HER", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        return
    }

    // Separate skippable Menstrual Health Onboarding
    if (!mProfile.onboardingCompleted) {
        HerOnboardingView(
            initialAge = profile.age,
            onSkipOrSave = { doc, wp -> herVm.saveOnboarding(doc, wp) },
            onDisable = { herVm.setHerEnabled(false) }
        )
        return
    }

    val today = DateUtils.todayIso()
    val todayWellness = wellnessLogs.firstOrNull { it.dateIso == today }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("RAZABERRY HER", style = MaterialTheme.typography.headlineLarge, color = CycleRoseSoft)
                Text("Private wellness & cycle-aware planning · Never shared", style = MaterialTheme.typography.bodySmall, color = WarmTextSecondary)
                if (err != null) {
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.errorContainer) {
                        Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(err!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.weight(1f))
                            IconButton(onClick = { herVm.clearError() }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Dismiss")
                            }
                        }
                    }
                }
            }
        }

        // Module tabs
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Overview", "Calendar", "Check-in", "Schedule", "History").forEach { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text(tab) },
                        modifier = Modifier.testTag("her_tab_${tab.lowercase()}")
                    )
                }
            }
        }

        when (activeTab) {
            "Overview" -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = CycleRoseBg,
                        border = BorderStroke(1.dp, CycleRose.copy(alpha = 0.55f))
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("ESTIMATED NEXT WINDOW", style = MaterialTheme.typography.labelSmall, color = CycleRose)
                                    Text(
                                        prediction?.estimatedStartIso?.let { DateUtils.formatFullDisplay(it) } ?: "Log a start date to estimate",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = WarmTextPrimary
                                    )
                                }
                                Surface(shape = RoundedCornerShape(10.dp), color = CycleRose.copy(alpha = 0.2f)) {
                                    Text(
                                        when (prediction?.confidence) {
                                            "MODERATE" -> "Estimate"
                                            "LOW" -> "Low Conf."
                                            else -> "Add Data"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CycleRoseSoft,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            Text(
                                prediction?.note ?: "Calendar estimates are not guaranteed dates — especially when cycles are irregular or still being recorded.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CycleRoseSoft.copy(alpha = 0.9f)
                            )
                            Text(
                                "Today's check-in: ${if (todayWellness != null) "Energy ${todayWellness.energyLevel}/5 · Discomfort ${todayWellness.discomfortLevel}/5 · ${todayWellness.mood}" else "Not logged yet"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent.soft
                            )
                        }
                    }
                }

                // Educational 4-phase guide
                item {
                    SectionOutletCard(
                        outletTag = "her_phase_guide",
                        title = "Cycle Phases (Educational Guide)",
                        subtitle = "Cycle lengths, symptoms & experiences vary widely",
                        icon = Icons.Rounded.MenuBook,
                        accentColor = CycleRose,
                        collapsible = false
                    ) {
                        PhaseInfoRow("Menstrual Phase", "Days 1–5 (est.)", "Shedding phase. Comfort, rest, hydration, and flexible pacing often feel helpful.")
                        PhaseInfoRow("Follicular Phase", "Post-period (est.)", "Often associated with steady or rising energy — though individual experiences differ.")
                        PhaseInfoRow("Ovulation Window", "Mid-cycle (est.)", "Timing varies naturally from cycle to cycle; calendar windows are estimates only.")
                        PhaseInfoRow("Luteal Phase", "Pre-period (est.)", "Energy and comfort may shift. Optional prep reminders can reduce workload stress.")
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Your reported comfort always overrides generic cycle phase assumptions.",
                            style = MaterialTheme.typography.labelSmall,
                            color = CycleRoseSoft
                        )
                    }
                }
            }

            "Calendar" -> {
                item {
                    SectionOutletCard(
                        outletTag = "her_calendar",
                        title = "Private Period Calendar",
                        subtitle = "Solid rose = Recorded · Dashed outline = Estimated prediction",
                        icon = Icons.Rounded.CalendarMonth,
                        accentColor = CycleRose,
                        collapsible = false
                    ) {
                        val days = (0..27).map { DateUtils.addDaysIso(today, it - 14) }
                        val recordedSet = cycleRecords.flatMap { rec ->
                            val end = rec.endDateIso.ifBlank { DateUtils.addDaysIso(rec.startDateIso, (mProfile.avgPeriodDuration - 1).coerceAtLeast(0)) }
                            val len = DateUtils.daysBetween(rec.startDateIso, end).coerceIn(0, 14)
                            (0..len).map { DateUtils.addDaysIso(rec.startDateIso, it) }
                        }.toSet()
                        val estStart = prediction?.estimatedStartIso ?: ""
                        val estDur = prediction?.estimatedDurationDays ?: mProfile.avgPeriodDuration
                        val estSet = if (estStart.length == 10) (0 until estDur).map { DateUtils.addDaysIso(estStart, it) }.toSet() else emptySet()

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            days.chunked(7).forEach { week ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    week.forEach { d ->
                                        val isRec = d in recordedSet
                                        val isEst = d in estSet && !isRec
                                        val isTod = d == today
                                        Surface(
                                            modifier = Modifier.weight(1f).height(44.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            color = when {
                                                isRec -> CycleRose
                                                isEst -> CycleRoseBg
                                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                            },
                                            border = BorderStroke(
                                                if (isTod) 2.dp else 1.dp,
                                                when {
                                                    isTod -> accent.primary
                                                    isEst -> CycleRose.copy(alpha = 0.7f)
                                                    else -> MaterialTheme.colorScheme.outlineVariant
                                                }
                                            )
                                        ) {
                                            Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                                Text(
                                                    DateUtils.dayNumber(d).toString(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (isTod || isRec) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isRec) ObsidianBg else if (isEst) CycleRoseSoft else WarmTextPrimary
                                                )
                                                Text(if (isRec) "Log" else if (isEst) "Est" else "", style = MaterialTheme.typography.labelSmall, color = if (isRec) ObsidianBg else CycleRose)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { showAddRecord = true },
                            colors = ButtonDefaults.buttonColors(containerColor = CycleRose, contentColor = ObsidianBg),
                            modifier = Modifier.fillMaxWidth().testTag("her_add_period_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Record Period Start / End")
                        }
                    }
                }
            }

            "Check-in" -> {
                item {
                    HerDailyCheckInCard(
                        dateIso = today,
                        existing = todayWellness,
                        onSaveLog = { herVm.saveWellnessLog(it) },
                        onSaveFlow = { flow, n -> herVm.savePeriodLog(today, flow, n) }
                    )
                }
            }

            "Schedule" -> {
                item {
                    SectionOutletCard(
                        outletTag = "her_schedule_integration",
                        title = "Cycle-Aware Daily Adjustments",
                        subtitle = "Never auto-reduces productivity or postpones exams without your confirmation",
                        icon = Icons.Rounded.AutoAwesome,
                        accentColor = accent.primary,
                        collapsible = false
                    ) {
                        Text(
                            "How would you like today (${DateUtils.formatShortDisplay(dateIso)}) paced?",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ScheduleChoiceButton("Keep my normal schedule", "Maintain full study, goals & training plan", prefs.scheduleMode == "NORMAL") {
                                herVm.savePreferences(prefs.copy(scheduleMode = "NORMAL"))
                            }
                            ScheduleChoiceButton("Suggest a lighter schedule", "Adds gentle recovery breaks & lighter focus pacing (uses neutral titles)", prefs.scheduleMode == "LIGHTER") {
                                showLighterConfirm = true
                            }
                            ScheduleChoiceButton("Let AI optimise my day", "Re-balance flexible blocks via Gemini while preserving exams & deadlines", prefs.scheduleMode == "AI_OPTIMIZED") {
                                showAiConfirm = true
                            }
                            ScheduleChoiceButton("Customise my own schedule", "Open your full A-to-Z Daily Routine to adjust manually", prefs.scheduleMode == "CUSTOM") {
                                herVm.savePreferences(prefs.copy(scheduleMode = "CUSTOM"))
                                onNavigate(Routes.ROUTINE)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(10.dp))
                        Text("Workout Comfort Option", style = MaterialTheme.typography.titleSmall)
                        Text("Never exercise through pain. Choose what feels right today:", style = MaterialTheme.typography.bodySmall, color = WarmTextSecondary)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Normal workout", "Light workout", "Mobility & stretching", "Recovery day", "Rest day").forEach { opt ->
                                FilterChip(
                                    selected = (todayWellness?.exerciseComfort ?: "Normal workout").startsWith(opt.split(" ").first(), true),
                                    onClick = {
                                        val base = todayWellness ?: DailyWellnessLogDoc(ownerUid = herVm.myUid, dateIso = today)
                                        herVm.saveWellnessLog(base.copy(exerciseComfort = opt.take(30)))
                                        vm.showToast("Workout preference set to: $opt")
                                    },
                                    label = { Text(opt) }
                                )
                            }
                        }
                        TextButton(onClick = { onNavigate(Routes.WORKOUT) }) {
                            Text("Open Fitness Centre →", color = accent.bright)
                        }
                    }
                }
            }

            "History" -> {
                item {
                    SectionOutletCard(
                        outletTag = "her_insights",
                        title = "Private Cycle Insights",
                        subtitle = insights.confidenceLabel,
                        icon = Icons.Rounded.Insights,
                        accentColor = CycleRose,
                        collapsible = false
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            InsightStat("Records", "${insights.recordCount}", Modifier.weight(1f))
                            InsightStat("Avg Cycle", insights.avgCycleLength?.let { "${it}d" } ?: "—", Modifier.weight(1f))
                            InsightStat("Avg Period", insights.avgPeriodDuration?.let { "${it}d" } ?: "—", Modifier.weight(1f))
                            InsightStat("Variability", insights.variabilityDays?.let { "±${it}d" } ?: "—", Modifier.weight(1f))
                        }
                        if (insights.topSymptoms.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Text("Commonly logged: ${insights.topSymptoms.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = CycleRoseSoft)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(insights.disclaimer, style = MaterialTheme.typography.labelSmall, color = WarmTextMuted)
                    }
                }

                // Discreet Notification & Privacy Controls
                item {
                    var draftPrefs by remember(prefs) { mutableStateOf(prefs) }
                    SectionOutletCard(
                        outletTag = "her_privacy_controls",
                        title = "Reminders & Privacy",
                        subtitle = "Discreet by default · Never shared with friends or Connect",
                        icon = Icons.Rounded.Lock,
                        accentColor = CycleRose,
                        collapsible = true
                    ) {
                        HerSwitch("Enable HER reminders", draftPrefs.notificationsEnabled) { draftPrefs = draftPrefs.copy(notificationsEnabled = it) }
                        HerSwitch("Discreet lock-screen text", draftPrefs.discreetNotifications) { draftPrefs = draftPrefs.copy(discreetNotifications = it) }
                        if (draftPrefs.notificationsEnabled) {
                            HerSwitch("Estimated upcoming period", draftPrefs.notifyUpcoming) { draftPrefs = draftPrefs.copy(notifyUpcoming = it) }
                            HerSwitch("Preparation reminders", draftPrefs.notifyPrep) { draftPrefs = draftPrefs.copy(notifyPrep = it) }
                            HerSwitch("Period logging nudge", draftPrefs.notifyLogging) { draftPrefs = draftPrefs.copy(notifyLogging = it) }
                            HerSwitch("Daily wellness check-in", draftPrefs.notifyWellnessCheckIn) { draftPrefs = draftPrefs.copy(notifyWellnessCheckIn = it) }
                            HerSwitch("Optional medication reminder", draftPrefs.notifyMedication) { draftPrefs = draftPrefs.copy(notifyMedication = it) }
                        }
                        Button(
                            onClick = { herVm.savePreferences(draftPrefs) },
                            colors = ButtonDefaults.buttonColors(containerColor = CycleRose, contentColor = ObsidianBg),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Save Preferences") }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = { herVm.setHerEnabled(false) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Disable RAZABERRY HER Module")
                        }
                        TextButton(onClick = { showWipeConfirm = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("Delete All Private HER Records", color = ErrorCoral)
                        }
                    }
                }

                items(cycleRecords, key = { it.id }) { rec ->
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${DateUtils.formatShortDisplay(rec.startDateIso)} → ${if (rec.endDateIso.isNotBlank()) DateUtils.formatShortDisplay(rec.endDateIso) else "Ongoing"}", style = MaterialTheme.typography.titleSmall, color = CycleRoseSoft)
                                Text("Recorded duration: ${if (rec.periodDurationDays > 0) "${rec.periodDurationDays} days" else "Open"}", style = MaterialTheme.typography.labelSmall, color = WarmTextMuted)
                            }
                            IconButton(onClick = { editingRecord = rec }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit record", tint = CycleRoseSoft)
                            }
                            IconButton(onClick = { herVm.deleteCycleRecord(rec.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete record", tint = ErrorCoral)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddRecord || editingRecord != null) {
        var sIso by remember(editingRecord) { mutableStateOf(editingRecord?.startDateIso ?: today) }
        var eIso by remember(editingRecord) { mutableStateOf(editingRecord?.endDateIso ?: "") }
        AlertDialog(
            onDismissRequest = {
                showAddRecord = false
                editingRecord = null
            },
            title = { Text(if (editingRecord != null) "Edit Period Dates" else "Record Period Dates") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sIso, onValueChange = { sIso = it }, label = { Text("Start Date (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(value = eIso, onValueChange = { eIso = it }, label = { Text("End Date (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (sIso.trim().length == 10) {
                        herVm.saveCycleRecord(sIso.trim(), eIso.trim(), existingId = editingRecord?.id ?: "")
                    }
                    showAddRecord = false
                    editingRecord = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddRecord = false
                    editingRecord = null
                }) { Text("Cancel") }
            }
        )
    }

    if (showLighterConfirm) {
        AlertDialog(
            onDismissRequest = { showLighterConfirm = false },
            title = { Text("Apply Lighter Schedule?") },
            text = { Text("This adds a 25-minute neutral Recovery Break to your routine for ${DateUtils.formatShortDisplay(dateIso)} without moving exams or revealing any health details to friends.") },
            confirmButton = {
                Button(onClick = {
                    herVm.savePreferences(prefs.copy(scheduleMode = "LIGHTER"))
                    vm.addCustomRoutineBlock("Recovery Break & Hydration", 960, 985, "Break")
                    showLighterConfirm = false
                }) { Text("Confirm") }
            },
            dismissButton = { TextButton(onClick = { showLighterConfirm = false }) { Text("Keep Normal") } }
        )
    }

    if (showAiConfirm) {
        AlertDialog(
            onDismissRequest = { showAiConfirm = false },
            title = { Text("Optimise Day with Gemini?") },
            text = { Text("Gemini will propose a balanced A-to-Z plan for ${DateUtils.formatShortDisplay(dateIso)} while preserving your classes, exams, and sleep window. No health labels are ever exposed to shared friend views.") },
            confirmButton = {
                Button(onClick = {
                    herVm.savePreferences(prefs.copy(scheduleMode = "AI_OPTIMIZED"))
                    vm.generateAiFullDayBlueprint(dateIso)
                    showAiConfirm = false
                    onNavigate(Routes.ROUTINE)
                }) { Text("Optimise My Day") }
            },
            dismissButton = { TextButton(onClick = { showAiConfirm = false }) { Text("Cancel") } }
        )
    }

    if (showWipeConfirm) {
        AlertDialog(
            onDismissRequest = { showWipeConfirm = false },
            title = { Text("Delete All HER Records?") },
            text = { Text("This permanently deletes your menstrual profiles, cycle records, flow logs, daily wellness logs, and predictions.") },
            confirmButton = {
                Button(
                    onClick = {
                        herVm.wipeAllHerRecords()
                        showWipeConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorCoral)
                ) { Text("Delete Everything") }
            },
            dismissButton = { TextButton(onClick = { showWipeConfirm = false }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HerOnboardingView(
    initialAge: Int,
    onSkipOrSave: (MenstrualProfileDoc, WellnessPreferencesDoc) -> Unit,
    onDisable: () -> Unit
) {
    var age by remember { mutableStateOf(if (initialAge > 0) initialAge.toString() else "") }
    var menstruates by remember { mutableStateOf(true) }
    var lastStart by remember { mutableStateOf("") }
    var cycleLen by remember { mutableStateOf("28") }
    var periodDur by remember { mutableStateOf("5") }
    var regularity by remember { mutableStateOf("Unsure") }
    var symptoms by remember { mutableStateOf("") }
    var allowNotifs by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("RAZABERRY HER Setup", style = MaterialTheme.typography.headlineMedium, color = CycleRoseSoft)
            Text("Every question is optional — skip anything you prefer not to answer.", style = MaterialTheme.typography.bodySmall, color = WarmTextSecondary)
        }
        item {
            OutlinedTextField(value = age, onValueChange = { age = it.filter(Char::isDigit) }, label = { Text("Age (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            HerSwitch("I currently experience menstrual periods", menstruates) { menstruates = it }
            if (menstruates) {
                OutlinedTextField(value = lastStart, onValueChange = { lastStart = it }, label = { Text("Most recent period start (YYYY-MM-DD, optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = cycleLen, onValueChange = { cycleLen = it.filter(Char::isDigit) }, label = { Text("Cycle days") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = periodDur, onValueChange = { periodDur = it.filter(Char::isDigit) }, label = { Text("Period days") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Text("Regularity", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Regular", "Irregular", "Unsure", "Skipped").forEach { r ->
                        FilterChip(selected = regularity == r, onClick = { regularity = r }, label = { Text(r) })
                    }
                }
                OutlinedTextField(value = symptoms, onValueChange = { symptoms = it }, label = { Text("Common symptoms (optional)") }, modifier = Modifier.fillMaxWidth())
            }
            HerSwitch("Enable discreet wellness reminders", allowNotifs) { allowNotifs = it }
        }
        item {
            Button(
                onClick = {
                    onSkipOrSave(
                        MenstrualProfileDoc(
                            age = age.toIntOrNull() ?: 0,
                            currentlyMenstruates = menstruates,
                            lastPeriodStartIso = lastStart.trim(),
                            avgCycleLength = cycleLen.toIntOrNull()?.coerceIn(18, 60) ?: 28,
                            avgPeriodDuration = periodDur.toIntOrNull()?.coerceIn(1, 14) ?: 5,
                            regularity = regularity,
                            commonSymptoms = symptoms.trim(),
                            onboardingCompleted = true
                        ),
                        WellnessPreferencesDoc(notificationsEnabled = allowNotifs, discreetNotifications = true)
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = CycleRose, contentColor = ObsidianBg),
                modifier = Modifier.fillMaxWidth().testTag("her_save_onboarding_btn")
            ) { Text("Save & Enter RAZABERRY HER") }
            TextButton(onClick = onDisable, modifier = Modifier.fillMaxWidth()) { Text("Not now — keep disabled") }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HerDailyCheckInCard(
    dateIso: String,
    existing: DailyWellnessLogDoc?,
    onSaveLog: (DailyWellnessLogDoc) -> Unit,
    onSaveFlow: (String, String) -> Unit
) {
    var flow by remember { mutableStateOf("None") }
    var energy by remember(existing) { mutableIntStateOf(existing?.energyLevel ?: 3) }
    var sleep by remember(existing) { mutableIntStateOf(existing?.sleepQuality ?: 3) }
    var discomfort by remember(existing) { mutableIntStateOf(existing?.discomfortLevel ?: 1) }
    var stress by remember(existing) { mutableIntStateOf(existing?.stressLevel ?: 2) }
    var mood by remember(existing) { mutableStateOf(existing?.mood ?: "Calm") }
    var selectedSymptoms by remember(existing) {
        mutableStateOf(existing?.symptoms?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }?.toSet() ?: emptySet())
    }
    var notes by remember(existing) { mutableStateOf(existing?.notes ?: "") }

    SectionOutletCard(
        outletTag = "her_daily_checkin",
        title = "Daily Wellness Check-In",
        subtitle = "${DateUtils.formatShortDisplay(dateIso)} · Completely optional, no diagnosis",
        icon = Icons.Rounded.Favorite,
        accentColor = CycleRose,
        collapsible = false
    ) {
        Text("Flow (optional)", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("None", "Light", "Medium", "Heavy").forEach { f ->
                FilterChip(selected = flow == f, onClick = { flow = f }, label = { Text(f) })
            }
        }
        Text("Energy: $energy / 5", style = MaterialTheme.typography.labelLarge)
        Slider(value = energy.toFloat(), onValueChange = { energy = it.toInt() }, valueRange = 0f..5f, steps = 4)
        Text("Sleep Quality: $sleep / 5", style = MaterialTheme.typography.labelLarge)
        Slider(value = sleep.toFloat(), onValueChange = { sleep = it.toInt() }, valueRange = 0f..5f, steps = 4)
        Text("Cramps / Discomfort: $discomfort / 5", style = MaterialTheme.typography.labelLarge)
        Slider(value = discomfort.toFloat(), onValueChange = { discomfort = it.toInt() }, valueRange = 0f..5f, steps = 4)
        Text("Stress: $stress / 5", style = MaterialTheme.typography.labelLarge)
        Slider(value = stress.toFloat(), onValueChange = { stress = it.toInt() }, valueRange = 0f..5f, steps = 4)
        Text("Mood", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Calm", "Focused", "Tired", "Irritable", "Low", "Energized").forEach { m ->
                FilterChip(selected = mood == m, onClick = { mood = m }, label = { Text(m) })
            }
        }
        Text("Symptoms (optional)", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Cramps", "Fatigue", "Bloating", "Headache", "Back ache", "Brain fog").forEach { s ->
                FilterChip(
                    selected = s in selectedSymptoms,
                    onClick = { selectedSymptoms = if (s in selectedSymptoms) selectedSymptoms - s else selectedSymptoms + s },
                    label = { Text(s) }
                )
            }
        }
        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Private wellness notes") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = {
                onSaveLog(
                    DailyWellnessLogDoc(
                        dateIso = dateIso,
                        energyLevel = energy,
                        mood = mood,
                        sleepQuality = sleep,
                        discomfortLevel = discomfort,
                        stressLevel = stress,
                        exerciseComfort = existing?.exerciseComfort ?: "Normal",
                        symptoms = selectedSymptoms.joinToString(", "),
                        notes = notes.trim()
                    )
                )
                if (flow != "None") onSaveFlow(flow, notes.trim())
            },
            colors = ButtonDefaults.buttonColors(containerColor = CycleRose, contentColor = ObsidianBg),
            modifier = Modifier.fillMaxWidth().testTag("her_save_checkin_btn")
        ) { Text("Save Check-In Privately") }
    }
}

@Composable
private fun PhaseInfoRow(title: String, tag: String, desc: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = CycleRoseSoft)
            Text(tag, style = MaterialTheme.typography.labelSmall, color = WarmTextMuted)
        }
        Text(desc, style = MaterialTheme.typography.bodySmall, color = WarmTextSecondary)
    }
}

@Composable
private fun ScheduleChoiceButton(title: String, desc: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) CycleRoseBg else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, if (selected) CycleRose else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = if (selected) CycleRoseSoft else WarmTextPrimary)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = WarmTextSecondary)
        }
    }
}

@Composable
private fun InsightStat(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = CycleRoseSoft, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = WarmTextMuted)
        }
    }
}

@Composable
private fun HerSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
