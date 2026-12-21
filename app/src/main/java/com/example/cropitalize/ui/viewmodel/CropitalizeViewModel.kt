package com.example.cropitalize.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cropitalize.core.AppPreferences
import com.example.cropitalize.core.FinancialCalculator
import com.example.cropitalize.core.PreferencesStore
import com.example.cropitalize.core.friendlyFirestoreMessage
import com.example.cropitalize.data.demo.DemoDataSource
import com.example.cropitalize.data.model.*
import com.example.cropitalize.data.repository.CropitalizeRepository
import com.google.firebase.Timestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface DataLoadState {
    data object Loading : DataLoadState
    data object Ready : DataLoadState
    data class Error(val message: String) : DataLoadState
}

data class CropitalizeUiState(
    val loadState: DataLoadState = DataLoadState.Loading,
    val isDemoMode: Boolean = false,
    val currentUserId: String = "",
    val userAccount: UserAccount? = null,
    val needsRoleRegistration: Boolean = false,
    val investorProfile: InvestorProfile? = null,
    val farmerProfile: FarmerProfile? = null,
    val studentProfile: StudentProfile? = null,
    val projects: List<AgriculturalProject> = emptyList(),
    val investments: List<InvestmentRecord> = emptyList(),
    val harvests: List<HarvestLedger> = emptyList(),
    val monitoring: List<FarmMonitoringRecord> = emptyList(),
    val transactions: List<TransactionRecord> = emptyList(),
    val payments: List<FarmerPayment> = emptyList(),
    val products: List<OrganicProduct> = emptyList(),
    val notifications: List<NotificationItem> = emptyList(),
    val researchProjects: List<ResearchProject> = emptyList(),
    val farmerRequests: List<FarmerResourceRequest> = emptyList(),
    val supportMessages: List<SupportMessage> = emptyList(),
    val adminUsers: List<UserAccount> = emptyList(),
    val adminFarmers: List<FarmerProfile> = emptyList(),
    val adminStudents: List<StudentProfile> = emptyList(),
    val actionMessage: String? = null,
    val actionIsError: Boolean = false,
    val busy: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class CropitalizeViewModel(
    private val repository: CropitalizeRepository,
    private val prefsStore: PreferencesStore,
    private val authUid: String?,
    private val authEmail: String,
    private val authDisplayName: String
) : ViewModel() {

    private val _feedback = MutableStateFlow<Pair<String?, Boolean>>(null to false)
    private val _busy = MutableStateFlow(false)

    // Isolated Demo State (never touches Firestore)
    private val _demoState = MutableStateFlow(createInitialDemoState(UserRole.INVESTOR))

    val preferences: StateFlow<AppPreferences> = prefsStore.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppPreferences())

    private fun <T> Flow<T>.safeCatch(fallback: T, label: String): Flow<T> = catch { err ->
        if (err is CancellationException && generateSequence<Throwable>(err) { it.cause }.none { it is com.google.firebase.firestore.FirebaseFirestoreException }) {
            throw err
        }
        _feedback.value = friendlyFirestoreMessage(err, "Unable to load $label.") to true
        emit(fallback)
    }

    val uiState: StateFlow<CropitalizeUiState> = preferences.flatMapLatest { prefs ->
        if (authUid.isNullOrBlank() || prefs.demoModeEnabled) {
            combine(_demoState, _feedback, _busy) { demo, (msg, isErr), busy ->
                demo.copy(
                    isDemoMode = true,
                    actionMessage = msg,
                    actionIsError = isErr,
                    busy = busy
                )
            }
        } else {
            val uid = authUid
            val accountFlow = repository.observeUserAccount(uid).safeCatch(null, "account")
            accountFlow.flatMapLatest { account ->
                if (account == null) {
                    combine(_feedback, _busy) { (msg, isErr), busy ->
                        CropitalizeUiState(
                            loadState = DataLoadState.Ready,
                            isDemoMode = false,
                            currentUserId = uid,
                            userAccount = null,
                            needsRoleRegistration = true,
                            actionMessage = msg,
                            actionIsError = isErr,
                            busy = busy
                        )
                    }
                } else {
                    val isAdmin = UserRole.fromWire(account.role) == UserRole.ADMIN
                    val roleProfilesFlow = combine(
                        repository.observeInvestorProfile(uid).safeCatch(null, "investor profile"),
                        repository.observeFarmerProfile(uid).safeCatch(null, "farmer profile"),
                        repository.observeStudentProfile(uid).safeCatch(null, "student profile")
                    ) { inv, farm, stu -> Triple(inv, farm, stu) }

                    val coreStreams = combine(
                        repository.observeProjects().safeCatch(emptyList(), "projects"),
                        repository.observeInvestments(uid, isAdmin).safeCatch(emptyList(), "investments"),
                        repository.observeHarvests().safeCatch(emptyList(), "harvest ledgers"),
                        combine(
                            repository.observeFarmMonitoring(uid, isAdmin).safeCatch(emptyList(), "farm monitoring"),
                            repository.observeAuthorizedPrivateMonitoring(uid).safeCatch(emptyList(), "private farm feeds")
                        ) { pub, priv -> (pub + priv).distinctBy { it.id } },
                        repository.observeTransactions(uid, isAdmin).safeCatch(emptyList(), "transactions")
                    ) { projs, invs, harvs, mons, txs ->
                        CoreBundle(projs, invs, harvs, mons, txs)
                    }

                    val secondaryStreams = combine(
                        repository.observePayments(uid, isAdmin).safeCatch(emptyList(), "payments"),
                        repository.observeProducts().safeCatch(emptyList(), "products"),
                        repository.observeNotifications(uid).safeCatch(emptyList(), "notifications"),
                        repository.observeResearchProjects(uid, isAdmin).safeCatch(emptyList(), "research"),
                        repository.observeFarmerRequests(uid, isAdmin).safeCatch(emptyList(), "requests")
                    ) { pays, prods, notifs, res, reqs ->
                        SecondaryBundle(pays, prods, notifs, res, reqs)
                    }

                    val supportAndAdminStreams = combine(
                        repository.observeSupportMessages(uid, isAdmin).safeCatch(emptyList(), "messages"),
                        if (isAdmin) repository.observeAllUsersAdmin().safeCatch(emptyList(), "users") else flowOf(emptyList()),
                        if (isAdmin) repository.observeAllFarmersAdmin().safeCatch(emptyList(), "farmers") else flowOf(emptyList()),
                        if (isAdmin) repository.observeAllStudentsAdmin().safeCatch(emptyList(), "students") else flowOf(emptyList())
                    ) { msgs, users, farmers, students ->
                        AdminSupportBundle(msgs, users, farmers, students)
                    }

                    combine(
                        roleProfilesFlow,
                        coreStreams,
                        secondaryStreams,
                        supportAndAdminStreams,
                        combine(_feedback, _busy) { f, b -> f to b }
                    ) { profiles, core, sec, adm, (fb, busy) ->
                        CropitalizeUiState(
                            loadState = DataLoadState.Ready,
                            isDemoMode = false,
                            currentUserId = uid,
                            userAccount = account,
                            needsRoleRegistration = false,
                            investorProfile = profiles.first,
                            farmerProfile = profiles.second,
                            studentProfile = profiles.third,
                            projects = core.projects,
                            investments = core.investments,
                            harvests = core.harvests,
                            monitoring = core.monitoring,
                            transactions = core.transactions,
                            payments = sec.payments,
                            products = sec.products,
                            notifications = sec.notifications,
                            researchProjects = sec.research,
                            farmerRequests = sec.requests,
                            supportMessages = adm.messages,
                            adminUsers = adm.users,
                            adminFarmers = adm.farmers,
                            adminStudents = adm.students,
                            actionMessage = fb.first,
                            actionIsError = fb.second,
                            busy = busy
                        )
                    }
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CropitalizeUiState())

    fun clearActionMessage() {
        _feedback.value = null to false
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setDarkThemeEnabled(enabled) }
    }

    fun completeOnboarding() {
        viewModelScope.launch { prefsStore.setOnboardingCompleted(true) }
    }

    fun enterDemoMode(role: UserRole = UserRole.INVESTOR) {
        viewModelScope.launch {
            _demoState.value = createInitialDemoState(role)
            prefsStore.setDemoMode(true, role)
        }
    }

    fun switchDemoRole(role: UserRole) {
        viewModelScope.launch {
            val current = _demoState.value
            _demoState.value = current.copy(
                userAccount = current.userAccount?.copy(role = role.wire, displayName = "Demo ${role.label}")
            )
            prefsStore.setDemoRole(role)
            _feedback.value = "Switched Demo Mode view to ${role.label}." to false
        }
    }

    fun exitDemoMode() {
        viewModelScope.launch {
            prefsStore.setDemoMode(false)
        }
    }

    fun registerAccount(
        displayName: String,
        phone: String,
        role: UserRole,
        farmerCategory: FarmerCategory,
        landLocation: String,
        acreageHectares: Double,
        soilType: String,
        university: String,
        program: String,
        yearOfStudy: Int,
        researchInterest: String
    ) {
        runAction("Account profile created!") {
            repository.registerUserRole(
                displayName = displayName.ifBlank { authDisplayName },
                email = authEmail,
                phone = phone,
                role = role,
                farmerCategory = farmerCategory,
                landLocation = landLocation,
                acreageHectares = acreageHectares,
                soilType = soilType,
                university = university,
                program = program,
                yearOfStudy = yearOfStudy,
                researchInterest = researchInterest
            )
        }
    }

    fun investInProject(project: AgriculturalProject, amount: Double) {
        if (uiState.value.isDemoMode) {
            val inv = InvestmentRecord(
                id = "demo_inv_${UUID.randomUUID().toString().take(6)}",
                investorUid = DemoDataSource.DEMO_UID,
                projectId = project.id,
                projectTitle = project.title,
                amount = amount,
                status = "pending_verification",
                createdAt = Timestamp.now()
            )
            val tx = TransactionRecord(
                id = "demo_tx_${UUID.randomUUID().toString().take(6)}",
                userUid = DemoDataSource.DEMO_UID,
                projectId = project.id,
                type = "investment",
                amount = amount,
                status = "pending_verification",
                referenceNote = "Demo contribution recorded for ${project.title} (awaiting verification)",
                createdAt = Timestamp.now()
            )
            _demoState.update { it.copy(investments = listOf(inv) + it.investments, transactions = listOf(tx) + it.transactions) }
            _feedback.value = "Contribution submitted as Pending Verification (Demo Mode)." to false
            return
        }
        runAction("Contribution recorded and awaiting verification.") {
            repository.submitInvestmentContribution(project, amount)
        }
    }

    fun orderOrganicProduct(product: OrganicProduct, quantity: Int, discountedPrice: Double) {
        if (uiState.value.isDemoMode) {
            val total = FinancialCalculator.roundCents(discountedPrice * quantity)
            val tx = TransactionRecord(
                id = "demo_tx_${UUID.randomUUID().toString().take(6)}",
                userUid = DemoDataSource.DEMO_UID,
                type = "product_purchase",
                amount = total,
                status = "pending_verification",
                referenceNote = "Demo order: ${quantity}x ${product.name}",
                createdAt = Timestamp.now()
            )
            _demoState.update { it.copy(transactions = listOf(tx) + it.transactions) }
            _feedback.value = "Organic produce order placed (${FinancialCalculator.formatCurrency(total)})." to false
            return
        }
        runAction("Organic produce order submitted for processing.") {
            repository.purchaseOrganicProduct(product, quantity, discountedPrice)
        }
    }

    fun saveFarmerProfile(
        displayName: String,
        category: FarmerCategory,
        landLocation: String,
        acreage: Double,
        soilType: String,
        docUri: Uri?
    ) {
        if (uiState.value.isDemoMode) {
            _demoState.update {
                it.copy(
                    farmerProfile = it.farmerProfile?.copy(
                        displayName = displayName,
                        farmerCategory = category.wire,
                        landLocation = landLocation,
                        acreageHectares = acreage,
                        soilType = soilType
                    )
                )
            }
            _feedback.value = "Farmer land profile updated (Demo Mode)." to false
            return
        }
        viewModelScope.launch {
            _busy.value = true
            val uploadedUrl = if (docUri != null) {
                repository.uploadVerificationImage(docUri, "farmer_docs").getOrElse {
                    _feedback.value = "Document upload note: ${it.localizedMessage}. Saving profile details..." to true
                    null
                }
            } else null
            val res = repository.updateFarmerLandProfile(displayName, category, landLocation, acreage, soilType, uploadedUrl)
            _busy.value = false
            res.onSuccess {
                _feedback.value = "Farmer profile & land details saved." to false
            }.onFailure {
                _feedback.value = friendlyFirestoreMessage(it, "Could not update farmer profile.") to true
            }
        }
    }

    fun submitResourceRequest(itemType: String, itemName: String, quantity: String, projectId: String) {
        if (uiState.value.isDemoMode) {
            val req = FarmerResourceRequest(
                id = "demo_req_${UUID.randomUUID().toString().take(6)}",
                farmerUid = DemoDataSource.DEMO_UID,
                projectId = projectId,
                itemType = itemType,
                itemName = itemName,
                quantityLabel = quantity,
                status = "pending",
                createdAt = Timestamp.now()
            )
            _demoState.update { it.copy(farmerRequests = listOf(req) + it.farmerRequests) }
            _feedback.value = "Agricultural input request submitted (Demo Mode)." to false
            return
        }
        runAction("Agricultural input request submitted.") {
            repository.submitFarmerResourceRequest(itemType, itemName, quantity, projectId)
        }
    }

    fun submitStudentResearch(
        title: String,
        cropFocus: String,
        methodology: String,
        progress: Int,
        requestFacility: Boolean
    ) {
        if (uiState.value.isDemoMode) {
            val item = ResearchProject(
                id = "demo_res_${UUID.randomUUID().toString().take(6)}",
                studentUid = DemoDataSource.DEMO_UID,
                title = title,
                cropFocus = cropFocus,
                methodology = methodology,
                progressPercent = progress,
                facilityRequested = requestFacility,
                approvalStatus = "pending",
                createdAt = Timestamp.now()
            )
            _demoState.update {
                it.copy(
                    researchProjects = listOf(item) + it.researchProjects,
                    studentProfile = if (requestFacility) it.studentProfile?.copy(facilityAccessStatus = "pending") else it.studentProfile
                )
            }
            _feedback.value = "Research proposal logged (Demo Mode)." to false
            return
        }
        runAction("Research project submitted for review.") {
            repository.submitResearchProject(title, cropFocus, methodology, progress, requestFacility)
        }
    }

    fun sendSupportMessage(subject: String, body: String) {
        val role = UserRole.fromWire(uiState.value.userAccount?.role)
        if (uiState.value.isDemoMode) {
            val msg = SupportMessage(
                id = "demo_msg_${UUID.randomUUID().toString().take(6)}",
                senderUid = DemoDataSource.DEMO_UID,
                senderRole = role.wire,
                subject = subject,
                body = body,
                status = "open",
                createdAt = Timestamp.now()
            )
            _demoState.update { it.copy(supportMessages = listOf(msg) + it.supportMessages) }
            _feedback.value = "Message sent to administrators (Demo Mode)." to false
            return
        }
        runAction("Message sent to administrators.") {
            repository.sendSupportMessage(role, subject, body)
        }
    }

    // ---- Admin Actions ----

    fun adminCreateProject(
        title: String,
        cropType: String,
        areaHectares: Double,
        stage: String,
        description: String,
        fundingGoal: Double,
        timelineMonths: Int,
        projectedNote: String
    ) {
        if (uiState.value.isDemoMode) {
            val p = AgriculturalProject(
                id = "demo_proj_${UUID.randomUUID().toString().take(6)}",
                title = title,
                cropType = cropType,
                cultivationAreaHectares = areaHectares,
                farmingStage = stage,
                description = description,
                fundingGoal = fundingGoal,
                fundingRaised = 0.0,
                expectedTimelineMonths = timelineMonths,
                projectedYieldNote = projectedNote,
                status = "open",
                createdAt = Timestamp.now()
            )
            _demoState.update { it.copy(projects = listOf(p) + it.projects) }
            _feedback.value = "Project created (Demo Mode)." to false
            return
        }
        runAction("Agricultural project published.") {
            repository.adminCreateProject(title, cropType, areaHectares, stage, description, fundingGoal, timelineMonths, projectedNote)
        }
    }

    fun adminRecordHarvest(
        project: AgriculturalProject,
        weightKg: Double,
        revenue: Double,
        expenses: Double,
        adjustments: Double
    ) {
        val calc = FinancialCalculator.calculateProfitDistribution(revenue, expenses, adjustments)
        if (uiState.value.isDemoMode) {
            val ledger = HarvestLedger(
                id = "demo_harv_${UUID.randomUUID().toString().take(6)}",
                projectId = project.id,
                projectTitle = project.title,
                harvestWeightKg = weightKg,
                harvestRevenue = calc.harvestRevenue,
                projectExpenses = calc.projectExpenses,
                contractualAdjustments = calc.contractualAdjustments,
                netDistributableProfit = calc.netDistributableProfit,
                investorPool70 = calc.investorPool70,
                corporationShare25 = calc.corporationShare25,
                farmerIncentive5 = calc.farmerIncentive5,
                verifiedByAdminUid = DemoDataSource.DEMO_UID,
                createdAt = Timestamp.now()
            )
            _demoState.update { it.copy(harvests = listOf(ledger) + it.harvests) }
            _feedback.value = "Harvest verified with 70/25/5 ledger (Demo Mode)." to false
            return
        }
        runAction("Harvest verified and 70/25/5 profit ledger recorded.") {
            repository.adminRecordVerifiedHarvest(project, weightKg, revenue, expenses, adjustments)
        }
    }

    fun adminPublishAnnouncement(title: String, message: String) {
        if (uiState.value.isDemoMode) {
            val notif = NotificationItem(
                id = "demo_notif_${UUID.randomUUID().toString().take(6)}",
                targetUid = "ALL",
                title = title,
                message = message,
                category = "announcement",
                createdByUid = DemoDataSource.DEMO_UID,
                createdAt = Timestamp.now()
            )
            _demoState.update { it.copy(notifications = listOf(notif) + it.notifications) }
            _feedback.value = "Announcement published (Demo Mode)." to false
            return
        }
        runAction("Announcement published to platform users.") {
            repository.adminPublishAnnouncement(title, message)
        }
    }

    fun adminApproveFarmer(uid: String, status: String) {
        if (uiState.value.isDemoMode) {
            _demoState.update {
                it.copy(adminFarmers = it.adminFarmers.map { f -> if (f.userId == uid) f.copy(verificationStatus = status) else f })
            }
            _feedback.value = "Farmer status updated to $status (Demo Mode)." to false
            return
        }
        runAction("Farmer status updated to $status.") { repository.adminUpdateFarmerVerification(uid, status) }
    }

    fun adminApproveStudent(uid: String, status: String) {
        if (uiState.value.isDemoMode) {
            _demoState.update {
                it.copy(adminStudents = it.adminStudents.map { s -> if (s.userId == uid) s.copy(facilityAccessStatus = status) else s })
            }
            _feedback.value = "Student access updated to $status (Demo Mode)." to false
            return
        }
        runAction("Student facility access updated to $status.") { repository.adminUpdateStudentAccess(uid, status) }
    }

    fun adminUpdateInvestment(id: String, status: String) {
        if (uiState.value.isDemoMode) {
            _demoState.update {
                it.copy(investments = it.investments.map { inv -> if (inv.id == id) inv.copy(status = status) else inv })
            }
            _feedback.value = "Investment marked $status (Demo Mode)." to false
            return
        }
        runAction("Investment updated to $status.") { repository.adminUpdateInvestmentStatus(id, status) }
    }

    fun adminUpdateResourceRequest(id: String, status: String) {
        if (uiState.value.isDemoMode) {
            _demoState.update {
                it.copy(farmerRequests = it.farmerRequests.map { r -> if (r.id == id) r.copy(status = status) else r })
            }
            _feedback.value = "Resource request marked $status (Demo Mode)." to false
            return
        }
        runAction("Resource request marked $status.") { repository.adminUpdateResourceRequestStatus(id, status) }
    }

    fun adminConfigureStream(
        project: AgriculturalProject,
        growthStage: String,
        moisture: Double,
        healthNote: String,
        protocol: StreamProtocol,
        streamUrl: String
    ) {
        if (uiState.value.isDemoMode) {
            val updated = FarmMonitoringRecord(
                id = "demo_mon_${project.id}",
                projectId = project.id,
                projectTitle = project.title,
                growthStage = growthStage,
                moisturePercent = moisture,
                healthNote = healthNote,
                streamUrl = streamUrl,
                streamProtocol = protocol.wire,
                cameraStatus = if (protocol == StreamProtocol.NONE || streamUrl.isBlank()) "unconfigured" else "online",
                publicPreview = true,
                authorizedUids = listOf(DemoDataSource.DEMO_UID),
                createdAt = Timestamp.now()
            )
            _demoState.update { state ->
                val list = state.monitoring.filterNot { it.projectId == project.id } + updated
                state.copy(monitoring = list)
            }
            _feedback.value = "Farm monitoring stream updated (Demo Mode)." to false
            return
        }
        runAction("Farm monitoring & camera feed updated.") {
            repository.adminConfigureFarmMonitor(project, growthStage, moisture, healthNote, protocol, streamUrl)
        }
    }

    fun adminCreateProduct(
        name: String,
        category: String,
        unit: String,
        price: Double,
        discount: Double,
        stock: Int,
        desc: String
    ) {
        if (uiState.value.isDemoMode) {
            val p = OrganicProduct(
                id = "demo_prod_${UUID.randomUUID().toString().take(6)}",
                name = name,
                category = category,
                unit = unit,
                basePrice = price,
                investorDiscountPercent = discount,
                stockQuantity = stock,
                description = desc,
                available = true
            )
            _demoState.update { it.copy(products = listOf(p) + it.products) }
            _feedback.value = "Organic product listed (Demo Mode)." to false
            return
        }
        runAction("Organic product added to store.") {
            repository.adminCreateOrganicProduct(name, category, unit, price, discount, stock, desc)
        }
    }

    private fun runAction(successMessage: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _busy.value = true
            val result = block()
            _busy.value = false
            result.onSuccess {
                _feedback.value = successMessage to false
            }.onFailure { err ->
                _feedback.value = friendlyFirestoreMessage(err, "Operation could not be completed.") to true
            }
        }
    }

    private fun createInitialDemoState(role: UserRole): CropitalizeUiState {
        val demoUid = DemoDataSource.DEMO_UID
        val farmerProfile = FarmerProfile(
            userId = demoUid,
            displayName = "Demo Grower",
            farmerCategory = FarmerCategory.LAND_PARTNER.wire,
            landLocation = "Highland Ridge Plot B-14",
            acreageHectares = 14.5,
            soilType = "Volcanic Loam",
            verificationStatus = "approved",
            monthlySalaryUsd = 1450.0,
            profitSharePercent = 5.0
        )
        val studentProfile = StudentProfile(
            userId = demoUid,
            displayName = "Demo Agronomist",
            university = "State Agricultural Institute",
            program = "MSc Sustainable Horticulture",
            yearOfStudy = 2,
            researchInterest = "Precision drip irrigation & soil microbiome",
            facilityAccessStatus = "approved"
        )
        return CropitalizeUiState(
            loadState = DataLoadState.Ready,
            isDemoMode = true,
            currentUserId = demoUid,
            userAccount = UserAccount(
                userId = demoUid,
                displayName = "Demo ${role.label}",
                email = "demo@cropitalize.local",
                role = role.wire,
                accountStatus = "active"
            ),
            investorProfile = InvestorProfile(
                userId = demoUid,
                displayName = "Demo Investor",
                portfolioTier = "partner",
                totalInvested = 7500.0,
                realizedReturns = 3500.0,
                discountRatePercent = 12.0,
                kycStatus = "verified"
            ),
            farmerProfile = farmerProfile,
            studentProfile = studentProfile,
            projects = DemoDataSource.demoProjects,
            investments = DemoDataSource.demoInvestments,
            harvests = DemoDataSource.demoHarvests,
            monitoring = DemoDataSource.demoMonitoring,
            transactions = DemoDataSource.demoTransactions,
            payments = DemoDataSource.demoPayments,
            products = DemoDataSource.demoProducts,
            notifications = DemoDataSource.demoNotifications,
            researchProjects = DemoDataSource.demoResearchProjects,
            farmerRequests = DemoDataSource.demoFarmerRequests,
            supportMessages = DemoDataSource.demoSupportMessages,
            adminUsers = listOf(
                UserAccount(userId = demoUid, displayName = "Demo ${role.label}", role = role.wire, accountStatus = "active")
            ),
            adminFarmers = listOf(farmerProfile),
            adminStudents = listOf(studentProfile)
        )
    }

    private data class CoreBundle(
        val projects: List<AgriculturalProject>,
        val investments: List<InvestmentRecord>,
        val harvests: List<HarvestLedger>,
        val monitoring: List<FarmMonitoringRecord>,
        val transactions: List<TransactionRecord>
    )

    private data class SecondaryBundle(
        val payments: List<FarmerPayment>,
        val products: List<OrganicProduct>,
        val notifications: List<NotificationItem>,
        val research: List<ResearchProject>,
        val requests: List<FarmerResourceRequest>
    )

    private data class AdminSupportBundle(
        val messages: List<SupportMessage>,
        val users: List<UserAccount>,
        val farmers: List<FarmerProfile>,
        val students: List<StudentProfile>
    )
}
