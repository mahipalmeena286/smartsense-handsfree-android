package com.smartsense.handsfree.vision

import com.smartsense.handsfree.data.model.ControlAction
import com.smartsense.handsfree.data.model.NormalizedPoint
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sqrt

/**
 * Scale- and translation-invariant 42-D landmark signature matcher (just like fingerprint
 * template matching) so SmartSense remembers the EXACT movement the user enrolled.
 *
 * No video or photos are stored — only compact numerical float vectors stay on-device.
 */
object GestureTemplateMatcher {

    const val HAND_SIGNATURE_SIZE = 42 // 21 landmarks * (dx, dy)

    fun normalizeHandSignature(landmarks: List<NormalizedPoint>): List<Float> {
        if (landmarks.size < 21) return emptyList()
        val wrist = landmarks[0]
        val palmScale = hypot(
            abs(landmarks[9].x - wrist.x),
            abs(landmarks[9].y - wrist.y)
        ).coerceAtLeast(0.05f)

        val raw = FloatArray(HAND_SIGNATURE_SIZE)
        var sumSq = 0.0
        for (i in 0 until 21) {
            val dx = (landmarks[i].x - wrist.x) / palmScale
            val dy = (landmarks[i].y - wrist.y) / palmScale
            raw[i * 2] = dx
            raw[i * 2 + 1] = dy
            sumSq += (dx * dx + dy * dy).toDouble()
        }
        val norm = sqrt(sumSq).toFloat().coerceAtLeast(1e-6f)
        return raw.map { it / norm }
    }

    fun averageSignatures(samples: List<List<Float>>): List<Float> {
        if (samples.isEmpty()) return emptyList()
        val dim = samples.first().size
        val acc = DoubleArray(dim)
        var count = 0
        for (s in samples) {
            if (s.size != dim) continue
            for (i in 0 until dim) acc[i] += s[i].toDouble()
            count++
        }
        if (count == 0) return emptyList()
        var sumSq = 0.0
        val avg = FloatArray(dim) { i ->
            val v = (acc[i] / count).toFloat()
            sumSq += (v * v).toDouble()
            v
        }
        val norm = sqrt(sumSq).toFloat().coerceAtLeast(1e-6f)
        return avg.map { it / norm }
    }

    fun cosineSimilarity(a: List<Float>, b: List<Float>): Float {
        if (a.isEmpty() || a.size != b.size) return 0f
        var dot = 0.0
        var normA = 0.0
        var normB = 0.0
        for (i in a.indices) {
            dot += (a[i] * b[i]).toDouble()
            normA += (a[i] * a[i]).toDouble()
            normB += (b[i] * b[i]).toDouble()
        }
        val denom = sqrt(normA * normB)
        if (denom <= 1e-8) return 0f
        return (dot / denom).toFloat().coerceIn(-1f, 1f)
    }

    data class MatchResult(
        val action: ControlAction?,
        val similarity: Float,
        val secondBest: Float
    )

    fun matchHandTemplates(
        liveSignature: List<Float>,
        templates: Map<ControlAction, List<Float>>,
        threshold: Float = 0.88f,
        minMargin: Float = 0.03f
    ): MatchResult {
        if (liveSignature.isEmpty() || templates.isEmpty()) {
            return MatchResult(null, 0f, 0f)
        }
        var bestAction: ControlAction? = null
        var bestScore = -1f
        var secondScore = -1f
        for ((action, template) in templates) {
            if (template.size != liveSignature.size) continue
            val sim = cosineSimilarity(liveSignature, template)
            if (sim > bestScore) {
                secondScore = bestScore
                bestScore = sim
                bestAction = action
            } else if (sim > secondScore) {
                secondScore = sim
            }
        }
        val passedThreshold = bestScore >= threshold
        val passedMargin = templates.size < 2 || (bestScore - secondScore) >= minMargin
        return if (passedThreshold && passedMargin) {
            MatchResult(bestAction, bestScore.coerceAtLeast(0f), secondScore.coerceAtLeast(0f))
        } else {
            MatchResult(null, bestScore.coerceAtLeast(0f), secondScore.coerceAtLeast(0f))
        }
    }
}

enum class HandEnrollStep(val title: String, val instruction: String, val targetAction: ControlAction?) {
    SCROLL_DOWN(
        "Step 1/4: Scroll Down",
        "Hold the hand/finger movement you want for SCROLL DOWN steadily in view.",
        ControlAction.SCROLL_DOWN
    ),
    SCROLL_UP(
        "Step 2/4: Scroll Up",
        "Hold a DIFFERENT hand/finger pose for SCROLL UP steadily in view.",
        ControlAction.SCROLL_UP
    ),
    STOP_SCROLL(
        "Step 3/4: Pause / Stop",
        "Hold a DIFFERENT pose (e.g. Open Palm) for STOP / PAUSE steadily.",
        ControlAction.STOP_SCROLL
    ),
    VERIFY(
        "Step 4/4: Verify Scroll Down",
        "Show your SCROLL DOWN pose again to verify SmartSense remembers it accurately!",
        ControlAction.SCROLL_DOWN
    ),
    DONE(
        "Enrolled & Verified!",
        "Perfect! SmartSense remembered your exact movements. Finger Control is now unlocked.",
        null
    )
}

data class HandEnrollUpdate(
    val step: HandEnrollStep,
    val stepProgress: Float,
    val totalProgress: Float,
    val hint: String,
    val sampleRejected: Boolean = false,
    val completed: Boolean = false,
    val enrolledTemplates: Map<ControlAction, List<Float>> = emptyMap(),
    val calibratedScale: Float = 1.0f
)

class HandEnrollmentSession(
    private val samplesPerPose: Int = 10,
    private val verifyFramesRequired: Int = 4,
    private val maxSimilarityBetweenPoses: Float = 0.90f,
    private val verifyThreshold: Float = 0.87f
) {
    private var stepIndex = 0
    private val stepSamples = mutableListOf<List<Float>>()
    private val savedTemplates = mutableMapOf<ControlAction, List<Float>>()
    private val scaleSamples = mutableListOf<Float>()
    private var prevFrameSig: List<Float>? = null
    private var verifyStreak = 0

    val currentStep: HandEnrollStep
        get() = HandEnrollStep.entries[stepIndex.coerceIn(0, HandEnrollStep.entries.lastIndex)]

    fun reset() {
        stepIndex = 0
        stepSamples.clear()
        savedTemplates.clear()
        scaleSamples.clear()
        prevFrameSig = null
        verifyStreak = 0
    }

    fun processHandFrame(landmarks: List<NormalizedPoint>, confidence: Float): HandEnrollUpdate {
        val step = currentStep
        if (step == HandEnrollStep.DONE) {
            return HandEnrollUpdate(
                step = step,
                stepProgress = 1f,
                totalProgress = 1f,
                hint = step.instruction,
                completed = true,
                enrolledTemplates = savedTemplates.toMap(),
                calibratedScale = scaleSamples.average().toFloat().takeIf { !it.isNaN() } ?: 1.0f
            )
        }

        if (landmarks.size < 21 || confidence < 0.55f) {
            return progressUpdate(
                hint = "Move hand clearly into the frame (good light)",
                rejected = true
            )
        }

        val sig = GestureTemplateMatcher.normalizeHandSignature(landmarks)
        val scale = HandGestureClassifier.computePalmScale(landmarks)

        if (step == HandEnrollStep.VERIFY) {
            val downTemplate = savedTemplates[ControlAction.SCROLL_DOWN].orEmpty()
            val match = GestureTemplateMatcher.matchHandTemplates(
                liveSignature = sig,
                templates = savedTemplates,
                threshold = verifyThreshold,
                minMargin = 0.02f
            )
            val downSim = GestureTemplateMatcher.cosineSimilarity(sig, downTemplate)
            return if (match.action == ControlAction.SCROLL_DOWN && downSim >= verifyThreshold) {
                verifyStreak++
                if (verifyStreak >= verifyFramesRequired) {
                    stepIndex = HandEnrollStep.DONE.ordinal
                    HandEnrollUpdate(
                        step = HandEnrollStep.DONE,
                        stepProgress = 1f,
                        totalProgress = 1f,
                        hint = "Verified (${(downSim * 100).toInt()}% match)! Finger Control unlocked.",
                        completed = true,
                        enrolledTemplates = savedTemplates.toMap(),
                        calibratedScale = scaleSamples.average().toFloat().takeIf { !it.isNaN() } ?: 1.0f
                    )
                } else {
                    progressUpdate("Great match (${(downSim * 100).toInt()}%)! Hold steady ($verifyStreak/$verifyFramesRequired)")
                }
            } else {
                verifyStreak = 0
                progressUpdate(
                    hint = "Show your exact SCROLL DOWN pose (current match ${(downSim * 100).toInt()}%)",
                    rejected = true
                )
            }
        }

        // Recording step: ensure hand is steady relative to previous frame
        val prev = prevFrameSig
        prevFrameSig = sig
        if (prev != null) {
            val stability = GestureTemplateMatcher.cosineSimilarity(sig, prev)
            if (stability < 0.93f) {
                return progressUpdate(
                    hint = "Hold your hand steady while recording...",
                    rejected = true
                )
            }
        }

        // Reject pose if too similar to an already enrolled different action
        val target = step.targetAction!!
        for ((existingAction, existingSig) in savedTemplates) {
            if (existingAction == target) continue
            val sim = GestureTemplateMatcher.cosineSimilarity(sig, existingSig)
            if (sim > maxSimilarityBetweenPoses) {
                return progressUpdate(
                    hint = "Too similar to ${existingAction.label} (${(sim * 100).toInt()}%)! Use a different pose.",
                    rejected = true
                )
            }
        }

        stepSamples.add(sig)
        scaleSamples.add(scale)

        return if (stepSamples.size >= samplesPerPose) {
            savedTemplates[target] = GestureTemplateMatcher.averageSignatures(stepSamples)
            stepSamples.clear()
            prevFrameSig = null
            stepIndex++
            HandEnrollUpdate(
                step = currentStep,
                stepProgress = 0f,
                totalProgress = stepIndex / 4f,
                hint = "Saved ${target.label}! Now: ${currentStep.instruction}",
                enrolledTemplates = savedTemplates.toMap()
            )
        } else {
            progressUpdate("Recording ${target.label}... ${stepSamples.size}/$samplesPerPose")
        }
    }

    private fun progressUpdate(hint: String, rejected: Boolean = false): HandEnrollUpdate {
        val stepFrac = when (currentStep) {
            HandEnrollStep.VERIFY -> verifyStreak.toFloat() / verifyFramesRequired.toFloat()
            HandEnrollStep.DONE -> 1f
            else -> stepSamples.size.toFloat() / samplesPerPose.toFloat()
        }.coerceIn(0f, 1f)
        val total = ((stepIndex + stepFrac) / 4f).coerceIn(0f, 1f)
        return HandEnrollUpdate(
            step = currentStep,
            stepProgress = stepFrac,
            totalProgress = total,
            hint = hint,
            sampleRejected = rejected,
            enrolledTemplates = savedTemplates.toMap()
        )
    }
}

enum class EyeEnrollStep(val title: String, val instruction: String) {
    OPEN_NEUTRAL(
        "Step 1/4: Open Eyes",
        "Look naturally at the screen with BOTH eyes relaxed and OPEN."
    ),
    SINGLE_BLINK(
        "Step 2/4: Scroll Down Blink",
        "Perform 3 deliberate blinks (hold shut briefly, ~0.3s each)."
    ),
    DOUBLE_BLINK(
        "Step 3/4: Double Blink Test",
        "Perform 2 clear double blinks (close-open-close-open)."
    ),
    VERIFY(
        "Step 4/4: Verify & Unlock",
        "Do 1 deliberate Scroll Down blink now to verify SmartSense recognizes YOUR blink!"
    ),
    DONE(
        "Enrolled & Verified!",
        "Perfect! Eye Control learned your exact blink profile and is now unlocked."
    )
}

data class EyeEnrollResult(
    val openEar: Float,
    val closedEar: Float,
    val openBlendshape: Float,
    val closedBlendshape: Float,
    val minBlinkMs: Long,
    val intentionalBlinkMaxMs: Long
)

data class EyeEnrollUpdate(
    val step: EyeEnrollStep,
    val stepProgress: Float,
    val totalProgress: Float,
    val hint: String,
    val sampleRejected: Boolean = false,
    val completed: Boolean = false,
    val result: EyeEnrollResult? = null
)

class EyeEnrollmentSession(
    private val openFramesRequired: Int = 12,
    private val singleBlinksRequired: Int = 3,
    private val doubleBlinksRequired: Int = 2
) {
    private var stepIndex = 0
    private val openEarSamples = mutableListOf<Float>()
    private val openBsSamples = mutableListOf<Float>()
    private val closedEarSamples = mutableListOf<Float>()
    private val closedBsSamples = mutableListOf<Float>()
    private val blinkDurations = mutableListOf<Long>()

    private var blinkClosedStartMs: Long? = null
    private var singleBlinkCount = 0
    private var doubleBlinkCount = 0
    private var doubleFirstReleaseMs: Long? = null
    private var verifyStateMachine = EyeBlinkStateMachine()
    private var computedResult: EyeEnrollResult? = null

    val currentStep: EyeEnrollStep
        get() = EyeEnrollStep.entries[stepIndex.coerceIn(0, EyeEnrollStep.entries.lastIndex)]

    fun reset() {
        stepIndex = 0
        openEarSamples.clear()
        openBsSamples.clear()
        closedEarSamples.clear()
        closedBsSamples.clear()
        blinkDurations.clear()
        blinkClosedStartMs = null
        singleBlinkCount = 0
        doubleBlinkCount = 0
        doubleFirstReleaseMs = null
        verifyStateMachine.reset()
        computedResult = null
    }

    fun processEyeSample(sample: EyeFrameSample): EyeEnrollUpdate {
        val step = currentStep
        if (step == EyeEnrollStep.DONE) {
            return EyeEnrollUpdate(step, 1f, 1f, step.instruction, completed = true, result = computedResult)
        }

        val avgEar = (sample.leftEar + sample.rightEar) * 0.5f
        val avgBs = (sample.leftBlinkScore + sample.rightBlinkScore) * 0.5f
        if (avgEar <= 0.01f) {
            return progressUpdate("Face not clear — look directly at the front camera", rejected = true)
        }

        when (step) {
            EyeEnrollStep.OPEN_NEUTRAL -> {
                if (avgBs > 0.38f) {
                    return progressUpdate("Keep BOTH eyes fully open and look straight", rejected = true)
                }
                openEarSamples.add(avgEar)
                openBsSamples.add(avgBs)
                if (openEarSamples.size >= openFramesRequired) {
                    stepIndex++
                    return EyeEnrollUpdate(
                        step = currentStep,
                        stepProgress = 0f,
                        totalProgress = stepIndex / 4f,
                        hint = "Open baseline saved! Now do $singleBlinksRequired deliberate blinks."
                    )
                }
                return progressUpdate("Scanning open eyes... ${openEarSamples.size}/$openFramesRequired")
            }

            EyeEnrollStep.SINGLE_BLINK -> {
                val closedNow = avgBs >= 0.62f || avgEar <= (openEarBaseline() * 0.62f)
                if (closedNow) {
                    if (blinkClosedStartMs == null) blinkClosedStartMs = sample.timestampMs
                    closedEarSamples.add(avgEar)
                    closedBsSamples.add(avgBs)
                    return progressUpdate("Blink detected — now open your eyes")
                } else {
                    val start = blinkClosedStartMs
                    if (start != null) {
                        val dur = sample.timestampMs - start
                        blinkClosedStartMs = null
                        if (dur in 160L..1200L) {
                            blinkDurations.add(dur)
                            singleBlinkCount++
                            if (singleBlinkCount >= singleBlinksRequired) {
                                stepIndex++
                                doubleFirstReleaseMs = null
                                return EyeEnrollUpdate(
                                    step = currentStep,
                                    stepProgress = 0f,
                                    totalProgress = stepIndex / 4f,
                                    hint = "Great! Now perform $doubleBlinksRequired double blinks."
                                )
                            }
                            return progressUpdate("Good blink ($singleBlinkCount/$singleBlinksRequired)! Duration ${dur}ms")
                        } else {
                            return progressUpdate(
                                if (dur < 160L) "Too quick (${dur}ms) — hold blink slightly longer" else "Too long (${dur}ms) — try a crisp ~0.3s blink",
                                rejected = true
                            )
                        }
                    }
                    return progressUpdate("Do a deliberate blink ($singleBlinkCount/$singleBlinksRequired)")
                }
            }

            EyeEnrollStep.DOUBLE_BLINK -> {
                val closedNow = avgBs >= 0.62f || avgEar <= (openEarBaseline() * 0.62f)
                if (closedNow) {
                    if (blinkClosedStartMs == null) blinkClosedStartMs = sample.timestampMs
                    return progressUpdate("Keep blinking...")
                } else {
                    val start = blinkClosedStartMs
                    if (start != null) {
                        val dur = sample.timestampMs - start
                        blinkClosedStartMs = null
                        if (dur in 130L..900L) {
                            val firstRel = doubleFirstReleaseMs
                            if (firstRel != null && sample.timestampMs - firstRel <= 850L) {
                                doubleFirstReleaseMs = null
                                doubleBlinkCount++
                                if (doubleBlinkCount >= doubleBlinksRequired) {
                                    computedResult = buildEnrollResult()
                                    verifyStateMachine.reset()
                                    stepIndex++
                                    return EyeEnrollUpdate(
                                        step = currentStep,
                                        stepProgress = 0f,
                                        totalProgress = stepIndex / 4f,
                                        hint = "Awesome! Do 1 deliberate blink now to verify & unlock!"
                                    )
                                }
                                return progressUpdate("Double blink captured ($doubleBlinkCount/$doubleBlinksRequired)!")
                            } else {
                                doubleFirstReleaseMs = sample.timestampMs
                                return progressUpdate("1st blink got — blink once more quickly!")
                            }
                        }
                    } else if (doubleFirstReleaseMs != null && sample.timestampMs - doubleFirstReleaseMs!! > 900L) {
                        doubleFirstReleaseMs = null
                    }
                    return progressUpdate("Perform double blink ($doubleBlinkCount/$doubleBlinksRequired)")
                }
            }

            EyeEnrollStep.VERIFY -> {
                val res = computedResult ?: buildEnrollResult()
                val verifySettings = com.smartsense.handsfree.data.model.EyeSettings(
                    enabled = true,
                    sensitivity = 0.48f,
                    minBlinkMs = res.minBlinkMs,
                    intentionalBlinkMaxMs = res.intentionalBlinkMaxMs,
                    doubleBlinkWindowMs = 450L,
                    longBlinkMs = (res.intentionalBlinkMaxMs + 250L).coerceAtLeast(800L),
                    longClosureMs = 2000L,
                    gestureCooldownMs = 500L,
                    antiFalseBlinkEnabled = true,
                    calibratedOpenEar = res.openEar,
                    calibratedClosedEar = res.closedEar,
                    calibratedOpenBlendshape = res.openBlendshape,
                    calibratedClosedBlendshape = res.closedBlendshape,
                    isCalibrated = true
                )
                val stepRes = verifyStateMachine.process(sample, verifySettings)
                if (stepRes.detectedGesture == com.smartsense.handsfree.data.model.EyeGesture.SINGLE_BLINK ||
                    stepRes.detectedGesture == com.smartsense.handsfree.data.model.EyeGesture.DOUBLE_BLINK
                ) {
                    stepIndex = EyeEnrollStep.DONE.ordinal
                    return EyeEnrollUpdate(
                        step = EyeEnrollStep.DONE,
                        stepProgress = 1f,
                        totalProgress = 1f,
                        hint = "Verified! Your blink template is saved & Eye Control is unlocked.",
                        completed = true,
                        result = res
                    )
                }
                return progressUpdate(
                    if (stepRes.falseBlinkFiltered) "Too fast! Try a deliberate blink like you just recorded."
                    else "Perform 1 deliberate blink to verify & unlock"
                )
            }

            EyeEnrollStep.DONE -> return EyeEnrollUpdate(step, 1f, 1f, step.instruction, completed = true, result = computedResult)
        }
    }

    private fun openEarBaseline(): Float =
        openEarSamples.average().toFloat().takeIf { !it.isNaN() && it > 0.12f } ?: 0.31f

    private fun buildEnrollResult(): EyeEnrollResult {
        val openEar = openEarBaseline()
        val closedEar = closedEarSamples.average().toFloat()
            .takeIf { !it.isNaN() && it < openEar - 0.05f }
            ?: (openEar * 0.45f)
        val openBs = openBsSamples.average().toFloat().takeIf { !it.isNaN() } ?: 0.10f
        val closedBs = closedBsSamples.average().toFloat()
            .takeIf { !it.isNaN() && it > openBs + 0.25f }
            ?: 0.78f
        val avgDur = blinkDurations.average().toLong().takeIf { it > 0L } ?: 320L
        val minDur = (avgDur * 0.72f).toLong().coerceIn(190L, 420L)
        val maxDur = (avgDur * 1.65f).toLong().coerceIn(500L, 900L)
        return EyeEnrollResult(
            openEar = openEar,
            closedEar = closedEar,
            openBlendshape = openBs,
            closedBlendshape = closedBs,
            minBlinkMs = minDur,
            intentionalBlinkMaxMs = maxDur
        )
    }

    private fun progressUpdate(hint: String, rejected: Boolean = false): EyeEnrollUpdate {
        val frac = when (currentStep) {
            EyeEnrollStep.OPEN_NEUTRAL -> openEarSamples.size.toFloat() / openFramesRequired
            EyeEnrollStep.SINGLE_BLINK -> singleBlinkCount.toFloat() / singleBlinksRequired
            EyeEnrollStep.DOUBLE_BLINK -> doubleBlinkCount.toFloat() / doubleBlinksRequired
            EyeEnrollStep.VERIFY -> 0.5f
            EyeEnrollStep.DONE -> 1f
        }.coerceIn(0f, 1f)
        return EyeEnrollUpdate(
            step = currentStep,
            stepProgress = frac,
            totalProgress = ((stepIndex + frac) / 4f).coerceIn(0f, 1f),
            hint = hint,
            sampleRejected = rejected
        )
    }
}
