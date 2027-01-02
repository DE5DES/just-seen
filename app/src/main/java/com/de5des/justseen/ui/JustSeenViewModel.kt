package com.de5des.justseen.ui

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil.imageLoader
import coil.memory.MemoryCache
import com.de5des.justseen.BuildConfig
import com.de5des.justseen.JustSeenApp
import com.de5des.justseen.ui.image.posterCacheKey
import com.de5des.justseen.data.AppStorage
import com.de5des.justseen.data.BackupManager
import com.de5des.justseen.data.ReportImageExporter
import com.de5des.justseen.data.TmdbClient
import com.de5des.justseen.data.UpdateChecker
import com.de5des.justseen.domain.ONE_DAY_MS
import com.de5des.justseen.domain.ONE_HOUR_MS
import com.de5des.justseen.domain.UPDATE_MANUAL_COOLDOWN_MS
import com.de5des.justseen.domain.applyRematch
import com.de5des.justseen.domain.buildIncludeImageLanguage
import com.de5des.justseen.domain.buildLibraryKeySet
import com.de5des.justseen.domain.buildReportRefreshQueue
import com.de5des.justseen.domain.collectAllGenres
import com.de5des.justseen.domain.collectReportYearMonths
import com.de5des.justseen.domain.collectReportYears
import com.de5des.justseen.domain.computeReportForPeriod
import com.de5des.justseen.domain.currentReportPicksFor
import com.de5des.justseen.domain.decodeAndMergeBackup
import com.de5des.justseen.domain.entryKey
import com.de5des.justseen.domain.extractDirector
import com.de5des.justseen.domain.extractYear
import com.de5des.justseen.domain.findExactHealMatch
import com.de5des.justseen.domain.findMovieIdx
import com.de5des.justseen.domain.formatToday
import com.de5des.justseen.domain.isPosterLanguageCovered
import com.de5des.justseen.domain.itemOriginalTitle
import com.de5des.justseen.domain.itemReleaseDate
import com.de5des.justseen.domain.itemTitle
import com.de5des.justseen.domain.langCode
import com.de5des.justseen.domain.latestMonthInYear
import com.de5des.justseen.domain.localSearchMovies
import com.de5des.justseen.domain.nextDescInt
import com.de5des.justseen.domain.pickBestPoster
import com.de5des.justseen.domain.posterRemoteUrl
import com.de5des.justseen.domain.prevDescInt
import com.de5des.justseen.domain.replaceConfigReportPickKeys
import com.de5des.justseen.domain.resolveReportPeriod
import com.de5des.justseen.domain.setReportPicksFor
import com.de5des.justseen.domain.splitQueryYear
import com.de5des.justseen.domain.visibleMovies
import com.de5des.justseen.model.AppConfig
import com.de5des.justseen.model.AppJson
import com.de5des.justseen.model.ClockDate
import com.de5des.justseen.model.DraftEntry
import com.de5des.justseen.model.EditorUiSlice
import com.de5des.justseen.model.HomeChromeState
import com.de5des.justseen.model.HomeUiSlice
import com.de5des.justseen.model.MediaRef
import com.de5des.justseen.model.ModalUiState
import com.de5des.justseen.model.MovieEntry
import com.de5des.justseen.model.NavUiState
import com.de5des.justseen.model.NoticeUiState
import com.de5des.justseen.model.ReportUiSlice
import com.de5des.justseen.model.Screen
import com.de5des.justseen.model.TmdbDetailResponse
import com.de5des.justseen.model.TmdbImages
import com.de5des.justseen.model.TmdbMultiItem
import com.de5des.justseen.model.TmdbMultiResponse
import com.de5des.justseen.model.UpdateInfo
import com.de5des.justseen.model.WatchLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.File
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

enum class HapticKind { Light, Select, Medium, Success, Warning, Error }

sealed interface UiEffect {
    data class Haptic(val kind: HapticKind) : UiEffect
    data class ShareBackupFile(val file: File) : UiEffect
    data object PickBackupFile : UiEffect
    data class OpenExternalUrl(val url: String) : UiEffect
    data object ScrollHomeTop : UiEffect
    data object HideKeyboard : UiEffect
}

@Immutable
data class AppUiState(
    val screen: Screen = Screen.Home,
    val loaded: Boolean = false,
    val movies: List<MovieEntry> = emptyList(),
    val config: AppConfig = AppConfig(),

    // Home filters
    val filterMedia: String = "全部",
    val filterGenre: String = "",

    // Settings inline editors
    val settingsKeyOpen: Boolean = false,
    val settingsProxyOpen: Boolean = false,
    val draftApiKey: String = "",
    val draftProxyHost: String = "",

    // Search & detail fetch
    val searchQuery: String = "",
    val searchSubmittedQuery: String = "",
    val searchCompleted: Boolean = false,
    val searching: Boolean = false,
    val searchActiveLang: String = "",
    val searchResults: List<TmdbMultiItem> = emptyList(),
    val searchArtDone: List<Boolean> = emptyList(),
    val fetchingDetail: Boolean = false,
    val fetchingItemKey: String = "",

    // Editor
    val draft: DraftEntry = DraftEntry(),

    // Report
    val reportScope: String = "all",
    val reportYear: Int = 0,
    val reportMonth: Int = 0,
    val reportPeriodOpen: Boolean = false,
    val reportPickerYear: Int = 0,
    val pickerQuery: String = "",
    val exportingReport: Boolean = false,

    // Backup ops
    val exportingJson: Boolean = false,
    val importingJson: Boolean = false,

    // Navigation return-stack origins
    val detailFromSearch: Boolean = false,
    val editorFromSearch: Boolean = false,

    // Rematch mode
    val rematchActive: Boolean = false,
    val rematchMediaType: String = "",
    val rematchTmdbId: Long = 0L,

    // Modals & Notice
    val confirmDeleteTarget: MediaRef? = null,
    val notice: String = "",
    val noticeLeaving: Boolean = false,

    // Update check
    val updateInfo: UpdateInfo = UpdateInfo(),
    val updateHasNew: Boolean = false,
    val updateChecking: Boolean = false,
    val updateManualCheck: Boolean = false,
    val updateModalOpen: Boolean = false,
    val updateHint: String = "",
)

private data class HomeSliceInput(
    val loaded: Boolean,
    val movies: List<MovieEntry>,
    val filterMedia: String,
    val filterGenre: String,
)

private data class ReportSliceInput(
    val movies: List<MovieEntry>,
    val config: AppConfig,
    val reportScope: String,
    val reportYear: Int,
    val reportMonth: Int,
)

private data class SearchHitsInput(
    val movies: List<MovieEntry>,
    val query: String,
    val rematchActive: Boolean,
)

private data class VotePatch(
    val voteCount: Long,
    val voteAverage: Double,
    val updatedAt: Long,
)

class JustSeenViewModel(application: Application) : AndroidViewModel(application) {
    private val httpClient: OkHttpClient = (application as? JustSeenApp)?.httpClient
        ?: OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()

    private val storage = AppStorage(application.filesDir, httpClient)
    private val tmdbClient = TmdbClient(httpClient)
    private val updateChecker = UpdateChecker(httpClient)
    val backupManager = BackupManager(application)
    private val reportExporter = ReportImageExporter(application)

    private val _state = MutableStateFlow(AppUiState())
    val state: StateFlow<AppUiState> = _state.asStateFlow()

    val homeChromeFlow: StateFlow<HomeChromeState> = _state
        .map {
            HomeChromeState(
                loaded = it.loaded,
                viewMode = it.config.viewMode,
                filterMedia = it.filterMedia,
                filterGenre = it.filterGenre,
                updateHasNew = it.updateHasNew,
            )
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, HomeChromeState())

    val noticeFlow: StateFlow<NoticeUiState> = _state
        .map { NoticeUiState(message = it.notice, leaving = it.noticeLeaving) }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, NoticeUiState())

    val navStateFlow: StateFlow<NavUiState> = _state
        .map {
            NavUiState(
                screen = it.screen,
                rematchActive = it.rematchActive,
                modalOrMenuOpen = it.confirmDeleteTarget != null ||
                    it.updateModalOpen ||
                    (it.screen == Screen.Report && it.reportPeriodOpen),
            )
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, NavUiState())

    val modalStateFlow: StateFlow<ModalUiState> = _state
        .map {
            ModalUiState(
                updateModalOpen = it.updateModalOpen,
                updateInfo = it.updateInfo,
                confirmDeleteOpen = it.confirmDeleteTarget != null,
            )
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, ModalUiState())

    val homeSliceFlow: StateFlow<HomeUiSlice> = _state
        .map { HomeSliceInput(it.loaded, it.movies, it.filterMedia, it.filterGenre) }
        .distinctUntilChanged { old, new ->
            old.loaded == new.loaded &&
                old.movies === new.movies &&
                old.filterMedia == new.filterMedia &&
                old.filterGenre == new.filterGenre
        }
        .map { input ->
            var movieCnt = 0
            var tvCnt = 0
            for (m in input.movies) {
                if (m.mediaType == "tv") tvCnt++ else movieCnt++
            }
            HomeUiSlice(
                visibleMovies = visibleMovies(input.movies, input.filterMedia, input.filterGenre),
                genres = collectAllGenres(input.movies, input.filterMedia),
                movieCount = movieCnt,
                tvCount = tvCnt,
                totalCount = input.movies.size,
                isFiltering = input.filterMedia != "全部" || input.filterGenre.isNotEmpty(),
                ready = input.loaded,
            )
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), HomeUiSlice())

    val reportSliceFlow: StateFlow<ReportUiSlice> = _state
        .map { ReportSliceInput(it.movies, it.config, it.reportScope, it.reportYear, it.reportMonth) }
        .distinctUntilChanged { old, new ->
            old.movies === new.movies &&
                old.reportScope == new.reportScope &&
                old.reportYear == new.reportYear &&
                old.reportMonth == new.reportMonth &&
                old.config.reportPicksMonth === new.config.reportPicksMonth &&
                old.config.reportPicksYear === new.config.reportPicksYear &&
                old.config.reportPicksAll === new.config.reportPicksAll &&
                old.config.reportPicksByPeriod === new.config.reportPicksByPeriod
        }
        .map { input ->
            val clk = ClockDate.today()
            val (ry, rm) = resolveReportPeriod(input.movies, input.reportScope, input.reportYear, input.reportMonth, clk)
            val customPicks = currentReportPicksFor(input.config, input.reportScope, ry, rm, clk)
            val summary = computeReportForPeriod(input.movies, input.reportScope, ry, rm, clk, customPicks)
            val availYears = collectReportYears(input.movies)
            val availYms = if (input.reportScope == "month") collectReportYearMonths(input.movies) else emptyList()
            ReportUiSlice(
                scope = input.reportScope,
                activeYear = ry,
                activeMonth = rm,
                customPicks = customPicks,
                summary = summary,
                availYears = availYears,
                availYms = availYms,
                ready = true,
            )
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), ReportUiSlice())

    val libraryKeySetFlow: StateFlow<Set<String>> = _state
        .map { it.movies }
        .distinctUntilChanged { old, new -> old === new }
        .map { movies -> buildLibraryKeySet(movies) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptySet())

    val libraryByKeyFlow: StateFlow<Map<String, MovieEntry>> = _state
        .map { it.movies }
        .distinctUntilChanged { old, new -> old === new }
        .map { movies ->
            val map = HashMap<String, MovieEntry>(movies.size)
            for (m in movies) {
                map[entryKey(m.mediaType, m.tmdbId)] = m
            }
            map
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyMap())

    val editorSliceFlow: StateFlow<EditorUiSlice> = _state
        .map { EditorUiSlice(draft = it.draft, editorFromSearch = it.editorFromSearch) }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, EditorUiSlice())

    fun findMovieNow(mediaType: String, tmdbId: Long): MovieEntry? {
        val list = _state.value.movies
        val idx = findMovieIdx(list, mediaType, tmdbId)
        return if (idx >= 0) list[idx] else null
    }

    fun movieFlowFor(mediaType: String, tmdbId: Long): Flow<MovieEntry?> = _state
        .map { s ->
            val idx = findMovieIdx(s.movies, mediaType, tmdbId)
            if (idx >= 0) s.movies[idx] else null
        }
        .distinctUntilChanged()

    val searchLocalHitsFlow: StateFlow<List<MovieEntry>> = _state
        .map { SearchHitsInput(it.movies, it.searchQuery, it.rematchActive) }
        .distinctUntilChanged { old, new ->
            old.movies === new.movies &&
                old.query == new.query &&
                old.rematchActive == new.rematchActive
        }
        .map { input ->
            if (input.rematchActive || input.query.isBlank()) {
                emptyList()
            } else {
                localSearchMovies(input.movies, input.query)
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    private val _effects = MutableSharedFlow<UiEffect>(extraBufferCapacity = 32)
    val effects: SharedFlow<UiEffect> = _effects.asSharedFlow()

    private var noticeJob: Job? = null
    private var updateHintJob: Job? = null
    private var searchJob: Job? = null
    private var searchArtJob: Job? = null
    private var detailJob: Job? = null
    private var posterCacheJob: Job? = null
    private var reportRefreshJob: Job? = null
    private var lastManualUpdateAt: Long = 0L
    private val failedCacheKeys: MutableSet<String> = Collections.newSetFromMap(ConcurrentHashMap())

    init {
        boot()
    }

    private fun emitEffect(effect: UiEffect) {
        _effects.tryEmit(effect)
    }

    private fun boot() {
        viewModelScope.launch {
            val loadedMovies = storage.loadMovies()
            val loadedCfg = storage.loadConfig()
            val cleanViewMode = if (loadedCfg.viewMode == "timeline") "timeline" else "grid"
            val normalizedCfg = loadedCfg.copy(viewMode = cleanViewMode)

            _state.update {
                it.copy(
                    loaded = true,
                    movies = loadedMovies,
                    config = normalizedCfg,
                    draftApiKey = normalizedCfg.apiKey,
                    draftProxyHost = normalizedCfg.proxyHost,
                )
            }

            startPosterCacheWorker()

            // Silent auto update check 4s after boot
            launch {
                delay(4000L)
                autoCheckUpdate()
            }
        }
    }

    private fun persistMovies(movies: List<MovieEntry>) {
        viewModelScope.launch { storage.saveMovies(movies) }
    }

    private fun persistConfig(config: AppConfig) {
        viewModelScope.launch { storage.saveConfig(config) }
    }

    fun showNotice(text: String, autoHide: Boolean = true) {
        noticeJob?.cancel()
        _state.update { it.copy(notice = text, noticeLeaving = false) }
        if (autoHide) {
            noticeJob = viewModelScope.launch {
                delay(3000L)
                _state.update { it.copy(noticeLeaving = true) }
                delay(320L)
                _state.update { it.copy(notice = "", noticeLeaving = false) }
            }
        }
    }

    fun dismissNotice() {
        val cur = _state.value
        if (cur.notice.isEmpty() || cur.noticeLeaving) return
        noticeJob?.cancel()
        noticeJob = viewModelScope.launch {
            _state.update { it.copy(noticeLeaving = true) }
            delay(260L)
            _state.update { it.copy(notice = "", noticeLeaving = false) }
        }
    }

    private fun clearNoticeNow() {
        noticeJob?.cancel()
        _state.update { it.copy(notice = "", noticeLeaving = false) }
    }

    // --- Navigation & Back ---

    fun handleHardwareBack(): Boolean {
        val s = _state.value
        if (s.confirmDeleteTarget != null) {
            _state.update { it.copy(confirmDeleteTarget = null) }
            return true
        }
        if (s.updateModalOpen) {
            _state.update { it.copy(updateModalOpen = false) }
            return true
        }
        return when (s.screen) {
            Screen.Home -> false
            Screen.Editor -> {
                backFromEditor()
                true
            }
            Screen.Search -> {
                backFromSearch()
                true
            }
            is Screen.Detail -> {
                backFromDetail()
                true
            }
            Screen.Report -> {
                if (s.reportPeriodOpen) {
                    _state.update { it.copy(reportPeriodOpen = false) }
                } else {
                    goHome()
                }
                true
            }
            Screen.ReportPicker -> {
                closeReportPicker()
                true
            }
            Screen.Settings -> {
                goHome()
                true
            }
        }
    }

    fun goHome() {
        emitEffect(UiEffect.HideKeyboard)
        cancelSearchTasks()
        noticeJob?.cancel()
        _state.update {
            it.copy(
                screen = Screen.Home,
                notice = "",
                noticeLeaving = false,
                searchQuery = "",
                searchSubmittedQuery = "",
                searchCompleted = false,
                searching = false,
                searchActiveLang = "",
                searchResults = emptyList(),
                searchArtDone = emptyList(),
                fetchingDetail = false,
                fetchingItemKey = "",
                rematchActive = false,
                rematchMediaType = "",
                rematchTmdbId = 0L,
                detailFromSearch = false,
                editorFromSearch = false,
                reportPeriodOpen = false,
            )
        }
    }

    fun openSearch() {
        cancelSearchTasks()
        noticeJob?.cancel()
        _state.update {
            it.copy(
                screen = Screen.Search,
                notice = "",
                noticeLeaving = false,
                rematchActive = false,
                rematchMediaType = "",
                rematchTmdbId = 0L,
                detailFromSearch = false,
                editorFromSearch = false,
                searchQuery = "",
                searchSubmittedQuery = "",
                searchCompleted = false,
                searching = false,
                searchActiveLang = "",
                searchResults = emptyList(),
                searchArtDone = emptyList(),
                fetchingDetail = false,
                fetchingItemKey = "",
            )
        }
    }

    fun backFromSearch() {
        emitEffect(UiEffect.HideKeyboard)
        cancelSearchTasks()
        noticeJob?.cancel()
        val s = _state.value
        if (s.rematchActive) {
            val rmt = s.rematchMediaType
            val rid = s.rematchTmdbId
            _state.update {
                it.copy(
                    notice = "",
                    noticeLeaving = false,
                    rematchActive = false,
                    rematchMediaType = "",
                    rematchTmdbId = 0L,
                    searchQuery = "",
                    searchSubmittedQuery = "",
                    searchCompleted = false,
                    searching = false,
                    searchResults = emptyList(),
                    searchArtDone = emptyList(),
                    fetchingDetail = false,
                    fetchingItemKey = "",
                    screen = Screen.Detail(rmt, rid),
                )
            }
        } else {
            _state.update {
                it.copy(
                    notice = "",
                    noticeLeaving = false,
                    detailFromSearch = false,
                    editorFromSearch = false,
                    searchQuery = "",
                    searchSubmittedQuery = "",
                    searchCompleted = false,
                    searching = false,
                    searchResults = emptyList(),
                    searchArtDone = emptyList(),
                    fetchingDetail = false,
                    fetchingItemKey = "",
                    screen = Screen.Home,
                )
            }
        }
    }

    fun openDetail(mediaType: String, tmdbId: Long) {
        val fromSearch = _state.value.screen is Screen.Search
        if (fromSearch) emitEffect(UiEffect.HideKeyboard)
        noticeJob?.cancel()
        _state.update {
            it.copy(
                notice = "",
                noticeLeaving = false,
                detailFromSearch = fromSearch,
                fetchingDetail = false,
                fetchingItemKey = "",
                screen = Screen.Detail(mediaType, tmdbId),
            )
        }
    }

    fun backFromDetail() {
        noticeJob?.cancel()
        val fromSearch = _state.value.detailFromSearch
        _state.update {
            it.copy(
                notice = "",
                noticeLeaving = false,
                detailFromSearch = false,
                screen = if (fromSearch) Screen.Search else Screen.Home,
            )
        }
    }

    fun backFromEditor() {
        emitEffect(UiEffect.HideKeyboard)
        noticeJob?.cancel()
        val s = _state.value
        if (s.editorFromSearch) {
            _state.update {
                it.copy(
                    notice = "",
                    noticeLeaving = false,
                    editorFromSearch = false,
                    screen = Screen.Search,
                )
            }
        } else {
            _state.update {
                it.copy(
                    notice = "",
                    noticeLeaving = false,
                    screen = Screen.Detail(s.draft.movie.mediaType, s.draft.movie.tmdbId),
                )
            }
        }
    }

    fun openReport() {
        clearNoticeNow()
        _state.update { it.copy(reportPeriodOpen = false, screen = Screen.Report) }
        triggerSilentReportRefresh()
    }

    fun openSettings() {
        clearNoticeNow()
        _state.update {
            it.copy(
                settingsKeyOpen = false,
                settingsProxyOpen = false,
                draftApiKey = it.config.apiKey,
                draftProxyHost = it.config.proxyHost,
                screen = Screen.Settings,
            )
        }
    }

    // --- Home Actions ---

    fun toggleViewMode() {
        val cur = _state.value.config
        val nextMode = if (cur.viewMode == "grid") "timeline" else "grid"
        val nextCfg = cur.copy(viewMode = nextMode)
        _state.update { it.copy(config = nextCfg) }
        persistConfig(nextCfg)
        emitEffect(UiEffect.Haptic(HapticKind.Select))
    }

    fun scrollHomeTop() {
        emitEffect(UiEffect.ScrollHomeTop)
        emitEffect(UiEffect.Haptic(HapticKind.Light))
    }

    fun setFilterMedia(mt: String) {
        _state.update { it.copy(filterMedia = mt, filterGenre = "") }
        emitEffect(UiEffect.ScrollHomeTop)
        emitEffect(UiEffect.Haptic(HapticKind.Select))
    }

    fun setFilterGenre(genre: String) {
        _state.update { cur ->
            cur.copy(filterGenre = if (cur.filterGenre == genre) "" else genre)
        }
        emitEffect(UiEffect.ScrollHomeTop)
        emitEffect(UiEffect.Haptic(HapticKind.Select))
    }

    fun resetHomeFilters() {
        _state.update { it.copy(filterMedia = "全部", filterGenre = "") }
        emitEffect(UiEffect.Haptic(HapticKind.Select))
    }

    fun hapticLight() = emitEffect(UiEffect.Haptic(HapticKind.Light))

    // --- Unified Search & Rematch ---

    private fun cancelSearchTasks() {
        searchJob?.cancel()
        searchArtJob?.cancel()
        detailJob?.cancel()
    }

    fun editSearchQuery(query: String) {
        val trimmed = query.trim()
        val prev = _state.value
        if (trimmed.isEmpty()) {
            searchJob?.cancel()
            searchArtJob?.cancel()
            clearNoticeNow()
            _state.update {
                it.copy(
                    searchQuery = query,
                    searching = false,
                    fetchingDetail = false,
                    searchSubmittedQuery = "",
                    searchCompleted = false,
                    searchResults = emptyList(),
                    searchArtDone = emptyList(),
                )
            }
        } else if (trimmed != prev.searchSubmittedQuery) {
            if (prev.searching) {
                searchJob?.cancel()
                clearNoticeNow()
            }
            searchArtJob?.cancel()
            _state.update {
                it.copy(
                    searchQuery = query,
                    searching = false,
                    searchCompleted = false,
                    searchResults = emptyList(),
                    searchArtDone = emptyList(),
                )
            }
        } else {
            _state.update { it.copy(searchQuery = query) }
        }
    }

    fun clearSearchQuery() {
        cancelSearchTasks()
        clearNoticeNow()
        _state.update {
            it.copy(
                searchQuery = "",
                searchSubmittedQuery = "",
                searchCompleted = false,
                searching = false,
                searchActiveLang = "",
                searchResults = emptyList(),
                searchArtDone = emptyList(),
                fetchingDetail = false,
            )
        }
        emitEffect(UiEffect.Haptic(HapticKind.Light))
    }

    fun submitSearchKeyboard() {
        val s = _state.value
        if (s.rematchActive) {
            startTmdbSearch()
            return
        }
        viewModelScope.launch {
            val hasLocalHits = withContext(Dispatchers.Default) {
                localSearchMovies(s.movies, s.searchQuery).isNotEmpty()
            }
            if (hasLocalHits) {
                emitEffect(UiEffect.HideKeyboard)
            } else {
                startTmdbSearch()
            }
        }
    }

    fun startTmdbSearch() {
        val s = _state.value
        if (s.searching) return
        if (s.config.apiKey.trim().isEmpty()) {
            showNotice("请先在设置填写 API Key", true)
            emitEffect(UiEffect.Haptic(HapticKind.Warning))
            return
        }
        val trimmed = s.searchQuery.trim()
        if (trimmed.isEmpty()) {
            showNotice("请输入片名", true)
            return
        }
        emitEffect(UiEffect.HideKeyboard)
        clearNoticeNow()
        searchJob?.cancel()
        searchArtJob?.cancel()

        _state.update {
            it.copy(
                searching = true,
                fetchingDetail = false,
                searchSubmittedQuery = trimmed,
                searchCompleted = false,
                searchResults = emptyList(),
                searchArtDone = emptyList(),
            )
        }

        val apiKey = s.config.apiKey
        val proxyHost = s.config.proxyHost
        searchJob = viewModelScope.launch {
            val (_, yearFilter) = splitQueryYear(trimmed)
            var finalResults: List<TmdbMultiItem> = emptyList()
            var finalLangIdx = 0

            for (langIdx in 0..2) {
                val reply = tmdbClient.searchMulti(apiKey, proxyHost, trimmed, langIdx)
                if (!reply.ok) {
                    _state.update { it.copy(searching = false, searchCompleted = true) }
                    showNotice("搜索失败（HTTP ${reply.status}）", true)
                    emitEffect(UiEffect.Haptic(HapticKind.Error))
                    return@launch
                }
                val parsed = withContext(Dispatchers.Default) {
                    runCatching { AppJson.decodeFromString<TmdbMultiResponse>(reply.body) }.getOrNull()
                }
                if (parsed == null) {
                    _state.update { it.copy(searching = false, searchCompleted = true) }
                    showNotice("数据解析失败", true)
                    return@launch
                }
                val filtered = withContext(Dispatchers.Default) {
                    var list = parsed.results.filter { item ->
                        if (item.mediaType != "movie" && item.mediaType != "tv") return@filter false
                        if (yearFilter.length == 4) {
                            extractYear(itemReleaseDate(item)) == yearFilter
                        } else {
                            true
                        }
                    }
                    if (list.isEmpty() && yearFilter.length == 4) {
                        list = parsed.results.filter { it.mediaType == "movie" || it.mediaType == "tv" }
                    }
                    list
                }
                finalLangIdx = langIdx
                if (filtered.isNotEmpty() || langIdx == 2) {
                    finalResults = filtered
                    break
                }
            }

            _state.update {
                it.copy(
                    searching = false,
                    searchCompleted = true,
                    searchActiveLang = langCode(finalLangIdx),
                    searchResults = finalResults,
                    searchArtDone = List(finalResults.size) { false },
                )
            }

            if (finalResults.isEmpty()) {
                showNotice("未找到结果", true)
            } else {
                clearNoticeNow()
                emitEffect(UiEffect.Haptic(HapticKind.Light))
                upgradeSearchPosters(finalResults, apiKey, proxyHost)
            }
        }
    }

    private fun upgradeSearchPosters(items: List<TmdbMultiItem>, apiKey: String, proxyHost: String) {
        searchArtJob?.cancel()
        val artLimit = minOf(items.size, 15)
        searchArtJob = viewModelScope.launch(Dispatchers.Default) {
            for (chunkIndices in (0 until artLimit).chunked(4)) {
                val updates = chunkIndices.map { idx ->
                    async {
                        val item = items[idx]
                        val mt = if (item.mediaType == "tv") "tv" else "movie"
                        val incLangs = if (item.originalLanguage.isNotBlank()) {
                            buildIncludeImageLanguage(item.originalLanguage)
                        } else {
                            ""
                        }
                        val reply = tmdbClient.fetchImages(apiKey, proxyHost, mt, item.id, incLangs)
                        val best = if (reply.ok && reply.body.isNotEmpty()) {
                            runCatching { AppJson.decodeFromString<TmdbImages>(reply.body) }.getOrNull()
                                ?.let { imgs -> pickBestPoster(item.posterPath, imgs, item.originalLanguage) }
                                .orEmpty()
                        } else {
                            ""
                        }
                        idx to best
                    }
                }.awaitAll()

                _state.update { cur ->
                    val nextDone = cur.searchArtDone.toMutableList()
                    var nextResults: MutableList<TmdbMultiItem>? = null
                    for ((idx, best) in updates) {
                        if (idx >= cur.searchResults.size) continue
                        if (idx < nextDone.size) nextDone[idx] = true
                        if (best.isNotEmpty()) {
                            val list = nextResults ?: cur.searchResults.toMutableList().also { nextResults = it }
                            list[idx] = list[idx].copy(posterPath = best)
                        }
                    }
                    cur.copy(
                        searchResults = nextResults ?: cur.searchResults,
                        searchArtDone = nextDone,
                    )
                }
            }
        }
    }

    fun pickSearchItem(idx: Int) {
        val s = _state.value
        if (idx !in s.searchResults.indices) return
        val item = s.searchResults[idx]
        val mt = if (item.mediaType == "tv") "tv" else "movie"
        val itemKey = entryKey(mt, item.id)

        // Normal search tapping already-watched entry opens local Detail immediately (0 network fetch)
        if (!s.rematchActive && findMovieIdx(s.movies, mt, item.id) >= 0) {
            emitEffect(UiEffect.HideKeyboard)
            noticeJob?.cancel()
            _state.update {
                it.copy(
                    notice = "",
                    noticeLeaving = false,
                    fetchingDetail = false,
                    fetchingItemKey = "",
                    detailFromSearch = true,
                    screen = Screen.Detail(mt, item.id),
                )
            }
            return
        }

        if (s.fetchingDetail) return
        val rdate = itemReleaseDate(item)
        var partial = MovieEntry(
            mediaType = mt,
            tmdbId = item.id,
            title = itemTitle(item),
            originalTitle = itemOriginalTitle(item),
            releaseDate = rdate,
            year = extractYear(rdate),
            overview = item.overview,
            tmdbRating = item.voteAverage,
            tmdbVoteCount = item.voteCount,
            posterPath = item.posterPath.orEmpty(),
        )
        noticeJob?.cancel()
        _state.update {
            it.copy(
                notice = "",
                noticeLeaving = false,
                fetchingDetail = true,
                fetchingItemKey = itemKey,
            )
        }

        val apiKey = s.config.apiKey
        val proxyHost = s.config.proxyHost
        val isRematch = s.rematchActive
        val requestedIncludeLangs = buildIncludeImageLanguage(item.originalLanguage)

        detailJob?.cancel()
        detailJob = viewModelScope.launch {
            var failedStatus = -1
            var parseFailed = false

            for (langIdx in 0..2) {
                val reply = tmdbClient.fetchDetail(
                    apiKey = apiKey,
                    proxyHost = proxyHost,
                    mediaType = mt,
                    tmdbId = item.id,
                    langIdx = langIdx,
                    includeImageLanguages = if (langIdx == 0) requestedIncludeLangs else "",
                )
                if (!reply.ok) {
                    failedStatus = reply.status
                    break
                }
                val detail = withContext(Dispatchers.Default) {
                    runCatching { AppJson.decodeFromString<TmdbDetailResponse>(reply.body) }.getOrNull()
                }
                if (detail == null) {
                    parseFailed = true
                    break
                }

                // Safety net: if search item omitted original_language and detail reveals a language
                // not in our requested include_image_language list, fetch its images directly once.
                val resolvedImages: TmdbImages? = if (langIdx == 0 &&
                    !isPosterLanguageCovered(requestedIncludeLangs, detail.originalLanguage)
                ) {
                    val imgReply = tmdbClient.fetchImages(
                        apiKey = apiKey,
                        proxyHost = proxyHost,
                        mediaType = mt,
                        tmdbId = item.id,
                        includeImageLanguages = buildIncludeImageLanguage(detail.originalLanguage),
                    )
                    if (imgReply.ok && imgReply.body.isNotEmpty()) {
                        withContext(Dispatchers.Default) {
                            runCatching { AppJson.decodeFromString<TmdbImages>(imgReply.body) }.getOrNull()
                        } ?: detail.images
                    } else {
                        detail.images
                    }
                } else {
                    detail.images
                }

                partial = withContext(Dispatchers.Default) {
                    val isTv = mt == "tv"
                    val dTitle = if (isTv) detail.name else detail.title
                    val dOrig = if (isTv) detail.originalName else detail.originalTitle
                    val dDate = if (isTv) detail.firstAirDate else detail.releaseDate

                    if (langIdx == 0) {
                        val runtimeVal = if (isTv) {
                            detail.episodeRunTime.firstOrNull { it > 0L } ?: partial.runtime
                        } else {
                            detail.runtime?.takeIf { it > 0L } ?: partial.runtime
                        }
                        val dir = extractDirector(detail.credits, detail.createdBy)
                        val genres = detail.genres.mapNotNull { g -> g.name.takeIf { it.isNotEmpty() } }
                        val bestPoster = pickBestPoster(detail.posterPath, resolvedImages, detail.originalLanguage)
                        partial.copy(
                            title = dTitle.ifEmpty { partial.title },
                            originalTitle = dOrig.ifEmpty { partial.originalTitle },
                            releaseDate = dDate.ifEmpty { partial.releaseDate },
                            year = if (dDate.isNotEmpty()) extractYear(dDate) else partial.year,
                            seasons = if (isTv) (detail.numberOfSeasons ?: 0L) else partial.seasons,
                            episodes = if (isTv) (detail.numberOfEpisodes ?: 0L) else partial.episodes,
                            runtime = runtimeVal,
                            overview = detail.overview.ifEmpty { partial.overview },
                            tmdbRating = if (detail.voteAverage > 0.0) detail.voteAverage else partial.tmdbRating,
                            tmdbVoteCount = if (detail.voteCount > 0L) detail.voteCount else partial.tmdbVoteCount,
                            director = dir.ifEmpty { partial.director },
                            genres = genres.ifEmpty { partial.genres },
                            posterPath = bestPoster.ifEmpty { partial.posterPath },
                        )
                    } else {
                        val genres = detail.genres.mapNotNull { g -> g.name.takeIf { it.isNotEmpty() } }
                        partial.copy(
                            title = partial.title.ifEmpty { dTitle },
                            overview = partial.overview.ifEmpty { detail.overview },
                            genres = partial.genres.ifEmpty { genres },
                        )
                    }
                }

                val needsFallback = (partial.overview.isEmpty() || partial.title.isEmpty()) && langIdx < 2
                if (!needsFallback) break
            }

            if (failedStatus >= 0) {
                if (isRematch) {
                    _state.update { it.copy(fetchingDetail = false, fetchingItemKey = "") }
                    showNotice("详情拉取失败（HTTP $failedStatus），请重试", true)
                    emitEffect(UiEffect.Haptic(HapticKind.Error))
                    return@launch
                }
                openEditorFromSearch(partial, searchIdx = idx)
                showNotice("详情拉取受限（HTTP $failedStatus），已使用基础资料", true)
                return@launch
            }

            if (parseFailed) {
                if (isRematch) {
                    _state.update { it.copy(fetchingDetail = false, fetchingItemKey = "") }
                    showNotice("详情解析失败，请重试", true)
                    emitEffect(UiEffect.Haptic(HapticKind.Error))
                    return@launch
                }
                openEditorFromSearch(partial, searchIdx = idx)
                return@launch
            }

            if (isRematch) {
                finishRematch(partial)
            } else {
                openEditorFromSearch(partial, searchIdx = idx)
            }
        }
    }

    private fun openEditorFromSearch(partial: MovieEntry, searchIdx: Int = -1) {
        val today = formatToday(ClockDate.today())
        emitEffect(UiEffect.HideKeyboard)
        noticeJob?.cancel()
        _state.update { cur ->
            val existingIdx = findMovieIdx(cur.movies, partial.mediaType, partial.tmdbId)
            val movie = if (existingIdx >= 0) cur.movies[existingIdx] else partial
            val isRewatch = existingIdx >= 0
            // Sync upgraded original-country poster back onto the search row so returning to Search stays 100% consistent
            val patchedResults = if (searchIdx in cur.searchResults.indices &&
                partial.posterPath.isNotEmpty() &&
                cur.searchResults[searchIdx].id == partial.tmdbId &&
                cur.searchResults[searchIdx].posterPath != partial.posterPath
            ) {
                cur.searchResults.toMutableList().also { list ->
                    list[searchIdx] = list[searchIdx].copy(posterPath = partial.posterPath)
                }
            } else {
                cur.searchResults
            }
            val patchedArtDone = if (searchIdx in cur.searchArtDone.indices && !cur.searchArtDone[searchIdx]) {
                cur.searchArtDone.toMutableList().also { it[searchIdx] = true }
            } else {
                cur.searchArtDone
            }
            cur.copy(
                notice = "",
                noticeLeaving = false,
                fetchingDetail = false,
                fetchingItemKey = "",
                searchResults = patchedResults,
                searchArtDone = patchedArtDone,
                editorFromSearch = true,
                draft = buildDraft(movie, today, isRewatch = isRewatch, isEditing = false),
                screen = Screen.Editor,
            )
        }
    }

    private fun evictPosterMemoryCache(mediaType: String, tmdbId: Long) {
        val memCache = getApplication<Application>().imageLoader.memoryCache ?: return
        val k = entryKey(mediaType, tmdbId)
        for (tier in arrayOf("grid", "detail", "timeline", "search_local", "report")) {
            memCache.remove(MemoryCache.Key(posterCacheKey(k, tier)))
        }
    }

    private fun finishRematch(incoming: MovieEntry) {
        val s = _state.value
        val oldMt = s.rematchMediaType
        val oldId = s.rematchTmdbId
        val outcome = applyRematch(
            movies = s.movies,
            config = s.config,
            oldMediaType = oldMt,
            oldTmdbId = oldId,
            incoming = incoming,
            nowMs = System.currentTimeMillis(),
        )
        if (outcome == null) {
            goHome()
            return
        }
        evictPosterMemoryCache(oldMt, oldId)
        evictPosterMemoryCache(outcome.targetMediaType, outcome.targetTmdbId)
        _state.update {
            it.copy(
                movies = outcome.movies,
                config = outcome.config,
                fetchingDetail = false,
                fetchingItemKey = "",
                rematchActive = false,
                rematchMediaType = "",
                rematchTmdbId = 0L,
                searchQuery = "",
                searchSubmittedQuery = "",
                searchCompleted = false,
                searching = false,
                searchResults = emptyList(),
                searchArtDone = emptyList(),
                screen = Screen.Detail(outcome.targetMediaType, outcome.targetTmdbId),
            )
        }
        persistMovies(outcome.movies)
        if (outcome.configChanged) persistConfig(outcome.config)
        emitEffect(UiEffect.Haptic(HapticKind.Success))
        showNotice(outcome.notice, true)
        startPosterCacheWorker()
    }

    fun startRematch(mediaType: String, tmdbId: Long) {
        val s = _state.value
        if (s.config.apiKey.trim().isEmpty()) {
            showNotice("请先在设置填写 API Key", true)
            emitEffect(UiEffect.Haptic(HapticKind.Warning))
            return
        }
        val idx = findMovieIdx(s.movies, mediaType, tmdbId)
        if (idx < 0) return
        val q = s.movies[idx].title.trim()
        cancelSearchTasks()
        clearNoticeNow()
        _state.update {
            it.copy(
                rematchActive = true,
                rematchMediaType = mediaType,
                rematchTmdbId = tmdbId,
                detailFromSearch = false,
                editorFromSearch = false,
                searchQuery = q,
                searchSubmittedQuery = "",
                searchCompleted = false,
                searching = false,
                searchResults = emptyList(),
                searchArtDone = emptyList(),
                screen = Screen.Search,
            )
        }
        if (q.isNotEmpty()) {
            startTmdbSearch()
        }
    }

    // --- Editor ---

    private fun buildDraft(m: MovieEntry, today: String, isRewatch: Boolean, isEditing: Boolean): DraftEntry {
        val dateUnknown = if (isEditing) m.dateUnknown else false
        val watchedDate = if (isEditing && !m.dateUnknown && m.watchedDate.isNotEmpty()) m.watchedDate else today
        val seasonLabel = if (m.mediaType == "tv") {
            when {
                isEditing && m.logs.isNotEmpty() -> m.logs.last().seasonLabel
                isRewatch -> "第 ${m.logs.size + 1} 季"
                else -> ""
            }
        } else {
            ""
        }
        return DraftEntry(
            movie = m,
            isRewatch = isRewatch,
            isEditing = isEditing,
            watchedDate = watchedDate,
            dateUnknown = dateUnknown,
            seasonLabel = seasonLabel,
        )
    }

    fun startEditMovie(mediaType: String, tmdbId: Long) {
        val idx = findMovieIdx(_state.value.movies, mediaType, tmdbId)
        if (idx < 0) return
        val m = _state.value.movies[idx]
        val today = formatToday(ClockDate.today())
        _state.update {
            it.copy(
                editorFromSearch = false,
                draft = buildDraft(m, today, isRewatch = false, isEditing = true),
                screen = Screen.Editor,
            )
        }
    }

    fun startRewatchMovie(mediaType: String, tmdbId: Long) {
        val idx = findMovieIdx(_state.value.movies, mediaType, tmdbId)
        if (idx < 0) return
        val m = _state.value.movies[idx]
        val today = formatToday(ClockDate.today())
        _state.update {
            it.copy(
                editorFromSearch = false,
                draft = buildDraft(m, today, isRewatch = true, isEditing = false),
                screen = Screen.Editor,
            )
        }
    }

    fun setDraftDateUnknown(unknown: Boolean) {
        _state.update { cur ->
            val nextDate = if (!unknown && cur.draft.watchedDate.trim().isEmpty()) {
                formatToday(ClockDate.today())
            } else {
                cur.draft.watchedDate
            }
            cur.copy(draft = cur.draft.copy(dateUnknown = unknown, watchedDate = nextDate))
        }
        emitEffect(UiEffect.Haptic(HapticKind.Select))
    }

    fun editDraftDate(date: String) {
        _state.update { cur ->
            cur.copy(draft = cur.draft.copy(watchedDate = date, dateUnknown = false))
        }
    }

    fun editDraftSeason(label: String) {
        _state.update { cur ->
            cur.copy(draft = cur.draft.copy(seasonLabel = label))
        }
    }

    fun setDraftToday() {
        val today = formatToday(ClockDate.today())
        _state.update { cur ->
            cur.copy(draft = cur.draft.copy(watchedDate = today, dateUnknown = false))
        }
        emitEffect(UiEffect.Haptic(HapticKind.Select))
    }

    fun saveDraft() {
        val s = _state.value
        val now = System.currentTimeMillis()
        val unk = s.draft.dateUnknown || s.draft.watchedDate.trim().isEmpty()
        val wdate = if (unk) "" else s.draft.watchedDate.trim()
        val mt = s.draft.movie.mediaType
        val tmdbId = s.draft.movie.tmdbId
        val slabel = if (mt == "tv") s.draft.seasonLabel.trim() else ""

        val nextMovies = s.movies.toMutableList()
        val idx = findMovieIdx(nextMovies, mt, tmdbId)
        if (idx >= 0) {
            val existing = nextMovies[idx]
            val updated = if (s.draft.isRewatch) {
                val newLogs = existing.logs + WatchLog(id = now, watchedDate = wdate, dateUnknown = unk, seasonLabel = slabel)
                val shouldUpdateMain = !unk && (existing.dateUnknown || wdate >= existing.watchedDate)
                existing.copy(
                    updatedAt = now,
                    logs = newLogs,
                    watchedDate = if (shouldUpdateMain) wdate else existing.watchedDate,
                    dateUnknown = if (shouldUpdateMain) false else existing.dateUnknown,
                )
            } else {
                val newLogs = if (existing.logs.isNotEmpty()) {
                    existing.logs.dropLast(1) + existing.logs.last().copy(
                        watchedDate = wdate,
                        dateUnknown = unk,
                        seasonLabel = if (mt == "tv") slabel else existing.logs.last().seasonLabel,
                    )
                } else {
                    listOf(WatchLog(id = now, watchedDate = wdate, dateUnknown = unk, seasonLabel = slabel))
                }
                existing.copy(
                    updatedAt = now,
                    watchedDate = wdate,
                    dateUnknown = unk,
                    logs = newLogs,
                )
            }
            nextMovies[idx] = updated
        } else {
            val created = s.draft.movie.copy(
                watchedDate = wdate,
                dateUnknown = unk,
                createdAt = now,
                updatedAt = now,
                ratingsUpdatedAt = now,
                tmdbMissing = false,
                logs = listOf(WatchLog(id = now, watchedDate = wdate, dateUnknown = unk, seasonLabel = slabel)),
            )
            nextMovies.add(created)
        }

        val wasFromSearch = s.editorFromSearch
        val wasEditing = s.draft.isEditing
        emitEffect(UiEffect.HideKeyboard)
        _state.update { cur ->
            val cleared = if (wasFromSearch) {
                cur.copy(
                    searchQuery = "",
                    searchSubmittedQuery = "",
                    searchCompleted = false,
                    searching = false,
                    searchResults = emptyList(),
                    searchArtDone = emptyList(),
                    editorFromSearch = false,
                    detailFromSearch = false,
                )
            } else {
                cur
            }
            cleared.copy(
                movies = nextMovies,
                screen = Screen.Detail(mt, tmdbId),
            )
        }
        persistMovies(nextMovies)
        emitEffect(UiEffect.Haptic(HapticKind.Success))
        showNotice(if (wasEditing) "已更新" else "已记看过", true)
        startPosterCacheWorker()
    }

    // --- Delete ---

    fun requestDeleteMovie(mediaType: String, tmdbId: Long) {
        _state.update { it.copy(confirmDeleteTarget = MediaRef(mediaType, tmdbId)) }
    }

    fun cancelDeleteMovie() {
        _state.update { it.copy(confirmDeleteTarget = null) }
    }

    fun confirmDeleteMovie() {
        val target = _state.value.confirmDeleteTarget ?: return
        val fromSearch = _state.value.detailFromSearch
        val nextMovies = _state.value.movies.filterNot {
            it.mediaType == target.mediaType && it.tmdbId == target.tmdbId
        }
        _state.update {
            it.copy(
                movies = nextMovies,
                confirmDeleteTarget = null,
                detailFromSearch = false,
                screen = if (fromSearch) Screen.Search else Screen.Home,
            )
        }
        persistMovies(nextMovies)
        emitEffect(UiEffect.Haptic(HapticKind.Medium))
        showNotice("已删除", true)
    }

    // --- Report & Picker ---

    fun activeReportYm(s: AppUiState = _state.value, clock: ClockDate = ClockDate.today()): Pair<Int, Int> =
        resolveReportPeriod(s.movies, s.reportScope, s.reportYear, s.reportMonth, clock)

    fun setReportScope(scope: String) {
        val s = _state.value
        val clk = ClockDate.today()
        var nextYear = s.reportYear
        var nextMonth = s.reportMonth
        var nextPickerYear = s.reportPickerYear

        if (scope == "year") {
            if (nextYear <= 0) {
                nextYear = resolveReportPeriod(s.movies, "year", 0, 0, clk).first
            }
            nextPickerYear = nextYear
        } else if (scope == "month") {
            if (nextYear <= 0 || nextMonth !in 1..12) {
                val (ry, rm) = resolveReportPeriod(s.movies, "month", nextYear, 0, clk)
                nextYear = ry
                nextMonth = rm
            } else {
                val yms = collectReportYearMonths(s.movies)
                val curYm = nextYear * 100 + nextMonth
                if (yms.isNotEmpty() && curYm !in yms) {
                    val mo = latestMonthInYear(yms, nextYear)
                    if (mo > 0) nextMonth = mo
                }
            }
            nextPickerYear = nextYear
        }

        _state.update {
            it.copy(
                reportScope = scope,
                reportYear = nextYear,
                reportMonth = nextMonth,
                reportPickerYear = nextPickerYear,
                reportPeriodOpen = false,
            )
        }
        emitEffect(UiEffect.Haptic(HapticKind.Select))
        triggerSilentReportRefresh()
    }

    fun stepReportPeriod(delta: Int) {
        val s = _state.value
        val clk = ClockDate.today()
        val (ry, rm) = activeReportYm(s, clk)
        if (s.reportScope == "year") {
            val years = collectReportYears(s.movies)
            val target = if (delta < 0) prevDescInt(years, ry) else nextDescInt(years, ry)
            if (target <= 0) return
            _state.update { it.copy(reportYear = target, reportPickerYear = target, reportPeriodOpen = false) }
        } else if (s.reportScope == "month") {
            val yms = collectReportYearMonths(s.movies)
            val target = if (delta < 0) prevDescInt(yms, ry * 100 + rm) else nextDescInt(yms, ry * 100 + rm)
            if (target <= 0) return
            val ny = target / 100
            val nm = target % 100
            _state.update { it.copy(reportYear = ny, reportMonth = nm, reportPickerYear = ny, reportPeriodOpen = false) }
        } else {
            return
        }
        emitEffect(UiEffect.Haptic(HapticKind.Select))
        triggerSilentReportRefresh()
    }

    fun toggleReportPeriodMenu() {
        val s = _state.value
        if (!s.reportPeriodOpen) {
            val (ry, _) = activeReportYm(s, ClockDate.today())
            val availYears = collectReportYears(s.movies)
            val py = if (availYears.isNotEmpty() && ry !in availYears) availYears[0] else ry
            _state.update { it.copy(reportPickerYear = py, reportPeriodOpen = true) }
        } else {
            _state.update { it.copy(reportPeriodOpen = false) }
        }
        emitEffect(UiEffect.Haptic(HapticKind.Light))
    }

    fun selectReportPickerYear(year: Int) {
        _state.update { it.copy(reportPickerYear = year) }
        emitEffect(UiEffect.Haptic(HapticKind.Light))
    }

    fun selectReportYear(year: Int) {
        _state.update { it.copy(reportYear = year, reportPickerYear = year, reportPeriodOpen = false) }
        emitEffect(UiEffect.Haptic(HapticKind.Select))
        triggerSilentReportRefresh()
    }

    fun selectReportMonth(year: Int, month: Int) {
        _state.update { it.copy(reportYear = year, reportMonth = month, reportPickerYear = year, reportPeriodOpen = false) }
        emitEffect(UiEffect.Haptic(HapticKind.Select))
        triggerSilentReportRefresh()
    }

    fun openReportPicker() {
        clearNoticeNow()
        _state.update { it.copy(reportPeriodOpen = false, pickerQuery = "", screen = Screen.ReportPicker) }
        emitEffect(UiEffect.Haptic(HapticKind.Light))
    }

    fun closeReportPicker() {
        emitEffect(UiEffect.HideKeyboard)
        clearNoticeNow()
        _state.update { it.copy(pickerQuery = "", screen = Screen.Report) }
    }

    fun editPickerQuery(q: String) {
        _state.update { it.copy(pickerQuery = q) }
    }

    fun clearPickerQuery() {
        _state.update { it.copy(pickerQuery = "") }
        emitEffect(UiEffect.Haptic(HapticKind.Light))
    }

    fun toggleReportPosterPick(key: String) {
        val s = _state.value
        val clk = ClockDate.today()
        val (ry, rm) = activeReportYm(s, clk)
        val cur = currentReportPicksFor(s.config, s.reportScope, ry, rm, clk)
        if (key in cur) {
            val next = cur.filterNot { it == key }
            val nextCfg = setReportPicksFor(s.config, s.reportScope, ry, rm, clk, next)
            _state.update { it.copy(config = nextCfg) }
            persistConfig(nextCfg)
            clearNoticeNow()
            emitEffect(UiEffect.Haptic(HapticKind.Light))
        } else if (cur.size >= 6) {
            emitEffect(UiEffect.Haptic(HapticKind.Warning))
            showNotice("最多选 6 张，先点已选海报取消", true)
        } else {
            val nextCfg = setReportPicksFor(s.config, s.reportScope, ry, rm, clk, cur + key)
            _state.update { it.copy(config = nextCfg) }
            persistConfig(nextCfg)
            clearNoticeNow()
            emitEffect(UiEffect.Haptic(HapticKind.Select))
        }
    }

    fun resetReportPosterPicks() {
        val s = _state.value
        val clk = ClockDate.today()
        val (ry, rm) = activeReportYm(s, clk)
        val nextCfg = setReportPicksFor(s.config, s.reportScope, ry, rm, clk, emptyList())
        _state.update { it.copy(config = nextCfg) }
        persistConfig(nextCfg)
        emitEffect(UiEffect.Haptic(HapticKind.Select))
        showNotice("已恢复默认精选", true)
    }

    fun exportReportImage() {
        val s = _state.value
        if (s.exportingReport) return

        _state.update { it.copy(exportingReport = true) }
        showNotice("生成长图中...", false)

        viewModelScope.launch {
            val summary = withContext(Dispatchers.Default) {
                val clk = ClockDate.today()
                val (ry, rm) = activeReportYm(s, clk)
                val picks = currentReportPicksFor(s.config, s.reportScope, ry, rm, clk)
                computeReportForPeriod(s.movies, s.reportScope, ry, rm, clk, picks)
            }
            val res = runCatching { reportExporter.exportToGallery(summary) }
            _state.update { it.copy(exportingReport = false) }
            if (res.isSuccess) {
                emitEffect(UiEffect.Haptic(HapticKind.Success))
                showNotice("已存至相册", true)
            } else {
                emitEffect(UiEffect.Haptic(HapticKind.Error))
                showNotice("导出失败：${res.exceptionOrNull()?.message ?: "未知错误"}", true)
            }
        }
    }

    // --- Silent Background Poster Caching (4 concurrent on IO, batched state updates) ---

    private fun startPosterCacheWorker() {
        posterCacheJob?.cancel()
        posterCacheJob = viewModelScope.launch(Dispatchers.IO) {
            val sem = Semaphore(4)
            var unsaved = 0

            while (true) {
                val failedSnapshot = HashSet(failedCacheKeys)
                val pending = storage.filterMissingPosters(
                    movies = _state.value.movies,
                    failedKeys = failedSnapshot,
                    limit = 8,
                )

                if (pending.isEmpty()) break

                val results = pending.map { m ->
                    async {
                        sem.withPermit {
                            val key = entryKey(m.mediaType, m.tmdbId)
                            val url = posterRemoteUrl(m.posterPath)
                            val localUri = runCatching { storage.cachePoster(url, key) }.getOrDefault("")
                            key to localUri
                        }
                    }
                }.awaitAll()

                val cachedByKey = HashMap<String, String>(results.size)
                for ((key, localUri) in results) {
                    if (localUri.isNotEmpty()) {
                        cachedByKey[key] = localUri
                    } else {
                        failedCacheKeys.add(key)
                    }
                }

                if (cachedByKey.isNotEmpty()) {
                    _state.update { cur ->
                        var changed = false
                        val nextMovies = cur.movies.map { movie ->
                            val uri = cachedByKey[entryKey(movie.mediaType, movie.tmdbId)]
                            if (uri != null && movie.localPosterUri != uri) {
                                changed = true
                                movie.copy(localPosterUri = uri)
                            } else {
                                movie
                            }
                        }
                        if (changed) cur.copy(movies = nextMovies) else cur
                    }
                    unsaved += cachedByKey.size
                }

                if (unsaved >= 32) {
                    unsaved = 0
                    storage.saveMovies(_state.value.movies)
                }
            }

            if (unsaved > 0) {
                storage.saveMovies(_state.value.movies)
            }
        }
    }

    // --- Silent Report Ratings Refresh & 404 Auto-Heal (off main thread, batched state updates) ---

    private fun triggerSilentReportRefresh() {
        reportRefreshJob?.cancel()
        val s = _state.value
        val apiKey = s.config.apiKey.trim()
        if (apiKey.isEmpty()) return
        val proxyHost = s.config.proxyHost

        reportRefreshJob = viewModelScope.launch(Dispatchers.Default) {
            val clk = ClockDate.today()
            val (ry, rm) = activeReportYm(s, clk)
            val queue = buildReportRefreshQueue(s.movies, s.reportScope, ry, rm, clk, System.currentTimeMillis())
            if (queue.isEmpty()) return@launch

            val sem = Semaphore(4)
            val healQueue = mutableListOf<MediaRef>()
            var failStreak = 0
            var circuitOpen = false
            var unsaved = 0

            for (batch in queue.chunked(4)) {
                if (circuitOpen) break
                val results = batch.map { ref ->
                    async {
                        sem.withPermit {
                            ref to tmdbClient.fetchVote(apiKey, proxyHost, ref.mediaType, ref.tmdbId)
                        }
                    }
                }.awaitAll()

                val now = System.currentTimeMillis()
                val batchPatches = HashMap<String, VotePatch>(results.size)
                for ((ref, reply) in results) {
                    if (reply.status == 404) {
                        failStreak = 0
                        healQueue.add(ref)
                    } else if (!reply.ok || reply.status == 0) {
                        failStreak++
                        if (failStreak >= 3) {
                            circuitOpen = true
                            break
                        }
                    } else {
                        failStreak = 0
                        val d = runCatching { AppJson.decodeFromString<TmdbDetailResponse>(reply.body) }.getOrNull()
                        if (d != null && d.id > 0L) {
                            batchPatches[entryKey(ref.mediaType, ref.tmdbId)] = VotePatch(
                                voteCount = if (d.voteCount > 0L) d.voteCount else 1L,
                                voteAverage = d.voteAverage,
                                updatedAt = now,
                            )
                        }
                    }
                }

                if (batchPatches.isNotEmpty()) {
                    _state.update { cur ->
                        var changed = false
                        val nextMovies = cur.movies.map { movie ->
                            val patch = batchPatches[entryKey(movie.mediaType, movie.tmdbId)]
                            if (patch != null) {
                                changed = true
                                movie.copy(
                                    tmdbVoteCount = patch.voteCount,
                                    tmdbRating = if (patch.voteAverage > 0.0) patch.voteAverage else movie.tmdbRating,
                                    ratingsUpdatedAt = patch.updatedAt,
                                    tmdbMissing = false,
                                )
                            } else {
                                movie
                            }
                        }
                        if (changed) cur.copy(movies = nextMovies) else cur
                    }
                    unsaved += batchPatches.size
                }

                if (unsaved >= 16) {
                    unsaved = 0
                    storage.saveMovies(_state.value.movies)
                }
            }

            // Silent 404 exact auto-heal (2 concurrent, batched state update per chunk)
            val healSem = Semaphore(2)
            for (batch in healQueue.chunked(2)) {
                val healResults = batch.map { ref ->
                    async {
                        healSem.withPermit {
                            val curMovies = _state.value.movies
                            val idx = findMovieIdx(curMovies, ref.mediaType, ref.tmdbId)
                            if (idx < 0) return@withPermit null
                            val target = curMovies[idx]
                            val reply = tmdbClient.searchHeal(apiKey, proxyHost, ref.mediaType, target.title)
                            val now = System.currentTimeMillis()
                            val match = if (reply.ok && reply.body.isNotEmpty()) {
                                runCatching { AppJson.decodeFromString<TmdbMultiResponse>(reply.body) }.getOrNull()
                                    ?.let { parsed -> findExactHealMatch(target, parsed.results, _state.value.movies) }
                            } else {
                                null
                            }
                            Triple(ref, match, now)
                        }
                    }
                }.awaitAll().filterNotNull()

                if (healResults.isNotEmpty()) {
                    var cfgChanged = false
                    _state.update { cur ->
                        val copy = cur.movies.toMutableList()
                        var nextCfg = cur.config
                        var anyChanged = false
                        for ((ref, match, now) in healResults) {
                            val curIdx = findMovieIdx(copy, ref.mediaType, ref.tmdbId)
                            if (curIdx < 0) continue
                            anyChanged = true
                            if (match != null) {
                                val oldKey = entryKey(ref.mediaType, ref.tmdbId)
                                val newKey = entryKey(ref.mediaType, match.tmdbId)
                                copy[curIdx] = copy[curIdx].copy(
                                    tmdbId = match.tmdbId,
                                    tmdbVoteCount = match.voteCount,
                                    tmdbRating = if (match.voteAverage > 0.0) match.voteAverage else copy[curIdx].tmdbRating,
                                    tmdbMissing = false,
                                    ratingsUpdatedAt = now,
                                )
                                val (updatedCfg, ch) = replaceConfigReportPickKeys(nextCfg, oldKey, newKey)
                                if (ch) {
                                    cfgChanged = true
                                    nextCfg = updatedCfg
                                }
                            } else {
                                copy[curIdx] = copy[curIdx].copy(
                                    tmdbMissing = true,
                                    ratingsUpdatedAt = now,
                                )
                            }
                        }
                        if (anyChanged) cur.copy(movies = copy, config = nextCfg) else cur
                    }
                    unsaved += healResults.size
                    if (cfgChanged) storage.saveConfig(_state.value.config)
                }
            }

            if (unsaved > 0) {
                storage.saveMovies(_state.value.movies)
            }
        }
    }

    // --- Settings & JSON Backup ---

    fun toggleSettingsKeyEditor() {
        val next = !_state.value.settingsKeyOpen
        if (!next) emitEffect(UiEffect.HideKeyboard)
        _state.update {
            it.copy(
                settingsKeyOpen = next,
                settingsProxyOpen = if (next) false else it.settingsProxyOpen,
            )
        }
    }

    fun toggleSettingsProxyEditor() {
        val next = !_state.value.settingsProxyOpen
        if (!next) emitEffect(UiEffect.HideKeyboard)
        _state.update {
            it.copy(
                settingsProxyOpen = next,
                settingsKeyOpen = if (next) false else it.settingsKeyOpen,
            )
        }
    }

    fun editDraftApiKey(v: String) = _state.update { it.copy(draftApiKey = v) }

    fun editDraftProxyHost(v: String) = _state.update { it.copy(draftProxyHost = v) }

    fun saveSettings() {
        emitEffect(UiEffect.HideKeyboard)
        val s = _state.value
        val nextCfg = s.config.copy(
            apiKey = s.draftApiKey.trim(),
            proxyHost = s.draftProxyHost.trim(),
        )
        _state.update {
            it.copy(
                config = nextCfg,
                settingsKeyOpen = false,
                settingsProxyOpen = false,
            )
        }
        persistConfig(nextCfg)
        emitEffect(UiEffect.Haptic(HapticKind.Success))
        showNotice("已保存", true)
    }

    fun startExportJson() {
        val s = _state.value
        if (s.exportingJson) return
        _state.update { it.copy(exportingJson = true) }
        showNotice("导出中...", false)

        viewModelScope.launch {
            val fname = "just-seen-backup-${formatToday(ClockDate.today())}.json"
            val res = runCatching { backupManager.writeBackupFiles(s.movies, fname) }
            _state.update { it.copy(exportingJson = false) }
            if (res.isSuccess) {
                emitEffect(UiEffect.Haptic(HapticKind.Success))
                emitEffect(UiEffect.ShareBackupFile(res.getOrThrow()))
                showNotice("已导出 ${s.movies.size} 部", true)
            } else {
                emitEffect(UiEffect.Haptic(HapticKind.Error))
                showNotice("导出失败：${res.exceptionOrNull()?.message ?: "未知错误"}", true)
            }
        }
    }

    fun startImportJson() {
        if (_state.value.importingJson) return
        _state.update { it.copy(importingJson = true) }
        showNotice("选择备份文件...", false)
        emitEffect(UiEffect.PickBackupFile)
    }

    fun onBackupFilePicked(uri: Uri?) {
        if (uri == null) {
            _state.update { it.copy(importingJson = false) }
            showNotice("已取消导入", true)
            return
        }
        viewModelScope.launch {
            val rawRes = runCatching { backupManager.readTextFromUri(uri) }
            _state.update { it.copy(importingJson = false) }
            if (rawRes.isFailure) {
                emitEffect(UiEffect.Haptic(HapticKind.Error))
                showNotice("导入失败：${rawRes.exceptionOrNull()?.message ?: "读取出错"}", true)
                return@launch
            }
            val body = rawRes.getOrThrow()
            if (body.trim().isEmpty()) {
                showNotice("已取消导入", true)
                return@launch
            }
            val merged = withContext(Dispatchers.Default) {
                decodeAndMergeBackup(_state.value.movies, body)
            }
            if (merged == null) {
                emitEffect(UiEffect.Haptic(HapticKind.Error))
                showNotice("JSON 格式不匹配，导入未执行", true)
                return@launch
            }
            failedCacheKeys.clear()
            _state.update { it.copy(movies = merged.movies) }
            persistMovies(merged.movies)
            emitEffect(UiEffect.Haptic(HapticKind.Success))
            showNotice("导入完成：新增 ${merged.added} 部，更新 ${merged.updated} 部", true)
            startPosterCacheWorker()
        }
    }

    // --- App Update Check ---

    private fun autoCheckUpdate() {
        val s = _state.value
        if (s.updateChecking) return
        val now = System.currentTimeMillis()
        if (s.config.updateLastCheckAt > 0L && now - s.config.updateLastCheckAt < ONE_DAY_MS) return
        if (s.config.updateLastFailAt > 0L && now - s.config.updateLastFailAt < ONE_HOUR_MS) return
        runUpdateCheck(manual = false)
    }

    fun tapVersionRow() {
        val s = _state.value
        if (s.updateHasNew) {
            _state.update { it.copy(updateModalOpen = true) }
            emitEffect(UiEffect.Haptic(HapticKind.Select))
            return
        }
        if (s.updateChecking) return
        val now = System.currentTimeMillis()
        if (lastManualUpdateAt > 0L && now - lastManualUpdateAt < UPDATE_MANUAL_COOLDOWN_MS) return
        lastManualUpdateAt = now
        updateHintJob?.cancel()
        _state.update { it.copy(updateHint = "") }
        emitEffect(UiEffect.Haptic(HapticKind.Light))
        runUpdateCheck(manual = true)
    }

    private fun runUpdateCheck(manual: Boolean) {
        _state.update { it.copy(updateChecking = true, updateManualCheck = manual) }
        viewModelScope.launch {
            val info = updateChecker.checkLatest(manual)
            val now = System.currentTimeMillis()
            _state.update { it.copy(updateChecking = false, updateManualCheck = false) }

            if (info == null || info.versionCode <= 0L || info.versionName.isBlank()) {
                val nextCfg = _state.value.config.copy(updateLastFailAt = now)
                _state.update { it.copy(config = nextCfg) }
                persistConfig(nextCfg)
                if (manual) showTransientUpdateHint("暂时无法检查")
                return@launch
            }

            val curCfg = _state.value.config
            val isNew = info.versionCode > BuildConfig.VERSION_CODE.toLong() &&
                info.versionCode != curCfg.ignoredUpdateCode
            val nextCfg = curCfg.copy(updateLastCheckAt = now)
            _state.update {
                it.copy(
                    config = nextCfg,
                    updateInfo = info,
                    updateHasNew = isNew,
                    updateHint = if (isNew) "" else it.updateHint,
                    updateModalOpen = if (isNew && manual) true else it.updateModalOpen,
                )
            }
            persistConfig(nextCfg)

            if (isNew && manual) {
                emitEffect(UiEffect.Haptic(HapticKind.Success))
            } else if (!isNew && manual) {
                showTransientUpdateHint("已是最新")
            }
        }
    }

    private fun showTransientUpdateHint(text: String) {
        updateHintJob?.cancel()
        _state.update { it.copy(updateHint = text) }
        updateHintJob = viewModelScope.launch {
            delay(2000L)
            _state.update { it.copy(updateHint = "") }
        }
    }

    fun closeUpdateModal() = _state.update { it.copy(updateModalOpen = false) }

    fun openUpdateDownload() {
        val info = _state.value.updateInfo
        val target = info.apkUrl.trim().ifEmpty { info.releaseUrl.trim() }
        if (target.isNotEmpty()) {
            emitEffect(UiEffect.OpenExternalUrl(target))
            emitEffect(UiEffect.Haptic(HapticKind.Select))
        }
        _state.update { it.copy(updateModalOpen = false) }
    }

    fun ignoreCurrentUpdate() {
        val s = _state.value
        val nextCfg = if (s.updateInfo.versionCode > 0L) {
            s.config.copy(ignoredUpdateCode = s.updateInfo.versionCode)
        } else {
            s.config
        }
        _state.update {
            it.copy(
                config = nextCfg,
                updateHasNew = false,
                updateModalOpen = false,
            )
        }
        persistConfig(nextCfg)
        emitEffect(UiEffect.Haptic(HapticKind.Light))
    }
}
