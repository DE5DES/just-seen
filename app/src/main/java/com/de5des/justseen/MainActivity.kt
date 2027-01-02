package com.de5des.justseen

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridPrefetchStrategy
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import coil.Coil
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.de5des.justseen.model.Screen
import com.de5des.justseen.ui.AppUiState
import com.de5des.justseen.ui.HapticKind
import com.de5des.justseen.ui.JustSeenViewModel
import com.de5des.justseen.ui.UiEffect
import com.de5des.justseen.ui.components.ConfirmDeleteModal
import com.de5des.justseen.ui.components.UpdateModal
import com.de5des.justseen.ui.motion.JsMotion
import com.de5des.justseen.ui.motion.LocalReducedMotion
import com.de5des.justseen.ui.motion.computePredictiveBackVisuals
import com.de5des.justseen.ui.motion.shouldEngagePredictiveBack
import com.de5des.justseen.ui.screens.DetailScreen
import com.de5des.justseen.ui.screens.EditorScreen
import com.de5des.justseen.ui.screens.HomeScreen
import com.de5des.justseen.ui.screens.ReportPickerScreen
import com.de5des.justseen.ui.screens.ReportScreen
import com.de5des.justseen.ui.screens.SearchScreen
import com.de5des.justseen.ui.screens.SettingsScreen
import com.de5des.justseen.ui.theme.JsColors
import com.de5des.justseen.ui.theme.JustSeenMotionProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    private val viewModel: JustSeenViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )

        // Yield to Application-level ImageLoaderFactory (e.g. JustSeenApp) when present
        if (application !is ImageLoaderFactory) {
            setupCoilImageLoader()
        }

        setContent {
            JustSeenMotionProvider {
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
            .allowHardware(true)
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
            val effect = buildHapticEffect(vibrator, kind)
            vibrator.vibrate(effect)
        }
    }

    private fun buildHapticEffect(vibrator: Vibrator, kind: HapticKind): VibrationEffect {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val primitiveEffect = buildPrimitiveHapticEffect(vibrator, kind)
            if (primitiveEffect != null) return primitiveEffect
        }
        return when (kind) {
            HapticKind.Light -> VibrationEffect.createOneShot(12L, 65)
            HapticKind.Select -> VibrationEffect.createOneShot(15L, 90)
            HapticKind.Medium -> VibrationEffect.createOneShot(24L, 140)
            HapticKind.Success -> VibrationEffect.createWaveform(longArrayOf(0L, 14L, 35L, 20L), intArrayOf(0, 90, 0, 150), -1)
            HapticKind.Warning -> VibrationEffect.createWaveform(longArrayOf(0L, 22L, 45L, 22L), intArrayOf(0, 130, 0, 130), -1)
            HapticKind.Error -> VibrationEffect.createWaveform(longArrayOf(0L, 30L, 40L, 30L), intArrayOf(0, 180, 0, 180), -1)
        }
    }

    private fun buildPrimitiveHapticEffect(vibrator: Vibrator, kind: HapticKind): VibrationEffect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return when (kind) {
            HapticKind.Light -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)
                ) {
                    VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.65f)
                        .compose()
                } else if (vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK)) {
                    VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.45f)
                        .compose()
                } else {
                    null
                }
            }
            HapticKind.Select -> {
                if (vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK)) {
                    VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.72f)
                        .compose()
                } else {
                    null
                }
            }
            HapticKind.Medium -> {
                if (vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK)) {
                    VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.85f)
                        .compose()
                } else {
                    null
                }
            }
            HapticKind.Success -> {
                if (vibrator.areAllPrimitivesSupported(
                        VibrationEffect.Composition.PRIMITIVE_TICK,
                        VibrationEffect.Composition.PRIMITIVE_CLICK,
                    )
                ) {
                    VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.55f)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.90f, 45)
                        .compose()
                } else {
                    null
                }
            }
            HapticKind.Warning -> {
                if (vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK)) {
                    VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.75f)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.75f, 55)
                        .compose()
                } else {
                    null
                }
            }
            HapticKind.Error -> {
                if (vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK)) {
                    VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1.0f)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1.0f, 45)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.85f, 45)
                        .compose()
                } else {
                    null
                }
            }
        }
    }
}

private fun isPopTransition(
    from: Screen,
    to: Screen,
    targetRematchActive: Boolean,
    wasRematchActive: Boolean,
): Boolean = when {
    to == Screen.Home -> true
    from == Screen.Home -> false
    from is Screen.Detail && to == Screen.Search -> true
    from == Screen.Search && to is Screen.Detail -> wasRematchActive
    from == Screen.Editor && to == Screen.Search -> !targetRematchActive
    from == Screen.Editor && to is Screen.Detail -> true
    from == Screen.ReportPicker && to == Screen.Report -> true
    else -> false
}

private fun backWillRevealHome(state: AppUiState): Boolean = when (state.screen) {
    Screen.Home -> false
    Screen.Search -> !state.rematchActive
    is Screen.Detail -> !state.detailFromSearch
    Screen.Editor -> false
    Screen.Report -> !state.reportPeriodOpen
    Screen.ReportPicker -> false
    Screen.Settings -> true
}

@Stable
private class NavTransitionBridge(initialRecess: Float) {
    val homeRecess = Animatable(initialRecess)
    val predictiveBackProgress = Animatable(0f)
    var predictiveBackActive by mutableStateOf(false)
    var predictiveBackRevealsHome by mutableStateOf(false)
    var predictiveBackOwner by mutableStateOf<Screen?>(null)
    var predictiveSwipeEdge by mutableIntStateOf(BackEventCompat.EDGE_LEFT)
    var skipNextExitTransition by mutableStateOf(false)
    var dismissedGestureScreen by mutableStateOf<Screen?>(null)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun JustSeenRoot(
    vm: JustSeenViewModel,
    onHaptic: (HapticKind) -> Unit,
    onShareBackup: (File) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val homeGridPrefetch = remember { LazyGridPrefetchStrategy(nestedPrefetchItemCount = 2) }
    val homeGridState = rememberLazyGridState(prefetchStrategy = homeGridPrefetch)
    val homeTimelineState = rememberLazyListState()
    val keyboard = LocalSoftwareKeyboardController.current
    val bridge = remember {
        NavTransitionBridge(if (vm.state.value.screen == Screen.Home) 0f else 1f)
    }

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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(JsColors.BgPure),
    ) {
        // Layer 0: Isolated HomeScreen — never collects nav/search/editor/modal/toast state (0 wasted recompositions)
        HomeLayer(
            vm = vm,
            gridState = homeGridState,
            timelineState = homeTimelineState,
            bridge = bridge,
        )

        // Layer 1: Sub-screen overlay with GPU-only push/pop and 1:1 predictive back hand-tracking
        SubScreenOverlayLayer(
            vm = vm,
            bridge = bridge,
        )

        // Layer 2: Isolated modal overlay
        ModalsOverlayLayer(vm = vm)
    }
}

@Composable
private fun HomeLayer(
    vm: JustSeenViewModel,
    gridState: LazyGridState,
    timelineState: LazyListState,
    bridge: NavTransitionBridge,
) {
    val reducedMotion = LocalReducedMotion.current

    Box(modifier = Modifier.fillMaxSize()) {
        // Scale-only graphicsLayer on HomeScreen (never sets alpha < 1f -> zero offscreen FBO / saveLayer allocation)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val revealProgress = if (bridge.predictiveBackActive && bridge.predictiveBackRevealsHome) {
                        bridge.predictiveBackProgress.value
                    } else {
                        1f - bridge.homeRecess.value
                    }
                    val vis = computePredictiveBackVisuals(revealProgress, reducedMotion)
                    scaleX = vis.scale
                    scaleY = vis.scale
                },
        ) {
            HomeScreen(
                vm = vm,
                gridState = gridState,
                timelineState = timelineState,
            )
        }

        // Single flat #000000 GPU scrim quad for Home dimming (mathematically identical to dimming alpha on OLED black, 0 saveLayer cost)
        // Also acts as an opaque pure-black backing during sub-screen -> sub-screen predictive back so Home never bleeds through.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = when {
                        bridge.predictiveBackActive && !bridge.predictiveBackRevealsHome -> 1f
                        bridge.predictiveBackActive && bridge.predictiveBackRevealsHome ->
                            computePredictiveBackVisuals(bridge.predictiveBackProgress.value, reducedMotion).dimAlpha
                        bridge.homeRecess.value <= 0.001f -> 0f
                        else -> computePredictiveBackVisuals(1f - bridge.homeRecess.value, reducedMotion).dimAlpha
                    }
                }
                .background(JsColors.BgPure),
        )
    }
}

@Composable
private fun SubScreenOverlayLayer(
    vm: JustSeenViewModel,
    bridge: NavTransitionBridge,
) {
    val navState by vm.navStateFlow.collectAsState()
    val reducedMotion = LocalReducedMotion.current
    val scope = rememberCoroutineScope()
    var lastRematchActive by remember { mutableStateOf(navState.rematchActive) }

    LaunchedEffect(navState.screen, navState.rematchActive) {
        lastRematchActive = navState.rematchActive
    }

    LaunchedEffect(navState.screen, reducedMotion) {
        val wasGestureCommit = bridge.skipNextExitTransition
        if (bridge.dismissedGestureScreen == navState.screen) {
            bridge.dismissedGestureScreen = null
        }
        if (navState.screen == Screen.Home) {
            if (wasGestureCommit) {
                bridge.homeRecess.snapTo(0f)
            } else {
                bridge.homeRecess.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = if (reducedMotion) JsMotion.DUR_REDUCED_FADE else JsMotion.DUR_NAV_EXIT,
                        easing = JsMotion.EaseOut,
                    ),
                )
            }
        } else {
            bridge.homeRecess.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = if (reducedMotion) JsMotion.DUR_REDUCED_FADE else JsMotion.DUR_NAV_ENTER,
                    easing = JsMotion.EaseOut,
                ),
            )
        }
        // Clean up predictive back state only after the destination screen is committed in composition
        if (bridge.predictiveBackOwner != null && bridge.predictiveBackOwner != navState.screen) {
            bridge.predictiveBackProgress.snapTo(0f)
            bridge.predictiveBackActive = false
            bridge.predictiveBackRevealsHome = false
            bridge.predictiveBackOwner = null
            bridge.skipNextExitTransition = false
        }
    }

    // Predictive back gesture for sub-screens (disabled when Home or when modal/dropdown menu intercepts)
    PredictiveBackHandler(enabled = navState.screen != Screen.Home && !navState.modalOrMenuOpen) { progressFlow ->
        val snapshotState = vm.state.value
        val startScreen = snapshotState.screen
        val revealsHome = backWillRevealHome(snapshotState)
        var maxProgress = 0f
        var engagedEventCount = 0
        var engagedLiveDrag = false
        try {
            progressFlow.collect { backEvent ->
                val p = backEvent.progress.coerceIn(0f, 1f)
                if (p > maxProgress) maxProgress = p
                if (p >= JsMotion.BACK_ENGAGE_THRESHOLD) {
                    engagedEventCount += 1
                }
                if (shouldEngagePredictiveBack(maxProgress, engagedEventCount)) {
                    if (!engagedLiveDrag) {
                        engagedLiveDrag = true
                        bridge.predictiveBackOwner = startScreen
                        bridge.predictiveBackRevealsHome = revealsHome
                        bridge.predictiveBackActive = true
                    }
                    bridge.predictiveSwipeEdge = backEvent.swipeEdge
                    bridge.predictiveBackProgress.snapTo(p)
                }
            }
            if (!engagedLiveDrag) {
                // Non-gesture back OR OEM edge-swipe (e.g. ColorOS) that renders its own arrow without live drag progress:
                // hand off directly to AnimatedContent for the exact same clean symmetric pop as the top-left Back button.
                bridge.predictiveBackProgress.snapTo(0f)
                bridge.predictiveBackActive = false
                bridge.predictiveBackRevealsHome = false
                bridge.predictiveBackOwner = null
                bridge.skipNextExitTransition = false
                vm.handleHardwareBack()
            } else if (!revealsHome) {
                // Sub-screen -> sub-screen commit: hand off immediately to AnimatedContent cross-transition
                // so the next sub-screen enters smoothly without any intermediate solid-black frames.
                bridge.predictiveBackProgress.snapTo(0f)
                bridge.predictiveBackActive = false
                bridge.predictiveBackRevealsHome = false
                bridge.predictiveBackOwner = null
                bridge.skipNextExitTransition = false
                vm.handleHardwareBack()
            } else {
                // Live predictive drag to Home committed: smoothly finish exit from live gesture progress,
                // lock the departing screen at alpha=0 until disposal (zero 1-frame flash-back), then pop to Home.
                val remainFrac = (1f - bridge.predictiveBackProgress.value).coerceIn(0f, 1f)
                val finishMs = if (reducedMotion) {
                    (remainFrac * JsMotion.DUR_REDUCED_FADE).roundToInt().coerceIn(45, JsMotion.DUR_REDUCED_FADE)
                } else {
                    (remainFrac * JsMotion.DUR_NAV_EXIT).roundToInt().coerceIn(60, JsMotion.DUR_NAV_EXIT)
                }
                bridge.predictiveBackProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = finishMs, easing = JsMotion.EaseOut),
                )
                bridge.homeRecess.snapTo(0f)
                bridge.dismissedGestureScreen = startScreen
                bridge.skipNextExitTransition = true
                vm.handleHardwareBack()
            }
        } catch (_: CancellationException) {
            // Gesture cancelled mid-swipe: critically damped spring rebound back to 0f
            if (engagedLiveDrag) {
                scope.launch {
                    if (reducedMotion) {
                        bridge.predictiveBackProgress.snapTo(0f)
                    } else {
                        bridge.predictiveBackProgress.animateTo(
                            targetValue = 0f,
                            animationSpec = JsMotion.springSnappy(),
                        )
                    }
                    if (bridge.predictiveBackOwner == startScreen) {
                        bridge.predictiveBackActive = false
                        bridge.predictiveBackRevealsHome = false
                        bridge.predictiveBackOwner = null
                    }
                }
            }
        }
    }

    // Immediate back handler for modals and in-place dropdown menus (registered after PredictiveBackHandler = higher priority)
    BackHandler(enabled = navState.modalOrMenuOpen) {
        vm.handleHardwareBack()
    }

    AnimatedContent(
        targetState = navState.screen,
        contentKey = { it },
        transitionSpec = {
            val init = initialState
            val target = targetState
            val isPop = isPopTransition(
                from = init,
                to = target,
                targetRematchActive = navState.rematchActive,
                wasRematchActive = lastRematchActive,
            )
            val gestureFinished = bridge.skipNextExitTransition

            when {
                gestureFinished && target == Screen.Home -> {
                    EnterTransition.None togetherWith ExitTransition.None
                }
                gestureFinished -> {
                    val enterFade = fadeIn(
                        animationSpec = tween(
                            durationMillis = if (reducedMotion) JsMotion.DUR_REDUCED_FADE else JsMotion.DUR_FAST,
                            easing = JsMotion.EaseOut,
                        ),
                    )
                    enterFade togetherWith ExitTransition.None
                }
                reducedMotion -> {
                    val enter = if (target == Screen.Home) {
                        EnterTransition.None
                    } else {
                        fadeIn(tween(JsMotion.DUR_REDUCED_FADE, easing = JsMotion.EaseOut))
                    }
                    val exit = if (init == Screen.Home) {
                        ExitTransition.None
                    } else {
                        fadeOut(tween(JsMotion.DUR_REDUCED_FADE, easing = JsMotion.EaseOut))
                    }
                    (enter togetherWith exit).apply {
                        targetContentZIndex = if (isPop) 0f else 1f
                    }
                }
                target == Screen.Home -> {
                    val exit = slideOutHorizontally(
                        animationSpec = tween(JsMotion.DUR_NAV_EXIT, easing = JsMotion.EaseOut),
                        targetOffsetX = { fullWidth -> (fullWidth * 0.12f).roundToInt() },
                    ) + fadeOut(tween(JsMotion.DUR_NAV_EXIT, easing = JsMotion.EaseOut))
                    (EnterTransition.None togetherWith exit).apply {
                        targetContentZIndex = 0f
                    }
                }
                init == Screen.Home -> {
                    val enter = slideInHorizontally(
                        animationSpec = tween(JsMotion.DUR_NAV_ENTER, easing = JsMotion.EaseOut),
                        initialOffsetX = { fullWidth -> (fullWidth * 0.12f).roundToInt() },
                    ) + fadeIn(tween(JsMotion.DUR_NAV_ENTER, easing = JsMotion.EaseOut))
                    (enter togetherWith ExitTransition.None).apply {
                        targetContentZIndex = 1f
                    }
                }
                isPop -> {
                    // Underlying destination sub-screen stays 100% opaque while gliding in (zero Home bleed-through, zero extra saveLayer)
                    val enter = slideInHorizontally(
                        animationSpec = tween(JsMotion.DUR_NAV_EXIT, easing = JsMotion.EaseOut),
                        initialOffsetX = { fullWidth -> -(fullWidth * 0.06f).roundToInt() },
                    )
                    val exit = slideOutHorizontally(
                        animationSpec = tween(JsMotion.DUR_NAV_EXIT, easing = JsMotion.EaseOut),
                        targetOffsetX = { fullWidth -> (fullWidth * 0.12f).roundToInt() },
                    ) + fadeOut(tween(JsMotion.DUR_NAV_EXIT, easing = JsMotion.EaseOut))
                    (enter togetherWith exit).apply {
                        targetContentZIndex = 0f
                    }
                }
                else -> {
                    // Underlying source sub-screen stays 100% opaque while receding (zero Home bleed-through, zero extra saveLayer)
                    val enter = slideInHorizontally(
                        animationSpec = tween(JsMotion.DUR_NAV_ENTER, easing = JsMotion.EaseOut),
                        initialOffsetX = { fullWidth -> (fullWidth * 0.12f).roundToInt() },
                    ) + fadeIn(tween(JsMotion.DUR_NAV_ENTER, easing = JsMotion.EaseOut))
                    val exit = slideOutHorizontally(
                        animationSpec = tween(JsMotion.DUR_NAV_ENTER, easing = JsMotion.EaseOut),
                        targetOffsetX = { fullWidth -> -(fullWidth * 0.06f).roundToInt() },
                    )
                    (enter togetherWith exit).apply {
                        targetContentZIndex = 1f
                    }
                }
            }
        },
        label = "screenOverlayNav",
    ) { scr ->
        if (scr != Screen.Home) {
            DisposableEffect(scr) {
                onDispose {
                    if (bridge.dismissedGestureScreen == scr && vm.navStateFlow.value.screen != scr) {
                        bridge.dismissedGestureScreen = null
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (bridge.dismissedGestureScreen == scr && navState.screen != scr) {
                            alpha = 0f
                        } else if (bridge.predictiveBackOwner == scr && bridge.predictiveBackActive) {
                            val vis = computePredictiveBackVisuals(bridge.predictiveBackProgress.value, reducedMotion)
                            val dir = if (bridge.predictiveSwipeEdge == BackEventCompat.EDGE_RIGHT) -1f else 1f
                            translationX = dir * size.width * vis.translationFraction
                            alpha = vis.alpha
                        }
                    }
                    .background(JsColors.BgPure)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                SubScreenHost(scr = scr, vm = vm)
            }
        }
    }
}

@Composable
private fun SubScreenHost(
    scr: Screen,
    vm: JustSeenViewModel,
) {
    val state by vm.state.collectAsState()
    when (scr) {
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

@Composable
private fun ModalsOverlayLayer(vm: JustSeenViewModel) {
    val modals by vm.modalStateFlow.collectAsState()
    val reducedMotion = LocalReducedMotion.current

    AnimatedVisibility(
        visible = modals.updateModalOpen,
        enter = fadeIn(
            tween(
                durationMillis = if (reducedMotion) JsMotion.DUR_REDUCED_FADE else JsMotion.DUR_FAST,
                easing = JsMotion.EaseOut,
            ),
        ),
        exit = fadeOut(
            tween(
                durationMillis = if (reducedMotion) JsMotion.DUR_REDUCED_FADE else 140,
                easing = JsMotion.EaseOut,
            ),
        ),
        label = "updateModalVisibility",
    ) {
        UpdateModal(
            info = modals.updateInfo,
            onClose = vm::closeUpdateModal,
            onDownload = vm::openUpdateDownload,
            onIgnore = vm::ignoreCurrentUpdate,
        )
    }

    AnimatedVisibility(
        visible = modals.confirmDeleteOpen,
        enter = fadeIn(
            tween(
                durationMillis = if (reducedMotion) JsMotion.DUR_REDUCED_FADE else JsMotion.DUR_FAST,
                easing = JsMotion.EaseOut,
            ),
        ),
        exit = fadeOut(
            tween(
                durationMillis = if (reducedMotion) JsMotion.DUR_REDUCED_FADE else 140,
                easing = JsMotion.EaseOut,
            ),
        ),
        label = "confirmDeleteModalVisibility",
    ) {
        ConfirmDeleteModal(
            onDismiss = vm::cancelDeleteMovie,
            onConfirm = vm::confirmDeleteMovie,
        )
    }
}
