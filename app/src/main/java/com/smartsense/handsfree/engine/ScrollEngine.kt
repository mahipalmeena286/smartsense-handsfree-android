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
 * Smart Scrolling Engine supporting:
 * - Continuous automatic scrolling with smooth acceleration ramp
 * - Discrete blink-based and finger-based scrolling steps
 * - Per-app scrolling speed profiles (YouTube, Instagram, Chrome, PDF readers, etc.)
 * - Start / Stop / Pause / Resume and direction switching
 */
class ScrollEngine(
    private val scope: CoroutineScope,
    private val settingsProvider: () -> ScrollSettings,
    private val activePackageProvider: () -> String?,
    private val performScrollStep: (direction: ScrollDirection, distanceRatio: Float, durationMs: Long) -> Unit
) {
    private val _scrollState = MutableStateFlow(ScrollState.IDLE)
    val scrollState: StateFlow<ScrollState> = _scrollState.asStateFlow()

    private var autoScrollJob: Job? = null
    private var rampProgress = 0.25f

    fun startContinuous() {
        if (_scrollState.value == ScrollState.SCROLLING) return
        rampProgress = if (settingsProvider().smoothAcceleration) 0.35f else 1.0f
        _scrollState.value = ScrollState.SCROLLING
        launchLoop()
    }

    fun pause() {
        if (_scrollState.value == ScrollState.SCROLLING) {
            autoScrollJob?.cancel()
            autoScrollJob = null
            _scrollState.value = ScrollState.PAUSED
        }
    }

    fun resume() {
        if (_scrollState.value == ScrollState.PAUSED || _scrollState.value == ScrollState.IDLE || _scrollState.value == ScrollState.STOPPED) {
            startContinuous()
        }
    }

    fun togglePauseResume() {
        when (_scrollState.value) {
            ScrollState.SCROLLING -> pause()
            ScrollState.PAUSED, ScrollState.IDLE, ScrollState.STOPPED -> startContinuous()
        }
    }

    fun stop() {
        autoScrollJob?.cancel()
        autoScrollJob = null
        rampProgress = 0.25f
        _scrollState.value = ScrollState.STOPPED
    }

    fun effectiveSpeedFactor(packageName: String? = activePackageProvider()): Float {
        val s = settingsProvider()
        val profile = packageName?.let { pkg ->
            s.perAppProfiles.firstOrNull { it.enabled && it.packageName == pkg }
        }
        return (profile?.speedFactor ?: s.speedFactor).coerceIn(0.1f, 1.0f)
    }

    fun scrollOnce(direction: ScrollDirection, boostFactor: Float = 1.0f) {
        val factor = effectiveSpeedFactor()
        val distanceRatio = (0.14f + factor * 0.28f) * boostFactor
        val durationMs = (520f - factor * 240f).toLong().coerceIn(190L, 540L)
        performScrollStep(direction, distanceRatio.coerceIn(0.10f, 0.58f), durationMs)
    }

    private fun launchLoop() {
        autoScrollJob?.cancel()
        autoScrollJob = scope.launch {
            while (isActive && _scrollState.value == ScrollState.SCROLLING) {
                val s = settingsProvider()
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
                    .coerceIn(240L, 2200L)

                performScrollStep(s.direction, effectiveRatio, strokeDurationMs)
                delay(intervalMs)
            }
        }
    }
}
