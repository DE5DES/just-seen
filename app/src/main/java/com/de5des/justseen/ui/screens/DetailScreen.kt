package com.de5des.justseen.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.de5des.justseen.domain.entryKey
import com.de5des.justseen.domain.formatRating1dp
import com.de5des.justseen.domain.joinTags
import com.de5des.justseen.domain.posterDisplayUri
import com.de5des.justseen.domain.posterRemoteUrl
import com.de5des.justseen.ui.JustSeenViewModel
import com.de5des.justseen.ui.components.BackIconButton
import com.de5des.justseen.ui.components.ColumnFastScrubber
import com.de5des.justseen.ui.components.IconArrowRight
import com.de5des.justseen.ui.components.JsText
import com.de5des.justseen.ui.components.NoticeBar
import com.de5des.justseen.ui.components.PosterImage
import com.de5des.justseen.ui.image.posterCacheKey
import com.de5des.justseen.ui.motion.JsMotion
import com.de5des.justseen.ui.motion.LocalReducedMotion
import com.de5des.justseen.ui.motion.motionPressScale
import com.de5des.justseen.ui.theme.JsColors
import com.de5des.justseen.ui.theme.JsRadii
import com.de5des.justseen.ui.theme.JsType

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(
    mediaType: String,
    tmdbId: Long,
    vm: JustSeenViewModel,
) {
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val scrollPadBottom = bottomInset + 36.dp
    val ctaLabel = if (mediaType == "tv") "记下一季" else "再刷一次"
    val reducedMotion = LocalReducedMotion.current

    // Isolated per-movie subscription so background search/cache/report updates never recompose DetailScreen
    val initialMovie = remember(mediaType, tmdbId) { vm.findMovieNow(mediaType, tmdbId) }
    val openedFromSearch = remember(mediaType, tmdbId) { vm.state.value.detailFromSearch }
    val liveMovie by remember(mediaType, tmdbId) { vm.movieFlowFor(mediaType, tmdbId) }
        .collectAsState(initial = initialMovie)
    // Retain last snapshot while fading out after deletion so the exiting frame never flashes "未找到"
    var retainedMovie by remember(mediaType, tmdbId) { mutableStateOf(initialMovie) }
    if (liveMovie != null) {
        retainedMovie = liveMovie
    }
    val m = liveMovie ?: retainedMovie

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(JsColors.BgPure),
    ) {
        if (m == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = topInset)
                    .height(46.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                BackIconButton(onClick = vm::backFromDetail)
                JsText(text = "详情", style = JsType.H2)
            }
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                JsText(text = "未找到该记录", style = JsType.Sub)
            }
            return
        }

        val key = remember(m.mediaType, m.tmdbId) { entryKey(m.mediaType, m.tmdbId) }
        val uri = remember(m.localPosterUri, m.posterPath) { posterDisplayUri(m) }
        val fallbackUri = remember(m.localPosterUri, m.posterPath) {
            if (m.localPosterUri.isNotEmpty() && m.posterPath.isNotEmpty()) posterRemoteUrl(m.posterPath) else null
        }
        val detailCacheKey = remember(key) { posterCacheKey(key, "detail") }
        val placeholderKey = remember(key, openedFromSearch) {
            posterCacheKey(key, if (openedFromSearch) "search_local" else "grid")
        }
        val dateIsNum = !m.dateUnknown && m.watchedDate.trim().isNotEmpty()
        val wdate = if (dateIsNum) m.watchedDate else "未知日期"
        val scoreStr = formatRating1dp(m.tmdbRating)
        val totalLogCnt = m.logs.size.coerceAtLeast(1)
        val countNote = if (m.mediaType == "tv") "已记 $totalLogCnt 条" else "已看 $totalLogCnt 次"
        val scrollState = rememberScrollState()

        // Clean Frameless Header Bar (no divider)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = topInset)
                .height(46.dp)
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BackIconButton(onClick = vm::backFromDetail)
            val editInteraction = remember { MutableInteractionSource() }
            val editPressed = editInteraction.collectIsPressedAsState().value
            Box(
                modifier = Modifier
                    .motionPressScale(editInteraction, reducedMotion)
                    .clip(JsRadii.CtrlShape)
                    .graphicsLayer { alpha = if (editPressed) 0.60f else 1f }
                    .clickable(interactionSource = editInteraction, indication = null) {
                        vm.startEditMovie(mediaType, tmdbId)
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                JsText(
                    text = "改记录",
                    style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = JsColors.InkSecondary),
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
                    .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = scrollPadBottom),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                DetailNoticeSlot(vm = vm)

                // Hero: 4dp Micro-Rounded Poster + Single-Occurrence Metadata
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .width(114.dp)
                            .height(171.dp)
                            .clip(JsRadii.PosterShape)
                            .background(JsColors.BgWell),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (uri.isNotEmpty()) {
                            PosterImage(
                                uri = uri,
                                contentDescription = m.title,
                                targetWidthDp = 114.dp,
                                targetHeightDp = 171.dp,
                                cacheKey = detailCacheKey,
                                placeholderCacheKey = placeholderKey,
                                fallbackUri = fallbackUri,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            JsText(text = "无海报", style = JsType.Sub)
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(top = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        JsText(
                            text = m.title,
                            style = TextStyle(
                                fontSize = 21.5.sp,
                                lineHeight = 28.sp,
                                fontWeight = FontWeight.Black,
                                color = JsColors.InkPrimary,
                                letterSpacing = (-0.3).sp,
                            ),
                        )
                        if (m.originalTitle.isNotEmpty() && m.originalTitle != m.title) {
                            JsText(
                                text = m.originalTitle,
                                style = TextStyle(
                                    fontSize = 13.sp,
                                    lineHeight = 18.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = JsColors.InkTertiary,
                                ),
                                maxLines = 2,
                            )
                        }

                        val rtTxt = when {
                            m.mediaType == "tv" && m.seasons > 0L -> "${m.seasons}季 ${m.episodes}集"
                            m.runtime > 0L -> "${m.runtime} 分钟"
                            else -> ""
                        }
                        val genTxt = if (m.genres.isNotEmpty()) joinTags(m.genres) else ""
                        val factLine = listOf(m.year, rtTxt, genTxt).filter { it.isNotEmpty() }.joinToString(" · ")
                        if (factLine.isNotEmpty()) {
                            JsText(
                                text = factLine,
                                style = TextStyle(
                                    fontSize = 13.5.sp,
                                    lineHeight = 20.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = JsColors.InkSecondary,
                                    fontFeatureSettings = "tnum",
                                ),
                                maxLines = 2,
                            )
                        }

                        if (m.director.isNotEmpty() || m.tmdbRating > 0.0) {
                            val role = if (m.mediaType == "tv") "主创" else "导演"
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (m.director.isNotEmpty()) {
                                    JsText(
                                        text = "$role ${m.director}",
                                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = JsColors.InkSecondary),
                                        maxLines = 1,
                                    )
                                }
                                if (m.tmdbRating > 0.0) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.Bottom,
                                    ) {
                                        JsText(
                                            text = "TMDB",
                                            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = JsColors.InkTertiary),
                                        )
                                        JsText(
                                            text = scoreStr,
                                            style = TextStyle(
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Black,
                                                color = JsColors.InkPrimary,
                                                fontFeatureSettings = "tnum",
                                            ),
                                        )
                                    }
                                }
                            }
                        }

                        if (m.releaseDate.isNotEmpty()) {
                            val relLbl = if (m.mediaType == "tv") "首播" else "上映"
                            JsText(
                                text = "${m.releaseDate} $relLbl",
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = JsColors.InkTertiary,
                                    fontFeatureSettings = "tnum",
                                ),
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                }

                // Single Outlined Monochrome Primary Action Bar (Direction A: zero large white block)
                val ctaInteraction = remember { MutableInteractionSource() }
                val ctaPressed = ctaInteraction.collectIsPressedAsState().value
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .motionPressScale(ctaInteraction, reducedMotion)
                        .clip(JsRadii.CtrlShape)
                        .background(if (ctaPressed) JsColors.BgActive else JsColors.BgCta)
                        .border(1.2.dp, JsColors.Accent, JsRadii.CtrlShape)
                        .clickable(interactionSource = ctaInteraction, indication = null) {
                            vm.startRewatchMovie(mediaType, tmdbId)
                        }
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    JsText(
                        text = ctaLabel,
                        style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Black, color = JsColors.InkPrimary),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        JsText(
                            text = countNote,
                            style = TextStyle(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = JsColors.InkSecondary,
                                fontFeatureSettings = "tnum",
                            ),
                        )
                        IconArrowRight(color = JsColors.InkPrimary)
                    }
                }

                // Synopsis: Editorial 2dp vertical bar + bold-comfort body copy
                if (m.overview.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(1.dp))
                                .background(JsColors.LineStrong),
                        )
                        JsText(
                            text = m.overview,
                            style = JsType.Body,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Watch Logs Index (Book-index frameless rows)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(
                            animationSpec = if (reducedMotion) snap() else JsMotion.springSnappy(),
                        ),
                ) {
                    val logUnit = if (m.mediaType == "tv") "条" else "次"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        JsText(text = "观影记录", style = JsType.Label)
                        JsText(text = "$totalLogCnt $logUnit", style = JsType.MonoMicro)
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(JsColors.LineHair))

                    if (m.logs.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            JsText(text = "01", style = JsType.MonoMicro)
                            JsText(text = wdate, style = JsType.Mono)
                        }
                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(JsColors.LineHair))
                    } else {
                        for (i in m.logs.indices) {
                            val log = m.logs[m.logs.size - 1 - i]
                            val ldNum = !log.dateUnknown && log.watchedDate.trim().isNotEmpty()
                            val ld = if (ldNum) log.watchedDate else "未知日期"
                            val seqNum = m.logs.size - i
                            val seqStr = if (seqNum < 10) "0$seqNum" else "$seqNum"

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalAlignment = Alignment.Bottom,
                                ) {
                                    JsText(
                                        text = seqStr,
                                        style = TextStyle(
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = JsColors.InkTertiary,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        modifier = Modifier.width(24.dp),
                                    )
                                    JsText(
                                        text = ld,
                                        style = TextStyle(
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (ldNum) JsColors.InkPrimary else JsColors.InkTertiary,
                                            fontFeatureSettings = "tnum",
                                        ),
                                    )
                                }
                                if (log.seasonLabel.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(JsRadii.InnerShape)
                                            .background(JsColors.BgWell)
                                            .padding(horizontal = 9.dp, vertical = 3.dp),
                                    ) {
                                        JsText(
                                            text = log.seasonLabel,
                                            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = JsColors.InkPrimary),
                                        )
                                    }
                                }
                            }
                            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(JsColors.LineHair))
                        }
                    }
                }

                // Quiet Destructive Text Action
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val delInteraction = remember { MutableInteractionSource() }
                    val delPressed = delInteraction.collectIsPressedAsState().value
                    Box(
                        modifier = Modifier
                            .motionPressScale(delInteraction, reducedMotion)
                            .clip(JsRadii.CtrlShape)
                            .graphicsLayer { alpha = if (delPressed) 0.55f else 1f }
                            .clickable(interactionSource = delInteraction, indication = null) {
                                vm.requestDeleteMovie(mediaType, tmdbId)
                            }
                            .padding(horizontal = 20.dp, vertical = 11.dp),
                    ) {
                        JsText(
                            text = "从片库删除",
                            style = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = JsColors.InkTertiary),
                        )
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

@Composable
private fun DetailNoticeSlot(vm: JustSeenViewModel) {
    val notice by vm.noticeFlow.collectAsState()
    if (notice.message.isNotEmpty()) {
        NoticeBar(
            message = notice.message,
            leaving = notice.leaving,
            onDismiss = vm::dismissNotice,
        )
    }
}
