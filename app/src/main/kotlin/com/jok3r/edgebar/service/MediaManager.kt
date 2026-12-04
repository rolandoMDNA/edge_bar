package com.jok3r.edgebar.service

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import com.jok3r.edgebar.BuildConfig

class MediaManager(private val context: Context) {
    private val mediaSessionManager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private val notificationServiceComponent = ComponentName(
        context.packageName,
        "com.jok3r.edgebar.service.EdgeNotificationService"
    )

    private var activeController: MediaController? = null
    private var fallbackMediaActive = false

    var onMediaUpdate: ((title: String?, artist: String?, isPlaying: Boolean, hasActiveMedia: Boolean, albumArt: Bitmap?) -> Unit)? = null

    private val callback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            updateMediaState()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            updateMediaState()
        }
    }

    private val sessionListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        updateActiveController(controllers)
    }

    // Fallback universal sin permisos sensibles: detecta música en reproducción mediante AudioManager
    private val audioPlaybackCallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        object : AudioManager.AudioPlaybackCallback() {
            override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>?) {
                if (activeController != null) return
                val hasMediaUsage = configs?.any { cfg ->
                    cfg.audioAttributes?.usage == AudioAttributes.USAGE_MEDIA ||
                            cfg.audioAttributes?.usage == AudioAttributes.USAGE_UNKNOWN
                } == true

                mainHandler.postDelayed({
                    if (activeController == null) {
                        val musicActive = audioManager.isMusicActive && hasMediaUsage
                        if (musicActive) {
                            fallbackMediaActive = true
                            onMediaUpdate?.invoke(
                                "Audio en reproducción",
                                "Controles multimedia listos",
                                true,
                                true,
                                null
                            )
                        } else if (fallbackMediaActive) {
                            fallbackMediaActive = false
                            onMediaUpdate?.invoke(null, null, false, false, null)
                        }
                    }
                }, 180L)
            }
        }
    } else null

    fun startListening() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && audioPlaybackCallback != null) {
            audioManager.registerAudioPlaybackCallback(audioPlaybackCallback, mainHandler)
        }

        if (BuildConfig.HAS_NOTIFICATION_LISTENER) {
            try {
                val controllers = mediaSessionManager.getActiveSessions(notificationServiceComponent)
                updateActiveController(controllers)
                mediaSessionManager.addOnActiveSessionsChangedListener(sessionListener, notificationServiceComponent)
            } catch (_: SecurityException) {
                // Permiso de notificaciones aún no activado; operará con AudioPlaybackCallback
            } catch (_: Exception) {
            }
        }

        // Comprobación inicial por AudioManager si no hay MediaController activo
        if (activeController == null && audioManager.isMusicActive) {
            fallbackMediaActive = true
            onMediaUpdate?.invoke(
                "Audio en reproducción",
                "Controles multimedia listos",
                true,
                true,
                null
            )
        }
    }

    fun refreshSessionListener() {
        if (!BuildConfig.HAS_NOTIFICATION_LISTENER) return
        try {
            mediaSessionManager.removeOnActiveSessionsChangedListener(sessionListener)
            val controllers = mediaSessionManager.getActiveSessions(notificationServiceComponent)
            updateActiveController(controllers)
            mediaSessionManager.addOnActiveSessionsChangedListener(sessionListener, notificationServiceComponent)
        } catch (_: Exception) {
        }
    }

    fun stopListening() {
        mainHandler.removeCallbacksAndMessages(null)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && audioPlaybackCallback != null) {
            try {
                audioManager.unregisterAudioPlaybackCallback(audioPlaybackCallback)
            } catch (_: Exception) {
            }
        }
        try {
            activeController?.unregisterCallback(callback)
            if (BuildConfig.HAS_NOTIFICATION_LISTENER) {
                mediaSessionManager.removeOnActiveSessionsChangedListener(sessionListener)
            }
        } catch (_: Exception) {
        }
    }

    private fun updateActiveController(controllers: List<MediaController>?) {
        activeController?.unregisterCallback(callback)
        activeController = controllers?.firstOrNull()
        activeController?.registerCallback(callback)
        updateMediaState()
    }

    private fun updateMediaState() {
        val controller = activeController
        if (controller == null) {
            if (audioManager.isMusicActive) {
                fallbackMediaActive = true
                onMediaUpdate?.invoke(
                    "Audio en reproducción",
                    "Controles multimedia listos",
                    true,
                    true,
                    null
                )
            } else {
                fallbackMediaActive = false
                onMediaUpdate?.invoke(null, null, false, false, null)
            }
            return
        }

        fallbackMediaActive = false
        val playbackState = controller.playbackState
        val isPlaying = playbackState?.state == PlaybackState.STATE_PLAYING
        val hasActiveMedia = playbackState != null &&
                playbackState.state != PlaybackState.STATE_NONE &&
                playbackState.state != PlaybackState.STATE_STOPPED

        val metadata = controller.metadata
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
        val albumArt = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)

        onMediaUpdate?.invoke(title, artist, isPlaying, hasActiveMedia, albumArt)
    }

    private fun sendMediaKey(keyCode: Int) {
        try {
            audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
            mainHandler.postDelayed({
                if (activeController == null) {
                    val playing = audioManager.isMusicActive
                    onMediaUpdate?.invoke(
                        "Audio en reproducción",
                        if (playing) "Controles multimedia listos" else "En pausa",
                        playing,
                        true,
                        null
                    )
                }
            }, 220L)
        } catch (_: Exception) {
        }
    }

    fun togglePlayPause() {
        val controller = activeController
        if (controller != null) {
            val state = controller.playbackState?.state
            if (state == PlaybackState.STATE_PLAYING) {
                controller.transportControls.pause()
            } else {
                controller.transportControls.play()
            }
        } else {
            sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        }
    }

    fun skipToNext() {
        val controller = activeController
        if (controller != null) {
            controller.transportControls.skipToNext()
        } else {
            sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
        }
    }

    fun skipToPrevious() {
        val controller = activeController
        if (controller != null) {
            controller.transportControls.skipToPrevious()
        } else {
            sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        }
    }

    fun launchMediaApp() {
        try {
            activeController?.sessionActivity?.send()
        } catch (_: Exception) {
        }
    }
}
