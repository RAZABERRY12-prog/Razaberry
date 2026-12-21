package com.example.cropitalize.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val wire: String, val label: String) {
    INVESTOR("investor", "Investor"),
    FARMER("farmer", "Farmer"),
    STUDENT("student", "Agricultural Student"),
    ADMIN("admin", "Administrator");

    companion object {
        fun fromWire(value: String?): UserRole =
            entries.firstOrNull { it.wire.equals(value, ignoreCase = true) } ?: INVESTOR
    }
}

enum class FarmerCategory(val wire: String, val label: String) {
    CORPORATE_EMPLOYEE("corporate_employee", "Corporate Salaried Farmer"),
    LAND_PARTNER("land_partner", "Land-Owning Partner");

    companion object {
        fun fromWire(value: String?): FarmerCategory =
            entries.firstOrNull { it.wire.equals(value, ignoreCase = true) } ?: LAND_PARTNER
    }
}

enum class StreamProtocol(val wire: String, val label: String) {
    NONE("NONE", "Not Connected"),
    HLS("HLS", "HLS Live Stream"),
    WEBRTC("WEBRTC", "WebRTC Gateway");

    companion object {
        fun fromWire(value: String?): StreamProtocol =
            entries.firstOrNull { it.wire.equals(value, ignoreCase = true) } ?: NONE
    }
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = UserRole.INVESTOR.wire,
    val accountStatus: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InvestorProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val portfolioTier: String = "standard",
    val totalInvested: Double = 0.0,
    val realizedReturns: Double = 0.0,
    val discountRatePercent: Double = 10.0,
    val kycStatus: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FarmerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val farmerCategory: String = FarmerCategory.LAND_PARTNER.wire,
    val landLocation: String = "",
    val acreageHectares: Double = 0.0,
    val soilType: String = "",
    val verificationDocUrl: String = "",
    val verificationStatus: String = "pending",
    val monthlySalaryUsd: Double = 0.0,
    val profitSharePercent: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudentProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val university: String = "",
    val program: String = "",
    val yearOfStudy: Int = 1,
    val researchInterest: String = "",
    val facilityAccessStatus: String = "not_requested",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AgriculturalProject(
    @DocumentId val id: String = "",
    val title: String = "",
    val cropType: String = "",
    val cultivationAreaHectares: Double = 0.0,
    val farmingStage: String = "seeding",
    val description: String = "",
    val fundingGoal: Double = 0.0,
    val fundingRaised: Double = 0.0,
    val expectedTimelineMonths: Int = 6,
    val projectedYieldNote: String = "Projected seasonal estimate only; returns are not guaranteed.",
    val status: String = "open",
    val assignedFarmerUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InvestmentRecord(
    @DocumentId val id: String = "",
    val investorUid: String = "",
    val projectId: String = "",
    val projectTitle: String = "",
    val amount: Double = 0.0,
    val status: String = "pending_verification",
    val documentUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FarmMonitoringRecord(
    @DocumentId val id: String = "",
    val projectId: String = "",
    val projectTitle: String = "",
    val growthStage: String = "",
    val moisturePercent: Double = 0.0,
    val healthNote: String = "",
    val imageUrl: String = "",
    val streamUrl: String = "",
    val streamProtocol: String = "NONE",
    val cameraStatus: String = "unconfigured",
    val publicPreview: Boolean = true,
    val authorizedUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HarvestLedger(
    @DocumentId val id: String = "",
    val projectId: String = "",
    val projectTitle: String = "",
    val harvestWeightKg: Double = 0.0,
    val harvestRevenue: Double = 0.0,
    val projectExpenses: Double = 0.0,
    val contractualAdjustments: Double = 0.0,
    val netDistributableProfit: Double = 0.0,
    val investorPool70: Double = 0.0,
    val corporationShare25: Double = 0.0,
    val farmerIncentive5: Double = 0.0,
    val verifiedByAdminUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TransactionRecord(
    @DocumentId val id: String = "",
    val userUid: String = "",
    val projectId: String = "",
    val type: String = "investment",
    val amount: Double = 0.0,
    val status: String = "pending_verification",
    val referenceNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FarmerPayment(
    @DocumentId val id: String = "",
    val recipientUid: String = "",
    val projectId: String = "",
    val category: String = "monthly_salary",
    val amount: Double = 0.0,
    val periodLabel: String = "",
    val status: String = "scheduled",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrganicProduct(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = "",
    val unit: String = "",
    val basePrice: Double = 0.0,
    val investorDiscountPercent: Double = 10.0,
    val stockQuantity: Int = 0,
    val imageUrl: String = "",
    val description: String = "",
    val available: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val targetUid: String = "ALL",
    val title: String = "",
    val message: String = "",
    val category: String = "announcement",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ResearchProject(
    @DocumentId val id: String = "",
    val studentUid: String = "",
    val title: String = "",
    val cropFocus: String = "",
    val methodology: String = "",
    val progressPercent: Int = 0,
    val documentationUrl: String = "",
    val facilityRequested: Boolean = false,
    val approvalStatus: String = "pending",
    val supervisorNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FarmerResourceRequest(
    @DocumentId val id: String = "",
    val farmerUid: String = "",
    val projectId: String = "",
    val itemType: String = "seeds",
    val itemName: String = "",
    val quantityLabel: String = "",
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportMessage(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderRole: String = UserRole.INVESTOR.wire,
    val subject: String = "",
    val body: String = "",
    val adminReply: String = "",
    val status: String = "open",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
