package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.DateUtils
import com.example.ui.RazaberryViewModel
import com.example.ui.components.SectionOutletCard
import com.example.ui.components.XpAnalyticsChart
import com.example.ui.theme.*

@Composable
fun TimelineScreen(
    vm: RazaberryViewModel,
    onNavigate: (String) -> Unit
) {
    val allBlocks by vm.allRoutineBlocks.collectAsState()
    val studyItems by vm.studyItems.collectAsState()
    val xpHistory by vm.recentXpHistory.collectAsState()
    var rangeMode by remember { mutableStateOf("Week") } // Week | Month | Quarter
    val today = DateUtils.todayIso()

    val daysCount = when (rangeMode) {
        "Month" -> 30
        "Quarter" -> 42
        else -> 7
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Long-Term Timeline", style = MaterialTheme.typography.headlineLarge)
                Text("Routine, Study, Workout & Exam density over time", style = MaterialTheme.typography.bodySmall, color = OrangePeach)
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Week", "Month", "Quarter").forEach { mode ->
                    FilterChip(
                        selected = rangeMode == mode,
                        onClick = { rangeMode = mode },
                        label = { Text(mode) },
                        modifier = Modifier.testTag("timeline_mode_${mode.lowercase()}")
                    )
                }
            }
        }

        item {
            SectionOutletCard(
                outletTag = "timeline_density",
                title = "$rangeMode Consistency Map",
                subtitle = "Tap a day to jump straight into its Daily Routine",
                icon = Icons.Rounded.ViewTimeline,
                collapsible = false
            ) {
                val dates = (0 until daysCount).map { DateUtils.addDaysIso(today, it - if (rangeMode == "Week") 1 else 6) }
                val examDates = studyItems.filter { it.itemType == "Exam" }.map { it.dateIso }.toSet()

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    dates.chunked(7).forEach { week ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            week.forEach { d ->
                                val hasBlocks = allBlocks.any { it.dateIso == d }
                                val isExam = d in examDates
                                val isToday = d == today
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            vm.selectDate(d)
                                            onNavigate(Routes.ROUTINE)
                                        },
                                    shape = RoundedCornerShape(10.dp),
                                    color = when {
                                        isExam -> ErrorDarkBg
                                        hasBlocks -> OrangeDarkContainer
                                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    border = BorderStroke(if (isToday) 2.dp else 1.dp, if (isToday) OrangeVibrant else if (isExam) ErrorCoral else MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize().padding(4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${DateUtils.dayNumber(d)}", style = MaterialTheme.typography.labelSmall, fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal)
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Box(modifier = Modifier.size(6.dp).clip(RoundedCornerShape(2.dp)).background(OrangeVibrant))
                                            Box(modifier = Modifier.size(6.dp).clip(RoundedCornerShape(2.dp)).background(if (isExam) ErrorCoral else OrangePeach))
                                            Box(modifier = Modifier.size(6.dp).clip(RoundedCornerShape(2.dp)).background(SuccessEmerald.copy(alpha = 0.8f)))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LegendDot("Routine", OrangeVibrant)
                    LegendDot("Study", OrangePeach)
                    LegendDot("Workout", SuccessEmerald)
                    LegendDot("Exam", ErrorCoral)
                }
            }
        }

        item {
            SectionOutletCard(
                outletTag = "timeline_xp",
                title = "Weekly Output Velocity",
                subtitle = "XP earned across recent days",
                icon = Icons.Rounded.TrendingUp,
                collapsible = false
            ) {
                XpAnalyticsChart(history = xpHistory, heightDp = 150)
            }
        }

        item {
            SectionOutletCard(
                outletTag = "timeline_exams",
                title = "Upcoming Exam Milestones",
                subtitle = "${studyItems.count { it.itemType == "Exam" }} scheduled assessments",
                icon = Icons.Rounded.Event,
                accentColor = ErrorCoral,
                collapsible = false
            ) {
                studyItems.filter { it.itemType == "Exam" }.forEach { exam ->
                    val diff = DateUtils.daysBetween(today, exam.dateIso)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(exam.title, style = MaterialTheme.typography.titleSmall)
                            Text("${DateUtils.formatFullDisplay(exam.dateIso)} · ${exam.startTime}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Surface(shape = RoundedCornerShape(8.dp), color = ErrorDarkBg) {
                            Text(
                                if (diff >= 0) "in ${diff}d" else "past",
                                style = MaterialTheme.typography.labelSmall,
                                color = ErrorCoral,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(RoundedCornerShape(3.dp)).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
