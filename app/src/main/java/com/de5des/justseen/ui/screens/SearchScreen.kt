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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.de5des.justseen.domain.extractYear
import com.de5des.justseen.domain.findMovieIdx
import com.de5des.justseen.domain.formatRating1dp
import com.de5des.justseen.domain.itemReleaseDate
import com.de5des.justseen.domain.itemTitle
import com.de5des.justseen.domain.localSearchMovies
import com.de5des.justseen.domain.mediaLabel
import com.de5des.justseen.domain.posterDisplayUri
import com.de5des.justseen.domain.posterRemoteUrl
import com.de5des.justseen.model.MovieEntry
import com.de5des.justseen.model.TmdbMultiItem
import com.de5des.justseen.ui.AppUiState
import com.de5des.justseen.ui.JustSeenViewModel
import com.de5des.justseen.ui.components.BackIconButton
import com.de5des.justseen.ui.components.ColumnFastScrubber
import com.de5des.justseen.ui.components.ConcreteTextField
import com.de5des.justseen.ui.components.IconSearch
import com.de5des.justseen.ui.components.InsetRule
import com.de5des.justseen.ui.components.JsText
import com.de5des.justseen.ui.components.MinimalSpinner
import com.de5des.justseen.ui.components.NoticeBar
import com.de5des.justseen.ui.components.PlainTextButton
import com.de5des.justseen.ui.components.PosterImage
import com.de5des.justseen.ui.components.SolidConcreteButton
import com.de5des.justseen.ui.components.SolidPrimaryButton
import com.de5des.justseen.ui.theme.JsColors
import com.de5des.justseen.ui.theme.JsRadii
import com.de5des.justseen.ui.theme.JsType
import kotlin.math.max

@Composable
fun SearchScreen(
    state: AppUiState,
    vm: JustSeenViewModel,
) {
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val bottomPad = max(navBottom.value, imeBottom.value).dp + 24.dp

    val qTrimmed = state.searchQuery.trim()
    val localHits = remember(state.movies, state.searchQuery) {
        localSearchMovies(state.movies, state.searchQuery)
    }
    val scrollState = rememberScrollState()
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        if (!state.rematchActive && state.searchQuery.isEmpty()) {
            runCatching { focusRequester.requestFocus() }
        }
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
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(bottom = bottomPad),
                ) {
                    if (state.searching) {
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

                    if (state.fetchingDetail) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MinimalSpinner(color = JsColors.Accent)
                            JsText(text = "正在加载影片资料...", style = JsType.Sub)
                        }
                    }

                    if (!state.rematchActive && qTrimmed.isEmpty() && !state.searching && state.searchResults.isEmpty()) {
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

                    // Section 1: Instant Local Library Matches
                    if (!state.rematchActive && qTrimmed.isNotEmpty() && localHits.isNotEmpty()) {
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
                        localHits.take(15).forEach { m ->
                            LocalSearchRow(
                                movie = m,
                                onClick = { vm.openDetail(m.mediaType, m.tmdbId) },
                            )
                        }
                    }

                    // Smart TMDB Trigger CTA
                    if (qTrimmed.isNotEmpty() && !state.searching && state.searchResults.isEmpty()) {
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

                    // Section 2: Online TMDB Results
                    if (state.searchResults.isNotEmpty()) {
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

                        val limit = minOf(state.searchResults.size, 15)
                        for (i in 0 until limit) {
                            val item = state.searchResults[i]
                            val mt = if (item.mediaType == "tv") "tv" else "movie"
                            val artReady = i >= 8 || state.searchArtDone.getOrElse(i) { true }
                            val already = findMovieIdx(state.movies, mt, item.id) >= 0
                            TmdbResultRow(
                                item = item,
                                mediaType = mt,
                                artReady = artReady,
                                alreadyInLibrary = already,
                                onClick = { vm.pickSearchItem(i) },
                            )
                        }
                    }
                }

                ColumnFastScrubber(
                    scrollState = scrollState,
                    bottomInset = navBottom,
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
    val uri = remember(movie.localPosterUri, movie.posterPath) { posterDisplayUri(movie) }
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
    artReady: Boolean,
    alreadyInLibrary: Boolean,
    onClick: () -> Unit,
) {
    val title = itemTitle(item)
    val yr = extractYear(itemReleaseDate(item))
    val scoreStr = formatRating1dp(item.voteAverage)
    val p = item.posterPath.orEmpty()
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
                if (artReady && p.isNotEmpty()) {
                    PosterImage(
                        uri = posterRemoteUrl(p),
                        contentDescription = title,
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
