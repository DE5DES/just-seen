package com.de5des.justseen.ui.motion

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Unified physical motion tokens and springs for Just Seen.
 * Built on Emil Kowalski's strong ease-out curves and Apple Fluid Interfaces springs:
 * critically damped by default (no overshoot), subtle bounce reserved for momentum rails,
 * and first-class Reduced Motion degradation.
 */
object JsMotion {
    // Strong ease curves (never use weak default ease or ease-in for UI)
    val EaseOut = CubicBezierEasing(0.23f, 1.0f, 0.32f, 1.0f)
    val EaseInOut = CubicBezierEasing(0.77f, 0.0f, 0.175f, 1.0f)
    val EaseDrawer = CubicBezierEasing(0.32f, 0.72f, 0.0f, 1.0f)

    // Duration scale (all routine UI motion strictly <= 260ms; pop slightly faster than push)
    const val DUR_PRESS = 110
    const val DUR_FAST = 160
    const val DUR_STD = 220
    const val DUR_NAV_ENTER = 260
    const val DUR_NAV_EXIT = 210
    const val DUR_REDUCED_FADE = 120

    // Predictive back visual bounds (aligned with standard 12% pop translation for seamless handoff)
    const val BACK_MAX_TRANSLATION_FRACTION = 0.14f
    const val BACK_ENGAGE_THRESHOLD = 0.04f
    const val BACK_HOME_MIN_SCALE = 0.96f
    const val BACK_HOME_MAX_DIM_ALPHA = 0.32f

    // Apple-style physics springs
    fun <T> springSnappy(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 520f,
    )

    fun <T> springFluid(): SpringSpec<T> = spring(
        dampingRatio = 0.86f,
        stiffness = 460f,
    )

    fun <T> springPress(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 700f,
    )

    fun <T> springBar(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 340f,
    )

    fun <T> tweenFast(reducedMotion: Boolean = false): TweenSpec<T> = tween(
        durationMillis = if (reducedMotion) DUR_REDUCED_FADE else DUR_FAST,
        easing = EaseOut,
    )

    fun <T> tweenStd(reducedMotion: Boolean = false): TweenSpec<T> = tween(
        durationMillis = if (reducedMotion) DUR_REDUCED_FADE else DUR_STD,
        easing = EaseOut,
    )
}

/**
 * CompositionLocal reflecting the user's system "Remove animations" / Reduced Motion preference.
 */
val LocalReducedMotion = staticCompositionLocalOf { false }

/**
 * Reads system animator duration scale; returns true when animations are disabled (scale <= 0).
 */
fun isSystemReducedMotion(context: Context): Boolean = runCatching {
    val scale = Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    )
    scale <= 0f
}.getOrDefault(false)

/**
 * Layered visual state driven 1:1 by predictive back gesture progress in [0f, 1f].
 *
 * @property translationFraction Top page horizontal shift fraction of viewport width (0f..0.28f; 0f when reducedMotion).
 * @property alpha Top page opacity (1f..0f).
 * @property scale Underlying HomeScreen scale (0.96f..1f; 1f when reducedMotion).
 * @property dimAlpha Underlying HomeScreen dimming amount (0.32f..0f; visible alpha = 1f - dimAlpha = 0.68f..1f).
 */
@Immutable
data class PredictiveBackVisuals(
    val translationFraction: Float,
    val alpha: Float,
    val scale: Float,
    val dimAlpha: Float,
)

/**
 * Determines whether a system back gesture delivered genuine continuous drag progress
 * (as opposed to OEM edge-swipe gestures that render their own arrow and emit 0-1 instant events on release).
 */
fun shouldEngagePredictiveBack(
    maxProgress: Float,
    engagedEventCount: Int,
): Boolean {
    if (maxProgress.isNaN()) return false
    return engagedEventCount >= 2 && maxProgress >= JsMotion.BACK_ENGAGE_THRESHOLD
}

/**
 * Pure monotonic mapping from predictive back gesture progress [0f..1f] to layered foreground/background visuals.
 * Clamps out-of-range and NaN inputs safely. Under [reducedMotion], translation is 0f and scale is 1f.
 */
fun computePredictiveBackVisuals(
    progress: Float,
    reducedMotion: Boolean,
): PredictiveBackVisuals {
    val p = if (progress.isNaN()) 0f else progress.coerceIn(0f, 1f)
    val translationFraction = if (reducedMotion) 0f else JsMotion.BACK_MAX_TRANSLATION_FRACTION * p
    // Keep foreground legible during mid-drag while reaching exact 0f at committed exit (p == 1f)
    val alpha = (1f - (0.35f * p + 0.65f * p * p)).coerceIn(0f, 1f)
    val scale = if (reducedMotion) {
        1f
    } else {
        JsMotion.BACK_HOME_MIN_SCALE + (1f - JsMotion.BACK_HOME_MIN_SCALE) * p
    }
    val dimAlpha = (JsMotion.BACK_HOME_MAX_DIM_ALPHA * (1f - p)).coerceIn(0f, JsMotion.BACK_HOME_MAX_DIM_ALPHA)
    return PredictiveBackVisuals(
        translationFraction = translationFraction,
        alpha = alpha,
        scale = scale,
        dimAlpha = dimAlpha,
    )
}

/**
 * Instant pointer-down tactile micro-scale modifier backed by a critically damped spring.
 * Reads animation state inside [graphicsLayer] so pressing causes zero extra recompositions.
 * Automatically disabled when [reducedMotion] is enabled.
 */
@Composable
fun Modifier.motionPressScale(
    interactionSource: InteractionSource,
    reducedMotion: Boolean = LocalReducedMotion.current,
    pressedScale: Float = 0.97f,
): Modifier {
    if (reducedMotion) return this
    val pressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = JsMotion.springPress(),
        label = "motionPressScale",
    )
    return this.graphicsLayer {
        val s = scaleState.value
        scaleX = s
        scaleY = s
    }
}
