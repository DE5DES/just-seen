package com.de5des.justseen.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.de5des.justseen.BuildConfig
import com.de5des.justseen.ui.AppUiState
import com.de5des.justseen.ui.JustSeenViewModel
import com.de5des.justseen.ui.components.BackIconButton
import com.de5des.justseen.ui.components.ColumnFastScrubber
import com.de5des.justseen.ui.components.ConcreteTextField
import com.de5des.justseen.ui.components.IconArrowRight
import com.de5des.justseen.ui.components.InsetRule
import com.de5des.justseen.ui.components.JsText
import com.de5des.justseen.ui.components.NoticeBar
import com.de5des.justseen.ui.components.SolidConcreteButton
import com.de5des.justseen.ui.components.SolidPrimaryButton
import com.de5des.justseen.ui.motion.JsMotion
import com.de5des.justseen.ui.motion.LocalReducedMotion
import com.de5des.justseen.ui.theme.JsColors
import com.de5des.justseen.ui.theme.JsType
import kotlin.math.max

@Composable
fun SettingsScreen(
    state: AppUiState,
    vm: JustSeenViewModel,
) {
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val bottomPad = max(navBottom.value, imeBottom.value).dp + 36.dp

    val keyConfigured = state.config.apiKey.trim().isNotEmpty()
    val proxyLabel = state.config.proxyHost.trim().ifEmpty { "直连官方" }
    val scrollState = rememberScrollState()
    val reducedMotion = LocalReducedMotion.current
    val accordionEnter = if (reducedMotion) {
        fadeIn(tween(JsMotion.DUR_REDUCED_FADE, easing = JsMotion.EaseOut))
    } else {
        expandVertically(
            animationSpec = tween(JsMotion.DUR_STD, easing = JsMotion.EaseOut),
            expandFrom = Alignment.Top,
        ) + fadeIn(tween(JsMotion.DUR_FAST, easing = JsMotion.EaseOut))
    }
    val accordionExit = if (reducedMotion) {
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
                BackIconButton(onClick = vm::goHome)
                JsText(text = "设置", style = JsType.H2)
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
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = bottomPad),
            ) {
                if (state.notice.isNotEmpty()) {
                    NoticeBar(
                        message = state.notice,
                        leaving = state.noticeLeaving,
                        onDismiss = vm::dismissNotice,
                        modifier = Modifier.padding(top = 6.dp, bottom = 10.dp),
                    )
                }

                // Row 1: TMDB API Key
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsRow(
                        title = "TMDB API Key",
                        onClick = vm::toggleSettingsKeyEditor,
                    ) {
                        JsText(
                            text = if (keyConfigured) "已配置" else "未设置",
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = if (keyConfigured) FontWeight.SemiBold else FontWeight.Bold,
                                color = if (keyConfigured) JsColors.InkSecondary else JsColors.InkPrimary,
                            ),
                        )
                    }
                    AnimatedVisibility(
                        visible = state.settingsKeyOpen,
                        enter = accordionEnter,
                        exit = accordionExit,
                        label = "settingsKeyAccordion",
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ConcreteTextField(
                                value = state.draftApiKey,
                                onValueChange = vm::editDraftApiKey,
                                placeholder = "输入你的 TMDB API Key",
                                mono = true,
                                secure = true,
                                onImeAction = vm::saveSettings,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SolidPrimaryButton(
                                    text = "保存",
                                    onClick = vm::saveSettings,
                                    contentPadding = PaddingValues(vertical = 11.dp),
                                    modifier = Modifier.weight(1f),
                                )
                                SolidConcreteButton(
                                    text = "收起",
                                    onClick = vm::toggleSettingsKeyEditor,
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 11.dp),
                                )
                            }
                        }
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(JsColors.LineHair))
                }

                // Row 2: Custom Proxy Host
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsRow(
                        title = "自定义代理",
                        onClick = vm::toggleSettingsProxyEditor,
                    ) {
                        JsText(
                            text = proxyLabel,
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = JsColors.InkTertiary,
                                textAlign = TextAlign.End,
                            ),
                            maxLines = 1,
                        )
                    }
                    AnimatedVisibility(
                        visible = state.settingsProxyOpen,
                        enter = accordionEnter,
                        exit = accordionExit,
                        label = "settingsProxyAccordion",
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ConcreteTextField(
                                value = state.draftProxyHost,
                                onValueChange = vm::editDraftProxyHost,
                                placeholder = "留空则直连官方（配合系统代理）",
                                onImeAction = vm::saveSettings,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SolidPrimaryButton(
                                    text = "保存",
                                    onClick = vm::saveSettings,
                                    contentPadding = PaddingValues(vertical = 11.dp),
                                    modifier = Modifier.weight(1f),
                                )
                                SolidConcreteButton(
                                    text = "收起",
                                    onClick = vm::toggleSettingsProxyEditor,
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 11.dp),
                                )
                            }
                        }
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(JsColors.LineHair))
                }

                // Row 3: Export Local JSON Backup
                SettingsRow(
                    title = "导出 JSON 备份",
                    onClick = vm::startExportJson,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        JsText(
                            text = if (state.exportingJson) "导出中..." else "${state.movies.size} 部",
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = JsColors.InkTertiary,
                                fontFeatureSettings = "tnum",
                            ),
                        )
                        IconArrowRight(JsColors.InkTertiary)
                    }
                }
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(JsColors.LineHair))

                // Row 4: Import Local JSON Backup
                SettingsRow(
                    title = "导入 JSON 备份",
                    onClick = vm::startImportJson,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (state.importingJson) {
                            JsText(
                                text = "读取中...",
                                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = JsColors.InkTertiary),
                            )
                        }
                        IconArrowRight(JsColors.InkTertiary)
                    }
                }
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(JsColors.LineHair))

                // Row 5: Version & Update Check
                SettingsRow(
                    title = "版本",
                    onClick = vm::tapVersionRow,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        when {
                            state.updateHasNew -> {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(JsColors.Accent),
                                )
                                JsText(
                                    text = "新版本 ${state.updateInfo.versionName}",
                                    style = TextStyle(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = JsColors.InkPrimary,
                                        fontFeatureSettings = "tnum",
                                    ),
                                )
                            }
                            state.updateChecking && state.updateManualCheck -> {
                                JsText(
                                    text = "检查中...",
                                    style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = JsColors.InkTertiary),
                                )
                            }
                            state.updateHint.isNotEmpty() -> {
                                JsText(
                                    text = state.updateHint,
                                    style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = JsColors.InkPrimary),
                                )
                            }
                            else -> {
                                JsText(
                                    text = BuildConfig.VERSION_NAME,
                                    style = TextStyle(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = JsColors.InkTertiary,
                                        fontFeatureSettings = "tnum",
                                    ),
                                )
                            }
                        }
                    }
                }

                // Subtle TMDB Attribution
                Column(
                    modifier = Modifier.padding(top = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    JsText(
                        text = "本应用使用 TMDB API，但未获得 TMDB 的认可或认证。",
                        style = TextStyle(fontSize = 11.5.sp, lineHeight = 17.5.sp, fontWeight = FontWeight.Medium, color = JsColors.InkMuted),
                    )
                    JsText(
                        text = "This product uses the TMDB API but is not endorsed or certified by TMDB.",
                        style = TextStyle(fontSize = 11.5.sp, lineHeight = 17.5.sp, fontWeight = FontWeight.Medium, color = JsColors.InkMuted),
                    )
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

@Composable
private fun SettingsRow(
    title: String,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed = interaction.collectIsPressedAsState().value
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .background(if (pressed) JsColors.BgWell else JsColors.BgPure)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        JsText(
            text = title,
            style = TextStyle(fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = JsColors.InkPrimary),
        )
        Box(modifier = Modifier.padding(start = 12.dp)) {
            trailing()
        }
    }
}
