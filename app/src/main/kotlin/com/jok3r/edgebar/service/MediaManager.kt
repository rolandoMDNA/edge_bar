package com.jok3r.edgebar.service

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState

class MediaManager(private val context: Context) {
    private val mediaSessionManager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
    private val componentName = ComponentName(context, EdgeNotificationService::class.java)
    
    private var activeController: MediaController? = null
    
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

    fun startListening() {
        try {
            val controllers = mediaSessionManager.getActiveSessions(componentName)
            updateActiveController(controllers)
            mediaSessionManager.addOnActiveSessionsChangedListener(sessionListener, componentName)
        } catch (e: SecurityException) {
            // Notification Listener permission not granted yet
        }
    }

    fun stopListening() {
        try {
            activeController?.unregisterCallback(callback)
            mediaSessionManager.removeOnActiveSessionsChangedListener(sessionListener)
        } catch (e: Exception) {
            // Ignored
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
            onMediaUpdate?.invoke(null, null, false, false, null)
            return
        }

        val playbackState = controller.playbackState
        val isPlaying = playbackState?.state == PlaybackState.STATE_PLAYING
        val hasActiveMedia = playbackState != null && playbackState.state != PlaybackState.STATE_NONE && playbackState.state != PlaybackState.STATE_STOPPED

        val metadata = controller.metadata
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
        val albumArt = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) 
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)

        onMediaUpdate?.invoke(title, artist, isPlaying, hasActiveMedia, albumArt)
    }

    fun togglePlayPause() {
        val controller = activeController ?: return
        val state = controller.playbackState?.state
        if (state == PlaybackState.STATE_PLAYING) {
            controller.transportControls.pause()
        } else {
            controller.transportControls.play()
        }
    }

    fun skipToNext() {
        activeController?.transportControls?.skipToNext()
    }

    fun skipToPrevious() {
        activeController?.transportControls?.skipToPrevious()
    }

    fun launchMediaApp() {
        try {
            activeController?.sessionActivity?.send()
        } catch (e: Exception) {
            // Ignored
        }
    }
}
