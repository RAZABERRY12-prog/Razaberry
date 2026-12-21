package com.example.ui.screens

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.core.DateUtils
import com.example.data.local.RoutineBlockEntity
import com.example.data.local.SeedData
import com.example.ui.RazaberryViewModel
import com.example.ui.components.SectionOutletCard
import com.example.ui.components.categoryColor
import com.example.ui.components.categoryIcon
import com.example.ui.theme.*
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyRoutineScreen(
    vm: RazaberryViewModel,
    onNavigate: (String) -> Unit
) {
    val profile by vm.profile.collectAsState()
    val dateIso by vm.selectedDateIso.collectAsState()
    val blocks by vm.selectedDayBlocks.collectAsState()
    val isAnalyzing by vm.isAnalyzingTimetable.collectAsState()
    val aiError by vm.aiErrorMessage.collectAsState()
    val lastAiSummary by vm.lastAiSummary.collectAsState()
    val accent = LocalRazaberryAccent.current
    val context = LocalContext.current

    var rescheduleTarget by remember { mutableStateOf<RoutineBlockEntity?>(null) }
    var rescheduleSlots by remember { mutableStateOf<List<Pair<Int, Int>>>(emptyList()) }
    var showAddBlock by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showPasteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(rescheduleTarget) {
        rescheduleTarget?.let { rescheduleSlots = vm.getRescheduleSlots(it) }
    }

    fun queryDisplayName(uri: android.net.Uri): String {
        return runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (c.moveToFirst() && idx >= 0) c.getString(idx) else null
            }
        }.getOrNull() ?: "uploaded_timetable"
    }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            vm.analyzeAndImportTimetableUri(uri, queryDisplayName(uri), dateIso)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            vm.analyzeAndImportTimetableUri(uri, queryDisplayName(uri).ifBlank { "timetable_photo.jpg" }, dateIso)
        }
    }

    val menstrualSoft = profile.gender == "Female" && profile.autoAdjustByCycle && SeedData.isInMenstrualPhase(profile, dateIso)
    val weekDates = remember {
        val t = DateUtils.todayIso()
        (-1..6).map { DateUtils.addDaysIso(t, it) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("A-to-Z Day Blueprint", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "${DateUtils.formatFullDisplay(dateIso)} · Wake ${profile.wakeUpTime} → Sleep ${profile.bedtime}",
                        style = MaterialTheme.typography.bodySmall,
                        color = accent.soft
                    )
                }
                Row {
                    IconButton(onClick = { vm.openShareModal() }, modifier = Modifier.testTag("routine_share_btn")) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share schedule", tint = accent.bright)
                    }
                    IconButton(onClick = { vm.regenerateTodayRoutine() }, modifier = Modifier.testTag("routine_rebuild_btn")) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Recalculate schedule", tint = accent.bright)
                    }
                }
            }
        }

        // Exact Date Strip + Calendar Picker
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.testTag("routine_calendar_picker_btn")
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = "Pick any exact date", tint = accent.bright)
                }
                weekDates.forEach { d ->
                    val selected = d == dateIso
                    Surface(
                        modifier = Modifier
                            .width(60.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { vm.selectDate(d) }
                            .testTag("date_pill_$d"),
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) accent.primary else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, if (selected) accent.bright else MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                DateUtils.dayOfWeekShort(d),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) Color(0xFF1A0904) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "${DateUtils.dayNumber(d)}",
                                style = MaterialTheme.typography.titleLarge,
                                color = if (selected) Color(0xFF1A0904) else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Inline Timetable / Exam Upload + Gemini AI A-to-Z Prioritizer
        item {
            SectionOutletCard(
                outletTag = "routine_ai_upload",
                title = "Upload Timetable & Prioritize My Day",
                subtitle = "Gemini builds your exact ${DateUtils.formatShortDisplay(dateIso)} A-to-Z schedule",
                icon = Icons.Rounded.AutoAwesome,
                accentColor = accent.primary,
                collapsible = true
            ) {
                Text(
                    "Attach your class timetable, exam sheet, or photo reference — Gemini extracts priorities and builds a complete conflict-free wake-to-sleep timetable around your ${profile.workoutStartTime} workout.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { docPicker.launch(arrayOf("*/*")) },
                        enabled = !isAnalyzing,
                        modifier = Modifier.weight(1f).testTag("routine_upload_file_btn")
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("File")
                    }
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        enabled = !isAnalyzing,
                        modifier = Modifier.weight(1f).testTag("routine_upload_photo_btn")
                    ) {
                        Icon(Icons.Rounded.Photo, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Photo")
                    }
                    OutlinedButton(
                        onClick = { showPasteDialog = true },
                        enabled = !isAnalyzing,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Paste")
                    }
                }
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = { vm.generateAiFullDayBlueprint(dateIso) },
                    enabled = !isAnalyzing,
                    modifier = Modifier.fillMaxWidth().testTag("routine_generate_atoz_btn")
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isAnalyzing) "Gemini is prioritizing your day..." else "AI Build Full A-to-Z Day Plan")
                }

                if (isAnalyzing) {
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                if (aiError != null) {
                    Spacer(Modifier.height(8.dp))
                    Surface(shape = RoundedCornerShape(12.dp), color = ErrorDarkBg, border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.5f))) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = ErrorCoral, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(aiError!!, style = MaterialTheme.typography.bodySmall, color = WarmTextPrimary, modifier = Modifier.weight(1f))
                            IconButton(onClick = { vm.clearAiError() }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Dismiss error", tint = WarmTextSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                if (lastAiSummary != null && !isAnalyzing) {
                    Spacer(Modifier.height(8.dp))
                    Surface(shape = RoundedCornerShape(12.dp), color = SuccessDarkBg.copy(alpha = 0.7f)) {
                        Text(lastAiSummary!!, style = MaterialTheme.typography.bodySmall, color = SuccessEmerald, modifier = Modifier.padding(10.dp))
                    }
                }
            }
        }

        if (menstrualSoft) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CycleRoseBg,
                    border = BorderStroke(1.dp, CycleRose.copy(alpha = 0.5f))
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Favorite, contentDescription = null, tint = CycleRose, modifier = Modifier.size(18.dp))
                        Text(
                            "Cycle-Sync Softened Day: shorter 30m study blocks, extra recovery buffers, and gentle low-impact workout.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CycleRoseSoft
                        )
                    }
                }
            }
        }

        // Actions Row: Compare + Timeline + Add
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onNavigate(Routes.FRIENDS) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Compare")
                }
                OutlinedButton(onClick = { onNavigate(Routes.TIMELINE) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.ViewTimeline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Timeline")
                }
                Button(onClick = { showAddBlock = true }, modifier = Modifier.weight(1f).testTag("add_routine_block_btn")) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }

        item {
            Text(
                "Wake-to-Sleep Detailed Timetable (${blocks.size} blocks)",
                style = MaterialTheme.typography.titleMedium
            )
        }

        // Ordered A-to-Z checklist of day blocks
        items(blocks, key = { it.id }) { block ->
            val blockAccent = categoryColor(block.category)
            val durationMin = (block.endMin - block.startMin).coerceAtLeast(5)
            val priorityBadge = when {
                block.category == "Exam" -> "CRITICAL"
                block.isProtected || block.category in listOf("Study", "Tech", "Workout") -> "HIGH"
                block.category in listOf("Meal", "Sleep", "Reflection") -> "ANCHOR"
                else -> "FLOW"
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = when {
                    block.isCompleted -> SuccessDarkBg.copy(alpha = 0.45f)
                    block.isSkipped -> MaterialTheme.colorScheme.surfaceContainerLow
                    else -> MaterialTheme.colorScheme.surfaceContainer
                },
                border = BorderStroke(
                    1.dp,
                    if (block.isFromUpload) accent.primary.copy(alpha = 0.8f) else blockAccent.copy(alpha = 0.35f)
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(blockAccent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(categoryIcon(block.category), contentDescription = block.category, tint = blockAccent, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    "${DateUtils.formatMinutes12h(block.startMin)} – ${DateUtils.formatMinutes12h(block.endMin)} (${DateUtils.formatDuration(durationMin)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = blockAccent
                                )
                                if (block.isProtected) {
                                    Icon(Icons.Rounded.Lock, contentDescription = "Protected anchor", tint = WarmTextMuted, modifier = Modifier.size(12.dp))
                                }
                            }
                            Text(
                                block.title,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    textDecoration = if (block.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = if (block.isSkipped) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 2.dp)) {
                                Surface(shape = RoundedCornerShape(6.dp), color = blockAccent.copy(alpha = 0.14f)) {
                                    Text(priorityBadge, style = MaterialTheme.typography.labelSmall, color = blockAccent, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                                if (block.isFromUpload) {
                                    Surface(shape = RoundedCornerShape(6.dp), color = accent.darkContainer) {
                                        Text("FROM TIMETABLE", style = MaterialTheme.typography.labelSmall, color = accent.soft, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                    }
                                }
                            }
                            if (block.notes.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(block.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text(
                            "+${block.xpValue}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (block.isCompleted) SuccessEmerald else accent.soft
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = { vm.toggleBlockComplete(block) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(if (block.isCompleted) Icons.Rounded.Undo else Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (block.isCompleted) "Undo" else "Done")
                        }
                        OutlinedButton(
                            onClick = {
                                vm.skipBlock(block)
                                rescheduleTarget = block
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.FastForward, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Skip → Move")
                        }
                    }
                }
            }
        }
    }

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

    if (showAddBlock) {
        AddRoutineBlockDialog(
            onDismiss = { showAddBlock = false },
            onAdd = { title, start, end, cat ->
                vm.addCustomRoutineBlock(title, start, end, cat)
                showAddBlock = false
            }
        )
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = millis }
                        vm.selectDate(
                            DateUtils.toIso(
                                utcCal.get(Calendar.YEAR),
                                utcCal.get(Calendar.MONTH),
                                utcCal.get(Calendar.DAY_OF_MONTH)
                            )
                        )
                    }
                    showDatePicker = false
                }) { Text("Open Day") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showPasteDialog) {
        var raw by remember { mutableStateOf("Engineering Physics,PHY-101,09:00,10:15,Class,Hall B\nDigital Logic Exam,ECE-104,13:00,15:00,Exam,Main Hall") }
        AlertDialog(
            onDismissRequest = { showPasteDialog = false },
            title = { Text("Paste Timetable / Exam Sheet") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Exact target date: ${DateUtils.formatFullDisplay(dateIso)}", style = MaterialTheme.typography.labelSmall, color = accent.soft)
                    OutlinedTextField(value = raw, onValueChange = { raw = it }, minLines = 4, maxLines = 8, label = { Text("Paste lines or CSV") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.analyzePastedTimetableText(raw, dateIso)
                    showPasteDialog = false
                }) { Text("Prioritize Day") }
            },
            dismissButton = { TextButton(onClick = { showPasteDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AddRoutineBlockDialog(
    onDismiss: () -> Unit,
    onAdd: (String, Int, Int, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var start by remember { mutableStateOf("18:30") }
    var end by remember { mutableStateOf("19:30") }
    var category by remember { mutableStateOf("Study") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Custom Block") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Activity title") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = start, onValueChange = { start = it }, label = { Text("Start (HH:mm)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = end, onValueChange = { end = it }, label = { Text("End (HH:mm)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Study", "Tech", "Workout", "Break", "Free", "Personal").forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val s = DateUtils.parseTimeToMinutes(start, 1110)
                val e = DateUtils.parseTimeToMinutes(end, s + 60).coerceAtLeast(s + 15)
                onAdd(title.ifBlank { "$category Session" }, s, e, category)
            }) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
