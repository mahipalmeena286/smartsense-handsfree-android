package com.smartsense.handsfree.engine

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import android.util.Log
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import androidx.media.session.MediaButtonReceiver
import com.smartsense.handsfree.data.model.EarphoneButton
import com.smartsense.handsfree.data.model.EarphoneConnectionState
import com.smartsense.handsfree.data.model.EarphoneSettings
import com.smartsense.handsfree.service.SmartSenseMediaButtonReceiver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.Executors

/**
 * Production Bluetooth / TWS / Wired Earphone Controller.
 *
 * Key Android 8–15 fixes:
 * 1. Explicit MediaButtonReceiver PendingIntent + PlaybackStateCompat.STATE_PLAYING.
 * 2. AudioFocusRequest + one-shot 50ms silent PCM AudioTrack prime so Android's
 *    MediaSessionService routes Bluetooth AVRCP button presses to SmartSense.
 * 3. Self-feedback loop prevention when forwarding Play/Pause/Next/Prev to YouTube/Spotify.
 * 4. Debounced Volume +/- handling shared safely with AccessibilityService.onKeyEvent.
 * 5. Live raw KeyEvent diagnostics so users see exactly what their earbuds send.
 */
class EarphoneController(
    private val context: Context,
    private val settingsProvider: () -> EarphoneSettings,
    private val onButtonEvent: (EarphoneButton) -> Unit
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioPrimeExecutor = Executors.newSingleThreadExecutor()

    private var mediaSession: MediaSessionCompat? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var isStarted = false
    private var lastObservedVolume: Int = -1
    private var lastVolumeEventMs: Long = 0L
    private var suppressNextVolumeObserver = false

    @Volatile
    private var suppressSelfMediaKeyUntilMs: Long = 0L

    private val _connectionState = MutableStateFlow(EarphoneConnectionState())
    val connectionState: StateFlow<EarphoneConnectionState> = _connectionState.asStateFlow()

    private val stateMachine = EarphoneButtonStateMachine { button ->
        recordDetectedButton(button)
        if (settingsProvider().enabled && settingsProvider().enabledButtons.contains(button)) {
            onButtonEvent(button)
        }
    }

    private val flushRunnable = Runnable {
        val s = settingsProvider()
        stateMachine.flushPending(SystemClock.uptimeMillis(), s.multiTapWindowMs)
    }

    private val longPressRunnable = Runnable {
        val s = settingsProvider()
        stateMachine.checkLongPress(SystemClock.uptimeMillis(), s.longPressMs)
    }

    private val reactivateSessionRunnable = Runnable {
        if (isStarted && settingsProvider().enabled) {
            mediaSession?.isActive = true
        }
    }

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            refreshConnectedDevices()
            if (isStarted && settingsProvider().enabled && settingsProvider().keepButtonFocus) {
                acquireButtonFocus()
            }
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            refreshConnectedDevices()
        }
    }

    private val headsetReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            refreshConnectedDevices()
            if (isStarted && settingsProvider().enabled && settingsProvider().keepButtonFocus) {
                acquireButtonFocus()
            }
        }
    }

    private val volumeObserver = object : ContentObserver(mainHandler) {
        override fun onChange(selfChange: Boolean) {
            if (!settingsProvider().trackVolumeKeys) return
            val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            if (suppressNextVolumeObserver) {
                suppressNextVolumeObserver = false
                lastObservedVolume = current
                return
            }
            val now = SystemClock.uptimeMillis()
            if (lastObservedVolume >= 0 && current != lastObservedVolume) {
                if (now - lastVolumeEventMs >= 260L) {
                    lastVolumeEventMs = now
                    val button = if (current > lastObservedVolume) {
                        EarphoneButton.VOLUME_UP
                    } else {
                        EarphoneButton.VOLUME_DOWN
                    }
                    recordRawEvent("VOLUME_OBSERVER → ${button.label} ($lastObservedVolume→$current)")
                    recordDetectedButton(button)
                    if (settingsProvider().enabled && settingsProvider().enabledButtons.contains(button)) {
                        onButtonEvent(button)
                    }
                }
            }
            lastObservedVolume = current
        }
    }

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        val active = focusChange == AudioManager.AUDIOFOCUS_GAIN ||
            focusChange == AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
        _connectionState.update { it.copy(mediaFocusActive = active) }
    }

    fun start() {
        if (isStarted) {
            refreshConnectedDevices()
            return
        }
        isStarted = true
        lastObservedVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)

        val mediaButtonComponent = ComponentName(context, SmartSenseMediaButtonReceiver::class.java)
        val mediaButtonIntent = Intent(Intent.ACTION_MEDIA_BUTTON).apply {
            component = mediaButtonComponent
        }
        val mediaButtonPendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            mediaButtonIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )

        val session = MediaSessionCompat(context, "SmartSenseMediaSession", mediaButtonComponent, mediaButtonPendingIntent).apply {
            @Suppress("DEPRECATION")
            setFlags(
                MediaSessionCompat.FLAG_HANDLES_MEDIA_BUTTONS or
                    MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS
            )
            setMediaButtonReceiver(mediaButtonPendingIntent)
            setPlaybackState(
                PlaybackStateCompat.Builder()
                    .setActions(
                        PlaybackStateCompat.ACTION_PLAY or
                            PlaybackStateCompat.ACTION_PAUSE or
                            PlaybackStateCompat.ACTION_PLAY_PAUSE or
                            PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                            PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
                            PlaybackStateCompat.ACTION_STOP
                    )
                    // STATE_PLAYING ensures Android 12-15 routes Bluetooth AVRCP buttons here!
                    .setState(PlaybackStateCompat.STATE_PLAYING, 0L, 1.0f)
                    .build()
            )
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onMediaButtonEvent(mediaButtonIntent: Intent?): Boolean {
                    val keyEvent: KeyEvent? = extractKeyEvent(mediaButtonIntent)
                    if (keyEvent != null) {
                        if (SystemClock.uptimeMillis() < suppressSelfMediaKeyUntilMs) {
                            return false
                        }
                        if (handleKeyEvent(keyEvent, sourceTag = "MediaSession")) {
                            return true
                        }
                    }
                    return super.onMediaButtonEvent(mediaButtonIntent)
                }

                override fun onPlay() {
                    if (SystemClock.uptimeMillis() < suppressSelfMediaKeyUntilMs) return
                    recordRawEvent("MediaSession.onPlay()")
                    dispatchClassified(EarphoneButton.SINGLE_PRESS)
                }

                override fun onPause() {
                    if (SystemClock.uptimeMillis() < suppressSelfMediaKeyUntilMs) return
                    recordRawEvent("MediaSession.onPause()")
                    dispatchClassified(EarphoneButton.SINGLE_PRESS)
                }

                override fun onSkipToNext() {
                    if (SystemClock.uptimeMillis() < suppressSelfMediaKeyUntilMs) return
                    recordRawEvent("MediaSession.onSkipToNext()")
                    dispatchClassified(EarphoneButton.DOUBLE_PRESS)
                }

                override fun onSkipToPrevious() {
                    if (SystemClock.uptimeMillis() < suppressSelfMediaKeyUntilMs) return
                    recordRawEvent("MediaSession.onSkipToPrevious()")
                    dispatchClassified(EarphoneButton.TRIPLE_PRESS)
                }
            })
            isActive = true
        }
        mediaSession = session

        audioManager.registerAudioDeviceCallback(audioDeviceCallback, mainHandler)

        val filter = IntentFilter().apply {
            addAction(AudioManager.ACTION_HEADSET_PLUG)
            addAction(BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED)
        }
        ContextCompat.registerReceiver(context, headsetReceiver, filter, ContextCompat.RECEIVER_EXPORTED)

        context.contentResolver.registerContentObserver(
            Settings.System.CONTENT_URI,
            true,
            volumeObserver
        )

        if (settingsProvider().keepButtonFocus) {
            acquireButtonFocus()
        }

        refreshConnectedDevices()
        Log.i(TAG, "EarphoneController started with active MediaSessionCompat + AudioFocus")
    }

    /**
     * Requests AudioFocus and plays a 50ms completely silent PCM clip so Android's
     * MediaSessionService officially assigns Bluetooth AVRCP buttons to SmartSense.
     */
    fun acquireButtonFocus() {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(attrs)
                .setOnAudioFocusChangeListener(audioFocusListener, mainHandler)
                .build()
            audioFocusRequest = req
            audioManager.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                audioFocusListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            )
        }

        val granted = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        _connectionState.update { it.copy(mediaFocusActive = granted) }
        mediaSession?.isActive = true

        // One-shot silent AudioTrack prime (zero sound, ~50ms) registers this session as most-recent media player
        audioPrimeExecutor.execute {
            runCatching {
                val sampleRate = 16000
                val samples = 800 // 50ms silence
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(samples * 2)
                val track = AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                val silence = ByteArray(samples * 2)
                track.write(silence, 0, silence.size)
                track.play()
                Thread.sleep(60L)
                track.stop()
                track.release()
            }.onFailure {
                Log.w(TAG, "Silent media focus prime skipped: ${it.message}")
            }
        }
    }

    fun handleMediaButtonIntent(intent: Intent?) {
        if (intent == null) return
        val event = extractKeyEvent(intent)
        if (event != null) {
            if (SystemClock.uptimeMillis() < suppressSelfMediaKeyUntilMs) return
            handleKeyEvent(event, sourceTag = "Broadcast")
            return
        }
        mediaSession?.let { MediaButtonReceiver.handleIntent(it, intent) }
    }

    fun handleKeyEvent(event: KeyEvent, sourceTag: String = "KeyEvent"): Boolean {
        val s = settingsProvider()
        val now = SystemClock.uptimeMillis()
        if (now < suppressSelfMediaKeyUntilMs) return false

        val actionStr = when (event.action) {
            KeyEvent.ACTION_DOWN -> "DOWN"
            KeyEvent.ACTION_UP -> "UP"
            else -> "${event.action}"
        }
        val keyName = KeyEvent.keyCodeToString(event.keyCode)

        return when (event.keyCode) {
            KeyEvent.KEYCODE_HEADSETHOOK,
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
            KeyEvent.KEYCODE_MEDIA_PLAY,
            KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                recordRawEvent("$sourceTag: $keyName ($actionStr)")
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    mainHandler.removeCallbacks(flushRunnable)
                    mainHandler.removeCallbacks(longPressRunnable)
                    stateMachine.onKeyDown(now)
                    mainHandler.postDelayed(longPressRunnable, s.longPressMs)
                } else if (event.action == KeyEvent.ACTION_UP) {
                    mainHandler.removeCallbacks(longPressRunnable)
                    stateMachine.onKeyUp(now, s.longPressMs, s.multiTapWindowMs)
                    mainHandler.removeCallbacks(flushRunnable)
                    mainHandler.postDelayed(flushRunnable, s.multiTapWindowMs + 25L)
                }
                true
            }

            KeyEvent.KEYCODE_MEDIA_NEXT -> {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    recordRawEvent("$sourceTag: $keyName ($actionStr)")
                    dispatchClassified(EarphoneButton.DOUBLE_PRESS)
                }
                true
            }

            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    recordRawEvent("$sourceTag: $keyName ($actionStr)")
                    dispatchClassified(EarphoneButton.TRIPLE_PRESS)
                }
                true
            }

            KeyEvent.KEYCODE_VOLUME_UP -> {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0 && s.trackVolumeKeys) {
                    if (now - lastVolumeEventMs >= 260L) {
                        lastVolumeEventMs = now
                        recordRawEvent("$sourceTag: VOLUME_UP ($actionStr)")
                        dispatchClassified(EarphoneButton.VOLUME_UP)
                    }
                }
                // Return false so system volume adjusts naturally as expected!
                false
            }

            KeyEvent.KEYCODE_VOLUME_DOWN -> {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0 && s.trackVolumeKeys) {
                    if (now - lastVolumeEventMs >= 260L) {
                        lastVolumeEventMs = now
                        recordRawEvent("$sourceTag: VOLUME_DOWN ($actionStr)")
                        dispatchClassified(EarphoneButton.VOLUME_DOWN)
                    }
                }
                false
            }

            else -> false
        }
    }

    fun triggerFallbackButton(button: EarphoneButton) {
        recordRawEvent("Manual Test → ${button.label}")
        recordDetectedButton(button)
        onButtonEvent(button)
    }

    /**
     * Forwards a media key command (Play/Pause, Next, Previous) to the underlying media app
     * (YouTube, Spotify, Instagram, etc.) WITHOUT SmartSense catching its own event in a loop!
     */
    fun sendMediaKey(keyCode: Int) {
        val now = SystemClock.uptimeMillis()
        suppressSelfMediaKeyUntilMs = now + 550L
        mainHandler.removeCallbacks(reactivateSessionRunnable)
        mediaSession?.isActive = false

        audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
        audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))

        // Restore Bluetooth button capture slightly after the target app processes the forwarded key
        if (isStarted && settingsProvider().enabled && settingsProvider().keepButtonFocus) {
            mainHandler.postDelayed(reactivateSessionRunnable, 600L)
        }
    }

    fun adjustVolume(direction: Int) {
        suppressNextVolumeObserver = true
        lastVolumeEventMs = SystemClock.uptimeMillis()
        audioManager.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            direction,
            AudioManager.FLAG_SHOW_UI
        )
        lastObservedVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
    }

    @SuppressLint("MissingPermission")
    fun refreshConnectedDevices() {
        val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        var btDevice: AudioDeviceInfo? = null
        var wiredDevice: AudioDeviceInfo? = null

        for (d in devices) {
            when (d.type) {
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
                AudioDeviceInfo.TYPE_BLE_HEADSET,
                AudioDeviceInfo.TYPE_BLE_SPEAKER -> btDevice = d

                AudioDeviceInfo.TYPE_WIRED_HEADSET,
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                AudioDeviceInfo.TYPE_USB_HEADSET -> wiredDevice = d
            }
        }

        val active = btDevice ?: wiredDevice
        val isBt = btDevice != null
        val isWired = wiredDevice != null && !isBt

        var name = when {
            active == null -> "No earphone connected"
            !active.productName.isNullOrBlank() -> active.productName.toString()
            isBt -> "Bluetooth / TWS Audio"
            else -> "Wired Headset"
        }

        val type = when {
            active == null -> "Disconnected"
            active.type == AudioDeviceInfo.TYPE_BLE_HEADSET -> "BLE Headset / TWS"
            isBt -> "Bluetooth Earphone"
            active.type == AudioDeviceInfo.TYPE_USB_HEADSET -> "USB-C Headset"
            else -> "Wired 3.5mm"
        }

        _connectionState.update {
            it.copy(
                isConnected = active != null,
                deviceName = name,
                connectionType = type,
                isBluetooth = isBt,
                isWired = isWired
            )
        }

        // Also query BluetoothA2dp/Headset profile proxy for real earbud name if permission granted
        val hasBtPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        if (hasBtPerm) {
            val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            val adapter = bm?.adapter
            if (adapter != null && adapter.isEnabled) {
                runCatching {
                    adapter.getProfileProxy(context, object : BluetoothProfile.ServiceListener {
                        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
                            val connected = runCatching { proxy?.connectedDevices }.getOrNull().orEmpty()
                            val firstName = connected.firstOrNull()?.let { dev ->
                                runCatching { dev.name }.getOrNull()
                            }
                            if (!firstName.isNullOrBlank()) {
                                _connectionState.update {
                                    it.copy(
                                        isConnected = true,
                                        isBluetooth = true,
                                        deviceName = firstName,
                                        connectionType = if (profile == BluetoothProfile.HEADSET) "Bluetooth Headset / TWS" else "Bluetooth A2DP Audio"
                                    )
                                }
                            }
                            runCatching { adapter.closeProfileProxy(profile, proxy) }
                        }

                        override fun onServiceDisconnected(profile: Int) = Unit
                    }, BluetoothProfile.HEADSET)
                }
            }
        }
    }

    private fun extractKeyEvent(intent: Intent?): KeyEvent? {
        if (intent == null) return null
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT)
        }
    }

    private fun dispatchClassified(button: EarphoneButton) {
        recordDetectedButton(button)
        if (settingsProvider().enabled && settingsProvider().enabledButtons.contains(button)) {
            onButtonEvent(button)
        }
    }

    private fun recordDetectedButton(button: EarphoneButton) {
        _connectionState.update {
            it.copy(
                lastButtonLabel = button.label,
                lastButtonTimestampMs = System.currentTimeMillis(),
                detectedButtons = it.detectedButtons + button
            )
        }
    }

    private fun recordRawEvent(msg: String) {
        val time = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
            .format(java.util.Date())
        val entry = "[$time] $msg"
        _connectionState.update {
            it.copy(
                lastRawKeyEvent = entry,
                recentRawEvents = (listOf(entry) + it.recentRawEvents).take(8)
            )
        }
    }

    fun stop() {
        if (!isStarted) return
        isStarted = false
        mainHandler.removeCallbacks(flushRunnable)
        mainHandler.removeCallbacks(longPressRunnable)
        mainHandler.removeCallbacks(reactivateSessionRunnable)
        stateMachine.reset()
        try {
            mediaSession?.isActive = false
            mediaSession?.release()
        } catch (t: Throwable) {
            Log.w(TAG, "Error releasing MediaSession: ${t.message}")
        }
        mediaSession = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { runCatching { audioManager.abandonAudioFocusRequest(it) } }
            audioFocusRequest = null
        } else {
            @Suppress("DEPRECATION")
            runCatching { audioManager.abandonAudioFocus(audioFocusListener) }
        }
        _connectionState.update { it.copy(mediaFocusActive = false) }
        runCatching { audioManager.unregisterAudioDeviceCallback(audioDeviceCallback) }
        runCatching { context.unregisterReceiver(headsetReceiver) }
        runCatching { context.contentResolver.unregisterContentObserver(volumeObserver) }
    }

    companion object {
        private const val TAG = "EarphoneController"
    }
}
