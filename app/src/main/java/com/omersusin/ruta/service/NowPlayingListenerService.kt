package com.omersusin.ruta.service

import android.content.ComponentName
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow

/** Snapshot of whatever media session is currently playing (if allowed). */
data class NowPlayingUiState(
    val title: String = "",
    val artist: String = "",
    val isPlaying: Boolean = false,
    val artwork: Bitmap? = null,
)

/**
 * Reads active media sessions for the live screen's now-playing pill.
 * Android only exposes playback metadata to apps the user has granted
 * notification access (Settings → Now playing toggle + system grant).
 * Ruta never controls playback — it only mirrors what is already playing.
 */
class NowPlayingListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        refresh()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refresh()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refresh()
    }

    override fun onListenerDisconnected() {
        activeController = null
        state.value = NowPlayingUiState()
    }

    private fun refresh() {
        try {
            val sessionManager =
                getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager
            val sessions = sessionManager.getActiveSessions(
                ComponentName(this, NowPlayingListenerService::class.java),
            ) ?: emptyList()
            val controller = sessions.firstOrNull {
                it.playbackState?.state == PlaybackState.STATE_PLAYING
            } ?: sessions.firstOrNull()
            activeController = controller
            val metadata = controller?.metadata
            val playing = controller?.playbackState?.state == PlaybackState.STATE_PLAYING
            state.value = NowPlayingUiState(
                title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "",
                artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: "",
                isPlaying = playing,
                artwork = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART),
            )
        } catch (e: Exception) {
            // Sessions can vanish mid-read; the pill simply hides.
            state.value = NowPlayingUiState()
        }
    }

    companion object {
        val state = MutableStateFlow(NowPlayingUiState())

        // The session the UI's transport buttons talk to. Updated on every
        // refresh; stale controllers fail silently inside runCatching.
        @Volatile
        private var activeController: MediaController? = null

        fun play() {
            runCatching { activeController?.transportControls?.play() }
        }

        fun pause() {
            runCatching { activeController?.transportControls?.pause() }
        }

        fun skipToNext() {
            runCatching { activeController?.transportControls?.skipToNext() }
        }

        fun skipToPrevious() {
            runCatching { activeController?.transportControls?.skipToPrevious() }
        }
    }
}
