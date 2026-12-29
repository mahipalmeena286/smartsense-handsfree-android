package com.smartsense.handsfree.engine

import com.smartsense.handsfree.data.model.ScrollDirection
import com.smartsense.handsfree.data.model.ScrollSettings
import com.smartsense.handsfree.data.model.ScrollSpeedPreset
import com.smartsense.handsfree.data.model.ScrollState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Smart Scrolling Engine with hard safety guards to prevent runaway/infinite scrolling:
 * - Only auto-scrolls when the screen is ON and foreground app is allowed (never SmartSense itself,
 *   never lockscreen/system UI, and only user-selected apps when restrictToSelectedApps is true).
 * - Waits calmly in WAITING_FOR_APP if user tapped Start inside SmartSense, then begins automatically
 *   when they open an enabled app (e.g. YouTube, Instagram, Chrome).
 * - Auto-stops after maxAutoScrollMinutes as a safety timeout.
 * - Gestures (blinks/hand poses) execute single crisp scroll steps and never accidentally kick off
 *   an infinite loop from an IDLE/STOPPED state.
 */
class ScrollEngine(
    private val scope: CoroutineScope,
    private val settingsProvider: () -> ScrollSettings,
    private val activePackageProvider: () -> String?,
    private val canScrollNow: () -> Boolean,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    private val performScrollStep: (direction: ScrollDirection, distanceRatio: Float, durationMs: Long) -> Unit
) {
    private val _scrollState = MutableStateFlow(ScrollState.IDLE)
    val scrollState: StateFlow<ScrollState> = _scrollState.asStateFlow()

    private var autoScrollJob: Job? = null
    private var rampProgress = 0.25f
    private var autoScrollArmed = false
    private var continuousStartedAtMs: Long? = null

    fun startContinuous() {
        autoScrollArmed = true
        continuousStartedAtMs = clockMs()
        rampProgress = if (settingsProvider().smoothAcceleration) 0.35f else 1.0f
        if (canScrollNow()) {
            _scrollState.value = ScrollState.SCROLLING
            launchLoop()
        } else {
            cancelLoop()
            _scrollState.value = ScrollState.WAITING_FOR_APP
        }
    }

    fun pause() {
        cancelLoop()
        if (autoScrollArmed || _scrollState.value == ScrollState.SCROLLING || _scrollState.value == ScrollState.WAITING_FOR_APP) {
            _scrollState.value = ScrollState.PAUSED
        }
    }

    fun resume() {
        if (!autoScrollArmed && _scrollState.value != ScrollState.PAUSED) {
            startContinuous()
            return
        }
        autoScrollArmed = true
        continuousStartedAtMs = clockMs()
        rampProgress = if (settingsProvider().smoothAcceleration) 0.35f else 1.0f
        if (canScrollNow()) {
            _scrollState.value = ScrollState.SCROLLING
            launchLoop()
        } else {
            cancelLoop()
            _scrollState.value = ScrollState.WAITING_FOR_APP
        }
    }

    /**
     * Safe toggle for eye/hand gestures:
     * - If currently scrolling or waiting -> pauses.
     * - If paused -> resumes ONLY because user had previously started auto-scroll.
     * - If IDLE or STOPPED -> stays stopped (prevents accidental endless scrolling from a blink or fist!).
     */
    fun togglePauseResumeSafe() {
        when (_scrollState.value) {
            ScrollState.SCROLLING, ScrollState.WAITING_FOR_APP -> pause()
            ScrollState.PAUSED -> if (autoScrollArmed) resume()
            ScrollState.IDLE, ScrollState.STOPPED -> Unit
        }
    }

    /**
     * Button toggle for explicit user tap on Dashboard Start / Pause button.
     */
    fun toggleStartPauseFromButton() {
        when (_scrollState.value) {
            ScrollState.SCROLLING, ScrollState.WAITING_FOR_APP -> pause()
            ScrollState.PAUSED, ScrollState.IDLE, ScrollState.STOPPED -> startContinuous()
        }
    }

    fun stop() {
        autoScrollArmed = false
        continuousStartedAtMs = null
        rampProgress = 0.25f
        cancelLoop()
        _scrollState.value = ScrollState.STOPPED
    }

    /**
     * Re-evaluates whether auto-scrolling should run, wait for an allowed app, or auto-pause
     * whenever the foreground app changes, screen turns off/on, or app allowlist changes.
     */
    fun onEnvironmentChanged() {
        if (!autoScrollArmed) return
        when (_scrollState.value) {
            ScrollState.SCROLLING -> {
                if (!canScrollNow()) {
                    cancelLoop()
                    _scrollState.value = ScrollState.WAITING_FOR_APP
                }
            }
            ScrollState.WAITING_FOR_APP -> {
                if (canScrollNow()) {
                    continuousStartedAtMs = clockMs()
                    rampProgress = if (settingsProvider().smoothAcceleration) 0.35f else 1.0f
                    _scrollState.value = ScrollState.SCROLLING
                    launchLoop()
                }
            }
            else -> Unit
        }
    }

    fun onScreenOff() {
        if (!settingsProvider().pauseOnScreenOff) return
        if (_scrollState.value == ScrollState.SCROLLING || _scrollState.value == ScrollState.WAITING_FOR_APP) {
            pause()
        }
    }

    fun effectiveSpeedFactor(packageName: String? = activePackageProvider()): Float {
        val s = settingsProvider()
        val profile = packageName?.let { pkg ->
            s.perAppProfiles.firstOrNull { it.enabled && it.packageName == pkg }
        }
        return (profile?.speedFactor ?: s.speedFactor).coerceIn(0.1f, 1.0f)
    }

    fun scrollOnce(direction: ScrollDirection, boostFactor: Float = 1.0f): Boolean {
        if (!canScrollNow()) return false
        val factor = effectiveSpeedFactor()
        val distanceRatio = (0.14f + factor * 0.28f) * boostFactor
        val durationMs = (520f - factor * 240f).toLong().coerceIn(190L, 540L)
        performScrollStep(direction, distanceRatio.coerceIn(0.10f, 0.58f), durationMs)
        return true
    }

    private fun cancelLoop() {
        autoScrollJob?.cancel()
        autoScrollJob = null
    }

    private fun launchLoop() {
        cancelLoop()
        autoScrollJob = scope.launch {
            while (isActive && autoScrollArmed && _scrollState.value == ScrollState.SCROLLING) {
                val s = settingsProvider()

                // Hard safety check: foreground app allowed & screen on
                if (!canScrollNow()) {
                    _scrollState.value = ScrollState.WAITING_FOR_APP
                    break
                }

                // Hard safety check: max auto-scroll timer
                val maxDurationMs = s.maxAutoScrollMinutes.coerceIn(1, 120) * 60_000L
                val startedAt = continuousStartedAtMs
                if (startedAt != null && (clockMs() - startedAt) >= maxDurationMs) {
                    stop()
                    break
                }

                val factor = effectiveSpeedFactor()
                val preset = ScrollSpeedPreset.fromFactor(factor)

                if (s.smoothAcceleration && rampProgress < 1.0f) {
                    rampProgress = (rampProgress + 0.14f).coerceAtMost(1.0f)
                } else if (!s.smoothAcceleration) {
                    rampProgress = 1.0f
                }

                val effectiveRatio = ((0.10f + factor * 0.26f) * rampProgress).coerceIn(0.08f, 0.45f)
                val strokeDurationMs = (480f - factor * 210f).toLong().coerceIn(180L, 500L)
                val intervalMs = (preset.intervalMs / rampProgress.coerceAtLeast(0.45f))
                    .toLong()
                    .coerceIn(280L, 2400L)

                performScrollStep(s.direction, effectiveRatio, strokeDurationMs)
                delay(intervalMs)
            }
        }
    }
}
