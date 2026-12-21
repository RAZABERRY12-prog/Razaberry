package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.DateUtils
import com.example.data.local.SeedData
import com.example.ui.RazaberryViewModel
import com.example.ui.components.SectionOutletCard
import com.example.ui.theme.*

@Composable
fun WorkoutScreen(
    vm: RazaberryViewModel
) {
    val profile by vm.profile.collectAsState()
    val workoutDays by vm.workoutDays.collectAsState()
    val exercises by vm.exercises.collectAsState()
    val logs by vm.workoutLogs.collectAsState()

    var selectedGroup by remember { mutableStateOf("All") }
    var expandedExerciseId by remember { mutableStateOf<Int?>(null) }

    val muscleGroups = listOf("All", "Chest", "Back", "Shoulders", "Arms", "Legs", "Core", "Full Body")
    val filteredExercises = remember(exercises, selectedGroup) {
        if (selectedGroup == "All") exercises else exercises.filter { it.muscleGroup == selectedGroup }
    }
    val menstrualSoft = profile.gender == "Female" && profile.autoAdjustByCycle && SeedData.isInMenstrualPhase(profile, DateUtils.todayIso())
    val todayDayIdx = DateUtils.dayOfWeekIndexMondayZero(DateUtils.todayIso())

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Editorial Dark Gym Hero Banner
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, OrangeVibrant.copy(alpha = 0.35f))
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(155.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_workout_banner),
                        contentDescription = "Fitness Centre evening training",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.horizontalGradient(listOf(ObsidianBg.copy(alpha = 0.94f), ObsidianBg.copy(alpha = 0.35f))))
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(shape = RoundedCornerShape(8.dp), color = OrangeVibrant.copy(alpha = 0.22f)) {
                            Text(
                                profile.workoutGeneratorMode.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = OrangePeach,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Column {
                            Text("Fitness Centre", style = MaterialTheme.typography.headlineLarge, color = WarmTextPrimary)
                            Text(
                                "${profile.workoutSplit} · Default ${DateUtils.formatMinutes12h(DateUtils.parseTimeToMinutes(profile.workoutStartTime, 1020))} (${profile.workoutDurationMins}m)",
                                style = MaterialTheme.typography.bodySmall,
                                color = OrangePeach
                            )
                        }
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
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Favorite, contentDescription = null, tint = CycleRose, modifier = Modifier.size(18.dp))
                        Text(
                            "Menstrual Phase Active: prioritize low-impact walking, yoga, stretching, or rest days instead of heavy HIIT. No streak penalty!",
                            style = MaterialTheme.typography.bodySmall,
                            color = CycleRoseSoft
                        )
                    }
                }
            }
        }

        // Split & Generator Mode Switcher
        item {
            SectionOutletCard(
                outletTag = "split_selector",
                title = "Weekly Split Generator",
                subtitle = "Matched to ${profile.fitnessLevel} · ${profile.fitnessLocation}",
                icon = Icons.Rounded.AutoAwesome,
                collapsible = true,
                initialExpanded = false
            ) {
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("3-Day Full-Body", "4-Day Upper/Lower", "6-Day PPL").forEach { sp ->
                        FilterChip(
                            selected = profile.workoutSplit == sp,
                            onClick = { vm.updateWorkoutSplit(sp, profile.workoutGeneratorMode) },
                            label = { Text(sp) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Smart Week Analyzer", "Custom + Recovery", "Premade Split", "Aesthetic Focus").forEach { mode ->
                        FilterChip(
                            selected = profile.workoutGeneratorMode == mode,
                            onClick = { vm.updateWorkoutSplit(profile.workoutSplit, mode) },
                            label = { Text(mode) }
                        )
                    }
                }
            }
        }

        // 7-Day Weekly Planner
        item {
            Text("7-Day Weekly Planner", style = MaterialTheme.typography.titleMedium)
        }
        items(workoutDays, key = { it.id }) { day ->
            val isToday = day.dayIndex == todayDayIdx
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (day.isCompleted) SuccessDarkBg.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(if (isToday) 1.5.dp else 1.dp, if (isToday) OrangeVibrant else MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = RoundedCornerShape(8.dp), color = if (isToday) OrangeVibrant else OrangeSubtleSurface) {
                                Text(
                                    day.dayName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isToday) Color(0xFF1A0A00) else OrangePeach,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Text(day.focus, style = MaterialTheme.typography.titleSmall)
                        }
                        Text(if (day.isRestDay) "Recovery" else "${day.durationMin}m", style = MaterialTheme.typography.labelSmall, color = OrangeBright)
                    }
                    Text("Targets: ${day.muscleGroups}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Warm-up: ${day.warmup}  ·  Cool-down: ${day.cooldown}", style = MaterialTheme.typography.labelSmall, color = WarmTextMuted)
                    if (!day.isRestDay) {
                        Button(
                            onClick = { vm.logWorkoutDay(day, exercises.count { it.isCompletedToday }.coerceAtLeast(4)) },
                            modifier = Modifier.fillMaxWidth().testTag("log_workout_day_${day.dayIndex}")
                        ) {
                            Icon(if (day.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.FitnessCenter, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (day.isCompleted) "Completed (+25 XP · Undo)" else "Log Session (+25 XP)")
                        }
                    }
                }
            }
        }

        // Muscle-Group Exercise Library (7 groups)
        item {
            Spacer(Modifier.height(4.dp))
            Text("Exercise Library (Form Cues & Safety)", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                muscleGroups.forEach { g ->
                    FilterChip(selected = selectedGroup == g, onClick = { selectedGroup = g }, label = { Text(g) })
                }
            }
        }

        items(filteredExercises, key = { it.id }) { ex ->
            val expanded = expandedExerciseId == ex.id
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { expandedExerciseId = if (expanded) null else ex.id },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { vm.toggleExerciseDone(ex) }) {
                            Icon(
                                if (ex.isCompletedToday) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = "Check off exercise",
                                tint = if (ex.isCompletedToday) SuccessEmerald else OrangeBright
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ex.name, style = MaterialTheme.typography.titleSmall)
                            Text("${ex.muscleGroup} · ${ex.setsReps} · Rest ${ex.restSec}s · ${ex.equipment}", style = MaterialTheme.typography.labelSmall, color = OrangePeach)
                        }
                        Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = null)
                    }
                    Text(ex.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (expanded) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text("Form cues: ${ex.formCues}", style = MaterialTheme.typography.bodySmall, color = WarmTextPrimary)
                        Text("Avoid: ${ex.commonMistakes}", style = MaterialTheme.typography.bodySmall, color = WarningAmber)
                        Text("Beginner mod: ${ex.beginnerMod}", style = MaterialTheme.typography.bodySmall, color = SuccessEmerald)
                        Text("Safety: ${ex.safetyNote}", style = MaterialTheme.typography.labelSmall, color = ErrorCoral)
                    }
                }
            }
        }

        // Recent History
        item {
            SectionOutletCard(
                outletTag = "workout_history",
                title = "Workout History (${logs.size})",
                subtitle = "Recent logged sessions",
                icon = Icons.Rounded.History,
                collapsible = false
            ) {
                logs.take(5).forEach { log ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${DateUtils.formatShortDisplay(log.dateIso)} · ${log.focus}", style = MaterialTheme.typography.bodySmall)
                        Text("${log.durationMin}m · +${log.xpEarned} XP", style = MaterialTheme.typography.labelSmall, color = OrangePeach)
                    }
                }
            }
        }
    }
}
