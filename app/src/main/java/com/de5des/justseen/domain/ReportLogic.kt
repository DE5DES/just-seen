package com.de5des.justseen.domain

import com.de5des.justseen.model.ClockDate
import com.de5des.justseen.model.MovieEntry
import com.de5des.justseen.model.PosterPick
import com.de5des.justseen.model.ReportSummary
import com.de5des.justseen.model.StatBucket

private fun isTrimmedEmpty(s: String): Boolean {
    for (i in 0 until s.length) {
        if (s[i] > ' ') return false
    }
    return true
}

private fun addBucket(counts: LinkedHashMap<String, Int>, label: String) {
    if (isTrimmedEmpty(label)) return
    val prev = counts[label]
    counts[label] = if (prev == null) 1 else prev + 1
}

private fun toSortedBuckets(counts: LinkedHashMap<String, Int>): List<StatBucket> {
    if (counts.isEmpty()) return emptyList()
    val list = ArrayList<StatBucket>(counts.size)
    for ((label, count) in counts) {
        list.add(StatBucket(label = label, count = count))
    }
    // Stable sort preserves deterministic first-seen order on equal counts
    list.sortWith { a, b -> b.count.compareTo(a.count) }
    return list
}

private fun decadeOf(year: String): String =
    if (year.length < 4) "" else "${year.substring(0, 3)}0s"

private fun watchesInPrefix(m: MovieEntry, prefix: String): Int {
    if (prefix.isEmpty()) return if (m.logs.isNotEmpty()) m.logs.size else 1
    var cnt = 0
    if (m.logs.isNotEmpty()) {
        for (log in m.logs) {
            if (!log.dateUnknown && log.watchedDate.startsWith(prefix)) cnt++
        }
    } else if (!m.dateUnknown && m.watchedDate.startsWith(prefix)) {
        cnt = 1
    }
    return cnt
}

private fun estimatedMinutes(m: MovieEntry): Long {
    if (m.mediaType == "tv") {
        if (m.episodes > 0L) {
            val perEp = if (m.runtime > 0L) m.runtime else 45L
            return m.episodes * perEp
        }
        return m.runtime
    }
    return if (m.runtime > 0L) m.runtime else 0L
}

private fun parseDateYm(date: String): Pair<Int, Int> {
    if (date.length < 7 || date[4] != '-') return 0 to 0
    val y0 = date[0] - '0'
    val y1 = date[1] - '0'
    val y2 = date[2] - '0'
    val y3 = date[3] - '0'
    val m0 = date[5] - '0'
    val m1 = date[6] - '0'
    if (y0 !in 0..9 || y1 !in 0..9 || y2 !in 0..9 || y3 !in 0..9 || m0 !in 0..9 || m1 !in 0..9) {
        return 0 to 0
    }
    val y = y0 * 1000 + y1 * 100 + y2 * 10 + y3
    val m = m0 * 10 + m1
    if (y !in 1900..2999 || m !in 1..12) return 0 to 0
    return y to m
}

fun collectReportYears(movies: List<MovieEntry>): List<Int> {
    val years = HashSet<Int>()
    for (m in movies) {
        if (m.logs.isNotEmpty()) {
            for (log in m.logs) {
                if (!log.dateUnknown) {
                    val (y, _) = parseDateYm(log.watchedDate)
                    if (y > 0) years.add(y)
                }
            }
        } else if (!m.dateUnknown) {
            val (y, _) = parseDateYm(m.watchedDate)
            if (y > 0) years.add(y)
        }
    }
    return years.sortedDescending()
}

fun collectReportYearMonths(movies: List<MovieEntry>): List<Int> {
    val yms = HashSet<Int>()
    for (m in movies) {
        if (m.logs.isNotEmpty()) {
            for (log in m.logs) {
                if (!log.dateUnknown) {
                    val (y, mo) = parseDateYm(log.watchedDate)
                    if (y > 0 && mo > 0) yms.add(y * 100 + mo)
                }
            }
        } else if (!m.dateUnknown) {
            val (y, mo) = parseDateYm(m.watchedDate)
            if (y > 0 && mo > 0) yms.add(y * 100 + mo)
        }
    }
    return yms.sortedDescending()
}

fun prevDescInt(list: List<Int>, cur: Int): Int {
    for (item in list) {
        if (item < cur) return item
    }
    return 0
}

fun nextDescInt(list: List<Int>, cur: Int): Int {
    var best = 0
    for (item in list) {
        if (item > cur) best = item else break
    }
    return best
}

fun latestMonthInYear(yms: List<Int>, year: Int): Int {
    for (ym in yms) {
        if (ym / 100 == year) return ym % 100
    }
    return 0
}

fun resolveReportPeriod(
    movies: List<MovieEntry>,
    scope: String,
    reqYear: Int,
    reqMonth: Int,
    clock: ClockDate,
): Pair<Int, Int> {
    if (scope == "year") {
        if (reqYear > 0) {
            val mo = if (reqMonth in 1..12) reqMonth else clock.month
            return reqYear to mo
        }
        val years = collectReportYears(movies)
        if (clock.year in years) return clock.year to clock.month
        if (years.isNotEmpty()) return years[0] to clock.month
        return clock.year to clock.month
    }
    if (scope == "month") {
        if (reqYear > 0 && reqMonth in 1..12) return reqYear to reqMonth
        val yms = collectReportYearMonths(movies)
        if (reqYear > 0) {
            val mo = latestMonthInYear(yms, reqYear)
            if (mo > 0) return reqYear to mo
        }
        val curYm = clock.year * 100 + clock.month
        if (curYm in yms) return clock.year to clock.month
        if (yms.isNotEmpty()) return (yms[0] / 100) to (yms[0] % 100)
        return clock.year to clock.month
    }
    return clock.year to clock.month
}

fun reportPeriodPrefix(scope: String, year: Int, month: Int): String = when (scope) {
    "month" -> "$year-${formatTwoDigit(month)}"
    "year" -> "$year"
    else -> ""
}

fun inReportPeriod(m: MovieEntry, scope: String, year: Int, month: Int): Boolean =
    watchesInPrefix(m, reportPeriodPrefix(scope, year, month)) > 0

private data class PosterCandidate(
    val pick: PosterPick,
    val mediaType: String,
    val director: String,
    val primaryGenre: String,
    val genres: List<String>,
    val hasOverview: Boolean,
    val tmdbVoteCount: Long,
    val watches: Int,
    var score: Double = 0.0,
)

private fun featuredScore(
    c: PosterCandidate,
    topGenres: Set<String>,
    topDirs: Set<String>,
): Double {
    val r = c.pick.tmdbRating
    val vc = c.tmdbVoteCount
    val isTv = c.mediaType == "tv"
    val priorM = if (isTv) 400.0 else 1200.0
    val priorC = 7.0
    val v = if (vc > 0L) vc.toDouble() else 180.0
    val bayes = (v / (v + priorM)) * r + (priorM / (v + priorM)) * priorC

    var love = 0.0
    val minVotes = if (isTv) 30L else 100L
    val credible = r >= 7.2 && (vc == 0L || vc >= minVotes)
    if (credible && c.watches >= 2) {
        love = if (isTv) {
            when {
                c.watches >= 8 -> 0.48
                c.watches >= 4 -> 0.34
                else -> 0.18
            }
        } else {
            if (c.watches >= 3) 0.50 else 0.35
        }
    }

    var taste = 0.0
    val gHits = c.genres.count { it in topGenres }
    taste += (gHits * 0.07).coerceAtMost(0.14)
    if (c.director.isNotEmpty() && c.director in topDirs) {
        taste += 0.10
    }

    val metaPen = if (c.director.isEmpty() && !c.hasOverview) -0.12 else 0.0
    return bayes + love + taste + metaPen
}

fun computeReport(
    movies: List<MovieEntry>,
    scope: String,
    clock: ClockDate,
    customKeys: List<String> = emptyList(),
): ReportSummary = computeReportForPeriod(movies, scope, clock.year, clock.month, clock, customKeys)

fun computeReportForPeriod(
    movies: List<MovieEntry>,
    scope: String,
    year: Int,
    month: Int,
    clock: ClockDate,
    customKeys: List<String> = emptyList(),
): ReportSummary {
    val today = formatToday(clock)
    val prefix = reportPeriodPrefix(scope, year, month)
    val periodTitle = when (scope) {
        "month" -> "$year 年 $month 月观影报告"
        "year" -> "$year 年度观影报告"
        else -> "全部观影报告"
    }

    var totalCount = 0
    var movieCount = 0
    var tvCount = 0
    var totalWatches = 0
    var totalMinutes = 0L
    val genreCounts = LinkedHashMap<String, Int>()
    val directorCounts = LinkedHashMap<String, Int>()
    val decadeCounts = LinkedHashMap<String, Int>()
    val cands = ArrayList<PosterCandidate>(movies.size)

    for (m in movies) {
        val w = watchesInPrefix(m, prefix)
        if (w == 0) continue
        totalCount++
        totalWatches += w
        if (m.mediaType == "tv") tvCount++ else movieCount++
        totalMinutes += estimatedMinutes(m) * w.toLong()

        for (g in m.genres) addBucket(genreCounts, g)
        if (m.director.isNotEmpty()) addBucket(directorCounts, m.director)
        val dec = decadeOf(m.year)
        if (dec.isNotEmpty()) addBucket(decadeCounts, dec)

        val disp = posterDisplayUri(m)
        if (disp.isNotEmpty()) {
            cands.add(
                PosterCandidate(
                    pick = PosterPick(
                        key = entryKey(m.mediaType, m.tmdbId),
                        title = m.title,
                        localUri = m.localPosterUri,
                        displayUri = disp,
                        tmdbRating = m.tmdbRating,
                    ),
                    mediaType = m.mediaType,
                    director = m.director.trim(),
                    primaryGenre = m.genres.firstOrNull().orEmpty(),
                    genres = m.genres,
                    hasOverview = !isTrimmedEmpty(m.overview),
                    tmdbVoteCount = m.tmdbVoteCount,
                    watches = w,
                ),
            )
        }
    }

    val genres = toSortedBuckets(genreCounts)
    val directors = toSortedBuckets(directorCounts)
    val decades = toSortedBuckets(decadeCounts)

    val topPosters = mutableListOf<PosterPick>()
    var customPosters = false
    if (customKeys.isNotEmpty()) {
        val candByKey = HashMap<String, PosterPick>(cands.size * 4 / 3 + 1)
        for (c in cands) {
            candByKey.putIfAbsent(c.pick.key, c.pick)
        }
        val seenKeys = HashSet<String>(8)
        for (ck in customKeys) {
            if (topPosters.size >= 6) break
            if (!seenKeys.add(ck)) continue
            val hit = candByKey[ck]
            if (hit != null) topPosters.add(hit)
        }
        if (topPosters.isNotEmpty()) customPosters = true
    }

    if (!customPosters && cands.isNotEmpty()) {
        val topG = HashSet<String>(4).apply {
            for (i in 0 until minOf(3, genres.size)) add(genres[i].label)
        }
        val topD = HashSet<String>(8).apply {
            for (i in 0 until minOf(5, directors.size)) add(directors[i].label)
        }
        var candMovieCnt = 0
        for (c in cands) {
            c.score = featuredScore(c, topG, topD)
            if (c.mediaType != "tv") candMovieCnt++
        }
        val sortedIdx = cands.indices.sortedWith { a, b ->
            // Stable descending by score
            when {
                cands[a].score > cands[b].score -> -1
                cands[a].score < cands[b].score -> 1
                else -> a.compareTo(b)
            }
        }

        val tvCap = if (candMovieCnt >= 4) 2 else 6
        val chosenIdx = mutableListOf<Int>()
        val usedDirs = HashSet<String>()
        val usedGenres = mutableListOf<String>()
        var tvPicked = 0

        for (ci in sortedIdx) {
            if (chosenIdx.size >= 6) break
            val c = cands[ci]
            val isTv = c.mediaType == "tv"
            if (isTv && tvPicked >= tvCap) continue
            if (c.director.isNotEmpty() && c.director in usedDirs) continue
            if (c.primaryGenre.isNotEmpty() && usedGenres.count { it == c.primaryGenre } >= 3) continue
            chosenIdx.add(ci)
            if (c.director.isNotEmpty()) usedDirs.add(c.director)
            if (c.primaryGenre.isNotEmpty()) usedGenres.add(c.primaryGenre)
            if (isTv) tvPicked++
        }

        if (chosenIdx.size == 6 && tvPicked == 0 && candMovieCnt > 0) {
            val strongTv = sortedIdx.firstOrNull { ci ->
                val c = cands[ci]
                c.mediaType == "tv" && c.score >= 7.8
            }
            if (strongTv != null) chosenIdx[5] = strongTv
        }

        if (chosenIdx.size < 6) {
            for (ci in sortedIdx) {
                if (chosenIdx.size >= 6) break
                if (ci !in chosenIdx) chosenIdx.add(ci)
            }
        }

        for (ci in chosenIdx) {
            topPosters.add(cands[ci].pick)
        }
    }

    return ReportSummary(
        periodTitle = periodTitle,
        generatedDate = today,
        totalCount = totalCount,
        movieCount = movieCount,
        tvCount = tvCount,
        totalWatches = totalWatches,
        totalMinutes = totalMinutes,
        durationMain = formatDurationMain(totalMinutes),
        durationSub = formatDurationSub(totalMinutes, totalCount),
        customPosters = customPosters,
        topGenres = genres,
        topDirectors = directors,
        topDecades = decades,
        posters = topPosters,
    )
}

fun formatDurationMain(totalMinutes: Long): String {
    if (totalMinutes <= 0L) return "0 分钟"
    val h = totalMinutes / 60L
    val m = totalMinutes % 60L
    return when {
        h >= 100L -> "$h 小时"
        h > 0L -> if (m == 0L) "$h 小时" else "$h 小时 $m 分"
        else -> "$m 分钟"
    }
}

fun formatDurationSub(totalMinutes: Long, totalCount: Int): String {
    if (totalMinutes <= 0L) return "暂无时长数据"
    if (totalMinutes >= 1440L) {
        val tenths = (totalMinutes * 10L + 720L) / 1440L
        val whole = tenths / 10L
        val frac = tenths % 10L
        return if (frac == 0L) "折合 $whole 天" else "折合 $whole.$frac 天"
    }
    if (totalCount > 1) {
        val avg = (totalMinutes + totalCount / 2L) / totalCount
        return "片均 $avg 分钟"
    }
    if (totalMinutes >= 60L) return "共 $totalMinutes 分钟"
    return "不足 1 小时"
}
