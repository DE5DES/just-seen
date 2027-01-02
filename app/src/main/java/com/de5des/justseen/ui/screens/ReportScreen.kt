package com.de5des.justseen.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.de5des.justseen.domain.nextDescInt
import com.de5des.justseen.domain.prevDescInt
import com.de5des.justseen.model.ReportSummary
import com.de5des.justseen.ui.AppUiState
import com.de5des.justseen.ui.JustSeenViewModel
import com.de5des.justseen.ui.components.BackIconButton
import com.de5des.justseen.ui.components.ColumnFastScrubber
import com.de5des.justseen.ui.components.IconChevronLeft
import com.de5des.justseen.ui.components.IconChevronRight
import com.de5des.justseen.ui.components.IconChevronV
import com.de5des.justseen.ui.components.JsText
import com.de5des.justseen.ui.components.NoticeBar
import com.de5des.justseen.ui.components.PosterImage
import com.de5des.justseen.ui.image.computeGridTileWidthDp
import com.de5des.justseen.ui.image.posterCacheKey
import com.de5des.justseen.ui.motion.JsMotion
import com.de5des.justseen.ui.motion.LocalReducedMotion
import com.de5des.justseen.ui.motion.motionPressScale
import com.de5des.justseen.ui.theme.JsColors
import com.de5des.justseen.ui.theme.JsRadii
import com.de5des.justseen.ui.theme.JsType

private fun scopeIndex(scope: String): Float = when (scope) {
    "month" -> 0f
    "year" -> 1f
    else -> 2f
}

private data class ReportBodySnapshot(
    val scope: String,
    val year: Int,
    val month: Int,
    val summary: ReportSummary,
)

@Composable
fun ReportScreen(
    state: AppUiState,
    vm: JustSeenViewModel,
) {
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val scrollPadBottom = bottomInset + 36.dp
    val reducedMotion = LocalReducedMotion.current
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val narrow = screenWidthDp < 365
    val posterTileWidthDp = remember(screenWidthDp) {
        computeGridTileWidthDp(
            screenWidthDp = screenWidthDp.toFloat(),
            horizontalPaddingDp = 20f,
            spacingDp = 6f,
            columns = 3,
        ).dp
    }
    val posterTileHeightDp = remember(posterTileWidthDp) { (posterTileWidthDp.value * 1.5f).dp }

    val slice by vm.reportSliceFlow.collectAsState()
    val ry = slice.activeYear
    val rm = slice.activeMonth
    val rep = slice.summary
    val availYears = slice.availYears
    val availYms = slice.availYms

    val panelEnter = if (reducedMotion) {
        fadeIn(tween(JsMotion.DUR_REDUCED_FADE, easing = JsMotion.EaseOut))
    } else {
        expandVertically(
            animationSpec = tween(JsMotion.DUR_STD, easing = JsMotion.EaseOut),
            expandFrom = Alignment.Top,
        ) + fadeIn(tween(JsMotion.DUR_FAST, easing = JsMotion.EaseOut))
    }
    val panelExit = if (reducedMotion) {
        fadeOut(tween(JsMotion.DUR_REDUCED_FADE, easing = JsMotion.EaseOut))
    } else {
        shrinkVertically(
            animationSpec = tween(180, easing = JsMotion.EaseOut),
            shrinkTowards = Alignment.Top,
        ) + fadeOut(tween(120, easing = JsMotion.EaseOut))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(JsColors.BgPure),
    ) {
        // Top Bar + Isolated Scope Rail + Animated Period Navigator
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(JsColors.BgPure)
                .padding(top = topInset),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BackIconButton(onClick = vm::goHome)
                    JsText(text = "观影报告", style = JsType.H2)
                }
                val expInteraction = remember { MutableInteractionSource() }
                val expPressed = expInteraction.collectIsPressedAsState().value
                Box(
                    modifier = Modifier
                        .motionPressScale(expInteraction, reducedMotion)
                        .clip(JsRadii.CtrlShape)
                        .graphicsLayer { alpha = if (expPressed) 0.60f else 1f }
                        .clickable(interactionSource = expInteraction, indication = null, onClick = vm::exportReportImage)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    JsText(
                        text = if (state.exportingReport) "导出中..." else "存长图",
                        style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = JsColors.InkPrimary),
                    )
                }
            }

            // Isolated 3-Segment Scope Rail (zero parent recompositions while spring animates)
            ReportScopeRail(
                scope = state.reportScope,
                reducedMotion = reducedMotion,
                onSelectScope = vm::setReportScope,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 20.dp,
                        end = 20.dp,
                        top = 4.dp,
                        bottom = if (state.reportScope == "all") 10.dp else 6.dp,
                    ),
            )

            // Compact Period Navigator + In-Place Year/Month Picker
            AnimatedVisibility(
                visible = state.reportScope != "all" && slice.ready && ry > 0,
                enter = panelEnter,
                exit = panelExit,
                label = "reportPeriodNavVisibility",
            ) {
                val hasPrev = if (state.reportScope == "year") {
                    prevDescInt(availYears, ry) > 0
                } else {
                    prevDescInt(availYms, ry * 100 + rm) > 0
                }
                val hasNext = if (state.reportScope == "year") {
                    nextDescInt(availYears, ry) > 0
                } else {
                    nextDescInt(availYms, ry * 100 + rm) > 0
                }
                val periodBtnLabel = if (state.reportScope == "year") "$ry 年" else "$ry 年 $rm 月"

                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PeriodStepButton(
                            enabled = hasPrev,
                            reducedMotion = reducedMotion,
                            onClick = { vm.stepReportPeriod(-1) },
                        ) {
                            IconChevronLeft(if (hasPrev) JsColors.InkPrimary else JsColors.InkMuted)
                        }

                        val toggleInteraction = remember { MutableInteractionSource() }
                        val togglePressed = toggleInteraction.collectIsPressedAsState().value
                        val chevronRotation = animateFloatAsState(
                            targetValue = if (state.reportPeriodOpen) 180f else 0f,
                            animationSpec = if (reducedMotion) snap() else JsMotion.springSnappy(),
                            label = "reportPeriodChevronRot",
                        )
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .motionPressScale(toggleInteraction, reducedMotion)
                                .clip(JsRadii.CtrlShape)
                                .background(if (state.reportPeriodOpen || togglePressed) JsColors.BgActive else JsColors.BgWell)
                                .clickable(interactionSource = toggleInteraction, indication = null, onClick = vm::toggleReportPeriodMenu),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            JsText(
                                text = periodBtnLabel,
                                style = TextStyle(
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = JsColors.InkPrimary,
                                    fontFeatureSettings = "tnum",
                                ),
                            )
                            Box(
                                modifier = Modifier.graphicsLayer {
                                    rotationZ = chevronRotation.value
                                },
                            ) {
                                IconChevronV(color = JsColors.InkTertiary, up = false)
                            }
                        }

                        PeriodStepButton(
                            enabled = hasNext,
                            reducedMotion = reducedMotion,
                            onClick = { vm.stepReportPeriod(1) },
                        ) {
                            IconChevronRight(if (hasNext) JsColors.InkPrimary else JsColors.InkMuted)
                        }
                    }

                    AnimatedVisibility(
                        visible = state.reportPeriodOpen,
                        enter = panelEnter,
                        exit = panelExit,
                        label = "reportPeriodGridVisibility",
                    ) {
                        val displayYears = availYears.ifEmpty { listOf(ry) }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 20.dp, bottom = 10.dp)
                                .clip(JsRadii.CtrlShape)
                                .background(JsColors.BgWell)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (state.reportScope == "year") {
                                val rows = (displayYears.size + 3) / 4
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    for (r in 0 until rows) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            for (c in 0 until 4) {
                                                val idx = r * 4 + c
                                                if (idx < displayYears.size) {
                                                    val yVal = displayYears[idx]
                                                    val active = yVal == ry
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(36.dp)
                                                            .clip(JsRadii.InnerShape)
                                                            .background(if (active) JsColors.BgControlActive else JsColors.BgPanel)
                                                            .then(
                                                                if (active) Modifier.border(1.2.dp, JsColors.Accent, JsRadii.InnerShape)
                                                                else Modifier,
                                                            )
                                                            .clickable(
                                                                interactionSource = remember { MutableInteractionSource() },
                                                                indication = null,
                                                            ) { vm.selectReportYear(yVal) },
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        JsText(
                                                            text = "$yVal",
                                                            style = TextStyle(
                                                                fontSize = 13.5.sp,
                                                                fontWeight = if (active) FontWeight.Black else FontWeight.SemiBold,
                                                                color = if (active) JsColors.InkPrimary else JsColors.InkSecondary,
                                                                fontFeatureSettings = "tnum",
                                                            ),
                                                        )
                                                    }
                                                } else {
                                                    Spacer(modifier = Modifier.weight(1f).height(36.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                val pickerY = if (state.reportPickerYear > 0) state.reportPickerYear else ry
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    displayYears.forEach { yVal ->
                                        val activeY = yVal == pickerY
                                        Box(
                                            modifier = Modifier
                                                .clip(JsRadii.InnerShape)
                                                .background(if (activeY) JsColors.BgControlActive else JsColors.BgPanel)
                                                .then(
                                                    if (activeY) Modifier.border(1.dp, JsColors.Accent, JsRadii.InnerShape)
                                                    else Modifier,
                                                )
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null,
                                                ) { vm.selectReportPickerYear(yVal) }
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            JsText(
                                                text = "${yVal}年",
                                                style = TextStyle(
                                                    fontSize = 13.sp,
                                                    fontWeight = if (activeY) FontWeight.Black else FontWeight.SemiBold,
                                                    color = if (activeY) JsColors.InkPrimary else JsColors.InkTertiary,
                                                    fontFeatureSettings = "tnum",
                                                ),
                                            )
                                        }
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    for (r in 0 until 3) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            for (c in 0 until 4) {
                                                val mNum = r * 4 + c + 1
                                                val hasData = (pickerY * 100 + mNum) in availYms
                                                val isSel = pickerY == ry && mNum == rm
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(36.dp)
                                                        .clip(JsRadii.InnerShape)
                                                        .background(
                                                            when {
                                                                isSel -> JsColors.BgControlActive
                                                                hasData -> JsColors.BgPanel
                                                                else -> JsColors.BgPure
                                                            },
                                                        )
                                                        .then(
                                                            if (isSel) Modifier.border(1.2.dp, JsColors.Accent, JsRadii.InnerShape)
                                                            else Modifier,
                                                        )
                                                        .then(
                                                            if (hasData || isSel) {
                                                                Modifier.clickable(
                                                                    interactionSource = remember { MutableInteractionSource() },
                                                                    indication = null,
                                                                ) { vm.selectReportMonth(pickerY, mNum) }
                                                            } else {
                                                                Modifier
                                                            },
                                                        ),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    JsText(
                                                        text = "${mNum}月",
                                                        style = TextStyle(
                                                            fontSize = 13.sp,
                                                            fontWeight = when {
                                                                isSel -> FontWeight.Black
                                                                hasData -> FontWeight.SemiBold
                                                                else -> FontWeight.Medium
                                                            },
                                                            color = when {
                                                                isSel -> JsColors.InkPrimary
                                                                hasData -> JsColors.InkSecondary
                                                                else -> JsColors.InkMuted
                                                            },
                                                            fontFeatureSettings = "tnum",
                                                        ),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (state.notice.isNotEmpty()) {
                NoticeBar(
                    message = state.notice,
                    leaving = state.noticeLeaving,
                    onDismiss = vm::dismissNotice,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 6.dp),
                )
            }
        }

        // Period Body Content with lightweight 180ms cross-fade when switching periods
        if (!slice.ready) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(JsColors.BgPure),
            )
            return@Column
        }

        val snapshot = ReportBodySnapshot(
            scope = slice.scope,
            year = ry,
            month = rm,
            summary = rep,
        )
        AnimatedContent(
            targetState = snapshot,
            contentKey = { Triple(it.scope, it.year, it.month) },
            transitionSpec = {
                val enterMs = if (reducedMotion) JsMotion.DUR_REDUCED_FADE else JsMotion.DUR_NAV_ENTER
                val exitMs = if (reducedMotion) JsMotion.DUR_REDUCED_FADE else JsMotion.DUR_NAV_EXIT
                (fadeIn(tween(enterMs, easing = JsMotion.EaseOut)) togetherWith
                    fadeOut(tween(exitMs, easing = JsMotion.EaseOut))) using null
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(JsColors.BgPure),
            label = "reportBodyPeriodContent",
        ) { target ->
            val targetRep = target.summary
            if (targetRep.totalCount == 0) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(36.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    JsText(text = "${targetRep.periodTitle}暂无记录", style = JsType.H2)
                    JsText(
                        text = "切换到「全部」或先录入几部看过的电影和剧集。",
                        style = JsType.Sub.copy(textAlign = TextAlign.Center),
                    )
                }
            } else {
                val scrollState = rememberScrollState()
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(JsColors.BgPure),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = scrollPadBottom),
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        // Period Heading
                        Column(
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            JsText(
                                text = targetRep.periodTitle,
                                style = TextStyle(
                                    fontSize = 25.sp,
                                    lineHeight = 31.sp,
                                    fontWeight = FontWeight.Black,
                                    color = JsColors.InkPrimary,
                                    letterSpacing = (-0.5).sp,
                                ),
                            )
                            JsText(
                                text = "电影 ${targetRep.movieCount} · 剧集 ${targetRep.tvCount} · 共 ${targetRep.totalWatches} 次记录",
                                style = JsType.Sub,
                            )
                        }

                        // Frameless Bold Dual KPI Pair
                        val kpiLineH = if (narrow) 34.sp else 40.sp
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(20.dp),
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    JsText(text = "总计观看", style = JsType.Micro, maxLines = 1)
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.Bottom,
                                    ) {
                                        JsText(
                                            text = "${targetRep.totalCount}",
                                            style = TextStyle(
                                                fontSize = if (narrow) 30.sp else 35.sp,
                                                lineHeight = kpiLineH,
                                                fontWeight = FontWeight.Black,
                                                color = JsColors.InkPrimary,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            maxLines = 1,
                                        )
                                        JsText(
                                            text = "部",
                                            style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = JsColors.InkSecondary),
                                            modifier = Modifier.padding(bottom = 3.dp),
                                        )
                                    }
                                    JsText(text = "累计 ${targetRep.totalWatches} 次", style = JsType.Micro, maxLines = 1)
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    JsText(text = "累计时长", style = JsType.Micro, maxLines = 1)
                                    JsText(
                                        text = targetRep.durationMain,
                                        style = TextStyle(
                                            fontSize = if (narrow) 21.sp else 25.sp,
                                            lineHeight = kpiLineH,
                                            fontWeight = FontWeight.Black,
                                            color = JsColors.InkPrimary,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        maxLines = 1,
                                    )
                                    JsText(text = targetRep.durationSub, style = JsType.Micro, maxLines = 1)
                                }
                            }
                            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(JsColors.LineHair))
                        }

                        // Top Genres with GPU scaleX spring bars (zero relayout)
                        if (targetRep.topGenres.isNotEmpty()) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                JsText(text = "类型分布", style = JsType.Label)
                                val maxG = targetRep.topGenres[0].count.coerceAtLeast(1)
                                targetRep.topGenres.take(6).forEachIndexed { i, b ->
                                    val frac = (b.count.toFloat() / maxG.toFloat()).coerceIn(0.02f, 1f)
                                    val barColor = when (i) {
                                        0 -> JsColors.InkPrimary
                                        1 -> JsColors.InkSecondary
                                        2 -> JsColors.InkTertiary
                                        else -> JsColors.InkMuted
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Bottom,
                                        ) {
                                            JsText(
                                                text = b.label,
                                                style = TextStyle(
                                                    fontSize = 13.5.sp,
                                                    fontWeight = if (i == 0) FontWeight.Black else FontWeight.SemiBold,
                                                    color = if (i < 2) JsColors.InkPrimary else JsColors.InkSecondary,
                                                ),
                                                maxLines = 1,
                                                modifier = Modifier.weight(1f),
                                            )
                                            JsText(
                                                text = "${b.count}",
                                                style = TextStyle(
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (i == 0) JsColors.InkPrimary else JsColors.InkTertiary,
                                                    fontFeatureSettings = "tnum",
                                                ),
                                            )
                                        }
                                        AnimatedGenreBar(
                                            fraction = frac,
                                            color = barColor,
                                            reducedMotion = reducedMotion,
                                        )
                                    }
                                }
                            }
                        }

                        // Frameless 2-Column List: Directors & Decades
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(JsColors.LineHair))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 18.dp),
                                horizontalArrangement = Arrangement.spacedBy(22.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    JsText(text = "高频导演", style = JsType.Label)
                                    if (targetRep.topDirectors.isEmpty()) {
                                        JsText(text = "暂无数据", style = JsType.Sub)
                                    } else {
                                        targetRep.topDirectors.take(5).forEachIndexed { i, d ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.Bottom,
                                            ) {
                                                JsText(
                                                    text = d.label,
                                                    style = TextStyle(
                                                        fontSize = 13.5.sp,
                                                        fontWeight = if (i == 0) FontWeight.Bold else FontWeight.SemiBold,
                                                        color = if (i == 0) JsColors.InkPrimary else JsColors.InkSecondary,
                                                    ),
                                                    maxLines = 1,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                JsText(
                                                    text = "${d.count}",
                                                    style = TextStyle(
                                                        fontSize = 12.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (i == 0) JsColors.InkPrimary else JsColors.InkTertiary,
                                                        fontFeatureSettings = "tnum",
                                                    ),
                                                )
                                            }
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    JsText(text = "年代分布", style = JsType.Label)
                                    if (targetRep.topDecades.isEmpty()) {
                                        JsText(text = "暂无数据", style = JsType.Sub)
                                    } else {
                                        targetRep.topDecades.take(5).forEachIndexed { i, e ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.Bottom,
                                            ) {
                                                JsText(
                                                    text = e.label,
                                                    style = TextStyle(
                                                        fontSize = 13.sp,
                                                        fontWeight = if (i == 0) FontWeight.Bold else FontWeight.SemiBold,
                                                        color = if (i == 0) JsColors.InkPrimary else JsColors.InkSecondary,
                                                        fontFeatureSettings = "tnum",
                                                    ),
                                                    maxLines = 1,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                JsText(
                                                    text = "${e.count}",
                                                    style = TextStyle(
                                                        fontSize = 12.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (i == 0) JsColors.InkPrimary else JsColors.InkTertiary,
                                                        fontFeatureSettings = "tnum",
                                                    ),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Featured Poster Wall
                        if (targetRep.posters.isNotEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(JsColors.LineHair))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        JsText(text = "精选海报墙", style = JsType.Label)
                                        if (targetRep.customPosters) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(JsRadii.InnerShape)
                                                    .background(JsColors.Accent)
                                                    .padding(horizontal = 6.dp, vertical = 1.5.dp),
                                            ) {
                                                JsText(
                                                    text = "自选",
                                                    style = TextStyle(fontSize = 10.5.sp, fontWeight = FontWeight.Black, color = JsColors.OnAccent),
                                                )
                                            }
                                        }
                                    }
                                    val pickInteraction = remember { MutableInteractionSource() }
                                    val pickPressed = pickInteraction.collectIsPressedAsState().value
                                    Box(
                                        modifier = Modifier
                                            .motionPressScale(pickInteraction, reducedMotion)
                                            .graphicsLayer { alpha = if (pickPressed) 0.55f else 1f }
                                            .clickable(interactionSource = pickInteraction, indication = null, onClick = vm::openReportPicker)
                                            .padding(4.dp),
                                    ) {
                                        JsText(
                                            text = if (targetRep.customPosters) "更换 →" else "自选 →",
                                            style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = JsColors.InkSecondary),
                                        )
                                    }
                                }

                                val rows = (targetRep.posters.size + 2) / 3
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    for (r in 0 until rows) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            for (c in 0 until 3) {
                                                val idx = r * 3 + c
                                                if (idx < targetRep.posters.size) {
                                                    val p = targetRep.posters[idx]
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .aspectRatio(2f / 3f)
                                                            .clip(JsRadii.PosterShape)
                                                            .background(JsColors.BgWell),
                                                    ) {
                                                        PosterImage(
                                                            uri = p.displayUri,
                                                            contentDescription = p.title,
                                                            targetWidthDp = posterTileWidthDp,
                                                            targetHeightDp = posterTileHeightDp,
                                                            cacheKey = posterCacheKey(p.key, "report"),
                                                            placeholderCacheKey = posterCacheKey(p.key, "grid"),
                                                            modifier = Modifier.fillMaxSize(),
                                                        )
                                                    }
                                                } else {
                                                    Spacer(modifier = Modifier.weight(1f).aspectRatio(2f / 3f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ColumnFastScrubber(
                        scrollState = scrollState,
                        bottomInset = bottomInset,
                        onHapticLight = vm::hapticLight,
                    )
                }
            }
        }
    }
}

/**
 * Isolated 3-segment scope rail whose spring indicator reads its animated state strictly inside
 * [graphicsLayer], guaranteeing 0 recompositions across the entire parent ReportScreen during animation.
 */
@Composable
private fun ReportScopeRail(
    scope: String,
    reducedMotion: Boolean,
    onSelectScope: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val railPosState = animateFloatAsState(
        targetValue = scopeIndex(scope),
        animationSpec = if (reducedMotion) snap() else JsMotion.springFluid(),
        label = "scopeRailPos",
    )
    var innerWidthPx by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .height(38.dp)
            .clip(JsRadii.CtrlShape)
            .background(JsColors.BgWell)
            .border(1.dp, JsColors.LineHair, JsRadii.CtrlShape)
            .padding(3.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { innerWidthPx = it.width.toFloat() },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(1f / 3f)
                    .fillMaxHeight()
                    .graphicsLayer {
                        translationX = (innerWidthPx / 3f) * railPosState.value
                    }
                    .clip(JsRadii.InnerShape)
                    .background(JsColors.BgControlActive)
                    .border(1.2.dp, JsColors.Accent, JsRadii.InnerShape),
            )
            Row(modifier = Modifier.fillMaxSize()) {
                ScopeRailTab("月度", scope == "month", { onSelectScope("month") }, Modifier.weight(1f))
                ScopeRailTab("年度", scope == "year", { onSelectScope("year") }, Modifier.weight(1f))
                ScopeRailTab("全部", scope == "all", { onSelectScope("all") }, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AnimatedGenreBar(
    fraction: Float,
    color: Color,
    reducedMotion: Boolean,
) {
    val target = fraction.coerceIn(0.02f, 1f)
    var revealed by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(Unit) {
        revealed = true
    }
    val animFracState = animateFloatAsState(
        targetValue = if (revealed) target else 0.02f,
        animationSpec = if (reducedMotion) snap() else JsMotion.springBar(),
        label = "genreBarScaleX",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(JsColors.BgPanel),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = animFracState.value
                    transformOrigin = TransformOrigin(0f, 0.5f)
                }
                .clip(RoundedCornerShape(2.dp))
                .background(color),
        )
    }
}

@Composable
private fun ScopeRailTab(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        JsText(
            text = label,
            style = TextStyle(
                fontSize = 13.5.sp,
                fontWeight = if (active) FontWeight.Black else FontWeight.SemiBold,
                color = if (active) JsColors.InkPrimary else JsColors.InkTertiary,
            ),
        )
    }
}

@Composable
private fun PeriodStepButton(
    enabled: Boolean,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed = interaction.collectIsPressedAsState().value
    Box(
        modifier = Modifier
            .width(36.dp)
            .height(34.dp)
            .then(
                if (enabled) Modifier.motionPressScale(interaction, reducedMotion)
                else Modifier,
            )
            .clip(JsRadii.CtrlShape)
            .background(if (enabled && pressed) JsColors.BgActive else JsColors.BgWell)
            .alpha(if (enabled) 1f else 0.35f)
            .then(
                if (enabled) {
                    Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
