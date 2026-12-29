package com.smartsense.handsfree.engine

import com.smartsense.handsfree.data.model.EarphoneButton

/**
 * Pure Kotlin state machine that converts raw headset key down/up timestamps
 * into Single Press, Double Press, Triple Press, and Long Press events.
 */
class EarphoneButtonStateMachine(
    private val onButtonClassified: (EarphoneButton) -> Unit
) {
    private var keyDownTimeMs: Long? = null
    private var longPressFired = false
    private var tapCount = 0
    private var lastTapUpTimeMs: Long = 0L

    fun onKeyDown(timestampMs: Long) {
        if (keyDownTimeMs == null) {
            keyDownTimeMs = timestampMs
            longPressFired = false
        }
    }

    /**
     * Call periodically while button is held down (or on delayed timer) to detect long press immediately.
     */
    fun checkLongPress(nowMs: Long, longPressMs: Long): Boolean {
        val down = keyDownTimeMs ?: return false
        if (!longPressFired && (nowMs - down) >= longPressMs) {
            longPressFired = true
            tapCount = 0
            onButtonClassified(EarphoneButton.LONG_PRESS)
            return true
        }
        return false
    }

    fun onKeyUp(timestampMs: Long, longPressMs: Long, multiTapWindowMs: Long) {
        val down = keyDownTimeMs
        keyDownTimeMs = null

        if (longPressFired) {
            longPressFired = false
            return
        }

        if (down != null && (timestampMs - down) >= longPressMs) {
            tapCount = 0
            onButtonClassified(EarphoneButton.LONG_PRESS)
            return
        }

        if (lastTapUpTimeMs > 0L && (timestampMs - lastTapUpTimeMs) > multiTapWindowMs) {
            tapCount = 0
        }

        tapCount++
        lastTapUpTimeMs = timestampMs

        if (tapCount >= 3) {
            tapCount = 0
            onButtonClassified(EarphoneButton.TRIPLE_PRESS)
        }
    }

    /**
     * Flush any pending single or double press once multiTapWindowMs has elapsed since the last tap.
     */
    fun flushPending(nowMs: Long, multiTapWindowMs: Long) {
        if (tapCount == 0 || keyDownTimeMs != null) return
        if ((nowMs - lastTapUpTimeMs) >= multiTapWindowMs) {
            val resolved = when (tapCount) {
                1 -> EarphoneButton.SINGLE_PRESS
                2 -> EarphoneButton.DOUBLE_PRESS
                else -> EarphoneButton.TRIPLE_PRESS
            }
            tapCount = 0
            onButtonClassified(resolved)
        }
    }

    fun reset() {
        keyDownTimeMs = null
        longPressFired = false
        tapCount = 0
        lastTapUpTimeMs = 0L
    }
}
