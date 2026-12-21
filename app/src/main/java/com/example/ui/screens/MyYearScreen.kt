package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ResolutionEntity
import com.example.ui.RazaberryViewModel
import com.example.ui.components.AiNoticeBanner
import com.example.ui.components.OrangeProgressBar
import com.example.ui.components.SectionOutletCard
import com.example.ui.theme.*

private val RESOLUTION_CATEGORIES = listOf(
    "Academics", "Programming/Tech", "AI", "Fintech & Entrepreneurship",
    "Finance", "Communication", "Fitness", "Reading",
    "Discipline", "Social", "Ethics", "Creativity", "Leadership", "Life Experiences"
)

@Composable
fun MyYearScreen(
    vm: RazaberryViewModel,
    onNavigate: (String) -> Unit
) {
    val profile by vm.profile.collectAsState()
    val resolutions by vm.resolutions.collectAsState()
    val isGenerating by vm.isGeneratingAiResolutions.collectAsState()
    val aiError by vm.aiErrorMessage.collectAsState()

    var selectedCategory by remember { mutableStateOf("All") }
    var showAddDialog by remember { mutableStateOf(false) }

    val yearItems = resolutions.filter { it.year == profile.activeYear }
    val pendingSuggestions = yearItems.filter { it.isAiSuggestion && it.suggestionState == "Pending" }
    val activeGoals = yearItems.filter { (!it.isAiSuggestion || it.suggestionState == "Accepted") && (selectedCategory == "All" || it.category == selectedCategory) }
    val avgProgress = if (activeGoals.isEmpty()) 0 else activeGoals.map { it.progressPct }.average().toInt()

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
                    Text("My Year · ${profile.activeYear}", style = MaterialTheme.typography.headlineLarge)
                    Text("Multi-year SMART Resolution Centre", style = MaterialTheme.typography.bodySmall, color = OrangePeach)
                }
                IconButton(onClick = { showAddDialog = true }, modifier = Modifier.testTag("add_resolution_btn")) {
                    Icon(Icons.Rounded.AddCircle, contentDescription = "Add resolution", tint = OrangeVibrant)
                }
            }
        }

        // Multi-year selector
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(2027, 2028, 2029, 2030).forEach { yr ->
                    FilterChip(selected = profile.activeYear == yr, onClick = { vm.setActiveYear(yr) }, label = { Text("$yr") })
                }
            }
        }

        // Year-End Review Summary Card
        item {
            SectionOutletCard(
                outletTag = "year_review",
                title = "${profile.activeYear} Progress Snapshot",
                subtitle = "${activeGoals.size} active goals · $avgProgress% average completion",
                icon = Icons.Rounded.Flag,
                accentColor = SuccessEmerald,
                collapsible = false
            ) {
                OrangeProgressBar(avgProgress / 100f, color = SuccessEmerald, heightDp = 10)
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { vm.fetchSampleAiResolutions() },
                    enabled = !isGenerating,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isGenerating) "Generating AI suggestions..." else "Get Tailored AI Suggestions")
                }
            }
        }

        if (aiError != null) {
            item { AiNoticeBanner(aiError!!) }
        }

        // Pending AI Suggestions (Never auto-added: Accept / Reject)
        if (pendingSuggestions.isNotEmpty()) {
            item {
                Text("AI Suggestions (Review to Accept)", style = MaterialTheme.typography.titleMedium, color = WarningAmber)
            }
            items(pendingSuggestions, key = { "sug_${it.id}" }) { sug ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = WarningDarkBg.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${sug.category.uppercase()} · SAMPLE SUGGESTION", style = MaterialTheme.typography.labelSmall, color = WarningAmber)
                        Text(sug.title, style = MaterialTheme.typography.titleSmall)
                        Text(sug.why, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { vm.saveResolution(sug.copy(suggestionState = "Accepted")) },
                                modifier = Modifier.weight(1f)
                            ) { Text("Accept") }
                            OutlinedButton(
                                onClick = { vm.saveResolution(sug.copy(suggestionState = "Rejected")) },
                                modifier = Modifier.weight(1f)
                            ) { Text("Reject") }
                        }
                    }
                }
            }
        }

        // Category Filter
        item {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = selectedCategory == "All", onClick = { selectedCategory = "All" }, label = { Text("All (14)") })
                RESOLUTION_CATEGORIES.forEach { cat ->
                    FilterChip(selected = selectedCategory == cat, onClick = { selectedCategory = cat }, label = { Text(cat) })
                }
            }
        }

        // SMART Goal Cards
        items(activeGoals, key = { it.id }) { goal ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${goal.category.uppercase()} · ${goal.priority}", style = MaterialTheme.typography.labelSmall, color = OrangeBright)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${goal.progressPct}%", style = MaterialTheme.typography.labelMedium, color = OrangePeach, fontWeight = FontWeight.Bold)
                            IconButton(onClick = { vm.deleteResolution(goal) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete goal", tint = WarmTextMuted)
                            }
                        }
                    }
                    Text(goal.title, style = MaterialTheme.typography.titleMedium)
                    Text("Why: ${goal.why}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Target: ${goal.target}  ·  Due ${goal.deadline}", style = MaterialTheme.typography.labelSmall, color = OrangePeach)
                    Text("Weekly action: ${goal.weeklyActions}", style = MaterialTheme.typography.bodySmall)
                    OrangeProgressBar(goal.progressPct / 100f)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { vm.saveResolution(goal.copy(progressPct = (goal.progressPct + 10).coerceAtMost(100))) },
                            modifier = Modifier.weight(1f)
                        ) { Text("+10% Progress") }
                        if (goal.category == "Fitness") {
                            FilledTonalButton(
                                onClick = { onNavigate(Routes.WORKOUT) },
                                modifier = Modifier.weight(1f)
                            ) { Text("Update Split") }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Programming/Tech") }
        var why by remember { mutableStateOf("") }
        var target by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("New ${profile.activeYear} SMART Goal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Goal title") }, singleLine = true)
                    OutlinedTextField(value = why, onValueChange = { why = it }, label = { Text("Why this matters") }, singleLine = true)
                    OutlinedTextField(value = target, onValueChange = { target = it }, label = { Text("Measurable target") }, singleLine = true)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RESOLUTION_CATEGORIES.take(6).forEach { c ->
                            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        vm.saveResolution(
                            ResolutionEntity(
                                year = profile.activeYear,
                                category = category,
                                title = title,
                                why = why.ifBlank { "Personal growth milestone" },
                                baseline = "Starting now",
                                target = target.ifBlank { "100% completion" },
                                deadline = "${profile.activeYear}-12-31",
                                milestones = "Q1 foundation · Q2 consistency · Q4 mastery",
                                weeklyActions = "Track weekly inside Daily Routine",
                                priority = "High",
                                progressPct = 0,
                                status = "Active"
                            )
                        )
                    }
                    showAddDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}
