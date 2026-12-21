package com.example.ui.screens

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.DateUtils
import com.example.ui.RazaberryViewModel
import com.example.ui.components.SectionOutletCard
import com.example.ui.components.XpAnalyticsChart
import com.example.ui.theme.*

@Composable
fun JournalScreen(vm: RazaberryViewModel) {
    val entries by vm.journalEntries.collectAsState()
    val xpHistory by vm.recentXpHistory.collectAsState()
    val dateIso by vm.selectedDateIso.collectAsState()

    var smallWin by remember { mutableStateOf("") }
    var tinyLeak by remember { mutableStateOf("") }
    var mood by remember { mutableStateOf("Focused") }
    var energy by remember { mutableIntStateOf(4) }
    var notes by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Journal & Reflection", style = MaterialTheme.typography.headlineLarge)
                Text("Capture 1 Small Win + 1 Tiny Leak nightly", style = MaterialTheme.typography.bodySmall, color = OrangePeach)
            }
        }

        item {
            SectionOutletCard(
                outletTag = "journal_analytics",
                title = "7-Day XP & Consistency",
                subtitle = "Synced live across Routine, Study, Workout & Harada",
                icon = Icons.Rounded.Analytics,
                collapsible = false
            ) {
                XpAnalyticsChart(history = xpHistory, heightDp = 150)
            }
        }

        item {
            SectionOutletCard(
                outletTag = "journal_composer",
                title = "Nightly Check-In (${DateUtils.formatShortDisplay(dateIso)})",
                subtitle = "+10 XP for first log of the day",
                icon = Icons.Rounded.EditNote,
                collapsible = false
            ) {
                OutlinedTextField(
                    value = smallWin,
                    onValueChange = { smallWin = it },
                    label = { Text("1 Small Win today") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = tinyLeak,
                    onValueChange = { tinyLeak = it },
                    label = { Text("1 Tiny Leak to fix tomorrow") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Text("Mood", style = MaterialTheme.typography.labelLarge)
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Focused", "Steady", "Energized", "Tired", "Stressed").forEach { m ->
                        FilterChip(selected = mood == m, onClick = { mood = m }, label = { Text(m) })
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Energy: $energy / 5", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = energy.toFloat(),
                    onValueChange = { energy = it.toInt().coerceIn(1, 5) },
                    valueRange = 1f..5f,
                    steps = 3
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Additional notes (optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        if (smallWin.isNotBlank() || tinyLeak.isNotBlank()) {
                            vm.saveJournal(smallWin, tinyLeak, mood, energy, notes)
                            smallWin = ""
                            tinyLeak = ""
                            notes = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("save_journal_btn")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Nightly Reflection")
                }
            }
        }

        item {
            Text("Past Reflections (${entries.size})", style = MaterialTheme.typography.titleMedium)
        }

        items(entries, key = { it.id }) { e ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(DateUtils.formatFullDisplay(e.dateIso), style = MaterialTheme.typography.labelMedium, color = OrangeBright)
                        Text("${e.mood} · ⚡${e.energy}/5", style = MaterialTheme.typography.labelSmall, color = OrangePeach)
                    }
                    Text("Win: ${e.smallWin}", style = MaterialTheme.typography.bodySmall, color = SuccessEmerald)
                    Text("Leak: ${e.tinyLeak}", style = MaterialTheme.typography.bodySmall, color = WarningAmber)
                    if (e.notes.isNotBlank()) {
                        Text(e.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
