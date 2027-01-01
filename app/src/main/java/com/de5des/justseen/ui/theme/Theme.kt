package com.de5des.justseen.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Frameless Black Concrete ("无框黑水泥 · 克制黑红") Design Tokens.
 * 100% solid surfaces, micro-rounded square geometry (4dp/5dp/3dp), phone default system font with elevated weights.
 */
object JsColors {
    val BgPure = Color(0xFF060608)
    val BgWell = Color(0xFF101014)
    val BgPanel = Color(0xFF16161B)
    val BgActive = Color(0xFF1E1E25)

    val LineHair = Color(0xFF1D1D23)
    val LineStrong = Color(0xFF2C2C35)

    val InkPrimary = Color(0xFFF4F2ED)
    val InkSecondary = Color(0xFFAEACA6)
    val InkTertiary = Color(0xFF82807A)
    val InkMuted = Color(0xFF5A5854)

    val BloodRed = Color(0xFFD92332)
    val BloodRedDark = Color(0xFF220A0E)
    val BloodRedInk = Color(0xFFE86B74)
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
