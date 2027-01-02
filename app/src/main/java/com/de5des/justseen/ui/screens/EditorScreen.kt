package com.de5des.justseen.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.de5des.justseen.domain.entryKey
import com.de5des.justseen.domain.joinTags
import com.de5des.justseen.domain.posterDisplayUri
import com.de5des.justseen.domain.posterRemoteUrl
import com.de5des.justseen.ui.JustSeenViewModel
import com.de5des.justseen.ui.components.BackIconButton
import com.de5des.justseen.ui.components.ColumnFastScrubber
import com.de5des.justseen.ui.components.ConcreteTextField
import com.de5des.justseen.ui.components.DualConcreteToggle
import com.de5des.justseen.ui.components.FilterChip
import com.de5des.justseen.ui.components.InsetRule
import com.de5des.justseen.ui.components.JsText
import com.de5des.justseen.ui.components.PosterImage
import com.de5des.justseen.ui.components.SolidConcreteButton
import com.de5des.justseen.ui.components.SolidPrimaryButton
import com.de5des.justseen.ui.image.posterCacheKey
import com.de5des.justseen.ui.motion.JsMotion
import com.de5des.justseen.ui.motion.LocalReducedMotion
import com.de5des.justseen.ui.theme.JsColors
import com.de5des.justseen.ui.theme.JsRadii
import com.de5des.justseen.ui.theme.JsType

@Composable
fun EditorScreen(
    vm: JustSeenViewModel,
) {
    val editorSlice by vm.editorSliceFlow.collectAsState()
    val draft = editorSlice.draft
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomPad = navBottom + 34.dp

    val m = draft.movie
    val key = remember(m.mediaType, m.tmdbId) { entryKey(m.mediaType, m.tmdbId) }
    val uri = remember(m.localPosterUri, m.posterPath) { posterDisplayUri(m) }
    val fallbackUri = remember(m.localPosterUri, m.posterPath) {
        if (m.localPosterUri.isNotEmpty() && m.posterPath.isNotEmpty()) posterRemoteUrl(m.posterPath) else null
    }
    val editorCacheKey = remember(key, m.posterPath) { posterCacheKey(key, "editor_${m.posterPath.hashCode()}") }
    val placeholderKey = remember(key, editorSlice.editorFromSearch, m.posterPath) {
        if (editorSlice.editorFromSearch) {
            posterCacheKey(key, "search_tmdb_${m.posterPath.hashCode()}")
        } else {
            posterCacheKey(key, "detail")
        }
    }
    val modeTitle = when {
        draft.isRewatch -> if (m.mediaType == "tv") "记一季" else "再刷"
        draft.isEditing -> "改记录"
        else -> "记看过"
    }
    val scrollState = rememberScrollState()
    val reducedMotion = LocalReducedMotion.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(JsColors.BgPure),
    ) {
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
                BackIconButton(onClick = vm::backFromEditor)
                JsText(text = modeTitle, style = JsType.H2, modifier = Modifier.weight(1f))
            }
            InsetRule()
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
                    .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = bottomPad),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                // Movie Snapshot Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (uri.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .width(64.dp)
                                .height(96.dp)
                                .clip(JsRadii.PosterShape)
                                .background(JsColors.BgWell),
                        ) {
                            PosterImage(
                                uri = uri,
                                contentDescription = m.title,
                                targetWidthDp = 64.dp,
                                targetHeightDp = 96.dp,
                                cacheKey = editorCacheKey,
                                placeholderCacheKey = placeholderKey,
                                fallbackUri = fallbackUri,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        JsText(text = m.title, style = JsType.H2, maxLines = 2)
                        if (m.originalTitle.isNotEmpty() && m.originalTitle != m.title) {
                            JsText(text = m.originalTitle, style = JsType.Sub, maxLines = 1)
                        }
                        val rtTxt = when {
                            m.mediaType == "tv" && m.seasons > 0L -> " · ${m.seasons}季 ${m.episodes}集"
                            m.runtime > 0L -> " · ${m.runtime}分钟"
                            else -> ""
                        }
                        val dirTxt = if (m.director.isNotEmpty()) " · ${m.director}" else ""
                        JsText(text = "${m.year}$rtTxt$dirTxt", style = JsType.Sub, maxLines = 1)
                        if (m.genres.isNotEmpty()) {
                            JsText(text = joinTags(m.genres), style = JsType.Micro, maxLines = 1)
                        }
                    }
                }

                // Optional Season / Arc Label for TV Series
                if (m.mediaType == "tv") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(JsColors.LineHair))
                        JsText(
                            text = "季 / 篇名（可选）",
                            style = JsType.Label,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            val maxS = if (m.seasons in 1L..11L) m.seasons.toInt() else 6
                            for (i in 1..maxS) {
                                val lbl = "第 $i 季"
                                FilterChip(
                                    text = lbl,
                                    active = draft.seasonLabel == lbl,
                                    onClick = { vm.editDraftSeason(lbl) },
                                )
                            }
                            FilterChip(
                                text = "特别篇",
                                active = draft.seasonLabel == "特别篇",
                                onClick = { vm.editDraftSeason("特别篇") },
                            )
                        }
                        ConcreteTextField(
                            value = draft.seasonLabel,
                            onValueChange = vm::editDraftSeason,
                            placeholder = "例如：第 1 季、特别篇（可留空）",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // Date Mode Selector
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(JsColors.LineHair))
                    JsText(
                        text = "观影日期",
                        style = JsType.Label,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    DualConcreteToggle(
                        leftLabel = "具体日期",
                        rightLabel = "未知日期",
                        rightActive = draft.dateUnknown,
                        onSelectLeft = { vm.setDraftDateUnknown(false) },
                        onSelectRight = { vm.setDraftDateUnknown(true) },
                    )

                    AnimatedContent(
                        targetState = draft.dateUnknown,
                        transitionSpec = {
                            val enter = fadeIn(
                                animationSpec = tween(
                                    durationMillis = if (reducedMotion) JsMotion.DUR_REDUCED_FADE else JsMotion.DUR_FAST,
                                    easing = JsMotion.EaseOut,
                                ),
                            )
                            val exit = fadeOut(
                                animationSpec = tween(
                                    durationMillis = if (reducedMotion) JsMotion.DUR_REDUCED_FADE else 120,
                                    easing = JsMotion.EaseOut,
                                ),
                            )
                            (enter togetherWith exit).using(
                                SizeTransform(clip = false) { _, _ ->
                                    if (reducedMotion) snap() else tween(JsMotion.DUR_STD, easing = JsMotion.EaseOut)
                                },
                            )
                        },
                        label = "editorDateModeContent",
                    ) { isUnknown ->
                        if (isUnknown) {
                            JsText(
                                text = "忘记具体哪天看的就选这一项，会归档在时间轴末尾。",
                                style = JsType.Sub,
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ConcreteTextField(
                                    value = draft.watchedDate,
                                    onValueChange = vm::editDraftDate,
                                    placeholder = "YYYY-MM-DD",
                                    mono = true,
                                    modifier = Modifier.weight(1f),
                                )
                                SolidConcreteButton(
                                    text = "今天",
                                    onClick = vm::setDraftToday,
                                )
                            }
                        }
                    }
                }

                SolidPrimaryButton(
                    text = "保存记录",
                    onClick = vm::saveDraft,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (draft.isEditing) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (m.tmdbMissing) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(JsRadii.CtrlShape)
                                    .background(JsColors.AlertBg)
                                    .border(1.dp, JsColors.LineStrong, JsRadii.CtrlShape)
                                    .padding(13.dp),
                            ) {
                                JsText(
                                    text = "原 TMDB 条目已失效，重新匹配可同步最新口碑且保留观影记录",
                                    style = TextStyle(
                                        fontSize = 12.5.sp,
                                        lineHeight = 19.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = JsColors.InkPrimary,
                                        textAlign = TextAlign.Center,
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        SolidConcreteButton(
                            text = "重新匹配 TMDB 资料",
                            onClick = { vm.startRematch(m.mediaType, m.tmdbId) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.ime))
            }

            ColumnFastScrubber(
                scrollState = scrollState,
                bottomInset = navBottom,
                onHapticLight = vm::hapticLight,
            )
        }
    }
}
