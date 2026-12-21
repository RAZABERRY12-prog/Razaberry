package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.configureAppCheck
import com.example.ui.RazaberryViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.components.OnboardingModal
import com.example.ui.components.ShareScheduleDialog
import com.example.ui.connect.ConnectViewModel
import com.example.ui.her.HerViewModel
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser

data class NavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val vm: RazaberryViewModel = viewModel()
            val profile by vm.profile.collectAsState()
            val auth = remember { FirebaseAuth.getInstance() }
            var currentUser by remember { mutableStateOf<FirebaseUser?>(auth.currentUser) }

            DisposableEffect(auth) {
                val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                    currentUser = firebaseAuth.currentUser
                }
                auth.addAuthStateListener(listener)
                onDispose { auth.removeAuthStateListener(listener) }
            }

            RazaberryTheme(
                darkTheme = profile.darkMode,
                accentPreset = AccentPreset.fromKey(profile.accentPreset),
                glowIntensity = profile.accentGlowIntensity
            ) {
                val user = currentUser
                if (user == null) {
                    AuthScreen(onSignedIn = { signedInUser -> currentUser = signedInUser })
                } else {
                    key(user.uid) {
                        val context = LocalContext.current
                        val connectVm: ConnectViewModel = viewModel(
                            key = "connect_${user.uid}",
                            factory = ConnectViewModel.factory(context, user.uid)
                        )
                        val herVm: HerViewModel = viewModel(
                            key = "her_${user.uid}",
                            factory = HerViewModel.factory(context, user.uid)
                        )
                        RazaberryAppShell(
                            vm = vm,
                            connectVm = connectVm,
                            herVm = herVm,
                            userEmail = user.email ?: "",
                            onSignedIn = { currentUser = it }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RazaberryAppShell(
    vm: RazaberryViewModel,
    connectVm: ConnectViewModel,
    herVm: HerViewModel,
    userEmail: String,
    onSignedIn: (FirebaseUser) -> Unit
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: Routes.DASHBOARD

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val profile by vm.profile.collectAsState()
    val dateIso by vm.selectedDateIso.collectAsState()
    val todayBlocks by vm.selectedDayBlocks.collectAsState()
    val allBlocks by vm.allRoutineBlocks.collectAsState()
    val toastMsg by vm.toastMessage.collectAsState()
    val showOnboarding by vm.showOnboardingModal.collectAsState()
    val showShare by vm.showShareModal.collectAsState()

    val unreadCount by connectVm.unreadNotificationCount.collectAsState()
    val sharedActivities by connectVm.sharedActivities.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    var showMoreSheet by remember { mutableStateOf(false) }
    val accent = LocalRazaberryAccent.current

    // Restore persistent cloud workspace for this account upon sign-in
    LaunchedEffect(Unit) {
        connectVm.restoreWorkspace { snapshot ->
            vm.applyCloudWorkspaceSnapshot(snapshot)
        }
    }

    // Automatically push user's sanitized public profile & daily routine to Firestore when data updates
    LaunchedEffect(
        profile.name,
        profile.collegeCourse,
        profile.wakeUpTime,
        profile.bedtime,
        profile.workoutStartTime,
        profile.accentPreset,
        profile.totalXp,
        profile.streakDays,
        profile.inviteCode,
        dateIso,
        allBlocks.size
    ) {
        if (allBlocks.isNotEmpty()) {
            connectVm.syncMyDataToCloud(profile, dateIso, allBlocks)
        }
    }

    // Automatically sync mutually approved shared activities into Room routine blocks
    LaunchedEffect(sharedActivities) {
        vm.syncSharedActivitiesToRoutine(sharedActivities)
    }

    LaunchedEffect(toastMsg) {
        toastMsg?.let {
            snackbarHostState.showSnackbar(it, duration = SnackbarDuration.Short)
            vm.consumeToast()
        }
    }

    // Strict gender gate: redirect if gender changes away from Female while in RAZABERRY HER
    LaunchedEffect(profile.gender, currentRoute) {
        if (currentRoute == Routes.CYCLE && profile.gender != "Female") {
            navController.navigate(Routes.DASHBOARD) {
                popUpTo(Routes.DASHBOARD) { inclusive = true }
            }
        }
    }

    fun navigateTo(route: String) {
        if (route == Routes.CYCLE && profile.gender != "Female") return
        showMoreSheet = false
        navController.navigate(route) {
            popUpTo(Routes.DASHBOARD) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val bottomItems = listOf(
        NavItem(Routes.DASHBOARD, "Home", Icons.Rounded.Dashboard),
        NavItem(Routes.ROUTINE, "Routine", Icons.Rounded.Schedule),
        NavItem(Routes.STUDY, "Study", Icons.Rounded.MenuBook),
        NavItem(Routes.WORKOUT, "Workout", Icons.Rounded.FitnessCenter),
        NavItem(Routes.FRIENDS, "Connect", Icons.Rounded.People)
    )

    // Strict gender-gated extra menu items (RAZABERRY HER completely excluded unless Female)
    val allMenuItems = remember(profile.gender) {
        buildList {
            add(NavItem(Routes.DASHBOARD, "Dashboard", Icons.Rounded.Dashboard))
            add(NavItem(Routes.ROUTINE, "Daily Routine", Icons.Rounded.Schedule))
            add(NavItem(Routes.TIMELINE, "Timeline", Icons.Rounded.ViewTimeline))
            add(NavItem(Routes.STUDY, "Study & Upload", Icons.Rounded.MenuBook))
            add(NavItem(Routes.WORKOUT, "Workout Centre", Icons.Rounded.FitnessCenter))
            add(NavItem(Routes.HABITS, "Habits (Harada)", Icons.Rounded.GridView))
            add(NavItem(Routes.MY_YEAR, "My Year Goals", Icons.Rounded.Flag))
            add(NavItem(Routes.JOURNAL, "Journal", Icons.Rounded.EditNote))
            add(NavItem(Routes.FRIENDS, "Friends & Connect", Icons.Rounded.People))
            add(NavItem(Routes.COMMUNITY, "Community & XP", Icons.Rounded.Leaderboard))
            if (profile.gender == "Female") {
                add(NavItem(Routes.CYCLE, "RAZABERRY HER", Icons.Rounded.Favorite))
            }
            add(NavItem(Routes.SETTINGS, "Settings", Icons.Rounded.Settings))
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 820.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(accent.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = ObsidianBg, modifier = Modifier.size(18.dp))
                            }
                            Text("RAZABERRY", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    },
                    actions = {
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { navigateTo(Routes.COMMUNITY) }
                                .testTag("header_xp_pill"),
                            shape = RoundedCornerShape(50),
                            color = accent.darkContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = "Streak", tint = accent.primary, modifier = Modifier.size(15.dp))
                                Text("${profile.streakDays}d", style = MaterialTheme.typography.labelSmall, color = accent.soft)
                                Text("·", style = MaterialTheme.typography.labelSmall, color = WarmTextMuted)
                                Text("${profile.totalXp} XP", style = MaterialTheme.typography.labelSmall, color = accent.glowHighlight)
                            }
                        }
                        Box {
                            IconButton(onClick = { navigateTo(Routes.FRIENDS) }, modifier = Modifier.testTag("header_notifications_btn")) {
                                Icon(Icons.Rounded.Notifications, contentDescription = "Connect notifications", tint = accent.soft)
                            }
                            if (unreadCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 8.dp, end = 8.dp)
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(accent.primary)
                                )
                            }
                        }
                        IconButton(onClick = { showMoreSheet = true }, modifier = Modifier.testTag("open_all_modules_btn")) {
                            Icon(Icons.Rounded.Apps, contentDescription = "All modules", tint = accent.bright)
                        }
                    }
                )
            },
            bottomBar = {
                if (!isTablet) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 3.dp
                    ) {
                        bottomItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = accent.primary,
                                    selectedTextColor = accent.soft,
                                    indicatorColor = accent.darkContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_${item.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTablet) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                        allMenuItems.take(9).forEach { item ->
                            NavigationRailItem(
                                selected = currentRoute == item.route,
                                onClick = { navigateTo(item.route) },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label.split(" ").first()) }
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.DASHBOARD,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(Routes.DASHBOARD) { DashboardScreen(vm, ::navigateTo) }
                    composable(Routes.ROUTINE) { DailyRoutineScreen(vm, ::navigateTo) }
                    composable(Routes.TIMELINE) { TimelineScreen(vm, ::navigateTo) }
                    composable(Routes.STUDY) { StudyScreen(vm, ::navigateTo) }
                    composable(Routes.WORKOUT) { WorkoutScreen(vm) }
                    composable(Routes.HABITS) { HaradaHabitsScreen(vm) }
                    composable(Routes.MY_YEAR) { MyYearScreen(vm, ::navigateTo) }
                    composable(Routes.JOURNAL) { JournalScreen(vm) }
                    composable(Routes.FRIENDS) { FriendsScreen(vm, connectVm, onSignedIn) }
                    composable(Routes.COMMUNITY) { CommunityScreen(vm) }
                    composable(Routes.CYCLE) {
                        if (profile.gender == "Female") {
                            CycleTrackerScreen(vm, herVm, onSignedIn, ::navigateTo)
                        } else {
                            DashboardScreen(vm, ::navigateTo)
                        }
                    }
                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            vm = vm,
                            onNavigate = ::navigateTo,
                            userEmail = userEmail,
                            onSignOut = { signOutUser(context, scope) }
                        )
                    }
                }
            }
        }
    }

    if (showMoreSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMoreSheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("All LifeOS Modules", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 4.dp))
                allMenuItems.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { item ->
                            val selected = currentRoute == item.route
                            val isCycle = item.route == Routes.CYCLE
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { navigateTo(item.route) }
                                    .testTag("sheet_nav_${item.route}"),
                                shape = RoundedCornerShape(14.dp),
                                color = when {
                                    isCycle -> CycleRoseBg
                                    selected -> accent.darkContainer
                                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        item.icon,
                                        contentDescription = item.label,
                                        tint = if (isCycle) CycleRose else if (selected) accent.primary else accent.soft,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        item.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isCycle) CycleRoseSoft else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }

    if (showOnboarding) {
        OnboardingModal(
            profile = profile,
            onDismiss = { vm.closeOnboarding() },
            onSave = { updated, regenWorkout -> vm.saveProfile(updated, regenWorkout) }
        )
    }

    if (showShare) {
        ShareScheduleDialog(
            profile = profile,
            dateIso = dateIso,
            blocks = todayBlocks,
            onDismiss = { vm.closeShareModal() },
            onCopied = { vm.showToast(it) }
        )
    }
}
