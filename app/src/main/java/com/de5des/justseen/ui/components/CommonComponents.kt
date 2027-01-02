package com.de5des.justseen.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.de5des.justseen.model.UpdateInfo
import com.de5des.justseen.ui.image.buildPosterRequest
import com.de5des.justseen.ui.image.computePosterPixelSize
import com.de5des.justseen.ui.motion.JsMotion
import com.de5des.justseen.ui.motion.LocalReducedMotion
import com.de5des.justseen.ui.theme.JsColors
import com.de5des.justseen.ui.theme.JsRadii
import com.de5des.justseen.ui.theme.JsType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Lightweight critically-damped pointer-down micro-scale feedback unified on [JsMotion.springPress].
 * Reads animation value strictly inside graphicsLayer so host composables incur zero recomposition
 * during press/release and zero frame cost at rest. Automatically disabled under [LocalReducedMotion].
 */
@Composable
fun Modifier.jsPressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.97f,
): Modifier {
    if (LocalReducedMotion.current) return this
    val pressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = JsMotion.springPress(),
        label = "jsPressScale",
    )
    return this.graphicsLayer {
        val s = scaleState.value
        scaleX = s
        scaleY = s
    }
}

@Composable
fun JsText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Ellipsis,
) {
    BasicText(
        text = text,
        style = style,
        modifier = modifier,
        maxLines = maxLines,
        overflow = overflow,
    )
}

@Composable
fun InsetRule(
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 18.dp,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
            .height(1.dp)
            .background(JsColors.LineHair),
    )
}

@Composable
fun BackIconButton(
    onClick: () -> Unit,
    description: String = "返回",
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = Modifier
            .size(40.dp)
            .jsPressScale(interaction, pressedScale = 0.97f)
            .clip(JsRadii.CtrlShape)
            .background(if (pressed) JsColors.BgActive else Color.Transparent)
            .semantics { contentDescription = description }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        IconBack(color = JsColors.InkPrimary, size = 20.dp)
    }
}

@Composable
fun SolidPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fontSizeSp: Float = 14.5f,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 13.dp),
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = modifier
            .jsPressScale(interaction, pressedScale = 0.97f)
            .clip(JsRadii.CtrlShape)
            .background(if (pressed) JsColors.BgActive else JsColors.BgCta)
            .border(1.2.dp, JsColors.Accent, JsRadii.CtrlShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        JsText(
            text = text,
            style = TextStyle(
                fontSize = fontSizeSp.sp,
                fontWeight = FontWeight.Black,
                color = JsColors.InkPrimary,
            ),
            maxLines = 1,
        )
    }
}

@Composable
fun SolidConcreteButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    textColor: Color = JsColors.InkPrimary,
    fontSizeSp: Float = 14.0f,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = modifier
            .jsPressScale(interaction, pressedScale = 0.97f)
            .clip(JsRadii.CtrlShape)
            .background(if (pressed) JsColors.BgActive else JsColors.BgPanel)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        JsText(
            text = text,
            style = TextStyle(
                fontSize = fontSizeSp.sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
            ),
            maxLines = 1,
        )
    }
}

@Composable
fun PlainTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    textColor: Color = JsColors.InkSecondary,
    fontSizeSp: Float = 13.5f,
    contentPadding: PaddingValues = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = modifier
            .clip(JsRadii.CtrlShape)
            .graphicsLayer { alpha = if (pressed) 0.55f else 1f }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        JsText(
            text = text,
            style = TextStyle(
                fontSize = fontSizeSp.sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
            ),
            maxLines = 1,
        )
    }
}

@Composable
fun FilterChip(
    text: String,
    active: Boolean,
    onClick: () -> Unit,
    compact: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val bg = when {
        pressed -> JsColors.BgActive
        active -> JsColors.BgControlActive
        else -> JsColors.BgWell
    }
    Box(
        modifier = Modifier
            .jsPressScale(interaction, pressedScale = 0.97f)
            .clip(JsRadii.CtrlShape)
            .background(bg)
            .border(
                width = if (active) 1.1.dp else 1.dp,
                color = if (active) JsColors.Accent else JsColors.LineHair,
                shape = JsRadii.CtrlShape,
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(
                horizontal = if (compact) 12.dp else 13.dp,
                vertical = if (compact) 6.dp else 7.5.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        JsText(
            text = text,
            style = TextStyle(
                fontSize = if (compact) 12.5.sp else 13.sp,
                fontWeight = if (active) FontWeight.Black else FontWeight.SemiBold,
                color = if (active) JsColors.InkPrimary else JsColors.InkSecondary,
            ),
            maxLines = 1,
        )
    }
}

@Composable
fun ConcreteTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    mono: Boolean = false,
    secure: Boolean = false,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: (() -> Unit)? = null,
    horizontalPadding: Dp = 13.dp,
) {
    val textStyle = TextStyle(
        fontSize = 14.5.sp,
        fontWeight = if (mono) FontWeight.Bold else FontWeight.SemiBold,
        color = JsColors.InkPrimary,
        fontFeatureSettings = if (mono) "tnum" else null,
    )
    Box(
        modifier = modifier
            .clip(JsRadii.CtrlShape)
            .background(JsColors.BgWell)
            .border(1.dp, JsColors.LineStrong, JsRadii.CtrlShape)
            .padding(horizontal = horizontalPadding, vertical = 11.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (value.isEmpty()) {
            JsText(
                text = placeholder,
                style = textStyle.copy(color = JsColors.InkMuted),
                maxLines = 1,
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = textStyle,
            cursorBrush = SolidColor(JsColors.Accent),
            visualTransformation = if (secure) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                imeAction = imeAction,
            ),
            keyboardActions = KeyboardActions(
                onSearch = { onImeAction?.invoke() },
                onDone = { onImeAction?.invoke() },
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun DualConcreteToggle(
    leftLabel: String,
    rightLabel: String,
    rightActive: Boolean,
    onSelectLeft: () -> Unit,
    onSelectRight: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(JsRadii.CtrlShape)
            .background(JsColors.BgWell)
            .border(1.dp, JsColors.LineHair, JsRadii.CtrlShape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        DualToggleItem(
            label = leftLabel,
            active = !rightActive,
            onClick = onSelectLeft,
            modifier = Modifier.weight(1f),
        )
        DualToggleItem(
            label = rightLabel,
            active = rightActive,
            onClick = onSelectRight,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun DualToggleItem(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val bg = when {
        active && pressed -> JsColors.BgActive
        active -> JsColors.BgControlActive
        pressed -> JsColors.BgPanel
        else -> Color.Transparent
    }
    Box(
        modifier = modifier
            .fillMaxHeight()
            .jsPressScale(interaction, pressedScale = 0.97f)
            .clip(JsRadii.InnerShape)
            .background(bg)
            .then(
                if (active) Modifier.border(1.2.dp, JsColors.Accent, JsRadii.InnerShape)
                else Modifier,
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        JsText(
            text = label,
            style = TextStyle(
                fontSize = 13.5.sp,
                fontWeight = if (active) FontWeight.Black else FontWeight.SemiBold,
                color = if (active) JsColors.InkPrimary else JsColors.InkTertiary,
            ),
            maxLines = 1,
        )
    }
}

@Composable
fun MinimalSpinner(
    color: Color = JsColors.Accent,
    size: Dp = 18.dp,
    strokeWidth: Dp = 2.dp,
) {
    val transition = rememberInfiniteTransition(label = "spinner")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "angle",
    )
    Canvas(modifier = Modifier.size(size)) {
        drawArc(
            color = color.copy(alpha = 0.22f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round),
        )
        drawArc(
            color = color,
            startAngle = angle,
            sweepAngle = 110f,
            useCenter = false,
            style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round),
        )
    }
}

@Composable
fun PosterImage(
    uri: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
    targetWidthDp: Dp = Dp.Unspecified,
    targetHeightDp: Dp = Dp.Unspecified,
    cacheKey: String? = null,
    placeholderCacheKey: String? = null,
    fallbackUri: String? = null,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val pxSize = computePosterPixelSize(targetWidthDp, targetHeightDp, density)
    val pxW = pxSize?.first ?: 0
    val pxH = pxSize?.second ?: 0
    var useFallback by remember(uri, fallbackUri) { mutableStateOf(false) }
    val activeUri = if (useFallback && !fallbackUri.isNullOrEmpty()) fallbackUri else uri

    val request = remember(context, activeUri, fallbackUri, pxW, pxH, cacheKey, placeholderCacheKey) {
        buildPosterRequest(
            context = context,
            uri = activeUri,
            widthPx = pxW,
            heightPx = pxH,
            cacheKey = cacheKey,
            placeholderCacheKey = placeholderCacheKey,
            fallbackUri = fallbackUri,
        )
    }
    AsyncImage(
        model = request,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        alpha = alpha,
        onError = {
            if (!useFallback && !fallbackUri.isNullOrEmpty() && activeUri != fallbackUri) {
                useFallback = true
            }
        },
        modifier = modifier,
    )
}

@Composable
fun NoticeBar(
    message: String,
    leaving: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (message.isEmpty()) return
    val reducedMotion = LocalReducedMotion.current
    val density = LocalDensity.current
    val slideOffsetPx = with(density) { -12.dp.toPx() }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(leaving, reducedMotion) {
        val dur = when {
            reducedMotion -> JsMotion.DUR_REDUCED_FADE
            leaving -> JsMotion.DUR_FAST
            else -> 200
        }
        progress.animateTo(
            targetValue = if (leaving) 0f else 1f,
            animationSpec = tween(
                durationMillis = dur,
                easing = JsMotion.EaseOut,
            ),
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val p = progress.value
                alpha = p
                translationY = if (reducedMotion) 0f else (1f - p) * slideOffsetPx
            }
            .clip(JsRadii.CtrlShape)
            .background(JsColors.BgPanel)
            .padding(start = 14.dp, end = 8.dp, top = 9.dp, bottom = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        JsText(
            text = message,
            style = TextStyle(
                fontSize = 13.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = JsColors.InkPrimary,
            ),
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(JsRadii.InnerShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.Center,
        ) {
            IconClose(color = JsColors.InkSecondary, size = 11.dp)
        }
    }
}

@Composable
fun UpdateModal(
    info: UpdateInfo,
    onClose: () -> Unit,
    onDownload: () -> Unit,
    onIgnore: () -> Unit,
) {
    val reducedMotion = LocalReducedMotion.current
    val enter = remember { Animatable(0f) }
    LaunchedEffect(reducedMotion) {
        enter.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = if (reducedMotion) JsMotion.DUR_REDUCED_FADE else 200,
                easing = JsMotion.EaseOut,
            ),
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = enter.value }
            .background(Color.Black.copy(alpha = 0.84f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose,
            )
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .width(316.dp)
                .graphicsLayer {
                    val p = enter.value
                    val s = if (reducedMotion) 1f else 0.95f + 0.05f * p
                    scaleX = s
                    scaleY = s
                    alpha = p
                }
                .clip(JsRadii.CtrlShape)
                .background(JsColors.BgWell)
                .border(1.dp, JsColors.LineStrong, JsRadii.CtrlShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                JsText(
                    text = "发现新版本",
                    style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = JsColors.InkSecondary),
                )
                JsText(
                    text = info.versionName,
                    style = TextStyle(
                        fontSize = 18.5.sp,
                        fontWeight = FontWeight.Black,
                        color = JsColors.InkPrimary,
                        fontFeatureSettings = "tnum",
                    ),
                )
            }
            JsText(
                text = info.notes.trim().ifEmpty { "常规修复与体验优化" },
                style = TextStyle(
                    fontSize = 14.sp,
                    lineHeight = 22.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = JsColors.InkSecondary,
                ),
            )
            Column(
                modifier = Modifier.padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                SolidPrimaryButton(
                    text = "前往下载",
                    onClick = onDownload,
                    modifier = Modifier.fillMaxWidth(),
                )
                SolidConcreteButton(
                    text = "忽略此版本",
                    onClick = onIgnore,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
fun ConfirmDeleteModal(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val reducedMotion = LocalReducedMotion.current
    val enter = remember { Animatable(0f) }
    LaunchedEffect(reducedMotion) {
        enter.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = if (reducedMotion) JsMotion.DUR_REDUCED_FADE else 200,
                easing = JsMotion.EaseOut,
            ),
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = enter.value }
            .background(Color.Black.copy(alpha = 0.84f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .width(316.dp)
                .graphicsLayer {
                    val p = enter.value
                    val s = if (reducedMotion) 1f else 0.95f + 0.05f * p
                    scaleX = s
                    scaleY = s
                    alpha = p
                }
                .clip(JsRadii.CtrlShape)
                .background(JsColors.BgWell)
                .border(1.dp, JsColors.LineStrong, JsRadii.CtrlShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                JsText(text = "删除记录", style = JsType.H2)
                JsText(
                    text = "确定从本地片库中删除这部作品及其观影记录吗？",
                    style = TextStyle(
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Medium,
                        color = JsColors.InkSecondary,
                    ),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SolidConcreteButton(
                    text = "取消",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                SolidPrimaryButton(
                    text = "删除",
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/**
 * Pure scrollability & scroll ratio metrics for fast scrubber overlays.
 */
data class ScrubberMetrics(
    val scrollable: Boolean,
    val ratio: Float,
)

/**
 * Pure zero-allocation scroll metrics calculation for LazyColumn.
 */
fun computeListScrollMetrics(
    totalItems: Int,
    firstVisibleItemIndex: Int,
    firstVisibleItemScrollOffset: Int,
    visibleSizesSum: Int,
    visibleCount: Int,
    beforeContentPadding: Int,
    afterContentPadding: Int,
    viewportHeight: Int,
    thresholdPx: Float,
): ScrubberMetrics {
    if (totalItems <= 0 || visibleCount <= 0) return ScrubberMetrics(false, 0f)
    val avgItemH = (visibleSizesSum.toFloat() / visibleCount.toFloat()).coerceAtLeast(1f)
    val estTotalH = avgItemH * totalItems + beforeContentPadding + afterContentPadding
    val safeViewport = viewportHeight.toFloat().coerceAtLeast(1f)
    val maxScroll = (estTotalH - safeViewport).coerceAtLeast(0f)
    if (maxScroll <= thresholdPx) return ScrubberMetrics(false, 0f)
    val curScroll = firstVisibleItemIndex * avgItemH + firstVisibleItemScrollOffset
    return ScrubberMetrics(true, (curScroll / maxScroll).coerceIn(0f, 1f))
}

/**
 * Pure zero-allocation scroll metrics calculation for LazyVerticalGrid.
 */
fun computeGridScrollMetrics(
    totalItems: Int,
    columns: Int,
    firstVisibleItemIndex: Int,
    firstVisibleItemScrollOffset: Int,
    visibleHeightsSum: Int,
    visibleCount: Int,
    mainAxisItemSpacing: Int,
    beforeContentPadding: Int,
    afterContentPadding: Int,
    viewportHeight: Int,
    thresholdPx: Float,
): ScrubberMetrics {
    val safeCols = columns.coerceAtLeast(1)
    if (totalItems <= 0 || visibleCount <= 0) return ScrubberMetrics(false, 0f)
    val totalRows = (totalItems + safeCols - 1) / safeCols
    val avgRowH = (visibleHeightsSum.toFloat() / visibleCount.toFloat()).coerceAtLeast(1f) +
        mainAxisItemSpacing.toFloat()
    val estTotalH = avgRowH * totalRows + beforeContentPadding + afterContentPadding
    val safeViewport = viewportHeight.toFloat().coerceAtLeast(1f)
    val maxScroll = (estTotalH - safeViewport).coerceAtLeast(0f)
    if (maxScroll <= thresholdPx) return ScrubberMetrics(false, 0f)
    val firstRow = firstVisibleItemIndex / safeCols
    val curScroll = firstRow * avgRowH + firstVisibleItemScrollOffset
    return ScrubberMetrics(true, (curScroll / maxScroll).coerceIn(0f, 1f))
}

/**
 * Unified auto-hiding draggable right-edge fast scrubber for ScrollState (regular scrollable columns).
 */
@Composable
fun BoxScope.ColumnFastScrubber(
    scrollState: ScrollState,
    bottomInset: Dp,
    onHapticLight: () -> Unit = {},
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val thresholdPx = with(density) { 24.dp.toPx() }
    val scrollable by remember(scrollState, thresholdPx) {
        derivedStateOf { scrollState.maxValue > thresholdPx }
    }
    val isScrolling by remember(scrollState) {
        derivedStateOf { scrollState.isScrollInProgress }
    }
    val ratioProvider = remember(scrollState) {
        {
            val maxV = scrollState.maxValue
            if (maxV > 0) (scrollState.value.toFloat() / maxV.toFloat()).coerceIn(0f, 1f) else 0f
        }
    }
    FastScrubberOverlay(
        scrollable = scrollable,
        isScrolling = isScrolling,
        scrollRatioProvider = ratioProvider,
        bottomInset = bottomInset,
        tipLabel = { r -> "${(r * 100f + 0.5f).toInt()}%" },
        onHapticLight = onHapticLight,
        onScrubToRatio = { r ->
            val target = (r * scrollState.maxValue).roundToInt().coerceIn(0, scrollState.maxValue)
            scope.launch { scrollState.scrollTo(target) }
        },
    )
}

/**
 * Unified auto-hiding draggable right-edge fast scrubber for LazyListState (Timeline / Search).
 * Zero per-frame heap allocations and zero recomposition while scrolling.
 */
@Composable
fun BoxScope.LazyListFastScrubber(
    listState: LazyListState,
    totalItems: Int,
    bottomInset: Dp,
    tipLabelForRatio: (Float) -> String,
    onHapticLight: () -> Unit = {},
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val thresholdPx = with(density) { 24.dp.toPx() }

    val computeMetrics = remember(listState, totalItems, thresholdPx) {
        {
            val layout = listState.layoutInfo
            val visible = layout.visibleItemsInfo
            var sum = 0
            for (i in 0 until visible.size) {
                sum += visible[i].size
            }
            computeListScrollMetrics(
                totalItems = totalItems,
                firstVisibleItemIndex = listState.firstVisibleItemIndex,
                firstVisibleItemScrollOffset = listState.firstVisibleItemScrollOffset,
                visibleSizesSum = sum,
                visibleCount = visible.size,
                beforeContentPadding = layout.beforeContentPadding,
                afterContentPadding = layout.afterContentPadding,
                viewportHeight = layout.viewportEndOffset - layout.viewportStartOffset,
                thresholdPx = thresholdPx,
            )
        }
    }

    val scrollable by remember(computeMetrics) {
        derivedStateOf { computeMetrics().scrollable }
    }
    val isScrolling by remember(listState) {
        derivedStateOf { listState.isScrollInProgress }
    }
    val ratioProvider = remember(computeMetrics) {
        { computeMetrics().ratio }
    }

    FastScrubberOverlay(
        scrollable = scrollable,
        isScrolling = isScrolling,
        scrollRatioProvider = ratioProvider,
        bottomInset = bottomInset,
        tipLabel = tipLabelForRatio,
        onHapticLight = onHapticLight,
        onScrubToRatio = { r ->
            if (totalItems > 0) {
                val idx = (r * (totalItems - 1)).roundToInt().coerceIn(0, totalItems - 1)
                scope.launch { listState.scrollToItem(idx) }
            }
        },
    )
}

/**
 * Unified auto-hiding draggable right-edge fast scrubber for LazyGridState (3-column poster walls).
 * Zero per-frame heap allocations and zero recomposition while scrolling.
 */
@Composable
fun BoxScope.LazyGridFastScrubber(
    gridState: LazyGridState,
    totalItems: Int,
    columns: Int = 3,
    bottomInset: Dp,
    tipLabelForRatio: (Float) -> String,
    onHapticLight: () -> Unit = {},
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val thresholdPx = with(density) { 24.dp.toPx() }

    val computeMetrics = remember(gridState, totalItems, columns, thresholdPx) {
        {
            val layout = gridState.layoutInfo
            val visible = layout.visibleItemsInfo
            var sum = 0
            for (i in 0 until visible.size) {
                sum += visible[i].size.height
            }
            computeGridScrollMetrics(
                totalItems = totalItems,
                columns = columns,
                firstVisibleItemIndex = gridState.firstVisibleItemIndex,
                firstVisibleItemScrollOffset = gridState.firstVisibleItemScrollOffset,
                visibleHeightsSum = sum,
                visibleCount = visible.size,
                mainAxisItemSpacing = layout.mainAxisItemSpacing,
                beforeContentPadding = layout.beforeContentPadding,
                afterContentPadding = layout.afterContentPadding,
                viewportHeight = layout.viewportEndOffset - layout.viewportStartOffset,
                thresholdPx = thresholdPx,
            )
        }
    }

    val scrollable by remember(computeMetrics) {
        derivedStateOf { computeMetrics().scrollable }
    }
    val isScrolling by remember(gridState) {
        derivedStateOf { gridState.isScrollInProgress }
    }
    val ratioProvider = remember(computeMetrics) {
        { computeMetrics().ratio }
    }

    FastScrubberOverlay(
        scrollable = scrollable,
        isScrolling = isScrolling,
        scrollRatioProvider = ratioProvider,
        bottomInset = bottomInset,
        tipLabel = tipLabelForRatio,
        onHapticLight = onHapticLight,
        onScrubToRatio = { r ->
            if (totalItems > 0) {
                val safeCols = columns.coerceAtLeast(1)
                val totalRows = (totalItems + safeCols - 1) / safeCols
                val targetRow = (r * (totalRows - 1).coerceAtLeast(0)).roundToInt()
                val idx = (targetRow * safeCols).coerceIn(0, totalItems - 1)
                scope.launch { gridState.scrollToItem(idx) }
            }
        },
    )
}

@Composable
private fun BoxScope.FastScrubberOverlay(
    scrollable: Boolean,
    isScrolling: Boolean,
    scrollRatioProvider: () -> Float,
    bottomInset: Dp,
    tipLabel: (Float) -> String,
    onHapticLight: () -> Unit,
    onScrubToRatio: (Float) -> Unit,
) {
    if (!scrollable) return

    var dragging by remember { mutableStateOf(false) }
    var dragRatio by remember { mutableFloatStateOf(0f) }
    var recentlyScrolled by remember { mutableStateOf(false) }
    var trackHeightPx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isScrolling, dragging) {
        if (isScrolling || dragging) {
            recentlyScrolled = true
        } else if (recentlyScrolled) {
            delay(1100L)
            recentlyScrolled = false
        }
    }

    val reducedMotion = LocalReducedMotion.current
    val shown = dragging || recentlyScrolled
    val visState = animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = when {
            reducedMotion -> tween(durationMillis = JsMotion.DUR_REDUCED_FADE, easing = JsMotion.EaseOut)
            shown -> JsMotion.springSnappy()
            else -> tween(durationMillis = 320, easing = JsMotion.EaseOut)
        },
        label = "scrubberVis",
    )

    // Hidden at rest: do NOT mount pointer target so right edge touches are never blocked
    val shouldMount by remember {
        derivedStateOf { shown || visState.value >= 0.02f }
    }
    if (!shouldMount) return

    val density = LocalDensity.current
    val thumbH = 42.dp
    val thumbHPx = with(density) { thumbH.toPx() }
    val minTrackPx = with(density) { 120.dp.toPx() }
    val tipOffsetXPx = with(density) { 28.dp.toPx() }

    val currentRatioProvider by rememberUpdatedState(scrollRatioProvider)
    val currentOnScrub by rememberUpdatedState(onScrubToRatio)
    val currentOnHaptic by rememberUpdatedState(onHapticLight)

    Box(
        modifier = Modifier
            .matchParentSize()
            .padding(top = 10.dp, bottom = bottomInset + 10.dp)
            .onSizeChanged { size ->
                trackHeightPx = size.height.toFloat().coerceAtLeast(minTrackPx)
            },
    ) {
        if (dragging) {
            ScrubberTipBubble(
                dragRatioProvider = { dragRatio },
                visProvider = { visState.value },
                usablePxProvider = { (trackHeightPx - thumbHPx).coerceAtLeast(1f) },
                tipOffsetXPx = tipOffsetXPx,
                tipLabel = tipLabel,
                modifier = Modifier.align(Alignment.TopEnd),
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .width(24.dp)
                .fillMaxHeight()
                .graphicsLayer { alpha = visState.value }
                .pointerInput(thumbHPx) {
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            dragging = true
                            currentOnHaptic()
                            val usable = (trackHeightPx - thumbHPx).coerceAtLeast(1f)
                            val r = ((offset.y - thumbHPx / 2f) / usable).coerceIn(0f, 1f)
                            dragRatio = r
                            currentOnScrub(r)
                        },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            val usable = (trackHeightPx - thumbHPx).coerceAtLeast(1f)
                            val r = (dragRatio + dragAmount / usable).coerceIn(0f, 1f)
                            dragRatio = r
                            currentOnScrub(r)
                        },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false },
                    )
                },
        ) {
            if (dragging) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 3.5.dp)
                        .width(1.5.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(1.dp))
                        .background(JsColors.LineStrong),
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 2.dp)
                    .graphicsLayer {
                        val ratio = if (dragging) dragRatio else currentRatioProvider()
                        val usable = (trackHeightPx - thumbHPx).coerceAtLeast(1f)
                        translationY = ratio.coerceIn(0f, 1f) * usable
                    }
                    .width(if (dragging) 5.dp else 3.dp)
                    .height(thumbH)
                    .clip(RoundedCornerShape(2.5.dp))
                    .background(if (dragging) JsColors.Accent else JsColors.InkTertiary),
            )
        }
    }
}

@Composable
private fun ScrubberTipBubble(
    dragRatioProvider: () -> Float,
    visProvider: () -> Float,
    usablePxProvider: () -> Float,
    tipOffsetXPx: Float,
    tipLabel: (Float) -> String,
    modifier: Modifier = Modifier,
) {
    val label by remember(tipLabel) {
        derivedStateOf { tipLabel(dragRatioProvider()) }
    }
    if (label.isEmpty()) return

    Box(
        modifier = modifier
            .graphicsLayer {
                alpha = visProvider()
                translationX = -tipOffsetXPx
                translationY = dragRatioProvider().coerceIn(0f, 1f) * usablePxProvider()
            }
            .clip(JsRadii.CtrlShape)
            .background(JsColors.BgPanel)
            .border(1.dp, JsColors.LineStrong, JsRadii.CtrlShape)
            .padding(horizontal = 12.dp, vertical = 6.5.dp),
    ) {
        JsText(
            text = label,
            style = TextStyle(
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = JsColors.InkPrimary,
                fontFeatureSettings = "tnum",
            ),
            maxLines = 1,
        )
    }
}
