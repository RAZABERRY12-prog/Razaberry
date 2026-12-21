package com.example.cropitalize.data.repository

import android.content.Context
import android.net.Uri
import com.example.R
import com.example.cropitalize.core.FinancialCalculator
import com.example.cropitalize.core.OperationType
import com.example.cropitalize.core.handleFirestoreError
import com.example.cropitalize.data.model.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class CropitalizeRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val storage: FirebaseStorage? = runCatching { FirebaseStorage.getInstance() }.getOrNull()
) {
    constructor(context: Context) : this(resolveFirestore(context))

    companion object {
        @android.annotation.SuppressLint("DiscouragedApi")
        fun resolveFirestore(context: Context): FirebaseFirestore {
            val appCtx = context.applicationContext
            val resId = appCtx.resources.getIdentifier("firestore_database_id", "string", appCtx.packageName)
            val dbId = if (resId != 0) appCtx.getString(resId).trim() else ""
            return if (dbId.isBlank() || dbId == "(default)") {
                FirebaseFirestore.getInstance()
            } else {
                FirebaseFirestore.getInstance(dbId)
            }
        }
    }

    private fun requireUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access CROPITALIZE data.")

    private inline fun <reified T> Query.observeTyped(path: String): Flow<List<T>> =
        snapshots()
            .map { snap -> snap.toObjects(T::class.java, ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val firestoreErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreErr == null && error is CancellationException) throw error
                val ex = firestoreErr ?: (error as? Exception)
                if (ex != null && auth.currentUser != null) {
                    handleFirestoreError(ex, OperationType.LIST, path)
                }
                throw error
            }

    fun observeUserAccount(uid: String): Flow<UserAccount?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(UserAccount::class.java, ServerTimestampBehavior.ESTIMATE) else null
            }
            .catch { error ->
                val firestoreErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreErr == null && error is CancellationException) throw error
                val ex = firestoreErr ?: (error as? Exception)
                if (ex != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(ex, OperationType.GET, "users/$uid")
                }
                throw error
            }

    fun observeInvestorProfile(uid: String): Flow<InvestorProfile?> =
        db.collection("investors").document(uid).snapshots().map {
            if (it.exists()) it.toObject(InvestorProfile::class.java, ServerTimestampBehavior.ESTIMATE) else null
        }

    fun observeFarmerProfile(uid: String): Flow<FarmerProfile?> =
        db.collection("farmers").document(uid).snapshots().map {
            if (it.exists()) it.toObject(FarmerProfile::class.java, ServerTimestampBehavior.ESTIMATE) else null
        }

    fun observeStudentProfile(uid: String): Flow<StudentProfile?> =
        db.collection("students").document(uid).snapshots().map {
            if (it.exists()) it.toObject(StudentProfile::class.java, ServerTimestampBehavior.ESTIMATE) else null
        }

    fun observeProjects(): Flow<List<AgriculturalProject>> =
        db.collection("projects").observeTyped("projects")

    fun observeHarvests(): Flow<List<HarvestLedger>> =
        db.collection("harvests").observeTyped("harvests")

    fun observeProducts(): Flow<List<OrganicProduct>> =
        db.collection("products").observeTyped("products")

    fun observeNotifications(uid: String): Flow<List<NotificationItem>> =
        db.collection("notifications")
            .whereIn("targetUid", listOf(uid, "ALL"))
            .observeTyped("notifications")

    fun observeFarmMonitoring(uid: String, isAdmin: Boolean): Flow<List<FarmMonitoringRecord>> =
        if (isAdmin) {
            db.collection("farm_monitoring").observeTyped("farm_monitoring")
        } else {
            db.collection("farm_monitoring")
                .whereEqualTo("publicPreview", true)
                .observeTyped("farm_monitoring")
        }

    fun observeAuthorizedPrivateMonitoring(uid: String): Flow<List<FarmMonitoringRecord>> =
        db.collection("farm_monitoring")
            .whereArrayContains("authorizedUids", uid)
            .observeTyped("farm_monitoring")

    fun observeInvestments(uid: String, isAdmin: Boolean): Flow<List<InvestmentRecord>> =
        if (isAdmin) {
            db.collection("investments").observeTyped("investments")
        } else {
            db.collection("investments").whereEqualTo("investorUid", uid).observeTyped("investments")
        }

    fun observeTransactions(uid: String, isAdmin: Boolean): Flow<List<TransactionRecord>> =
        if (isAdmin) {
            db.collection("transactions").observeTyped("transactions")
        } else {
            db.collection("transactions").whereEqualTo("userUid", uid).observeTyped("transactions")
        }

    fun observePayments(uid: String, isAdmin: Boolean): Flow<List<FarmerPayment>> =
        if (isAdmin) {
            db.collection("payments").observeTyped("payments")
        } else {
            db.collection("payments").whereEqualTo("recipientUid", uid).observeTyped("payments")
        }

    fun observeResearchProjects(uid: String, isAdmin: Boolean): Flow<List<ResearchProject>> =
        if (isAdmin) {
            db.collection("research_projects").observeTyped("research_projects")
        } else {
            db.collection("research_projects").whereEqualTo("studentUid", uid).observeTyped("research_projects")
        }

    fun observeFarmerRequests(uid: String, isAdmin: Boolean): Flow<List<FarmerResourceRequest>> =
        if (isAdmin) {
            db.collection("farmer_requests").observeTyped("farmer_requests")
        } else {
            db.collection("farmer_requests").whereEqualTo("farmerUid", uid).observeTyped("farmer_requests")
        }

    fun observeSupportMessages(uid: String, isAdmin: Boolean): Flow<List<SupportMessage>> =
        if (isAdmin) {
            db.collection("support_messages").observeTyped("support_messages")
        } else {
            db.collection("support_messages").whereEqualTo("senderUid", uid).observeTyped("support_messages")
        }

    fun observeAllUsersAdmin(): Flow<List<UserAccount>> =
        db.collection("users").observeTyped("users")

    fun observeAllFarmersAdmin(): Flow<List<FarmerProfile>> =
        db.collection("farmers").observeTyped("farmers")

    fun observeAllStudentsAdmin(): Flow<List<StudentProfile>> =
        db.collection("students").observeTyped("students")

    suspend fun registerUserRole(
        displayName: String,
        email: String,
        phone: String,
        role: UserRole,
        farmerCategory: FarmerCategory = FarmerCategory.LAND_PARTNER,
        landLocation: String = "",
        acreageHectares: Double = 0.0,
        soilType: String = "",
        university: String = "",
        program: String = "",
        yearOfStudy: Int = 1,
        researchInterest: String = ""
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUid()
            val cleanName = displayName.trim().ifBlank { "Member" }.take(80)
            path = "users/$uid"
            val userPayload = mapOf(
                "userId" to uid,
                "displayName" to cleanName,
                "email" to email.trim().take(160),
                "phone" to phone.trim().take(40),
                "role" to role.wire,
                "accountStatus" to if (role == UserRole.FARMER) "pending_verification" else "active",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).set(userPayload).await()

            when (role) {
                UserRole.INVESTOR -> {
                    path = "investors/$uid"
                    db.collection("investors").document(uid).set(
                        mapOf(
                            "userId" to uid,
                            "displayName" to cleanName,
                            "portfolioTier" to "standard",
                            "totalInvested" to 0.0,
                            "realizedReturns" to 0.0,
                            "discountRatePercent" to 10.0,
                            "kycStatus" to "pending",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                UserRole.FARMER -> {
                    path = "farmers/$uid"
                    db.collection("farmers").document(uid).set(
                        mapOf(
                            "userId" to uid,
                            "displayName" to cleanName,
                            "farmerCategory" to farmerCategory.wire,
                            "landLocation" to landLocation.trim().ifBlank { "Pending plot address" }.take(160),
                            "acreageHectares" to acreageHectares.coerceIn(0.0, 100000.0),
                            "soilType" to soilType.trim().take(80),
                            "verificationStatus" to "pending",
                            "monthlySalaryUsd" to 0.0,
                            "profitSharePercent" to 0.0,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                UserRole.STUDENT -> {
                    path = "students/$uid"
                    db.collection("students").document(uid).set(
                        mapOf(
                            "userId" to uid,
                            "displayName" to cleanName,
                            "university" to university.trim().ifBlank { "Agricultural University" }.take(120),
                            "program" to program.trim().ifBlank { "Agronomy & Crop Science" }.take(120),
                            "yearOfStudy" to yearOfStudy.coerceIn(1, 10),
                            "researchInterest" to researchInterest.trim().take(200),
                            "facilityAccessStatus" to "not_requested",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                UserRole.ADMIN -> {
                    path = "admins/$uid"
                    db.collection("admins").document(uid).set(
                        mapOf(
                            "userId" to uid,
                            "grantedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitInvestmentContribution(
        project: AgriculturalProject,
        amount: Double
    ): Result<Unit> {
        var path = "investments"
        return try {
            val uid = requireUid()
            require(amount > 0.0 && amount <= 10_000_000.0) { "Investment amount must be between $1 and $10,000,000." }
            val invId = "inv_${UUID.randomUUID().toString().take(12)}"
            path = "investments/$invId"
            db.collection("investments").document(invId).set(
                mapOf(
                    "investorUid" to uid,
                    "projectId" to project.id,
                    "projectTitle" to project.title.take(120),
                    "amount" to amount,
                    "status" to "pending_verification",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val txId = "tx_${UUID.randomUUID().toString().take(12)}"
            path = "transactions/$txId"
            db.collection("transactions").document(txId).set(
                mapOf(
                    "userUid" to uid,
                    "projectId" to project.id,
                    "type" to "investment",
                    "amount" to amount,
                    "status" to "pending_verification",
                    "referenceNote" to "Contribution submitted for ${project.title.take(60)} (awaiting settlement)",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun purchaseOrganicProduct(
        product: OrganicProduct,
        quantity: Int,
        discountedUnitPrice: Double
    ): Result<Unit> {
        var path = "transactions"
        return try {
            val uid = requireUid()
            require(quantity in 1..500) { "Quantity must be between 1 and 500." }
            val total = FinancialCalculator.roundCents(discountedUnitPrice * quantity)
            val txId = "tx_${UUID.randomUUID().toString().take(12)}"
            path = "transactions/$txId"
            db.collection("transactions").document(txId).set(
                mapOf(
                    "userUid" to uid,
                    "type" to "product_purchase",
                    "amount" to total,
                    "status" to "pending_verification",
                    "referenceNote" to "Order: ${quantity}x ${product.name.take(80)} @ ${FinancialCalculator.formatCurrency(discountedUnitPrice)}",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateFarmerLandProfile(
        displayName: String,
        category: FarmerCategory,
        landLocation: String,
        acreageHectares: Double,
        soilType: String,
        verificationDocUrl: String?
    ): Result<Unit> {
        var path = "farmers"
        return try {
            val uid = requireUid()
            path = "farmers/$uid"
            val updates = mutableMapOf<String, Any>(
                "displayName" to displayName.trim().take(80),
                "farmerCategory" to category.wire,
                "landLocation" to landLocation.trim().take(160),
                "acreageHectares" to acreageHectares.coerceIn(0.0, 100000.0),
                "soilType" to soilType.trim().take(80),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!verificationDocUrl.isNullOrBlank()) {
                updates["verificationDocUrl"] = verificationDocUrl.take(500)
            }
            db.collection("farmers").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun uploadVerificationImage(uri: Uri, folder: String = "verification_docs"): Result<String> {
        return try {
            val uid = requireUid()
            val instance = storage ?: error("Firebase Storage is not configured yet.")
            val ref = instance.reference.child("$folder/$uid/${UUID.randomUUID()}.jpg")
            ref.putFile(uri).await()
            val url = ref.downloadUrl.await().toString()
            Result.success(url)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitFarmerResourceRequest(
        itemType: String,
        itemName: String,
        quantityLabel: String,
        projectId: String
    ): Result<Unit> {
        var path = "farmer_requests"
        return try {
            val uid = requireUid()
            val id = "req_${UUID.randomUUID().toString().take(12)}"
            path = "farmer_requests/$id"
            val payload = mutableMapOf<String, Any>(
                "farmerUid" to uid,
                "itemType" to itemType,
                "itemName" to itemName.trim().take(120),
                "quantityLabel" to quantityLabel.trim().take(60),
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (projectId.isNotBlank()) payload["projectId"] = projectId
            db.collection("farmer_requests").document(id).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitResearchProject(
        title: String,
        cropFocus: String,
        methodology: String,
        progressPercent: Int,
        facilityRequested: Boolean
    ): Result<Unit> {
        var path = "research_projects"
        return try {
            val uid = requireUid()
            val id = "res_${UUID.randomUUID().toString().take(12)}"
            path = "research_projects/$id"
            db.collection("research_projects").document(id).set(
                mapOf(
                    "studentUid" to uid,
                    "title" to title.trim().take(140),
                    "cropFocus" to cropFocus.trim().take(80),
                    "methodology" to methodology.trim().take(1200),
                    "progressPercent" to progressPercent.coerceIn(0, 100),
                    "facilityRequested" to facilityRequested,
                    "approvalStatus" to "pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (facilityRequested) {
                db.collection("students").document(uid).update(
                    mapOf(
                        "facilityAccessStatus" to "pending",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendSupportMessage(senderRole: UserRole, subject: String, body: String): Result<Unit> {
        var path = "support_messages"
        return try {
            val uid = requireUid()
            val id = "msg_${UUID.randomUUID().toString().take(12)}"
            path = "support_messages/$id"
            db.collection("support_messages").document(id).set(
                mapOf(
                    "senderUid" to uid,
                    "senderRole" to senderRole.wire,
                    "subject" to subject.trim().take(140),
                    "body" to body.trim().take(1500),
                    "status" to "open",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // ---- Administrator Operations ----

    suspend fun adminCreateProject(
        title: String,
        cropType: String,
        areaHectares: Double,
        stage: String,
        description: String,
        fundingGoal: Double,
        timelineMonths: Int,
        projectedYieldNote: String
    ): Result<Unit> {
        var path = "projects"
        return try {
            requireUid()
            val id = "proj_${UUID.randomUUID().toString().take(10)}"
            path = "projects/$id"
            db.collection("projects").document(id).set(
                mapOf(
                    "title" to title.trim().take(120),
                    "cropType" to cropType.trim().take(80),
                    "cultivationAreaHectares" to areaHectares.coerceAtLeast(0.1),
                    "farmingStage" to stage,
                    "description" to description.trim().take(1500),
                    "fundingGoal" to fundingGoal.coerceAtLeast(100.0),
                    "fundingRaised" to 0.0,
                    "expectedTimelineMonths" to timelineMonths.coerceIn(1, 120),
                    "projectedYieldNote" to projectedYieldNote.trim().take(300),
                    "status" to "open",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminRecordVerifiedHarvest(
        project: AgriculturalProject,
        harvestWeightKg: Double,
        harvestRevenue: Double,
        projectExpenses: Double,
        contractualAdjustments: Double
    ): Result<Unit> {
        var path = "harvests"
        return try {
            val adminUid = requireUid()
            val calc = FinancialCalculator.calculateProfitDistribution(
                harvestRevenue = harvestRevenue,
                projectExpenses = projectExpenses,
                contractualAdjustments = contractualAdjustments
            )
            val id = "harv_${UUID.randomUUID().toString().take(10)}"
            path = "harvests/$id"
            db.collection("harvests").document(id).set(
                mapOf(
                    "projectId" to project.id,
                    "projectTitle" to project.title.take(120),
                    "harvestWeightKg" to harvestWeightKg.coerceAtLeast(0.0),
                    "harvestRevenue" to calc.harvestRevenue,
                    "projectExpenses" to calc.projectExpenses,
                    "contractualAdjustments" to calc.contractualAdjustments,
                    "netDistributableProfit" to calc.netDistributableProfit,
                    "investorPool70" to calc.investorPool70,
                    "corporationShare25" to calc.corporationShare25,
                    "farmerIncentive5" to calc.farmerIncentive5,
                    "verifiedByAdminUid" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminPublishAnnouncement(title: String, message: String, category: String = "announcement"): Result<Unit> {
        var path = "notifications"
        return try {
            val uid = requireUid()
            val id = "notif_${UUID.randomUUID().toString().take(10)}"
            path = "notifications/$id"
            db.collection("notifications").document(id).set(
                mapOf(
                    "targetUid" to "ALL",
                    "title" to title.trim().take(120),
                    "message" to message.trim().take(600),
                    "category" to category,
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateFarmerVerification(farmerUid: String, status: String): Result<Unit> =
        updateDocumentStatus("farmers/$farmerUid", mapOf("verificationStatus" to status, "updatedAt" to FieldValue.serverTimestamp()))

    suspend fun adminUpdateStudentAccess(studentUid: String, status: String): Result<Unit> =
        updateDocumentStatus("students/$studentUid", mapOf("facilityAccessStatus" to status, "updatedAt" to FieldValue.serverTimestamp()))

    suspend fun adminUpdateInvestmentStatus(investmentId: String, status: String): Result<Unit> =
        updateDocumentStatus("investments/$investmentId", mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp()))

    suspend fun adminUpdateResourceRequestStatus(requestId: String, status: String): Result<Unit> =
        updateDocumentStatus("farmer_requests/$requestId", mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp()))

    suspend fun adminUpdateResearchStatus(researchId: String, status: String, notes: String): Result<Unit> =
        updateDocumentStatus(
            "research_projects/$researchId",
            mapOf(
                "approvalStatus" to status,
                "supervisorNotes" to notes.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

    suspend fun adminConfigureFarmMonitor(
        project: AgriculturalProject,
        growthStage: String,
        moisturePercent: Double,
        healthNote: String,
        streamProtocol: StreamProtocol,
        streamUrl: String
    ): Result<Unit> {
        var path = "farm_monitoring"
        return try {
            val uid = requireUid()
            val id = "mon_${project.id}"
            path = "farm_monitoring/$id"
            val status = when {
                streamProtocol == StreamProtocol.NONE || streamUrl.isBlank() -> "unconfigured"
                else -> "online"
            }
            db.collection("farm_monitoring").document(id).set(
                mapOf(
                    "projectId" to project.id,
                    "projectTitle" to project.title.take(120),
                    "growthStage" to growthStage.trim().take(80),
                    "moisturePercent" to moisturePercent.coerceIn(0.0, 100.0),
                    "healthNote" to healthNote.trim().take(500),
                    "streamUrl" to streamUrl.trim().take(500),
                    "streamProtocol" to streamProtocol.wire,
                    "cameraStatus" to status,
                    "publicPreview" to true,
                    "authorizedUids" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminCreateOrganicProduct(
        name: String,
        category: String,
        unit: String,
        basePrice: Double,
        discountPercent: Double,
        stock: Int,
        description: String
    ): Result<Unit> {
        var path = "products"
        return try {
            requireUid()
            val id = "prod_${UUID.randomUUID().toString().take(10)}"
            path = "products/$id"
            db.collection("products").document(id).set(
                mapOf(
                    "name" to name.trim().take(120),
                    "category" to category.trim().take(60),
                    "unit" to unit.trim().take(40),
                    "basePrice" to basePrice.coerceAtLeast(0.5),
                    "investorDiscountPercent" to discountPercent.coerceIn(0.0, 70.0),
                    "stockQuantity" to stock.coerceAtLeast(0),
                    "description" to description.trim().take(600),
                    "available" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun updateDocumentStatus(path: String, fields: Map<String, Any>): Result<Unit> {
        return try {
            requireUid()
            db.document(path).update(fields).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
