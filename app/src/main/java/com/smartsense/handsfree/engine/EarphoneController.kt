package com.smartsense.handsfree.engine

import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothHeadset
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Handles wired, USB, Bluetooth, and compatible TWS earphone media button events
 * using Android MediaSessionCompat, AudioDeviceCallback, and AudioManager.
 * Also provides fallback controls and accurately reports which buttons are detected.
 */
class EarphoneController(
    private val context: Context,
    private val settingsProvider: () -> EarphoneSettings,
    private val onButtonEvent: (EarphoneButton) -> Unit
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var mediaSession: MediaSessionCompat? = null
    private var isStarted = false
    private var lastObservedVolume: Int = -1
    private var suppressNextVolumeObserver = false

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

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            refreshConnectedDevices()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            refreshConnectedDevices()
        }
    }

    private val headsetReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            refreshConnectedDevices()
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
            if (lastObservedVolume >= 0 && current != lastObservedVolume) {
                val button = if (current > lastObservedVolume) {
                    EarphoneButton.VOLUME_UP
                } else {
                    EarphoneButton.VOLUME_DOWN
                }
                recordDetectedButton(button)
                if (settingsProvider().enabled && settingsProvider().enabledButtons.contains(button)) {
                    onButtonEvent(button)
                }
            }
            lastObservedVolume = current
        }
    }

    fun start() {
        if (isStarted) {
            refreshConnectedDevices()
            return
        }
        isStarted = true
        lastObservedVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)

        val session = MediaSessionCompat(context, "SmartSenseMediaSession").apply {
            @Suppress("DEPRECATION")
            setFlags(
                MediaSessionCompat.FLAG_HANDLES_MEDIA_BUTTONS or
                    MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS
            )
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
                    .setState(PlaybackStateCompat.STATE_PAUSED, 0L, 1.0f)
                    .build()
            )
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onMediaButtonEvent(mediaButtonIntent: Intent?): Boolean {
                    val keyEvent: KeyEvent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        mediaButtonIntent?.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        mediaButtonIntent?.getParcelableExtra(Intent.EXTRA_KEY_EVENT)
                    }
                    if (keyEvent != null && handleKeyEvent(keyEvent)) {
                        return true
                    }
                    return super.onMediaButtonEvent(mediaButtonIntent)
                }

                override fun onPlay() {
                    dispatchClassified(EarphoneButton.SINGLE_PRESS)
                }

                override fun onPause() {
                    dispatchClassified(EarphoneButton.SINGLE_PRESS)
                }

                override fun onSkipToNext() {
                    dispatchClassified(EarphoneButton.DOUBLE_PRESS)
                }

                override fun onSkipToPrevious() {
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

        refreshConnectedDevices()
        Log.i(TAG, "EarphoneController started with MediaSessionCompat")
    }

    fun handleMediaButtonIntent(intent: Intent?) {
        if (intent == null) return
        val session = mediaSession
        if (session != null) {
            MediaButtonReceiver.handleIntent(session, intent)
        } else {
            val event = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT)
            }
            if (event != null) handleKeyEvent(event)
        }
    }

    fun handleKeyEvent(event: KeyEvent): Boolean {
        val s = settingsProvider()
        val now = SystemClock.uptimeMillis()

        return when (event.keyCode) {
            KeyEvent.KEYCODE_HEADSETHOOK,
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
            KeyEvent.KEYCODE_MEDIA_PLAY,
            KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    mainHandler.removeCallbacks(flushRunnable)
                    mainHandler.removeCallbacks(longPressRunnable)
                    stateMachine.onKeyDown(now)
                    mainHandler.postDelayed(longPressRunnable, s.longPressMs)
                } else if (event.action == KeyEvent.ACTION_UP) {
                    mainHandler.removeCallbacks(longPressRunnable)
                    stateMachine.onKeyUp(now, s.longPressMs, s.multiTapWindowMs)
                    mainHandler.removeCallbacks(flushRunnable)
                    mainHandler.postDelayed(flushRunnable, s.multiTapWindowMs + 20L)
                }
                true
            }

            KeyEvent.KEYCODE_MEDIA_NEXT -> {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    dispatchClassified(EarphoneButton.DOUBLE_PRESS)
                }
                true
            }

            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    dispatchClassified(EarphoneButton.TRIPLE_PRESS)
                }
                true
            }

            KeyEvent.KEYCODE_VOLUME_UP -> {
                if (event.action == KeyEvent.ACTION_DOWN && s.trackVolumeKeys) {
                    dispatchClassified(EarphoneButton.VOLUME_UP)
                    return true
                }
                false
            }

            KeyEvent.KEYCODE_VOLUME_DOWN -> {
                if (event.action == KeyEvent.ACTION_DOWN && s.trackVolumeKeys) {
                    dispatchClassified(EarphoneButton.VOLUME_DOWN)
                    return true
                }
                false
            }

            else -> false
        }
    }

    /**
     * Triggers an explicit fallback button test or on-screen earphone control press.
     */
    fun triggerFallbackButton(button: EarphoneButton) {
        recordDetectedButton(button)
        onButtonEvent(button)
    }

    fun sendMediaKey(keyCode: Int) {
        val now = SystemClock.uptimeMillis()
        audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
        audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
    }

    fun adjustVolume(direction: Int) {
        suppressNextVolumeObserver = true
        audioManager.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            direction,
            AudioManager.FLAG_SHOW_UI
        )
        lastObservedVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
    }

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

        val name = when {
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

    fun stop() {
        if (!isStarted) return
        isStarted = false
        mainHandler.removeCallbacks(flushRunnable)
        mainHandler.removeCallbacks(longPressRunnable)
        stateMachine.reset()
        try {
            mediaSession?.isActive = false
            mediaSession?.release()
        } catch (t: Throwable) {
            Log.w(TAG, "Error releasing MediaSession: ${t.message}")
        }
        mediaSession = null
        runCatching { audioManager.unregisterAudioDeviceCallback(audioDeviceCallback) }
        runCatching { context.unregisterReceiver(headsetReceiver) }
        runCatching { context.contentResolver.unregisterContentObserver(volumeObserver) }
    }

    companion object {
        private const val TAG = "EarphoneController"
    }
}
