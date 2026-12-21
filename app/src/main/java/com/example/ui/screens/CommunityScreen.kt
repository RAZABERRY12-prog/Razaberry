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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.DateUtils
import com.example.ui.RazaberryViewModel
import com.example.ui.components.SectionOutletCard
import com.example.ui.components.StatPill
import com.example.ui.theme.*

@Composable
fun CommunityScreen(vm: RazaberryViewModel) {
    val profile by vm.profile.collectAsState()
    val friends by vm.friends.collectAsState()
    val posts by vm.communityPosts.collectAsState()

    var boardScope by remember { mutableStateOf("Friends") } // Friends | Global
    var boardPeriod by remember { mutableStateOf("Weekly") } // Daily | Weekly | All-Time
    var postText by remember { mutableStateOf("") }
    var postTag by remember { mutableStateOf("Daily Check-in") }

    val leaderboard = remember(profile.totalXp, friends, boardScope, boardPeriod) {
        val factor = when (boardPeriod) {
            "Daily" -> 0.2
            "Weekly" -> 0.6
            else -> 1.0
        }
        val list = mutableListOf(
            Triple(profile.name + " (You)", (profile.totalXp * factor).toInt().coerceAtLeast(10), profile.streakDays)
        )
        friends.filter { it.status == "Accepted" }.forEach {
            list.add(Triple(it.name, (it.xp * factor).toInt().coerceAtLeast(10), it.streak))
        }
        if (boardScope == "Global") {
            list.add(Triple("Zoya Khan", (720 * factor).toInt(), 14))
            list.add(Triple("Rohan Mehta", (580 * factor).toInt(), 10))
        }
        list.sortedByDescending { it.second }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Community & Leaderboard", style = MaterialTheme.typography.headlineLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatPill("${profile.streakDays}d Streak", Icons.Rounded.LocalFireDepartment, OrangeVibrant)
                    StatPill("${profile.totalXp} XP", Icons.Rounded.Bolt, WarningAmber)
                    StatPill(DateUtils.computeRank(profile.totalXp), Icons.Rounded.EmojiEvents, OrangePeach)
                }
            }
        }

        // Leaderboard Card
        item {
            SectionOutletCard(
                outletTag = "community_leaderboard",
                title = "Live Leaderboard",
                subtitle = "$boardScope · $boardPeriod",
                icon = Icons.Rounded.Leaderboard,
                collapsible = false
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Friends", "Global").forEach { s ->
                        FilterChip(selected = boardScope == s, onClick = { boardScope = s }, label = { Text(s) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Daily", "Weekly", "All-Time").forEach { p ->
                        FilterChip(selected = boardPeriod == p, onClick = { boardPeriod = p }, label = { Text(p) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                leaderboard.forEachIndexed { idx, (name, xp, streak) ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = if (name.contains("(You)")) OrangeDarkContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("#${idx + 1}", style = MaterialTheme.typography.labelMedium, color = if (idx == 0) OrangeBright else WarmTextSecondary, modifier = Modifier.width(32.dp))
                            Text(name, style = MaterialTheme.typography.bodyMedium, fontWeight = if (name.contains("(You)")) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1f))
                            Text("$xp XP · ${streak}d", style = MaterialTheme.typography.labelMedium, color = OrangePeach)
                        }
                    }
                }
            }
        }

        // Quick Post Status Composer
        item {
            SectionOutletCard(
                outletTag = "community_post",
                title = "Share a Milestone",
                subtitle = "Visibility: ${profile.shareVisibility}",
                icon = Icons.Rounded.PostAdd,
                collapsible = true
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Public", "Friends", "Private").forEach { vis ->
                        FilterChip(selected = profile.shareVisibility == vis, onClick = { vm.setShareVisibility(vis) }, label = { Text(vis) })
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = postText,
                    onValueChange = { postText = it },
                    label = { Text("What are you working on right now?") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Daily Check-in", "Studying Now", "Workout Locked", "Harada 64").forEach { t ->
                        FilterChip(selected = postTag == t, onClick = { postTag = t }, label = { Text(t) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        if (postText.isNotBlank()) {
                            vm.postToCommunity(postText, postTag, profile.shareVisibility)
                            postText = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("publish_community_post_btn")
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Post Status")
                }
            }
        }

        item {
            Text("Activity & Schedule Feed", style = MaterialTheme.typography.titleMedium)
        }

        items(posts, key = { it.id }) { post ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier.size(38.dp).clip(CircleShape).background(if (post.isUser) OrangeVibrant else FriendBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(post.authorName.take(1).uppercase(), style = MaterialTheme.typography.titleSmall, color = ObsidianBg, fontWeight = FontWeight.Bold)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(post.authorName, style = MaterialTheme.typography.titleSmall)
                            Text("${post.authorHandle} · ${post.timeAgo} · ${post.visibility}", style = MaterialTheme.typography.labelSmall, color = WarmTextMuted)
                        }
                        Surface(shape = RoundedCornerShape(8.dp), color = OrangeSubtleSurface) {
                            Text("+${post.xpBadge} XP", style = MaterialTheme.typography.labelSmall, color = OrangePeach, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Text(post.activityTag, style = MaterialTheme.typography.labelSmall, color = OrangeBright, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                    Text(post.content, style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = { vm.togglePostReaction(post, "fire") }) { Text("🔥 ${post.fireCount}") }
                        FilledTonalButton(onClick = { vm.togglePostReaction(post, "clap") }) { Text("👏 ${post.clapCount}") }
                        FilledTonalButton(onClick = { vm.togglePostReaction(post, "flex") }) { Text("💪 ${post.flexCount}") }
                    }
                }
            }
        }
    }
}
