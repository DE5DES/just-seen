package com.de5des.justseen.data

import com.de5des.justseen.domain.entryKey
import com.de5des.justseen.domain.localPosterFileIfExists
import com.de5des.justseen.model.AppConfig
import com.de5des.justseen.model.AppJson
import com.de5des.justseen.model.MovieEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

private val SAFE_ID_REGEX = Regex("[^0-9a-zA-Z_-]")
private val EXT_REGEX = Regex("\\.[a-z]+$", RegexOption.IGNORE_CASE)

/**
 * Pure local atomic JSON storage with lossless one-time migration from legacy blood-native.json.
 * Legacy blood-native.json is kept untouched as a read-only safety copy after migration.
 */
class AppStorage(
    private val filesDir: File,
    private val httpClient: OkHttpClient,
) {
    private val libraryFile = File(filesDir, "justseen_library.json")
    private val configFile = File(filesDir, "justseen_config.json")
    private val legacyMainFile = File(filesDir, "blood-native.json")
    private val legacyPendingFile = File(filesDir, "blood-native.json.pending")
    private val postersDir = File(filesDir, "posters")

    private val libraryMutex = Mutex()
    private val configMutex = Mutex()

    suspend fun loadMovies(): List<MovieEntry> = withContext(Dispatchers.IO) {
        libraryMutex.withLock {
            if (libraryFile.exists()) {
                readMoviesFile(libraryFile)?.let { return@withLock it }
            }
            val legacyMap = readLegacyStore()
            val rawMovies = legacyMap?.get("movie_library_v1")
            if (!rawMovies.isNullOrBlank()) {
                val migrated = runCatching { AppJson.decodeFromString<List<MovieEntry>>(rawMovies) }.getOrNull()
                if (migrated != null) {
                    writeAtomic(libraryFile, AppJson.encodeToString(migrated))
                    return@withLock migrated
                }
            }
            emptyList()
        }
    }

    suspend fun saveMovies(movies: List<MovieEntry>) = withContext(Dispatchers.IO) {
        libraryMutex.withLock {
            writeAtomic(libraryFile, AppJson.encodeToString(movies))
        }
    }

    suspend fun loadConfig(): AppConfig = withContext(Dispatchers.IO) {
        configMutex.withLock {
            if (configFile.exists()) {
                readConfigFile(configFile)?.let { return@withLock it }
            }
            val legacyMap = readLegacyStore()
            val rawCfg = legacyMap?.get("movie_config_v1")
            if (!rawCfg.isNullOrBlank()) {
                val migrated = runCatching { AppJson.decodeFromString<AppConfig>(rawCfg) }.getOrNull()
                if (migrated != null) {
                    writeAtomic(configFile, AppJson.encodeToString(migrated))
                    return@withLock migrated
                }
            }
            AppConfig()
        }
    }

    suspend fun saveConfig(config: AppConfig) = withContext(Dispatchers.IO) {
        configMutex.withLock {
            writeAtomic(configFile, AppJson.encodeToString(config))
        }
    }

    /**
     * Filter entries missing a valid local cached poster on [Dispatchers.IO] so UI thread never performs
     * synchronous `File.exists()` / `File.length()` syscalls across 900+ items.
     */
    suspend fun filterMissingPosters(
        movies: List<MovieEntry>,
        failedKeys: Set<String>,
        limit: Int,
    ): List<MovieEntry> = withContext(Dispatchers.IO) {
        if (limit <= 0 || movies.isEmpty()) return@withContext emptyList()
        val pending = ArrayList<MovieEntry>(minOf(limit, movies.size))
        for (m in movies) {
            if (pending.size >= limit) break
            if (m.posterPath.isEmpty()) continue
            val key = entryKey(m.mediaType, m.tmdbId)
            if (key in failedKeys) continue
            if (localPosterFileIfExists(m.localPosterUri) == null) {
                pending.add(m)
            }
        }
        pending
    }

    suspend fun cachePoster(url: String, entryKey: String): String = withContext(Dispatchers.IO) {
        if (url.isBlank() || entryKey.isBlank()) return@withContext ""
        if (!postersDir.exists()) postersDir.mkdirs()
        val safeId = entryKey.replace(SAFE_ID_REGEX, "")
        val base = url.substringAfterLast('/')
            .replace(EXT_REGEX, "")
            .replace(SAFE_ID_REGEX, "")
        val dest = File(postersDir, "poster_${safeId}_$base.jpg")
        if (dest.exists() && dest.length() > 0L) {
            return@withContext "file://${dest.absolutePath}"
        }

        val req = Request.Builder().url(url).get().build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@withContext ""
            val bytes = resp.body?.bytes() ?: return@withContext ""
            if (bytes.isEmpty()) return@withContext ""
            val tmp = File(postersDir, "poster_${safeId}_$base.jpg.tmp")
            tmp.writeBytes(bytes)
            if (!tmp.renameTo(dest)) {
                tmp.copyTo(dest, overwrite = true)
                tmp.delete()
            }
            "file://${dest.absolutePath}"
        }
    }

    private fun readMoviesFile(file: File): List<MovieEntry>? =
        runCatching { AppJson.decodeFromString<List<MovieEntry>>(file.readText(Charsets.UTF_8)) }.getOrNull()

    private fun readConfigFile(file: File): AppConfig? =
        runCatching { AppJson.decodeFromString<AppConfig>(file.readText(Charsets.UTF_8)) }.getOrNull()

    private fun readLegacyStore(): Map<String, String>? {
        val candidates = listOf(legacyMainFile, legacyPendingFile)
        for (file in candidates) {
            if (!file.exists()) continue
            val map = runCatching {
                AppJson.decodeFromString<Map<String, String>>(file.readText(Charsets.UTF_8))
            }.getOrNull()
            if (map != null) return map
        }
        return null
    }

    private fun writeAtomic(target: File, content: String) {
        target.parentFile?.mkdirs()
        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.writeText(content, Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
        }
    }
}
