package com.de5des.justseen

import com.de5des.justseen.ui.components.computeGridScrollMetrics
import com.de5des.justseen.ui.components.computeListScrollMetrics
import com.de5des.justseen.ui.image.LocalPosterExistsCache
import com.de5des.justseen.ui.image.computeGridTileWidthDp
import com.de5des.justseen.ui.image.computePosterPixelSize
import com.de5des.justseen.ui.image.computePrefetchRange
import com.de5des.justseen.ui.image.posterCacheKey
import com.de5des.justseen.ui.image.resolveLocalPosterPath
import com.de5des.justseen.ui.image.resolvePosterModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PosterScrubberPerfTest {

    @After
    fun tearDown() {
        LocalPosterExistsCache.clear()
    }

    @Test
    fun computePrefetchRange_handlesForwardBackwardAndBoundaries() {
        // Forward from top of 900-item poster wall
        assertEquals(
            12..29,
            computePrefetchRange(
                firstVisible = 0,
                visibleCount = 12,
                totalCount = 900,
                scrollingForward = true,
                aheadCount = 18,
            ),
        )

        // Forward near end clamps cleanly to totalCount - 1
        assertEquals(
            95..99,
            computePrefetchRange(
                firstVisible = 85,
                visibleCount = 10,
                totalCount = 100,
                scrollingForward = true,
                aheadCount = 18,
            ),
        )

        // Forward already at bottom returns empty
        assertTrue(
            computePrefetchRange(
                firstVisible = 90,
                visibleCount = 10,
                totalCount = 100,
                scrollingForward = true,
                aheadCount = 18,
            ).isEmpty(),
        )

        // Backward from middle
        assertEquals(
            12..29,
            computePrefetchRange(
                firstVisible = 30,
                visibleCount = 12,
                totalCount = 900,
                scrollingForward = false,
                aheadCount = 18,
            ),
        )

        // Backward near top clamps to 0
        assertEquals(
            0..4,
            computePrefetchRange(
                firstVisible = 5,
                visibleCount = 12,
                totalCount = 900,
                scrollingForward = false,
                aheadCount = 18,
            ),
        )

        // Backward already at index 0 returns empty
        assertTrue(
            computePrefetchRange(
                firstVisible = 0,
                visibleCount = 12,
                totalCount = 900,
                scrollingForward = false,
                aheadCount = 18,
            ).isEmpty(),
        )

        // Empty list / zero aheadCount / out-of-bounds firstVisible
        assertTrue(computePrefetchRange(0, 10, 0, true, 18).isEmpty())
        assertTrue(computePrefetchRange(0, 10, 100, true, 0).isEmpty())
        assertEquals(
            0..4,
            computePrefetchRange(firstVisible = 500, visibleCount = 10, totalCount = 6, scrollingForward = false, aheadCount = 18),
        )
    }

    @Test
    fun computeGridScrollMetrics_respectsThresholdAndExactRatio() {
        // 300 rows (900 items, 3 cols), each row 500px + 18px spacing = 518px; viewport 2000px
        val top = computeGridScrollMetrics(
            totalItems = 900,
            columns = 3,
            firstVisibleItemIndex = 0,
            firstVisibleItemScrollOffset = 0,
            visibleHeightsSum = 12 * 500,
            visibleCount = 12,
            mainAxisItemSpacing = 18,
            beforeContentPadding = 18,
            afterContentPadding = 54,
            viewportHeight = 2000,
            thresholdPx = 72f,
        )
        assertTrue(top.scrollable)
        assertEquals(0f, top.ratio, 0.0001f)

        // Halfway down: estTotalH = 518 * 300 + 72 = 155472, maxScroll = 153472
        // firstRow = 150 -> curScroll = 150 * 518 = 77700 -> ratio = 77700 / 153472 ~= 0.50628
        val mid = computeGridScrollMetrics(
            totalItems = 900,
            columns = 3,
            firstVisibleItemIndex = 450,
            firstVisibleItemScrollOffset = 0,
            visibleHeightsSum = 12 * 500,
            visibleCount = 12,
            mainAxisItemSpacing = 18,
            beforeContentPadding = 18,
            afterContentPadding = 54,
            viewportHeight = 2000,
            thresholdPx = 72f,
        )
        assertTrue(mid.scrollable)
        assertEquals(77700f / 153472f, mid.ratio, 0.001f)

        // Non-scrollable when maxScroll <= 24dp thresholdPx (e.g. 72px)
        val shortGrid = computeGridScrollMetrics(
            totalItems = 9,
            columns = 3,
            firstVisibleItemIndex = 0,
            firstVisibleItemScrollOffset = 0,
            visibleHeightsSum = 9 * 400,
            visibleCount = 9,
            mainAxisItemSpacing = 10,
            beforeContentPadding = 0,
            afterContentPadding = 0,
            viewportHeight = 1200, // estTotalH = 3 * 410 = 1230, maxScroll = 30 <= 72
            thresholdPx = 72f,
        )
        assertFalse(shortGrid.scrollable)
        assertEquals(0f, shortGrid.ratio, 0.0001f)

        // Partial last row (10 items -> 4 rows) makes it scrollable
        val partialRow = computeGridScrollMetrics(
            totalItems = 10,
            columns = 3,
            firstVisibleItemIndex = 0,
            firstVisibleItemScrollOffset = 0,
            visibleHeightsSum = 9 * 400,
            visibleCount = 9,
            mainAxisItemSpacing = 10,
            beforeContentPadding = 0,
            afterContentPadding = 0,
            viewportHeight = 1200, // estTotalH = 4 * 410 = 1640, maxScroll = 440 > 72
            thresholdPx = 72f,
        )
        assertTrue(partialRow.scrollable)

        // Empty list
        val empty = computeGridScrollMetrics(0, 3, 0, 0, 0, 0, 0, 0, 0, 2000, 72f)
        assertFalse(empty.scrollable)
    }

    @Test
    fun computeListScrollMetrics_respectsThresholdAndClamping() {
        // 100 items x 250px = 25000px, viewport 2000px, maxScroll = 23000px
        val mid = computeListScrollMetrics(
            totalItems = 100,
            firstVisibleItemIndex = 46,
            firstVisibleItemScrollOffset = 0,
            visibleSizesSum = 8 * 250,
            visibleCount = 8,
            beforeContentPadding = 0,
            afterContentPadding = 0,
            viewportHeight = 2000,
            thresholdPx = 72f,
        )
        assertTrue(mid.scrollable)
        assertEquals(0.5f, mid.ratio, 0.0001f)

        // Overshoot clamps cleanly to 1f
        val end = computeListScrollMetrics(
            totalItems = 100,
            firstVisibleItemIndex = 99,
            firstVisibleItemScrollOffset = 200,
            visibleSizesSum = 8 * 250,
            visibleCount = 8,
            beforeContentPadding = 0,
            afterContentPadding = 0,
            viewportHeight = 2000,
            thresholdPx = 72f,
        )
        assertTrue(end.scrollable)
        assertEquals(1f, end.ratio, 0.0001f)

        // Below 24dp threshold hides scrubber
        val shortList = computeListScrollMetrics(
            totalItems = 5,
            firstVisibleItemIndex = 0,
            firstVisibleItemScrollOffset = 0,
            visibleSizesSum = 5 * 200,
            visibleCount = 5,
            beforeContentPadding = 0,
            afterContentPadding = 0,
            viewportHeight = 950, // maxScroll = 50 <= 72
            thresholdPx = 72f,
        )
        assertFalse(shortList.scrollable)
        assertEquals(0f, shortList.ratio, 0.0001f)

        // Empty list
        assertFalse(computeListScrollMetrics(0, 0, 0, 0, 0, 0, 0, 1000, 72f).scrollable)
    }

    @Test
    fun posterDownsampling_and_cacheKeys_and_nonBlockingLocalResolution() {
        // 412dp screen (typical modern Android / OnePlus), 14dp side padding, 6dp gaps, 3 columns
        // (412 - 28 - 12) / 3 = 372 / 3 = 124dp -> 124 x 186dp; at 3.0 density = 372 x 558px
        val tileW = computeGridTileWidthDp(412f, horizontalPaddingDp = 14f, spacingDp = 6f, columns = 3)
        assertEquals(124f, tileW, 0.01f)

        val px = computePosterPixelSize(tileW, tileW * 1.5f, density = 3.0f)
        assertEquals(372 to 558, px)

        // Invalid dimensions return null
        assertNull(computePosterPixelSize(0f, 100f, 3.0f))
        assertNull(computePosterPixelSize(100f, -1f, 3.0f))
        assertNull(computePosterPixelSize(100f, 150f, 0f))

        // Canonical cache keys
        assertEquals("poster_movie_278_grid", posterCacheKey("movie_278", "grid"))
        assertEquals("poster_tv_1396_timeline", posterCacheKey("tv_1396", "timeline"))

        // Pure local path resolution (no File.exists() syscall)
        assertNull(resolveLocalPosterPath(""))
        assertNull(resolveLocalPosterPath("https://image.tmdb.org/t/p/w500/abc.jpg"))
        assertNull(resolveLocalPosterPath("content://media/external/images/1"))
        assertEquals(
            "/data/user/0/com.de5des.justseen/files/posters/p1.jpg",
            resolveLocalPosterPath("file:///data/user/0/com.de5des.justseen/files/posters/p1.jpg"),
        )
        assertEquals(
            "/data/user/0/com.de5des.justseen/files/posters/my poster.jpg",
            resolveLocalPosterPath("file:///data/user/0/com.de5des.justseen/files/posters/my%20poster.jpg"),
        )

        // Model resolution uses File directly without blocking, and falls back once cache marks missing
        val localUri = "file:///nonexistent/path/poster_1.jpg"
        val fallback = "https://image.tmdb.org/t/p/w500/p1.jpg"
        val firstModel = resolvePosterModel(localUri, fallback)
        assertTrue(firstModel is File)
        assertEquals("/nonexistent/path/poster_1.jpg", (firstModel as File).path)

        LocalPosterExistsCache.mark("/nonexistent/path/poster_1.jpg", false)
        assertEquals(fallback, resolvePosterModel(localUri, fallback))

        LocalPosterExistsCache.mark("/nonexistent/path/poster_1.jpg", true)
        assertTrue(resolvePosterModel(localUri, fallback) is File)
    }
}
