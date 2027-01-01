package com.de5des.justseen

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.de5des.justseen.model.Screen
import com.de5des.justseen.ui.HapticKind
import com.de5des.justseen.ui.JustSeenViewModel
import com.de5des.justseen.ui.UiEffect
import com.de5des.justseen.ui.components.ConfirmDeleteModal
import com.de5des.justseen.ui.components.UpdateModal
import com.de5des.justseen.ui.screens.DetailScreen
import com.de5des.justseen.ui.screens.EditorScreen
import com.de5des.justseen.ui.screens.HomeScreen
import com.de5des.justseen.ui.screens.ReportPickerScreen
import com.de5des.justseen.ui.screens.ReportScreen
import com.de5des.justseen.ui.screens.SearchScreen
import com.de5des.justseen.ui.screens.SettingsScreen
import com.de5des.justseen.ui.theme.JsColors
import java.io.File

class MainActivity : ComponentActivity() {
    private val viewModel: JustSeenViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )

        setupCoilImageLoader()

        setContent {
            JustSeenRoot(
                vm = viewModel,
                onHaptic = ::performHaptic,
                onShareBackup = { file ->
                    runCatching {
                        startActivity(viewModel.backupManager.buildShareIntent(file))
                    }
                },
                onOpenUrl = { url ->
                    if (url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)) {
                        runCatching {
                            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }
                    }
                },
            )
        }
    }

    private fun setupCoilImageLoader() {
        val loader = ImageLoader.Builder(applicationContext)
            .memoryCache {
                MemoryCache.Builder(applicationContext)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "coil_posters"))
                    .maxSizeBytes(256L * 1024L * 1024L)
                    .build()
            }
            .allowRgb565(true)
            .respectCacheHeaders(false)
            .build()
        Coil.setImageLoader(loader)
    }

    private fun performHaptic(kind: HapticKind) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (!vibrator.hasVibrator()) return
            val effect = when (kind) {
                HapticKind.Light -> VibrationEffect.createOneShot(12L, 65)
                HapticKind.Select -> VibrationEffect.createOneShot(15L, 90)
                HapticKind.Medium -> VibrationEffect.createOneShot(24L, 140)
                HapticKind.Success -> VibrationEffect.createWaveform(longArrayOf(0L, 14L, 35L, 20L), intArrayOf(0, 90, 0, 150), -1)
                HapticKind.Warning -> VibrationEffect.createWaveform(longArrayOf(0L, 22L, 45L, 22L), intArrayOf(0, 130, 0, 130), -1)
                HapticKind.Error -> VibrationEffect.createWaveform(longArrayOf(0L, 30L, 40L, 30L), intArrayOf(0, 180, 0, 180), -1)
            }
            vibrator.vibrate(effect)
        }
    }
}

@Composable
private fun JustSeenRoot(
    vm: JustSeenViewModel,
    onHaptic: (HapticKind) -> Unit,
    onShareBackup: (File) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val state by vm.state.collectAsState()
    val homeGridState = rememberLazyGridState()
    val homeTimelineState = rememberLazyListState()
    val keyboard = LocalSoftwareKeyboardController.current

    val backupPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        vm.onBackupFilePicked(uri)
    }

    LaunchedEffect(vm) {
        vm.effects.collect { effect ->
            when (effect) {
                is UiEffect.Haptic -> onHaptic(effect.kind)
                is UiEffect.ShareBackupFile -> onShareBackup(effect.file)
                UiEffect.PickBackupFile -> backupPickerLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                is UiEffect.OpenExternalUrl -> onOpenUrl(effect.url)
                UiEffect.ScrollHomeTop -> {
                    if (vm.state.value.config.viewMode == "grid") {
                        homeGridState.animateScrollToItem(0)
                    } else {
                        homeTimelineState.animateScrollToItem(0)
                    }
                }
                UiEffect.HideKeyboard -> keyboard?.hide()
            }
        }
    }

    val interceptBack = state.screen != Screen.Home || state.updateModalOpen || state.confirmDeleteTarget != null
    BackHandler(enabled = interceptBack) {
        vm.handleHardwareBack()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(JsColors.BgPure),
    ) {
        // Keep Home always mounted underneath so returning from Detail/Search preserves exact scroll position
        HomeScreen(
            state = state,
            vm = vm,
            gridState = homeGridState,
            timelineState = homeTimelineState,
        )

        if (state.screen != Screen.Home) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(JsColors.BgPure)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                when (val scr = state.screen) {
                    Screen.Home -> Unit
                    Screen.Search -> SearchScreen(state = state, vm = vm)
                    is Screen.Detail -> DetailScreen(
                        state = state,
                        mediaType = scr.mediaType,
                        tmdbId = scr.tmdbId,
                        vm = vm,
                    )
                    Screen.Editor -> EditorScreen(state = state, vm = vm)
                    Screen.Report -> ReportScreen(state = state, vm = vm)
                    Screen.ReportPicker -> ReportPickerScreen(state = state, vm = vm)
                    Screen.Settings -> SettingsScreen(state = state, vm = vm)
                }
            }
        }

        if (state.updateModalOpen) {
            UpdateModal(
                info = state.updateInfo,
                onClose = vm::closeUpdateModal,
                onDownload = vm::openUpdateDownload,
                onIgnore = vm::ignoreCurrentUpdate,
            )
        }

        if (state.confirmDeleteTarget != null) {
            ConfirmDeleteModal(
                onDismiss = vm::cancelDeleteMovie,
                onConfirm = vm::confirmDeleteMovie,
            )
        }
    }
}
