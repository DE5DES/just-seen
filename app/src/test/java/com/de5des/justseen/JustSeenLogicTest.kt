package com.de5des.justseen

import com.de5des.justseen.data.AppStorage
import com.de5des.justseen.data.buildUpdateInfoFromTag
import com.de5des.justseen.data.parseCalVerToCode
import com.de5des.justseen.data.parseGitHubReleaseJson
import com.de5des.justseen.domain.applyRematch
import com.de5des.justseen.domain.buildIncludeImageLanguage
import com.de5des.justseen.domain.buildReportRefreshQueue
import com.de5des.justseen.domain.collectReportYearMonths
import com.de5des.justseen.domain.collectReportYears
import com.de5des.justseen.domain.computeReport
import com.de5des.justseen.domain.computeReportForPeriod
import com.de5des.justseen.domain.currentReportPicksFor
import com.de5des.justseen.domain.decodeAndMergeBackup
import com.de5des.justseen.domain.findExactHealMatch
import com.de5des.justseen.domain.formatDurationMain
import com.de5des.justseen.domain.formatDurationSub
import com.de5des.justseen.domain.formatRating1dp
import com.de5des.justseen.domain.isPosterLanguageCovered
import com.de5des.justseen.domain.localSearchMovies
import com.de5des.justseen.domain.movieBefore
import com.de5des.justseen.domain.nextDescInt
import com.de5des.justseen.domain.pickBestPoster
import com.de5des.justseen.domain.prevDescInt
import com.de5des.justseen.domain.resolveReportPeriod
import com.de5des.justseen.domain.setReportPicksFor
import com.de5des.justseen.domain.splitQueryYear
import com.de5des.justseen.domain.visibleMovies
import com.de5des.justseen.model.AppConfig
import com.de5des.justseen.model.AppJson
import com.de5des.justseen.model.ClockDate
import com.de5des.justseen.model.MovieEntry
import com.de5des.justseen.model.TmdbImageItem
import com.de5des.justseen.model.TmdbImages
import com.de5des.justseen.model.TmdbMultiItem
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

class JustSeenLogicTest {

    @Test
    fun formatRating1dp_roundsCleanly() {
        assertEquals("6.6", formatRating1dp(6.552))
        assertEquals("8.0", formatRating1dp(8.0))
        assertEquals("7.9", formatRating1dp(7.94))
        assertEquals("—", formatRating1dp(0.0))
    }

    @Test
    fun splitQueryYear_handlesTrailingYearAndScifiTitles() {
        assertEquals("沙丘" to "2021", splitQueryYear("沙丘 2021"))
        assertEquals("银翼杀手 2049" to "", splitQueryYear("银翼杀手 2049"))
        assertEquals("2012" to "", splitQueryYear("2012"))
    }

    @Test
    fun pickBestPoster_prefersOriginalLanguageAndHighRes() {
        val imgsCn = TmdbImages(
            posters = listOf(
                TmdbImageItem(filePath = "/cn_en.jpg", iso6391 = "en", voteAverage = 7.5, voteCount = 10, width = 2000),
                TmdbImageItem(filePath = "/cn_zh.jpg", iso6391 = "zh", voteAverage = 5.8, voteCount = 8, width = 2000),
                TmdbImageItem(filePath = "/cn_null.jpg", iso6391 = null, voteAverage = 6.2, voteCount = 3, width = 2000),
            ),
        )
        assertEquals("/cn_zh.jpg", pickBestPoster("/fallback.jpg", imgsCn, "zh"))
        assertEquals("/cn_zh.jpg", pickBestPoster("/fallback.jpg", imgsCn, "cn"))

        val imgsJp = TmdbImages(
            posters = listOf(
                TmdbImageItem(filePath = "/jp_en.jpg", iso6391 = "en", voteAverage = 8.2, voteCount = 20, width = 2000),
                TmdbImageItem(filePath = "/jp_ja.jpg", iso6391 = "ja", voteAverage = 6.5, voteCount = 12, width = 2000),
            ),
        )
        assertEquals("/jp_ja.jpg", pickBestPoster("/fallback.jpg", imgsJp, "ja"))

        val imgsEn = TmdbImages(
            posters = listOf(
                TmdbImageItem(filePath = "/en_lowres.jpg", iso6391 = "en", voteAverage = 8.5, voteCount = 20, width = 600),
                TmdbImageItem(filePath = "/en_hd.jpg", iso6391 = "en", voteAverage = 8.2, voteCount = 15, width = 2000),
                TmdbImageItem(filePath = "/null_shot.jpg", iso6391 = null, voteAverage = 0.0, voteCount = 0, width = 2000),
            ),
        )
        assertEquals("/en_hd.jpg", pickBestPoster("/fallback.jpg", imgsEn, "en"))
    }

    @Test
    fun includeImageLanguage_and_searchDetailPosterParity_preserveOriginalCountryArt() {
        assertEquals("en,zh,null", buildIncludeImageLanguage("en"))
        assertEquals("ja,en,zh,null", buildIncludeImageLanguage("ja"))
        assertEquals("cn,zh,en,null", buildIncludeImageLanguage("cn"))
        assertEquals("zh,en,null", buildIncludeImageLanguage("zh"))
        assertEquals("en,zh,null", buildIncludeImageLanguage(""))

        assertTrue(isPosterLanguageCovered("en,zh,null", "en"))
        assertTrue(isPosterLanguageCovered("en,zh,null", "cn"))
        assertTrue(isPosterLanguageCovered("ja,en,zh,null", "ja"))
        assertFalse(isPosterLanguageCovered("en,zh,null", "fr"))
        assertFalse(isPosterLanguageCovered("en,zh,null", "ko"))

        // Simulate The Hateful Eight (original_language = "en"):
        // Full /images returns many languages; detail with include_image_language=en,zh,null returns en,zh,null.
        // Both must pick the exact same high-res English poster and never fall back to the Chinese poster.
        val allPosters = listOf(
            TmdbImageItem(filePath = "/zh_poster.jpg", iso6391 = "zh", voteAverage = 3.334, voteCount = 2, width = 1672),
            TmdbImageItem(filePath = "/en_lowres.jpg", iso6391 = "en", voteAverage = 6.722, voteCount = 6, width = 828),
            TmdbImageItem(filePath = "/en_hd_best.jpg", iso6391 = "en", voteAverage = 5.778, voteCount = 18, width = 1800),
            TmdbImageItem(filePath = "/fr_poster.jpg", iso6391 = "fr", voteAverage = 7.9, voteCount = 9, width = 2000),
            TmdbImageItem(filePath = "/textless.jpg", iso6391 = null, voteAverage = 5.0, voteCount = 6, width = 1500),
        )
        val incParts = buildIncludeImageLanguage("en").split(',').toSet()
        val detailFiltered = allPosters.filter { item ->
            val key = item.iso6391 ?: "null"
            key in incParts
        }
        val searchWinner = pickBestPoster("/zh_poster.jpg", TmdbImages(allPosters), "en")
        val detailWinner = pickBestPoster("/zh_poster.jpg", TmdbImages(detailFiltered), "en")
        assertEquals("/en_hd_best.jpg", searchWinner)
        assertEquals(searchWinner, detailWinner)
    }

    @Test
    fun homeSorting_ordersByWatchDateDescAndUnknownLast() {
        val movies = (0 until 300).map { i ->
            val d = 1 + (i * 7) % 28
            val day = if (d < 10) "0$d" else "$d"
            val unk = i % 5 == 0
            MovieEntry(
                tmdbId = i.toLong() + 1L,
                title = "M$i",
                watchedDate = if (unk) "" else "2026-0${1 + i % 9}-$day",
                dateUnknown = unk,
                updatedAt = i.toLong(),
            )
        }
        val sorted = visibleMovies(movies, "全部", "")
        assertEquals(300, sorted.size)
        for (k in 1 until sorted.size) {
            assertFalse(movieBefore(sorted[k], sorted[k - 1]))
        }
        assertTrue(sorted.last().dateUnknown)
    }

    @Test
    fun localSearch_supportsMultiTokenAcrossFieldsAndDates() {
        val dune = MovieEntry(
            mediaType = "movie",
            tmdbId = 438631,
            title = "沙丘",
            originalTitle = "Dune",
            year = "2021",
            director = "丹尼斯·维伦纽瓦",
            genres = listOf("科幻", "冒险"),
            watchedDate = "2026-08-10",
            logs = listOf(WatchLog(id = 1, watchedDate = "2026-08-10")),
        )
        val bb = MovieEntry(
            mediaType = "tv",
            tmdbId = 1396,
            title = "绝命毒师",
            originalTitle = "Breaking Bad",
            year = "2008",
            watchedDate = "2026-05-10",
            logs = listOf(WatchLog(id = 2, watchedDate = "2026-05-10", seasonLabel = "第 1 季")),
        )
        val lib = listOf(dune, bb)
        assertEquals(1, localSearchMovies(lib, "沙丘 2021").size)
        assertEquals(1, localSearchMovies(lib, "丹尼斯 科幻").size)
        assertEquals(0, localSearchMovies(lib, "沙丘 1984").size)
        assertEquals(1, localSearchMovies(lib, "2026-05").size)
        assertEquals(1, localSearchMovies(lib, "第 1 季").size)
    }

    @Test
    fun durationFormatting_matchesAllTiers() {
        assertEquals("0 分钟", formatDurationMain(0))
        assertEquals("暂无时长数据", formatDurationSub(0, 0))
        assertEquals("35 分钟", formatDurationMain(35))
        assertEquals("不足 1 小时", formatDurationSub(35, 1))
        assertEquals("10 小时 35 分", formatDurationMain(635))
        assertEquals("片均 127 分钟", formatDurationSub(635, 5))
        assertEquals("86 小时", formatDurationMain(5160))
        assertEquals("折合 3.6 天", formatDurationSub(5160, 42))
        assertEquals("1685 小时", formatDurationMain(101124))
        assertEquals("折合 70.2 天", formatDurationSub(101124, 897))
    }

    @Test
    fun reportBayesianFeaturedPosters_excludesFlukesAndDedupesDirector() {
        val clk = ClockDate(2026, 12, 29)
        val movies = listOf(
            MovieEntry(mediaType = "movie", tmdbId = 1, title = "冷门虚高片", runtime = 80, director = "甲", genres = listOf("动画"), tmdbRating = 9.0, tmdbVoteCount = 1, localPosterUri = "file:///1.jpg", watchedDate = "2026-01-01", logs = listOf(WatchLog(1, "2026-01-01"))),
            MovieEntry(mediaType = "movie", tmdbId = 2, title = "肖申克的救赎", runtime = 142, director = "弗兰克·德拉邦特", genres = listOf("剧情", "犯罪"), tmdbRating = 8.74, tmdbVoteCount = 32000, localPosterUri = "file:///2.jpg", watchedDate = "2026-01-02", logs = listOf(WatchLog(2, "2026-01-02"))),
            MovieEntry(mediaType = "movie", tmdbId = 3, title = "绿里奇迹", runtime = 189, director = "弗兰克·德拉邦特", genres = listOf("剧情", "犯罪"), tmdbRating = 8.51, tmdbVoteCount = 18000, localPosterUri = "file:///3.jpg", watchedDate = "2026-01-03", logs = listOf(WatchLog(3, "2026-01-03"))),
            MovieEntry(mediaType = "movie", tmdbId = 4, title = "教父", runtime = 175, director = "科波拉", genres = listOf("剧情", "犯罪"), tmdbRating = 8.69, tmdbVoteCount = 24000, localPosterUri = "file:///4.jpg", watchedDate = "2026-01-04", logs = listOf(WatchLog(4, "2026-01-04"))),
            MovieEntry(mediaType = "movie", tmdbId = 5, title = "黑暗骑士", runtime = 152, director = "诺兰", genres = listOf("动作", "犯罪"), tmdbRating = 8.54, tmdbVoteCount = 37000, localPosterUri = "file:///5.jpg", watchedDate = "2026-01-05", logs = listOf(WatchLog(5, "2026-01-05"))),
            MovieEntry(mediaType = "movie", tmdbId = 6, title = "千与千寻", runtime = 125, director = "宫崎骏", genres = listOf("动画", "奇幻"), tmdbRating = 8.54, tmdbVoteCount = 19000, localPosterUri = "file:///6.jpg", watchedDate = "2026-01-06", logs = listOf(WatchLog(6, "2026-01-06"))),
            MovieEntry(mediaType = "movie", tmdbId = 7, title = "阿甘正传", runtime = 142, director = "泽米吉斯", genres = listOf("喜剧", "剧情"), tmdbRating = 8.46, tmdbVoteCount = 28000, localPosterUri = "file:///7.jpg", watchedDate = "2026-01-07", logs = listOf(WatchLog(7, "2026-01-07"))),
            MovieEntry(
                mediaType = "tv", tmdbId = 8, title = "瑞克和莫蒂", runtime = 22, director = "丹·哈萌", genres = listOf("动画", "喜剧"), tmdbRating = 8.68, tmdbVoteCount = 11700, localPosterUri = "file:///8.jpg", watchedDate = "2026-01-08",
                logs = (1..5).map { WatchLog(80L + it, "2026-01-0${7 + it}", false, "第 $it 季") },
            ),
            MovieEntry(
                mediaType = "movie", tmdbId = 9, title = "烂片二刷", runtime = 90, director = "乙", genres = listOf("喜剧"), tmdbRating = 4.8, tmdbVoteCount = 500, localPosterUri = "file:///9.jpg", watchedDate = "2026-01-13",
                logs = listOf(WatchLog(91, "2026-01-13"), WatchLog(92, "2026-01-14")),
            ),
        )
        val rep = computeReport(movies, "all", clk)
        assertEquals(6, rep.posters.size)
        val keys = rep.posters.map { it.key }
        assertFalse("movie_1" in keys)
        assertFalse("movie_9" in keys)
        assertFalse("movie_3" in keys)
        assertTrue("tv_8" in keys)
        assertTrue("movie_2" in keys)
        assertTrue("movie_4" in keys)
        assertTrue("movie_5" in keys)
    }

    @Test
    fun reportPeriods_crossYearFallbackAndPerPeriodPicks() {
        val lib = listOf(
            MovieEntry(mediaType = "movie", tmdbId = 101, title = "年末好片", year = "2026", runtime = 130, director = "A", genres = listOf("剧情"), tmdbRating = 8.4, localPosterUri = "file:///101.jpg", watchedDate = "2026-12-28", logs = listOf(WatchLog(1, "2026-12-28"))),
            MovieEntry(
                mediaType = "movie", tmdbId = 102, title = "跨年重刷片", year = "2024", runtime = 110, director = "B", genres = listOf("科幻"), tmdbRating = 8.6, localPosterUri = "file:///102.jpg", watchedDate = "2026-08-15",
                logs = listOf(WatchLog(2, "2026-08-15"), WatchLog(3, "2024-05-10")),
            ),
            MovieEntry(mediaType = "movie", tmdbId = 103, title = "旧年影片", year = "2023", runtime = 95, director = "C", genres = listOf("悬疑"), tmdbRating = 7.9, localPosterUri = "file:///103.jpg", watchedDate = "2024-05-20", logs = listOf(WatchLog(4, "2024-05-20"))),
            MovieEntry(mediaType = "movie", tmdbId = 104, title = "未知日期片", year = "2020", runtime = 100, director = "D", genres = listOf("喜剧"), tmdbRating = 7.5, localPosterUri = "file:///104.jpg", watchedDate = "", dateUnknown = true, logs = listOf(WatchLog(5, "", true))),
        )
        val years = collectReportYears(lib)
        assertEquals(listOf(2026, 2024), years)
        assertEquals(2024, prevDescInt(years, 2026))
        assertEquals(2026, nextDescInt(years, 2024))

        val yms = collectReportYearMonths(lib)
        assertEquals(listOf(202612, 202608, 202405), yms)

        val newYearClk = ClockDate(2027, 1, 1)
        assertEquals(2026, resolveReportPeriod(lib, "year", 0, 0, newYearClk).first)
        assertEquals(2026 to 12, resolveReportPeriod(lib, "month", 0, 0, newYearClk))

        val rep2026 = computeReportForPeriod(lib, "year", 2026, 12, newYearClk)
        assertEquals("2026 年度观影报告", rep2026.periodTitle)
        assertEquals(2, rep2026.totalCount)

        val rep2024 = computeReportForPeriod(lib, "year", 2024, 5, newYearClk)
        assertEquals(2, rep2024.totalCount)

        var cfg = AppConfig()
        cfg = setReportPicksFor(cfg, "year", 2024, 5, newYearClk, listOf("movie_103"))
        cfg = setReportPicksFor(cfg, "month", 2026, 12, newYearClk, listOf("movie_101"))
        assertEquals(listOf("movie_103"), currentReportPicksFor(cfg, "year", 2024, 5, newYearClk))
        assertEquals(emptyList<String>(), currentReportPicksFor(cfg, "year", 2026, 12, newYearClk))
        assertEquals(listOf("movie_101"), currentReportPicksFor(cfg, "month", 2026, 12, newYearClk))
    }

    @Test
    fun heal404_and_manualRematchMerge_workAccurately() {
        val brokenExact = MovieEntry(mediaType = "movie", tmdbId = 791909, title = "三更", year = "2002", watchedDate = "2025-06-01", logs = listOf(WatchLog(10, "2025-06-01")))
        val brokenMerged = MovieEntry(mediaType = "tv", tmdbId = 278136, title = "唐人街探案2", year = "2024", watchedDate = "2024-03-05", logs = listOf(WatchLog(11, "2024-03-05")))
        val existingMain = MovieEntry(mediaType = "tv", tmdbId = 97317, title = "唐人街探案", year = "2020", tmdbRating = 7.5, tmdbVoteCount = 39, ratingsUpdatedAt = 9_999_999_999_999L, watchedDate = "2020-02-01", logs = listOf(WatchLog(12, "2020-02-01", false, "第 1 季")))
        val lib = listOf(brokenExact, brokenMerged, existingMain)

        val q = buildReportRefreshQueue(lib, "all", 2026, 12, ClockDate(2026, 12, 29), 1_798_000_000_000L)
        assertEquals(2, q.size)

        val healHit = findExactHealMatch(
            brokenExact,
            listOf(
                TmdbMultiItem(id = 107905, title = "三更冤", releaseDate = "1967-01-01", voteAverage = 7.5, voteCount = 2),
                TmdbMultiItem(id = 54117, title = "三更", releaseDate = "2002-08-15", voteAverage = 6.1, voteCount = 88),
            ),
            lib,
        )
        assertNotNull(healHit)
        assertEquals(54117L, healHit!!.tmdbId)

        val noHeal = findExactHealMatch(
            brokenMerged,
            listOf(TmdbMultiItem(id = 97317, name = "唐人街探案", firstAirDate = "2020-01-01", voteAverage = 7.5, voteCount = 39)),
            lib,
        )
        assertNull(noHeal)

        val merged = applyRematch(
            movies = lib,
            config = AppConfig(reportPicksAll = listOf("tv_278136")),
            oldMediaType = "tv",
            oldTmdbId = 278136,
            incoming = MovieEntry(mediaType = "tv", tmdbId = 97317, title = "唐人街探案", tmdbRating = 7.5, tmdbVoteCount = 39),
            nowMs = 1_800_000_000_000L,
        )
        assertNotNull(merged)
        assertEquals(2, merged!!.movies.size)
        val target = merged.movies.first { it.tmdbId == 97317L }
        assertEquals(2, target.logs.size)
        assertEquals("2024-03-05", target.logs[1].watchedDate)
        assertEquals("唐人街探案2", target.logs[1].seasonLabel)
        assertEquals("已合并至「唐人街探案」", merged.notice)
        assertEquals(listOf("tv_97317"), merged.config.reportPicksAll)
    }

    @Test
    fun legacyBloodNativeStorage_migratesLosslesslyWithoutDeletingOriginal() = runTest {
        val tempDir = Files.createTempDirectory("justseen-migrate-test").toFile()
        try {
            val legacyMovies = listOf(
                MovieEntry(
                    mediaType = "movie",
                    tmdbId = 278,
                    title = "肖申克的救赎",
                    year = "1994",
                    tmdbRating = 8.7,
                    posterPath = "/poster.jpg",
                    localPosterUri = "file:///data/user/0/com.de5des.justseen/files/posters/poster_movie_278_poster.jpg",
                    watchedDate = "2026-12-20",
                    logs = listOf(WatchLog(1, "2026-12-20")),
                ),
            )
            val legacyCfg = AppConfig(
                apiKey = "secret_key_demo",
                proxyHost = "tmdb.proxy.local",
                viewMode = "timeline",
                reportPicksAll = listOf("movie_278"),
            )
            val outer = mapOf(
                "movie_library_v1" to AppJson.encodeToString(legacyMovies),
                "movie_config_v1" to AppJson.encodeToString(legacyCfg),
            )
            val legacyFile = File(tempDir, "blood-native.json")
            legacyFile.writeText(AppJson.encodeToString(outer), Charsets.UTF_8)

            val storage = AppStorage(tempDir, OkHttpClient())
            val loadedMovies = storage.loadMovies()
            val loadedCfg = storage.loadConfig()

            assertEquals(1, loadedMovies.size)
            assertEquals("肖申克的救赎", loadedMovies[0].title)
            assertEquals("file:///data/user/0/com.de5des.justseen/files/posters/poster_movie_278_poster.jpg", loadedMovies[0].localPosterUri)
            assertEquals("secret_key_demo", loadedCfg.apiKey)
            assertEquals("timeline", loadedCfg.viewMode)
            assertEquals(listOf("movie_278"), loadedCfg.reportPicksAll)

            // Original blood-native.json must remain intact as read-only backup
            assertTrue(legacyFile.exists())
            assertTrue(File(tempDir, "justseen_library.json").exists())
            assertTrue(File(tempDir, "justseen_config.json").exists())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun backupMerge_and_updateCalVerParser_workCorrectly() {
        val existing = listOf(
            MovieEntry(mediaType = "movie", tmdbId = 1, title = "旧名", posterPath = "/p1.jpg", localPosterUri = "file:///cached1.jpg", tmdbVoteCount = 500),
        )
        val raw = """{"version":2,"exported_at":123,"movies":[{"media_type":"movie","tmdb_id":1,"title":"新名","poster_path":"/p1.jpg"},{"media_type":"tv","tmdb_id":2,"title":"新剧"}]}"""
        val merged = decodeAndMergeBackup(existing, raw)
        assertNotNull(merged)
        assertEquals(1, merged!!.added)
        assertEquals(1, merged.updated)
        assertEquals("file:///cached1.jpg", merged.movies[0].localPosterUri)
        assertEquals(500L, merged.movies[0].tmdbVoteCount)

        assertEquals(29978932L, parseCalVerToCode("2026.12.31-1652Z"))
        val info = buildUpdateInfoFromTag("v2027.01.02-0900Z")
        assertNotNull(info)
        assertEquals("2027.01.02-0900Z", info!!.versionName)
        assertTrue(info.apkUrl.endsWith("JustSeen-2027.01.02-0900Z-arm64-v8a.apk"))

        val apiInfo = parseGitHubReleaseJson(
            """{"tag_name":"v2027.01.02-0900Z","html_url":"https://github.com/DE5DES/just-seen/releases/tag/v2027.01.02-0900Z","body":"原生 Kotlin 重写","assets":[{"name":"JustSeen-2027.01.02-0900Z-arm64-v8a.apk","browser_download_url":"https://example.com/app.apk"}]}""",
        )
        assertNotNull(apiInfo)
        assertEquals("原生 Kotlin 重写", apiInfo!!.notes)
        assertEquals("https://example.com/app.apk", apiInfo.apkUrl)
    }
}
