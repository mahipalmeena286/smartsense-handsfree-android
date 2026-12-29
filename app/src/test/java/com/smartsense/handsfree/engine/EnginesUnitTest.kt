package com.smartsense.handsfree.engine

import com.smartsense.handsfree.data.model.ControlAction
import com.smartsense.handsfree.data.model.ControlMode
import com.smartsense.handsfree.data.model.EarphoneButton
import com.smartsense.handsfree.data.model.PrioritySettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EnginesUnitTest {

    @Test
    fun earphoneClassifiesSingleDoubleTripleAndLongPress() {
        val emitted = mutableListOf<EarphoneButton>()
        val sm = EarphoneButtonStateMachine { emitted.add(it) }

        // Single press
        sm.onKeyDown(0)
        sm.onKeyUp(100, longPressMs = 650, multiTapWindowMs = 400)
        sm.flushPending(550, multiTapWindowMs = 400)
        assertEquals(listOf(EarphoneButton.SINGLE_PRESS), emitted)

        // Double press
        emitted.clear()
        sm.onKeyDown(1000); sm.onKeyUp(1080, 650, 400)
        sm.onKeyDown(1220); sm.onKeyUp(1300, 650, 400)
        sm.flushPending(1800, 400)
        assertEquals(listOf(EarphoneButton.DOUBLE_PRESS), emitted)

        // Triple press
        emitted.clear()
        sm.onKeyDown(2000); sm.onKeyUp(2060, 650, 400)
        sm.onKeyDown(2160); sm.onKeyUp(2220, 650, 400)
        sm.onKeyDown(2320); sm.onKeyUp(2380, 650, 400)
        assertEquals(listOf(EarphoneButton.TRIPLE_PRESS), emitted)

        // Long press
        emitted.clear()
        sm.onKeyDown(3000)
        assertTrue(sm.checkLongPress(3700, 650))
        sm.onKeyUp(3750, 650, 400)
        assertEquals(listOf(EarphoneButton.LONG_PRESS), emitted)
    }

    @Test
    fun priorityEngineSuppressesLowerPriorityConflict() {
        val engine = GesturePriorityEngine()
        val settings = PrioritySettings(
            order = listOf(ControlMode.EARPHONE, ControlMode.FINGER, ControlMode.EYE),
            conflictGuardMs = 500L
        )

        val e1 = engine.evaluate(ControlMode.EARPHONE, "Single Press", ControlAction.PLAY_PAUSE, settings, 1000L)
        assertFalse(e1.suppressed)

        val e2 = engine.evaluate(ControlMode.EYE, "Single Blink", ControlAction.SCROLL_DOWN, settings, 1200L)
        assertTrue(e2.suppressed)

        val e3 = engine.evaluate(ControlMode.EYE, "Single Blink", ControlAction.SCROLL_DOWN, settings, 1700L)
        assertFalse(e3.suppressed)
    }

    @Test
    fun stopGuardPreventsAccidentalImmediateScrollRestart() {
        val engine = GesturePriorityEngine()
        val settings = PrioritySettings(conflictGuardMs = 600L)

        val stop = engine.evaluate(ControlMode.FINGER, "Open Palm", ControlAction.STOP_SCROLL, settings, 1000L)
        assertFalse(stop.suppressed)

        val scrollRetry = engine.evaluate(ControlMode.FINGER, "Index Down", ControlAction.SCROLL_DOWN, settings, 1250L)
        assertTrue(scrollRetry.suppressed)
    }
}
