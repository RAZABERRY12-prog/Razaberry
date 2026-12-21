package com.example.cropitalize.data.streaming

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.cropitalize.data.model.FarmMonitoringRecord
import com.example.cropitalize.data.model.StreamProtocol

sealed interface StreamConnectionState {
    data object Unconfigured : StreamConnectionState
    data object Offline : StreamConnectionState
    data object Connecting : StreamConnectionState
    data class LiveHls(val url: String) : StreamConnectionState
    data class ExternalWebRtcGateway(val signalingUrl: String) : StreamConnectionState
    data class Error(val reason: String) : StreamConnectionState
}

/**
 * Modular camera streaming contract allowing an external RTSP-to-HLS media server
 * (e.g., MediaMTX / Wowza / Cloud CDN) or WebRTC gateway to be attached without
 * altering UI components or fabricating fake video feeds.
 */
interface FarmStreamGateway {
    fun resolveStreamState(record: FarmMonitoringRecord): StreamConnectionState
}

class DefaultFarmStreamGateway : FarmStreamGateway {
    override fun resolveStreamState(record: FarmMonitoringRecord): StreamConnectionState {
        val protocol = StreamProtocol.fromWire(record.streamProtocol)
        val url = record.streamUrl.trim()
        return when {
            record.cameraStatus.equals("offline", ignoreCase = true) ->
                StreamConnectionState.Offline
            protocol == StreamProtocol.NONE || url.isBlank() ||
                record.cameraStatus.equals("unconfigured", ignoreCase = true) ->
                StreamConnectionState.Unconfigured
            protocol == StreamProtocol.HLS && isValidHttpStreamUrl(url) ->
                StreamConnectionState.LiveHls(url)
            protocol == StreamProtocol.WEBRTC && isValidWebRtcEndpoint(url) ->
                StreamConnectionState.ExternalWebRtcGateway(url)
            else -> StreamConnectionState.Error(
                "Unsupported or invalid stream endpoint (${protocol.label}). Configure an HTTPS HLS (.m3u8) or WebRTC signaling gateway."
            )
        }
    }

    private fun isValidHttpStreamUrl(url: String): Boolean {
        val parsed = runCatching { java.net.URI(url) }.getOrNull() ?: return false
        val scheme = parsed.scheme?.lowercase()
        return (scheme == "https" || scheme == "http") && !parsed.host.isNullOrBlank()
    }

    private fun isValidWebRtcEndpoint(url: String): Boolean {
        val parsed = runCatching { java.net.URI(url) }.getOrNull() ?: return false
        val scheme = parsed.scheme?.lowercase()
        return (scheme == "https" || scheme == "wss") && !parsed.host.isNullOrBlank()
    }
}

object FarmExoPlayerFactory {
    fun createHlsPlayer(
        context: Context,
        hlsUrl: String,
        onBuffering: () -> Unit,
        onReady: () -> Unit,
        onError: (String) -> Unit
    ): ExoPlayer {
        val player = ExoPlayer.Builder(context).build()
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_BUFFERING -> onBuffering()
                    Player.STATE_READY -> onReady()
                    else -> Unit
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                onError(error.localizedMessage ?: "Unable to connect to live farm stream.")
            }
        })
        val mediaItem = MediaItem.Builder()
            .setUri(hlsUrl)
            .setMimeType(MimeTypes.APPLICATION_M3U8)
            .build()
        player.setMediaItem(mediaItem)
        player.prepare()
        player.playWhenReady = true
        return player
    }
}
