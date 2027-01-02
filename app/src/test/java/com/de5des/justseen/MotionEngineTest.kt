package com.de5des.justseen

import androidx.compose.animation.core.Spring
import com.de5des.justseen.ui.motion.JsMotion
import com.de5des.justseen.ui.motion.computePredictiveBackVisuals
import com.de5des.justseen.ui.motion.shouldEngagePredictiveBack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionEngineTest {

    @Test
    fun easingCurves_hitExactEndpointsAndAreStrictlyMonotonic() {
        val curves = listOf(JsMotion.EaseOut, JsMotion.EaseInOut, JsMotion.EaseDrawer)
        for (curve in curves) {
            assertEquals(0f, curve.transform(0f), 1e-4f)
            assertEquals(1f, curve.transform(1f), 1e-4f)

            var prev = curve.transform(0f)
            for (step in 1..100) {
                val t = step / 100f
                val curr = curve.transform(t)
                assertTrue("Curve should be strictly monotonic at t=$t (prev=$prev, curr=$curr)", curr > prev)
                assertTrue("Curve output should remain within [0, 1] at t=$t: $curr", curr in 0f..1f)
                prev = curr
            }
        }
    }

    @Test
    fun easeOut_hasStrongInitialResponseAndDeceleratingTail() {
        // Strong ease-out (0.23, 1, 0.32, 1) covers most distance early
        val at20 = JsMotion.EaseOut.transform(0.20f)
        val at50 = JsMotion.EaseOut.transform(0.50f)
        assertTrue("EaseOut at 0.2 should be fast (> 0.50), got $at20", at20 > 0.50f)
        assertTrue("EaseOut at 0.5 should exceed 0.85, got $at50", at50 > 0.85f)

        // EaseInOut (0.77, 0, 0.175, 1): slow start, steep middle acceleration, smooth end
        val inOutEarly = JsMotion.EaseInOut.transform(0.15f)
        val inOutMidSpan = JsMotion.EaseInOut.transform(0.60f) - JsMotion.EaseInOut.transform(0.40f)
        val inOutLate = JsMotion.EaseInOut.transform(0.85f)
        assertTrue("EaseInOut should start gently (< 0.05 at 0.15), got $inOutEarly", inOutEarly < 0.05f)
        assertTrue("EaseInOut should accelerate strongly across midpoint (> 0.45), got $inOutMidSpan", inOutMidSpan > 0.45f)
        assertTrue("EaseInOut should settle smoothly near end (> 0.95 at 0.85), got $inOutLate", inOutLate > 0.95f)

        // EaseDrawer should have a strong iOS-style ease-out response
        val drawer30 = JsMotion.EaseDrawer.transform(0.30f)
        assertTrue("EaseDrawer at 0.3 should exceed 0.60, got $drawer30", drawer30 > 0.60f)
    }

    @Test
    fun durationTokensAndSprings_followDesignEngineeringRules() {
        assertEquals(110, JsMotion.DUR_PRESS)
        assertEquals(160, JsMotion.DUR_FAST)
        assertEquals(220, JsMotion.DUR_STD)
        assertEquals(150, JsMotion.DUR_NAV_ENTER)
        assertEquals(120, JsMotion.DUR_NAV_EXIT)
        assertTrue("Pop exit should be faster than push enter", JsMotion.DUR_NAV_EXIT < JsMotion.DUR_NAV_ENTER)
        assertTrue("All routine UI durations stay <= 220ms", JsMotion.DUR_NAV_ENTER <= 220)

        val snappy = JsMotion.springSnappy<Float>()
        val press = JsMotion.springPress<Float>()
        val bar = JsMotion.springBar<Float>()
        val fluid = JsMotion.springFluid<Float>()

        assertEquals(Spring.DampingRatioNoBouncy, snappy.dampingRatio, 1e-4f)
        assertEquals(Spring.DampingRatioNoBouncy, press.dampingRatio, 1e-4f)
        assertEquals(Spring.DampingRatioNoBouncy, bar.dampingRatio, 1e-4f)
        assertTrue("springFluid should allow subtle momentum bounce (0.80..0.92)", fluid.dampingRatio in 0.80f..0.92f)
        assertTrue("springPress should be stiffer than springSnappy", press.stiffness > snappy.stiffness)
    }

    @Test
    fun predictiveBackVisuals_exactBoundariesAndMidpoint() {
        val start = computePredictiveBackVisuals(progress = 0f, reducedMotion = false)
        assertEquals(0f, start.translationFraction, 1e-5f)
        assertEquals(1f, start.alpha, 1e-5f)
        assertEquals(0.96f, start.scale, 1e-5f)
        assertEquals(0.32f, start.dimAlpha, 1e-5f)

        val mid = computePredictiveBackVisuals(progress = 0.5f, reducedMotion = false)
        assertEquals(JsMotion.BACK_MAX_TRANSLATION_FRACTION * 0.5f, mid.translationFraction, 1e-5f)
        assertTrue("Mid-drag alpha should remain legible (> 0.5) and < 1.0, got ${mid.alpha}", mid.alpha in 0.55f..0.85f)
        assertEquals(0.98f, mid.scale, 1e-5f)
        assertEquals(0.16f, mid.dimAlpha, 1e-5f)

        val end = computePredictiveBackVisuals(progress = 1f, reducedMotion = false)
        assertEquals(JsMotion.BACK_MAX_TRANSLATION_FRACTION, end.translationFraction, 1e-5f)
        assertEquals(0f, end.alpha, 1e-5f)
        assertEquals(1f, end.scale, 1e-5f)
        assertEquals(0f, end.dimAlpha, 1e-5f)
    }

    @Test
    fun predictiveBackVisuals_strictlyMonotonicAcrossUnitInterval() {
        var prev = computePredictiveBackVisuals(0f, reducedMotion = false)
        for (i in 1..100) {
            val p = i / 100f
            val curr = computePredictiveBackVisuals(p, reducedMotion = false)
            assertTrue("translationFraction must strictly increase at p=$p", curr.translationFraction > prev.translationFraction)
            assertTrue("alpha must strictly decrease at p=$p", curr.alpha < prev.alpha)
            assertTrue("scale must strictly increase at p=$p", curr.scale > prev.scale)
            assertTrue("dimAlpha must strictly decrease at p=$p", curr.dimAlpha < prev.dimAlpha)
            prev = curr
        }
    }

    @Test
    fun predictiveBackVisuals_clampsOutOfBoundsAndNaN() {
        val zero = computePredictiveBackVisuals(0f, reducedMotion = false)
        val one = computePredictiveBackVisuals(1f, reducedMotion = false)

        assertEquals(zero, computePredictiveBackVisuals(-0.5f, reducedMotion = false))
        assertEquals(zero, computePredictiveBackVisuals(Float.NEGATIVE_INFINITY, reducedMotion = false))
        assertEquals(zero, computePredictiveBackVisuals(Float.NaN, reducedMotion = false))
        assertEquals(one, computePredictiveBackVisuals(1.5f, reducedMotion = false))
        assertEquals(one, computePredictiveBackVisuals(Float.POSITIVE_INFINITY, reducedMotion = false))
    }

    @Test
    fun predictiveBackVisuals_reducedMotionEliminatesTranslationAndScale() {
        val samples = listOf(-0.2f, 0f, 0.25f, 0.5f, 0.75f, 1f, 1.5f)
        for (p in samples) {
            val v = computePredictiveBackVisuals(p, reducedMotion = true)
            assertEquals("Reduced motion must have 0 translation at p=$p", 0f, v.translationFraction, 1e-6f)
            assertEquals("Reduced motion must keep scale=1 at p=$p", 1f, v.scale, 1e-6f)
            assertTrue("alpha must stay in [0, 1] at p=$p", v.alpha in 0f..1f)
            assertTrue("dimAlpha must stay in [0, 0.32] at p=$p", v.dimAlpha in 0f..0.32f)
        }

        // Still preserves smooth cross-fade opacity transitions
        val rStart = computePredictiveBackVisuals(0f, reducedMotion = true)
        val rMid = computePredictiveBackVisuals(0.5f, reducedMotion = true)
        val rEnd = computePredictiveBackVisuals(1f, reducedMotion = true)
        assertEquals(1f, rStart.alpha, 1e-5f)
        assertTrue(rMid.alpha < rStart.alpha && rMid.alpha > rEnd.alpha)
        assertEquals(0f, rEnd.alpha, 1e-5f)
        assertEquals(0.32f, rStart.dimAlpha, 1e-5f)
        assertEquals(0.16f, rMid.dimAlpha, 1e-5f)
        assertEquals(0f, rEnd.dimAlpha, 1e-5f)
    }

    @Test
    fun shouldEngagePredictiveBack_filtersSingleOrTinyOemEvents() {
        assertFalse(shouldEngagePredictiveBack(maxProgress = 0f, engagedEventCount = 0))
        assertFalse(shouldEngagePredictiveBack(maxProgress = 0.02f, engagedEventCount = 5))
        assertFalse(shouldEngagePredictiveBack(maxProgress = 0.25f, engagedEventCount = 1))
        assertFalse(shouldEngagePredictiveBack(maxProgress = Float.NaN, engagedEventCount = 3))
        assertTrue(shouldEngagePredictiveBack(maxProgress = JsMotion.BACK_ENGAGE_THRESHOLD, engagedEventCount = 2))
        assertTrue(shouldEngagePredictiveBack(maxProgress = 0.35f, engagedEventCount = 8))
    }
}
