package com.de5des.justseen.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.de5des.justseen.domain.collectReportYearMonths
import com.de5des.justseen.domain.collectReportYears
import com.de5des.justseen.domain.computeReportForPeriod
import com.de5des.justseen.domain.currentReportPicksFor
import com.de5des.justseen.domain.nextDescInt
import com.de5des.justseen.domain.prevDescInt
import com.de5des.justseen.model.ClockDate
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
import com.de5des.justseen.ui.theme.JsColors
import com.de5des.justseen.ui.theme.JsRadii
import com.de5des.justseen.ui.theme.JsType
import kotlin.math.roundToInt

private fun scopeIndex(scope: String): Float = when (scope) {
    "month" -> 0f
    "year" -> 1f
    else -> 2f
}

@Composable
fun ReportScreen(
    state: AppUiState,
    vm: JustSeenViewModel,
) {
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val scrollPadBottom = bottomInset + 36.dp

    val clk = remember { ClockDate.today() }
    val (ry, rm) = remember(state.movies, state.reportScope, state.reportYear, state.reportMonth) {
        vm.activeReportYm(state, clk)
    }
    val customPicks = remember(state.config, state.reportScope, ry, rm) {
        currentReportPicksFor(state.config, state.reportScope, ry, rm, clk)
    }
    val rep = remember(state.movies, state.reportScope, ry, rm, customPicks) {
        computeReportForPeriod(state.movies, state.reportScope, ry, rm, clk, customPicks)
    }
    val availYears = remember(state.movies) { collectReportYears(state.movies) }
    val availYms = remember(state.movies, state.reportScope) {
        if (state.reportScope == "month") collectReportYearMonths(state.movies) else emptyList()
    }

    val scrollState = rememberScrollState()
    LaunchedEffect(state.reportScope, ry, rm) {
        scrollState.scrollTo(0)
    }

    val railPos by animateFloatAsState(
        targetValue = scopeIndex(state.reportScope),
        animationSpec = spring(stiffness = 460f, dampingRatio = 0.84f),
        label = "scopeRailPos",
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(JsColors.BgPure),
    ) {
        val narrow = maxWidth < 365.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar + Scope Rail + Optional Period Navigator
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

                // Spring-Driven Micro-Rounded 3-Segment Scope Rail
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 20.dp,
                            end = 20.dp,
                            top = 4.dp,
                            bottom = if (state.reportScope == "all") 10.dp else 6.dp,
                        ),
                ) {
                    val density = LocalDensity.current
                    val innerW = (maxWidth - 6.dp).coerceAtLeast(180.dp)
                    val segW = innerW / 3f
                    val thumbOffsetPx = with(density) { (segW * railPos).toPx().roundToInt() }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .clip(JsRadii.CtrlShape)
                            .background(JsColors.BgWell)
                            .border(1.dp, JsColors.LineHair, JsRadii.CtrlShape)
                            .padding(3.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(thumbOffsetPx, 0) }
                                .width(segW)
                                .fillMaxHeight()
                                .clip(JsRadii.InnerShape)
                                .background(JsColors.BgControlActive)
                                .border(1.2.dp, JsColors.Accent, JsRadii.InnerShape),
                        )
                        Row(modifier = Modifier.fillMaxSize()) {
                            ScopeRailTab("月度", state.reportScope == "month", { vm.setReportScope("month") }, Modifier.weight(1f))
                            ScopeRailTab("年度", state.reportScope == "year", { vm.setReportScope("year") }, Modifier.weight(1f))
                            ScopeRailTab("全部", state.reportScope == "all", { vm.setReportScope("all") }, Modifier.weight(1f))
                        }
                    }
                }

                // Compact Period Navigator + In-Place Year/Month Picker
                if (state.reportScope != "all") {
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

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PeriodStepButton(
                            enabled = hasPrev,
                            onClick = { vm.stepReportPeriod(-1) },
                        ) {
                            IconChevronLeft(if (hasPrev) JsColors.InkPrimary else JsColors.InkMuted)
                        }

                        val toggleInteraction = remember { MutableInteractionSource() }
                        val togglePressed = toggleInteraction.collectIsPressedAsState().value
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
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
                            IconChevronV(color = JsColors.InkTertiary, up = state.reportPeriodOpen)
                        }

                        PeriodStepButton(
                            enabled = hasNext,
                            onClick = { vm.stepReportPeriod(1) },
                        ) {
                            IconChevronRight(if (hasNext) JsColors.InkPrimary else JsColors.InkMuted)
                        }
                    }

                    if (state.reportPeriodOpen) {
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

                if (state.notice.isNotEmpty()) {
                    NoticeBar(
                        message = state.notice,
                        leaving = state.noticeLeaving,
                        onDismiss = vm::dismissNotice,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 6.dp),
                    )
                }
            }

            if (rep.totalCount == 0) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(36.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    JsText(text = "${rep.periodTitle}暂无记录", style = JsType.H2)
                    JsText(
                        text = "切换到「全部」或先录入几部看过的电影和剧集。",
                        style = JsType.Sub.copy(textAlign = TextAlign.Center),
                    )
                }
                return@Column
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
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
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        JsText(
                            text = rep.periodTitle,
                            style = TextStyle(
                                fontSize = 25.sp,
                                lineHeight = 31.sp,
                                fontWeight = FontWeight.Black,
                                color = JsColors.InkPrimary,
                                letterSpacing = (-0.5).sp,
                            ),
                        )
                        JsText(
                            text = "电影 ${rep.movieCount} · 剧集 ${rep.tvCount} · 共 ${rep.totalWatches} 次记录",
                            style = JsType.Sub,
                        )
                    }

                    // Frameless Bold Dual KPI Pair
                    val kpiLineH = if (narrow) 34.sp else 40.sp
                    Column(modifier = Modifier.fillMaxWidth()) {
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
                                        text = "${rep.totalCount}",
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
                                JsText(text = "累计 ${rep.totalWatches} 次", style = JsType.Micro, maxLines = 1)
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                JsText(text = "累计时长", style = JsType.Micro, maxLines = 1)
                                JsText(
                                    text = rep.durationMain,
                                    style = TextStyle(
                                        fontSize = if (narrow) 21.sp else 25.sp,
                                        lineHeight = kpiLineH,
                                        fontWeight = FontWeight.Black,
                                        color = JsColors.InkPrimary,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    maxLines = 1,
                                )
                                JsText(text = rep.durationSub, style = JsType.Micro, maxLines = 1)
                            }
                        }
                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(JsColors.LineHair))
                    }

                    // Top Genres
                    if (rep.topGenres.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            JsText(text = "类型分布", style = JsType.Label)
                            val maxG = rep.topGenres[0].count.coerceAtLeast(1)
                            rep.topGenres.take(6).forEachIndexed { i, b ->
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
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(JsColors.BgPanel),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(frac)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(barColor),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Frameless 2-Column List: Directors & Decades
                    Column(modifier = Modifier.fillMaxWidth()) {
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
                                if (rep.topDirectors.isEmpty()) {
                                    JsText(text = "暂无数据", style = JsType.Sub)
                                } else {
                                    rep.topDirectors.take(5).forEachIndexed { i, d ->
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
                                if (rep.topDecades.isEmpty()) {
                                    JsText(text = "暂无数据", style = JsType.Sub)
                                } else {
                                    rep.topDecades.take(5).forEachIndexed { i, e ->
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
                    if (rep.posters.isNotEmpty()) {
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
                                    if (rep.customPosters) {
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
                                        .graphicsLayer { alpha = if (pickPressed) 0.55f else 1f }
                                        .clickable(interactionSource = pickInteraction, indication = null, onClick = vm::openReportPicker)
                                        .padding(4.dp),
                                ) {
                                    JsText(
                                        text = if (rep.customPosters) "更换 →" else "自选 →",
                                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = JsColors.InkSecondary),
                                    )
                                }
                            }

                            val rows = (rep.posters.size + 2) / 3
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (r in 0 until rows) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        for (c in 0 until 3) {
                                            val idx = r * 3 + c
                                            if (idx < rep.posters.size) {
                                                val p = rep.posters[idx]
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
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed = interaction.collectIsPressedAsState().value
    Box(
        modifier = Modifier
            .width(36.dp)
            .height(34.dp)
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
