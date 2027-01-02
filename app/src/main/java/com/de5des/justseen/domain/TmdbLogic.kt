package com.de5des.justseen.domain

import com.de5des.justseen.model.ClockDate
import com.de5des.justseen.model.MovieEntry
import com.de5des.justseen.model.TmdbCreator
import com.de5des.justseen.model.TmdbCredits
import com.de5des.justseen.model.TmdbImageItem
import com.de5des.justseen.model.TmdbImages
import com.de5des.justseen.model.TmdbMultiItem
import java.io.File
import java.net.URI

private const val LOWRES_PENALTY = 1.0

fun langCode(idx: Int): String = when (idx) {
    0 -> "zh-CN"
    1 -> "zh-TW"
    else -> "en-US"
}

fun itemTitle(item: TmdbMultiItem): String = if (item.mediaType == "tv") {
    item.name.ifEmpty { item.originalName }
} else {
    item.title.ifEmpty { item.originalTitle }
}

fun itemOriginalTitle(item: TmdbMultiItem): String =
    if (item.mediaType == "tv") item.originalName else item.originalTitle

fun itemReleaseDate(item: TmdbMultiItem): String =
    if (item.mediaType == "tv") item.firstAirDate else item.releaseDate

fun mediaLabel(mediaType: String): String = if (mediaType == "tv") "剧集" else "电影"

fun entryKey(mediaType: String, tmdbId: Long): String = "${mediaType}_$tmdbId"

fun urlEncode(raw: String): String {
    val bytes = raw.toByteArray(Charsets.UTF_8)
    val sb = StringBuilder(bytes.size)
    for (b in bytes) {
        val c = b.toInt() and 0xFF
        val safe = (c in 'a'.code..'z'.code) ||
            (c in 'A'.code..'Z'.code) ||
            (c in '0'.code..'9'.code) ||
            c == '-'.code || c == '_'.code || c == '.'.code || c == '~'.code
        if (safe) {
            sb.append(c.toChar())
        } else {
            sb.append('%')
            sb.append(hexUpper(c shr 4))
            sb.append(hexUpper(c and 0xF))
        }
    }
    return sb.toString()
}

private fun hexUpper(n: Int): Char = if (n < 10) ('0'.code + n).toChar() else ('A'.code + n - 10).toChar()

/**
 * Split trailing 4-digit release year (1880..=2035) from query, e.g. "沙丘 2021" -> ("沙丘", "2021").
 * Sci-fi titles like "银翼杀手 2049" or "赛博朋克 2077" stay intact.
 */
fun splitQueryYear(raw: String): Pair<String, String> {
    val trimmed = raw.trim()
    if (trimmed.length < 6) return trimmed to ""
    val n = trimmed.length
    if (trimmed[n - 5] != ' ') return trimmed to ""
    val yearPart = trimmed.substring(n - 4, n)
    if (!yearPart.all { it in '0'..'9' }) return trimmed to ""
    val yr = yearPart.toInt()
    if (yr !in 1880..2035) return trimmed to ""
    val titlePart = trimmed.substring(0, n - 5).trim()
    return if (titlePart.isEmpty()) trimmed to "" else titlePart to yearPart
}

fun tmdbBaseUrl(proxyHost: String): String {
    val h = proxyHost.trim()
    return when {
        h.isEmpty() -> "https://api.themoviedb.org"
        h.startsWith("http://") || h.startsWith("https://") -> h.trimEnd('/')
        else -> "https://$h"
    }
}

private fun normPosterLang(origLang: String): String {
    val l = toAsciiLower(origLang.trim())
    return if (l == "cn" || l == "yue" || l == "zh-cn" || l == "zh-tw" || l == "zh-hk") "zh" else l
}

/**
 * Builds the TMDB `include_image_language` query parameter so `append_to_response=images`
 * and `/images` never strip original-country or textless posters when `language=zh-CN` is set.
 */
fun buildIncludeImageLanguage(origLang: String): String {
    val ordered = LinkedHashSet<String>(5)
    val raw = toAsciiLower(origLang.trim())
    if (raw.isNotEmpty() && raw.all { it in 'a'..'z' || it == '-' }) {
        ordered.add(raw)
        val norm = normPosterLang(raw)
        if (norm.isNotEmpty()) ordered.add(norm)
    }
    ordered.add("en")
    ordered.add("zh")
    ordered.add("null")
    return ordered.joinToString(",")
}

/**
 * Returns true when [origLang] (or its normalized poster language) is already included in
 * [includeImageLanguages]. Used as a safety check in case search results lacked `original_language`.
 */
fun isPosterLanguageCovered(includeImageLanguages: String, origLang: String): Boolean {
    val raw = toAsciiLower(origLang.trim())
    if (raw.isEmpty()) return true
    val norm = normPosterLang(raw)
    val parts = includeImageLanguages.split(',')
    return raw in parts || (norm.isNotEmpty() && norm in parts)
}

private fun posterQualityScore(item: TmdbImageItem): Double =
    if (item.width in 1L..999L) item.voteAverage - LOWRES_PENALTY else item.voteAverage

/**
 * Prefer highest-rated refined poster in the work's own original_language.
 * Falls back to best-rated en/zh/well-voted textless poster only if no original-language poster exists.
 */
fun pickBestPoster(primary: String?, images: TmdbImages?, origLang: String): String {
    val target = normPosterLang(origLang)
    var origPath = ""
    var origScore = -1000.0
    var origHasVotes = false

    var fbPath = ""
    var fbScore = -1000.0

    images?.posters?.forEach { item ->
        if (item.filePath.isEmpty()) return@forEach
        val sc = posterQualityScore(item)
        val rawLang = item.iso6391
        if (rawLang != null) {
            val lang = normPosterLang(rawLang)
            if (target.isNotEmpty() && lang == target && sc > origScore) {
                origScore = sc
                origPath = item.filePath
                origHasVotes = item.voteAverage > 0.0
            }
            if ((lang == "en" || lang == "zh") && sc > fbScore) {
                fbScore = sc
                fbPath = item.filePath
            }
        } else {
            if (item.voteCount >= 5L && item.voteAverage >= 4.0 && sc > fbScore) {
                fbScore = sc
                fbPath = item.filePath
            }
        }
    }

    if (origPath.isNotEmpty() && (origHasVotes || fbScore <= 0.0)) return origPath
    if (origPath.isNotEmpty() && target == "zh") return origPath
    if (fbPath.isNotEmpty()) return fbPath
    if (origPath.isNotEmpty()) return origPath
    return primary.orEmpty()
}

fun extractDirector(credits: TmdbCredits?, creators: List<TmdbCreator>): String {
    if (creators.isNotEmpty() && creators[0].name.isNotEmpty()) {
        return creators[0].name
    }
    credits?.crew?.forEach { member ->
        if (member.job == "Director" && member.name.isNotEmpty()) {
            return member.name
        }
    }
    return ""
}

fun extractYear(releaseDate: String): String =
    if (releaseDate.length >= 4) releaseDate.substring(0, 4) else ""

fun posterRemoteUrl(path: String): String =
    if (path.isEmpty()) "" else "https://image.tmdb.org/t/p/w500$path"

fun posterDisplayUri(m: MovieEntry): String =
    if (m.localPosterUri.isNotEmpty()) m.localPosterUri else posterRemoteUrl(m.posterPath)

/**
 * Parse a local poster URI/path into a [File] without touching the filesystem (0 stat/exists syscalls).
 * Returns null for blank strings and remote/content URIs.
 */
fun resolveLocalPosterFileNoStat(uri: String): File? {
    if (uri.isBlank()) return null
    val trimmed = uri.trim()
    val path = when {
        trimmed.startsWith("file://") -> {
            val raw = trimmed.removePrefix("file://")
            if (raw.startsWith("/") && raw.indexOf('%') < 0 && raw.indexOf('?') < 0 && raw.indexOf('#') < 0) {
                raw
            } else {
                runCatching { URI(trimmed).path }.getOrNull() ?: raw
            }
        }
        trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("content://", ignoreCase = true) -> return null
        else -> trimmed
    }
    if (path.isBlank()) return null
    return File(path)
}

fun localPosterFileIfExists(uri: String): File? {
    val f = resolveLocalPosterFileNoStat(uri) ?: return null
    return if (f.exists() && f.length() > 0L) f else null
}

fun formatToday(c: ClockDate): String =
    "${c.year}-${formatTwoDigit(c.month)}-${formatTwoDigit(c.day)}"

fun formatTwoDigit(n: Int): String = if (n < 10) "0$n" else "$n"

private fun asciiLowerChar(ch: Char): Char =
    if (ch in 'A'..'Z') (ch.code + 32).toChar() else ch

fun toAsciiLower(s: String): String {
    val sb = StringBuilder(s.length)
    for (ch in s) {
        sb.append(asciiLowerChar(ch))
    }
    return sb.toString()
}

/**
 * Zero-allocation ASCII case-insensitive substring check.
 * [needleLower] must already be ASCII-lowercased (matches `toAsciiLower(haystack).contains(needleLower)`).
 */
fun containsCi(haystack: String, needleLower: String): Boolean {
    val nLen = needleLower.length
    if (nLen == 0) return true
    val hLen = haystack.length
    if (nLen > hLen) return false
    val first = needleLower[0]
    val maxStart = hLen - nLen
    var i = 0
    while (i <= maxStart) {
        if (asciiLowerChar(haystack[i]) == first) {
            var j = 1
            while (j < nLen && asciiLowerChar(haystack[i + j]) == needleLower[j]) {
                j++
            }
            if (j == nLen) return true
        }
        i++
    }
    return false
}

fun joinTags(tags: List<String>): String = tags.joinToString(" / ")

fun formatRating1dp(score: Double): String {
    if (score <= 0.0) return "—"
    val tenths = (score * 10.0 + 0.5).toLong()
    val whole = tenths / 10L
    val frac = tenths % 10L
    return "$whole.$frac"
}
