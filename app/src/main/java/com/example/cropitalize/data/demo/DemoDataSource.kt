package com.example.cropitalize.data.demo

import com.example.cropitalize.core.FinancialCalculator
import com.example.cropitalize.data.model.*
import com.google.firebase.Timestamp

/**
 * Isolated offline/demo dataset used ONLY when the user explicitly selects Demo Mode
 * (e.g., before Firebase credentials are configured). Never mixed with production Firestore records.
 */
object DemoDataSource {
    const val DEMO_UID = "demo_preview_account"

    val demoProjects: List<AgriculturalProject> = listOf(
        AgriculturalProject(
            id = "demo_proj_saffron",
            title = "Highland Organic Saffron Ridge",
            cropType = "Crocus sativus (Organic Saffron)",
            cultivationAreaHectares = 14.5,
            farmingStage = "flowering",
            description = "Drip-irrigated highland saffron beds managed by partnered local growers with soil moisture telemetry.",
            fundingGoal = 60000.0,
            fundingRaised = 42500.0,
            expectedTimelineMonths = 9,
            projectedYieldNote = "Seasonal projection estimate (~12–16% gross margin target); not guaranteed.",
            status = "open",
            assignedFarmerUid = DEMO_UID,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        ),
        AgriculturalProject(
            id = "demo_proj_avocado",
            title = "Emerald Valley Hass Orchard",
            cropType = "Organic Hass Avocado",
            cultivationAreaHectares = 32.0,
            farmingStage = "vegetative",
            description = "Regenerative orchard expansion with solar micro-irrigation and integrated biological pest control.",
            fundingGoal = 95000.0,
            fundingRaised = 78000.0,
            expectedTimelineMonths = 14,
            projectedYieldNote = "Projected multi-quarter yield estimate; distributions depend on verified harvest profit.",
            status = "active",
            assignedFarmerUid = DEMO_UID,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        ),
        AgriculturalProject(
            id = "demo_proj_quinoa",
            title = "Golden Steppe Heritage Quinoa",
            cropType = "Heirloom Tri-Color Quinoa",
            cultivationAreaHectares = 24.0,
            farmingStage = "completed",
            description = "Completed organic grain cycle with verified harvest sale and 70/25/5 net profit distribution.",
            fundingGoal = 40000.0,
            fundingRaised = 40000.0,
            expectedTimelineMonths = 6,
            projectedYieldNote = "Harvest completed; see Verified Harvest Ledger for realized allocations.",
            status = "harvested",
            assignedFarmerUid = DEMO_UID,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
    )

    val demoHarvests: List<HarvestLedger> = run {
        val calc = FinancialCalculator.calculateProfitDistribution(
            harvestRevenue = 58400.0,
            projectExpenses = 16200.0,
            contractualAdjustments = 2200.0
        )
        listOf(
            HarvestLedger(
                id = "demo_harvest_1",
                projectId = "demo_proj_quinoa",
                projectTitle = "Golden Steppe Heritage Quinoa",
                harvestWeightKg = 18400.0,
                harvestRevenue = calc.harvestRevenue,
                projectExpenses = calc.projectExpenses,
                contractualAdjustments = calc.contractualAdjustments,
                netDistributableProfit = calc.netDistributableProfit,
                investorPool70 = calc.investorPool70,
                corporationShare25 = calc.corporationShare25,
                farmerIncentive5 = calc.farmerIncentive5,
                verifiedByAdminUid = "demo_admin",
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
        )
    }

    val demoMonitoring: List<FarmMonitoringRecord> = listOf(
        FarmMonitoringRecord(
            id = "demo_mon_1",
            projectId = "demo_proj_saffron",
            projectTitle = "Highland Organic Saffron Ridge",
            growthStage = "Early Flowering",
            moisturePercent = 58.4,
            healthNote = "Corm density healthy; morning drip cycle calibrated for cool night temperatures.",
            imageUrl = "",
            streamUrl = "",
            streamProtocol = StreamProtocol.NONE.wire,
            cameraStatus = "unconfigured",
            publicPreview = true,
            authorizedUids = listOf(DEMO_UID),
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        ),
        FarmMonitoringRecord(
            id = "demo_mon_2",
            projectId = "demo_proj_avocado",
            projectTitle = "Emerald Valley Hass Orchard",
            growthStage = "Canopy Expansion",
            moisturePercent = 66.2,
            healthNote = "Zero fungal stress detected; organic compost tea applied across North Block.",
            imageUrl = "",
            streamUrl = "",
            streamProtocol = StreamProtocol.HLS.wire,
            cameraStatus = "offline",
            publicPreview = true,
            authorizedUids = listOf(DEMO_UID),
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
    )

    val demoProducts: List<OrganicProduct> = listOf(
        OrganicProduct(
            id = "demo_prod_1",
            name = "Heritage Tri-Color Quinoa (5 kg)",
            category = "Grains",
            unit = "5 kg bag",
            basePrice = 34.0,
            investorDiscountPercent = 15.0,
            stockQuantity = 120,
            description = "Directly harvested from CROPITALIZE partner farms, stone-cleaned and pesticide-free.",
            available = true
        ),
        OrganicProduct(
            id = "demo_prod_2",
            name = "Raw Highland Wildflower Honeycomb",
            category = "Pantry",
            unit = "500 g jar",
            basePrice = 24.0,
            investorDiscountPercent = 12.0,
            stockQuantity = 64,
            description = "Unfiltered orchard-pollinated raw honey supporting pollinator corridors.",
            available = true
        ),
        OrganicProduct(
            id = "demo_prod_3",
            name = "Cold-Pressed Avocado Culinary Oil",
            category = "Oils",
            unit = "750 ml bottle",
            basePrice = 28.0,
            investorDiscountPercent = 10.0,
            stockQuantity = 85,
            description = "First-press organic Hass avocado oil bottled at Emerald Valley facility.",
            available = true
        )
    )

    val demoInvestments: List<InvestmentRecord> = listOf(
        InvestmentRecord(
            id = "demo_inv_1",
            investorUid = DEMO_UID,
            projectId = "demo_proj_quinoa",
            projectTitle = "Golden Steppe Heritage Quinoa",
            amount = 5000.0,
            status = "verified",
            documentUrl = "https://cropitalize.example/docs/agreement-demo-01.pdf",
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        ),
        InvestmentRecord(
            id = "demo_inv_2",
            investorUid = DEMO_UID,
            projectId = "demo_proj_saffron",
            projectTitle = "Highland Organic Saffron Ridge",
            amount = 2500.0,
            status = "pending_verification",
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
    )

    val demoTransactions: List<TransactionRecord> = listOf(
        TransactionRecord(
            id = "demo_tx_1",
            userUid = DEMO_UID,
            projectId = "demo_proj_quinoa",
            type = "investment",
            amount = 5000.0,
            status = "settled",
            referenceNote = "Verified contribution to Golden Steppe Heritage Quinoa (Sample Data)",
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        ),
        TransactionRecord(
            id = "demo_tx_2",
            userUid = DEMO_UID,
            projectId = "demo_proj_quinoa",
            type = "profit_payout",
            amount = 3500.0,
            status = "settled",
            referenceNote = "Realized 70% investor pool share from verified harvest (Sample Data)",
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
    )

    val demoPayments: List<FarmerPayment> = listOf(
        FarmerPayment(
            id = "demo_pay_1",
            recipientUid = DEMO_UID,
            projectId = "demo_proj_saffron",
            category = "monthly_salary",
            amount = 1450.0,
            periodLabel = "Current Cycle - Base Agronomist Stipend",
            status = "paid",
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        ),
        FarmerPayment(
            id = "demo_pay_2",
            recipientUid = DEMO_UID,
            projectId = "demo_proj_quinoa",
            category = "farmer_incentive",
            amount = 400.0,
            periodLabel = "Verified 5% Harvest Incentive Pool",
            status = "paid",
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
    )

    val demoFarmerRequests: List<FarmerResourceRequest> = listOf(
        FarmerResourceRequest(
            id = "demo_req_1",
            farmerUid = DEMO_UID,
            projectId = "demo_proj_saffron",
            itemType = "fertilizer",
            itemName = "OMRI Organic Vermicompost Blend",
            quantityLabel = "400 kg",
            status = "dispatched",
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
    )

    val demoResearchProjects: List<ResearchProject> = listOf(
        ResearchProject(
            id = "demo_res_1",
            studentUid = DEMO_UID,
            title = "Microbial Soil Respiration Under Drip-Irrigated Saffron",
            cropFocus = "Crocus sativus",
            methodology = "Bi-weekly soil core respiration assays paired with tensiometer moisture logs across Highland plots.",
            progressPercent = 65,
            documentationUrl = "",
            facilityRequested = true,
            approvalStatus = "approved",
            supervisorNotes = "Greenhouse Bench #4 cleared for Tuesday/Thursday sampling.",
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
    )

    val demoNotifications: List<NotificationItem> = listOf(
        NotificationItem(
            id = "demo_notif_1",
            targetUid = "ALL",
            title = "Q4 Verified Harvest Ledger Published",
            message = "Golden Steppe Heritage Quinoa net profit allocations (70/25/5) have been verified and posted.",
            category = "finance",
            createdByUid = "demo_admin",
            createdAt = Timestamp.now()
        ),
        NotificationItem(
            id = "demo_notif_2",
            targetUid = "ALL",
            title = "Demo Mode Active",
            message = "You are viewing isolated sample data. Sign in with Google and configure Firebase to sync live records.",
            category = "announcement",
            createdByUid = "demo_admin",
            createdAt = Timestamp.now()
        )
    )

    val demoSupportMessages: List<SupportMessage> = listOf(
        SupportMessage(
            id = "demo_msg_1",
            senderUid = DEMO_UID,
            senderRole = UserRole.FARMER.wire,
            subject = "Soil Sensor Calibration Request",
            body = "Requesting technician check on North Ridge tensiometer node #3.",
            adminReply = "Scheduled for Thursday morning field visit.",
            status = "answered",
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
    )
}
