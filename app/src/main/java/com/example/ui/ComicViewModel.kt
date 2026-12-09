package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ComicRepository
import com.example.data.UserComicPreferences
import com.example.data.UserPreferencesRepository
import com.example.model.AiptMonthOption
import com.example.model.AiptPublisherFilter
import com.example.model.AiptSolicitItem
import com.example.model.ComicCharacterCredit
import com.example.model.ComicGenre
import com.example.model.ComicReadingOrderGuide
import com.example.model.ComicSeries
import com.example.model.ComicStoryArcRef
import com.example.model.ComicStrip
import com.example.model.ComicVariantCover
import com.example.model.ExploreSortOption
import com.example.model.HomeSpotlightTab
import com.example.model.IssueTimelineEntry
import com.example.model.LibraryShelfStatus
import com.example.model.LiveWebcomicStrip
import com.example.model.MoodTag
import com.example.model.ReadingOrderStep
import com.example.model.UpcomingStripRelease
import com.example.model.WorldComicItem
import com.example.model.WorldIssueEdition
import com.example.model.WorldSource
import com.example.notifications.ReleaseAlertHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface LiveXkcdUiState {
    data object Idle : LiveXkcdUiState
    data object Loading : LiveXkcdUiState
    data class Success(val comic: LiveWebcomicStrip) : LiveXkcdUiState
    data class Error(val message: String) : LiveXkcdUiState
}

sealed interface WorldVaultUiState {
    data object Loading : WorldVaultUiState
    data class Success(val items: List<WorldComicItem>) : WorldVaultUiState
    data class Error(val message: String) : WorldVaultUiState
}

sealed interface WorldIssueHistoryState {
    data object Idle : WorldIssueHistoryState
    data object Loading : WorldIssueHistoryState
    data class Success(val editions: List<WorldIssueEdition>) : WorldIssueHistoryState
    data class Error(val message: String) : WorldIssueHistoryState
}

sealed interface AiptSixMonthUiState {
    data object Loading : AiptSixMonthUiState
    data class Success(val items: List<AiptSolicitItem>) : AiptSixMonthUiState
    data class Error(val message: String) : AiptSixMonthUiState
}

data class ComicUiState(
    val allSeries: List<ComicSeries> = emptyList(),
    val featuredStrip: ComicStrip? = null,
    val randomMixStrips: List<ComicStrip> = emptyList(),
    val labActiveStrip: ComicStrip? = null,
    val labRollTick: Int = 0,
    val searchQuery: String = "",
    val selectedGenre: ComicGenre? = null,
    val sortOption: ExploreSortOption = ExploreSortOption.POPULAR,
    val filteredSeries: List<ComicSeries> = emptyList(),
    val filteredStrips: List<ComicStrip> = emptyList(),
    val preferences: UserComicPreferences = UserComicPreferences(),
    val liveXkcdState: LiveXkcdUiState = LiveXkcdUiState.Idle,
    val showXkcdAltText: Boolean = false,
    val worldQuery: String = "",
    val worldSourceFilter: WorldSource? = null,
    val worldPage: Int = 1,
    val isLoadingMoreWorld: Boolean = false,
    val worldVaultState: WorldVaultUiState = WorldVaultUiState.Loading,
    val worldSpotlight: WorldComicItem? = null,
    val isWorldRandomLoading: Boolean = false,
    val upcomingStrips: List<UpcomingStripRelease> = emptyList(),
    val issueCalendar: List<IssueTimelineEntry> = emptyList(),
    val liveCalendarIssues: List<WorldComicItem> = emptyList(),
    val isCalendarLoading: Boolean = false,
    val worldIssueHistoryState: WorldIssueHistoryState = WorldIssueHistoryState.Idle,
    val homeSpotlightTab: HomeSpotlightTab = HomeSpotlightTab.FOR_YOU,
    val isComicVineConfigured: Boolean = false,
    val aiptMonthOptions: List<AiptMonthOption> = emptyList(),
    val selectedAiptPublisher: AiptPublisherFilter = AiptPublisherFilter.ALL,
    val selectedAiptMonthKey: String? = null,
    val aiptSearchQuery: String = "",
    val aiptSolicitsState: AiptSixMonthUiState = AiptSixMonthUiState.Loading,
    val aiptRandomSpotlight: AiptSolicitItem? = null,
    val issueCharactersMap: Map<Int, List<ComicCharacterCredit>> = emptyMap(),
    val loadingIssueCharacterIds: Set<Int> = emptySet(),
    val issueVariantsMap: Map<Int, List<ComicVariantCover>> = emptyMap(),
    val issueStoryArcsMap: Map<Int, List<ComicStoryArcRef>> = emptyMap(),
    val readingOrderGuides: List<ComicReadingOrderGuide> = emptyList(),
    val statusBannerMessage: String? = null
)

class ComicViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ComicRepository()
    private val prefsRepository = UserPreferencesRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(
        ComicUiState(
            allSeries = repository.allSeries,
            featuredStrip = repository.getFeaturedTodayStrip(),
            randomMixStrips = repository.pickRandomMix(3),
            labActiveStrip = repository.pickRandomStrip(),
            filteredSeries = repository.allSeries,
            upcomingStrips = repository.getUpcomingStripSchedule(),
            issueCalendar = repository.getChronologicalIssueCalendar(),
            worldSourceFilter = if (repository.isComicVineConfigured()) WorldSource.COMICVINE else null,
            isComicVineConfigured = repository.isComicVineConfigured(),
            aiptMonthOptions = repository.getUpcomingSixMonthOptions(),
            readingOrderGuides = repository.getReadingOrderGuides()
        )
    )
    val uiState: StateFlow<ComicUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            prefsRepository.preferencesFlow.collect { prefs ->
                _uiState.update { it.copy(preferences = prefs) }
            }
        }
        loadWorldComics()
        loadAiptSixMonthSolicitations()
        if (repository.isComicVineConfigured()) {
            loadLiveCalendarIssues()
        }
    }

    fun loadLiveCalendarIssues() {
        if (!repository.isComicVineConfigured()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isCalendarLoading = true) }
            val result = repository.fetchLiveComicVineReleaseCalendar(page = 1)
            _uiState.update { state ->
                state.copy(
                    isCalendarLoading = false,
                    liveCalendarIssues = result.getOrNull() ?: state.liveCalendarIssues
                )
            }
        }
    }

    fun selectHomeSpotlightTab(tab: HomeSpotlightTab) {
        _uiState.update { it.copy(homeSpotlightTab = tab) }
    }

    fun getSeriesById(seriesId: String): ComicSeries? = repository.getSeriesById(seriesId)

    fun getStripById(stripId: String): ComicStrip? = repository.getStripById(stripId)

    fun getSeriesForStrip(stripId: String): ComicSeries? = repository.getSeriesForStrip(stripId)

    fun getAdjacentStrip(stripId: String, offset: Int): ComicStrip? =
        repository.getAdjacentStrip(stripId, offset)

    fun updateSearchQuery(query: String) {
        _uiState.update { current ->
            current.copy(
                searchQuery = query,
                filteredSeries = repository.filterSeries(query, current.selectedGenre, current.sortOption),
                filteredStrips = repository.filterStrips(query, current.selectedGenre)
            )
        }
    }

    fun selectGenre(genre: ComicGenre?) {
        _uiState.update { current ->
            current.copy(
                selectedGenre = genre,
                filteredSeries = repository.filterSeries(current.searchQuery, genre, current.sortOption),
                filteredStrips = repository.filterStrips(current.searchQuery, genre)
            )
        }
    }

    fun clearSearchAndGenre() {
        _uiState.update { current ->
            current.copy(
                searchQuery = "",
                selectedGenre = null,
                filteredSeries = repository.filterSeries("", null, current.sortOption),
                filteredStrips = emptyList()
            )
        }
    }

    fun selectSortOption(option: ExploreSortOption) {
        _uiState.update { current ->
            current.copy(
                sortOption = option,
                filteredSeries = repository.filterSeries(current.searchQuery, current.selectedGenre, option)
            )
        }
    }

    fun shuffleTodayMix() {
        val currentIds = _uiState.value.randomMixStrips.map { it.id }.toSet()
        _uiState.update {
            it.copy(randomMixStrips = repository.pickRandomMix(3, excludeIds = currentIds))
        }
    }

    fun rollFeaturedStripRandom() {
        val currentId = _uiState.value.featuredStrip?.id
        val next = repository.pickRandomStrip(excludeId = currentId)
        _uiState.update { it.copy(featuredStrip = next) }
        recordRandomRoll(next.id)
    }

    fun rollRandomStripForNavigation(
        genre: ComicGenre? = null,
        mood: MoodTag? = null,
        excludeId: String? = null
    ): ComicStrip {
        val picked = when {
            genre != null -> repository.pickRandomStripByGenre(genre, excludeId)
            mood != null -> repository.pickRandomStripByMood(mood, excludeId)
            else -> repository.pickRandomStrip(excludeId)
        }
        recordRandomRoll(picked.id)
        return picked
    }

    fun rollRandomStripInSeries(seriesId: String, excludeId: String? = null): ComicStrip? {
        val picked = repository.pickRandomStripInSeries(seriesId, excludeId) ?: return null
        recordRandomRoll(picked.id)
        return picked
    }

    fun rollRandomSeries(fromFiltered: Boolean = false, excludeId: String? = null): ComicSeries {
        val pool = if (fromFiltered) _uiState.value.filteredSeries else _uiState.value.allSeries
        return repository.pickRandomSeries(pool, excludeId)
    }

    fun rollLabRandomStrip(mood: MoodTag? = null, genre: ComicGenre? = null) {
        val currentId = _uiState.value.labActiveStrip?.id
        val picked = when {
            mood != null -> repository.pickRandomStripByMood(mood, currentId)
            genre != null -> repository.pickRandomStripByGenre(genre, currentId)
            else -> repository.pickRandomStrip(currentId)
        }
        _uiState.update {
            it.copy(
                labActiveStrip = picked,
                labRollTick = it.labRollTick + 1
            )
        }
        recordRandomRoll(picked.id)
    }

    fun rollRandomFromSaved(): ComicStrip? {
        val prefs = _uiState.value.preferences
        val savedStripPool = mutableListOf<ComicStrip>()
        prefs.bookmarkedStripIds.mapNotNullTo(savedStripPool) { repository.getStripById(it) }
        prefs.favoriteSeriesIds.forEach { seriesId ->
            repository.getSeriesById(seriesId)?.strips?.let { savedStripPool.addAll(it) }
        }
        if (savedStripPool.isEmpty()) return null
        val distinct = savedStripPool.distinctBy { it.id }
        val picked = distinct.random()
        recordRandomRoll(picked.id)
        return picked
    }

    fun toggleFavoriteSeries(seriesId: String) {
        viewModelScope.launch {
            prefsRepository.toggleFavoriteSeries(seriesId)
        }
    }

    fun toggleBookmarkStrip(stripId: String) {
        viewModelScope.launch {
            prefsRepository.toggleBookmarkStrip(stripId)
        }
    }

    fun markStripRead(stripId: String) {
        viewModelScope.launch {
            prefsRepository.markStripRead(stripId)
        }
    }

    private fun recordRandomRoll(stripId: String) {
        viewModelScope.launch {
            prefsRepository.recordRandomRoll(stripId)
        }
    }

    fun loadLatestLiveXkcd() {
        viewModelScope.launch {
            _uiState.update { it.copy(liveXkcdState = LiveXkcdUiState.Loading, showXkcdAltText = false) }
            val result = repository.fetchLatestLiveXkcd()
            _uiState.update { state ->
                state.copy(
                    liveXkcdState = result.fold(
                        onSuccess = { LiveXkcdUiState.Success(it) },
                        onFailure = { LiveXkcdUiState.Error(it.localizedMessage ?: "Offline or unavailable") }
                    )
                )
            }
        }
    }

    fun rollRandomLiveXkcd() {
        val currentNum = (_uiState.value.liveXkcdState as? LiveXkcdUiState.Success)?.comic?.number
        viewModelScope.launch {
            _uiState.update { it.copy(liveXkcdState = LiveXkcdUiState.Loading, showXkcdAltText = false) }
            val result = repository.fetchRandomLiveXkcd(excludeNum = currentNum)
            _uiState.update { state ->
                state.copy(
                    liveXkcdState = result.fold(
                        onSuccess = { LiveXkcdUiState.Success(it) },
                        onFailure = { LiveXkcdUiState.Error(it.localizedMessage ?: "Check connection to fetch live XKCD") }
                    )
                )
            }
        }
    }

    fun toggleXkcdAltText() {
        _uiState.update { it.copy(showXkcdAltText = !it.showXkcdAltText) }
    }

    fun updateWorldQuery(query: String) {
        _uiState.update { it.copy(worldQuery = query) }
    }

    fun selectWorldSource(source: WorldSource?) {
        _uiState.update { it.copy(worldSourceFilter = source, worldPage = 1) }
        loadWorldComics()
    }

    fun loadWorldComics() {
        val q = _uiState.value.worldQuery
        val src = _uiState.value.worldSourceFilter
        viewModelScope.launch {
            _uiState.update { it.copy(worldVaultState = WorldVaultUiState.Loading, worldPage = 1) }
            val result = repository.fetchWorldComics(q, src, page = 1)
            _uiState.update { state ->
                state.copy(
                    worldVaultState = result.fold(
                        onSuccess = { WorldVaultUiState.Success(it) },
                        onFailure = { WorldVaultUiState.Error(it.localizedMessage ?: "Unable to reach world archives") }
                    )
                )
            }
        }
    }

    fun loadMoreWorldComics() {
        val currentState = _uiState.value
        if (currentState.isLoadingMoreWorld) return
        val existingItems = (currentState.worldVaultState as? WorldVaultUiState.Success)?.items ?: return
        val nextPage = currentState.worldPage + 1
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMoreWorld = true) }
            val result = repository.fetchWorldComics(
                query = currentState.worldQuery,
                sourceFilter = currentState.worldSourceFilter,
                page = nextPage
            )
            _uiState.update { state ->
                val newItems = result.getOrNull().orEmpty()
                val merged = (existingItems + newItems).distinctBy { it.id }
                state.copy(
                    isLoadingMoreWorld = false,
                    worldPage = if (newItems.isNotEmpty()) nextPage else state.worldPage,
                    worldVaultState = WorldVaultUiState.Success(merged)
                )
            }
        }
    }

    fun rollRandomWorldBookComic() {
        viewModelScope.launch {
            _uiState.update { it.copy(isWorldRandomLoading = true) }
            val result = repository.fetchRandomWorldBookComic()
            val picked = result.getOrNull()
            _uiState.update { state ->
                state.copy(
                    isWorldRandomLoading = false,
                    worldSpotlight = picked ?: state.worldSpotlight
                )
            }
            if (picked != null) recordRandomRoll(picked.id)
        }
    }

    fun rollRandomWorldManga() {
        viewModelScope.launch {
            _uiState.update { it.copy(isWorldRandomLoading = true) }
            val result = repository.fetchRandomWorldManga()
            val picked = result.getOrNull()
            _uiState.update { state ->
                state.copy(
                    isWorldRandomLoading = false,
                    worldSpotlight = picked ?: state.worldSpotlight
                )
            }
            if (picked != null) recordRandomRoll(picked.id)
        }
    }

    fun rollRandomPublicDomainComic() {
        viewModelScope.launch {
            _uiState.update { it.copy(isWorldRandomLoading = true) }
            val result = repository.fetchRandomPublicDomainComic()
            val picked = result.getOrNull()
            _uiState.update { state ->
                state.copy(
                    isWorldRandomLoading = false,
                    worldSpotlight = picked ?: state.worldSpotlight
                )
            }
            if (picked != null) recordRandomRoll(picked.id)
        }
    }

    fun rollRandomUpcomingWorldComic() {
        viewModelScope.launch {
            _uiState.update { it.copy(isWorldRandomLoading = true) }
            val result = repository.fetchRandomUpcomingWorldComic()
            val picked = result.getOrNull()
            _uiState.update { state ->
                state.copy(
                    isWorldRandomLoading = false,
                    worldSpotlight = picked ?: state.worldSpotlight
                )
            }
            if (picked != null) recordRandomRoll(picked.id)
        }
    }

    fun rollRandomComicVineIssue() {
        if (!repository.isComicVineConfigured()) {
            selectWorldSource(WorldSource.COMICVINE)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isWorldRandomLoading = true) }
            val result = repository.fetchRandomComicVineIssue()
            val picked = result.getOrNull()
            _uiState.update { state ->
                state.copy(
                    isWorldRandomLoading = false,
                    worldSpotlight = picked ?: state.worldSpotlight
                )
            }
            if (picked != null) recordRandomRoll(picked.id)
        }
    }

    fun rollRandomWorldComicAny() {
        viewModelScope.launch {
            _uiState.update { it.copy(isWorldRandomLoading = true) }
            val result = repository.fetchRandomWorldComicAny()
            val picked = result.getOrNull()
            _uiState.update { state ->
                state.copy(
                    isWorldRandomLoading = false,
                    worldSpotlight = picked ?: state.worldSpotlight
                )
            }
            if (picked != null) recordRandomRoll(picked.id)
        }
    }

    fun toggleSaveWorldComic(item: WorldComicItem) {
        val isAlreadySaved = _uiState.value.preferences.savedWorldComics.any { it.id == item.id }
        viewModelScope.launch {
            if (isAlreadySaved) {
                prefsRepository.removeSavedWorldComic(item.id)
            } else {
                prefsRepository.saveOrUpdateWorldComic(item, LibraryShelfStatus.COLLECTED)
            }
        }
    }

    fun saveWorldComicWithStatus(item: WorldComicItem, status: LibraryShelfStatus) {
        viewModelScope.launch {
            prefsRepository.saveOrUpdateWorldComic(item, status)
        }
    }

    fun updateSavedWorldComicStatus(id: String, status: LibraryShelfStatus) {
        viewModelScope.launch {
            prefsRepository.updateWorldComicShelfStatus(id, status)
        }
    }

    fun removeSavedWorldComic(id: String) {
        viewModelScope.launch {
            prefsRepository.removeSavedWorldComic(id)
        }
    }

    fun loadWorldComicIssueHistory(item: WorldComicItem) {
        viewModelScope.launch {
            _uiState.update { it.copy(worldIssueHistoryState = WorldIssueHistoryState.Loading) }
            val result = repository.fetchWorldComicIssueHistory(item)
            _uiState.update { state ->
                val editions = result.getOrNull().orEmpty()
                val preloadedChars = buildMap {
                    putAll(state.issueCharactersMap)
                    editions.forEach { ed ->
                        val iid = ed.issueId
                        if (iid != null && ed.characters.isNotEmpty()) {
                            put(iid, ed.characters)
                        }
                    }
                }
                val preloadedVariants = buildMap {
                    putAll(state.issueVariantsMap)
                    editions.forEach { ed ->
                        val iid = ed.issueId
                        if (iid != null && ed.variantCovers.isNotEmpty()) {
                            put(iid, ed.variantCovers)
                        }
                    }
                }
                val preloadedArcs = buildMap {
                    putAll(state.issueStoryArcsMap)
                    editions.forEach { ed ->
                        val iid = ed.issueId
                        if (iid != null && ed.storyArcs.isNotEmpty()) {
                            put(iid, ed.storyArcs)
                        }
                    }
                }
                state.copy(
                    issueCharactersMap = preloadedChars,
                    issueVariantsMap = preloadedVariants,
                    issueStoryArcsMap = preloadedArcs,
                    worldIssueHistoryState = result.fold(
                        onSuccess = { WorldIssueHistoryState.Success(it) },
                        onFailure = {
                            WorldIssueHistoryState.Error(
                                it.localizedMessage ?: "Could not fetch issue & release dates"
                            )
                        }
                    )
                )
            }
        }
    }

    fun loadCharactersForIssue(issueId: Int) {
        val current = _uiState.value
        if (issueId in current.issueCharactersMap || issueId in current.loadingIssueCharacterIds) return
        viewModelScope.launch {
            _uiState.update { it.copy(loadingIssueCharacterIds = it.loadingIssueCharacterIds + issueId) }
            val result = repository.fetchCharactersForComicVineIssue(issueId)
            val variants = repository.getCachedIssueVariants(issueId)
            val arcs = repository.getCachedIssueStoryArcs(issueId)
            _uiState.update { state ->
                val resolved = result.getOrNull().orEmpty()
                state.copy(
                    loadingIssueCharacterIds = state.loadingIssueCharacterIds - issueId,
                    issueCharactersMap = if (result.isSuccess) {
                        state.issueCharactersMap + (issueId to resolved)
                    } else {
                        state.issueCharactersMap
                    },
                    issueVariantsMap = if (variants.isNotEmpty()) {
                        state.issueVariantsMap + (issueId to variants)
                    } else state.issueVariantsMap,
                    issueStoryArcsMap = if (arcs.isNotEmpty()) {
                        state.issueStoryArcsMap + (issueId to arcs)
                    } else state.issueStoryArcsMap
                )
            }
        }
    }

    fun clearWorldComicIssueHistory() {
        _uiState.update {
            it.copy(
                worldIssueHistoryState = WorldIssueHistoryState.Idle,
                loadingIssueCharacterIds = emptySet()
            )
        }
    }

    fun loadAiptSixMonthSolicitations(forceRefresh: Boolean = false) {
        val publisher = _uiState.value.selectedAiptPublisher
        viewModelScope.launch {
            _uiState.update { it.copy(aiptSolicitsState = AiptSixMonthUiState.Loading) }
            val result = repository.fetchAiptSixMonthSolicitations(
                publisherFilter = publisher,
                forceRefresh = forceRefresh
            )
            _uiState.update { state ->
                state.copy(
                    aiptSolicitsState = result.fold(
                        onSuccess = { AiptSixMonthUiState.Success(it) },
                        onFailure = {
                            AiptSixMonthUiState.Error(
                                it.localizedMessage ?: "Unable to fetch AIPT 6-month solicitations"
                            )
                        }
                    )
                )
            }
        }
    }

    fun selectAiptPublisher(filter: AiptPublisherFilter) {
        _uiState.update { it.copy(selectedAiptPublisher = filter, aiptRandomSpotlight = null) }
        loadAiptSixMonthSolicitations()
    }

    fun selectAiptMonth(monthKey: String?) {
        _uiState.update { it.copy(selectedAiptMonthKey = monthKey, aiptRandomSpotlight = null) }
    }

    fun updateAiptSearchQuery(query: String) {
        _uiState.update { it.copy(aiptSearchQuery = query) }
    }

    fun rollRandomAiptSolicit(): AiptSolicitItem? {
        val current = _uiState.value
        val items = (current.aiptSolicitsState as? AiptSixMonthUiState.Success)?.items.orEmpty()
        if (items.isEmpty()) return null
        val q = current.aiptSearchQuery.trim().lowercase()
        val filtered = items.filter { entry ->
            val matchesMonth = current.selectedAiptMonthKey == null || entry.monthKey == current.selectedAiptMonthKey
            val matchesQuery = q.isEmpty() ||
                entry.item.title.lowercase().contains(q) ||
                entry.publisher.lowercase().contains(q) ||
                entry.item.creator.lowercase().contains(q) ||
                entry.monthLabel.lowercase().contains(q)
            matchesMonth && matchesQuery
        }.ifEmpty { items }

        val currentId = current.aiptRandomSpotlight?.item?.id
        val pool = filtered.filter { it.item.id != currentId }.ifEmpty { filtered }
        val picked = pool.random()
        _uiState.update { it.copy(aiptRandomSpotlight = picked) }
        recordRandomRoll(picked.item.id)
        return picked
    }

    fun toggleComicReleaseAlert(item: WorldComicItem) {
        val context = getApplication<Application>().applicationContext
        val currentlyEnabled = item.id in _uiState.value.preferences.alertEnabledIds
        val nextEnabled = !currentlyEnabled
        viewModelScope.launch {
            if (_uiState.value.preferences.savedWorldComics.none { it.id == item.id }) {
                prefsRepository.saveOrUpdateWorldComic(item, LibraryShelfStatus.READING)
            }
            prefsRepository.setComicAlertEnabled(item.id, nextEnabled)
            if (nextEnabled) {
                ReleaseAlertHelper.scheduleComicReleaseAlert(
                    context = context,
                    comicId = item.id,
                    comicTitle = item.title,
                    releaseDate = item.yearOrDate
                )
                _uiState.update {
                    it.copy(statusBannerMessage = "Release day alert set for ${item.title} (${item.yearOrDate})")
                }
            } else {
                ReleaseAlertHelper.cancelComicReleaseAlert(context, item.id)
                _uiState.update {
                    it.copy(statusBannerMessage = "Release alert turned off for ${item.title}")
                }
            }
        }
    }

    fun setGlobalAlertsEnabled(enabled: Boolean) {
        val context = getApplication<Application>().applicationContext
        viewModelScope.launch {
            prefsRepository.setGlobalAlertsEnabled(enabled)
            val saved = _uiState.value.preferences.savedWorldComics
            if (enabled) {
                saved.filter { it.resolveShelfStatus() == LibraryShelfStatus.READING || it.alertEnabled }
                    .forEach { comic ->
                        ReleaseAlertHelper.scheduleComicReleaseAlert(
                            context = context,
                            comicId = comic.id,
                            comicTitle = comic.title,
                            releaseDate = comic.yearOrDate
                        )
                    }
                val sent = ReleaseAlertHelper.postPullListDigestNotification(
                    context = context,
                    savedComics = saved,
                    alertEnabledIds = _uiState.value.preferences.alertEnabledIds
                )
                _uiState.update {
                    it.copy(
                        statusBannerMessage = if (sent) {
                            "Release alerts active! Check your notification tray for your Pull List summary."
                        } else {
                            "Release alerts saved. Grant notification permission in Android Settings to show alerts."
                        }
                    )
                }
            } else {
                saved.forEach { ReleaseAlertHelper.cancelComicReleaseAlert(context, it.id) }
                _uiState.update { it.copy(statusBannerMessage = "Global release alerts paused.") }
            }
        }
    }

    fun sendPullListDigestAlert() {
        val context = getApplication<Application>().applicationContext
        val prefs = _uiState.value.preferences
        val sent = ReleaseAlertHelper.postPullListDigestNotification(
            context = context,
            savedComics = prefs.savedWorldComics,
            alertEnabledIds = prefs.alertEnabledIds
        )
        _uiState.update {
            it.copy(
                statusBannerMessage = if (sent) {
                    "Release digest notification posted!"
                } else {
                    "Allow notification permission first to receive Release Day alerts."
                }
            )
        }
    }

    fun togglePriceCurrency() {
        viewModelScope.launch {
            prefsRepository.togglePriceCurrency()
        }
    }

    fun updateSavedWorldComicPrice(id: String, priceUsd: Double?) {
        viewModelScope.launch {
            prefsRepository.updateSavedWorldComicPrice(id, priceUsd)
        }
    }

    fun toggleReadingStepCompleted(stepId: String) {
        viewModelScope.launch {
            prefsRepository.toggleReadingStepCompleted(stepId)
        }
    }

    fun addReadingOrderStepToPullList(step: ReadingOrderStep) {
        val item = WorldComicItem(
            id = "ro_${step.id}",
            source = WorldSource.AIPT_SOLICITS,
            title = step.issueTitle,
            creator = step.publisher,
            yearOrDate = step.releaseYearOrDate,
            issueLabel = step.roleLabel,
            genres = listOf(step.publisher, "Reading Order"),
            synopsis = step.summary,
            coverUrl = null,
            statsLabel = "Reading Order • ${step.publisher} • \$${String.format(java.util.Locale.US, "%.2f", step.priceUsd)}",
            externalReadUrl = "https://comicvine.gamespot.com/",
            priceUsd = step.priceUsd
        )
        viewModelScope.launch {
            prefsRepository.saveOrUpdateWorldComic(item, LibraryShelfStatus.READING)
            _uiState.update {
                it.copy(statusBannerMessage = "Added \"${step.issueTitle}\" to your Pull List!")
            }
        }
    }

    suspend fun exportBackupJson(): String = prefsRepository.exportBackupJson()

    fun importBackupJson(json: String) {
        viewModelScope.launch {
            val result = prefsRepository.importBackupJson(json)
            _uiState.update { state ->
                state.copy(
                    statusBannerMessage = result.fold(
                        onSuccess = { count -> "Backup restored! Merged $count collection & pull list entries." },
                        onFailure = { err -> "Could not restore backup: ${err.localizedMessage ?: "Invalid JSON"}" }
                    )
                )
            }
        }
    }

    fun setStatusBannerMessage(message: String?) {
        _uiState.update { it.copy(statusBannerMessage = message) }
    }
}
