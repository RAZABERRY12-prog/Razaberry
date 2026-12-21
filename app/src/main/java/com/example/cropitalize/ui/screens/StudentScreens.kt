package com.example.cropitalize.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.unit.dp
import com.example.cropitalize.ui.components.*
import com.example.cropitalize.ui.viewmodel.CropitalizeUiState

@Composable
fun StudentOverviewScreen(
    state: CropitalizeUiState,
    onOpenResearch: () -> Unit,
    onOpenLibrary: () -> Unit
) {
    val profile = state.studentProfile

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            profile?.university ?: "Agricultural Research Fellow",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        StatusPill(
                            label = "Facility: ${profile?.facilityAccessStatus ?: "not_requested"}",
                            tone = toneForStatus(profile?.facilityAccessStatus ?: "not_requested")
                        )
                    }
                    Text(
                        "${profile?.program ?: "Crop Science"} • Year ${profile?.yearOfStudy ?: 1}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = onOpenResearch, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("My Research")
                        }
                        FilledTonalButton(onClick = onOpenLibrary, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("Crop Library")
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Active Research Progress", subtitle = "Track milestones & supervisor reviews")
        }
        if (state.researchProjects.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Biotech,
                    title = "No Research Proposals Yet",
                    description = "Submit an agricultural research study and request field or laboratory facility access."
                )
            }
        } else {
            items(state.researchProjects, key = { it.id }) { res ->
                Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(res.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            StatusPill(label = res.approvalStatus, tone = toneForStatus(res.approvalStatus))
                        }
                        Text("Crop Focus: ${res.cropFocus}", style = MaterialTheme.typography.bodySmall)
                        LinearProgressIndicator(progress = { res.progressPercent / 100f }, modifier = Modifier.fillMaxWidth())
                        Text("Progress: ${res.progressPercent}%", style = MaterialTheme.typography.labelSmall)
                        if (res.supervisorNotes.isNotBlank()) {
                            Text("Supervisor: ${res.supervisorNotes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudentResearchScreen(
    state: CropitalizeUiState,
    onSubmitResearch: (String, String, String, Int, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var crop by remember { mutableStateOf("") }
    var methodology by remember { mutableStateOf("") }
    var progress by remember { mutableFloatStateOf(20f) }
    var requestFacility by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Submit Research & Facility Request", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Research Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = crop, onValueChange = { crop = it }, label = { Text("Crop Focus") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = methodology, onValueChange = { methodology = it }, label = { Text("Methodology & Hypothesis") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Text("Current Progress: ${progress.toInt()}%", style = MaterialTheme.typography.labelMedium)
                    Slider(value = progress, onValueChange = { progress = it }, valueRange = 0f..100f)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Request Research Facility Access", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = requestFacility, onCheckedChange = { requestFacility = it })
                    }
                    Button(
                        onClick = {
                            if (title.isNotBlank() && crop.isNotBlank()) {
                                onSubmitResearch(title, crop, methodology, progress.toInt(), requestFacility)
                                title = ""
                                crop = ""
                                methodology = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("Submit Proposal")
                    }
                }
            }
        }
        items(state.researchProjects, key = { it.id }) { res ->
            Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(res.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        StatusPill(label = res.approvalStatus, tone = toneForStatus(res.approvalStatus))
                    }
                    Text(res.methodology, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun StudentLibraryScreen() {
    val modules = remember {
        listOf(
            Triple("Precision Drip Irrigation Protocols", "Soil Moisture & Evapotranspiration", "Maintain root-zone moisture between 55%–68% during flowering to prevent corm rot while maximizing nutrient uptake."),
            Triple("Organic Compost Tea & Rhizosphere Health", "Biological Soil Amendment", "Aerated vermicompost extracts boost beneficial mycorrhizal colonization in regenerative orchards."),
            Triple("Harvest Moisture Grading & Post-Harvest Storage", "Quality Assurance", "Standardized drying curves and cold-chain humidity thresholds for heritage grains and saffron.")
        )
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(title = "Crop Research Documentation", subtitle = "Field guides & sustainable agronomy resources")
        }
        items(modules) { (title, topic, summary) ->
            Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(label = topic, tone = StatusTone.INFO)
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
