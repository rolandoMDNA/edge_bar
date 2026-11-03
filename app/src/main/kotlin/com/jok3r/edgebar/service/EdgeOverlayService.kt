package com.jok3r.edgebar.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.Surface
import android.view.WindowManager
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.jok3r.edgebar.AppRepository
import com.jok3r.edgebar.security.EdgeInternalEventBus
import com.jok3r.edgebar.ui.DynamicIslandView
import com.jok3r.edgebar.ui.EdgeOverlayView
import com.jok3r.edgebar.ui.IslandState
import com.jok3r.edgebar.ui.theme.EdgeBarTheme
import kotlinx.coroutines.*

class EdgeOverlayService : Service(), LifecycleOwnerWithSavedState {

    companion object {
        var isRunning = false
    }

    private lateinit var windowManager: WindowManager
    private var islandWindowManager: WindowManager? = null
    private var islandUsingAccessibilityLayer = false

    private lateinit var composeView: ComposeView
    private var islandComposeView: ComposeView? = null
    private lateinit var repository: AppRepository
    private lateinit var windowLayoutParams: WindowManager.LayoutParams
    private var islandLayoutParams: WindowManager.LayoutParams? = null

    private lateinit var displayManager: DisplayManager
    private lateinit var audioManager: AudioManager

    private val isExpandedState = mutableStateOf(false)
    private val isRightEdgeState = mutableStateOf(true)
    private val yPositionState = mutableStateOf(300)

    // Sidebar Styling & Sizing States
    private val handleWidthState = mutableStateOf(14)
    private val handleHeightState = mutableStateOf(80)
    private val menuWidthState = mutableStateOf(76)
    private val handleOpacityState = mutableStateOf(0.85f)
    private val useThemeColorState = mutableStateOf(true)
    private val customBarColorState = mutableStateOf(0xFF4285F4L)

    // Dynamic Island States
    private val isDynamicIslandEnabledState = mutableStateOf(true)
    private val islandState = mutableStateOf(IslandState.COLLAPSED)
    private val batteryPercentState = mutableStateOf(100)
    private val isChargingState = mutableStateOf(false)
    private val notificationTextState = mutableStateOf("")

    // Media States
    private var mediaManager: MediaManager? = null
    private val mediaTitleState = mutableStateOf<String?>(null)
    private val mediaArtistState = mutableStateOf<String?>(null)
    private val isPlayingState = mutableStateOf(false)
    private val hasActiveMediaState = mutableStateOf(false)
    private val albumArtState = mutableStateOf<Bitmap?>(null)

    // Timer States
    private val timerManager = TimerManager()
    private val timerSecondsState = mutableStateOf(0)
    private val isTimerPausedState = mutableStateOf(false)

    // Ringer & Headset & Call States
    private val ringerModeState = mutableStateOf(AudioManager.RINGER_MODE_NORMAL)
    private val headsetNameState = mutableStateOf("Auriculares Conectados")
    private val isCallActiveState = mutableStateOf(false)
    private var initialRingerStickiness = true
    private var initialAudioCallbackSkip = true

    // Rotation / Cutout tracking
    private val currentRotationState = mutableStateOf(Surface.ROTATION_0)
    private val isLandscapeCutoutSideState = mutableStateOf(false)

    // Sizing and positioning
    private val islandXState = mutableStateOf(0)
    private val islandYState = mutableStateOf(0)
    private val islandWidthState = mutableStateOf(120)
    private val islandHeightState = mutableStateOf(36)

    // Feature Toggles
    private val featureMediaState = mutableStateOf(true)
    private val featureCallsState = mutableStateOf(true)
    private val featureNotificationsState = mutableStateOf(true)
    private val featureBatteryState = mutableStateOf(true)
    private val featureRingerState = mutableStateOf(true)
    private val featureTimerState = mutableStateOf(true)
    private val featureHeadsetState = mutableStateOf(true)
    private val featureFollowCutoutState = mutableStateOf(true)

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val store = ViewModelStore()

    private val islandCoroutineScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var islandCollapseJob: Job? = null

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry
    override val viewModelStore: ViewModelStore get() = store

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) {}
        override fun onDisplayRemoved(displayId: Int) {}
        override fun onDisplayChanged(displayId: Int) {
            updateRotationAndIslandPlacement()
        }
    }

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            if (initialAudioCallbackSkip) {
                initialAudioCallbackSkip = false
                return
            }
            if (!isDynamicIslandEnabledState.value || !featureHeadsetState.value) return
            val externalDevice = addedDevices?.firstOrNull {
                it.isSink && (
                    it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER ||
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                    it.type == AudioDeviceInfo.TYPE_USB_HEADSET
                )
            }
            if (externalDevice != null) {
                val prodName = externalDevice.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Auriculares"
                headsetNameState.value = prodName
                expandIslandTemporarily(IslandState.EXPANDED_HEADSET)
            }
        }
    }

    private val islandReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> {
                    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                    val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                            status == BatteryManager.BATTERY_STATUS_FULL

                    if (level != -1 && scale != -1) {
                        val pct = (level * 100 / scale.toFloat()).toInt()
                        batteryPercentState.value = pct
                        if (isCharging != isChargingState.value) {
                            isChargingState.value = isCharging
                            if (isDynamicIslandEnabledState.value && featureBatteryState.value) {
                                expandIslandTemporarily(IslandState.EXPANDED_BATTERY)
                            }
                        }
                    }
                }
                AudioManager.RINGER_MODE_CHANGED_ACTION -> {
                    if (initialRingerStickiness) {
                        initialRingerStickiness = false
                        ringerModeState.value = audioManager.ringerMode
                        return
                    }
                    ringerModeState.value = audioManager.ringerMode
                    if (isDynamicIslandEnabledState.value && featureRingerState.value) {
                        expandIslandTemporarily(IslandState.ACTIVE_RINGER, 2600L)
                    }
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        displayManager = getSystemService(DISPLAY_SERVICE) as DisplayManager
        audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
        repository = AppRepository(this)

        reloadSettingsFromRepository()

        // Suscripción segura al bus de eventos en memoria local (imposible de interceptar o falsificar por otras apps)
        islandCoroutineScope.launch {
            EdgeInternalEventBus.events.collect { event ->
                when (event) {
                    is EdgeInternalEventBus.SecurityEvent.NotificationPosted -> {
                        if (isDynamicIslandEnabledState.value && featureNotificationsState.value) {
                            notificationTextState.value = event.safeContent
                            expandIslandTemporarily(IslandState.EXPANDED_NOTIFICATION, 4000L)
                        }
                    }
                    is EdgeInternalEventBus.SecurityEvent.CallStarted -> {
                        isCallActiveState.value = true
                        if (isDynamicIslandEnabledState.value && featureCallsState.value) {
                            islandState.value = IslandState.ACTIVE_CALL
                        }
                    }
                    is EdgeInternalEventBus.SecurityEvent.CallEnded -> {
                        isCallActiveState.value = false
                        if (islandState.value == IslandState.ACTIVE_CALL) {
                            restoreBaseIslandState()
                        }
                    }
                }
            }
        }

        timerManager.onTimerUpdate = { remaining, paused, finished ->
            timerSecondsState.value = remaining
            isTimerPausedState.value = paused
            if (finished) {
                if (islandState.value == IslandState.ACTIVE_TIMER || islandState.value == IslandState.EXPANDED_TIMER) {
                    restoreBaseIslandState()
                }
            } else if (isDynamicIslandEnabledState.value && featureTimerState.value) {
                if (islandState.value == IslandState.COLLAPSED) {
                    islandState.value = IslandState.ACTIVE_TIMER
                }
            }
        }

        mediaManager = MediaManager(this).apply {
            onMediaUpdate = { title, artist, isPlaying, hasActiveMedia, art ->
                mediaTitleState.value = title
                mediaArtistState.value = artist
                isPlayingState.value = isPlaying
                hasActiveMediaState.value = hasActiveMedia
                albumArtState.value = art

                if (hasActiveMedia && isPlaying && featureMediaState.value) {
                    if (islandState.value == IslandState.COLLAPSED) {
                        islandState.value = IslandState.ACTIVE_MEDIA
                    }
                } else if (!isCallActiveState.value && (islandState.value == IslandState.ACTIVE_MEDIA || islandState.value == IslandState.EXPANDED_MEDIA)) {
                    restoreBaseIslandState()
                }
            }
            startListening()
        }

        // Receptor blindado: solo escucha eventos legítimos del sistema con RECEIVER_NOT_EXPORTED
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(islandReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(islandReceiver, filter)
        }

        displayManager.registerDisplayListener(displayListener, null)
        audioManager.registerAudioDeviceCallback(audioDeviceCallback, null)

        startForegroundServiceNotification()
        showSidebarOverlay()

        if (isDynamicIslandEnabledState.value) {
            if (!isLandscapeFullscreen() || !featureFollowCutoutState.value) {
                showIslandOverlay()
            }
        }

        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        isRunning = true
    }

    private fun reloadSettingsFromRepository() {
        isRightEdgeState.value = repository.getIsRightEdge()
        yPositionState.value = repository.getYPosition()
        handleWidthState.value = repository.getHandleWidth()
        handleHeightState.value = repository.getHandleHeight()
        menuWidthState.value = repository.getMenuWidth()
        handleOpacityState.value = repository.getHandleOpacity()
        useThemeColorState.value = repository.getUseThemeColor()
        customBarColorState.value = repository.getCustomBarColor()

        isDynamicIslandEnabledState.value = repository.getIsDynamicIslandEnabled()
        islandXState.value = repository.getIslandX()
        islandYState.value = repository.getIslandY()
        islandWidthState.value = repository.getIslandWidth()
        islandHeightState.value = repository.getIslandHeight()

        featureMediaState.value = repository.getFeatureMedia()
        featureCallsState.value = repository.getFeatureCalls()
        featureNotificationsState.value = repository.getFeatureNotifications()
        featureBatteryState.value = repository.getFeatureBattery()
        featureRingerState.value = repository.getFeatureRinger()
        featureTimerState.value = repository.getFeatureTimer()
        featureHeadsetState.value = repository.getFeatureHeadset()
        featureFollowCutoutState.value = repository.getFeatureFollowCutout()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        updateRotationAndIslandPlacement()
    }

    private fun getScreenRotation(): Int {
        val display = displayManager.getDisplay(android.view.Display.DEFAULT_DISPLAY)
        return display?.rotation ?: Surface.ROTATION_0
    }

    private fun isLandscapeFullscreen(): Boolean {
        val rot = getScreenRotation()
        return rot == Surface.ROTATION_90 || rot == Surface.ROTATION_270
    }

    private fun updateRotationAndIslandPlacement() {
        val rot = getScreenRotation()
        currentRotationState.value = rot
        val isLandscape = isLandscapeFullscreen()

        // Si la pantalla está en modo horizontal / pantalla completa (juegos, vídeos),
        // y la opción está habilitada, la isla flotante desaparece por completo.
        if (isLandscape && featureFollowCutoutState.value) {
            hideIslandOverlay()
            return
        }

        // Si regresamos a modo vertical y la isla debe estar activa, nos aseguramos de mostrarla
        if (isDynamicIslandEnabledState.value && islandComposeView == null) {
            showIslandOverlay()
        }

        isLandscapeCutoutSideState.value = false
        updateIslandLayoutParams()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            "UPDATE_SETTINGS" -> {
                val prevIslandEnabled = isDynamicIslandEnabledState.value
                reloadSettingsFromRepository()

                windowLayoutParams.gravity = (if (isRightEdgeState.value) Gravity.END else Gravity.START) or Gravity.TOP
                windowLayoutParams.y = yPositionState.value
                if (::composeView.isInitialized) {
                    windowManager.updateViewLayout(composeView, windowLayoutParams)
                }

                // Verificar si el servicio de accesibilidad se acaba de activar para subir la Isla a TYPE_ACCESSIBILITY_OVERLAY
                val canUseA11y = EdgeAccessibilityService.instance != null
                if (isDynamicIslandEnabledState.value && islandComposeView != null && canUseA11y != islandUsingAccessibilityLayer) {
                    hideIslandOverlay()
                    showIslandOverlay()
                } else if (isDynamicIslandEnabledState.value != prevIslandEnabled) {
                    if (isDynamicIslandEnabledState.value) showIslandOverlay() else hideIslandOverlay()
                } else if (isDynamicIslandEnabledState.value && islandComposeView != null) {
                    updateRotationAndIslandPlacement()
                }

                if (!featureMediaState.value && (islandState.value == IslandState.ACTIVE_MEDIA || islandState.value == IslandState.EXPANDED_MEDIA)) {
                    restoreBaseIslandState()
                }
                if (!featureTimerState.value && (islandState.value == IslandState.ACTIVE_TIMER || islandState.value == IslandState.EXPANDED_TIMER)) {
                    restoreBaseIslandState()
                }
            }
            "START_TIMER" -> {
                val seconds = intent.getIntExtra("seconds", 300)
                startQuickTimer(seconds)
            }
            "PREVIEW_ISLAND_STATE" -> {
                val previewType = intent.getStringExtra("state") ?: "BATTERY"
                if (!isDynamicIslandEnabledState.value) {
                    isDynamicIslandEnabledState.value = true
                    repository.saveIsDynamicIslandEnabled(true)
                    showIslandOverlay()
                }
                when (previewType) {
                    "BATTERY" -> expandIslandTemporarily(IslandState.EXPANDED_BATTERY, 3500L)
                    "RINGER" -> {
                        ringerModeState.value = audioManager.ringerMode
                        expandIslandTemporarily(IslandState.ACTIVE_RINGER, 3000L)
                    }
                    "HEADSET" -> {
                        headsetNameState.value = "Pixel Buds Pro"
                        expandIslandTemporarily(IslandState.EXPANDED_HEADSET, 3500L)
                    }
                    "NOTIFICATION" -> {
                        if (notificationTextState.value.isEmpty()) {
                            notificationTextState.value = "EdgeBar: Isla Dinámica activa 100% en local"
                        }
                        expandIslandTemporarily(IslandState.EXPANDED_NOTIFICATION, 4000L)
                    }
                    "TIMER" -> startQuickTimer(60)
                }
            }
        }
        return START_STICKY
    }

    private fun startQuickTimer(seconds: Int) {
        if (!featureTimerState.value) return
        timerManager.startTimer(seconds, islandCoroutineScope)
        islandState.value = IslandState.ACTIVE_TIMER
    }

    private fun restoreBaseIslandState() {
        when {
            isCallActiveState.value && featureCallsState.value -> islandState.value = IslandState.ACTIVE_CALL
            hasActiveMediaState.value && isPlayingState.value && featureMediaState.value -> islandState.value = IslandState.ACTIVE_MEDIA
            timerManager.remainingSeconds > 0 && featureTimerState.value -> islandState.value = IslandState.ACTIVE_TIMER
            else -> islandState.value = IslandState.COLLAPSED
        }
        updateRotationAndIslandPlacement()
    }

    private fun expandIslandTemporarily(state: IslandState, durationMs: Long = 3500L) {
        islandState.value = state
        updateRotationAndIslandPlacement()
        islandCollapseJob?.cancel()
        islandCollapseJob = islandCoroutineScope.launch {
            delay(durationMs)
            restoreBaseIslandState()
        }
    }

    private fun computeIslandGravityAndOffsets(): Triple<Int, Int, Int> {
        val rot = getScreenRotation()
        if (!featureFollowCutoutState.value) {
            return Triple(Gravity.TOP or Gravity.CENTER_HORIZONTAL, islandXState.value, islandYState.value)
        }
        return when (rot) {
            Surface.ROTATION_90 -> {
                // Cámara física en el borde izquierdo de la pantalla
                if (islandState.value == IslandState.COLLAPSED) {
                    Triple(Gravity.CENTER_VERTICAL or Gravity.START, islandYState.value, -islandXState.value)
                } else {
                    Triple(Gravity.TOP or Gravity.START, islandYState.value + 16, 16)
                }
            }
            Surface.ROTATION_270 -> {
                // Cámara física en el borde derecho de la pantalla
                if (islandState.value == IslandState.COLLAPSED) {
                    Triple(Gravity.CENTER_VERTICAL or Gravity.END, islandYState.value, islandXState.value)
                } else {
                    Triple(Gravity.TOP or Gravity.END, islandYState.value + 16, 16)
                }
            }
            else -> {
                Triple(Gravity.TOP or Gravity.CENTER_HORIZONTAL, islandXState.value, islandYState.value)
            }
        }
    }

    private fun showIslandOverlay() {
        if (islandComposeView != null) return

        val a11yService = EdgeAccessibilityService.instance
        val targetContext: Context = a11yService ?: this
        islandWindowManager = targetContext.getSystemService(WINDOW_SERVICE) as WindowManager
        islandUsingAccessibilityLayer = a11yService != null

        val layoutFlag = if (a11yService != null) {
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        }

        val (grav, offsetX, offsetY) = computeIslandGravityAndOffsets()

        islandLayoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    @Suppress("DEPRECATION") WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = grav
            x = offsetX
            y = offsetY
            windowAnimations = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
        }

        islandComposeView = ComposeView(this).apply {
            setContent {
                DynamicIslandView(
                    state = islandState.value,
                    batteryPercent = batteryPercentState.value,
                    isCharging = isChargingState.value,
                    notificationText = notificationTextState.value,
                    mediaTitle = mediaTitleState.value,
                    mediaArtist = mediaArtistState.value,
                    isPlaying = isPlayingState.value,
                    hasActiveMedia = hasActiveMediaState.value,
                    albumArt = albumArtState.value,
                    timerSeconds = timerSecondsState.value,
                    isTimerPaused = isTimerPausedState.value,
                    ringerMode = ringerModeState.value,
                    headsetName = headsetNameState.value,
                    isLandscapeCutoutSide = isLandscapeCutoutSideState.value,
                    baseWidth = islandWidthState.value,
                    baseHeight = islandHeightState.value,
                    onClick = { isLeft ->
                        when (islandState.value) {
                            IslandState.ACTIVE_TIMER -> {
                                islandState.value = IslandState.EXPANDED_TIMER
                                updateRotationAndIslandPlacement()
                            }
                            IslandState.EXPANDED_TIMER -> {
                                restoreBaseIslandState()
                            }
                            IslandState.EXPANDED_MEDIA -> {
                                restoreBaseIslandState()
                            }
                            else -> {
                                if (isLeft) {
                                    if (featureNotificationsState.value) {
                                        if (notificationTextState.value.isNotEmpty()) {
                                            expandIslandTemporarily(IslandState.EXPANDED_NOTIFICATION, 4000L)
                                        } else {
                                            val opened = EdgeAccessibilityService.instance?.expandNotificationsShade() ?: false
                                            if (!opened) {
                                                notificationTextState.value = "Sin notificaciones recientes"
                                                expandIslandTemporarily(IslandState.EXPANDED_NOTIFICATION, 2500L)
                                            }
                                        }
                                    }
                                } else {
                                    if (featureMediaState.value && (islandState.value == IslandState.COLLAPSED || islandState.value == IslandState.ACTIVE_MEDIA)) {
                                        islandState.value = IslandState.EXPANDED_MEDIA
                                        updateRotationAndIslandPlacement()
                                    } else {
                                        restoreBaseIslandState()
                                    }
                                }
                            }
                        }
                    },
                    onLongClick = {
                        mediaManager?.launchMediaApp()
                    },
                    onPlayPauseClick = {
                        mediaManager?.togglePlayPause()
                    },
                    onNextClick = {
                        mediaManager?.skipToNext()
                    },
                    onPreviousClick = {
                        mediaManager?.skipToPrevious()
                    },
                    onTimerPauseResume = {
                        timerManager.pauseResumeTimer()
                    },
                    onTimerStop = {
                        timerManager.stopTimer()
                        restoreBaseIslandState()
                    }
                )
            }
            setViewTreeLifecycleOwner(this@EdgeOverlayService)
            setViewTreeSavedStateRegistryOwner(this@EdgeOverlayService)
            setViewTreeViewModelStoreOwner(this@EdgeOverlayService)
        }

        try {
            islandWindowManager?.addView(islandComposeView, islandLayoutParams)
        } catch (e: Exception) {
            // Si el contexto de accesibilidad fallara por algún motivo, caemos de forma segura en windowManager normal
            islandWindowManager = windowManager
            islandUsingAccessibilityLayer = false
            islandLayoutParams?.type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
            windowManager.addView(islandComposeView, islandLayoutParams)
        }
    }

    private fun updateIslandLayoutParams() {
        val (grav, offsetX, offsetY) = computeIslandGravityAndOffsets()
        islandLayoutParams?.apply {
            gravity = grav
            x = offsetX
            y = offsetY
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
        }
        val wm = islandWindowManager ?: windowManager
        if (islandComposeView != null && islandLayoutParams != null) {
            try {
                wm.updateViewLayout(islandComposeView, islandLayoutParams)
            } catch (_: Exception) {}
        }
    }

    private fun hideIslandOverlay() {
        val wm = islandWindowManager ?: windowManager
        islandComposeView?.let {
            try {
                wm.removeView(it)
            } catch (_: Exception) {}
            islandComposeView = null
        }
    }

    private fun showSidebarOverlay() {
        val layoutFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

        windowLayoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = (if (isRightEdgeState.value) Gravity.END else Gravity.START) or Gravity.TOP
            y = yPositionState.value
            windowAnimations = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
        }

        composeView = ComposeView(this).apply {
            setContent {
                EdgeBarTheme {
                    EdgeOverlayView(
                        repository = repository,
                        isRightEdge = isRightEdgeState.value,
                        yPosition = yPositionState.value,
                        handleWidth = handleWidthState.value,
                        handleHeight = handleHeightState.value,
                        menuWidth = menuWidthState.value,
                        handleOpacity = handleOpacityState.value,
                        useThemeColor = useThemeColorState.value,
                        customBarColor = customBarColorState.value,
                        onYPositionChange = { newY ->
                            yPositionState.value = newY
                            windowLayoutParams.y = newY
                            windowManager.updateViewLayout(composeView, windowLayoutParams)
                            repository.saveYPosition(newY)
                        },
                        isExpanded = isExpandedState.value,
                        onExpandedChange = { expanded ->
                            isExpandedState.value = expanded
                            if (expanded) {
                                windowLayoutParams.width = WindowManager.LayoutParams.MATCH_PARENT
                                windowLayoutParams.height = WindowManager.LayoutParams.MATCH_PARENT
                                windowLayoutParams.y = 0
                            } else {
                                windowLayoutParams.width = WindowManager.LayoutParams.WRAP_CONTENT
                                windowLayoutParams.height = WindowManager.LayoutParams.WRAP_CONTENT
                                windowLayoutParams.y = yPositionState.value
                            }
                            windowManager.updateViewLayout(composeView, windowLayoutParams)
                        },
                        onStartQuickTimer = { seconds ->
                            startQuickTimer(seconds)
                        }
                    )
                }
            }
            setViewTreeLifecycleOwner(this@EdgeOverlayService)
            setViewTreeSavedStateRegistryOwner(this@EdgeOverlayService)
            setViewTreeViewModelStoreOwner(this@EdgeOverlayService)
        }

        windowManager.addView(composeView, windowLayoutParams)
    }

    private fun startForegroundServiceNotification() {
        val channelId = "edgebar_service_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "EdgeBar Servicio Activo",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }

        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("EdgeBar e Isla Dinámica activos")
            .setContentText("Ejecutándose 100% en local sin conexión externa")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        startForeground(1001, notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        mediaManager?.stopListening()
        timerManager.stopTimer()
        displayManager.unregisterDisplayListener(displayListener)
        audioManager.unregisterAudioDeviceCallback(audioDeviceCallback)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)

        if (::composeView.isInitialized) {
            try {
                windowManager.removeView(composeView)
            } catch (_: Exception) {}
        }
        hideIslandOverlay()
        try {
            unregisterReceiver(islandReceiver)
        } catch (_: Exception) {}
        islandCoroutineScope.cancel()
        isRunning = false
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

interface LifecycleOwnerWithSavedState : androidx.lifecycle.LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner
