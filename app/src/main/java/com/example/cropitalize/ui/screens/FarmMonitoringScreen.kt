package com.example.cropitalize.ui.screens

import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.R
import com.example.cropitalize.data.model.FarmMonitoringRecord
import com.example.cropitalize.data.streaming.DefaultFarmStreamGateway
import com.example.cropitalize.data.streaming.FarmExoPlayerFactory
import com.example.cropitalize.data.streaming.StreamConnectionState
import com.example.cropitalize.ui.components.EmptyStateCard
import com.example.cropitalize.ui.components.SectionHeader
import com.example.cropitalize.ui.components.StatusPill
import com.example.cropitalize.ui.components.toneForStatus
import com.example.cropitalize.ui.theme.JetBrainsMonoFamily

@Composable
fun FarmMonitoringScreen(
    records: List<FarmMonitoringRecord>,
    modifier: Modifier = Modifier
) {
    val gateway = remember { DefaultFarmStreamGateway() }
    var activeStreamRecord by remember { mutableStateOf<FarmMonitoringRecord?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Farm Monitoring & Live Feeds",
                subtitle = "Crop telemetry, field imagery, and modular RTSP-to-HLS / WebRTC webcam feeds"
            )
        }

        if (records.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.VideocamOff,
                    title = "No Authorized Farm Feeds",
                    description = "Farm monitoring telemetry and camera feeds appear here once assigned or authorized by administrators."
                )
            }
        } else {
            items(records, key = { it.id }) { record ->
                val streamState = remember(record) { gateway.resolveStreamState(record) }
                FarmMonitoringCard(
                    record = record,
                    streamState = streamState,
                    onOpenStream = { activeStreamRecord = record }
                )
            }
        }
    }

    activeStreamRecord?.let { record ->
        val state = gateway.resolveStreamState(record)
        LiveCameraStreamDialog(
            record = record,
            streamState = state,
            onDismiss = { activeStreamRecord = null }
        )
    }
}

@Composable
private fun FarmMonitoringCard(
    record: FarmMonitoringRecord,
    streamState: StreamConnectionState,
    onOpenStream: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(record.projectTitle, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Stage: ${record.growthStage}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(label = record.cameraStatus, tone = toneForStatus(record.cameraStatus))
            }

            if (record.imageUrl.isNotBlank()) {
                AsyncImage(
                    model = record.imageUrl,
                    contentDescription = "${record.projectTitle} field image",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            } else {
                Image(
                    painter = painterResource(R.drawable.img_cropitalize_hero),
                    contentDescription = "${record.projectTitle} field preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Soil Moisture", style = MaterialTheme.typography.labelSmall)
                        Text(
                            "${String.format("%.1f", record.moisturePercent)}%",
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = JetBrainsMonoFamily
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Stream Gateway", style = MaterialTheme.typography.labelSmall)
                        Text(
                            record.streamProtocol,
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = JetBrainsMonoFamily
                        )
                    }
                }
            }

            Text(record.healthNote, style = MaterialTheme.typography.bodySmall)

            val buttonLabel = when (streamState) {
                is StreamConnectionState.LiveHls -> "Open Live HLS Camera"
                is StreamConnectionState.ExternalWebRtcGateway -> "Inspect WebRTC Gateway"
                StreamConnectionState.Offline -> "Camera Offline — View Status"
                StreamConnectionState.Unconfigured -> "Stream Not Connected Yet"
                is StreamConnectionState.Error -> "Inspect Stream Configuration"
                StreamConnectionState.Connecting -> "Connecting..."
            }
            OutlinedButton(
                onClick = onOpenStream,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Icon(
                    if (streamState is StreamConnectionState.LiveHls) Icons.Rounded.Videocam else Icons.Rounded.Sensors,
                    contentDescription = null
                )
                Spacer(Modifier.width(8.dp))
                Text(buttonLabel)
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun LiveCameraStreamDialog(
    record: FarmMonitoringRecord,
    streamState: StreamConnectionState,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var playerStatus by remember { mutableStateOf("Connecting to stream...") }
    var playerError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(record.projectTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (streamState) {
                    is StreamConnectionState.LiveHls -> {
                        var exoPlayer by remember { mutableStateOf<ExoPlayer?>(null) }
                        DisposableEffect(streamState.url) {
                            val created = FarmExoPlayerFactory.createHlsPlayer(
                                context = context,
                                hlsUrl = streamState.url,
                                onBuffering = { playerStatus = "Buffering HLS stream..." },
                                onReady = {
                                    playerStatus = "LIVE HLS CONNECTED"
                                    playerError = null
                                },
                                onError = { err -> playerError = err }
                            )
                            exoPlayer = created
                            onDispose {
                                created.release()
                                exoPlayer = null
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            if (exoPlayer != null) {
                                AndroidView(
                                    factory = { ctx ->
                                        PlayerView(ctx).apply {
                                            useController = true
                                            player = exoPlayer
                                        }
                                    },
                                    update = { view -> view.player = exoPlayer },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Text(
                            playerError ?: playerStatus,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (playerError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    }
                    is StreamConnectionState.ExternalWebRtcGateway -> {
                        Text(
                            "WebRTC Gateway Endpoint Configured:\n${streamState.signalingUrl}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMonoFamily
                        )
                        Text(
                            "Connect an external WebRTC peer signaling provider to FarmStreamGateway to render real-time peer frames here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StreamConnectionState.Offline -> {
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.errorContainer) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.VideocamOff, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                Text(
                                    "Camera is currently offline at the farm site. Live streaming is unavailable until the field camera reconnects.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                    StreamConnectionState.Unconfigured -> {
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.LinkOff, contentDescription = null)
                                Text(
                                    "No live camera URL has been configured for this plot yet. Administrators can attach an RTSP-to-HLS (.m3u8) or WebRTC gateway URL from the Admin Console.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                    is StreamConnectionState.Error -> {
                        Text(streamState.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    StreamConnectionState.Connecting -> {
                        CircularProgressIndicator()
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
