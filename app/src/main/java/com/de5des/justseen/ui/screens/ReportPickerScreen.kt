package com.de5des.justseen.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.de5des.justseen.domain.WatchDateComparator
import com.de5des.justseen.domain.currentReportPicksFor
import com.de5des.justseen.domain.entryKey
import com.de5des.justseen.domain.inReportPeriod
import com.de5des.justseen.domain.movieMatchesQuery
import com.de5des.justseen.domain.posterDisplayUri
import com.de5des.justseen.model.ClockDate
import com.de5des.justseen.ui.AppUiState
import com.de5des.justseen.ui.JustSeenViewModel
import com.de5des.justseen.ui.components.BackIconButton
import com.de5des.justseen.ui.components.ConcreteTextField
import com.de5des.justseen.ui.components.JsText
import com.de5des.justseen.ui.components.LazyGridFastScrubber
import com.de5des.justseen.ui.components.NoticeBar
import com.de5des.justseen.ui.components.PlainTextButton
import com.de5des.justseen.ui.components.PosterImage
import com.de5des.justseen.ui.components.SolidConcreteButton
import com.de5des.justseen.ui.theme.JsColors
import com.de5des.justseen.ui.theme.JsRadii
import com.de5des.justseen.ui.theme.JsType
import kotlin.math.roundToInt

@Composable
fun ReportPickerScreen(
    state: AppUiState,
    vm: JustSeenViewModel,
) {
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val listBottomPad = bottomInset + 24.dp

    val clk = remember { ClockDate.today() }
    val (ry, rm) = remember(state.movies, state.reportScope, state.reportYear, state.reportMonth) {
        vm.activeReportYm(state, clk)
    }
    val picks = remember(state.config, state.reportScope, ry, rm) {
        currentReportPicksFor(state.config, state.reportScope, ry, rm, clk)
    }
    val candidates = remember(state.movies, state.reportScope, ry, rm, state.pickerQuery) {
        val q = state.pickerQuery.trim()
        state.movies.filter { m ->
            inReportPeriod(m, state.reportScope, ry, rm) &&
                posterDisplayUri(m).isNotEmpty() &&
                (q.isEmpty() || movieMatchesQuery(m, q))
        }.sortedWith(WatchDateComparator)
    }
    val movieByKey = remember(state.movies) {
        state.movies.associateBy { entryKey(it.mediaType, it.tmdbId) }
    }

    val gridState = rememberLazyGridState()
    LaunchedEffect(state.pickerQuery) {
        gridState.scrollToItem(0)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(JsColors.BgPure),
    ) {
        val narrow = maxWidth < 365.dp

        Column(modifier = Modifier.fillMaxSize()) {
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
                        BackIconButton(onClick = vm::closeReportPicker)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            JsText(text = "自选海报", style = JsType.H2)
                            JsText(
                                text = "${picks.size}/6",
                                style = TextStyle(
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = JsColors.BloodRed,
                                    fontFeatureSettings = "tnum",
                                ),
                            )
                        }
                    }

                    val doneInteraction = remember { MutableInteractionSource() }
                    val donePressed = doneInteraction.collectIsPressedAsState().value
                    Box(
                        modifier = Modifier
                            .clip(JsRadii.CtrlShape)
                            .graphicsLayer { alpha = if (donePressed) 0.60f else 1f }
                            .clickable(interactionSource = doneInteraction, indication = null, onClick = vm::closeReportPicker)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        JsText(
                            text = "完成",
                            style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = JsColors.InkPrimary),
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (narrow) 6.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ConcreteTextField(
                        value = state.pickerQuery,
                        onValueChange = vm::editPickerQuery,
                        placeholder = "筛选片名、导演或年份",
                        imeAction = ImeAction.Search,
                        horizontalPadding = if (narrow) 11.dp else 13.dp,
                        modifier = Modifier.weight(1f),
                    )
                    if (state.pickerQuery.isNotEmpty()) {
                        PlainTextButton(text = "清空", onClick = vm::clearPickerQuery)
                    }
                    if (picks.isNotEmpty()) {
                        SolidConcreteButton(
                            text = "恢复默认",
                            onClick = vm::resetReportPosterPicks,
                            textColor = JsColors.BloodRedInk,
                            fontSizeSp = 12.5f,
                            contentPadding = PaddingValues(
                                horizontal = if (narrow) 10.dp else 12.dp,
                                vertical = 11.dp,
                            ),
                        )
                    }
                }

                // Selected Order Preview Strip
                if (picks.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, bottom = 8.dp)
                            .clip(JsRadii.CtrlShape)
                            .background(JsColors.BgWell)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        JsText(text = "已选", style = JsType.Label)
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            picks.forEachIndexed { idx, key ->
                                val m = movieByKey[key] ?: return@forEachIndexed
                                val uri = posterDisplayUri(m)
                                Box(
                                    modifier = Modifier
                                        .width(34.dp)
                                        .height(51.dp)
                                        .clip(JsRadii.InnerShape)
                                        .background(JsColors.BgPanel)
                                        .border(1.5.dp, JsColors.BloodRed, JsRadii.InnerShape)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                        ) { vm.toggleReportPosterPick(key) },
                                ) {
                                    if (uri.isNotEmpty()) {
                                        PosterImage(uri = uri, contentDescription = m.title, modifier = Modifier.fillMaxSize())
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(16.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(JsColors.BloodRed),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        JsText(
                                            text = "${idx + 1}",
                                            style = TextStyle(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = JsColors.InkPrimary,
                                                fontFeatureSettings = "tnum",
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)) {
                        JsText(text = "按点击顺序展示，最多 6 张；不选则自动精选", style = JsType.Micro)
                    }
                }

                if (state.notice.isNotEmpty()) {
                    NoticeBar(
                        message = state.notice,
                        leaving = state.noticeLeaving,
                        onDismiss = vm::dismissNotice,
                        modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 6.dp),
                    )
                }
            }

            if (candidates.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    JsText(text = "无匹配海报", style = JsType.H2)
                    if (state.pickerQuery.isNotEmpty()) {
                        SolidConcreteButton(text = "清空筛选", onClick = vm::clearPickerQuery)
                    }
                }
                return@Column
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(JsColors.BgPure),
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    state = gridState,
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = 6.dp,
                        bottom = listBottomPad,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(
                        items = candidates,
                        key = { entryKey(it.mediaType, it.tmdbId) },
                    ) { m ->
                        val key = entryKey(m.mediaType, m.tmdbId)
                        val uri = remember(m.localPosterUri, m.posterPath) { posterDisplayUri(m) }
                        val order = picks.indexOf(key) + 1
                        val selected = order > 0
                        val interaction = remember { MutableInteractionSource() }
                        val pressed = interaction.collectIsPressedAsState().value

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(2f / 3f)
                                .clip(JsRadii.PosterShape)
                                .background(JsColors.BgWell)
                                .then(
                                    if (selected) Modifier.border(2.dp, JsColors.BloodRed, JsRadii.PosterShape)
                                    else Modifier,
                                )
                                .graphicsLayer { alpha = if (pressed) 0.78f else 1f }
                                .clickable(interactionSource = interaction, indication = null) {
                                    vm.toggleReportPosterPick(key)
                                },
                        ) {
                            if (uri.isNotEmpty()) {
                                PosterImage(
                                    uri = uri,
                                    contentDescription = m.title,
                                    alpha = if (selected) 1f else 0.76f,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(22.dp)
                                        .clip(JsRadii.InnerShape)
                                        .background(JsColors.BloodRed),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    JsText(
                                        text = "$order",
                                        style = TextStyle(
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = JsColors.InkPrimary,
                                            fontFeatureSettings = "tnum",
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }

                LazyGridFastScrubber(
                    gridState = gridState,
                    totalItems = candidates.size,
                    columns = 3,
                    bottomInset = bottomInset,
                    tipLabelForRatio = { r ->
                        val idx = (r.coerceIn(0f, 1f) * (candidates.size - 1)).roundToInt().coerceIn(0, candidates.lastIndex)
                        val m = candidates[idx]
                        if (m.dateUnknown || m.watchedDate.length < 7) "未知日期" else m.watchedDate.substring(0, 7)
                    },
                    onHapticLight = vm::hapticLight,
                )
            }
        }
    }
}
