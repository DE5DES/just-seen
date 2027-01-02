package com.de5des.justseen.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.de5des.justseen.domain.collectAllGenres
import com.de5des.justseen.domain.entryKey
import com.de5des.justseen.domain.joinTags
import com.de5des.justseen.domain.mediaLabel
import com.de5des.justseen.domain.posterDisplayUri
import com.de5des.justseen.domain.visibleMovies
import com.de5des.justseen.model.MovieEntry
import com.de5des.justseen.ui.AppUiState
import com.de5des.justseen.ui.JustSeenViewModel
import com.de5des.justseen.ui.components.FilterChip
import com.de5des.justseen.ui.components.IconGrid
import com.de5des.justseen.ui.components.IconReport
import com.de5des.justseen.ui.components.IconSearch
import com.de5des.justseen.ui.components.IconSettings
import com.de5des.justseen.ui.components.IconTimeline
import com.de5des.justseen.ui.components.JsText
import com.de5des.justseen.ui.components.LazyGridFastScrubber
import com.de5des.justseen.ui.components.LazyListFastScrubber
import com.de5des.justseen.ui.components.NoticeBar
import com.de5des.justseen.ui.components.PosterImage
import com.de5des.justseen.ui.components.SolidConcreteButton
import com.de5des.justseen.ui.components.SolidPrimaryButton
import com.de5des.justseen.ui.theme.JsColors
import com.de5des.justseen.ui.theme.JsRadii
import com.de5des.justseen.ui.theme.JsType
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    state: AppUiState,
    vm: JustSeenViewModel,
    gridState: LazyGridState,
    timelineState: LazyListState,
) {
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val listBottomPad = bottomInset + 18.dp
    val fontScale = LocalDensity.current.fontScale.coerceIn(1f, 1.6f)

    val list = remember(state.movies, state.filterMedia, state.filterGenre) {
        visibleMovies(state.movies, state.filterMedia, state.filterGenre)
    }
    val genres = remember(state.movies, state.filterMedia) {
        collectAllGenres(state.movies, state.filterMedia)
    }
    val counts = remember(state.movies) {
        var movieCnt = 0
        var tvCnt = 0
        for (m in state.movies) {
            if (m.mediaType == "tv") tvCnt++ else movieCnt++
        }
        movieCnt to tvCnt
    }
    val isFiltering = state.filterMedia != "全部" || state.filterGenre.isNotEmpty()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(JsColors.BgPure),
    ) {
        val narrow = maxWidth < 365.dp
        val sideW = if (narrow) 72.dp else 80.dp
        val icoSz = if (narrow) 35.dp else 38.dp
        val compactSeg = narrow || fontScale > 1.15f

        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header (Scheme A: Strict Symmetric Centered Masthead + Frameless Pure-Text Tabs)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(JsColors.BgPure)
                    .padding(top = topInset, bottom = 4.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.width(sideW),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        HeaderIconButton(
                            size = icoSz,
                            description = "搜片",
                            onClick = vm::openSearch,
                        ) {
                            IconSearch(JsColors.InkPrimary)
                        }
                        HeaderIconButton(
                            size = icoSz,
                            description = if (state.config.viewMode == "grid") "切换时间轴" else "切换海报墙",
                            onClick = vm::toggleViewMode,
                        ) {
                            if (state.config.viewMode == "grid") {
                                IconTimeline(JsColors.InkSecondary)
                            } else {
                                IconGrid(JsColors.InkPrimary)
                            }
                        }
                    }

                    val brandInteraction = remember { MutableInteractionSource() }
                    val brandPressed = brandInteraction.collectIsPressedAsState().value
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .graphicsLayer { alpha = if (brandPressed) 0.65f else 1f }
                            .semantics { contentDescription = "Just Seen" }
                            .clickable(
                                interactionSource = brandInteraction,
                                indication = null,
                                onClick = vm::scrollHomeTop,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        JsText(
                            text = "JUST SEEN",
                            style = TextStyle(
                                fontSize = if (narrow) 18.sp else 20.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = if (narrow) 1.8.sp else 2.4.sp,
                                color = JsColors.InkPrimary,
                            ),
                            maxLines = 1,
                        )
                    }

                    Row(
                        modifier = Modifier.width(sideW),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.End),
                    ) {
                        HeaderIconButton(
                            size = icoSz,
                            description = "观影报告",
                            onClick = vm::openReport,
                        ) {
                            IconReport(JsColors.InkSecondary)
                        }
                        Box {
                            HeaderIconButton(
                                size = icoSz,
                                description = "设置",
                                onClick = vm::openSettings,
                            ) {
                                IconSettings(JsColors.InkSecondary)
                            }
                            if (state.updateHasNew) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 6.dp, end = 5.dp)
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(JsColors.Accent),
                                )
                            }
                        }
                    }
                }

                // Centered Frameless Pure-Text Media Filter
                if (state.movies.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(if (compactSeg) 20.dp else 32.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CenterTab(
                            label = "全部",
                            count = "${state.movies.size}",
                            active = state.filterMedia == "全部",
                            compact = compactSeg,
                            onClick = { vm.setFilterMedia("全部") },
                        )
                        CenterTab(
                            label = "电影",
                            count = "${counts.first}",
                            active = state.filterMedia == "电影",
                            compact = compactSeg,
                            onClick = { vm.setFilterMedia("电影") },
                        )
                        CenterTab(
                            label = "剧集",
                            count = "${counts.second}",
                            active = state.filterMedia == "剧集",
                            compact = compactSeg,
                            onClick = { vm.setFilterMedia("剧集") },
                        )
                    }

                    // Secondary Micro-Rounded Genre Strip
                    if (state.filterMedia != "全部" && genres.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilterChip(
                                text = "全部类型",
                                active = state.filterGenre.isEmpty(),
                                onClick = { vm.setFilterGenre("") },
                                compact = true,
                            )
                            genres.forEach { g ->
                                FilterChip(
                                    text = g,
                                    active = state.filterGenre == g,
                                    onClick = { vm.setFilterGenre(g) },
                                    compact = true,
                                )
                            }
                        }
                    }
                }

                if (state.notice.isNotEmpty()) {
                    NoticeBar(
                        message = state.notice,
                        leaving = state.noticeLeaving,
                        onDismiss = vm::dismissNotice,
                        modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 4.dp),
                    )
                }
            }

            // Main Content Area
            if (!state.loaded) {
                Box(modifier = Modifier.fillMaxSize().background(JsColors.BgPure))
            } else if (list.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 36.dp)
                        .padding(bottom = listBottomPad + 36.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    JsText(
                        text = if (state.movies.isEmpty()) "片库还是空的" else "没有匹配的记录",
                        style = JsType.H2,
                    )
                    JsText(
                        text = if (state.movies.isEmpty()) "点左上角搜索图标，记下你看过的第一部作品。" else "换个筛选条件，或返回查看全部片库。",
                        style = JsType.Sub.copy(textAlign = TextAlign.Center),
                    )
                    if (state.movies.isEmpty()) {
                        SolidPrimaryButton(text = "去搜片", onClick = vm::openSearch)
                    } else if (isFiltering) {
                        SolidConcreteButton(text = "显示全部", onClick = vm::resetHomeFilters)
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(JsColors.BgPure),
                ) {
                    val scrubTipForRatio: (Float) -> String = { r ->
                        val idx = (r.coerceIn(0f, 1f) * (list.size - 1)).roundToInt().coerceIn(0, list.lastIndex)
                        val m = list[idx]
                        if (m.dateUnknown || m.watchedDate.length < 7) "未知日期" else m.watchedDate.substring(0, 7)
                    }

                    if (state.config.viewMode == "grid") {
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
                                items = list,
                                key = { entryKey(it.mediaType, it.tmdbId) },
                            ) { m ->
                                HomePosterTile(
                                    movie = m,
                                    onClick = { vm.openDetail(m.mediaType, m.tmdbId) },
                                )
                            }
                        }

                        LazyGridFastScrubber(
                            gridState = gridState,
                            totalItems = list.size,
                            columns = 3,
                            bottomInset = bottomInset,
                            tipLabelForRatio = scrubTipForRatio,
                            onHapticLight = vm::hapticLight,
                        )
                    } else {
                        LazyColumn(
                            state = timelineState,
                            contentPadding = PaddingValues(bottom = listBottomPad),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(
                                items = list,
                                key = { entryKey(it.mediaType, it.tmdbId) },
                            ) { m ->
                                TimelineRow(
                                    movie = m,
                                    onClick = { vm.openDetail(m.mediaType, m.tmdbId) },
                                )
                            }
                        }

                        LazyListFastScrubber(
                            listState = timelineState,
                            totalItems = list.size,
                            bottomInset = bottomInset,
                            tipLabelForRatio = scrubTipForRatio,
                            onHapticLight = vm::hapticLight,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderIconButton(
    size: Dp,
    description: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed = interaction.collectIsPressedAsState().value
    Box(
        modifier = Modifier
            .size(size)
            .clip(JsRadii.CtrlShape)
            .background(if (pressed) JsColors.BgActive else Color.Transparent)
            .semantics { contentDescription = description }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun CenterTab(
    label: String,
    count: String,
    active: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed = interaction.collectIsPressedAsState().value
    Column(
        modifier = Modifier
            .height(38.dp)
            .graphicsLayer { alpha = if (pressed) 0.65f else 1f }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = if (compact) 4.dp else 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            JsText(
                text = label,
                style = TextStyle(
                    fontSize = if (compact) 13.5.sp else 14.5.sp,
                    fontWeight = if (active) FontWeight.Black else FontWeight.SemiBold,
                    color = if (active) JsColors.InkPrimary else JsColors.InkTertiary,
                ),
                maxLines = 1,
            )
            if (count.isNotEmpty()) {
                JsText(
                    text = count,
                    style = TextStyle(
                        fontSize = if (compact) 11.5.sp else 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) JsColors.InkSecondary else JsColors.InkMuted,
                        fontFeatureSettings = "tnum",
                    ),
                    maxLines = 1,
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(16.dp)
                .height(2.5.dp)
                .clip(RoundedCornerShape(1.5.dp))
                .background(if (active) JsColors.Accent else Color.Transparent),
        )
    }
}

@Composable
private fun HomePosterTile(
    movie: MovieEntry,
    onClick: () -> Unit,
) {
    val uri = remember(movie.localPosterUri, movie.posterPath) { posterDisplayUri(movie) }
    val interaction = remember { MutableInteractionSource() }
    val pressed = interaction.collectIsPressedAsState().value
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(2f / 3f)
            .clip(JsRadii.PosterShape)
            .background(JsColors.BgWell)
            .graphicsLayer { alpha = if (pressed) 0.78f else 1f }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (uri.isNotEmpty()) {
            PosterImage(
                uri = uri,
                contentDescription = movie.title,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            JsText(
                text = movie.title,
                style = TextStyle(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = JsColors.InkSecondary,
                    textAlign = TextAlign.Center,
                ),
                modifier = Modifier.padding(8.dp),
            )
        }
    }
}

@Composable
private fun TimelineRow(
    movie: MovieEntry,
    onClick: () -> Unit,
) {
    val uri = remember(movie.localPosterUri, movie.posterPath) { posterDisplayUri(movie) }
    val dateIsNumeric = !movie.dateUnknown && movie.watchedDate.trim().isNotEmpty()
    val wdate = if (dateIsNumeric) movie.watchedDate else "未知日期"
    val interaction = remember { MutableInteractionSource() }
    val pressed = interaction.collectIsPressedAsState().value

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (pressed) JsColors.BgWell else JsColors.BgPure)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 18.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(54.dp)
                    .height(81.dp)
                    .clip(JsRadii.PosterShape)
                    .background(JsColors.BgWell),
                contentAlignment = Alignment.Center,
            ) {
                if (uri.isNotEmpty()) {
                    PosterImage(uri = uri, contentDescription = movie.title, modifier = Modifier.fillMaxSize())
                } else {
                    JsText(text = "无图", style = JsType.Micro)
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    JsText(text = movie.title, style = JsType.Title, maxLines = 1, modifier = Modifier.weight(1f))
                    JsText(
                        text = mediaLabel(movie.mediaType),
                        style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = JsColors.InkTertiary),
                        maxLines = 1,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    JsText(
                        text = wdate,
                        style = TextStyle(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (dateIsNumeric) JsColors.InkPrimary else JsColors.InkTertiary,
                            fontFeatureSettings = "tnum",
                        ),
                        maxLines = 1,
                    )
                    if (movie.logs.size > 1) {
                        val cntTxt = if (movie.mediaType == "tv") "${movie.logs.size}季" else "${movie.logs.size}刷"
                        Box(
                            modifier = Modifier
                                .clip(JsRadii.InnerShape)
                                .background(JsColors.Accent)
                                .padding(horizontal = 6.dp, vertical = 1.5.dp),
                        ) {
                            JsText(
                                text = cntTxt,
                                style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Black, color = JsColors.OnAccent),
                                maxLines = 1,
                            )
                        }
                    }
                }

                val dirStr = if (movie.director.isNotEmpty()) " · ${movie.director}" else ""
                val extraStr = when {
                    movie.mediaType == "tv" && movie.seasons > 0L -> " · 共${movie.seasons}季"
                    movie.runtime > 0L -> " · ${movie.runtime}分钟"
                    else -> ""
                }
                JsText(text = "${movie.year}$dirStr$extraStr", style = JsType.Sub, maxLines = 1)
                if (movie.genres.isNotEmpty()) {
                    JsText(text = joinTags(movie.genres), style = JsType.Micro, maxLines = 1)
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(JsColors.LineHair),
        )
    }
}
