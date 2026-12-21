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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.cropitalize.core.FinancialCalculator
import com.example.cropitalize.data.model.*
import com.example.cropitalize.ui.components.*
import com.example.cropitalize.ui.theme.HarvestGold
import com.example.cropitalize.ui.theme.JetBrainsMonoFamily
import com.example.cropitalize.ui.viewmodel.CropitalizeUiState

@Composable
fun AdminOverviewScreen(
    state: CropitalizeUiState,
    onOpenApprovals: () -> Unit,
    onOpenOperations: () -> Unit,
    onPublishAnnouncement: (String, String) -> Unit
) {
    val pendingFarmers = state.adminFarmers.count { it.verificationStatus == "pending" }
    val pendingStudents = state.adminStudents.count { it.facilityAccessStatus == "pending" }
    val pendingInvestments = state.investments.count { it.status == "pending_verification" }
    val pendingRequests = state.farmerRequests.count { it.status == "pending" }
    val totalPending = pendingFarmers + pendingStudents + pendingInvestments + pendingRequests

    val totalRevenue = state.harvests.sumOf { it.harvestRevenue }
    val totalNetProfit = state.harvests.sumOf { it.netDistributableProfit }
    val totalInvestorPool = state.harvests.sumOf { it.investorPool70 }
    val totalCorpShare = state.harvests.sumOf { it.corporationShare25 }
    val totalFarmerIncentive = state.harvests.sumOf { it.farmerIncentive5 }

    var showAnnouncementDialog by remember { mutableStateOf(false) }
    var notifTitle by remember { mutableStateOf("") }
    var notifBody by remember { mutableStateOf("") }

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
                            "CROPITALIZE Admin Command",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        StatusPill(label = "$totalPending Pending", tone = if (totalPending > 0) StatusTone.WARNING else StatusTone.SUCCESS)
                    }
                    Text(
                        FinancialCalculator.formatCurrency(totalNetProfit),
                        style = MaterialTheme.typography.displaySmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        "Cumulative verified net distributable profit across ${state.harvests.size} harvest ledger(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.86f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = onOpenApprovals,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text("Approvals ($totalPending)")
                        }
                        FilledTonalButton(
                            onClick = onOpenOperations,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text("Manage Farms")
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricCard(
                    title = "Active Projects",
                    value = state.projects.size.toString(),
                    subtitle = "${state.monitoring.count { it.cameraStatus == "online" }} live camera(s)",
                    icon = Icons.Rounded.Eco,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Harvest Revenue",
                    value = FinancialCalculator.formatCurrency(totalRevenue),
                    subtitle = "Verified gross crop sales",
                    icon = Icons.Rounded.Insights,
                    accentColor = HarvestGold,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (totalNetProfit > 0) {
            item {
                ProfitDistributionCard(
                    investorPool70 = totalInvestorPool,
                    corporationShare25 = totalCorpShare,
                    farmerIncentive5 = totalFarmerIncentive,
                    netDistributableProfit = totalNetProfit
                )
            }
        }

        item {
            Card(shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = "Platform Announcements",
                        subtitle = "Broadcast harvest, payout, or policy updates to users"
                    )
                    Button(
                        onClick = { showAnnouncementDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_announcement_btn")
                    ) {
                        Icon(Icons.Rounded.Campaign, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Publish Announcement")
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Approval Queue Snapshot",
                subtitle = "$pendingFarmers farmers • $pendingStudents students • $pendingInvestments investments • $pendingRequests input requests"
            )
        }
    }

    if (showAnnouncementDialog) {
        AlertDialog(
            onDismissRequest = { showAnnouncementDialog = false },
            title = { Text("Publish Platform Announcement") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = notifTitle,
                        onValueChange = { notifTitle = it },
                        label = { Text("Headline") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notifBody,
                        onValueChange = { notifBody = it },
                        label = { Text("Message") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (notifTitle.isNotBlank() && notifBody.isNotBlank()) {
                        onPublishAnnouncement(notifTitle, notifBody)
                        notifTitle = ""
                        notifBody = ""
                        showAnnouncementDialog = false
                    }
                }) { Text("Publish") }
            },
            dismissButton = {
                TextButton(onClick = { showAnnouncementDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun AdminApprovalsScreen(
    state: CropitalizeUiState,
    onApproveFarmer: (String, String) -> Unit,
    onApproveStudent: (String, String) -> Unit,
    onUpdateInvestment: (String, String) -> Unit,
    onUpdateResourceRequest: (String, String) -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(selectedTabIndex = tab, edgePadding = 12.dp) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Farmers (${state.adminFarmers.size})") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Students (${state.adminStudents.size})") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Investments (${state.investments.size})") })
            Tab(selected = tab == 3, onClick = { tab = 3 }, text = { Text("Requests (${state.farmerRequests.size})") })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (tab) {
                0 -> {
                    if (state.adminFarmers.isEmpty()) {
                        item {
                            EmptyStateCard(Icons.Rounded.Agriculture, "No Farmer Registrations", "Submitted farmer profiles appear here.")
                        }
                    } else {
                        items(state.adminFarmers, key = { it.userId }) { f ->
                            Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(f.displayName, style = MaterialTheme.typography.titleMedium)
                                            Text("${FarmerCategory.fromWire(f.farmerCategory).label} • ${f.acreageHectares} ha", style = MaterialTheme.typography.bodySmall)
                                            Text(f.landLocation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        StatusPill(f.verificationStatus, toneForStatus(f.verificationStatus))
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onApproveFarmer(f.userId, "approved") },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) { Text("Approve") }
                                        OutlinedButton(
                                            onClick = { onApproveFarmer(f.userId, "rejected") },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) { Text("Reject") }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (state.adminStudents.isEmpty()) {
                        item {
                            EmptyStateCard(Icons.Rounded.School, "No Student Profiles", "Agricultural student access requests appear here.")
                        }
                    } else {
                        items(state.adminStudents, key = { it.userId }) { s ->
                            Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(s.displayName, style = MaterialTheme.typography.titleMedium)
                                            Text("${s.university} • ${s.program}", style = MaterialTheme.typography.bodySmall)
                                            Text(s.researchInterest, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        StatusPill(s.facilityAccessStatus, toneForStatus(s.facilityAccessStatus))
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onApproveStudent(s.userId, "approved") },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) { Text("Grant Access") }
                                        OutlinedButton(
                                            onClick = { onApproveStudent(s.userId, "rejected") },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) { Text("Deny") }
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    if (state.investments.isEmpty()) {
                        item {
                            EmptyStateCard(Icons.Rounded.AccountBalance, "No Investment Contributions", "Investor pledges pending verification appear here.")
                        }
                    } else {
                        items(state.investments, key = { it.id }) { inv ->
                            Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(inv.projectTitle, style = MaterialTheme.typography.titleSmall)
                                            Text(FinancialCalculator.formatCurrency(inv.amount), style = MaterialTheme.typography.titleMedium, fontFamily = JetBrainsMonoFamily)
                                        }
                                        StatusPill(inv.status, toneForStatus(inv.status))
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onUpdateInvestment(inv.id, "verified") },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) { Text("Verify") }
                                        OutlinedButton(
                                            onClick = { onUpdateInvestment(inv.id, "rejected") },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) { Text("Reject") }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (state.farmerRequests.isEmpty()) {
                        item {
                            EmptyStateCard(Icons.Rounded.LocalShipping, "No Input Requests", "Farmer requests for seeds, fertilizers, and equipment appear here.")
                        }
                    } else {
                        items(state.farmerRequests, key = { it.id }) { req ->
                            Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(req.itemName, style = MaterialTheme.typography.titleSmall)
                                            Text("${req.itemType.uppercase()} • ${req.quantityLabel}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        StatusPill(req.status, toneForStatus(req.status))
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onUpdateResourceRequest(req.id, "dispatched") },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) { Text("Dispatch") }
                                        OutlinedButton(
                                            onClick = { onUpdateResourceRequest(req.id, "delivered") },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) { Text("Delivered") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminOperationsScreen(
    state: CropitalizeUiState,
    onCreateProject: (String, String, Double, String, String, Double, Int, String) -> Unit,
    onRecordHarvest: (AgriculturalProject, Double, Double, Double, Double) -> Unit,
    onConfigureStream: (AgriculturalProject, String, Double, String, StreamProtocol, String) -> Unit,
    onCreateProduct: (String, String, String, Double, Double, Int, String) -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(selectedTabIndex = tab, edgePadding = 12.dp) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Projects") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Harvest 70/25/5") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Cameras") })
            Tab(selected = tab == 3, onClick = { tab = 3 }, text = { Text("Organic Store") })
        }

        when (tab) {
            0 -> AdminProjectsTab(state, onCreateProject)
            1 -> AdminHarvestTab(state, onRecordHarvest)
            2 -> AdminCameraConfigTab(state, onConfigureStream)
            else -> AdminStoreTab(state, onCreateProduct)
        }
    }
}

@Composable
private fun AdminProjectsTab(
    state: CropitalizeUiState,
    onCreateProject: (String, String, Double, String, String, Double, Int, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var crop by remember { mutableStateOf("") }
    var area by remember { mutableStateOf("10.0") }
    var stage by remember { mutableStateOf("seeding") }
    var desc by remember { mutableStateOf("") }
    var goal by remember { mutableStateOf("25000") }
    var months by remember { mutableStateOf("8") }
    var note by remember { mutableStateOf("Projected seasonal estimate only; returns are not guaranteed.") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Publish New Agricultural Project", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Project Title") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = crop, onValueChange = { crop = it }, label = { Text("Crop Type") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = area, onValueChange = { area = it }, label = { Text("Hectares") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = goal, onValueChange = { goal = it }, label = { Text("Funding Goal ($)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = months, onValueChange = { months = it }, label = { Text("Cycle (Months)") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = stage, onValueChange = { stage = it }, label = { Text("Farming Stage") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Project Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Projection Disclaimer Note") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            if (title.isNotBlank() && crop.isNotBlank()) {
                                onCreateProject(
                                    title,
                                    crop,
                                    area.toDoubleOrNull() ?: 5.0,
                                    stage,
                                    desc,
                                    goal.toDoubleOrNull() ?: 10000.0,
                                    months.toIntOrNull() ?: 6,
                                    note
                                )
                                title = ""
                                crop = ""
                                desc = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("Create Project")
                    }
                }
            }
        }
        items(state.projects, key = { it.id }) { proj ->
            Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(proj.title, style = MaterialTheme.typography.titleSmall)
                        Text("${proj.cropType} • ${proj.cultivationAreaHectares} ha", style = MaterialTheme.typography.bodySmall)
                    }
                    StatusPill(proj.farmingStage, toneForStatus(proj.farmingStage))
                }
            }
        }
    }
}

@Composable
private fun AdminHarvestTab(
    state: CropitalizeUiState,
    onRecordHarvest: (AgriculturalProject, Double, Double, Double, Double) -> Unit
) {
    val selectedProject = state.projects.firstOrNull()
    var weight by remember { mutableStateOf("1200") }
    var revenue by remember { mutableStateOf("18000") }
    var expenses by remember { mutableStateOf("7200") }
    var adjustments by remember { mutableStateOf("800") }

    val preview = FinancialCalculator.calculateProfitDistribution(
        harvestRevenue = revenue.toDoubleOrNull() ?: 0.0,
        projectExpenses = expenses.toDoubleOrNull() ?: 0.0,
        contractualAdjustments = adjustments.toDoubleOrNull() ?: 0.0
    )

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Verify Harvest & Distribute Net Profit", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Project: ${selectedProject?.title ?: "Create a project first"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = weight, onValueChange = { weight = it }, label = { Text("Weight (kg)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = revenue, onValueChange = { revenue = it }, label = { Text("Revenue ($)") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = expenses, onValueChange = { expenses = it }, label = { Text("Expenses ($)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = adjustments, onValueChange = { adjustments = it }, label = { Text("Adjustments ($)") }, modifier = Modifier.weight(1f))
                    }
                    ProfitDistributionCard(
                        investorPool70 = preview.investorPool70,
                        corporationShare25 = preview.corporationShare25,
                        farmerIncentive5 = preview.farmerIncentive5,
                        netDistributableProfit = preview.netDistributableProfit
                    )
                    Button(
                        onClick = {
                            if (selectedProject != null) {
                                onRecordHarvest(
                                    selectedProject,
                                    weight.toDoubleOrNull() ?: 0.0,
                                    revenue.toDoubleOrNull() ?: 0.0,
                                    expenses.toDoubleOrNull() ?: 0.0,
                                    adjustments.toDoubleOrNull() ?: 0.0
                                )
                            }
                        },
                        enabled = selectedProject != null,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("Record Verified Harvest Ledger")
                    }
                }
            }
        }
        items(state.harvests, key = { it.id }) { h ->
            ProfitDistributionCard(
                investorPool70 = h.investorPool70,
                corporationShare25 = h.corporationShare25,
                farmerIncentive5 = h.farmerIncentive5,
                netDistributableProfit = h.netDistributableProfit
            )
        }
    }
}

@Composable
private fun AdminCameraConfigTab(
    state: CropitalizeUiState,
    onConfigureStream: (AgriculturalProject, String, Double, String, StreamProtocol, String) -> Unit
) {
    val selectedProject = state.projects.firstOrNull()
    var growthStage by remember { mutableStateOf("Flowering Stage") }
    var moisture by remember { mutableStateOf("62.5") }
    var healthNote by remember { mutableStateOf("Healthy canopy coverage; drip lines balanced.") }
    var protocol by remember { mutableStateOf(StreamProtocol.HLS) }
    var streamUrl by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Configure Field Monitoring & Live Camera", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Target Project: ${selectedProject?.title ?: "No project found"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StreamProtocol.entries.forEach { proto ->
                            FilterChip(
                                selected = protocol == proto,
                                onClick = { protocol = proto },
                                label = { Text(proto.wire) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = streamUrl,
                        onValueChange = { streamUrl = it },
                        label = { Text("HLS (.m3u8) or WebRTC Gateway URL (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = growthStage, onValueChange = { growthStage = it }, label = { Text("Growth Stage") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = moisture, onValueChange = { moisture = it }, label = { Text("Moisture %") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = healthNote, onValueChange = { healthNote = it }, label = { Text("Agronomy Health Note") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            if (selectedProject != null) {
                                onConfigureStream(
                                    selectedProject,
                                    growthStage,
                                    moisture.toDoubleOrNull() ?: 60.0,
                                    healthNote,
                                    protocol,
                                    streamUrl
                                )
                            }
                        },
                        enabled = selectedProject != null,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("Save Monitoring & Camera Config")
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminStoreTab(
    state: CropitalizeUiState,
    onCreateProduct: (String, String, String, Double, Double, Int, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Produce") }
    var unit by remember { mutableStateOf("1 kg pack") }
    var price by remember { mutableStateOf("18.0") }
    var discount by remember { mutableStateOf("15.0") }
    var stock by remember { mutableStateOf("50") }
    var desc by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("List Organic Product", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Product Name") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Base Price ($)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = discount, onValueChange = { discount = it }, label = { Text("Investor % Off") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = stock, onValueChange = { stock = it }, label = { Text("Stock") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                onCreateProduct(
                                    name,
                                    category,
                                    unit,
                                    price.toDoubleOrNull() ?: 10.0,
                                    discount.toDoubleOrNull() ?: 10.0,
                                    stock.toIntOrNull() ?: 25,
                                    desc
                                )
                                name = ""
                                desc = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("Add Product to Store")
                    }
                }
            }
        }
        items(state.products, key = { it.id }) { prod ->
            Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(prod.name, style = MaterialTheme.typography.titleSmall)
                        Text("${prod.unit} • Stock ${prod.stockQuantity}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(FinancialCalculator.formatCurrency(prod.basePrice), fontFamily = JetBrainsMonoFamily)
                }
            }
        }
    }
}
