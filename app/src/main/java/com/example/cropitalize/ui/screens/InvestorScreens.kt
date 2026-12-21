package com.example.cropitalize.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.cropitalize.core.FinancialCalculator
import com.example.cropitalize.data.model.*
import com.example.cropitalize.ui.components.*
import com.example.cropitalize.ui.theme.HarvestGold
import com.example.cropitalize.ui.theme.JetBrainsMonoFamily
import com.example.cropitalize.ui.viewmodel.CropitalizeUiState

@Composable
fun InvestorOverviewScreen(
    state: CropitalizeUiState,
    onBrowseProjects: () -> Unit,
    onOpenMonitoring: () -> Unit,
    onOpenMarketplace: () -> Unit
) {
    val verifiedInvested = state.investments.filter { it.status == "verified" }.sumOf { it.amount }
    val pendingInvested = state.investments.filter { it.status == "pending_verification" }.sumOf { it.amount }
    val totalRealized = state.harvests.sumOf { it.investorPool70 }
    val latestHarvest = state.harvests.firstOrNull()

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
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Investor Portfolio",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                        )
                        StatusPill(
                            label = state.investorProfile?.portfolioTier ?: "standard",
                            tone = StatusTone.WARNING
                        )
                    }
                    Text(
                        FinancialCalculator.formatCurrency(verifiedInvested + pendingInvested),
                        style = MaterialTheme.typography.displaySmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        "Verified: ${FinancialCalculator.formatCurrency(verifiedInvested)}  •  Pending verification: ${FinancialCalculator.formatCurrency(pendingInvested)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = onBrowseProjects, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("Invest")
                        }
                        FilledTonalButton(onClick = onOpenMonitoring, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("Farm Feeds")
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricCard(
                    title = "Verified 70% Pool",
                    value = FinancialCalculator.formatCurrency(totalRealized),
                    subtitle = "Realized harvest payouts",
                    icon = Icons.Rounded.AccountBalanceWallet,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Produce Discount",
                    value = "${(state.investorProfile?.discountRatePercent ?: 10.0).toInt()}% OFF",
                    subtitle = "Direct organic store perk",
                    icon = Icons.Rounded.LocalOffer,
                    accentColor = HarvestGold,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (latestHarvest != null) {
            item {
                ProfitDistributionCard(
                    investorPool70 = latestHarvest.investorPool70,
                    corporationShare25 = latestHarvest.corporationShare25,
                    farmerIncentive5 = latestHarvest.farmerIncentive5,
                    netDistributableProfit = latestHarvest.netDistributableProfit
                )
            }
        }

        item {
            FinancialDisclaimerBanner(
                "CROPITALIZE never guarantees returns. Projected harvest notes are non-binding agricultural estimates; allocations apply strictly to verified net distributable profits (70% Investors / 25% Corporation / 5% Farmer Incentives)."
            )
        }

        item {
            SectionHeader(
                title = "Your Contributions",
                subtitle = "Tracked investments and verification status",
                actionLabel = "Store",
                onAction = onOpenMarketplace
            )
        }

        if (state.investments.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Spa,
                    title = "No Contributions Yet",
                    description = "Explore open farming projects to submit your first agricultural contribution."
                )
            }
        } else {
            items(state.investments, key = { it.id }) { inv ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(inv.projectTitle, style = MaterialTheme.typography.titleSmall)
                            Text(
                                FinancialCalculator.formatCurrency(inv.amount),
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = JetBrainsMonoFamily
                            )
                            if (inv.documentUrl.isNotBlank()) {
                                Text(
                                    "Agreement Document Attached",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        StatusPill(label = inv.status, tone = toneForStatus(inv.status))
                    }
                }
            }
        }
    }
}

@Composable
fun InvestorProjectsScreen(
    state: CropitalizeUiState,
    onInvest: (AgriculturalProject, Double) -> Unit
) {
    var selectedProject by remember { mutableStateOf<AgriculturalProject?>(null) }
    var amountText by remember { mutableStateOf("1000") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Agricultural Projects",
                subtitle = "Crop types, acreage, farming stages, and transparent funding status"
            )
        }

        if (state.projects.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Eco,
                    title = "No Active Projects",
                    description = "Projects published by CROPITALIZE administrators will appear here."
                )
            }
        } else {
            items(state.projects, key = { it.id }) { project ->
                val progress = if (project.fundingGoal > 0) (project.fundingRaised / project.fundingGoal).toFloat().coerceIn(0f, 1f) else 0f
                Card(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(project.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${project.cropType} • ${project.cultivationAreaHectares} ha",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(label = project.farmingStage, tone = toneForStatus(project.farmingStage))
                        }

                        Text(project.description, style = MaterialTheme.typography.bodySmall)

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(6.dp))
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                "${FinancialCalculator.formatCurrency(project.fundingRaised)} / ${FinancialCalculator.formatCurrency(project.fundingGoal)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = JetBrainsMonoFamily
                            )
                            Text("${project.expectedTimelineMonths} mo cycle", style = MaterialTheme.typography.labelSmall)
                        }

                        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                            Text(
                                "Projection (Not Guaranteed): ${project.projectedYieldNote}",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }

                        Button(
                            onClick = {
                                amountText = "1000"
                                selectedProject = project
                            },
                            enabled = project.status == "open" || project.status == "active",
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.AddCard, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (project.status == "harvested" || project.status == "closed") "Funding Closed" else "Contribute to Project")
                        }
                    }
                }
            }
        }
    }

    selectedProject?.let { proj ->
        AlertDialog(
            onDismissRequest = { selectedProject = null },
            title = { Text("Contribute to ${proj.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Contributions are recorded as Pending Verification until settled by an administrator. Projected yields are never guaranteed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Contribution Amount (USD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (amt > 0) {
                        onInvest(proj, amt)
                        selectedProject = null
                    }
                }) { Text("Submit") }
            },
            dismissButton = {
                TextButton(onClick = { selectedProject = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun InvestorMarketAndLedgerScreen(
    state: CropitalizeUiState,
    onPurchaseProduct: (OrganicProduct, Int, Double) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val investorDiscountEligible = (state.investorProfile?.discountRatePercent ?: 0.0) > 0.0 ||
        UserRole.fromWire(state.userAccount?.role) == UserRole.INVESTOR

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Organic Store") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("P&L Ledgers") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Transactions") })
        }

        when (selectedTab) {
            0 -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Image(
                        painter = painterResource(R.drawable.img_cropitalize_organic),
                        contentDescription = "Fresh organic produce",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(18.dp))
                    )
                }
                items(state.products, key = { it.id }) { prod ->
                    val discounted = FinancialCalculator.calculateDiscountedProductPrice(
                        basePrice = prod.basePrice,
                        discountPercent = prod.investorDiscountPercent,
                        isInvestorEligible = investorDiscountEligible
                    )
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(prod.name, style = MaterialTheme.typography.titleMedium)
                                    Text("${prod.category} • ${prod.unit}", style = MaterialTheme.typography.bodySmall)
                                }
                                StatusPill(label = "${prod.investorDiscountPercent.toInt()}% Investor Off", tone = StatusTone.SUCCESS)
                            }
                            Text(prod.description, style = MaterialTheme.typography.bodySmall)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        FinancialCalculator.formatCurrency(discounted),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        "Standard: ${FinancialCalculator.formatCurrency(prod.basePrice)}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Button(
                                    onClick = { onPurchaseProduct(prod, 1, discounted) },
                                    enabled = prod.available && prod.stockQuantity > 0,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Order 1")
                                }
                            }
                        }
                    }
                }
            }
            1 -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.harvests.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.ReceiptLong,
                            title = "No Verified Harvest Ledgers Yet",
                            description = "Harvest revenue, expenses, and 70/25/5 net allocations appear once verified by administrators."
                        )
                    }
                } else {
                    items(state.harvests, key = { it.id }) { h ->
                        Card(shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(h.projectTitle, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Harvest: ${h.harvestWeightKg} kg  •  Revenue: ${FinancialCalculator.formatCurrency(h.harvestRevenue)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    "Expenses: ${FinancialCalculator.formatCurrency(h.projectExpenses)}  •  Adjustments: ${FinancialCalculator.formatCurrency(h.contractualAdjustments)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                ProfitDistributionCard(
                                    investorPool70 = h.investorPool70,
                                    corporationShare25 = h.corporationShare25,
                                    farmerIncentive5 = h.farmerIncentive5,
                                    netDistributableProfit = h.netDistributableProfit
                                )
                            }
                        }
                    }
                }
            }
            else -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.transactions.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.SwapHoriz,
                            title = "No Transactions Recorded",
                            description = "Your investments, profit distributions, and produce purchases appear here."
                        )
                    }
                } else {
                    items(state.transactions, key = { it.id }) { tx ->
                        Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(tx.type.replace('_', ' ').uppercase(), style = MaterialTheme.typography.labelSmall)
                                    Text(tx.referenceNote, style = MaterialTheme.typography.bodySmall)
                                    Text(FinancialCalculator.formatCurrency(tx.amount), style = MaterialTheme.typography.titleMedium, fontFamily = JetBrainsMonoFamily)
                                }
                                StatusPill(label = tx.status, tone = toneForStatus(tx.status))
                            }
                        }
                    }
                }
            }
        }
    }
}
