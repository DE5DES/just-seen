package com.de5des.justseen

import com.de5des.justseen.data.AppStorage
import com.de5des.justseen.domain.buildLibraryKeySet
import com.de5des.justseen.domain.computeReportForPeriod
import com.de5des.justseen.domain.containsCi
import com.de5des.justseen.domain.decodeAndMergeBackup
import com.de5des.justseen.domain.entryKey
import com.de5des.justseen.domain.localSearchMovies
import com.de5des.justseen.domain.movieBefore
import com.de5des.justseen.domain.resolveLocalPosterFileNoStat
import com.de5des.justseen.domain.toAsciiLower
import com.de5des.justseen.domain.visibleMovies
import com.de5des.justseen.model.AppJson
import com.de5des.justseen.model.BackupBundle
import com.de5des.justseen.model.ClockDate
import com.de5des.justseen.model.HomeUiSlice
import com.de5des.justseen.model.MovieEntry
import com.de5des.justseen.model.ReportUiSlice
import com.de5des.justseen.model.WatchLog
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import kotlin.system.measureNanoTime

class CorePerformanceTest {

    private fun buildSyntheticLibrary(count: Int = 900): List<MovieEntry> {
        val genrePool = listOf("剧情", "科幻", "犯罪", "悬疑", "动作", "喜剧", "动画", "奇幻", "爱情", "惊悚", "纪录片", "历史")
        val directorPool = (1..120).map { "导演_$it" }
        return (1..count).map { i ->
            val isTv = i % 28 == 0
            val year = 1960 + (i % 67)
            val watchYear = 2020 + (i % 7)
            val watchMonth = 1 + (i % 12)
            val watchDay = 1 + ((i * 7) % 28)
            val mm = if (watchMonth < 10) "0$watchMonth" else "$watchMonth"
            val dd = if (watchDay < 10) "0$watchDay" else "$watchDay"
            val unknown = i % 19 == 0
            val wDate = if (unknown) "" else "$watchYear-$mm-$dd"
            val g1 = genrePool[i % genrePool.size]
            val g2 = genrePool[(i * 3 + 5) % genrePool.size]
            val genres = if (g1 == g2) listOf(g1) else listOf(g1, g2)
            val logs = if (i % 15 == 0) {
                listOf(
                    WatchLog(id = i * 10L, watchedDate = wDate, dateUnknown = unknown, seasonLabel = if (isTv) "第 1 季" else ""),
                    WatchLog(id = i * 10L + 1L, watchedDate = wDate, dateUnknown = unknown, seasonLabel = if (isTv) "第 2 季" else ""),
                )
            } else {
                listOf(WatchLog(id = i * 10L, watchedDate = wDate, dateUnknown = unknown, seasonLabel = if (isTv) "第 1 季" else ""))
            }
            MovieEntry(
                mediaType = if (isTv) "tv" else "movie",
                tmdbId = i.toLong(),
                title = "影片_$i 沙丘${if (i % 40 == 0) " Dune" else ""}",
                originalTitle = "Original Title $i ${if (i % 25 == 0) "Breaking Bad" else "Cinema"}",
                releaseDate = "$year-06-15",
                year = year.toString(),
                runtime = if (isTv) 45L else (85L + (i % 90)),
                seasons = if (isTv) 3L else 0L,
                episodes = if (isTv) 24L else 0L,
                director = directorPool[i % directorPool.size],
                genres = genres,
                overview = "Synthetic overview for movie $i",
                tmdbRating = 5.5 + (i % 38) * 0.1,
                tmdbVoteCount = 100L + (i * 47L),
                posterPath = "/poster_$i.jpg",
                localPosterUri = "file:///posters/poster_${if (isTv) "tv" else "movie"}_$i.jpg",
                watchedDate = wDate,
                dateUnknown = unknown,
                logs = logs,
                createdAt = i.toLong(),
                updatedAt = i.toLong(),
            )
        }
    }

    @Test
    fun containsCi_zeroAllocMatchesLegacyBehaviorAcrossAllBoundaries() {
        val haystacks = listOf(
            "",
            "a",
            "A",
            "Hello World",
            "BREAKING BAD",
            "aababc",
            "沙丘 Dune 2021",
            "丹尼斯·维伦纽瓦 Denis Villeneuve",
            "Sci-Fi / 科幻 (2049)",
            "ZZZZZabcZZZZZ",
            "ABC",
            "ab",
            "🎬 Cinema 123",
        )
        val needles = listOf(
            "",
            "a",
            "z",
            "hello",
            "world",
            "breaking",
            "bad",
            "ababc",
            "dune",
            "沙丘",
            "2021",
            "villeneuve",
            "sci-fi",
            "abc",
            "abcd",
            "HELLO", // uppercase needle should return false, matching old toAsciiLower(haystack).contains(needle)
            "🎬",
            "123",
            "nonexistent",
        )
        for (h in haystacks) {
            val legacyLower = toAsciiLower(h)
            for (n in needles) {
                val expected = if (n.isEmpty()) true else legacyLower.contains(n)
                val actual = containsCi(h, n)
                assertEquals("Mismatch for haystack='$h', needle='$n'", expected, actual)
            }
        }
    }

    @Test
    fun resolveLocalPosterFileNoStat_parsesLocalAndRejectsRemoteWithoutTouchingDisk() {
        assertNull(resolveLocalPosterFileNoStat(""))
        assertNull(resolveLocalPosterFileNoStat("   "))
        assertNull(resolveLocalPosterFileNoStat("https://image.tmdb.org/t/p/w500/abc.jpg"))
        assertNull(resolveLocalPosterFileNoStat("http://example.com/p.jpg"))
        assertNull(resolveLocalPosterFileNoStat("content://media/external/images/1"))

        val f1 = resolveLocalPosterFileNoStat("file:///data/user/0/com.de5des.justseen/files/posters/poster_movie_1.jpg")
        assertNotNull(f1)
        assertEquals("/data/user/0/com.de5des.justseen/files/posters/poster_movie_1.jpg", f1!!.path)

        val f2 = resolveLocalPosterFileNoStat("file:///tmp/my%20poster.jpg")
        assertNotNull(f2)
        assertEquals("/tmp/my poster.jpg", f2!!.path)

        val f3 = resolveLocalPosterFileNoStat("/data/local/poster.jpg")
        assertNotNull(f3)
        assertEquals("/data/local/poster.jpg", f3!!.path)
    }

    @Test
    fun buildLibraryKeySet_providesExactO1Membership() {
        val lib = buildSyntheticLibrary(900)
        val keySet = buildLibraryKeySet(lib)
        assertEquals(900, keySet.size)
        for (m in lib) {
            assertTrue(entryKey(m.mediaType, m.tmdbId) in keySet)
        }
        assertFalse("movie_999999" in keySet)
        assertTrue(buildLibraryKeySet(emptyList()).isEmpty())
    }

    @Test
    fun reportLogic_linkedHashMapPreservesDeterministicTieBreakOrder() {
        val clk = ClockDate(2026, 12, 31)
        val movies = listOf(
            MovieEntry(mediaType = "movie", tmdbId = 1, title = "A", year = "2020", director = "导演甲", genres = listOf("类型一", "类型二"), watchedDate = "2026-01-01", logs = listOf(WatchLog(1, "2026-01-01"))),
            MovieEntry(mediaType = "movie", tmdbId = 2, title = "B", year = "2015", director = "导演乙", genres = listOf("类型三", "类型二"), watchedDate = "2026-01-02", logs = listOf(WatchLog(2, "2026-01-02"))),
            MovieEntry(mediaType = "movie", tmdbId = 3, title = "C", year = "2005", director = "导演丙", genres = listOf("类型四", "类型一"), watchedDate = "2026-01-03", logs = listOf(WatchLog(3, "2026-01-03"))),
            MovieEntry(mediaType = "movie", tmdbId = 4, title = "D", year = "1995", director = "导演乙", genres = listOf("类型五"), watchedDate = "2026-01-04", logs = listOf(WatchLog(4, "2026-01-04"))),
        )
        val summary = computeReportForPeriod(movies, "all", 2026, 12, clk)
        // Counts: 类型一=2, 类型二=2 (first seen: 类型一 then 类型二), 类型三=1, 类型四=1, 类型五=1
        assertEquals(listOf("类型一", "类型二", "类型三", "类型四", "类型五"), summary.topGenres.map { it.label })
        assertEquals(listOf(2, 2, 1, 1, 1), summary.topGenres.map { it.count })

        // Directors: 导演乙=2, 导演甲=1, 导演丙=1 (first seen among ties: 导演甲 before 导演丙)
        assertEquals(listOf("导演乙", "导演甲", "导演丙"), summary.topDirectors.map { it.label })
        assertEquals(listOf(2, 1, 1), summary.topDirectors.map { it.count })

        // Decades all count=1 -> must keep first-seen order: 2020s, 2010s, 2000s, 1990s
        assertEquals(listOf("2020s", "2010s", "2000s", "1990s"), summary.topDecades.map { it.label })
    }

    @Test
    fun library900_correctnessAndPerformanceBudgets() {
        val lib = buildSyntheticLibrary(900)
        val clk = ClockDate(2026, 12, 31)

        // Warmup JIT
        repeat(5) {
            visibleMovies(lib, "全部", "")
            localSearchMovies(lib, "dune 科幻")
            computeReportForPeriod(lib, "all", 2026, 12, clk)
        }

        // 1. visibleMovies correctness & speed
        var sorted: List<MovieEntry> = emptyList()
        val sortNs = measureNanoTime {
            sorted = visibleMovies(lib, "全部", "")
        }
        assertEquals(900, sorted.size)
        for (i in 1 until sorted.size) {
            assertFalse("Sort order violated at $i", movieBefore(sorted[i], sorted[i - 1]))
        }
        assertTrue("visibleMovies(900) too slow: ${sortNs / 1_000_000.0}ms", sortNs < 200_000_000L)

        // 2. localSearchMovies correctness & speed
        var hits: List<MovieEntry> = emptyList()
        val searchNs = measureNanoTime {
            hits = localSearchMovies(lib, "breaking bad")
        }
        assertTrue(hits.isNotEmpty())
        assertTrue(hits.all { it.originalTitle.contains("Breaking Bad") })
        assertTrue("localSearchMovies(900) too slow: ${searchNs / 1_000_000.0}ms", searchNs < 200_000_000L)

        // 3. computeReportForPeriod("all") correctness & speed
        var report = computeReportForPeriod(lib, "all", 2026, 12, clk)
        val reportNs = measureNanoTime {
            report = computeReportForPeriod(lib, "all", 2026, 12, clk)
        }
        assertEquals(900, report.totalCount)
        assertEquals(6, report.posters.size)
        assertTrue(report.topGenres.isNotEmpty())
        assertTrue(report.topDirectors.isNotEmpty())
        assertTrue("computeReportForPeriod(900) too slow: ${reportNs / 1_000_000.0}ms", reportNs < 300_000_000L)

        // 4. Backup merge O(N) on 900 items
        val bundleJson = AppJson.encodeToString(BackupBundle(movies = lib.take(450)))
        val merged = decodeAndMergeBackup(lib, bundleJson)
        assertNotNull(merged)
        assertEquals(0, merged!!.added)
        assertEquals(450, merged.updated)
        assertEquals(900, merged.movies.size)

        // 5. Slice data classes construct cleanly
        val homeSlice = HomeUiSlice(visibleMovies = sorted, movieCount = 868, tvCount = 32, totalCount = 900)
        val reportSlice = ReportUiSlice(scope = "all", summary = report)
        assertEquals(900, homeSlice.totalCount)
        assertEquals(900, reportSlice.summary.totalCount)
    }

    @Test
    fun appStorage_filterMissingPosters_handlesExistingEmptyMissingAndFailedKeys() = runTest {
        val tempDir = Files.createTempDirectory("justseen-missing-posters-test").toFile()
        try {
            val validFile = File(tempDir, "valid.jpg").apply { writeBytes(byteArrayOf(1, 2, 3, 4)) }
            val emptyFile = File(tempDir, "empty.jpg").apply { writeBytes(ByteArray(0)) }
            val missingFile = File(tempDir, "does_not_exist.jpg")

            val movies = listOf(
                // Already cached & non-empty -> skip
                MovieEntry(mediaType = "movie", tmdbId = 1, posterPath = "/1.jpg", localPosterUri = "file://${validFile.absolutePath}"),
                // Empty 0-byte file -> treat as missing
                MovieEntry(mediaType = "movie", tmdbId = 2, posterPath = "/2.jpg", localPosterUri = "file://${emptyFile.absolutePath}"),
                // File missing on disk -> treat as missing
                MovieEntry(mediaType = "movie", tmdbId = 3, posterPath = "/3.jpg", localPosterUri = "file://${missingFile.absolutePath}"),
                // No posterPath -> skip
                MovieEntry(mediaType = "movie", tmdbId = 4, posterPath = "", localPosterUri = ""),
                // Marked in failedKeys -> skip
                MovieEntry(mediaType = "tv", tmdbId = 5, posterPath = "/5.jpg", localPosterUri = ""),
                // Blank localPosterUri -> treat as missing
                MovieEntry(mediaType = "tv", tmdbId = 6, posterPath = "/6.jpg", localPosterUri = ""),
                // Another missing one beyond limit
                MovieEntry(mediaType = "movie", tmdbId = 7, posterPath = "/7.jpg", localPosterUri = ""),
            )

            val storage = AppStorage(tempDir, OkHttpClient())
            val failed = setOf(entryKey("tv", 5))

            val limited = storage.filterMissingPosters(movies, failedKeys = failed, limit = 3)
            assertEquals(listOf(2L, 3L, 6L), limited.map { it.tmdbId })

            val allMissing = storage.filterMissingPosters(movies, failedKeys = failed, limit = 10)
            assertEquals(listOf(2L, 3L, 6L, 7L), allMissing.map { it.tmdbId })

            val zeroLimit = storage.filterMissingPosters(movies, failedKeys = failed, limit = 0)
            assertTrue(zeroLimit.isEmpty())
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
