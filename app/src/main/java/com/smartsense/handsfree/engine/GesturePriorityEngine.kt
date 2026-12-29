package com.smartsense.handsfree.engine

import com.smartsense.handsfree.data.model.ActionEvent
import com.smartsense.handsfree.data.model.ControlAction
import com.smartsense.handsfree.data.model.ControlMode
import com.smartsense.handsfree.data.model.PrioritySettings

/**
 * Arbitrates simultaneous commands coming from Eye Control, Earphone Control, and Finger Control.
 * Prevents conflicting gestures (for example, a blink accidentally restarting scrolling immediately
 * after an Open Palm stop or Earphone Back command).
 */
class GesturePriorityEngine {

    private var lastAcceptedMode: ControlMode? = null
    private var lastAcceptedAction: ControlAction = ControlAction.NONE
    private var lastAcceptedTimeMs: Long = 0L

    private val perModeLastTimeMs = mutableMapOf<ControlMode, Long>()

    fun reset() {
        lastAcceptedMode = null
        lastAcceptedAction = ControlAction.NONE
        lastAcceptedTimeMs = 0L
        perModeLastTimeMs.clear()
    }

    fun evaluate(
        source: ControlMode,
        triggerLabel: String,
        action: ControlAction,
        settings: PrioritySettings,
        timestampMs: Long = System.currentTimeMillis()
    ): ActionEvent {
        if (action == ControlAction.NONE) {
            return ActionEvent(
                timestampMs = timestampMs,
                source = source,
                triggerLabel = triggerLabel,
                action = action,
                suppressed = true,
                reason = "Action disabled"
            )
        }

        val lastMode = lastAcceptedMode
        val elapsedSinceGlobal = timestampMs - lastAcceptedTimeMs

        if (lastMode != null && elapsedSinceGlobal in 0 until settings.conflictGuardMs) {
            val currentPriority = settings.order.indexOf(source).let { if (it == -1) Int.MAX_VALUE else it }
            val activePriority = settings.order.indexOf(lastMode).let { if (it == -1) Int.MAX_VALUE else it }

            // Lower index = higher priority
            val lowerOrEqualPriority = currentPriority > activePriority
            val stopGuard = isStopOrPause(lastAcceptedAction) && isScrollMovement(action)

            if (lowerOrEqualPriority && source != lastMode) {
                return ActionEvent(
                    timestampMs = timestampMs,
                    source = source,
                    triggerLabel = triggerLabel,
                    action = action,
                    suppressed = true,
                    reason = "Suppressed by higher-priority ${lastMode.label}"
                )
            }

            if (stopGuard) {
                return ActionEvent(
                    timestampMs = timestampMs,
                    source = source,
                    triggerLabel = triggerLabel,
                    action = action,
                    suppressed = true,
                    reason = "Protected by stop/pause guard"
                )
            }
        }

        lastAcceptedMode = source
        lastAcceptedAction = action
        lastAcceptedTimeMs = timestampMs
        perModeLastTimeMs[source] = timestampMs

        return ActionEvent(
            timestampMs = timestampMs,
            source = source,
            triggerLabel = triggerLabel,
            action = action,
            suppressed = false
        )
    }

    private fun isStopOrPause(action: ControlAction): Boolean =
        action == ControlAction.STOP_SCROLL || action == ControlAction.PAUSE_RESUME_SCROLL

    private fun isScrollMovement(action: ControlAction): Boolean =
        action == ControlAction.SCROLL_DOWN || action == ControlAction.SCROLL_UP
}
