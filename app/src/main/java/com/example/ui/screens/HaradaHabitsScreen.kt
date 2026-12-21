package com.example.ui.screens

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.DateUtils
import com.example.ui.RazaberryViewModel
import com.example.ui.components.SectionOutletCard
import com.example.ui.theme.*

@Composable
fun HaradaHabitsScreen(vm: RazaberryViewModel) {
    val profile by vm.profile.collectAsState()
    val habits by vm.haradaHabits.collectAsState()
    val checks by vm.haradaChecks.collectAsState()

    val today = DateUtils.todayIso()
    val pillars = listOf("Environment", "Social Warmth", "Communication", "Character", "Study", "Fitness", "Sleep", "Mindset")
    var selectedPillar by remember { mutableStateOf("All") }
    var showAddHabit by remember { mutableStateOf(false) }
    var showEditGoal by remember { mutableStateOf(false) }

    val last7Dates = remember(today) { (6 downTo 0).map { DateUtils.addDaysIso(today, -it) } }
    val filteredHabits = remember(habits, selectedPillar) {
        if (selectedPillar == "All") habits else habits.filter { it.pillar == selectedPillar }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Harada Open Window 64", style = MaterialTheme.typography.headlineLarge)
                    Text("Tap cells: ✓ (+10 XP) · △ 2-min fallback (+5 XP) · ×", style = MaterialTheme.typography.bodySmall, color = OrangePeach)
                }
                IconButton(onClick = { showAddHabit = true }, modifier = Modifier.testTag("add_harada_habit_btn")) {
                    Icon(Icons.Rounded.AddCircle, contentDescription = "Add habit", tint = OrangeVibrant)
                }
            }
        }

        // Interactive 3x3 Open Window 64 Matrix (Center Goal + 8 Pillars)
        item {
            SectionOutletCard(
                outletTag = "harada_grid",
                title = "8-Pillar Master Grid",
                subtitle = "Tap any pillar to filter micro-habits · Tap center to edit goal",
                icon = Icons.Rounded.GridView,
                collapsible = true
            ) {
                val cells = listOf(
                    pillars[0], pillars[1], pillars[2],
                    pillars[3], "__CENTER__", pillars[4],
                    pillars[5], pillars[6], pillars[7]
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    cells.chunked(3).forEach { rowItems ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowItems.forEach { cell ->
                                if (cell == "__CENTER__") {
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(82.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { showEditGoal = true },
                                        shape = RoundedCornerShape(14.dp),
                                        color = OrangeVibrant
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                            Text(
                                                profile.haradaCentralGoal,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF1A0A00),
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center,
                                                maxLines = 3
                                            )
                                        }
                                    }
                                } else {
                                    val count = habits.count { it.pillar == cell }
                                    val active = selectedPillar == cell
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(82.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { selectedPillar = if (active) "All" else cell },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (active) OrangeDarkContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) OrangeVibrant else MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxSize().padding(6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(cell, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, color = if (active) OrangePeach else WarmTextPrimary, maxLines = 2)
                                            Spacer(Modifier.height(4.dp))
                                            Text("$count habits", style = MaterialTheme.typography.labelSmall, color = OrangeBright)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Pillar Filter Strip
        item {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = selectedPillar == "All", onClick = { selectedPillar = "All" }, label = { Text("All Pillars") })
                pillars.forEach { p ->
                    FilterChip(selected = selectedPillar == p, onClick = { selectedPillar = p }, label = { Text(p) })
                }
            }
        }

        // 30-Day-style Rolling Matrix Cards (showing last 7 interactive days for crisp mobile legibility)
        items(filteredHabits, key = { it.id }) { habit ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(habit.pillar.uppercase(), style = MaterialTheme.typography.labelSmall, color = OrangeBright)
                            Text(habit.title, style = MaterialTheme.typography.titleSmall)
                            Text("2-min fallback: ${habit.fallback2Min}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { vm.deleteHaradaHabit(habit) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete habit", tint = WarmTextMuted)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        last7Dates.forEach { d ->
                            val st = checks.find { it.habitId == habit.id && it.dateIso == d }?.status ?: "NONE"
                            val (sym, bg, fg) = when (st) {
                                "DONE" -> Triple("✓", SuccessDarkBg, SuccessEmerald)
                                "PARTIAL" -> Triple("△", WarningDarkBg, WarningAmber)
                                "MISSED" -> Triple("×", ErrorDarkBg, ErrorCoral)
                                else -> Triple("·", MaterialTheme.colorScheme.surfaceContainerHigh, WarmTextMuted)
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(DateUtils.dayOfWeekShort(d).take(1), style = MaterialTheme.typography.labelSmall, color = WarmTextMuted)
                                Spacer(Modifier.height(2.dp))
                                Surface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .fillMaxWidth()
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { vm.cycleHabitCheck(habit.id, d) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = bg,
                                    border = BorderStroke(1.dp, if (d == today) OrangeVibrant else fg.copy(alpha = 0.28f))
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(sym, color = fg, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddHabit) {
        var title by remember { mutableStateOf("") }
        var fallback by remember { mutableStateOf("") }
        var pillar by remember { mutableStateOf("Environment") }
        AlertDialog(
            onDismissRequest = { showAddHabit = false },
            title = { Text("Add Harada Micro-Habit") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Habit action") }, singleLine = true)
                    OutlinedTextField(value = fallback, onValueChange = { fallback = it }, label = { Text("2-min fallback version") }, singleLine = true)
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        pillars.forEach { p ->
                            FilterChip(selected = pillar == p, onClick = { pillar = p }, label = { Text(p) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) vm.addHaradaHabit(pillar, title, fallback.ifBlank { "Do 2-min version" })
                    showAddHabit = false
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddHabit = false }) { Text("Cancel") } }
        )
    }

    if (showEditGoal) {
        var goal by remember { mutableStateOf(profile.haradaCentralGoal) }
        AlertDialog(
            onDismissRequest = { showEditGoal = false },
            title = { Text("Edit Central Harada Goal") },
            text = {
                OutlinedTextField(value = goal, onValueChange = { goal = it }, label = { Text("Your north-star goal") }, minLines = 2)
            },
            confirmButton = {
                Button(onClick = {
                    if (goal.isNotBlank()) vm.updateCentralGoal(goal)
                    showEditGoal = false
                }) { Text("Update") }
            },
            dismissButton = { TextButton(onClick = { showEditGoal = false }) { Text("Cancel") } }
        )
    }
}
