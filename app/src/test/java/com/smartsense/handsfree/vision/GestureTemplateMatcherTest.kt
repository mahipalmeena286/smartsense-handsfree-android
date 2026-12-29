package com.smartsense.handsfree.vision

import com.smartsense.handsfree.data.model.ControlAction
import com.smartsense.handsfree.data.model.NormalizedPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GestureTemplateMatcherTest {

    private fun makePose(
        offsetX: Float = 0f,
        offsetY: Float = 0f,
        scale: Float = 1f,
        tipSpread: Float = 0.05f,
        indexUp: Boolean = true,
        middleUp: Boolean = false,
        ringUp: Boolean = false,
        pinkyUp: Boolean = false,
        pointDown: Boolean = false
    ): List<NormalizedPoint> {
        val dirY = if (pointDown) 1f else -1f
        val pts = MutableList(21) { NormalizedPoint(0.5f, 0.5f) }
        fun set(i: Int, x: Float, y: Float) {
            pts[i] = NormalizedPoint(offsetX + x * scale, offsetY + y * scale)
        }
        // Wrist
        set(0, 0f, 0f)
        // Thumb
        set(1, -0.06f, -0.04f * dirY.unaryMinus())
        set(2, -0.10f, -0.08f * dirY.unaryMinus())
        set(3, -0.13f, -0.11f * dirY.unaryMinus())
        set(4, -0.16f, -0.14f * dirY.unaryMinus())
        // Index
        val idxY = if (indexUp) 0.25f * dirY else 0.04f * dirY
        set(5, -0.04f, 0.10f * dirY)
        set(6, -0.04f, 0.15f * dirY)
        set(7, -0.04f, (if (indexUp) 0.20f else 0.08f) * dirY)
        set(8, -0.04f - tipSpread * 0.2f, idxY)
        // Middle (landmark 9 defines palm scale)
        val midY = if (middleUp) 0.27f * dirY else 0.05f * dirY
        set(9, 0f, 0.11f * dirY)
        set(10, 0f, 0.16f * dirY)
        set(11, 0f, (if (middleUp) 0.22f else 0.09f) * dirY)
        set(12, 0f, midY)
        // Ring
        val ringY = if (ringUp) 0.24f * dirY else 0.05f * dirY
        set(13, 0.04f, 0.10f * dirY)
        set(14, 0.04f, 0.15f * dirY)
        set(15, 0.04f, (if (ringUp) 0.20f else 0.09f) * dirY)
        set(16, 0.04f + tipSpread * 0.3f, ringY)
        // Pinky
        val pnkY = if (pinkyUp) 0.20f * dirY else 0.04f * dirY
        set(17, 0.08f, 0.09f * dirY)
        set(18, 0.08f, 0.13f * dirY)
        set(19, 0.08f, (if (pinkyUp) 0.17f else 0.08f) * dirY)
        set(20, 0.08f + tipSpread * 0.5f, pnkY)
        return pts
    }

    @Test
    fun normalizeHandSignature_isTranslationAndScaleInvariant() {
        val base = makePose(offsetX = 0.2f, offsetY = 0.3f, scale = 1.0f, indexUp = true)
        val shiftedScaled = makePose(offsetX = 0.6f, offsetY = 0.5f, scale = 1.8f, indexUp = true)

        val sigA = GestureTemplateMatcher.normalizeHandSignature(base)
        val sigB = GestureTemplateMatcher.normalizeHandSignature(shiftedScaled)

        assertEquals(GestureTemplateMatcher.HAND_SIGNATURE_SIZE, sigA.size)
        val sim = GestureTemplateMatcher.cosineSimilarity(sigA, sigB)
        assertTrue("Expected near-1.0 similarity, got $sim", sim > 0.999f)
    }

    @Test
    fun matchHandTemplates_matchesClosestPoseAndRejectsDissimilarOrAmbiguous() {
        val scrollDownPose = makePose(indexUp = true, pointDown = true)
        val scrollUpPose = makePose(indexUp = true, pointDown = false)
        val palmPose = makePose(indexUp = true, middleUp = true, ringUp = true, pinkyUp = true, tipSpread = 0.12f)

        val templates = mapOf(
            ControlAction.SCROLL_DOWN to GestureTemplateMatcher.normalizeHandSignature(scrollDownPose),
            ControlAction.SCROLL_UP to GestureTemplateMatcher.normalizeHandSignature(scrollUpPose),
            ControlAction.STOP_SCROLL to GestureTemplateMatcher.normalizeHandSignature(palmPose)
        )

        val matchUp = GestureTemplateMatcher.matchHandTemplates(
            liveSignature = GestureTemplateMatcher.normalizeHandSignature(
                makePose(offsetX = 0.4f, offsetY = 0.6f, scale = 1.4f, indexUp = true, pointDown = false)
            ),
            templates = templates,
            threshold = 0.87f
        )
        assertEquals(ControlAction.SCROLL_UP, matchUp.action)
        assertTrue(matchUp.similarity > 0.99f)

        // Dissimilar pose (all zeros/flat horizontal) must be rejected
        val flatPose = List(21) { i -> NormalizedPoint(0.1f + i * 0.02f, 0.5f) }
        val rejected = GestureTemplateMatcher.matchHandTemplates(
            liveSignature = GestureTemplateMatcher.normalizeHandSignature(flatPose),
            templates = templates,
            threshold = 0.87f
        )
        assertNull(rejected.action)

        // Ambiguous templates (identical vectors) must be rejected by margin check
        val ambiguous = GestureTemplateMatcher.matchHandTemplates(
            liveSignature = templates.getValue(ControlAction.SCROLL_UP),
            templates = mapOf(
                ControlAction.SCROLL_UP to templates.getValue(ControlAction.SCROLL_UP),
                ControlAction.SCROLL_DOWN to templates.getValue(ControlAction.SCROLL_UP)
            ),
            threshold = 0.87f,
            minMargin = 0.03f
        )
        assertNull(ambiguous.action)
    }

    @Test
    fun handEnrollmentSession_rejectsSimilarPoseAndUnlocksOnlyAfterVerification() {
        val session = HandEnrollmentSession(samplesPerPose = 3, verifyFramesRequired = 2)
        val downPose = makePose(indexUp = true, pointDown = true)
        val upPose = makePose(indexUp = true, pointDown = false)
        val palmPose = makePose(indexUp = true, middleUp = true, ringUp = true, pinkyUp = true, tipSpread = 0.14f)

        // Step 1: SCROLL_DOWN
        repeat(3) { session.processHandFrame(downPose, 0.95f) }
        assertEquals(HandEnrollStep.SCROLL_UP, session.currentStep)

        // Repeating SCROLL_DOWN during SCROLL_UP must be rejected
        val dupRes = session.processHandFrame(downPose, 0.95f)
        assertTrue("Expected duplicate pose rejection", dupRes.sampleRejected)
        assertEquals(HandEnrollStep.SCROLL_UP, session.currentStep)

        // Step 2: SCROLL_UP (1st frame stabilizes after switching from downPose, next 3 record)
        repeat(4) { session.processHandFrame(upPose, 0.95f) }
        assertEquals(HandEnrollStep.STOP_SCROLL, session.currentStep)

        // Step 3: STOP_SCROLL (open palm; 1st frame stabilizes, next 3 record)
        repeat(4) { session.processHandFrame(palmPose, 0.95f) }
        assertEquals(HandEnrollStep.VERIFY, session.currentStep)

        // Wrong pose in VERIFY must NOT unlock
        val wrongVerify = session.processHandFrame(upPose, 0.95f)
        assertFalse(wrongVerify.completed)
        assertTrue(wrongVerify.sampleRejected)

        // Correct SCROLL_DOWN pose twice unlocks enrollment
        val v1 = session.processHandFrame(downPose, 0.95f)
        assertFalse(v1.completed)
        val v2 = session.processHandFrame(downPose, 0.95f)
        assertTrue(v2.completed)
        assertEquals(HandEnrollStep.DONE, v2.step)
        assertEquals(3, v2.enrolledTemplates.size)
    }

    @Test
    fun eyeEnrollmentSession_filtersShortBlinksAndUnlocksAfterVerification() {
        val session = EyeEnrollmentSession(
            openFramesRequired = 4,
            singleBlinksRequired = 3,
            doubleBlinksRequired = 2
        )
        var t = 1000L
        fun feed(ear: Float, bs: Float, dt: Long = 50L): EyeEnrollUpdate {
            t += dt
            return session.processEyeSample(EyeFrameSample(t, ear, ear, bs, bs))
        }

        // Step 1: Open neutral eyes
        repeat(4) { feed(0.32f, 0.08f) }
        assertEquals(EyeEnrollStep.SINGLE_BLINK, session.currentStep)

        // Short natural blink (100ms) must be rejected
        feed(0.11f, 0.85f, dt = 50L)
        feed(0.11f, 0.85f, dt = 50L)
        val shortRes = feed(0.32f, 0.08f, dt = 50L)
        assertTrue("Expected short blink rejection", shortRes.sampleRejected)
        assertEquals(EyeEnrollStep.SINGLE_BLINK, session.currentStep)

        // 3 deliberate blinks (~300ms each)
        repeat(3) {
            feed(0.11f, 0.85f, dt = 100L)
            feed(0.11f, 0.85f, dt = 150L)
            feed(0.11f, 0.85f, dt = 150L)
            feed(0.32f, 0.08f, dt = 100L)
            feed(0.32f, 0.08f, dt = 300L)
        }
        assertEquals(EyeEnrollStep.DOUBLE_BLINK, session.currentStep)

        // 2 double blinks
        repeat(2) {
            // 1st blink
            feed(0.11f, 0.85f, dt = 100L)
            feed(0.11f, 0.85f, dt = 220L)
            feed(0.32f, 0.08f, dt = 100L)
            // 2nd blink within 850ms
            feed(0.11f, 0.85f, dt = 180L)
            feed(0.11f, 0.85f, dt = 220L)
            feed(0.32f, 0.08f, dt = 100L)
            feed(0.32f, 0.08f, dt = 1000L)
        }
        assertEquals(EyeEnrollStep.VERIFY, session.currentStep)

        // Step 4: Verify blink with clean open recovery + deliberate blink + flush window
        repeat(4) { feed(0.32f, 0.08f, dt = 80L) }
        feed(0.11f, 0.85f, dt = 50L)
        feed(0.11f, 0.85f, dt = 320L)
        feed(0.32f, 0.08f, dt = 50L)
        val finalUpdate = feed(0.32f, 0.08f, dt = 600L)
        assertTrue("Expected Eye enrollment to complete after verify blink", finalUpdate.completed)
        assertEquals(EyeEnrollStep.DONE, finalUpdate.step)
        assertNotNull(finalUpdate.result)
    }
}
