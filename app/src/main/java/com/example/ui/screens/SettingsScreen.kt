package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.RazaberryViewModel
import com.example.ui.components.OrangeProgressBar
import com.example.ui.components.SectionOutletCard
import com.example.ui.theme.*
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    vm: RazaberryViewModel,
    onNavigate: (String) -> Unit,
    userEmail: String = "",
    onSignOut: () -> Unit = {}
) {
    val profile by vm.profile.collectAsState()
    val templates by vm.templates.collectAsState()
    val accent = LocalRazaberryAccent.current
    var showResetConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Settings & Studio", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Customize dark-mode accent glow, onboarding & templates",
                    style = MaterialTheme.typography.bodySmall,
                    color = accent.soft
                )
            }
        }

        // DARK-MODE ACCENT GLOW CUSTOMIZATION PANEL
        item {
            SectionOutletCard(
                outletTag = "accent_glow_studio",
                title = "Dark-Mode Accent Glow",
                subtitle = "${accent.preset.displayName} · ${(profile.accentGlowIntensity * 100).roundToInt()}% glow",
                icon = Icons.Rounded.Palette,
                accentColor = accent.primary,
                collapsible = false
            ) {
                // Live dark-mode preview card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = ObsidianCard,
                    border = BorderStroke(
                        width = 1.4.dp,
                        color = accent.primary.copy(alpha = accent.borderGlowAlpha)
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        accent.primary.copy(alpha = accent.ambientGlowAlpha),
                                        Color.Transparent
                                    ),
                                    radius = 480f
                                )
                            )
                            .padding(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(accent.primary.copy(alpha = 0.22f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.Bolt,
                                            contentDescription = null,
                                            tint = accent.bright,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            "LIVE PREVIEW · ${accent.preset.displayName.uppercase()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent.soft
                                        )
                                        Text(
                                            "Evening Workout · 5:00 PM",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = WarmTextPrimary
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = accent.darkContainer,
                                    border = BorderStroke(1.dp, accent.primary.copy(alpha = accent.borderGlowAlpha))
                                ) {
                                    Text(
                                        "+25 XP",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent.glowHighlight,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            OrangeProgressBar(
                                progress = 0.72f,
                                color = accent.primary,
                                heightDp = 7
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    "Choose Accent Swatch",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))

                // 2x2 Grid of curated dark-mode accent presets
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AccentPreset.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { preset ->
                                val isSelected = accent.preset == preset
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 68.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { vm.setAccentPreset(preset.key, preset.displayName) }
                                        .testTag("accent_swatch_${preset.key.lowercase()}"),
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isSelected) preset.darkContainer.copy(alpha = 0.9f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(
                                        width = if (isSelected) 1.6.dp else 1.dp,
                                        color = if (isSelected) preset.primary else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.radialGradient(
                                                        listOf(preset.glowHighlight, preset.bright, preset.primary)
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    Icons.Rounded.Check,
                                                    contentDescription = "Selected",
                                                    tint = Color(0xFF1A0904),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                preset.displayName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                color = if (isSelected) preset.glowHighlight else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                preset.tagline,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSelected) preset.soft else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Glow Intensity", style = MaterialTheme.typography.labelLarge)
                    Text(
                        when {
                            profile.accentGlowIntensity < 0.42f -> "Subtle · ${(profile.accentGlowIntensity * 100).roundToInt()}%"
                            profile.accentGlowIntensity < 0.8f -> "Balanced · ${(profile.accentGlowIntensity * 100).roundToInt()}%"
                            else -> "Radiant · ${(profile.accentGlowIntensity * 100).roundToInt()}%"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = accent.soft
                    )
                }
                Slider(
                    value = profile.accentGlowIntensity,
                    onValueChange = { vm.setAccentGlowIntensity(it) },
                    valueRange = 0.15f..1.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = accent.bright,
                        activeTrackColor = accent.primary,
                        inactiveTrackColor = accent.darkContainer
                    ),
                    modifier = Modifier.testTag("accent_glow_slider")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Subtle" to 0.30f, "Balanced" to 0.65f, "Radiant" to 1.0f).forEach { (label, level) ->
                        val active = kotlin.math.abs(profile.accentGlowIntensity - level) < 0.12f
                        FilterChip(
                            selected = active,
                            onClick = { vm.setAccentGlowIntensity(level) },
                            label = { Text(label) },
                            modifier = Modifier.weight(1f).testTag("glow_preset_${label.lowercase()}")
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (!profile.darkMode) "Switch to Dark Mode to see full ambient glow."
                        else "Applies instantly to borders, pills, hero cards & XP chart.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            vm.setAccentPreset(AccentPreset.ORANGE.key, AccentPreset.ORANGE.displayName)
                            vm.setAccentGlowIntensity(0.7f)
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("reset_accent_glow_btn")
                    ) {
                        Text("Default")
                    }
                }
            }
        }

        // Theme & Quick Preferences
        item {
            SectionOutletCard(
                outletTag = "settings_appearance",
                title = "Appearance & Gender Gate",
                subtitle = if (profile.darkMode) "Dark Mode active (default)" else "Light Mode active",
                icon = Icons.Rounded.DarkMode,
                collapsible = false
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Dark Mode", style = MaterialTheme.typography.titleSmall)
                    Switch(
                        checked = profile.darkMode,
                        onCheckedChange = { vm.toggleDarkMode() },
                        modifier = Modifier.testTag("settings_dark_mode_switch")
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text("Gender Gate (Cycle Tracker only appears for Female)", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(4.dp))
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Male", "Female", "Prefer not to say").forEach { g ->
                        FilterChip(
                            selected = profile.gender == g,
                            onClick = { vm.saveProfile(profile.copy(gender = g), false) },
                            label = { Text(g) },
                            modifier = Modifier.testTag("settings_gender_${g.lowercase().replace(" ", "_")}")
                        )
                    }
                }
                if (profile.gender == "Female") {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { onNavigate(Routes.CYCLE) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Favorite, contentDescription = null, tint = CycleRose, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open Cycle Tracker", color = CycleRoseSoft)
                    }
                }
            }
        }

        // Profile Summary & Onboarding Editor
        item {
            SectionOutletCard(
                outletTag = "settings_lifestyle",
                title = "Onboarding & Lifestyle Anchors",
                subtitle = "Editing recalculates your Daily Routine automatically",
                icon = Icons.Rounded.Tune,
                collapsible = false
            ) {
                SettingRow("Name / Course", "${profile.name} · ${profile.collegeCourse}")
                SettingRow("Wake / Bedtime", "${profile.wakeUpTime} – ${profile.bedtime}")
                SettingRow("College Hours", "${profile.collegeStart} – ${profile.collegeEnd} (${profile.commuteMins}m commute)")
                SettingRow("Evening Workout", "${profile.workoutStartTime} · ${profile.workoutDurationMins}m · ${profile.workoutSplit}")
                SettingRow("Break Defaults", "${profile.studyBreakMins}m study · ${profile.recoveryBreakMins}m rec · ${profile.postCollegeUnwindMins}m unwind")
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = { vm.openOnboarding() }, modifier = Modifier.weight(1f).testTag("settings_edit_onboarding_btn")) {
                        Text("Edit All Inputs")
                    }
                    OutlinedButton(onClick = { vm.openShareModal() }, modifier = Modifier.weight(1f)) {
                        Text("Share Plan")
                    }
                }
            }
        }

        // Template Studio
        item {
            Text("Template Studio (${templates.size})", style = MaterialTheme.typography.titleMedium)
        }
        items(templates, key = { it.id }) { t ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${t.scope.uppercase()} · ${t.mode}", style = MaterialTheme.typography.labelSmall, color = accent.bright)
                        Text(t.name, style = MaterialTheme.typography.titleSmall)
                        Text(t.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(t.configDetail, style = MaterialTheme.typography.labelSmall, color = WarmTextMuted)
                    }
                    FilledTonalButton(onClick = { vm.applyTemplate(t) }) { Text("Apply") }
                }
            }
        }

        // Account & Sign Out
        if (userEmail.isNotBlank()) {
            item {
                SectionOutletCard(
                    outletTag = "account_cloud_card",
                    title = "Account & Cloud Sync",
                    subtitle = userEmail,
                    icon = Icons.Rounded.VerifiedUser,
                    accentColor = accent.primary,
                    collapsible = false
                ) {
                    Text(
                        "Your RAZABERRY CONNECT profile, friendships, shared schedules, and private HER records are isolated to this Google account.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.fillMaxWidth().testTag("settings_sign_out_btn")
                    ) {
                        Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sign Out")
                    }
                }
            }
        }

        // Danger / Reset
        item {
            OutlinedButton(
                onClick = { showResetConfirm = true },
                border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = ErrorCoral, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reset Demo Data & Re-run Onboarding", color = ErrorCoral)
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset Setup?") },
            text = { Text("This clears local changes and restores the starter CSE student demo data, then opens Onboarding.") },
            confirmButton = {
                Button(onClick = {
                    showResetConfirm = false
                    vm.resetSetup()
                }) { Text("Reset") }
            },
            dismissButton = { TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SettingRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
    }
}
