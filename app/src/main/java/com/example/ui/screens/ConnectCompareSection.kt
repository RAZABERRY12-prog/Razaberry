package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.DateUtils
import com.example.data.connect.*
import com.example.data.local.RoutineBlockEntity
import com.example.ui.components.SectionOutletCard
import com.example.ui.theme.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConnectCompareSection(
    myName: String,
    selectedDateIso: String,
    onSelectDate: (String) -> Unit,
    myBlocksForDay: List<RoutineBlockEntity>,
    allMyBlocks: List<RoutineBlockEntity>,
    friendships: List<FriendshipDoc>,
    myUid: String,
    selectedFriendUid: String?,
    onSelectFriend: (String) -> Unit,
    friendProfile: PublicProfile?,
    friendSchedules: List<SharedScheduleDay>,
    initialFocus: String = "All",
    onProposeActivity: (
        friendUid: String,
        friendName: String,
        title: String,
        description: String,
        location: String,
        category: String,
        dateIso: String,
        startMin: Int,
        endMin: Int
    ) -> Unit
) {
    val accent = LocalRazaberryAccent.current
    var viewRange by remember { mutableStateOf("Daily") } // "Daily" | "Weekly" | "Monthly"
    var focusFilter by remember(initialFocus) { mutableStateOf(initialFocus) }
    var showCommonFree by remember { mutableStateOf(true) }
    var proposeWindow by remember { mutableStateOf<CommonFreeWindow?>(null) }
    var showCustomPropose by remember { mutableStateOf(false) }

    val selectedFriendship = friendships.firstOrNull { it.friendUid(myUid) == selectedFriendUid }
        ?: friendships.firstOrNull()
    val friendUid = selectedFriendship?.friendUid(myUid) ?: ""
    val friendName = friendProfile?.displayName ?: selectedFriendship?.friendName(myUid) ?: "Friend"

    fun matchesFocus(category: String): Boolean = when (focusFilter) {
        "Academic" -> category in listOf("College", "Exam", "Study", "Tech", "Commute")
        "Workout" -> category in listOf("Workout", "Mobility", "Recovery")
        else -> true
    }

    val mySharedBlocks = remember(myBlocksForDay, focusFilter) {
        myBlocksForDay
            .filter { matchesFocus(it.category) }
            .map { SharedBlockItem(it.title, it.startMin, it.endMin, it.category, maskedFlag = false) }
            .sortedBy { it.startMin }
    }
    val friendDayDoc = remember(friendSchedules, selectedDateIso) {
        friendSchedules.firstOrNull { it.dateIso == selectedDateIso }
    }
    val friendBlocks = remember(friendDayDoc, focusFilter) {
        (friendDayDoc?.blocks ?: emptyList()).filter { matchesFocus(it.category) || focusFilter == "All" }
    }

    val commonFreeWindows = remember(selectedDateIso, mySharedBlocks, friendBlocks) {
        findCommonFreeWindows(selectedDateIso, mySharedBlocks, friendBlocks)
    }

    val nowMin = DateUtils.currentMinutesOfDay()
    val isToday = selectedDateIso == DateUtils.todayIso()

    if (friendships.isEmpty()) {
        SectionOutletCard(
            outletTag = "connect_compare_empty",
            title = "COMPARE SCHEDULES",
            subtitle = "Connect with a friend to unlock side-by-side timeline",
            icon = Icons.Rounded.CompareArrows,
            collapsible = false
        ) {
            Text(
                "Once a friend accepts your request in the Friends tab, both of your daily routines appear here in a synchronized timeline with shared free-time detection.",
                style = MaterialTheme.typography.bodySmall,
                color = WarmTextSecondary
            )
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Friend Picker Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            friendships.forEach { f ->
                val fUid = f.friendUid(myUid)
                val active = fUid == friendUid
                FilterChip(
                    selected = active,
                    onClick = { onSelectFriend(fUid) },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(if (active) accent.primary else Color(0xFF38BDF8)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                f.friendName(myUid).take(1).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = ObsidianBg,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    },
                    label = { Text(f.friendName(myUid)) },
                    modifier = Modifier.testTag("compare_friend_chip_$fUid")
                )
            }
        }

        // View range switcher: Daily / Weekly / Monthly + Date Stepper
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Daily", "Weekly", "Monthly").forEach { mode ->
                    FilterChip(
                        selected = viewRange == mode,
                        onClick = { viewRange = mode },
                        label = { Text(mode) },
                        modifier = Modifier.testTag("compare_range_${mode.lowercase()}")
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onSelectDate(DateUtils.addDaysIso(selectedDateIso, -1)) }) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous day")
                }
                Text(DateUtils.formatShortDisplay(selectedDateIso), style = MaterialTheme.typography.labelMedium)
                IconButton(onClick = { onSelectDate(DateUtils.addDaysIso(selectedDateIso, 1)) }) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Next day")
                }
            }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("All", "Academic", "Workout").forEach { f ->
                FilterChip(
                    selected = focusFilter == f,
                    onClick = { focusFilter = f },
                    label = { Text(f) },
                    modifier = Modifier.testTag("compare_focus_${f.lowercase()}")
                )
            }
        }

        // Legend & Current/Upcoming summary strip
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.35f))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(accent.primary))
                            Text("My Schedule ($myName)", style = MaterialTheme.typography.labelMedium, color = accent.soft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        val myCur = mySharedBlocks.firstOrNull { isToday && nowMin in it.startMin..it.endMin }?.title ?: "Free / Flexible"
                        Text("Now: $myCur", style = MaterialTheme.typography.labelSmall, color = WarmTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF38BDF8)))
                            Text(friendName, style = MaterialTheme.typography.labelMedium, color = Color(0xFF7DD3FC), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        val fCur = friendProfile?.currentActivity?.ifBlank { null }
                            ?: friendBlocks.firstOrNull { isToday && nowMin in it.startMin..it.endMin }?.title
                            ?: "No synced block"
                        Text("Now: $fCur", style = MaterialTheme.typography.labelSmall, color = WarmTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = { showCommonFree = !showCommonFree },
                        modifier = Modifier.weight(1f).testTag("find_common_free_btn")
                    ) {
                        Icon(Icons.Rounded.EventAvailable, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Common Free (${commonFreeWindows.size})")
                    }
                    Button(
                        onClick = { showCustomPropose = true },
                        colors = ButtonDefaults.buttonColors(containerColor = accent.primary, contentColor = ObsidianBg),
                        modifier = Modifier.weight(1f).testTag("propose_activity_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Propose Plan")
                    }
                }
            }
        }

        // FIND COMMON FREE TIME card
        if (showCommonFree && viewRange == "Daily") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SuccessEmerald.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, SuccessEmerald.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = SuccessEmerald, modifier = Modifier.size(16.dp))
                        Text("Shared Free-Time Windows", style = MaterialTheme.typography.labelLarge, color = SuccessEmerald)
                    }
                    if (commonFreeWindows.isEmpty()) {
                        Text("No 30m+ shared free windows on this day.", style = MaterialTheme.typography.bodySmall, color = WarmTextSecondary)
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            commonFreeWindows.take(6).forEach { w ->
                                AssistChip(
                                    onClick = { proposeWindow = w },
                                    label = {
                                        Text("${DateUtils.formatMinutes12h(w.startMin)} – ${DateUtils.formatMinutes12h(w.endMin)} (${DateUtils.formatDuration(w.durationMins)})")
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.Handshake, contentDescription = null, tint = SuccessEmerald, modifier = Modifier.size(16.dp)) },
                                    modifier = Modifier.testTag("common_slot_${w.startMin}")
                                )
                            }
                        }
                        Text("Tap a shared slot to propose studying, coding, reading, or training together (both must approve).", style = MaterialTheme.typography.labelSmall, color = WarmTextMuted)
                    }
                }
            }
        }

        when (viewRange) {
            "Daily" -> {
                // Synchronized vertical timeline 6 AM to 11 PM (horizontally scrollable on narrow phones)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val timelineMinWidth = if (maxWidth < 420.dp) 440.dp else maxWidth
                        Column(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .widthIn(min = timelineMinWidth)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Time", style = MaterialTheme.typography.labelSmall, color = WarmTextMuted, modifier = Modifier.width(64.dp))
                                Text("My Schedule", style = MaterialTheme.typography.labelMedium, color = accent.bright, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(6.dp))
                                Text(friendName, style = MaterialTheme.typography.labelMedium, color = Color(0xFF38BDF8), modifier = Modifier.weight(1f))
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            for (hour in 6..23) {
                                val slotStart = hour * 60
                                val slotEnd = slotStart + 60
                                val isCurrentHour = isToday && nowMin in slotStart until slotEnd
                                val myBlock = mySharedBlocks.firstOrNull { it.startMin < slotEnd && it.endMin > slotStart }
                                val fBlock = friendBlocks.firstOrNull { it.startMin < slotEnd && it.endMin > slotStart }
                                val bothFree = (myBlock == null || myBlock.category.equals("Free", true)) &&
                                    (fBlock == null || fBlock.category.equals("Free", true))

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            when {
                                                isCurrentHour -> accent.primary.copy(alpha = 0.14f)
                                                bothFree && showCommonFree -> SuccessEmerald.copy(alpha = 0.09f)
                                                else -> Color.Transparent
                                            }
                                        )
                                        .padding(vertical = 5.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        DateUtils.formatMinutes12h(slotStart),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isCurrentHour) accent.bright else WarmTextMuted,
                                        fontWeight = if (isCurrentHour) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.width(64.dp)
                                    )
                                    TimelineCell(
                                        block = myBlock,
                                        cellColor = accent.darkContainer,
                                        borderColor = accent.primary.copy(alpha = 0.55f),
                                        textColor = accent.soft,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    TimelineCell(
                                        block = fBlock,
                                        cellColor = Color(0xFF0C2A3B),
                                        borderColor = Color(0xFF38BDF8).copy(alpha = 0.55f),
                                        textColor = Color(0xFFBAE6FD),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            "Weekly" -> {
                val weekDates = (0..6).map { DateUtils.addDaysIso(selectedDateIso, it - DateUtils.dayOfWeekIndexMondayZero(selectedDateIso)) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    weekDates.forEach { dIso ->
                        val myB = allMyBlocks.filter { it.dateIso == dIso }.map { SharedBlockItem(it.title, it.startMin, it.endMin, it.category) }
                        val fB = friendSchedules.firstOrNull { it.dateIso == dIso }?.blocks ?: emptyList()
                        val overlap = findCommonFreeWindows(dIso, myB, fB).sumOf { it.durationMins }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onSelectDate(dIso)
                                    viewRange = "Daily"
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = if (dIso == selectedDateIso) accent.darkContainer else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, if (dIso == selectedDateIso) accent.primary else MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text(DateUtils.formatShortDisplay(dIso), style = MaterialTheme.typography.titleSmall)
                                    Text("You: ${myB.size} blocks · $friendName: ${fB.size} synced", style = MaterialTheme.typography.labelSmall, color = WarmTextSecondary)
                                }
                                Surface(shape = RoundedCornerShape(50), color = SuccessEmerald.copy(alpha = 0.16f)) {
                                    Text("${DateUtils.formatDuration(overlap)} free", style = MaterialTheme.typography.labelSmall, color = SuccessEmerald, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            }
                        }
                    }
                }
            }
            "Monthly" -> {
                val monthDays = (0..27).map { DateUtils.addDaysIso(DateUtils.todayIso(), it - 7) }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("4-Week Shared Calendar", style = MaterialTheme.typography.titleSmall)
                        monthDays.chunked(7).forEach { week ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                week.forEach { dIso ->
                                    val hasFriend = friendSchedules.any { it.dateIso == dIso && it.blocks.isNotEmpty() }
                                    val isSel = dIso == selectedDateIso
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                onSelectDate(dIso)
                                                viewRange = "Daily"
                                            },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSel) accent.primary else if (hasFriend) Color(0xFF0C2A3B) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(1.dp, if (isSel) accent.glowHighlight else if (hasFriend) Color(0xFF38BDF8).copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                            Text(DateUtils.dayNumber(dIso).toString(), style = MaterialTheme.typography.labelMedium, color = if (isSel) ObsidianBg else WarmTextPrimary, fontWeight = FontWeight.Bold)
                                            Text(DateUtils.dayOfWeekShort(dIso).take(1), style = MaterialTheme.typography.labelSmall, color = if (isSel) ObsidianBg else WarmTextMuted)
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

    if (proposeWindow != null || showCustomPropose) {
        ProposeSharedActivityDialog(
            friendName = friendName,
            initialDateIso = proposeWindow?.dateIso ?: selectedDateIso,
            initialStartMin = proposeWindow?.startMin ?: 1020,
            initialEndMin = proposeWindow?.endMin?.coerceAtMost((proposeWindow?.startMin ?: 1020) + 90) ?: 1080,
            onDismiss = {
                proposeWindow = null
                showCustomPropose = false
            },
            onSend = { title, desc, loc, cat, dIso, sMin, eMin ->
                onProposeActivity(friendUid, friendName, title, desc, loc, cat, dIso, sMin, eMin)
                proposeWindow = null
                showCustomPropose = false
            }
        )
    }
}

@Composable
private fun TimelineCell(
    block: SharedBlockItem?,
    cellColor: Color,
    borderColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    if (block == null || block.category.equals("Free", true)) {
        Surface(
            modifier = modifier.heightIn(min = 34.dp),
            shape = RoundedCornerShape(9.dp),
            color = Color.Transparent,
            border = BorderStroke(0.6.dp, WarmTextMuted.copy(alpha = 0.2f))
        ) {
            Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                Text("Free", style = MaterialTheme.typography.labelSmall, color = WarmTextMuted)
            }
        }
    } else {
        Surface(
            modifier = modifier.heightIn(min = 34.dp),
            shape = RoundedCornerShape(9.dp),
            color = if (block.maskedFlag) MaterialTheme.colorScheme.surfaceContainerHigh else cellColor,
            border = BorderStroke(1.dp, if (block.maskedFlag) WarmTextMuted.copy(alpha = 0.4f) else borderColor)
        ) {
            Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                Text(
                    if (block.maskedFlag) "BUSY" else block.title,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (block.maskedFlag) WarmTextSecondary else textColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProposeSharedActivityDialog(
    friendName: String,
    initialDateIso: String,
    initialStartMin: Int,
    initialEndMin: Int,
    onDismiss: () -> Unit,
    onSend: (String, String, String, String, String, Int, Int) -> Unit
) {
    var title by remember { mutableStateOf("Study Session Together") }
    var description by remember { mutableStateOf("Focused pomodoros & quick review") }
    var location by remember { mutableStateOf("Library / Online") }
    var category by remember { mutableStateOf("Study") }
    var dateIso by remember { mutableStateOf(initialDateIso) }
    var startText by remember { mutableStateOf(DateUtils.formatMinutes24h(initialStartMin)) }
    var endText by remember { mutableStateOf(DateUtils.formatMinutes24h(initialEndMin)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Propose Plan with $friendName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Neither schedule updates until BOTH of you approve.", style = MaterialTheme.typography.labelSmall, color = WarmTextMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Study", "Tech", "Workout", "Personal").forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Activity name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = dateIso, onValueChange = { dateIso = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = startText, onValueChange = { startText = it }, label = { Text("Start HH:mm") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = endText, onValueChange = { endText = it }, label = { Text("End HH:mm") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val s = DateUtils.parseTimeToMinutes(startText, initialStartMin)
                    val e = DateUtils.parseTimeToMinutes(endText, initialEndMin).coerceAtLeast(s + 15)
                    onSend(title.ifBlank { "Shared Session" }, description, location, category, dateIso.trim(), s, e.coerceAtMost(1440))
                },
                modifier = Modifier.testTag("confirm_propose_activity_btn")
            ) { Text("Send Invite") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
