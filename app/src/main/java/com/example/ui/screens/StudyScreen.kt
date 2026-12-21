package com.example.ui.screens

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.core.DateUtils
import com.example.data.local.StudyItemEntity
import com.example.ui.RazaberryViewModel
import com.example.ui.components.AiNoticeBanner
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionOutletCard
import com.example.ui.theme.*
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyScreen(
    vm: RazaberryViewModel,
    onNavigate: (String) -> Unit
) {
    val studyItems by vm.studyItems.collectAsState()
    val isAnalyzing by vm.isAnalyzingTimetable.collectAsState()
    val aiError by vm.aiErrorMessage.collectAsState()
    val lastSummary by vm.lastAiSummary.collectAsState()
    val context = LocalContext.current

    // CRITICAL: Exact user-picked target date for timetable upload & AI analysis (defaults to today, never hardcoded Mon 21 Dec)
    var targetDateIso by remember { mutableStateOf(vm.selectedDateIso.value) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showPasteDialog by remember { mutableStateOf(false) }
    var showAddManual by remember { mutableStateOf(false) }

    fun queryDisplayName(uri: android.net.Uri): String {
        return runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (c.moveToFirst() && idx >= 0) c.getString(idx) else null
            }
        }.getOrNull() ?: "uploaded_timetable"
    }

    // Zero-permission SAF Document Picker (.csv, .json, .txt, .pdf, images)
    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val name = queryDisplayName(uri)
            vm.analyzeAndImportTimetableUri(uri, name, targetDateIso)
        }
    }

    // Zero-permission Android Photo Picker (timetable screenshot)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val name = queryDisplayName(uri).ifBlank { "timetable_photo.jpg" }
            vm.analyzeAndImportTimetableUri(uri, name, targetDateIso)
        }
    }

    val nextExam = studyItems.filter { it.itemType == "Exam" }.minByOrNull { it.dateIso }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Study & Timetable Hub", style = MaterialTheme.typography.headlineLarge)
                Text("Upload classes & exams directly onto the exact day you pick", style = MaterialTheme.typography.bodySmall, color = OrangePeach)
            }
        }

        if (aiError != null) {
            item { AiNoticeBanner(aiError!!) }
        }

        // Upload & Exact-Date Analyzer Card
        item {
            SectionOutletCard(
                outletTag = "timetable_upload",
                title = "Timetable & Exam Upload",
                subtitle = "CSV, JSON, TXT, PDF, or Timetable Photo",
                icon = Icons.Rounded.UploadFile,
                collapsible = false
            ) {
                // Exact Date Picker Row
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = OrangeDarkContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, OrangeVibrant.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("EXACT TARGET DATE", style = MaterialTheme.typography.labelSmall, color = OrangePeach)
                            Text(
                                DateUtils.formatFullDisplay(targetDateIso),
                                style = MaterialTheme.typography.titleSmall,
                                color = WarmTextPrimary
                            )
                        }
                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            modifier = Modifier.testTag("pick_exact_date_btn")
                        ) {
                            Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Pick Day")
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { docPicker.launch(arrayOf("*/*")) },
                        enabled = !isAnalyzing,
                        modifier = Modifier.weight(1f).testTag("upload_timetable_file_btn")
                    ) {
                        Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Upload File")
                    }
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        enabled = !isAnalyzing,
                        modifier = Modifier.weight(1f).testTag("upload_timetable_photo_btn")
                    ) {
                        Icon(Icons.Rounded.Photo, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pick Photo")
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilledTonalButton(
                        onClick = { showPasteDialog = true },
                        enabled = !isAnalyzing,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Paste CSV/Text")
                    }
                    FilledTonalButton(
                        onClick = { vm.analyzeSampleCsvOnDate(targetDateIso) },
                        enabled = !isAnalyzing,
                        modifier = Modifier.weight(1f).testTag("load_sample_timetable_btn")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Template CSV")
                    }
                }

                if (isAnalyzing) {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text("Parsing timetable onto ${DateUtils.formatShortDisplay(targetDateIso)}...", style = MaterialTheme.typography.labelSmall, color = OrangePeach)
                }

                if (lastSummary != null) {
                    Spacer(Modifier.height(10.dp))
                    Surface(shape = RoundedCornerShape(12.dp), color = SuccessDarkBg.copy(alpha = 0.7f)) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(lastSummary!!, style = MaterialTheme.typography.bodySmall, color = SuccessEmerald)
                            TextButton(
                                onClick = {
                                    vm.selectDate(targetDateIso)
                                    onNavigate(Routes.ROUTINE)
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Confirm on ${DateUtils.formatShortDisplay(targetDateIso)} Routine →", color = OrangePeach)
                            }
                        }
                    }
                }
            }
        }

        // Next Exam Countdown
        if (nextExam != null) {
            item {
                val daysLeft = DateUtils.daysBetween(DateUtils.todayIso(), nextExam.dateIso).coerceAtLeast(0)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ErrorDarkBg.copy(alpha = 0.8f),
                    border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("NEXT EXAM COUNTDOWN", style = MaterialTheme.typography.labelSmall, color = ErrorCoral)
                            Text(nextExam.title, style = MaterialTheme.typography.titleMedium, color = WarmTextPrimary)
                            Text("${nextExam.courseCode} · ${DateUtils.formatFullDisplay(nextExam.dateIso)} · ${nextExam.startTime}", style = MaterialTheme.typography.bodySmall, color = WarmTextSecondary)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$daysLeft", style = MaterialTheme.typography.displayMedium, color = ErrorCoral)
                            Text("DAYS", style = MaterialTheme.typography.labelSmall, color = ErrorCoral)
                        }
                    }
                }
            }
        }

        // Header + Manual Add
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Parsed Classes, Exams & Revision (${studyItems.size})", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { showAddManual = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Add")
                }
            }
        }

        if (studyItems.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.MenuBook,
                    title = "No timetable entries yet",
                    subtitle = "Upload a CSV/JSON/TXT file or timetable photo above to land items on your exact date."
                )
            }
        } else {
            items(studyItems, key = { it.id }) { item ->
                val accent = when (item.itemType) {
                    "Exam" -> ErrorCoral
                    "Revision" -> OrangePeach
                    else -> OrangeVibrant
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { vm.toggleStudyComplete(item) }) {
                            Icon(
                                if (item.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = "Toggle study complete",
                                tint = if (item.isCompleted) SuccessEmerald else accent
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(item.itemType.uppercase(), style = MaterialTheme.typography.labelSmall, color = accent)
                                Text("· ${item.courseCode}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (item.isFromAi) {
                                    Text("· PARSED", style = MaterialTheme.typography.labelSmall, color = WarningAmber)
                                }
                            }
                            Text(
                                item.title,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                )
                            )
                            Text(
                                "${DateUtils.formatShortDisplay(item.dateIso)} · ${item.startTime}–${item.endTime} · ${item.roomOrTopic}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { vm.deleteStudyItem(item) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete item", tint = WarmTextMuted)
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = millis }
                        targetDateIso = DateUtils.toIso(
                            utcCal.get(Calendar.YEAR),
                            utcCal.get(Calendar.MONTH),
                            utcCal.get(Calendar.DAY_OF_MONTH)
                        )
                    }
                    showDatePicker = false
                }) { Text("Use Exact Day") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showPasteDialog) {
        var raw by remember { mutableStateOf("Calculus Quiz,MAT-101,10:00,11:00,Exam,Hall C\nData Structures Lab,CSE-103,14:00,15:30,Class,Lab 1") }
        AlertDialog(
            onDismissRequest = { showPasteDialog = false },
            title = { Text("Paste Timetable (CSV / Text)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Target exact day: ${DateUtils.formatFullDisplay(targetDateIso)}", style = MaterialTheme.typography.labelSmall, color = OrangePeach)
                    OutlinedTextField(
                        value = raw,
                        onValueChange = { raw = it },
                        minLines = 4,
                        maxLines = 8,
                        label = { Text("Lines: Subject, Code, Start, End, Type, Room") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.analyzePastedTimetableText(raw, targetDateIso)
                    showPasteDialog = false
                }) { Text("Analyze & Inject") }
            },
            dismissButton = { TextButton(onClick = { showPasteDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAddManual) {
        var title by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("CSE-101") }
        var start by remember { mutableStateOf("10:00") }
        var end by remember { mutableStateOf("11:00") }
        var type by remember { mutableStateOf("Class") }
        AlertDialog(
            onDismissRequest = { showAddManual = false },
            title = { Text("Add Study / Exam Entry") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Date: ${DateUtils.formatShortDisplay(targetDateIso)}", style = MaterialTheme.typography.labelSmall, color = OrangePeach)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Subject / Title") }, singleLine = true)
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Course Code") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = start, onValueChange = { start = it }, label = { Text("Start") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = end, onValueChange = { end = it }, label = { Text("End") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Class", "Exam", "Revision").forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.addManualStudyItem(
                        StudyItemEntity(
                            title = title.ifBlank { "Study Block" },
                            courseCode = code,
                            itemType = type,
                            dayOfWeek = if (type == "Class") DateUtils.dayOfWeekShort(targetDateIso) else "Exact",
                            dateIso = targetDateIso,
                            startTime = start,
                            endTime = end,
                            priority = if (type == "Exam") "High" else "Medium",
                            roomOrTopic = "Manual entry"
                        )
                    )
                    showAddManual = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddManual = false }) { Text("Cancel") } }
        )
    }
}
