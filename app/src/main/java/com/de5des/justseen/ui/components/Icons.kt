package com.de5des.justseen.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Hand-crafted minimalist line icons (1.9-2.1dp rounded strokes matching bold typography weight).
 * All Path and Stroke objects are cached via Modifier.drawWithCache for zero per-frame allocations.
 */
@Composable
fun IconSearch(color: Color, size: Dp = 19.dp) {
    Spacer(
        modifier = Modifier
            .size(size)
            .drawWithCache {
                val sx = this.size.width / 24f
                val sy = this.size.height / 24f
                val sw = 2.0f * sx
                val stroke = Stroke(width = sw)
                val center = Offset(10.5f * sx, 10.5f * sy)
                val radius = 6.2f * sx
                val handleStart = Offset(15.3f * sx, 15.3f * sy)
                val handleEnd = Offset(20.0f * sx, 20.0f * sy)
                onDrawBehind {
                    drawCircle(color = color, radius = radius, center = center, style = stroke)
                    drawLine(
                        color = color,
                        start = handleStart,
                        end = handleEnd,
                        strokeWidth = sw,
                        cap = StrokeCap.Round,
                    )
                }
            },
    )
}

@Composable
fun IconTimeline(color: Color, size: Dp = 19.dp) {
    Spacer(
        modifier = Modifier
            .size(size)
            .drawWithCache {
                val sx = this.size.width / 24f
                val sy = this.size.height / 24f
                val sw = 2.0f * sx
                val s1 = Offset(4f * sx, 7f * sy)
                val e1 = Offset(20f * sx, 7f * sy)
                val s2 = Offset(4f * sx, 12f * sy)
                val e2 = Offset(20f * sx, 12f * sy)
                val s3 = Offset(4f * sx, 17f * sy)
                val e3 = Offset(14f * sx, 17f * sy)
                onDrawBehind {
                    drawLine(color, s1, e1, sw, StrokeCap.Round)
                    drawLine(color, s2, e2, sw, StrokeCap.Round)
                    drawLine(color, s3, e3, sw, StrokeCap.Round)
                }
            },
    )
}

@Composable
fun IconGrid(color: Color, size: Dp = 19.dp) {
    Spacer(
        modifier = Modifier
            .size(size)
            .drawWithCache {
                val sx = this.size.width / 24f
                val sy = this.size.height / 24f
                val sw = 1.9f * sx
                val cr = CornerRadius(1.5f * sx, 1.5f * sy)
                val rectSize = Size(6.8f * sx, 6.8f * sy)
                val stroke = Stroke(width = sw)
                val o1 = Offset(4.0f * sx, 4.0f * sy)
                val o2 = Offset(13.2f * sx, 4.0f * sy)
                val o3 = Offset(4.0f * sx, 13.2f * sy)
                val o4 = Offset(13.2f * sx, 13.2f * sy)
                onDrawBehind {
                    drawRoundRect(color, o1, rectSize, cr, style = stroke)
                    drawRoundRect(color, o2, rectSize, cr, style = stroke)
                    drawRoundRect(color, o3, rectSize, cr, style = stroke)
                    drawRoundRect(color, o4, rectSize, cr, style = stroke)
                }
            },
    )
}

@Composable
fun IconReport(color: Color, size: Dp = 19.dp) {
    Spacer(
        modifier = Modifier
            .size(size)
            .drawWithCache {
                val sx = this.size.width / 24f
                val sy = this.size.height / 24f
                val sw = 2.0f * sx
                val s1 = Offset(6f * sx, 19f * sy)
                val e1 = Offset(6f * sx, 12f * sy)
                val s2 = Offset(12f * sx, 19f * sy)
                val e2 = Offset(12f * sx, 6f * sy)
                val s3 = Offset(18f * sx, 19f * sy)
                val e3 = Offset(18f * sx, 9.5f * sy)
                onDrawBehind {
                    drawLine(color, s1, e1, sw, StrokeCap.Round)
                    drawLine(color, s2, e2, sw, StrokeCap.Round)
                    drawLine(color, s3, e3, sw, StrokeCap.Round)
                }
            },
    )
}

@Composable
fun IconSettings(color: Color, size: Dp = 19.dp) {
    Spacer(
        modifier = Modifier
            .size(size)
            .drawWithCache {
                val sx = this.size.width / 24f
                val sy = this.size.height / 24f
                val sw = 1.9f * sx
                val s1 = Offset(4f * sx, 7f * sy)
                val e1 = Offset(20f * sx, 7f * sy)
                val s2 = Offset(4f * sx, 12f * sy)
                val e2 = Offset(20f * sx, 12f * sy)
                val s3 = Offset(4f * sx, 17f * sy)
                val e3 = Offset(20f * sx, 17f * sy)
                val kr = CornerRadius(1.0f * sx, 1.0f * sy)
                val ks = Size(3.4f * sx, 4.4f * sy)
                val k1 = Offset(13.0f * sx, 4.8f * sy)
                val k2 = Offset(7.0f * sx, 9.8f * sy)
                val k3 = Offset(14.5f * sx, 14.8f * sy)
                onDrawBehind {
                    drawLine(color, s1, e1, sw, StrokeCap.Round)
                    drawLine(color, s2, e2, sw, StrokeCap.Round)
                    drawLine(color, s3, e3, sw, StrokeCap.Round)
                    drawRoundRect(color, k1, ks, kr)
                    drawRoundRect(color, k2, ks, kr)
                    drawRoundRect(color, k3, ks, kr)
                }
            },
    )
}

@Composable
fun IconBack(color: Color, size: Dp = 20.dp) {
    Spacer(
        modifier = Modifier
            .size(size)
            .drawWithCache {
                val sx = this.size.width / 24f
                val sy = this.size.height / 24f
                val path = Path().apply {
                    moveTo(15f * sx, 5.5f * sy)
                    lineTo(8.5f * sx, 12f * sy)
                    lineTo(15f * sx, 18.5f * sy)
                }
                val stroke = Stroke(width = 2.1f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                onDrawBehind {
                    drawPath(path = path, color = color, style = stroke)
                }
            },
    )
}

@Composable
fun IconArrowRight(color: Color, size: Dp = 16.dp) {
    Spacer(
        modifier = Modifier
            .size(size)
            .drawWithCache {
                val sx = this.size.width / 24f
                val sy = this.size.height / 24f
                val sw = 2.0f * sx
                val shaftStart = Offset(5f * sx, 12f * sy)
                val shaftEnd = Offset(18f * sx, 12f * sy)
                val head = Path().apply {
                    moveTo(13f * sx, 7f * sy)
                    lineTo(18.5f * sx, 12f * sy)
                    lineTo(13f * sx, 17f * sy)
                }
                val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
                onDrawBehind {
                    drawLine(color, shaftStart, shaftEnd, sw, StrokeCap.Round)
                    drawPath(path = head, color = color, style = stroke)
                }
            },
    )
}

@Composable
fun IconChevronLeft(color: Color, size: Dp = 16.dp) {
    Spacer(
        modifier = Modifier
            .size(size)
            .drawWithCache {
                val sx = this.size.width / 24f
                val sy = this.size.height / 24f
                val path = Path().apply {
                    moveTo(14.5f * sx, 6.5f * sy)
                    lineTo(9.0f * sx, 12.0f * sy)
                    lineTo(14.5f * sx, 17.5f * sy)
                }
                val stroke = Stroke(width = 2.1f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                onDrawBehind {
                    drawPath(path, color, style = stroke)
                }
            },
    )
}

@Composable
fun IconChevronRight(color: Color, size: Dp = 16.dp) {
    Spacer(
        modifier = Modifier
            .size(size)
            .drawWithCache {
                val sx = this.size.width / 24f
                val sy = this.size.height / 24f
                val path = Path().apply {
                    moveTo(9.5f * sx, 6.5f * sy)
                    lineTo(15.0f * sx, 12.0f * sy)
                    lineTo(9.5f * sx, 17.5f * sy)
                }
                val stroke = Stroke(width = 2.1f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                onDrawBehind {
                    drawPath(path, color, style = stroke)
                }
            },
    )
}

@Composable
fun IconChevronV(
    color: Color,
    up: Boolean,
    size: Dp = 14.dp,
    rotationDegrees: Float? = null,
) {
    val deg = rotationDegrees ?: if (up) 180f else 0f
    Spacer(
        modifier = Modifier
            .size(size)
            .graphicsLayer { rotationZ = deg }
            .drawWithCache {
                val sx = this.size.width / 24f
                val sy = this.size.height / 24f
                // Centered around (12, 12) so 180 deg rotation produces exact upward geometry
                val path = Path().apply {
                    moveTo(7.0f * sx, 9.5f * sy)
                    lineTo(12.0f * sx, 14.5f * sy)
                    lineTo(17.0f * sx, 9.5f * sy)
                }
                val stroke = Stroke(width = 2.1f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                onDrawBehind {
                    drawPath(path, color, style = stroke)
                }
            },
    )
}

@Composable
fun IconClose(color: Color, size: Dp = 11.dp) {
    Spacer(
        modifier = Modifier
            .size(size)
            .drawWithCache {
                val sx = this.size.width / 12f
                val sy = this.size.height / 12f
                val sw = 1.8f * sx
                val s1 = Offset(2f * sx, 2f * sy)
                val e1 = Offset(10f * sx, 10f * sy)
                val s2 = Offset(10f * sx, 2f * sy)
                val e2 = Offset(2f * sx, 10f * sy)
                onDrawBehind {
                    drawLine(color, s1, e1, sw, StrokeCap.Round)
                    drawLine(color, s2, e2, sw, StrokeCap.Round)
                }
            },
    )
}
