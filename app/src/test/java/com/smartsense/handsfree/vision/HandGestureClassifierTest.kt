package com.smartsense.handsfree.vision

import com.smartsense.handsfree.data.model.HandGesture
import com.smartsense.handsfree.data.model.HandSettings
import com.smartsense.handsfree.data.model.NormalizedPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HandGestureClassifierTest {

    private val settings = HandSettings(
        enabled = true,
        sensitivity = 0.6f,
        minConfidence = 0.6f,
        activationDelayMs = 300L,
        gestureCooldownMs = 400L,
        swipeThreshold = 0.12f,
        antiAccidentalEnabled = true
    )

    private fun baseCurledHand(): MutableList<NormalizedPoint> = MutableList(21) {
        NormalizedPoint(0.5f, 0.5f)
    }.apply {
        this[0] = NormalizedPoint(0.50f, 0.78f) // wrist
        // Thumb tucked
        this[1] = NormalizedPoint(0.45f, 0.72f)
        this[2] = NormalizedPoint(0.44f, 0.64f)
        this[3] = NormalizedPoint(0.46f, 0.60f)
        this[4] = NormalizedPoint(0.48f, 0.58f)
        // Index curled
        this[5] = NormalizedPoint(0.46f, 0.56f)
        this[6] = NormalizedPoint(0.46f, 0.60f)
        this[7] = NormalizedPoint(0.46f, 0.64f)
        this[8] = NormalizedPoint(0.46f, 0.67f)
        // Middle curled
        this[9] = NormalizedPoint(0.50f, 0.55f)
        this[10] = NormalizedPoint(0.50f, 0.60f)
        this[11] = NormalizedPoint(0.50f, 0.64f)
        this[12] = NormalizedPoint(0.50f, 0.67f)
        // Ring curled
        this[13] = NormalizedPoint(0.54f, 0.56f)
        this[14] = NormalizedPoint(0.54f, 0.60f)
        this[15] = NormalizedPoint(0.54f, 0.64f)
        this[16] = NormalizedPoint(0.54f, 0.67f)
        // Pinky curled
        this[17] = NormalizedPoint(0.58f, 0.58f)
        this[18] = NormalizedPoint(0.58f, 0.62f)
        this[19] = NormalizedPoint(0.58f, 0.66f)
        this[20] = NormalizedPoint(0.58f, 0.69f)
    }

    private fun extendIndexUp(lm: MutableList<NormalizedPoint>) {
        lm[6] = NormalizedPoint(0.46f, 0.45f)
        lm[7] = NormalizedPoint(0.46f, 0.36f)
        lm[8] = NormalizedPoint(0.46f, 0.25f)
    }

    private fun openPalmHand(): MutableList<NormalizedPoint> = baseCurledHand().apply {
        this[3] = NormalizedPoint(0.32f, 0.56f)
        this[4] = NormalizedPoint(0.24f, 0.48f)
        extendIndexUp(this)
        this[10] = NormalizedPoint(0.50f, 0.43f); this[12] = NormalizedPoint(0.50f, 0.23f)
        this[14] = NormalizedPoint(0.55f, 0.45f); this[16] = NormalizedPoint(0.56f, 0.26f)
        this[18] = NormalizedPoint(0.60f, 0.49f); this[20] = NormalizedPoint(0.62f, 0.32f)
    }

    @Test
    fun indexUpRequiresHoldDelayThenTriggers() {
        val clf = HandGestureClassifier()
        val lm = baseCurledHand().apply { extendIndexUp(this) }

        val first = clf.process(lm, "Right", 0.9f, 100L, settings)
        assertEquals(HandGesture.INDEX_UP, first.currentPose)
        assertNull(first.triggeredGesture)

        val mid = clf.process(lm, "Right", 0.9f, 250L, settings)
        assertNull(mid.triggeredGesture)

        val fired = clf.process(lm, "Right", 0.9f, 450L, settings)
        assertEquals(HandGesture.INDEX_UP, fired.triggeredGesture)
    }

    @Test
    fun openPalmAndClosedFistRecognized() {
        val clf = HandGestureClassifier()
        val palm = openPalmHand()
        assertEquals(HandGesture.OPEN_PALM, clf.process(palm, "Left", 0.95f, 0L, settings).currentPose)

        clf.reset()
        val fist = baseCurledHand()
        assertEquals(HandGesture.CLOSED_FIST, clf.process(fist, "Right", 0.95f, 0L, settings).currentPose)
    }

    @Test
    fun thumbUpAndThumbDownRecognized() {
        val clf = HandGestureClassifier()
        val up = baseCurledHand().apply {
            this[2] = NormalizedPoint(0.42f, 0.56f)
            this[3] = NormalizedPoint(0.41f, 0.44f)
            this[4] = NormalizedPoint(0.40f, 0.30f)
        }
        assertEquals(HandGesture.THUMB_UP, clf.process(up, "Right", 0.9f, 0L, settings).currentPose)

        clf.reset()
        // Realistic thumbs-down hand: knuckles horizontally aligned, wrist to the right, thumb pointing down
        val down = baseCurledHand().apply {
            this[0] = NormalizedPoint(0.72f, 0.55f) // wrist
            this[1] = NormalizedPoint(0.65f, 0.62f)
            this[2] = NormalizedPoint(0.56f, 0.64f)
            this[3] = NormalizedPoint(0.54f, 0.76f)
            this[4] = NormalizedPoint(0.53f, 0.89f) // thumb tip pointing straight down
            // Fingers curled inward toward palm
            this[5] = NormalizedPoint(0.52f, 0.52f); this[6] = NormalizedPoint(0.49f, 0.52f); this[7] = NormalizedPoint(0.52f, 0.54f); this[8] = NormalizedPoint(0.55f, 0.54f)
            this[9] = NormalizedPoint(0.52f, 0.56f); this[10] = NormalizedPoint(0.49f, 0.56f); this[11] = NormalizedPoint(0.52f, 0.58f); this[12] = NormalizedPoint(0.55f, 0.58f)
            this[13] = NormalizedPoint(0.52f, 0.60f); this[14] = NormalizedPoint(0.49f, 0.60f); this[15] = NormalizedPoint(0.52f, 0.62f); this[16] = NormalizedPoint(0.55f, 0.62f)
            this[17] = NormalizedPoint(0.53f, 0.64f); this[18] = NormalizedPoint(0.50f, 0.64f); this[19] = NormalizedPoint(0.53f, 0.65f); this[20] = NormalizedPoint(0.56f, 0.65f)
        }
        assertEquals(HandGesture.THUMB_DOWN, clf.process(down, "Right", 0.9f, 0L, settings).currentPose)
    }

    @Test
    fun swipeUpAndRightDetectedFromTrajectory() {
        val clf = HandGestureClassifier()
        val base = baseCurledHand()

        // Move index upward; should trigger SWIPE_UP exactly once
        val upTriggers = mutableListOf<HandGesture>()
        for (i in 0..4) {
            val frame = base.toMutableList()
            frame[8] = NormalizedPoint(0.5f, 0.60f - i * 0.06f)
            clf.process(frame, "Right", 0.9f, 100L + i * 50L, settings).triggeredGesture?.let {
                upTriggers.add(it)
            }
        }
        assertEquals(listOf(HandGesture.SWIPE_UP), upTriggers)

        // Move index rightward after cooldown; should trigger SWIPE_RIGHT exactly once
        val rightTriggers = mutableListOf<HandGesture>()
        for (i in 0..4) {
            val frame = base.toMutableList()
            frame[8] = NormalizedPoint(0.30f + i * 0.06f, 0.5f)
            clf.process(frame, "Right", 0.9f, 900L + i * 50L, settings).triggeredGesture?.let {
                rightTriggers.add(it)
            }
        }
        assertEquals(listOf(HandGesture.SWIPE_RIGHT), rightTriggers)
    }

    @Test
    fun handednessFilterIgnoresDisabledHand() {
        val clf = HandGestureClassifier()
        val onlyRight = settings.copy(detectLeftHand = false, detectRightHand = true)
        val res = clf.process(openPalmHand(), "Left", 0.95f, 0L, onlyRight)
        assertNull(res.currentPose)
    }
}
