package com.de5des.justseen.ui.theme

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.de5des.justseen.ui.motion.LocalReducedMotion
import com.de5des.justseen.ui.motion.isSystemReducedMotion

/**
 * Observes system ANIMATOR_DURATION_SCALE and provides [LocalReducedMotion] to the entire UI tree.
 */
@Composable
fun JustSeenMotionProvider(
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    var reducedMotion by remember(context) {
        mutableStateOf(isSystemReducedMotion(context))
    }

    DisposableEffect(context) {
        val resolver = context.contentResolver
        val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reducedMotion = isSystemReducedMotion(context)
            }
        }
        runCatching {
            resolver.registerContentObserver(uri, false, observer)
        }
        reducedMotion = isSystemReducedMotion(context)
        onDispose {
            runCatching { resolver.unregisterContentObserver(observer) }
        }
    }

    CompositionLocalProvider(LocalReducedMotion provides reducedMotion) {
        content()
    }
}

/**
 * Extreme Pure Monochrome ("极端纯黑白 · 无框极简") Design Tokens.
 * 100% solid achromatic surfaces (#000000 / #FFFFFF + neutral gray steps), micro-rounded square geometry (4dp/5dp/3dp),
 * phone default system font with elevated weights. Zero red, zero warm tint, zero transparency.
 */
object JsColors {
    val BgPure = Color(0xFF000000)
    val BgCta = Color(0xFF0A0A0A)
    val BgWell = Color(0xFF0D0D0D)
    val BgPanel = Color(0xFF171717)
    val BgControlActive = Color(0xFF171717)
    val BgActive = Color(0xFF242424)

    val LineHair = Color(0xFF1F1F1F)
    val LineStrong = Color(0xFF333333)

    val InkPrimary = Color(0xFFFFFFFF)
    val InkSecondary = Color(0xFFB3B3B3)
    val InkTertiary = Color(0xFF808080)
    val InkMuted = Color(0xFF525252)

    val Accent = Color(0xFFFFFFFF)
    val OnAccent = Color(0xFF000000)
    val AlertBg = Color(0xFF171717)
}

object JsRadii {
    val Poster = 4.dp
    val Ctrl = 5.dp
    val Inner = 3.dp

    val PosterShape = RoundedCornerShape(Poster)
    val CtrlShape = RoundedCornerShape(Ctrl)
    val InnerShape = RoundedCornerShape(Inner)
}

object JsType {
    val H1 = TextStyle(
        fontFamily = FontFamily.Default,
        fontSize = 24.sp,
        lineHeight = 31.sp,
        fontWeight = FontWeight.Black,
        color = JsColors.InkPrimary,
        letterSpacing = (-0.4).sp,
    )
    val H2 = TextStyle(
        fontFamily = FontFamily.Default,
        fontSize = 17.5.sp,
        lineHeight = 23.sp,
        fontWeight = FontWeight.Black,
        color = JsColors.InkPrimary,
        letterSpacing = (-0.2).sp,
    )
    val Title = TextStyle(
        fontFamily = FontFamily.Default,
        fontSize = 15.5.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Bold,
        color = JsColors.InkPrimary,
        letterSpacing = (-0.1).sp,
    )
    val Body = TextStyle(
        fontFamily = FontFamily.Default,
        fontSize = 14.5.sp,
        lineHeight = 24.5.sp,
        fontWeight = FontWeight.Medium,
        color = JsColors.InkSecondary,
    )
    val Sub = TextStyle(
        fontFamily = FontFamily.Default,
        fontSize = 13.sp,
        lineHeight = 19.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = JsColors.InkSecondary,
    )
    val Label = TextStyle(
        fontFamily = FontFamily.Default,
        fontSize = 12.5.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.Bold,
        color = JsColors.InkTertiary,
        letterSpacing = 0.4.sp,
    )
    val Micro = TextStyle(
        fontFamily = FontFamily.Default,
        fontSize = 12.sp,
        lineHeight = 16.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = JsColors.InkTertiary,
    )

    val Mono = TextStyle(
        fontFamily = FontFamily.Default,
        fontSize = 13.5.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Bold,
        color = JsColors.InkPrimary,
        fontFeatureSettings = "tnum",
    )
    val MonoSub = TextStyle(
        fontFamily = FontFamily.Default,
        fontSize = 12.5.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.SemiBold,
        color = JsColors.InkSecondary,
        fontFeatureSettings = "tnum",
    )
    val MonoMicro = TextStyle(
        fontFamily = FontFamily.Default,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = JsColors.InkTertiary,
        fontFeatureSettings = "tnum",
    )
}
