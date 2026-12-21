package com.example.cropitalize.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import com.example.cropitalize.core.FinancialCalculator
import com.example.cropitalize.data.model.FarmerCategory
import com.example.cropitalize.ui.components.*
import com.example.cropitalize.ui.theme.JetBrainsMonoFamily
import com.example.cropitalize.ui.viewmodel.CropitalizeUiState

@Composable
fun FarmerOverviewScreen(
    state: CropitalizeUiState,
    onOpenLandProfile: () -> Unit,
    onOpenRequests: () -> Unit
) {
    val farmer = state.farmerProfile
    val category = FarmerCategory.fromWire(farmer?.farmerCategory)
    val totalEarned = state.payments.filter { it.status == "paid" }.sumOf { it.amount }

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
                            category.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                        )
                        StatusPill(label = farmer?.verificationStatus ?: "pending", tone = toneForStatus(farmer?.verificationStatus ?: "pending"))
                    }
                    Text(
                        FinancialCalculator.formatCurrency(totalEarned),
                        style = MaterialTheme.typography.displaySmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        if (category == FarmerCategory.CORPORATE_EMPLOYEE) {
                            "Agreed Monthly Salary: ${FinancialCalculator.formatCurrency(farmer?.monthlySalaryUsd ?: 0.0)} • Corporate Resource Support Active"
                        } else {
                            "Land Partner: ${farmer?.acreageHectares ?: 0.0} ha • Realized Profit Share + 5% Harvest Incentives"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = onOpenLandProfile, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("Land Docs")
                        }
                        FilledTonalButton(onClick = onOpenRequests, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("Request Inputs")
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Assigned Agricultural Projects", subtitle = "Cultivation stage & harvest status")
        }

        val assigned = state.projects.filter {
            it.assignedFarmerUid == state.currentUserId || state.isDemoMode
        }
        if (assigned.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Agriculture,
                    title = "No Assigned Projects Yet",
                    description = "Once your land/profile is verified, administrators assign active farm blocks here."
                )
            }
        } else {
            items(assigned, key = { it.id }) { proj ->
                Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(proj.title, style = MaterialTheme.typography.titleMedium)
                            StatusPill(label = proj.farmingStage, tone = toneForStatus(proj.farmingStage))
                        }
                        Text("${proj.cropType} • ${proj.cultivationAreaHectares} hectares", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Recent Harvest Records", subtitle = "Verified harvest weight and 5% farmer incentive pool")
        }
        items(state.harvests, key = { it.id }) { h ->
            Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(h.projectTitle, style = MaterialTheme.typography.titleSmall)
                        Text("${h.harvestWeightKg} kg harvested", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        "5% Pool: ${FinancialCalculator.formatCurrency(h.farmerIncentive5)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = JetBrainsMonoFamily,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun FarmerLandProfileScreen(
    state: CropitalizeUiState,
    onSaveProfile: (String, FarmerCategory, String, Double, String, Uri?) -> Unit
) {
    val farmer = state.farmerProfile
    var name by remember(farmer) { mutableStateOf(farmer?.displayName ?: state.userAccount?.displayName.orEmpty()) }
    var category by remember(farmer) { mutableStateOf(FarmerCategory.fromWire(farmer?.farmerCategory)) }
    var location by remember(farmer) { mutableStateOf(farmer?.landLocation.orEmpty()) }
    var acreage by remember(farmer) { mutableStateOf((farmer?.acreageHectares ?: 5.0).toString()) }
    var soil by remember(farmer) { mutableStateOf(farmer?.soilType.orEmpty()) }
    var selectedDocUri by remember { mutableStateOf<Uri?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) selectedDocUri = uri
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Farmer & Land Verification",
                subtitle = "Update category, land coordinates, and verification documents"
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FarmerCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }
        item {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Farmer Name") }, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Land Location / Region") }, modifier = Modifier.fillMaxWidth())
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = acreage, onValueChange = { acreage = it }, label = { Text("Hectares") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = soil, onValueChange = { soil = it }, label = { Text("Soil Type") }, modifier = Modifier.weight(1f))
            }
        }
        item {
            OutlinedButton(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    when {
                        selectedDocUri != null -> "Verification Photo Selected"
                        !farmer?.verificationDocUrl.isNullOrBlank() -> "Replace Verification Photo"
                        else -> "Attach Land / ID Document Photo (Photo Picker)"
                    }
                )
            }
        }
        item {
            Button(
                onClick = {
                    onSaveProfile(name, category, location, acreage.toDoubleOrNull() ?: 0.0, soil, selectedDocUri)
                },
                enabled = !state.busy,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(if (state.busy) "Saving..." else "Save & Submit for Verification")
            }
        }
    }
}

@Composable
fun FarmerInputsAndPayScreen(
    state: CropitalizeUiState,
    onSubmitRequest: (String, String, String, String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var itemType by remember { mutableStateOf("seeds") }
    var itemName by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("") }
    val types = listOf("seeds", "fertilizer", "equipment", "irrigation")

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Input Requests") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Payment History") })
        }

        if (selectedTab == 0) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Request Agricultural Inputs", style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                types.forEach { t ->
                                    FilterChip(
                                        selected = itemType == t,
                                        onClick = { itemType = t },
                                        label = { Text(t.replaceFirstChar { it.uppercase() }) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                            OutlinedTextField(value = itemName, onValueChange = { itemName = it }, label = { Text("Item Name (e.g., Organic NPK Blend)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("Quantity (e.g., 250 kg or 2 units)") }, modifier = Modifier.fillMaxWidth())
                            Button(
                                onClick = {
                                    if (itemName.isNotBlank() && qty.isNotBlank()) {
                                        onSubmitRequest(itemType, itemName, qty, state.projects.firstOrNull()?.id.orEmpty())
                                        itemName = ""
                                        qty = ""
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Text("Submit Input Request")
                            }
                        }
                    }
                }
                items(state.farmerRequests, key = { it.id }) { req ->
                    Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(req.itemName, style = MaterialTheme.typography.titleSmall)
                                Text("${req.itemType.uppercase()} • ${req.quantityLabel}", style = MaterialTheme.typography.bodySmall)
                            }
                            StatusPill(label = req.status, tone = toneForStatus(req.status))
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.payments.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Payments,
                            title = "No Payments Recorded Yet",
                            description = "Monthly corporate salaries, partnership profit shares, and 5% harvest incentives appear here."
                        )
                    }
                } else {
                    items(state.payments, key = { it.id }) { pay ->
                        Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pay.periodLabel, style = MaterialTheme.typography.titleSmall)
                                    Text(pay.category.replace('_', ' ').uppercase(), style = MaterialTheme.typography.labelSmall)
                                    Text(FinancialCalculator.formatCurrency(pay.amount), style = MaterialTheme.typography.titleMedium, fontFamily = JetBrainsMonoFamily)
                                }
                                StatusPill(label = pay.status, tone = toneForStatus(pay.status))
                            }
                        }
                    }
                }
            }
        }
    }
}
