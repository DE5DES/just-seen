package com.de5des.justseen.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.de5des.justseen.domain.entryKey
import com.de5des.justseen.domain.extractYear
import com.de5des.justseen.domain.formatRating1dp
import com.de5des.justseen.domain.itemReleaseDate
import com.de5des.justseen.domain.itemTitle
import com.de5des.justseen.domain.mediaLabel
import com.de5des.justseen.domain.posterDisplayUri
import com.de5des.justseen.domain.posterRemoteUrl
import com.de5des.justseen.model.MovieEntry
import com.de5des.justseen.model.TmdbMultiItem
import com.de5des.justseen.ui.AppUiState
import com.de5des.justseen.ui.JustSeenViewModel
import com.de5des.justseen.ui.components.BackIconButton
import com.de5des.justseen.ui.components.ConcreteTextField
import com.de5des.justseen.ui.components.IconSearch
import com.de5des.justseen.ui.components.InsetRule
import com.de5des.justseen.ui.components.JsText
import com.de5des.justseen.ui.components.LazyListFastScrubber
import com.de5des.justseen.ui.components.MinimalSpinner
import com.de5des.justseen.ui.components.NoticeBar
import com.de5des.justseen.ui.components.PlainTextButton
import com.de5des.justseen.ui.components.PosterImage
import com.de5des.justseen.ui.components.SolidConcreteButton
import com.de5des.justseen.ui.components.SolidPrimaryButton
import com.de5des.justseen.ui.image.posterCacheKey
import com.de5des.justseen.ui.theme.JsColors
import com.de5des.justseen.ui.theme.JsRadii
import com.de5des.justseen.ui.theme.JsType

@Composable
fun SearchScreen(
    state: AppUiState,
    vm: JustSeenViewModel,
) {
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomPad = navBottom + 24.dp
    val narrow = LocalConfiguration.current.screenWidthDp < 365

    val qTrimmed = state.searchQuery.trim()
    val localHits by vm.searchLocalHitsFlow.collectAsState()
    val localDisplay = remember(localHits) { localHits.take(15) }
    val libraryByKey by vm.libraryByKeyFlow.collectAsState()
    val tmdbDisplayCount = minOf(state.searchResults.size, 15)

    val listState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        if (!state.rematchActive && state.searchQuery.isEmpty()) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    val showEmptyHint = !state.rematchActive && qTrimmed.isEmpty() && !state.searching && state.searchResults.isEmpty()
    val showLocalSection = !state.rematchActive && qTrimmed.isNotEmpty() && localDisplay.isNotEmpty()
    val showTmdbCta = qTrimmed.isNotEmpty() && !state.searching && state.searchResults.isEmpty()
    val showTmdbResults = tmdbDisplayCount > 0

    val totalLazyItems =
        (if (state.searching) 1 else 0) +
            (if (showEmptyHint) 1 else 0) +
            (if (showLocalSection) 1 + localDisplay.size else 0) +
            (if (showTmdbCta) 1 else 0) +
            (if (showTmdbResults) 1 + tmdbDisplayCount else 0)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(JsColors.BgPure),
    ) {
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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BackIconButton(onClick = vm::backFromSearch)
                    JsText(
                        text = if (state.rematchActive) "重新匹配资料" else "搜片",
                        style = JsType.H2,
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (narrow) 6.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ConcreteTextField(
                        value = state.searchQuery,
                        onValueChange = vm::editSearchQuery,
                        placeholder = if (state.rematchActive) "搜 TMDB 正确条目（保留观影日期）" else "片名、导演、年份或观影日期",
                        imeAction = ImeAction.Search,
                        onImeAction = vm::submitSearchKeyboard,
                        horizontalPadding = if (narrow) 11.dp else 13.dp,
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester),
                    )
                    if (state.searchQuery.isNotEmpty()) {
                        PlainTextButton(text = "清空", onClick = vm::clearSearchQuery)
                    }
                    SolidPrimaryButton(
                        text = if (state.searching) "..." else "TMDB",
                        onClick = vm::startTmdbSearch,
                        contentPadding = PaddingValues(
                            horizontal = if (narrow) 13.dp else 15.dp,
                            vertical = 11.5.dp,
                        ),
                    )
                }

                InsetRule()

                if (state.rematchActive) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 10.dp)
                            .clip(JsRadii.CtrlShape)
                            .background(JsColors.AlertBg)
                            .border(1.dp, JsColors.LineStrong, JsRadii.CtrlShape)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        JsText(
                            text = "选择正确的 TMDB 条目替换资料；若片库已有目标作品将自动合并记录",
                            style = TextStyle(
                                fontSize = 12.5.sp,
                                lineHeight = 19.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = JsColors.InkPrimary,
                            ),
                        )
                    }
                }

                if (state.notice.isNotEmpty()) {
                    NoticeBar(
                        message = state.notice,
                        leaving = state.noticeLeaving,
                        onDismiss = vm::dismissNotice,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(JsColors.BgPure),
            ) {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(bottom = bottomPad),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (state.searching) {
                        item(key = "searching_spinner", contentType = "spinner") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                MinimalSpinner(color = JsColors.Accent)
                                JsText(text = "正在检索 TMDB...", style = JsType.Sub)
                            }
                        }
                    }

                    if (showEmptyHint) {
                        item(key = "empty_hint", contentType = "empty_hint") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 72.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                IconSearch(JsColors.InkMuted)
                                JsText(
                                    text = "查找已看记录，或去 TMDB 记新片",
                                    style = TextStyle(fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = JsColors.InkSecondary),
                                )
                                JsText(
                                    text = "输入后实时过滤本地片库，按回车或点 TMDB 搜新片",
                                    style = JsType.Micro.copy(textAlign = TextAlign.Center),
                                )
                            }
                        }
                    }

                    // Section 1: Instant Local Library Matches
                    if (showLocalSection) {
                        item(key = "local_header", contentType = "section_header") {
                            val locCountLabel = if (localHits.size > 15) "15 / ${localHits.size}" else "${localHits.size}"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                JsText(text = "片库中已看过", style = JsType.Label)
                                JsText(text = locCountLabel, style = JsType.MonoMicro)
                            }
                        }
                        items(
                            items = localDisplay,
                            key = { "local_${entryKey(it.mediaType, it.tmdbId)}" },
                            contentType = { "local_row" },
                        ) { m ->
                            LocalSearchRow(
                                movie = m,
                                onClick = { vm.openDetail(m.mediaType, m.tmdbId) },
                            )
                        }
                    }

                    // Smart TMDB Trigger CTA
                    if (showTmdbCta) {
                        item(key = "tmdb_cta", contentType = "tmdb_cta") {
                            val searchedSame = state.searchCompleted && state.searchSubmittedQuery == qTrimmed
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                when {
                                    searchedSame -> {
                                        JsText(text = "TMDB 未找到「$qTrimmed」", style = JsType.Sub.copy(textAlign = TextAlign.Center))
                                        SolidConcreteButton(
                                            text = "重新搜索",
                                            onClick = vm::startTmdbSearch,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                    state.rematchActive -> {
                                        SolidPrimaryButton(
                                            text = "去 TMDB 搜索「$qTrimmed」",
                                            onClick = vm::startTmdbSearch,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                    localHits.isEmpty() -> {
                                        JsText(text = "本地片库未找到「$qTrimmed」", style = JsType.Sub.copy(textAlign = TextAlign.Center))
                                        SolidPrimaryButton(
                                            text = "去 TMDB 搜索「$qTrimmed」",
                                            onClick = vm::startTmdbSearch,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                    else -> {
                                        SolidConcreteButton(
                                            text = "去 TMDB 搜更多「$qTrimmed」",
                                            onClick = vm::startTmdbSearch,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Section 2: Online TMDB Results
                    if (showTmdbResults) {
                        item(key = "tmdb_header", contentType = "section_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                JsText(text = "TMDB 搜索结果", style = JsType.Label)
                                JsText(text = "${state.searchResults.size}", style = JsType.MonoMicro)
                            }
                        }

                        items(
                            count = tmdbDisplayCount,
                            key = { idx ->
                                val item = state.searchResults[idx]
                                val mt = if (item.mediaType == "tv") "tv" else "movie"
                                "tmdb_${idx}_${mt}_${item.id}"
                            },
                            contentType = { "tmdb_row" },
                        ) { i ->
                            val item = state.searchResults[i]
                            val mt = if (item.mediaType == "tv") "tv" else "movie"
                            val rowKey = entryKey(mt, item.id)
                            val localMatch = if (state.rematchActive) null else libraryByKey[rowKey]
                            val artReady = localMatch != null || i >= 15 || state.searchArtDone.getOrElse(i) { true }
                            val already = rowKey in libraryByKey
                            val isFetchingRow = state.fetchingDetail && state.fetchingItemKey == rowKey
                            TmdbResultRow(
                                item = item,
                                mediaType = mt,
                                localMatch = localMatch,
                                artReady = artReady,
                                alreadyInLibrary = already,
                                isFetching = isFetchingRow,
                                onClick = { vm.pickSearchItem(i) },
                            )
                        }
                    }

                    // Isolated IME spacer so keyboard dismiss/show animations never recompose SearchScreen or its rows
                    item(key = "ime_bottom_spacer", contentType = "ime_spacer") {
                        Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.ime))
                    }
                }

                LazyListFastScrubber(
                    listState = listState,
                    totalItems = totalLazyItems,
                    bottomInset = navBottom,
                    tipLabelForRatio = { r -> "${(r * 100f + 0.5f).toInt()}%" },
                    onHapticLight = vm::hapticLight,
                )
            }
        }
    }
}

@Composable
private fun LocalSearchRow(
    movie: MovieEntry,
    onClick: () -> Unit,
) {
    val key = remember(movie.mediaType, movie.tmdbId) { entryKey(movie.mediaType, movie.tmdbId) }
    val uri = remember(movie.localPosterUri, movie.posterPath) { posterDisplayUri(movie) }
    val fallbackUri = remember(movie.localPosterUri, movie.posterPath) {
        if (movie.localPosterUri.isNotEmpty() && movie.posterPath.isNotEmpty()) posterRemoteUrl(movie.posterPath) else null
    }
    val cacheKey = remember(key) { posterCacheKey(key, "search_local") }
    val placeholderKey = remember(key) { posterCacheKey(key, "grid") }
    val dateIsNum = !movie.dateUnknown && movie.watchedDate.trim().isNotEmpty()
    val wdate = if (dateIsNum) movie.watchedDate else "未知日期"
    val extra = when {
        movie.logs.size > 1 -> if (movie.mediaType == "tv") "${movie.logs.size}季" else "${movie.logs.size}刷"
        movie.mediaType == "tv" && movie.logs.size == 1 && movie.logs[0].seasonLabel.isNotEmpty() -> movie.logs[0].seasonLabel
        else -> ""
    }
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
                    .width(50.dp)
                    .height(75.dp)
                    .clip(JsRadii.PosterShape)
                    .background(JsColors.BgWell),
                contentAlignment = Alignment.Center,
            ) {
                if (uri.isNotEmpty()) {
                    PosterImage(
                        uri = uri,
                        contentDescription = movie.title,
                        targetWidthDp = 50.dp,
                        targetHeightDp = 75.dp,
                        cacheKey = cacheKey,
                        placeholderCacheKey = placeholderKey,
                        fallbackUri = fallbackUri,
                        modifier = Modifier.fillMaxSize(),
                    )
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
                            color = if (dateIsNum) JsColors.InkPrimary else JsColors.InkTertiary,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                    if (extra.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .clip(JsRadii.InnerShape)
                                .background(JsColors.Accent)
                                .padding(horizontal = 6.dp, vertical = 1.5.dp),
                        ) {
                            JsText(
                                text = extra,
                                style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Black, color = JsColors.OnAccent),
                            )
                        }
                    }
                }
                val dirS = if (movie.director.isNotEmpty()) " · ${movie.director}" else ""
                JsText(text = "${movie.year}$dirS", style = JsType.Sub, maxLines = 1)
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(JsColors.LineHair))
    }
}

@Composable
private fun TmdbResultRow(
    item: TmdbMultiItem,
    mediaType: String,
    localMatch: MovieEntry?,
    artReady: Boolean,
    alreadyInLibrary: Boolean,
    isFetching: Boolean,
    onClick: () -> Unit,
) {
    val title = itemTitle(item)
    val yr = extractYear(itemReleaseDate(item))
    val scoreStr = formatRating1dp(item.voteAverage)
    val rowKey = remember(mediaType, item.id) { entryKey(mediaType, item.id) }
    val p = item.posterPath.orEmpty()
    val posterUri = remember(localMatch?.localPosterUri, localMatch?.posterPath, p) {
        if (localMatch != null) posterDisplayUri(localMatch) else posterRemoteUrl(p)
    }
    val fallbackUri = remember(localMatch?.localPosterUri, localMatch?.posterPath) {
        if (localMatch != null && localMatch.localPosterUri.isNotEmpty() && localMatch.posterPath.isNotEmpty()) {
            posterRemoteUrl(localMatch.posterPath)
        } else {
            null
        }
    }
    val cacheKey = remember(rowKey, localMatch != null, p) {
        if (localMatch != null) {
            posterCacheKey(rowKey, "search_local")
        } else {
            posterCacheKey(rowKey, "search_tmdb_${p.hashCode()}")
        }
    }
    val placeholderKey = remember(rowKey, localMatch != null) {
        if (localMatch != null) posterCacheKey(rowKey, "grid") else null
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed = interaction.collectIsPressedAsState().value

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (pressed || isFetching) JsColors.BgWell else JsColors.BgPure)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 18.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 13.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .width(60.dp)
                    .height(90.dp)
                    .clip(JsRadii.PosterShape)
                    .background(JsColors.BgWell),
                contentAlignment = Alignment.Center,
            ) {
                if (artReady && posterUri.isNotEmpty()) {
                    PosterImage(
                        uri = posterUri,
                        contentDescription = title,
                        targetWidthDp = 60.dp,
                        targetHeightDp = 90.dp,
                        cacheKey = cacheKey,
                        placeholderCacheKey = placeholderKey,
                        fallbackUri = fallbackUri,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else if (!artReady) {
                    MinimalSpinner(color = JsColors.InkTertiary, size = 16.dp)
                } else {
                    JsText(text = "无海报", style = JsType.Micro)
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    JsText(text = title, style = JsType.Title, maxLines = 2, modifier = Modifier.weight(1f))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (isFetching) {
                            MinimalSpinner(color = JsColors.Accent, size = 14.dp, strokeWidth = 1.8.dp)
                        }
                        if (alreadyInLibrary) {
                            Box(
                                modifier = Modifier
                                    .clip(JsRadii.InnerShape)
                                    .background(JsColors.Accent)
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                JsText(
                                    text = "已看过",
                                    style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Black, color = JsColors.OnAccent),
                                )
                            }
                        }
                        JsText(
                            text = mediaLabel(mediaType),
                            style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = JsColors.InkTertiary),
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (yr.isNotEmpty()) {
                        JsText(text = yr, style = JsType.MonoSub)
                    }
                    if (item.voteAverage > 0.0) {
                        JsText(
                            text = "TMDB $scoreStr",
                            style = TextStyle(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = JsColors.InkPrimary,
                                fontFeatureSettings = "tnum",
                            ),
                        )
                    }
                }

                if (item.overview.isNotEmpty()) {
                    JsText(
                        text = item.overview,
                        style = TextStyle(
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Medium,
                            color = JsColors.InkSecondary,
                        ),
                        maxLines = 3,
                    )
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(JsColors.LineHair))
    }
}
