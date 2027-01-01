package com.de5des.justseen.data

import com.de5des.justseen.model.AppJson
import com.de5des.justseen.model.UpdateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLDecoder
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

private const val GITHUB_REPO = "DE5DES/just-seen"
private const val RELEASES_LATEST_WEB = "https://github.com/$GITHUB_REPO/releases/latest"
private const val RELEASES_LATEST_API = "https://api.github.com/repos/$GITHUB_REPO/releases/latest"

private val CALVER_REGEX = Regex("^v?(\\d{4})\\.(\\d{2})\\.(\\d{2})-(\\d{2})(\\d{2})Z$", RegexOption.IGNORE_CASE)
private val TAG_PATH_REGEX = Regex("/releases/tag/([^/?#]+)", RegexOption.IGNORE_CASE)

@Serializable
private data class GitHubAssetDto(
    @SerialName("name") val name: String = "",
    @SerialName("browser_download_url") val browserDownloadUrl: String = "",
)

@Serializable
private data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("body") val body: String = "",
    @SerialName("assets") val assets: List<GitHubAssetDto> = emptyList(),
)

fun parseCalVerToCode(versionName: String): Long {
    val m = CALVER_REGEX.matchEntire(versionName.trim()) ?: return 0L
    return runCatching {
        val dt = ZonedDateTime.of(
            m.groupValues[1].toInt(),
            m.groupValues[2].toInt(),
            m.groupValues[3].toInt(),
            m.groupValues[4].toInt(),
            m.groupValues[5].toInt(),
            0,
            0,
            ZoneOffset.UTC,
        )
        dt.toInstant().toEpochMilli() / 60_000L
    }.getOrDefault(0L)
}

fun buildUpdateInfoFromTag(rawTag: String): UpdateInfo? {
    val tag = rawTag.trim()
    val versionName = tag.removePrefix("v").removePrefix("V")
    val versionCode = parseCalVerToCode(versionName)
    if (tag.isEmpty() || versionName.isEmpty() || versionCode <= 0L) return null
    return UpdateInfo(
        versionCode = versionCode,
        versionName = versionName,
        notes = "",
        releaseUrl = "https://github.com/$GITHUB_REPO/releases/tag/$tag",
        apkUrl = "https://github.com/$GITHUB_REPO/releases/download/$tag/JustSeen-$versionName-arm64-v8a.apk",
    )
}

fun parseGitHubReleaseJson(rawJson: String): UpdateInfo? {
    val dto = runCatching { AppJson.decodeFromString<GitHubReleaseDto>(rawJson) }.getOrNull() ?: return null
    val base = buildUpdateInfoFromTag(dto.tagName) ?: return null
    val apkAsset = dto.assets.firstOrNull { asset ->
        asset.name.endsWith("arm64-v8a.apk", ignoreCase = true) && asset.browserDownloadUrl.isNotBlank()
    }
    return UpdateInfo(
        versionCode = base.versionCode,
        versionName = base.versionName,
        notes = dto.body.trim().take(600),
        releaseUrl = dto.htmlUrl.trim().ifEmpty { base.releaseUrl },
        apkUrl = apkAsset?.browserDownloadUrl?.trim().orEmpty().ifEmpty { base.apkUrl },
    )
}

class UpdateChecker(
    private val baseClient: OkHttpClient,
) {
    /**
     * 1. Primary: HEAD /releases/latest (follows 302 redirect to /releases/tag/<tag>, zero API rate limit).
     * 2. Secondary: GitHub Releases API to enrich notes & exact asset URL (silently ignored if rate-limited).
     */
    suspend fun checkLatest(manual: Boolean): UpdateInfo? = withContext(Dispatchers.IO) {
        var resolved: UpdateInfo? = null

        val headClient = baseClient.newBuilder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
        try {
            val reqBuilder = Request.Builder()
                .url(RELEASES_LATEST_WEB)
                .head()
            if (manual) reqBuilder.header("Cache-Control", "no-cache")
            headClient.newCall(reqBuilder.build()).execute().use { resp ->
                val finalUrl = resp.request.url.toString()
                val m = TAG_PATH_REGEX.find(finalUrl)
                val rawTag = m?.groupValues?.getOrNull(1)
                if (!rawTag.isNullOrBlank()) {
                    val decoded = runCatching { URLDecoder.decode(rawTag, "UTF-8") }.getOrDefault(rawTag)
                    resolved = buildUpdateInfoFromTag(decoded)
                }
            }
        } catch (_: Exception) {
            // Fall through to GitHub API fallback
        }

        val apiTimeoutSec = if (resolved != null) 2500L else 4000L
        val apiClient = baseClient.newBuilder()
            .connectTimeout(apiTimeoutSec, TimeUnit.MILLISECONDS)
            .readTimeout(apiTimeoutSec, TimeUnit.MILLISECONDS)
            .build()
        try {
            val apiUrl = if (manual) "$RELEASES_LATEST_API?t=${System.currentTimeMillis()}" else RELEASES_LATEST_API
            val reqBuilder = Request.Builder()
                .url(apiUrl)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "JustSeen")
                .get()
            if (manual) reqBuilder.header("Cache-Control", "no-cache")
            apiClient.newCall(reqBuilder.build()).execute().use { resp ->
                if (resp.isSuccessful) {
                    val parsed = parseGitHubReleaseJson(resp.body?.string().orEmpty())
                    if (parsed != null && (resolved == null || parsed.versionCode >= resolved!!.versionCode)) {
                        resolved = parsed
                    }
                }
            }
        } catch (_: Exception) {
            // Keep HEAD-resolved info silently
        }

        resolved
    }
}
