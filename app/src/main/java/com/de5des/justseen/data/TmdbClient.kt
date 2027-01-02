package com.de5des.justseen.data

import com.de5des.justseen.domain.langCode
import com.de5des.justseen.domain.splitQueryYear
import com.de5des.justseen.domain.tmdbBaseUrl
import com.de5des.justseen.domain.urlEncode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

data class HttpReply(
    val ok: Boolean,
    val status: Int,
    val body: String,
)

class TmdbClient(
    private val httpClient: OkHttpClient,
) {
    private fun buildRequest(apiKey: String, proxyHost: String, pathAndQuery: String): Request {
        val base = tmdbBaseUrl(proxyHost)
        val key = apiKey.trim()
        val isBearer = key.length > 40
        val sep = if (pathAndQuery.contains('?')) '&' else '?'
        val url = if (isBearer) {
            "$base$pathAndQuery"
        } else {
            "$base$pathAndQuery${sep}api_key=$key"
        }
        val builder = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .get()
        if (isBearer) {
            builder.header("Authorization", "Bearer $key")
        }
        return builder.build()
    }

    private suspend fun execute(request: Request): HttpReply = withContext(Dispatchers.IO) {
        try {
            httpClient.newCall(request).execute().use { resp ->
                HttpReply(
                    ok = resp.isSuccessful,
                    status = resp.code,
                    body = resp.body?.string().orEmpty(),
                )
            }
        } catch (_: Exception) {
            HttpReply(ok = false, status = 0, body = "")
        }
    }

    suspend fun searchMulti(
        apiKey: String,
        proxyHost: String,
        rawQuery: String,
        langIdx: Int,
    ): HttpReply {
        val (qText, _) = splitQueryYear(rawQuery)
        val q = urlEncode(qText)
        val lang = langCode(langIdx)
        val req = buildRequest(
            apiKey,
            proxyHost,
            "/3/search/multi?query=$q&language=$lang&include_adult=false&page=1",
        )
        return execute(req)
    }

    suspend fun fetchImages(
        apiKey: String,
        proxyHost: String,
        mediaType: String,
        tmdbId: Long,
        includeImageLanguages: String = "",
    ): HttpReply {
        val endpoint = if (mediaType == "tv") "tv" else "movie"
        val filter = if (includeImageLanguages.isNotBlank()) {
            "?include_image_language=$includeImageLanguages"
        } else {
            ""
        }
        return execute(buildRequest(apiKey, proxyHost, "/3/$endpoint/$tmdbId/images$filter"))
    }

    suspend fun fetchDetail(
        apiKey: String,
        proxyHost: String,
        mediaType: String,
        tmdbId: Long,
        langIdx: Int,
        includeImageLanguages: String = "",
    ): HttpReply {
        val lang = langCode(langIdx)
        val endpoint = if (mediaType == "tv") "tv" else "movie"
        val extra = if (langIdx == 0) {
            val inc = includeImageLanguages.ifBlank { "en,zh,null" }
            "&append_to_response=credits,images&include_image_language=$inc"
        } else {
            ""
        }
        return execute(buildRequest(apiKey, proxyHost, "/3/$endpoint/$tmdbId?language=$lang$extra"))
    }

    suspend fun fetchVote(
        apiKey: String,
        proxyHost: String,
        mediaType: String,
        tmdbId: Long,
    ): HttpReply {
        val endpoint = if (mediaType == "tv") "tv" else "movie"
        return execute(buildRequest(apiKey, proxyHost, "/3/$endpoint/$tmdbId?language=en-US"))
    }

    suspend fun searchHeal(
        apiKey: String,
        proxyHost: String,
        mediaType: String,
        title: String,
    ): HttpReply {
        val endpoint = if (mediaType == "tv") "tv" else "movie"
        val q = urlEncode(title.trim())
        return execute(
            buildRequest(
                apiKey,
                proxyHost,
                "/3/search/$endpoint?query=$q&language=zh-CN&include_adult=false&page=1",
            ),
        )
    }
}
