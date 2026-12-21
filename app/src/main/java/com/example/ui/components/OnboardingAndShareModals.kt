package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.core.DateUtils
import com.example.data.local.RoutineBlockEntity
import com.example.data.local.UserProfileEntity
import com.example.ui.theme.*

@Composable
fun ShareScheduleDialog(
    profile: UserProfileEntity,
    dateIso: String,
    blocks: List<RoutineBlockEntity>,
    onDismiss: () -> Unit,
    onCopied: (String) -> Unit
) {
    val context = LocalContext.current
    val shareLink = "https://razaberry.app/invite/${profile.inviteCode}"
    val summaryText = buildString {
        appendLine("RAZABERRY · ${profile.name}'s Plan (${DateUtils.formatShortDisplay(dateIso)})")
        appendLine("Streak: ${profile.streakDays}d | XP: ${profile.totalXp} | Rank: ${DateUtils.computeRank(profile.totalXp)}")
        appendLine()
        blocks.take(12).forEach { b ->
            val mark = if (b.isCompleted) "✓" else if (b.isSkipped) "↷" else "○"
            appendLine("$mark ${DateUtils.formatMinutes12h(b.startMin)} — ${b.title}")
        }
        appendLine()
        append("Connect & compare: $shareLink")
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Share Daily Schedule", style = MaterialTheme.typography.headlineSmall)
                        Text("Read-only preview for friends", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close share modal")
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = OrangeDarkContainer.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, OrangeVibrant.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Link, contentDescription = null, tint = OrangeBright, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            shareLink,
                            style = MaterialTheme.typography.labelMedium,
                            color = OrangePeach,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "${DateUtils.formatShortDisplay(dateIso)} · ${blocks.size} blocks",
                            style = MaterialTheme.typography.labelMedium,
                            color = OrangeBright
                        )
                        blocks.take(8).forEach { b ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    DateUtils.formatMinutes12h(b.startMin),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(68.dp)
                                )
                                Text(
                                    b.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("RAZABERRY Invite", shareLink))
                            onCopied("Invite link copied!")
                        },
                        modifier = Modifier.weight(1f).testTag("copy_invite_link_btn")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy Link")
                    }
                    Button(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                putExtra(Intent.EXTRA_TEXT, summaryText)
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share RAZABERRY Plan"))
                        },
                        modifier = Modifier.weight(1f).testTag("share_system_btn")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Send")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingModal(
    profile: UserProfileEntity,
    onDismiss: () -> Unit,
    onSave: (UserProfileEntity, Boolean) -> Unit
) {
    var name by remember(profile) { mutableStateOf(profile.name) }
    var course by remember(profile) { mutableStateOf(profile.collegeCourse) }
    var gender by remember(profile) { mutableStateOf(profile.gender) }
    var ageText by remember(profile) { mutableStateOf(profile.age.toString()) }
    var fitnessLevel by remember(profile) { mutableStateOf(profile.fitnessLevel) }
    var wakeUp by remember(profile) { mutableStateOf(profile.wakeUpTime) }
    var bedtime by remember(profile) { mutableStateOf(profile.bedtime) }
    var collegeStart by remember(profile) { mutableStateOf(profile.collegeStart) }
    var collegeEnd by remember(profile) { mutableStateOf(profile.collegeEnd) }
    var commute by remember(profile) { mutableStateOf(profile.commuteMins.toString()) }
    var workoutStart by remember(profile) { mutableStateOf(profile.workoutStartTime) }
    var workoutDur by remember(profile) { mutableStateOf(profile.workoutDurationMins.toString()) }
    var studyBreak by remember(profile) { mutableStateOf(profile.studyBreakMins.toString()) }
    var recoveryBreak by remember(profile) { mutableStateOf(profile.recoveryBreakMins.toString()) }
    var unwindMins by remember(profile) { mutableStateOf(profile.postCollegeUnwindMins.toString()) }
    var fitnessLoc by remember(profile) { mutableStateOf(profile.fitnessLocation) }
    var split by remember(profile) { mutableStateOf(profile.workoutSplit) }
    var lastPeriodIso by remember(profile) { mutableStateOf(profile.lastPeriodStartIso) }
    var cycleLen by remember(profile) { mutableStateOf(profile.cycleLengthDays.toString()) }
    var periodDur by remember(profile) { mutableStateOf(profile.periodDurationDays.toString()) }
    var limitations by remember(profile) { mutableStateOf(profile.limitations) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Hero banner header
                Box(modifier = Modifier.fillMaxWidth().height(130.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_onboarding_art),
                        contentDescription = "Razaberry rhythm sunrise",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Black.copy(alpha = 0.25f), MaterialTheme.colorScheme.background)
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .align(Alignment.BottomStart),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("LifeOS Setup", style = MaterialTheme.typography.headlineMedium, color = WarmTextPrimary)
                            Text("Customize every block of your day", style = MaterialTheme.typography.bodySmall, color = OrangePeach)
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close setup", tint = WarmTextPrimary)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("Profile & Identity", style = MaterialTheme.typography.titleMedium, color = OrangeBright)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = ageText, onValueChange = { ageText = it.filter(Char::isDigit) }, label = { Text("Age") }, singleLine = true, modifier = Modifier.width(84.dp))
                    }
                    OutlinedTextField(value = course, onValueChange = { course = it }, label = { Text("College / Course & Year") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                    Text("Gender (optional · used only for personal preferences)", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Male", "Female", "Non-binary", "Prefer not to say").forEach { option ->
                            FilterChip(
                                selected = gender == option,
                                onClick = { gender = option },
                                label = { Text(option) },
                                modifier = Modifier.testTag("gender_chip_${option.lowercase().replace(" ", "_").replace("-", "_")}")
                            )
                        }
                    }

                    // Respectful opt-in notice only when Female is selected (never assumes every female user menstruates)
                    if (gender == "Female") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = CycleRoseBg,
                            border = BorderStroke(1.dp, CycleRose.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Optional: RAZABERRY HER", style = MaterialTheme.typography.titleSmall, color = CycleRoseSoft)
                                Text(
                                    "You can choose whether to enable the private RAZABERRY HER menstrual & wellness module anytime from the menu. Nothing is assumed or shared with friends.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CycleRoseSoft.copy(alpha = 0.88f)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text("Daily Schedule Anchors (HH:mm)", style = MaterialTheme.typography.titleMedium, color = OrangeBright)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = wakeUp, onValueChange = { wakeUp = it }, label = { Text("Wake Up") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = bedtime, onValueChange = { bedtime = it }, label = { Text("Bedtime") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = collegeStart, onValueChange = { collegeStart = it }, label = { Text("College Start") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = collegeEnd, onValueChange = { collegeEnd = it }, label = { Text("College End") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = commute, onValueChange = { commute = it.filter(Char::isDigit) }, label = { Text("Commute (m)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = workoutStart, onValueChange = { workoutStart = it }, label = { Text("Workout Time") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = workoutDur, onValueChange = { workoutDur = it.filter(Char::isDigit) }, label = { Text("Workout (m)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = studyBreak, onValueChange = { studyBreak = it.filter(Char::isDigit) }, label = { Text("Study Brk (m)") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = recoveryBreak, onValueChange = { recoveryBreak = it.filter(Char::isDigit) }, label = { Text("Recovery (m)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = unwindMins, onValueChange = { unwindMins = it.filter(Char::isDigit) }, label = { Text("Unwind (m)") }, singleLine = true, modifier = Modifier.weight(1f))
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text("Fitness Preferences", style = MaterialTheme.typography.titleMedium, color = OrangeBright)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Beginner", "Intermediate", "Advanced").forEach { lvl ->
                            FilterChip(selected = fitnessLevel == lvl, onClick = { fitnessLevel = lvl }, label = { Text(lvl) })
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Home", "Gym", "Both").forEach { loc ->
                            FilterChip(selected = fitnessLoc == loc, onClick = { fitnessLoc = loc }, label = { Text(loc) })
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("3-Day Full-Body", "4-Day Upper/Lower", "6-Day PPL").forEach { sp ->
                            FilterChip(selected = split == sp, onClick = { split = sp }, label = { Text(sp) })
                        }
                    }
                    OutlinedTextField(value = limitations, onValueChange = { limitations = it }, label = { Text("Optional physical/medical limitations") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(12.dp))
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        Button(
                            onClick = {
                                val updated = profile.copy(
                                    name = name.ifBlank { profile.name },
                                    collegeCourse = course.ifBlank { profile.collegeCourse },
                                    gender = gender,
                                    age = ageText.toIntOrNull()?.coerceIn(13, 99) ?: profile.age,
                                    fitnessLevel = fitnessLevel,
                                    wakeUpTime = wakeUp,
                                    bedtime = bedtime,
                                    collegeStart = collegeStart,
                                    collegeEnd = collegeEnd,
                                    commuteMins = commute.toIntOrNull()?.coerceIn(0, 120) ?: 30,
                                    workoutStartTime = workoutStart,
                                    workoutDurationMins = workoutDur.toIntOrNull()?.coerceIn(30, 120) ?: 75,
                                    studyBreakMins = studyBreak.toIntOrNull()?.coerceIn(5, 30) ?: 10,
                                    recoveryBreakMins = recoveryBreak.toIntOrNull()?.coerceIn(15, 45) ?: 20,
                                    postCollegeUnwindMins = unwindMins.toIntOrNull()?.coerceIn(15, 90) ?: 45,
                                    fitnessLocation = fitnessLoc,
                                    workoutSplit = split,
                                    lastPeriodStartIso = lastPeriodIso,
                                    cycleLengthDays = cycleLen.toIntOrNull()?.coerceIn(21, 40) ?: 28,
                                    periodDurationDays = periodDur.toIntOrNull()?.coerceIn(2, 9) ?: 5,
                                    limitations = limitations
                                )
                                onSave(updated, split != profile.workoutSplit)
                            },
                            modifier = Modifier.weight(1.4f).testTag("save_onboarding_btn")
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save & Build Plan")
                        }
                    }
                }
            }
        }
    }
}
