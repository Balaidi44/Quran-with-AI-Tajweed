package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioRepeatMode
import com.example.audio.PlayerState
import com.example.audio.QuranAudioPlayer
import com.example.data.local.QuranDatabase
import com.example.data.local.QuranDataProvider
import com.example.data.local.QuranRepository
import com.example.data.model.*
import com.example.data.repository.TajweedAiRepository
import com.example.data.repository.TajweedAiRepositoryImpl
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class AppTab(val title: String, val iconLabel: String) {
    HOME("Surahs", "المصحف"),
    READER("Reader", "التلاوة"),
    TAJWEED("Tajweed", "التجويد"),
    BOOKMARKS("Saved & Hifz", "المحفوظات")
}

enum class SearchFilterScope(val displayName: String) {
    ALL("All Results"),
    SURAHS("Surahs"),
    VERSES("Verses")
}

data class ReaderSettings(
    val arabicFontSize: Float = 26f,
    val showTajweedColors: Boolean = true,
    val showTranslation: Boolean = true,
    val showTransliteration: Boolean = true,
    val autoScrollToPlayingAyah: Boolean = true
)

class QuranViewModel(application: Application) : AndroidViewModel(application) {

    val repository: QuranRepository
    val audioPlayer: QuranAudioPlayer
    val tajweedAiRepository: TajweedAiRepository

    init {
        val db = QuranDatabase.getDatabase(application)
        repository = QuranRepository(db.quranDao(), db.markedVerseDao())
        audioPlayer = QuranAudioPlayer(application)
        tajweedAiRepository = TajweedAiRepositoryImpl()
        viewModelScope.launch {
            repository.initializeDatabaseIfNeeded()
        }
    }

    // Navigation state
    private val _currentTab = MutableStateFlow(AppTab.HOME)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    // Surah list & Room search
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchFilterScope = MutableStateFlow(SearchFilterScope.ALL)
    val searchFilterScope: StateFlow<SearchFilterScope> = _searchFilterScope.asStateFlow()

    private val _selectedRevelationFilter = MutableStateFlow<RevelationType?>(null)
    val selectedRevelationFilter: StateFlow<RevelationType?> = _selectedRevelationFilter.asStateFlow()

    val allSurahs: List<Surah> = repository.getAllSurahs()

    // Reactive Surah search powered by Room Database
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val searchResultsSurahs: StateFlow<List<Surah>> = combine(
        _searchQuery,
        _selectedRevelationFilter
    ) { query, revFilter ->
        Pair(query, revFilter)
    }.flatMapLatest { (query, revFilter) ->
        if (query.isBlank()) {
            flowOf(if (revFilter == null) allSurahs else allSurahs.filter { it.revelationType == revFilter })
        } else {
            repository.searchSurahsInDb(query).map { list ->
                if (revFilter == null) list else list.filter { it.revelationType == revFilter }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), allSurahs)

    // Reactive Ayahs search powered by Room Database
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val searchResultsAyahs: StateFlow<List<AyahEntity>> = _searchQuery
        .flatMapLatest { query ->
            if (query.isBlank()) {
                flowOf(emptyList())
            } else {
                repository.searchAyahsInDb(query)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Backward compatibility property for existing views
    val filteredSurahs: StateFlow<List<Surah>> = searchResultsSurahs

    // Current Active Surah in Reader
    private val _selectedSurah = MutableStateFlow(allSurahs[0])
    val selectedSurah: StateFlow<Surah> = _selectedSurah.asStateFlow()

    private val _currentVerses = MutableStateFlow<List<Ayah>>(repository.getVersesForSurah(1))
    val currentVerses: StateFlow<List<Ayah>> = _currentVerses.asStateFlow()

    private val _targetScrollAyahNumber = MutableStateFlow<Int?>(null)
    val targetScrollAyahNumber: StateFlow<Int?> = _targetScrollAyahNumber.asStateFlow()

    // Reader Settings
    private val _readerSettings = MutableStateFlow(ReaderSettings())
    val readerSettings: StateFlow<ReaderSettings> = _readerSettings.asStateFlow()

    // Data from Room Database
    val allBookmarks: StateFlow<List<BookmarkEntity>> = repository.allBookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lastRead: StateFlow<LastReadEntity?> = repository.lastRead
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val memorizationList: StateFlow<List<MemorizationEntity>> = repository.memorizationList
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val readingGoal: StateFlow<ReadingGoalEntity?> = repository.readingGoal
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // User-Marked Verses: Favorites & Saved Last-Read Locations
    val favoriteVerses: StateFlow<List<MarkedVerseEntity>> = repository.favoriteVerses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lastReadLocations: StateFlow<List<MarkedVerseEntity>> = repository.lastReadLocations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMarkedVerses: StateFlow<List<MarkedVerseEntity>> = repository.allMarkedVerses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())


    // Tajweed Guide
    val allTajweedRules: List<TajweedRule> = repository.getAllTajweedRules()

    private val _selectedTajweedRule = MutableStateFlow<TajweedRule?>(null)
    val selectedTajweedRule: StateFlow<TajweedRule?> = _selectedTajweedRule.asStateFlow()

    private val _selectedTajweedCategory = MutableStateFlow("All")
    val selectedTajweedCategory: StateFlow<String> = _selectedTajweedCategory.asStateFlow()

    // Bookmarking note dialog state
    private val _noteDialogAyah = MutableStateFlow<Ayah?>(null)
    val noteDialogAyah: StateFlow<Ayah?> = _noteDialogAyah.asStateFlow()

    // Audio player state
    val playerState: StateFlow<PlayerState> = audioPlayer.playerState

    fun setTab(tab: AppTab) {
        _currentTab.value = tab
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSearchFilterScope(scope: SearchFilterScope) {
        _searchFilterScope.value = scope
    }

    fun setRevelationFilter(filter: RevelationType?) {
        _selectedRevelationFilter.value = filter
    }

    fun selectSurah(surah: Surah, startAyahNumber: Int = 1) {
        _selectedSurah.value = surah
        val verses = repository.getVersesForSurah(surah.number)
        _currentVerses.value = verses
        _targetScrollAyahNumber.value = startAyahNumber
        _currentTab.value = AppTab.READER

        // Update Last Read in background
        viewModelScope.launch {
            repository.updateLastRead(
                surahNumber = surah.number,
                ayahNumber = startAyahNumber,
                surahName = surah.nameEnglish,
                surahArabicName = surah.nameArabic,
                totalVerses = surah.versesCount
            )
        }
    }

    fun selectAyahFromSearch(surahNumber: Int, ayahNumber: Int) {
        val surah = repository.getSurah(surahNumber)
        selectSurah(surah, ayahNumber)
    }

    fun playSearchedAyah(ayahEntity: AyahEntity) {
        val surah = repository.getSurah(ayahEntity.surahNumber)
        val ayah = ayahEntity.toAyah()
        val verses = repository.getVersesForSurah(surah.number)
        _selectedSurah.value = surah
        _currentVerses.value = verses
        _targetScrollAyahNumber.value = ayahEntity.ayahNumber
        audioPlayer.playAyah(surah = surah, ayah = ayah, playlist = verses)
    }

    fun clearTargetScrollAyah() {
        _targetScrollAyahNumber.value = null
    }

    fun resumeLastRead() {
        val last = lastRead.value
        if (last != null) {
            val surah = repository.getSurah(last.surahNumber)
            selectSurah(surah, last.ayahNumber)
        } else {
            selectSurah(allSurahs[0], 1)
        }
    }

    fun playAyahRecitation(ayah: Ayah) {
        val surah = _selectedSurah.value
        audioPlayer.playAyah(surah, ayah, playlist = _currentVerses.value)
    }

    fun playCurrentSurah() {
        val surah = _selectedSurah.value
        audioPlayer.playSurah(surah, 0)
    }

    fun toggleBookmark(ayah: Ayah) {
        viewModelScope.launch {
            repository.toggleBookmark(ayah, _selectedSurah.value.nameEnglish)
        }
    }

    fun openBookmarkNoteDialog(ayah: Ayah) {
        _noteDialogAyah.value = ayah
    }

    fun closeBookmarkNoteDialog() {
        _noteDialogAyah.value = null
    }

    fun saveBookmarkNote(tag: String, note: String) {
        val ayah = _noteDialogAyah.value ?: return
        val surah = _selectedSurah.value
        viewModelScope.launch {
            repository.saveBookmarkWithNote(
                surahNumber = ayah.surahNumber,
                ayahNumber = ayah.ayahNumber,
                surahName = surah.nameEnglish,
                ayahArabic = ayah.textArabic,
                ayahTranslation = ayah.translation,
                tag = tag,
                note = note
            )
            _noteDialogAyah.value = null
        }
    }

    fun deleteBookmark(bookmark: BookmarkEntity) {
        viewModelScope.launch {
            repository.deleteBookmark(bookmark)
        }
    }

    fun toggleFavoriteVerse(ayah: Ayah) {
        val surah = _selectedSurah.value
        viewModelScope.launch {
            repository.toggleFavoriteMark(ayah, surah)
        }
    }

    fun saveLocationAsLastRead(surah: Surah? = null, ayah: Ayah? = null, note: String = "") {
        val activeSurah = surah ?: _selectedSurah.value
        val activeAyah = ayah ?: _currentVerses.value.firstOrNull() ?: return
        viewModelScope.launch {
            repository.saveLastReadLocationMark(activeSurah, activeAyah, note)
        }
    }

    fun deleteMarkedVerse(markedVerse: MarkedVerseEntity) {
        viewModelScope.launch {
            repository.deleteMarkedVerse(markedVerse)
        }
    }

    fun jumpToMarkedVerse(markedVerse: MarkedVerseEntity) {
        val surah = repository.getSurah(markedVerse.surahNumber)
        selectSurah(surah, markedVerse.ayahNumber)
    }

    fun isVerseMarkedFavorite(surahNumber: Int, ayahNumber: Int): Boolean {
        return favoriteVerses.value.any { it.surahNumber == surahNumber && it.ayahNumber == ayahNumber }
    }

    fun toggleMemorization(surah: Int, ayah: Int, currentStatus: String?) {
        val newStatus = when (currentStatus) {
            "MEMORIZED" -> "LEARNING"
            "LEARNING" -> "REVISION"
            else -> "MEMORIZED"
        }
        viewModelScope.launch {
            repository.setMemorizationStatus(surah, ayah, newStatus)
        }
    }

    fun updateFontSize(size: Float) {
        _readerSettings.value = _readerSettings.value.copy(arabicFontSize = size)
    }

    fun toggleTajweedColors() {
        _readerSettings.value = _readerSettings.value.copy(
            showTajweedColors = !_readerSettings.value.showTajweedColors
        )
    }

    fun toggleTranslation() {
        _readerSettings.value = _readerSettings.value.copy(
            showTranslation = !_readerSettings.value.showTranslation
        )
    }

    fun toggleTransliteration() {
        _readerSettings.value = _readerSettings.value.copy(
            showTransliteration = !_readerSettings.value.showTransliteration
        )
    }

    fun selectTajweedRule(rule: TajweedRule?) {
        _selectedTajweedRule.value = rule
    }

    fun selectTajweedCategory(category: String) {
        _selectedTajweedCategory.value = category
    }

    // Tajweed AI Guidance State
    private val _tajweedAiState = MutableStateFlow<TajweedAiUiState>(TajweedAiUiState.Idle)
    val tajweedAiState: StateFlow<TajweedAiUiState> = _tajweedAiState.asStateFlow()

    fun fetchAiGuidanceForRule(
        ruleType: TajweedRuleType,
        arabicWord: String? = null,
        surahAyahRef: String? = null
    ) {
        viewModelScope.launch {
            _tajweedAiState.value = TajweedAiUiState.Loading(
                ruleName = ruleType.displayName,
                contextWord = arabicWord
            )
            val result = tajweedAiRepository.getRuleExplanationAndPhonetics(
                ruleType = ruleType,
                arabicWordOrContext = arabicWord,
                surahAyahRef = surahAyahRef
            )
            result.fold(
                onSuccess = { guidance ->
                    _tajweedAiState.value = TajweedAiUiState.Success(guidance)
                },
                onFailure = { error ->
                    val fallback = (tajweedAiRepository as? TajweedAiRepositoryImpl)
                        ?.buildFallbackGuidance(ruleType, arabicWord)
                    _tajweedAiState.value = TajweedAiUiState.Error(
                        message = error.message ?: "Failed to generate AI guidance",
                        fallbackGuidance = fallback
                    )
                }
            )
        }
    }

    fun fetchAiGuidanceForSegment(
        segment: TajweedSegment,
        fullAyahArabic: String,
        surahNumber: Int,
        ayahNumber: Int
    ) {
        viewModelScope.launch {
            _tajweedAiState.value = TajweedAiUiState.Loading(
                ruleName = segment.ruleType.displayName,
                contextWord = segment.text
            )
            val result = tajweedAiRepository.explainVerseSegment(
                segment = segment,
                fullAyahArabic = fullAyahArabic,
                surahNumber = surahNumber,
                ayahNumber = ayahNumber
            )
            result.fold(
                onSuccess = { guidance ->
                    _tajweedAiState.value = TajweedAiUiState.Success(guidance)
                },
                onFailure = { error ->
                    val fallback = (tajweedAiRepository as? TajweedAiRepositoryImpl)
                        ?.buildFallbackGuidance(segment.ruleType, segment.text)
                    _tajweedAiState.value = TajweedAiUiState.Error(
                        message = error.message ?: "Failed to analyze verse segment",
                        fallbackGuidance = fallback
                    )
                }
            )
        }
    }

    fun askCustomTajweedQuestion(question: String, ruleType: TajweedRuleType? = null) {
        viewModelScope.launch {
            _tajweedAiState.value = TajweedAiUiState.Loading(
                ruleName = ruleType?.displayName ?: "Tajweed Phonetics",
                contextWord = null
            )
            val result = tajweedAiRepository.askTajweedAiCustomQuestion(question, ruleType)
            result.fold(
                onSuccess = { guidance ->
                    _tajweedAiState.value = TajweedAiUiState.Success(guidance)
                },
                onFailure = { error ->
                    _tajweedAiState.value = TajweedAiUiState.Error(
                        message = error.message ?: "Could not answer Tajweed question"
                    )
                }
            )
        }
    }

    fun dismissTajweedAiGuidance() {
        _tajweedAiState.value = TajweedAiUiState.Idle
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.release()
    }
}

