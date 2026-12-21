package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.DateUtils
import com.example.data.connect.*
import com.example.ui.RazaberryViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.components.SectionOutletCard
import com.example.ui.connect.ConnectViewModel
import com.example.ui.theme.*
import com.google.firebase.auth.FirebaseUser

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FriendsScreen(
    vm: RazaberryViewModel,
    connectVm: ConnectViewModel?,
    onSignedIn: (FirebaseUser) -> Unit
) {
    val accent = LocalRazaberryAccent.current
    val profile by vm.profile.collectAsState()
    val dateIso by vm.selectedDateIso.collectAsState()
    val dayBlocks by vm.selectedDayBlocks.collectAsState()
    val allBlocks by vm.allRoutineBlocks.collectAsState()

    if (connectVm == null) {
        AuthScreen(onSignedIn = onSignedIn)
        return
    }

    val incoming by connectVm.incomingRequests.collectAsState()
    val outgoing by connectVm.outgoingRequests.collectAsState()
    val friendships by connectVm.friendships.collectAsState()
    val searchResults by connectVm.searchResults.collectAsState()
    val isSearching by connectVm.isSearching.collectAsState()
    val selectedFriendUid by connectVm.selectedFriendUid.collectAsState()
    val friendProfile by connectVm.selectedFriendProfile.collectAsState()
    val friendSchedules by connectVm.selectedFriendSchedules.collectAsState()
    val sharedActivities by connectVm.sharedActivities.collectAsState()
    val notifications by connectVm.notifications.collectAsState()
    val unreadCount by connectVm.unreadNotificationCount.collectAsState()
    val privacy by connectVm.privacySettings.collectAsState()
    val connectError by connectVm.connectError.collectAsState()
    val connectMessage by connectVm.connectMessage.collectAsState()

    var activeTab by remember { mutableStateOf("Friends") } // "Friends" | "Compare" | "Shared" | "Privacy"
    var compareFocus by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var draftPrivacy by remember(privacy) { mutableStateOf(privacy) }
    var changeTarget by remember { mutableStateOf<SharedActivityDoc?>(null) }

    LaunchedEffect(connectMessage) {
        connectMessage?.let {
            vm.showToast(it)
            connectVm.clearConnectMessage()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("RAZABERRY CONNECT", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text("Your ID: ${profile.inviteCode} · ${friendships.size} connected", style = MaterialTheme.typography.bodySmall, color = accent.soft)
                    }
                    IconButton(onClick = { connectVm.syncMyDataToCloud(profile, dateIso, allBlocks) }, modifier = Modifier.testTag("connect_sync_now_btn")) {
                        Icon(Icons.Rounded.Sync, contentDescription = "Sync schedules", tint = accent.primary)
                    }
                }
                if (connectError != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(connectError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.weight(1f))
                            IconButton(onClick = { connectVm.clearConnectError() }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Dismiss error", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Sub-navigation tabs
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "Friends" to if (incoming.isNotEmpty()) "Friends (${incoming.size})" else "Friends",
                    "Compare" to "Compare",
                    "Shared" to "Shared (${sharedActivities.count { it.status == "PROPOSED" || it.status == "CHANGE_REQUESTED" }})",
                    "Privacy" to if (unreadCount > 0) "Alerts ($unreadCount)" else "Privacy"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = activeTab == key,
                        onClick = { activeTab = key },
                        label = { Text(label) },
                        modifier = Modifier.testTag("connect_tab_${key.lowercase()}")
                    )
                }
            }
        }

        when (activeTab) {
            "Friends" -> {
                // Search by username or unique RAZABERRY ID
                item {
                    SectionOutletCard(
                        outletTag = "connect_search",
                        title = "Find & Add Friends",
                        subtitle = "Search by username or unique RAZABERRY ID",
                        icon = Icons.Rounded.PersonSearch,
                        collapsible = false
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("e.g. RAZA-204 or aisha") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("connect_search_input")
                            )
                            Button(
                                onClick = { connectVm.searchFriends(searchQuery) },
                                enabled = !isSearching && searchQuery.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = accent.primary, contentColor = ObsidianBg),
                                modifier = Modifier.heightIn(min = 50.dp).testTag("connect_search_btn")
                            ) {
                                Text(if (isSearching) "..." else "Search")
                            }
                        }
                        if (searchResults.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            searchResults.forEach { user ->
                                val alreadyFriend = friendships.any { it.friendUid(connectVm.myUid) == user.userId }
                                val alreadySent = outgoing.any { it.toUid == user.userId }
                                Surface(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier.size(36.dp).clip(CircleShape).background(accent.primary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(user.avatarInitial, color = ObsidianBg, fontWeight = FontWeight.Bold)
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(user.displayName, style = MaterialTheme.typography.titleSmall)
                                            Text("${user.razaberryId} · ${user.course.ifBlank { "Member" }}", style = MaterialTheme.typography.labelSmall, color = WarmTextSecondary)
                                        }
                                        when {
                                            alreadyFriend -> Text("Connected", style = MaterialTheme.typography.labelSmall, color = SuccessEmerald)
                                            alreadySent -> Text("Pending", style = MaterialTheme.typography.labelSmall, color = accent.soft)
                                            else -> Button(
                                                onClick = { connectVm.sendFriendRequest(profile, user) },
                                                modifier = Modifier.testTag("send_req_${user.userId}")
                                            ) { Text("Invite") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Incoming requests
                if (incoming.isNotEmpty()) {
                    item { Text("Incoming Requests (${incoming.size})", style = MaterialTheme.typography.titleMedium, color = accent.soft) }
                    items(incoming, key = { it.id }) { req ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = accent.darkContainer.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.5f))
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(req.fromName, style = MaterialTheme.typography.titleSmall)
                                    Text("${req.fromCode} · Wants to connect schedules", style = MaterialTheme.typography.labelSmall, color = WarmTextSecondary)
                                }
                                TextButton(onClick = { connectVm.rejectRequest(req) }) { Text("Reject", color = ErrorCoral) }
                                Button(
                                    onClick = { connectVm.acceptRequest(req) },
                                    colors = ButtonDefaults.buttonColors(containerColor = accent.primary, contentColor = ObsidianBg)
                                ) { Text("Accept") }
                            }
                        }
                    }
                }

                // Outgoing pending requests
                if (outgoing.isNotEmpty()) {
                    item { Text("Sent Requests (${outgoing.size})", style = MaterialTheme.typography.titleMedium) }
                    items(outgoing, key = { it.id }) { req ->
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(req.toName, style = MaterialTheme.typography.titleSmall)
                                    Text("${req.toCode} · Pending acceptance", style = MaterialTheme.typography.labelSmall, color = WarmTextMuted)
                                }
                                TextButton(onClick = { connectVm.cancelRequest(req) }) { Text("Cancel") }
                            }
                        }
                    }
                }

                // Connected Friends Dashboard
                item { Text("Connected Friends (${friendships.size})", style = MaterialTheme.typography.titleMedium) }
                if (friendships.isEmpty()) {
                    item {
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                            Text(
                                "No connected friends yet. Share your RAZABERRY ID (${profile.inviteCode}) or search above to connect.",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmTextSecondary,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(friendships, key = { it.id }) { f ->
                        val fUid = f.friendUid(connectVm.myUid)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFF38BDF8)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(f.friendName(connectVm.myUid).take(1).uppercase(), color = ObsidianBg, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(f.friendName(connectVm.myUid), style = MaterialTheme.typography.titleMedium)
                                        Text("${f.friendCode(connectVm.myUid)} · Connected", style = MaterialTheme.typography.labelSmall, color = SuccessEmerald)
                                    }
                                    IconButton(onClick = { connectVm.removeFriend(f) }) {
                                        Icon(Icons.Rounded.PersonRemove, contentDescription = "Disconnect friend", tint = ErrorCoral)
                                    }
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AssistChip(
                                        onClick = {
                                            connectVm.selectFriend(fUid)
                                            compareFocus = "Academic"
                                            activeTab = "Compare"
                                        },
                                        label = { Text("Academic") },
                                        leadingIcon = { Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    )
                                    AssistChip(
                                        onClick = {
                                            connectVm.selectFriend(fUid)
                                            compareFocus = "Workout"
                                            activeTab = "Compare"
                                        },
                                        label = { Text("Workout") },
                                        leadingIcon = { Icon(Icons.Rounded.FitnessCenter, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    )
                                    AssistChip(
                                        onClick = {
                                            connectVm.selectFriend(fUid)
                                            compareFocus = "All"
                                            activeTab = "Compare"
                                        },
                                        label = { Text("Common Free") },
                                        leadingIcon = { Icon(Icons.Rounded.EventAvailable, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    )
                                }
                                Button(
                                    onClick = {
                                        connectVm.selectFriend(fUid)
                                        compareFocus = "All"
                                        activeTab = "Compare"
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = accent.primary, contentColor = ObsidianBg),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Compare Schedules")
                                }
                            }
                        }
                    }
                }
            }

            "Compare" -> {
                item {
                    ConnectCompareSection(
                        myName = profile.name,
                        selectedDateIso = dateIso,
                        onSelectDate = { vm.selectDate(it) },
                        myBlocksForDay = dayBlocks,
                        allMyBlocks = allBlocks,
                        friendships = friendships,
                        myUid = connectVm.myUid,
                        selectedFriendUid = selectedFriendUid,
                        onSelectFriend = { connectVm.selectFriend(it) },
                        friendProfile = friendProfile,
                        friendSchedules = friendSchedules,
                        initialFocus = compareFocus,
                        onProposeActivity = { fUid, fName, title, desc, loc, cat, dIso, sMin, eMin ->
                            connectVm.proposeSharedActivity(profile.name, fUid, fName, title, desc, loc, cat, dIso, sMin, eMin)
                        }
                    )
                }
            }

            "Shared" -> {
                item {
                    Text("Shared Activity Invitations", style = MaterialTheme.typography.titleMedium)
                    Text("Activities only sync into both timetables once both friends approve.", style = MaterialTheme.typography.bodySmall, color = WarmTextMuted)
                }
                if (sharedActivities.isEmpty()) {
                    item {
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                            Text("No shared activity proposals yet. Open Compare → Find Common Free Time to propose one!", style = MaterialTheme.typography.bodySmall, color = WarmTextSecondary, modifier = Modifier.padding(16.dp))
                        }
                    }
                } else {
                    items(sharedActivities, key = { it.id }) { act ->
                        val myApproval = act.approvals[connectVm.myUid] ?: "PENDING"
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                1.dp,
                                when {
                                    act.isMutuallyApproved() -> SuccessEmerald.copy(alpha = 0.6f)
                                    act.status == "CANCELLED" || act.status == "DECLINED" -> ErrorCoral.copy(alpha = 0.4f)
                                    else -> accent.primary.copy(alpha = 0.5f)
                                }
                            )
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(act.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(act.status, style = MaterialTheme.typography.labelSmall, color = if (act.isMutuallyApproved()) SuccessEmerald else accent.bright)
                                }
                                Text("${DateUtils.formatShortDisplay(act.dateIso)} · ${DateUtils.formatMinutes12h(act.startMin)} – ${DateUtils.formatMinutes12h(act.endMin)}", style = MaterialTheme.typography.labelSmall, color = accent.soft)
                                if (act.location.isNotBlank()) Text("Location: ${act.location}", style = MaterialTheme.typography.bodySmall, color = WarmTextSecondary)
                                if (act.description.isNotBlank()) Text(act.description, style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (myApproval != "APPROVED" && act.status in listOf("PROPOSED", "CHANGE_REQUESTED")) {
                                        Button(
                                            onClick = { connectVm.respondSharedActivity(act, profile.name, approve = true) },
                                            colors = ButtonDefaults.buttonColors(containerColor = SuccessEmerald, contentColor = ObsidianBg)
                                        ) { Text("Approve") }
                                        OutlinedButton(
                                            onClick = { connectVm.respondSharedActivity(act, profile.name, approve = false) }
                                        ) { Text("Decline") }
                                    }
                                    if (act.status != "CANCELLED" && act.status != "DECLINED") {
                                        TextButton(
                                            onClick = { changeTarget = act },
                                            modifier = Modifier.testTag("change_shared_${act.id}")
                                        ) { Text("Propose Change", color = accent.bright) }
                                        TextButton(
                                            onClick = { connectVm.requestChangeOrCancel(act, profile.name, cancel = true) }
                                        ) { Text("Cancel", color = ErrorCoral) }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "Privacy" -> {
                // Privacy & Visibility Controls
                item {
                    SectionOutletCard(
                        outletTag = "connect_privacy_controls",
                        title = "Schedule Privacy & Visibility",
                        subtitle = "Private journals, notes, docs, goals & HER cycle data are NEVER shared",
                        icon = Icons.Rounded.Shield,
                        collapsible = false
                    ) {
                        TogglePref("Temporarily pause all sharing", draftPrivacy.sharingPaused) { draftPrivacy = draftPrivacy.copy(sharingPaused = it) }
                        PrivacyModeRow("College Timetable", draftPrivacy.visibilityCollege) { draftPrivacy = draftPrivacy.copy(visibilityCollege = it) }
                        PrivacyModeRow("Study Sessions", draftPrivacy.visibilityStudy) { draftPrivacy = draftPrivacy.copy(visibilityStudy = it) }
                        PrivacyModeRow("Examination Dates", draftPrivacy.visibilityExams) { draftPrivacy = draftPrivacy.copy(visibilityExams = it) }
                        PrivacyModeRow("Workout Schedule", draftPrivacy.visibilityWorkout) { draftPrivacy = draftPrivacy.copy(visibilityWorkout = it) }
                        PrivacyModeRow("Workout Details", draftPrivacy.visibilityWorkoutDetails) { draftPrivacy = draftPrivacy.copy(visibilityWorkoutDetails = it) }
                        PrivacyModeRow("Personal Development", draftPrivacy.visibilityPersonal) { draftPrivacy = draftPrivacy.copy(visibilityPersonal = it) }
                        PrivacyModeRow("Meals & Breaks", draftPrivacy.visibilityMeals) { draftPrivacy = draftPrivacy.copy(visibilityMeals = it) }
                        PrivacyModeRow("Free-Time Blocks", draftPrivacy.visibilityFree) { draftPrivacy = draftPrivacy.copy(visibilityFree = it) }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        Text("Notifications", style = MaterialTheme.typography.titleSmall)
                        TogglePref("Friend requests", draftPrivacy.notifyFriendRequests) { draftPrivacy = draftPrivacy.copy(notifyFriendRequests = it) }
                        TogglePref("Accepted requests", draftPrivacy.notifyFriendAccepted) { draftPrivacy = draftPrivacy.copy(notifyFriendAccepted = it) }
                        TogglePref("Shared activity invites", draftPrivacy.notifySharedInvites) { draftPrivacy = draftPrivacy.copy(notifySharedInvites = it) }
                        TogglePref("Changes & cancellations", draftPrivacy.notifySharedChanges) { draftPrivacy = draftPrivacy.copy(notifySharedChanges = it) }
                        TogglePref("Upcoming shared reminders", draftPrivacy.notifyUpcomingShared) { draftPrivacy = draftPrivacy.copy(notifyUpcomingShared = it) }
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { connectVm.savePrivacy(draftPrivacy, profile, dateIso, allBlocks) },
                            colors = ButtonDefaults.buttonColors(containerColor = accent.primary, contentColor = ObsidianBg),
                            modifier = Modifier.fillMaxWidth().testTag("save_connect_privacy_btn")
                        ) { Text("Save Privacy & Re-sync") }
                    }
                }

                // Notifications Inbox
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Notifications (${notifications.size})", style = MaterialTheme.typography.titleMedium)
                        if (unreadCount > 0) {
                            TextButton(onClick = { connectVm.markAllNotificationsRead() }) { Text("Mark all read") }
                        }
                    }
                }
                items(notifications, key = { it.id }) { n ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (!n.readFlag) accent.darkContainer.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, if (!n.readFlag) accent.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(n.title, style = MaterialTheme.typography.titleSmall)
                                Text(n.body, style = MaterialTheme.typography.bodySmall, color = WarmTextSecondary)
                            }
                            if (!n.readFlag) {
                                IconButton(onClick = { connectVm.markNotificationRead(n.id) }) {
                                    Icon(Icons.Rounded.Done, contentDescription = "Mark read", tint = accent.primary)
                                }
                            }
                            IconButton(onClick = { connectVm.deleteNotification(n.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete notification", tint = WarmTextMuted)
                            }
                        }
                    }
                }
            }
        }
    }

    changeTarget?.let { target ->
        ChangeSharedActivityDialog(
            activity = target,
            onDismiss = { changeTarget = null },
            onSubmit = { newDate, newStart, newEnd ->
                connectVm.requestChangeOrCancel(
                    activity = target,
                    myName = profile.name,
                    cancel = false,
                    newStartMin = newStart,
                    newEndMin = newEnd,
                    newDateIso = newDate
                )
                changeTarget = null
            }
        )
    }
}

@Composable
private fun ChangeSharedActivityDialog(
    activity: SharedActivityDoc,
    onDismiss: () -> Unit,
    onSubmit: (String, Int, Int) -> Unit
) {
    var dateText by remember { mutableStateOf(activity.dateIso) }
    var startText by remember { mutableStateOf(DateUtils.formatMinutes24h(activity.startMin)) }
    var endText by remember { mutableStateOf(DateUtils.formatMinutes24h(activity.endMin)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Propose New Time") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Changing '${activity.title}' notifies your friend and requires their confirmation before updating both schedules.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmTextSecondary
                )
                OutlinedTextField(value = dateText, onValueChange = { dateText = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = startText, onValueChange = { startText = it }, label = { Text("Start HH:mm") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = endText, onValueChange = { endText = it }, label = { Text("End HH:mm") }, singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val s = DateUtils.parseTimeToMinutes(startText, activity.startMin)
                val e = DateUtils.parseTimeToMinutes(endText, activity.endMin).coerceAtLeast(s + 15)
                onSubmit(dateText.trim().ifBlank { activity.dateIso }, s, e.coerceAtMost(1440))
            }) { Text("Request Change") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun PrivacyModeRow(label: String, current: String, onSelect: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("SHOW" to "Show", "BUSY" to "BUSY only", "HIDE" to "Hidden").forEach { (key, title) ->
                FilterChip(selected = current == key, onClick = { onSelect(key) }, label = { Text(title) })
            }
        }
    }
}

@Composable
private fun TogglePref(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
