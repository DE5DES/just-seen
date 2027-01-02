package com.de5des.justseen.domain

import com.de5des.justseen.model.AppConfig
import com.de5des.justseen.model.AppJson
import com.de5des.justseen.model.BackupBundle
import com.de5des.justseen.model.ClockDate
import com.de5des.justseen.model.MediaRef
import com.de5des.justseen.model.MovieEntry
import com.de5des.justseen.model.ReportPickEntry
import com.de5des.justseen.model.TmdbMultiItem
import com.de5des.justseen.model.WatchLog
import kotlin.math.abs

const val ONE_HOUR_MS: Long = 3_600_000L
const val ONE_DAY_MS: Long = 86_400_000L
const val UPDATE_MANUAL_COOLDOWN_MS: Long = 10_000L
const val SEVEN_DAYS_MS: Long = 604_800_000L
const val THIRTY_DAYS_MS: Long = 2_592_000_000L

fun displayWatchDate(date: String, unknown: Boolean): String =
    if (unknown || date.trim().isEmpty()) "未知日期" else date

private fun movieMatchesToken(m: MovieEntry, qLower: String): Boolean {
    if (qLower.isEmpty()) return true
    if (containsCi(m.title, qLower)) return true
    if (containsCi(m.originalTitle, qLower)) return true
    if (containsCi(m.director, qLower)) return true
    if (containsCi(m.year, qLower)) return true
    if (containsCi(mediaLabel(m.mediaType), qLower)) return true
    if (containsCi(displayWatchDate(m.watchedDate, m.dateUnknown), qLower)) return true
    if (m.genres.any { containsCi(it, qLower) }) return true
    for (log in m.logs) {
        if (containsCi(displayWatchDate(log.watchedDate, log.dateUnknown), qLower)) return true
        if (log.seasonLabel.isNotEmpty() && containsCi(log.seasonLabel, qLower)) return true
    }
    return false
}

private fun movieMatchesPrepared(m: MovieEntry, qLower: String, tokens: List<String>): Boolean {
    if (qLower.isEmpty()) return true
    if (movieMatchesToken(m, qLower)) return true
    if (tokens.size <= 1) return false
    for (i in tokens.indices) {
        if (!movieMatchesToken(m, tokens[i])) return false
    }
    return true
}

/**
 * Match full query first, then fall back to space-separated AND tokens (e.g. "沙丘 2021", "诺兰 剧情").
 */
fun movieMatchesQuery(m: MovieEntry, rawQuery: String): Boolean {
    val q = toAsciiLower(rawQuery.trim())
    if (q.isEmpty()) return true
    if (movieMatchesToken(m, q)) return true
    if (q.indexOf(' ') < 0 && q.indexOf('\t') < 0) return false
    val tokens = q.split(' ', '\t').filter { it.isNotEmpty() }
    if (tokens.size <= 1) return false
    return tokens.all { movieMatchesToken(m, it) }
}

fun movieBefore(a: MovieEntry, b: MovieEntry): Boolean {
    val aUnk = a.dateUnknown || a.watchedDate.trim().isEmpty()
    val bUnk = b.dateUnknown || b.watchedDate.trim().isEmpty()
    if (aUnk != bUnk) return !aUnk
    if (!aUnk) {
        val cmp = a.watchedDate.compareTo(b.watchedDate)
        if (cmp != 0) return cmp > 0
    }
    return a.updatedAt > b.updatedAt
}

val WatchDateComparator: Comparator<MovieEntry> = Comparator { a, b ->
    when {
        movieBefore(a, b) -> -1
        movieBefore(b, a) -> 1
        else -> 0
    }
}

fun visibleMovies(
    movies: List<MovieEntry>,
    filterMedia: String,
    filterGenre: String,
): List<MovieEntry> {
    return movies.filter { m ->
        if (filterMedia == "电影" && m.mediaType != "movie") return@filter false
        if (filterMedia == "剧集" && m.mediaType != "tv") return@filter false
        if (filterMedia != "全部" && filterGenre.isNotEmpty() && filterGenre !in m.genres) return@filter false
        true
    }.sortedWith(WatchDateComparator)
}

fun localSearchMovies(movies: List<MovieEntry>, query: String): List<MovieEntry> {
    val q = toAsciiLower(query.trim())
    if (q.isEmpty()) return emptyList()
    val tokens = if (q.indexOf(' ') >= 0 || q.indexOf('\t') >= 0) {
        q.split(' ', '\t').filter { it.isNotEmpty() }
    } else {
        emptyList()
    }
    val matched = ArrayList<MovieEntry>()
    for (m in movies) {
        if (movieMatchesPrepared(m, q, tokens)) {
            matched.add(m)
        }
    }
    matched.sortWith(WatchDateComparator)
    return matched
}

fun buildLibraryKeySet(movies: List<MovieEntry>): Set<String> {
    if (movies.isEmpty()) return emptySet()
    val set = HashSet<String>(movies.size * 4 / 3 + 1)
    for (m in movies) {
        set.add(entryKey(m.mediaType, m.tmdbId))
    }
    return set
}

fun collectAllGenres(movies: List<MovieEntry>, filterMedia: String): List<String> {
    val seen = LinkedHashSet<String>()
    for (m in movies) {
        if (filterMedia == "电影" && m.mediaType != "movie") continue
        if (filterMedia == "剧集" && m.mediaType != "tv") continue
        for (g in m.genres) {
            if (g.isNotEmpty()) seen.add(g)
        }
    }
    return seen.toList()
}

fun findMovieIdx(movies: List<MovieEntry>, mediaType: String, tmdbId: Long): Int =
    movies.indexOfFirst { it.tmdbId == tmdbId && it.mediaType == mediaType }

fun parseYearInt(year: String): Int {
    if (year.length < 4) return 0
    val sub = year.substring(0, 4)
    return if (sub.all { it in '0'..'9' }) sub.toInt() else 0
}

fun yearsClose(y1: String, y2: String): Boolean {
    val a = parseYearInt(y1)
    val b = parseYearInt(y2)
    if (a <= 0 || b <= 0) return false
    return abs(a - b) <= 1
}

fun replaceKeyInPicks(picks: List<String>, oldKey: String, newKey: String): Pair<List<String>, Boolean> {
    var changed = false
    val out = picks.map { k ->
        if (k == oldKey) {
            changed = true
            newKey
        } else {
            k
        }
    }
    return out to changed
}

fun replaceConfigReportPickKeys(cfg: AppConfig, oldKey: String, newKey: String): Pair<AppConfig, Boolean> {
    val (mList, c1) = replaceKeyInPicks(cfg.reportPicksMonth, oldKey, newKey)
    val (yList, c2) = replaceKeyInPicks(cfg.reportPicksYear, oldKey, newKey)
    val (aList, c3) = replaceKeyInPicks(cfg.reportPicksAll, oldKey, newKey)
    var c4 = false
    val byPeriod = cfg.reportPicksByPeriod.map { entry ->
        val (keys, ch) = replaceKeyInPicks(entry.keys, oldKey, newKey)
        if (ch) c4 = true
        if (ch) entry.copy(keys = keys) else entry
    }
    val changed = c1 || c2 || c3 || c4
    val next = if (changed) {
        cfg.copy(
            reportPicksMonth = mList,
            reportPicksYear = yList,
            reportPicksAll = aList,
            reportPicksByPeriod = byPeriod,
        )
    } else {
        cfg
    }
    return next to changed
}

fun currentReportPicksFor(
    config: AppConfig,
    scope: String,
    year: Int,
    month: Int,
    clock: ClockDate,
): List<String> {
    if (scope == "all") return config.reportPicksAll
    val pkey = reportPeriodPrefix(scope, year, month)
    config.reportPicksByPeriod.firstOrNull { it.periodKey == pkey }?.let { return it.keys }
    if (scope == "year" && year == clock.year && config.reportPicksYear.isNotEmpty()) {
        return config.reportPicksYear
    }
    if (scope == "month" && year == clock.year && month == clock.month && config.reportPicksMonth.isNotEmpty()) {
        return config.reportPicksMonth
    }
    return emptyList()
}

fun setReportPicksFor(
    config: AppConfig,
    scope: String,
    year: Int,
    month: Int,
    clock: ClockDate,
    picks: List<String>,
): AppConfig {
    if (scope == "all") return config.copy(reportPicksAll = picks)
    val pkey = reportPeriodPrefix(scope, year, month)
    if (picks.isEmpty()) {
        val nextByPeriod = config.reportPicksByPeriod.filter { it.periodKey != pkey }
        return config.copy(
            reportPicksByPeriod = nextByPeriod,
            reportPicksYear = if (scope == "year" && year == clock.year) emptyList() else config.reportPicksYear,
            reportPicksMonth = if (scope == "month" && year == clock.year && month == clock.month) emptyList() else config.reportPicksMonth,
        )
    }
    val idx = config.reportPicksByPeriod.indexOfFirst { it.periodKey == pkey }
    val nextByPeriod = if (idx >= 0) {
        config.reportPicksByPeriod.mapIndexed { i, entry ->
            if (i == idx) entry.copy(keys = picks) else entry
        }
    } else {
        config.reportPicksByPeriod + ReportPickEntry(periodKey = pkey, keys = picks)
    }
    return config.copy(reportPicksByPeriod = nextByPeriod)
}

/**
 * Schedule up to 30 silent rating/vote_count refreshes for the active report scope.
 */
fun buildReportRefreshQueue(
    movies: List<MovieEntry>,
    scope: String,
    year: Int,
    month: Int,
    clock: ClockDate,
    nowMs: Long,
    cap: Int = 30,
): List<MediaRef> {
    val curYear = clock.year
    val queue = ArrayList<MediaRef>(cap)
    val seen = HashSet<String>()

    fun tryAdd(m: MovieEntry) {
        if (queue.size >= cap) return
        val k = entryKey(m.mediaType, m.tmdbId)
        if (seen.add(k)) queue.add(MediaRef(m.mediaType, m.tmdbId))
    }

    // Tier 1: missing vote_count
    for (m in movies) {
        if (queue.size >= cap) break
        if (m.tmdbId <= 0L || m.tmdbMissing || m.tmdbVoteCount > 0L) continue
        if (!inReportPeriod(m, scope, year, month)) continue
        if (m.ratingsUpdatedAt > 0L && nowMs - m.ratingsUpdatedAt < THIRTY_DAYS_MS) continue
        tryAdd(m)
    }
    // Tier 2: recent releases (this/last year) or low-vote titles (<2000) stale >= 7 days
    for (m in movies) {
        if (queue.size >= cap) break
        if (m.tmdbId <= 0L || m.tmdbMissing) continue
        if (!inReportPeriod(m, scope, year, month)) continue
        val yr = parseYearInt(m.year)
        val needsFast = (yr >= curYear - 1) || m.tmdbVoteCount < 2000L
        if (!needsFast) continue
        if (m.ratingsUpdatedAt > 0L && nowMs - m.ratingsUpdatedAt < SEVEN_DAYS_MS) continue
        tryAdd(m)
    }
    // Tier 3: remaining catalog stale >= 30 days (prioritize >= 7.5 candidates)
    for (pass in 0..1) {
        for (m in movies) {
            if (queue.size >= cap) break
            if (m.tmdbId <= 0L || m.tmdbMissing) continue
            if (!inReportPeriod(m, scope, year, month)) continue
            if (pass == 0 && m.tmdbRating < 7.5) continue
            if (m.ratingsUpdatedAt > 0L && nowMs - m.ratingsUpdatedAt < THIRTY_DAYS_MS) continue
            tryAdd(m)
        }
    }
    return queue
}

data class HealMatch(
    val tmdbId: Long,
    val voteCount: Long,
    val voteAverage: Double,
)

fun findExactHealMatch(
    target: MovieEntry,
    candidates: List<TmdbMultiItem>,
    existingMovies: List<MovieEntry>,
): HealMatch? {
    val mt = target.mediaType
    val oldId = target.tmdbId
    val targetT = toAsciiLower(target.title.trim())
    val targetO = toAsciiLower(target.originalTitle.trim())
    var bestId = 0L
    var bestVotes = -1L
    var bestRating = 0.0

    for (item in candidates) {
        if (item.id <= 0L || item.id == oldId) continue
        val candT = if (mt == "tv") item.name else item.title
        val candO = if (mt == "tv") item.originalName else item.originalTitle
        val candDate = if (mt == "tv") item.firstAirDate else item.releaseDate
        val ct = toAsciiLower(candT.trim())
        val co = toAsciiLower(candO.trim())
        val nameExact = (targetT.isNotEmpty() && (ct == targetT || co == targetT)) ||
            (targetO.isNotEmpty() && (co == targetO || ct == targetO))
        if (!nameExact) continue
        if (!yearsClose(target.year, extractYear(candDate))) continue
        if (findMovieIdx(existingMovies, mt, item.id) >= 0) continue
        if (item.voteCount > bestVotes) {
            bestId = item.id
            bestVotes = item.voteCount
            bestRating = item.voteAverage
        }
    }
    return if (bestId > 0L) HealMatch(bestId, bestVotes.coerceAtLeast(1L), bestRating) else null
}

data class RematchOutcome(
    val movies: List<MovieEntry>,
    val config: AppConfig,
    val configChanged: Boolean,
    val targetMediaType: String,
    val targetTmdbId: Long,
    val notice: String,
)

fun applyRematch(
    movies: List<MovieEntry>,
    config: AppConfig,
    oldMediaType: String,
    oldTmdbId: Long,
    incoming: MovieEntry,
    nowMs: Long,
): RematchOutcome? {
    val oldIdx = findMovieIdx(movies, oldMediaType, oldTmdbId)
    if (oldIdx < 0) return null
    val old = movies[oldIdx]
    val newMt = incoming.mediaType
    val newId = incoming.tmdbId
    val oldKey = entryKey(oldMediaType, oldTmdbId)
    val newKey = entryKey(newMt, newId)

    val existingTargetIdx = findMovieIdx(movies, newMt, newId)
    if (existingTargetIdx >= 0 && existingTargetIdx != oldIdx) {
        val target = movies[existingTargetIdx]
        val oldLogs = old.logs.ifEmpty {
            listOf(WatchLog(id = nowMs, watchedDate = old.watchedDate, dateUnknown = old.dateUnknown))
        }
        var watchedDate = target.watchedDate
        var dateUnknown = target.dateUnknown
        val mergedLogs = target.logs.toMutableList()
        for (l in oldLogs) {
            val seasonLabel = if (target.mediaType == "tv" && l.seasonLabel.isEmpty() && old.title.isNotEmpty() && old.title != target.title) {
                old.title
            } else {
                l.seasonLabel
            }
            val merged = l.copy(seasonLabel = seasonLabel)
            if (!merged.dateUnknown && merged.watchedDate.isNotEmpty()) {
                if (dateUnknown || merged.watchedDate >= watchedDate) {
                    watchedDate = merged.watchedDate
                    dateUnknown = false
                }
            }
            mergedLogs.add(merged)
        }
        val updatedTarget = target.copy(
            watchedDate = watchedDate,
            dateUnknown = dateUnknown,
            logs = mergedLogs,
            tmdbRating = if (incoming.tmdbRating > 0.0) incoming.tmdbRating else target.tmdbRating,
            tmdbVoteCount = if (incoming.tmdbVoteCount > 0L) incoming.tmdbVoteCount else target.tmdbVoteCount,
            ratingsUpdatedAt = nowMs,
            tmdbMissing = false,
            updatedAt = nowMs,
        )
        val nextMovies = movies.mapIndexedNotNull { idx, item ->
            when (idx) {
                existingTargetIdx -> updatedTarget
                oldIdx -> null
                else -> item
            }
        }
        val (nextCfg, cfgChanged) = replaceConfigReportPickKeys(config, oldKey, newKey)
        return RematchOutcome(
            movies = nextMovies,
            config = nextCfg,
            configChanged = cfgChanged,
            targetMediaType = newMt,
            targetTmdbId = newId,
            notice = "已合并至「${updatedTarget.title}」",
        )
    }

    val updated = incoming.copy(
        watchedDate = old.watchedDate,
        dateUnknown = old.dateUnknown,
        logs = old.logs,
        createdAt = old.createdAt,
        updatedAt = nowMs,
        ratingsUpdatedAt = nowMs,
        tmdbMissing = false,
        localPosterUri = if (old.posterPath == incoming.posterPath) old.localPosterUri else "",
    )
    val nextMovies = movies.mapIndexed { idx, item -> if (idx == oldIdx) updated else item }
    val (nextCfg, cfgChanged) = if (oldKey != newKey) {
        replaceConfigReportPickKeys(config, oldKey, newKey)
    } else {
        config to false
    }
    return RematchOutcome(
        movies = nextMovies,
        config = nextCfg,
        configChanged = cfgChanged,
        targetMediaType = newMt,
        targetTmdbId = newId,
        notice = "已重新匹配资料",
    )
}

data class BackupMergeOutcome(
    val movies: List<MovieEntry>,
    val added: Int,
    val updated: Int,
)

fun decodeAndMergeBackup(existing: List<MovieEntry>, rawJson: String): BackupMergeOutcome? {
    val bundle = runCatching { AppJson.decodeFromString<BackupBundle>(rawJson) }.getOrNull()
        ?: runCatching {
            val rawList = AppJson.decodeFromString<List<MovieEntry>>(rawJson)
            BackupBundle(movies = rawList)
        }.getOrNull()
        ?: return null

    val result = existing.toMutableList()
    val indexByKey = HashMap<String, Int>(result.size * 4 / 3 + 16)
    for (i in result.indices) {
        val cur = result[i]
        indexByKey.putIfAbsent(entryKey(cur.mediaType, cur.tmdbId), i)
    }
    var added = 0
    var updated = 0
    for (incoming in bundle.movies) {
        val mt = if (incoming.mediaType == "tv") "tv" else "movie"
        val key = entryKey(mt, incoming.tmdbId)
        val idx = indexByKey[key] ?: -1
        if (idx >= 0) {
            val cur = result[idx]
            val keptLocalUri = if (cur.posterPath == incoming.posterPath) cur.localPosterUri else ""
            val voteCount = if (incoming.tmdbVoteCount <= 0L && cur.tmdbVoteCount > 0L) cur.tmdbVoteCount else incoming.tmdbVoteCount
            result[idx] = incoming.copy(
                mediaType = mt,
                localPosterUri = keptLocalUri,
                tmdbVoteCount = voteCount,
            )
            updated++
        } else {
            result.add(incoming.copy(mediaType = mt, localPosterUri = ""))
            indexByKey[key] = result.lastIndex
            added++
        }
    }
    return BackupMergeOutcome(result, added, updated)
}
