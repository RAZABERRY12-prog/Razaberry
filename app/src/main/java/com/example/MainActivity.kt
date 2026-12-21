package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.cropitalize.core.AppPreferences
import com.example.cropitalize.core.PreferencesStore
import com.example.cropitalize.data.model.UserRole
import com.example.cropitalize.data.repository.CropitalizeRepository
import com.example.cropitalize.ui.auth.*
import com.example.cropitalize.ui.components.DemoModeBanner
import com.example.cropitalize.ui.screens.*
import com.example.cropitalize.ui.theme.CropitalizeTheme
import com.example.cropitalize.ui.viewmodel.CropitalizeUiState
import com.example.cropitalize.ui.viewmodel.CropitalizeViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val prefsStore = remember(context) { PreferencesStore(context) }
            val prefs by prefsStore.preferencesFlow.collectAsStateWithLifecycle(initialValue = AppPreferences())
            val currentUser by remember { observeFirebaseAuthUser() }.collectAsStateWithLifecycle(initialValue = safeCurrentFirebaseUser())

            CropitalizeTheme(darkTheme = prefs.darkThemeEnabled) {
                CropitalizeRootApp(
                    prefsStore = prefsStore,
                    prefs = prefs,
                    firebaseUser = currentUser
                )
            }
        }
    }
}

private fun safeCurrentFirebaseUser(): FirebaseUser? =
    runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()

private fun observeFirebaseAuthUser(): Flow<FirebaseUser?> = callbackFlow {
    val auth = runCatching { FirebaseAuth.getInstance() }.getOrNull()
    if (auth == null) {
        trySend(null)
        awaitClose {}
        return@callbackFlow
    }
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    auth.addAuthStateListener(listener)
    trySend(auth.currentUser)
    awaitClose { auth.removeAuthStateListener(listener) }
}

private enum class AuthStage { SPLASH, ONBOARDING, SIGN_IN, FORGOT_PASSWORD }

@Composable
private fun CropitalizeRootApp(
    prefsStore: PreferencesStore,
    prefs: AppPreferences,
    firebaseUser: FirebaseUser?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var authStage by remember { mutableStateOf(AuthStage.SPLASH) }
    var showDemoPickerOnWorkspace by remember { mutableStateOf(false) }

    LaunchedEffect(prefs.onboardingCompleted, firebaseUser, prefs.demoModeEnabled) {
        if (authStage != AuthStage.SPLASH) {
            if (!prefs.onboardingCompleted && firebaseUser == null && !prefs.demoModeEnabled) {
                authStage = AuthStage.ONBOARDING
            }
        }
    }

    if (authStage == AuthStage.SPLASH) {
        SplashScreen(
            onFinished = {
                authStage = if (prefs.onboardingCompleted || firebaseUser != null || prefs.demoModeEnabled) {
                    AuthStage.SIGN_IN
                } else {
                    AuthStage.ONBOARDING
                }
            }
        )
        return
    }

    if (firebaseUser == null && !prefs.demoModeEnabled) {
        when (authStage) {
            AuthStage.ONBOARDING -> {
                OnboardingScreen(
                    onComplete = {
                        scope.launch { prefsStore.setOnboardingCompleted(true) }
                        authStage = AuthStage.SIGN_IN
                    }
                )
            }
            AuthStage.FORGOT_PASSWORD -> {
                BackHandler { authStage = AuthStage.SIGN_IN }
                ForgotPasswordHelpScreen(onBack = { authStage = AuthStage.SIGN_IN })
            }
            else -> {
                AuthScreen(
                    onSignedIn = { /* AuthStateListener drives transition */ },
                    onEnterDemoMode = { role ->
                        scope.launch {
                            prefsStore.setOnboardingCompleted(true)
                            prefsStore.setDemoMode(true, role)
                        }
                    },
                    onOpenForgotPassword = { authStage = AuthStage.FORGOT_PASSWORD }
                )
            }
        }
        return
    }

    val vmKey = firebaseUser?.uid ?: "demo_session"
    val viewModel: CropitalizeViewModel = viewModel(
        key = vmKey,
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return CropitalizeViewModel(
                    repository = CropitalizeRepository(context),
                    prefsStore = prefsStore,
                    authUid = firebaseUser?.uid,
                    authEmail = firebaseUser?.email.orEmpty(),
                    authDisplayName = firebaseUser?.displayName ?: "Member"
                ) as T
            }
        }
    )

    LaunchedEffect(prefs.demoModeEnabled, prefs.demoRole) {
        if (prefs.demoModeEnabled) {
            viewModel.switchDemoRole(prefs.demoRole)
        }
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (!state.isDemoMode && state.needsRoleRegistration) {
        RoleRegistrationScreen(
            initialName = firebaseUser?.displayName.orEmpty(),
            email = firebaseUser?.email.orEmpty(),
            busy = state.busy,
            errorBanner = if (state.actionIsError) state.actionMessage else null,
            onRegister = viewModel::registerAccount,
            onSignOut = {
                signOutUser(context, scope)
            }
        )
        return
    }

    WorkspaceScaffold(
        state = state,
        darkThemeEnabled = prefs.darkThemeEnabled,
        onToggleDarkTheme = viewModel::setDarkTheme,
        onSwitchDemoRole = { showDemoPickerOnWorkspace = true },
        onSelectDemoRole = { role ->
            showDemoPickerOnWorkspace = false
            viewModel.switchDemoRole(role)
        },
        showDemoRolePicker = showDemoPickerOnWorkspace,
        onDismissDemoPicker = { showDemoPickerOnWorkspace = false },
        onExitDemoMode = { viewModel.exitDemoMode() },
        onSignOut = { signOutUser(context, scope) },
        viewModel = viewModel
    )
}

private data class WorkspaceTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private const val ROUTE_OVERVIEW = "overview"
private const val ROUTE_PRIMARY = "primary"
private const val ROUTE_SECONDARY = "secondary"
private const val ROUTE_MONITORS = "monitors"
private const val ROUTE_ACCOUNT = "account"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkspaceScaffold(
    state: CropitalizeUiState,
    darkThemeEnabled: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onSwitchDemoRole: () -> Unit,
    onSelectDemoRole: (UserRole) -> Unit,
    showDemoRolePicker: Boolean,
    onDismissDemoPicker: () -> Unit,
    onExitDemoMode: () -> Unit,
    onSignOut: () -> Unit,
    viewModel: CropitalizeViewModel
) {
    val role = UserRole.fromWire(state.userAccount?.role)
    val tabs = remember(role) {
        when (role) {
            UserRole.INVESTOR -> listOf(
                WorkspaceTab(ROUTE_OVERVIEW, "Portfolio", Icons.Rounded.PieChart),
                WorkspaceTab(ROUTE_PRIMARY, "Projects", Icons.Rounded.Eco),
                WorkspaceTab(ROUTE_SECONDARY, "Market", Icons.Rounded.Storefront),
                WorkspaceTab(ROUTE_MONITORS, "Farms", Icons.Rounded.Videocam),
                WorkspaceTab(ROUTE_ACCOUNT, "Account", Icons.Rounded.Person)
            )
            UserRole.FARMER -> listOf(
                WorkspaceTab(ROUTE_OVERVIEW, "Farm", Icons.Rounded.Agriculture),
                WorkspaceTab(ROUTE_PRIMARY, "Land Docs", Icons.Rounded.Badge),
                WorkspaceTab(ROUTE_SECONDARY, "Inputs", Icons.Rounded.Inventory2),
                WorkspaceTab(ROUTE_MONITORS, "Monitor", Icons.Rounded.Videocam),
                WorkspaceTab(ROUTE_ACCOUNT, "Account", Icons.Rounded.Person)
            )
            UserRole.STUDENT -> listOf(
                WorkspaceTab(ROUTE_OVERVIEW, "Studies", Icons.Rounded.School),
                WorkspaceTab(ROUTE_PRIMARY, "Research", Icons.Rounded.Biotech),
                WorkspaceTab(ROUTE_SECONDARY, "Library", Icons.Rounded.MenuBook),
                WorkspaceTab(ROUTE_MONITORS, "Monitor", Icons.Rounded.Videocam),
                WorkspaceTab(ROUTE_ACCOUNT, "Account", Icons.Rounded.Person)
            )
            UserRole.ADMIN -> listOf(
                WorkspaceTab(ROUTE_OVERVIEW, "Console", Icons.Rounded.AdminPanelSettings),
                WorkspaceTab(ROUTE_PRIMARY, "Approvals", Icons.Rounded.FactCheck),
                WorkspaceTab(ROUTE_SECONDARY, "Operations", Icons.Rounded.Tune),
                WorkspaceTab(ROUTE_MONITORS, "Cameras", Icons.Rounded.Videocam),
                WorkspaceTab(ROUTE_ACCOUNT, "Account", Icons.Rounded.Person)
            )
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_OVERVIEW
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.actionMessage) {
        state.actionMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionMessage()
        }
    }

    val navigateTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(ROUTE_OVERVIEW) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Spa, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("CROPITALIZE • ${role.label}")
                        }
                    },
                    actions = {
                        if (state.notifications.isNotEmpty()) {
                            IconButton(onClick = { navigateTab(ROUTE_ACCOUNT) }) {
                                BadgedBox(badge = { Badge { Text("${state.notifications.size}") } }) {
                                    Icon(Icons.Rounded.Notifications, contentDescription = "Notifications")
                                }
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        tabs.forEach { tab ->
                            NavigationBarItem(
                                selected = currentRoute == tab.route,
                                onClick = { navigateTab(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1) }
                            )
                        }
                    }
                }
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { padding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                if (useRail) {
                    NavigationRail {
                        tabs.forEach { tab ->
                            NavigationRailItem(
                                selected = currentRoute == tab.route,
                                onClick = { navigateTab(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .widthIn(max = 880.dp)
                ) {
                    if (state.isDemoMode) {
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                            DemoModeBanner(
                                currentRoleLabel = role.label,
                                onSwitchRole = onSwitchDemoRole,
                                onSignInReal = onExitDemoMode
                            )
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_OVERVIEW,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(ROUTE_OVERVIEW) {
                            when (role) {
                                UserRole.INVESTOR -> InvestorOverviewScreen(
                                    state = state,
                                    onBrowseProjects = { navigateTab(ROUTE_PRIMARY) },
                                    onOpenMonitoring = { navigateTab(ROUTE_MONITORS) },
                                    onOpenMarketplace = { navigateTab(ROUTE_SECONDARY) }
                                )
                                UserRole.FARMER -> FarmerOverviewScreen(
                                    state = state,
                                    onOpenLandProfile = { navigateTab(ROUTE_PRIMARY) },
                                    onOpenRequests = { navigateTab(ROUTE_SECONDARY) }
                                )
                                UserRole.STUDENT -> StudentOverviewScreen(
                                    state = state,
                                    onOpenResearch = { navigateTab(ROUTE_PRIMARY) },
                                    onOpenLibrary = { navigateTab(ROUTE_SECONDARY) }
                                )
                                UserRole.ADMIN -> AdminOverviewScreen(
                                    state = state,
                                    onOpenApprovals = { navigateTab(ROUTE_PRIMARY) },
                                    onOpenOperations = { navigateTab(ROUTE_SECONDARY) },
                                    onPublishAnnouncement = viewModel::adminPublishAnnouncement
                                )
                            }
                        }

                        composable(ROUTE_PRIMARY) {
                            when (role) {
                                UserRole.INVESTOR -> InvestorProjectsScreen(
                                    state = state,
                                    onInvest = viewModel::investInProject
                                )
                                UserRole.FARMER -> FarmerLandProfileScreen(
                                    state = state,
                                    onSaveProfile = viewModel::saveFarmerProfile
                                )
                                UserRole.STUDENT -> StudentResearchScreen(
                                    state = state,
                                    onSubmitResearch = viewModel::submitStudentResearch
                                )
                                UserRole.ADMIN -> AdminApprovalsScreen(
                                    state = state,
                                    onApproveFarmer = viewModel::adminApproveFarmer,
                                    onApproveStudent = viewModel::adminApproveStudent,
                                    onUpdateInvestment = viewModel::adminUpdateInvestment,
                                    onUpdateResourceRequest = viewModel::adminUpdateResourceRequest
                                )
                            }
                        }

                        composable(ROUTE_SECONDARY) {
                            when (role) {
                                UserRole.INVESTOR -> InvestorMarketAndLedgerScreen(
                                    state = state,
                                    onPurchaseProduct = viewModel::orderOrganicProduct
                                )
                                UserRole.FARMER -> FarmerInputsAndPayScreen(
                                    state = state,
                                    onSubmitRequest = viewModel::submitResourceRequest
                                )
                                UserRole.STUDENT -> StudentLibraryScreen()
                                UserRole.ADMIN -> AdminOperationsScreen(
                                    state = state,
                                    onCreateProject = viewModel::adminCreateProject,
                                    onRecordHarvest = viewModel::adminRecordHarvest,
                                    onConfigureStream = viewModel::adminConfigureStream,
                                    onCreateProduct = viewModel::adminCreateProduct
                                )
                            }
                        }

                        composable(ROUTE_MONITORS) {
                            FarmMonitoringScreen(records = state.monitoring)
                        }

                        composable(ROUTE_ACCOUNT) {
                            AccountHubScreen(
                                state = state,
                                darkThemeEnabled = darkThemeEnabled,
                                onToggleDarkTheme = onToggleDarkTheme,
                                onSwitchDemoRole = onSelectDemoRole,
                                onExitDemoMode = onExitDemoMode,
                                onSignOut = onSignOut,
                                onSendSupportMessage = viewModel::sendSupportMessage
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDemoRolePicker) {
        AlertDialog(
            onDismissRequest = onDismissDemoPicker,
            title = { Text("Switch Demo Workspace Role") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    UserRole.entries.forEach { target ->
                        OutlinedButton(
                            onClick = { onSelectDemoRole(target) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text(target.label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissDemoPicker) { Text("Close") }
            }
        )
    }
}
