package com.de5des.justseen.ui.image

import android.content.Context
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.isSpecified
import coil.imageLoader
import coil.memory.MemoryCache
import coil.request.ErrorResult
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Precision
import coil.size.Size
import kotlinx.coroutines.flow.distinctUntilChanged
import java.io.File
import java.net.URI
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

/**
 * Process-level non-blocking local poster existence cache.
 * Records existence results discovered on Coil's IO threads so the UI thread executes
 * zero File.exists() / File.length() syscalls during 120fps scrolling.
 */
object LocalPosterExistsCache {
    private val cache = ConcurrentHashMap<String, Boolean>(256)

    fun get(path: String): Boolean? = cache[path]

    fun mark(path: String, exists: Boolean) {
        if (path.isNotEmpty()) {
            cache[path] = exists
        }
    }

    fun isKnownMissing(path: String): Boolean = cache[path] == false

    fun clear() {
        cache.clear()
    }
}

/**
 * Pure local path extraction with zero filesystem syscalls.
 * Returns null for blank strings, HTTP(S) URLs, or Android content:// URIs.
 */
fun resolveLocalPosterPath(uri: String): String? {
    if (uri.isBlank()) return null
    if (uri.startsWith("http://", ignoreCase = true) ||
        uri.startsWith("https://", ignoreCase = true) ||
        uri.startsWith("content://", ignoreCase = true)
    ) {
        return null
    }
    if (uri.startsWith("file://")) {
        return if ('%' in uri) {
            runCatching { URI(uri).path }.getOrNull() ?: uri.removePrefix("file://")
        } else {
            uri.removePrefix("file://")
        }
    }
    return if (uri.startsWith("/")) uri else null
}

/**
 * Resolves a poster URI to a Coil model without performing any UI-thread File.exists() syscall.
 * Local paths are handed to Coil as File instances (decoded on IO dispatcher), falling back
 * to [fallbackUri] if a prior IO decode already confirmed the file is missing.
 */
fun resolvePosterModel(uri: String, fallbackUri: String? = null): Any {
    val localPath = resolveLocalPosterPath(uri) ?: return uri
    if (LocalPosterExistsCache.isKnownMissing(localPath) && !fallbackUri.isNullOrEmpty()) {
        return fallbackUri
    }
    return File(localPath)
}

/**
 * Stable canonical memory cache key shared across Home grid, Detail placeholder, Picker, and Search.
 */
fun posterCacheKey(entryKey: String, tier: String): String = "poster_${entryKey}_$tier"

/**
 * Computes exact width (in dp) for a single grid poster tile.
 */
fun computeGridTileWidthDp(
    screenWidthDp: Float,
    horizontalPaddingDp: Float = 14f,
    spacingDp: Float = 6f,
    columns: Int = 3,
): Float {
    val safeCols = columns.coerceAtLeast(1)
    val available = (screenWidthDp - horizontalPaddingDp * 2f - spacingDp * (safeCols - 1)).coerceAtLeast(36f)
    return available / safeCols.toFloat()
}

/**
 * Computes exact downsampled pixel dimensions for Coil's Size(widthPx, heightPx).
 * Returns null if dimensions or density are unspecified / non-positive.
 */
fun computePosterPixelSize(
    targetWidthDp: Float,
    targetHeightDp: Float,
    density: Float,
    maxDimensionPx: Int = 1200,
): Pair<Int, Int>? {
    if (targetWidthDp <= 0f || targetHeightDp <= 0f || density <= 0f) return null
    val w = (targetWidthDp * density).roundToInt().coerceIn(32, maxDimensionPx)
    val h = (targetHeightDp * density).roundToInt().coerceIn(48, maxDimensionPx)
    return w to h
}

fun computePosterPixelSize(
    targetWidthDp: Dp,
    targetHeightDp: Dp,
    density: Density,
    maxDimensionPx: Int = 1200,
): Pair<Int, Int>? {
    if (!targetWidthDp.isSpecified || !targetHeightDp.isSpecified) return null
    return computePosterPixelSize(targetWidthDp.value, targetHeightDp.value, density.density, maxDimensionPx)
}

/**
 * Builds an optimized Coil ImageRequest with:
 * - Zero UI-thread File.exists() syscalls
 * - Exact tile pixel downsampling when widthPx/heightPx > 0
 * - Hardware Bitmaps enabled (GPU-resident textures on API 26+)
 * - 120ms gentle crossfade on disk/network decode (Coil automatically skips crossfade on MEMORY_CACHE hits -> 0ms instant)
 * - Stable memoryCacheKey & optional placeholderMemoryCacheKey
 */
fun buildPosterRequest(
    context: Context,
    uri: String,
    widthPx: Int = 0,
    heightPx: Int = 0,
    cacheKey: String? = null,
    placeholderCacheKey: String? = null,
    fallbackUri: String? = null,
    crossfadeMs: Int = 120,
): ImageRequest {
    val model = resolvePosterModel(uri, fallbackUri)
    val builder = ImageRequest.Builder(context)
        .data(model)
        .allowHardware(true)

    if (widthPx > 0 && heightPx > 0) {
        builder
            .size(Size(widthPx, heightPx))
            .precision(Precision.INEXACT)
    }

    if (crossfadeMs > 0) {
        builder.crossfade(crossfadeMs)
    } else {
        builder.crossfade(false)
    }

    if (!cacheKey.isNullOrEmpty()) {
        builder.memoryCacheKey(cacheKey)
    }
    if (!placeholderCacheKey.isNullOrEmpty()) {
        builder.placeholderMemoryCacheKey(placeholderCacheKey)
    }

    if (model is File) {
        val path = model.path
        if (LocalPosterExistsCache.get(path) == null) {
            builder.listener(
                object : ImageRequest.Listener {
                    override fun onSuccess(request: ImageRequest, result: SuccessResult) {
                        LocalPosterExistsCache.mark(path, true)
                    }

                    override fun onError(request: ImageRequest, result: ErrorResult) {
                        LocalPosterExistsCache.mark(path, false)
                    }
                },
            )
        }
    }

    return builder.build()
}

/**
 * Pure directional prefetch window calculator for LazyGrid / LazyColumn.
 * Prefetches [aheadCount] items immediately ahead of the viewport in the active scroll direction.
 */
fun computePrefetchRange(
    firstVisible: Int,
    visibleCount: Int,
    totalCount: Int,
    scrollingForward: Boolean,
    aheadCount: Int = 18,
): IntRange {
    if (totalCount <= 0 || aheadCount <= 0) return IntRange.EMPTY
    val fv = firstVisible.coerceIn(0, totalCount - 1)
    val vc = visibleCount.coerceAtLeast(0)
    return if (scrollingForward) {
        val start = fv + vc
        if (start >= totalCount) {
            IntRange.EMPTY
        } else {
            val end = (start + aheadCount - 1).coerceAtMost(totalCount - 1)
            start..end
        }
    } else {
        val end = fv - 1
        if (end < 0) {
            IntRange.EMPTY
        } else {
            val start = (end - aheadCount + 1).coerceAtLeast(0)
            start..end
        }
    }
}

/**
 * Direction-aware poster prefetcher for LazyVerticalGrid.
 * Pre-decodes 15-18 upcoming posters into Coil's memory cache ahead of scroll direction.
 */
@Composable
fun <T> LazyGridPosterPrefetcher(
    gridState: LazyGridState,
    items: List<T>,
    uriOf: (T) -> String,
    cacheKeyOf: (T) -> String?,
    widthPx: Int,
    heightPx: Int,
    aheadCount: Int = 18,
) {
    if (items.isEmpty() || widthPx <= 0 || heightPx <= 0) return
    val context = LocalContext.current

    LaunchedEffect(gridState, items, widthPx, heightPx, aheadCount) {
        val imageLoader = context.imageLoader
        val recentQueue = ArrayDeque<String>(64)
        val recentSet = HashSet<String>(64)
        var prevFirstVisible = gridState.firstVisibleItemIndex

        snapshotFlow {
            val layout = gridState.layoutInfo
            gridState.firstVisibleItemIndex to layout.visibleItemsInfo.size
        }
            .distinctUntilChanged()
            .collect { (firstVis, visCount) ->
                val scrollingForward = firstVis >= prevFirstVisible
                prevFirstVisible = firstVis
                val range = computePrefetchRange(
                    firstVisible = firstVis,
                    visibleCount = visCount,
                    totalCount = items.size,
                    scrollingForward = scrollingForward,
                    aheadCount = aheadCount,
                )
                if (range.isEmpty()) return@collect

                val memCache = imageLoader.memoryCache
                for (i in range) {
                    val item = items[i]
                    val uri = uriOf(item)
                    if (uri.isEmpty()) continue
                    val ck = cacheKeyOf(item)
                    val token = ck ?: uri
                    if (token in recentSet) continue
                    if (ck != null && memCache?.get(MemoryCache.Key(ck)) != null) {
                        rememberPrefetchToken(recentQueue, recentSet, token)
                        continue
                    }
                    rememberPrefetchToken(recentQueue, recentSet, token)
                    imageLoader.enqueue(
                        buildPosterRequest(
                            context = context,
                            uri = uri,
                            widthPx = widthPx,
                            heightPx = heightPx,
                            cacheKey = ck,
                            crossfadeMs = 0,
                        ),
                    )
                }
            }
    }
}

/**
 * Direction-aware poster prefetcher for LazyColumn.
 */
@Composable
fun <T> LazyListPosterPrefetcher(
    listState: LazyListState,
    items: List<T>,
    uriOf: (T) -> String,
    cacheKeyOf: (T) -> String?,
    widthPx: Int,
    heightPx: Int,
    aheadCount: Int = 15,
) {
    if (items.isEmpty() || widthPx <= 0 || heightPx <= 0) return
    val context = LocalContext.current

    LaunchedEffect(listState, items, widthPx, heightPx, aheadCount) {
        val imageLoader = context.imageLoader
        val recentQueue = ArrayDeque<String>(64)
        val recentSet = HashSet<String>(64)
        var prevFirstVisible = listState.firstVisibleItemIndex

        snapshotFlow {
            val layout = listState.layoutInfo
            listState.firstVisibleItemIndex to layout.visibleItemsInfo.size
        }
            .distinctUntilChanged()
            .collect { (firstVis, visCount) ->
                val scrollingForward = firstVis >= prevFirstVisible
                prevFirstVisible = firstVis
                val range = computePrefetchRange(
                    firstVisible = firstVis,
                    visibleCount = visCount,
                    totalCount = items.size,
                    scrollingForward = scrollingForward,
                    aheadCount = aheadCount,
                )
                if (range.isEmpty()) return@collect

                val memCache = imageLoader.memoryCache
                for (i in range) {
                    val item = items[i]
                    val uri = uriOf(item)
                    if (uri.isEmpty()) continue
                    val ck = cacheKeyOf(item)
                    val token = ck ?: uri
                    if (token in recentSet) continue
                    if (ck != null && memCache?.get(MemoryCache.Key(ck)) != null) {
                        rememberPrefetchToken(recentQueue, recentSet, token)
                        continue
                    }
                    rememberPrefetchToken(recentQueue, recentSet, token)
                    imageLoader.enqueue(
                        buildPosterRequest(
                            context = context,
                            uri = uri,
                            widthPx = widthPx,
                            heightPx = heightPx,
                            cacheKey = ck,
                            crossfadeMs = 0,
                        ),
                    )
                }
            }
    }
}

private fun rememberPrefetchToken(
    queue: ArrayDeque<String>,
    set: HashSet<String>,
    token: String,
    maxEntries: Int = 64,
) {
    if (set.add(token)) {
        queue.addLast(token)
        while (queue.size > maxEntries) {
            val evicted = queue.removeFirst()
            set.remove(evicted)
        }
    }
}
