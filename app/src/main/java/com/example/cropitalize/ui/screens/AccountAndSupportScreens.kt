package com.example.cropitalize.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.cropitalize.data.model.UserRole
import com.example.cropitalize.ui.auth.resolveDefaultWebClientId
import com.example.cropitalize.ui.components.*
import com.example.cropitalize.ui.viewmodel.CropitalizeUiState

@Composable
fun AccountHubScreen(
    state: CropitalizeUiState,
    darkThemeEnabled: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onSwitchDemoRole: (UserRole) -> Unit,
    onExitDemoMode: () -> Unit,
    onSignOut: () -> Unit,
    onSendSupportMessage: (String, String) -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    val role = UserRole.fromWire(state.userAccount?.role)
    val context = LocalContext.current
    val firebaseReady = remember(context) { resolveDefaultWebClientId(context) != null }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Profile & App") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Alerts (${state.notifications.size})") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Support") })
        }

        when (tab) {
            0 -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(state.userAccount?.displayName ?: "Member", style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        state.userAccount?.email.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(label = role.label, tone = StatusTone.SUCCESS)
                            }
                            Text(
                                "Account Status: ${state.userAccount?.accountStatus ?: "active"}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                item {
                    Card(shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Appearance & Platform", style = MaterialTheme.typography.titleMedium)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Dark Theme", style = MaterialTheme.typography.bodyMedium)
                                    Text("Adaptive soil-night palette", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = darkThemeEnabled, onCheckedChange = onToggleDarkTheme)
                            }
                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Firebase Auth & Cloud Sync", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        if (firebaseReady) "google-services.json configured" else "Add app/google-services.json for live cloud sync",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    label = if (firebaseReady) "configured" else "local_demo",
                                    tone = if (firebaseReady) StatusTone.SUCCESS else StatusTone.WARNING
                                )
                            }
                        }
                    }
                }

                if (state.isDemoMode) {
                    item {
                        Card(shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Switch Demo Workspace Role", style = MaterialTheme.typography.titleMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    UserRole.entries.forEach { demoRole ->
                                        FilterChip(
                                            selected = role == demoRole,
                                            onClick = { onSwitchDemoRole(demoRole) },
                                            label = { Text(demoRole.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                                Button(
                                    onClick = onExitDemoMode,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("exit_demo_btn")
                                ) {
                                    Text("Exit Demo Mode & Sign In")
                                }
                            }
                        }
                    }
                } else {
                    item {
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Sign Out")
                        }
                    }
                }
            }

            1 -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.notifications.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.NotificationsNone,
                            title = "No Notifications",
                            description = "Harvest notices, verification updates, and company announcements appear here."
                        )
                    }
                } else {
                    items(state.notifications, key = { it.id }) { item ->
                        Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    StatusPill(label = item.category, tone = StatusTone.INFO)
                                }
                                Text(item.message, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            else -> {
                var subject by remember { mutableStateOf("") }
                var body by remember { mutableStateOf("") }
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Help & Administrator Communication", style = MaterialTheme.typography.titleMedium)
                                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Message to CROPITALIZE Team") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                                Button(
                                    onClick = {
                                        if (subject.isNotBlank() && body.isNotBlank()) {
                                            onSendSupportMessage(subject, body)
                                            subject = ""
                                            body = ""
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Send Message")
                                }
                            }
                        }
                    }
                    items(state.supportMessages, key = { it.id }) { msg ->
                        Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(msg.subject, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    StatusPill(msg.status, toneForStatus(msg.status))
                                }
                                Text(msg.body, style = MaterialTheme.typography.bodySmall)
                                if (msg.adminReply.isNotBlank()) {
                                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                        Text(
                                            "Admin Reply: ${msg.adminReply}",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(10.dp)
                                        )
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
