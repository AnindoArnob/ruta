package com.omersusin.ruta.service

import android.content.ComponentName
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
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
 * Reads active media sessions for the live screen's now-playing strip and
 * exposes transport controls for that session. Android only gives access to
 * media sessions to apps the user has granted notification access
 * (Settings → Now playing toggle + system grant). Ruta never opens another
 * app to control playback; the buttons talk to the active session directly.
 */
class NowPlayingListenerService : NotificationListenerService() {

    private var boundController: MediaController? = null
    private var sessionsListenerRegistered: Boolean = false

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            refresh()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            refresh()
        }

        override fun onSessionDestroyed() {
            refresh()
        }
    }

    private val sessionsChangedListener =
        MediaSessionManager.OnActiveSessionsChangedListener { refresh() }

    override fun onListenerConnected() {
        super.onListenerConnected()
        activeInstance = java.lang.ref.WeakReference(this)
        sessionsListenerRegistered = try {
            val sessionManager =
                getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager
            sessionManager.addOnActiveSessionsChangedListener(
                sessionsChangedListener,
                ComponentName(this, NowPlayingListenerService::class.java),
                Handler(Looper.getMainLooper()),
            )
            true
        } catch (_: Exception) {
            // The listener still refreshes on notification events below.
            false
        }
        refresh()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (!sessionsListenerRegistered) refresh()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (!sessionsListenerRegistered) refresh()
    }

    override fun onListenerDisconnected() {
        activeInstance = null
        sessionsListenerRegistered = false
        try {
            val sessionManager =
                getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager
            sessionManager.removeOnActiveSessionsChangedListener(sessionsChangedListener)
        } catch (_: Exception) {
            // Service is going away; detach below is best effort.
        }
        detachController()
        activeController = null
        state.value = NowPlayingUiState()
    }

    private fun detachController() {
        val controller = boundController ?: return
        runCatching { controller.unregisterCallback(controllerCallback) }
        boundController = null
    }

    private fun downscaleArtwork(bitmap: Bitmap?, maxSize: Int = 192): Bitmap? {
        if (bitmap == null || bitmap.isRecycled) return null
        val largest = maxOf(bitmap.width, bitmap.height)
        if (largest <= maxSize || largest <= 0) return bitmap
        val scale = maxSize.toFloat() / largest.toFloat()
        val width = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val height = (bitmap.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, width, height, true)
    }

    private fun refresh() {
        // Avoid decoding album artwork and polling sessions all day while idle;
        // the now-playing strip only renders on the live workout screen.
        if (!StepService.liveState.value.isRecording) {
            detachController()
            activeController = null
            if (state.value.title.isNotEmpty() || state.value.artwork != null || state.value.isPlaying) {
                state.value = NowPlayingUiState()
            }
            return
        }
        try {
            val sessionManager =
                getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager
            val sessions = sessionManager.getActiveSessions(
                ComponentName(this, NowPlayingListenerService::class.java),
            ) ?: emptyList()
            val currentToken = activeController?.sessionToken
            val selected = sessions.firstOrNull {
                it.playbackState?.state == PlaybackState.STATE_PLAYING
            }
                ?: sessions.firstOrNull { it.sessionToken == currentToken }
                ?: sessions.firstOrNull {
                    !it.metadata
                        ?.getString(MediaMetadata.METADATA_KEY_TITLE)
                        .isNullOrBlank()
                }
                ?: sessions.firstOrNull()
            val bound = boundController
            val controller = if (
                selected != null &&
                bound != null &&
                selected.sessionToken == bound.sessionToken
            ) {
                bound
            } else {
                detachController()
                if (selected != null) {
                    runCatching { selected.registerCallback(controllerCallback) }
                    boundController = selected
                }
                selected
            }
            activeController = controller
            if (controller == null) {
                state.value = NowPlayingUiState()
                return
            }
            val metadata = controller.metadata
            val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING
            val rawArtwork = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            state.value = NowPlayingUiState(
                title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
                    ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
                    ?: "",
                artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                    ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                    ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
                    ?: "",
                isPlaying = playing,
                artwork = downscaleArtwork(rawArtwork),
            )
        } catch (_: Exception) {
            // Sessions can vanish mid-read; the strip simply hides.
            detachController()
            activeController = null
            state.value = NowPlayingUiState()
        }
    }

    companion object {
        val state = MutableStateFlow(NowPlayingUiState())

        // The session the UI's transport buttons talk to. Updated on every
        // refresh; stale controllers fail silently inside runCatching.
        @Volatile
        private var activeController: MediaController? = null

        @Volatile
        private var activeInstance: java.lang.ref.WeakReference<NowPlayingListenerService>? = null

        fun requestRefresh() {
            activeInstance?.get()?.refresh()
        }

        fun clear() {
            activeInstance?.get()?.detachController()
            activeController = null
            state.value = NowPlayingUiState()
        }

        fun play() {
            val controller = activeController ?: return
            runCatching {
                controller.transportControls.play()
                state.value = state.value.copy(isPlaying = true)
            }
        }

        fun pause() {
            val controller = activeController ?: return
            runCatching {
                controller.transportControls.pause()
                state.value = state.value.copy(isPlaying = false)
            }
        }

        fun skipToNext() {
            val controller = activeController ?: return
            runCatching { controller.transportControls.skipToNext() }
        }

        fun skipToPrevious() {
            val controller = activeController ?: return
            runCatching { controller.transportControls.skipToPrevious() }
        }
    }
}
