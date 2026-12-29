package com.smartsense.handsfree.vision

import com.smartsense.handsfree.data.model.EyeGesture
import com.smartsense.handsfree.data.model.EyeSettings
import com.smartsense.handsfree.data.model.NormalizedPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EyeBlinkStateMachineTest {

    private val settings = EyeSettings(
        enabled = true,
        sensitivity = 0.55f,
        minBlinkMs = 130L,
        intentionalBlinkMaxMs = 450L,
        doubleBlinkWindowMs = 520L,
        longBlinkMs = 650L,
        longClosureMs = 1400L,
        gestureCooldownMs = 500L,
        antiFalseBlinkEnabled = true
    )

    private fun openFrame(t: Long) = EyeFrameSample(t, leftEar = 0.31f, rightEar = 0.31f, leftBlinkScore = 0.08f, rightBlinkScore = 0.08f)
    private fun lookingDownFrame(t: Long) = EyeFrameSample(t, leftEar = 0.23f, rightEar = 0.23f, leftBlinkScore = 0.54f, rightBlinkScore = 0.54f)
    private fun bothClosed(t: Long) = EyeFrameSample(t, leftEar = 0.12f, rightEar = 0.12f, leftBlinkScore = 0.90f, rightBlinkScore = 0.90f)
    private fun leftClosedOnly(t: Long) = EyeFrameSample(t, leftEar = 0.12f, rightEar = 0.31f, leftBlinkScore = 0.90f, rightBlinkScore = 0.07f)
    private fun rightClosedOnly(t: Long) = EyeFrameSample(t, leftEar = 0.31f, rightEar = 0.12f, leftBlinkScore = 0.07f, rightBlinkScore = 0.90f)

    @Test
    fun lookingDownDoesNotTriggerFalseBlink() {
        val sm = EyeBlinkStateMachine()
        val strictDefaults = EyeSettings(enabled = true)
        sm.process(openFrame(0), strictDefaults)
        for (t in 200L..2500L step 100L) {
            val r = sm.process(lookingDownFrame(t), strictDefaults)
            assertNull("Looking down should not trigger blink at t=$t", r.detectedGesture)
        }
    }

    @Test
    fun rapidNaturalBlinkIsFiltered() {
        val sm = EyeBlinkStateMachine()
        sm.process(openFrame(0), settings)
        sm.process(bothClosed(100), settings)
        val result = sm.process(openFrame(180), settings) // 80ms blink < minBlinkMs
        assertNull(result.detectedGesture)
        assertTrue(result.falseBlinkFiltered)
        assertEquals(1, sm.falseBlinksFilteredCount)

        val flush = sm.process(openFrame(1000), settings)
        assertNull(flush.detectedGesture)
    }

    @Test
    fun intentionalSingleBlinkFiresAfterDoubleWindow() {
        val sm = EyeBlinkStateMachine()
        sm.process(openFrame(0), settings)
        sm.process(bothClosed(200), settings)
        val release = sm.process(openFrame(460), settings) // 260ms intentional blink
        assertNull(release.detectedGesture)

        val tooEarly = sm.process(openFrame(700), settings)
        assertNull(tooEarly.detectedGesture)

        val fired = sm.process(openFrame(1050), settings) // > 520ms after release
        assertEquals(EyeGesture.SINGLE_BLINK, fired.detectedGesture)
    }

    @Test
    fun doubleIntentionalBlinkFiresDoubleBlinkOnly() {
        val sm = EyeBlinkStateMachine()
        sm.process(openFrame(0), settings)
        sm.process(bothClosed(100), settings)
        sm.process(openFrame(280), settings) // 1st blink: 180ms
        sm.process(bothClosed(500), settings) // within 520ms window
        val secondRelease = sm.process(openFrame(680), settings) // 2nd blink: 180ms
        assertEquals(EyeGesture.DOUBLE_BLINK, secondRelease.detectedGesture)

        val later = sm.process(openFrame(1500), settings)
        assertNull(later.detectedGesture)
    }

    @Test
    fun longBlinkFiresOnRelease() {
        val sm = EyeBlinkStateMachine()
        sm.process(openFrame(0), settings)
        sm.process(bothClosed(100), settings)
        val during = sm.process(bothClosed(850), settings) // 750ms < 1400ms
        assertNull(during.detectedGesture)
        val released = sm.process(openFrame(950), settings) // 850ms long blink
        assertEquals(EyeGesture.LONG_BLINK, released.detectedGesture)
    }

    @Test
    fun longEyeClosureFiresWhenHeld() {
        val sm = EyeBlinkStateMachine()
        sm.process(openFrame(0), settings)
        sm.process(bothClosed(100), settings)
        val result = sm.process(bothClosed(1550), settings) // 1450ms >= 1400ms
        assertEquals(EyeGesture.LONG_CLOSURE, result.detectedGesture)
    }

    @Test
    fun leftAndRightWinksAreDistinguished() {
        val sm = EyeBlinkStateMachine()
        sm.process(openFrame(0), settings)
        sm.process(leftClosedOnly(100), settings)
        val leftWink = sm.process(leftClosedOnly(420), settings) // 320ms deliberate wink
        assertEquals(EyeGesture.LEFT_WINK, leftWink.detectedGesture)

        sm.process(openFrame(550), settings)
        sm.process(rightClosedOnly(1000), settings)
        val rightWink = sm.process(rightClosedOnly(1320), settings) // 320ms deliberate wink
        assertEquals(EyeGesture.RIGHT_WINK, rightWink.detectedGesture)
    }

    @Test
    fun computeEarReturnsExpectedRatio() {
        val openPts = listOf(
            NormalizedPoint(0.0f, 0.5f),
            NormalizedPoint(0.3f, 0.35f),
            NormalizedPoint(0.7f, 0.35f),
            NormalizedPoint(1.0f, 0.5f),
            NormalizedPoint(0.7f, 0.65f),
            NormalizedPoint(0.3f, 0.65f)
        )
        val ear = EyeBlinkStateMachine.computeEar(openPts)
        assertEquals(0.30f, ear, 0.01f)
    }
}
