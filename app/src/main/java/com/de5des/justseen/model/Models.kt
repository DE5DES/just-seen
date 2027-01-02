package com.de5des.justseen.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate

val AppJson: Json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    coerceInputValues = true
    isLenient = true
}

@Immutable
data class ClockDate(
    val year: Int,
    val month: Int,
    val day: Int,
) {
    companion object {
        fun today(): ClockDate {
            val now = LocalDate.now()
            return ClockDate(now.year, now.monthValue, now.dayOfMonth)
        }
    }
}

@Immutable
@Serializable
data class WatchLog(
    @SerialName("id") val id: Long = 0L,
    @SerialName("watched_date") val watchedDate: String = "",
    @SerialName("date_unknown") val dateUnknown: Boolean = false,
    @SerialName("season_label") val seasonLabel: String = "",
)

@Immutable
@Serializable
data class MovieEntry(
    @SerialName("media_type") val mediaType: String = "movie",
    @SerialName("tmdb_id") val tmdbId: Long = 0L,
    @SerialName("title") val title: String = "",
    @SerialName("original_title") val originalTitle: String = "",
    @SerialName("release_date") val releaseDate: String = "",
    @SerialName("year") val year: String = "",
    @SerialName("runtime") val runtime: Long = 0L,
    @SerialName("seasons") val seasons: Long = 0L,
    @SerialName("episodes") val episodes: Long = 0L,
    @SerialName("director") val director: String = "",
    @SerialName("genres") val genres: List<String> = emptyList(),
    @SerialName("overview") val overview: String = "",
    @SerialName("tmdb_rating") val tmdbRating: Double = 0.0,
    @SerialName("tmdb_vote_count") val tmdbVoteCount: Long = 0L,
    @SerialName("ratings_updated_at") val ratingsUpdatedAt: Long = 0L,
    @SerialName("tmdb_missing") val tmdbMissing: Boolean = false,
    @SerialName("poster_path") val posterPath: String = "",
    @SerialName("local_poster_uri") val localPosterUri: String = "",
    @SerialName("watched_date") val watchedDate: String = "",
    @SerialName("date_unknown") val dateUnknown: Boolean = false,
    @SerialName("logs") val logs: List<WatchLog> = emptyList(),
    @SerialName("created_at") val createdAt: Long = 0L,
    @SerialName("updated_at") val updatedAt: Long = 0L,
)

@Immutable
@Serializable
data class ReportPickEntry(
    @SerialName("period_key") val periodKey: String = "",
    @SerialName("keys") val keys: List<String> = emptyList(),
)

@Immutable
@Serializable
data class AppConfig(
    @SerialName("api_key") val apiKey: String = "",
    @SerialName("proxy_host") val proxyHost: String = "",
    @SerialName("view_mode") val viewMode: String = "grid",
    @SerialName("report_picks_month") val reportPicksMonth: List<String> = emptyList(),
    @SerialName("report_picks_year") val reportPicksYear: List<String> = emptyList(),
    @SerialName("report_picks_all") val reportPicksAll: List<String> = emptyList(),
    @SerialName("report_picks_by_period") val reportPicksByPeriod: List<ReportPickEntry> = emptyList(),
    @SerialName("update_last_check_at") val updateLastCheckAt: Long = 0L,
    @SerialName("update_last_fail_at") val updateLastFailAt: Long = 0L,
    @SerialName("ignored_update_code") val ignoredUpdateCode: Long = 0L,
)

@Immutable
@Serializable
data class UpdateInfo(
    @SerialName("versionCode") val versionCode: Long = 0L,
    @SerialName("versionName") val versionName: String = "",
    @SerialName("notes") val notes: String = "",
    @SerialName("releaseUrl") val releaseUrl: String = "",
    @SerialName("apkUrl") val apkUrl: String = "",
)

@Immutable
@Serializable
data class BackupBundle(
    @SerialName("version") val version: Int = 2,
    @SerialName("exported_at") val exportedAt: Long = 0L,
    @SerialName("movies") val movies: List<MovieEntry> = emptyList(),
)

@Immutable
@Serializable
data class TmdbMultiItem(
    @SerialName("id") val id: Long = 0L,
    @SerialName("media_type") val mediaType: String = "",
    @SerialName("original_language") val originalLanguage: String = "",
    @SerialName("title") val title: String = "",
    @SerialName("original_title") val originalTitle: String = "",
    @SerialName("release_date") val releaseDate: String = "",
    @SerialName("name") val name: String = "",
    @SerialName("original_name") val originalName: String = "",
    @SerialName("first_air_date") val firstAirDate: String = "",
    @SerialName("overview") val overview: String = "",
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Long = 0L,
)

@Immutable
@Serializable
data class TmdbMultiResponse(
    @SerialName("results") val results: List<TmdbMultiItem> = emptyList(),
)

@Immutable
@Serializable
data class TmdbGenre(
    @SerialName("id") val id: Long = 0L,
    @SerialName("name") val name: String = "",
)

@Immutable
@Serializable
data class TmdbCrew(
    @SerialName("name") val name: String = "",
    @SerialName("job") val job: String = "",
)

@Immutable
@Serializable
data class TmdbCreator(
    @SerialName("name") val name: String = "",
)

@Immutable
@Serializable
data class TmdbCredits(
    @SerialName("crew") val crew: List<TmdbCrew> = emptyList(),
)

@Immutable
@Serializable
data class TmdbImageItem(
    @SerialName("file_path") val filePath: String = "",
    @SerialName("iso_639_1") val iso6391: String? = null,
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Long = 0L,
    @SerialName("width") val width: Long = 0L,
)

@Immutable
@Serializable
data class TmdbImages(
    @SerialName("posters") val posters: List<TmdbImageItem> = emptyList(),
)

@Immutable
@Serializable
data class TmdbDetailResponse(
    @SerialName("id") val id: Long = 0L,
    @SerialName("original_language") val originalLanguage: String = "",
    @SerialName("title") val title: String = "",
    @SerialName("original_title") val originalTitle: String = "",
    @SerialName("release_date") val releaseDate: String = "",
    @SerialName("runtime") val runtime: Long? = null,
    @SerialName("name") val name: String = "",
    @SerialName("original_name") val originalName: String = "",
    @SerialName("first_air_date") val firstAirDate: String = "",
    @SerialName("number_of_seasons") val numberOfSeasons: Long? = null,
    @SerialName("number_of_episodes") val numberOfEpisodes: Long? = null,
    @SerialName("episode_run_time") val episodeRunTime: List<Long> = emptyList(),
    @SerialName("created_by") val createdBy: List<TmdbCreator> = emptyList(),
    @SerialName("overview") val overview: String = "",
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Long = 0L,
    @SerialName("genres") val genres: List<TmdbGenre> = emptyList(),
    @SerialName("credits") val credits: TmdbCredits? = null,
    @SerialName("images") val images: TmdbImages? = null,
)

@Immutable
@Serializable
data class StatBucket(
    @SerialName("label") val label: String = "",
    @SerialName("count") val count: Int = 0,
)

@Immutable
@Serializable
data class PosterPick(
    @SerialName("key") val key: String = "",
    @SerialName("title") val title: String = "",
    @SerialName("local_uri") val localUri: String = "",
    @SerialName("display_uri") val displayUri: String = "",
    @SerialName("tmdb_rating") val tmdbRating: Double = 0.0,
)

@Immutable
@Serializable
data class ReportSummary(
    @SerialName("period_title") val periodTitle: String = "",
    @SerialName("generated_date") val generatedDate: String = "",
    @SerialName("total_count") val totalCount: Int = 0,
    @SerialName("movie_count") val movieCount: Int = 0,
    @SerialName("tv_count") val tvCount: Int = 0,
    @SerialName("total_watches") val totalWatches: Int = 0,
    @SerialName("total_minutes") val totalMinutes: Long = 0L,
    @SerialName("duration_main") val durationMain: String = "",
    @SerialName("duration_sub") val durationSub: String = "",
    @SerialName("custom_posters") val customPosters: Boolean = false,
    @SerialName("top_genres") val topGenres: List<StatBucket> = emptyList(),
    @SerialName("top_directors") val topDirectors: List<StatBucket> = emptyList(),
    @SerialName("top_decades") val topDecades: List<StatBucket> = emptyList(),
    @SerialName("posters") val posters: List<PosterPick> = emptyList(),
)

@Immutable
data class DraftEntry(
    val movie: MovieEntry = MovieEntry(),
    val isRewatch: Boolean = false,
    val isEditing: Boolean = false,
    val watchedDate: String = "",
    val dateUnknown: Boolean = false,
    val seasonLabel: String = "",
)

@Immutable
data class MediaRef(
    val mediaType: String,
    val tmdbId: Long,
)

@Immutable
data class HomeUiSlice(
    val visibleMovies: List<MovieEntry> = emptyList(),
    val genres: List<String> = emptyList(),
    val movieCount: Int = 0,
    val tvCount: Int = 0,
    val totalCount: Int = 0,
    val isFiltering: Boolean = false,
    val ready: Boolean = false,
)

@Immutable
data class HomeChromeState(
    val loaded: Boolean = false,
    val viewMode: String = "grid",
    val filterMedia: String = "全部",
    val filterGenre: String = "",
    val updateHasNew: Boolean = false,
)

@Immutable
data class NoticeUiState(
    val message: String = "",
    val leaving: Boolean = false,
)

@Immutable
data class NavUiState(
    val screen: Screen = Screen.Home,
    val rematchActive: Boolean = false,
    val modalOrMenuOpen: Boolean = false,
)

@Immutable
data class ModalUiState(
    val updateModalOpen: Boolean = false,
    val updateInfo: UpdateInfo = UpdateInfo(),
    val confirmDeleteOpen: Boolean = false,
)

@Immutable
data class DetailUiSlice(
    val mediaType: String = "",
    val tmdbId: Long = 0L,
    val movie: MovieEntry? = null,
    val detailFromSearch: Boolean = false,
)

@Immutable
data class EditorUiSlice(
    val draft: DraftEntry = DraftEntry(),
    val editorFromSearch: Boolean = false,
)

@Immutable
data class ReportUiSlice(
    val scope: String = "all",
    val activeYear: Int = 0,
    val activeMonth: Int = 0,
    val customPicks: List<String> = emptyList(),
    val summary: ReportSummary = ReportSummary(),
    val availYears: List<Int> = emptyList(),
    val availYms: List<Int> = emptyList(),
    val ready: Boolean = false,
)

@Immutable
sealed interface Screen {
    data object Home : Screen
    data object Search : Screen
    data class Detail(val mediaType: String, val tmdbId: Long) : Screen
    data object Editor : Screen
    data object Report : Screen
    data object ReportPicker : Screen
    data object Settings : Screen
}
