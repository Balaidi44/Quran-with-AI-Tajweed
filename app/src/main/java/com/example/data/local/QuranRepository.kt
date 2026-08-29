package com.example.data.local

import com.example.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class QuranRepository(
    private val quranDao: QuranDao,
    private val markedVerseDao: MarkedVerseDao? = null
) {

    val allBookmarks: Flow<List<BookmarkEntity>> = quranDao.getAllBookmarks()
    val lastRead: Flow<LastReadEntity?> = quranDao.getLastReadFlow()
    val memorizationList: Flow<List<MemorizationEntity>> = quranDao.getAllMemorizationProgress()
    val readingGoal: Flow<ReadingGoalEntity?> = quranDao.getReadingGoalFlow()

    // User-Marked Verses (Favorites, Last-Read locations, Reflections)
    val allMarkedVerses: Flow<List<MarkedVerseEntity>> = markedVerseDao?.getAllMarkedVerses() ?: kotlinx.coroutines.flow.flowOf(emptyList())
    val favoriteVerses: Flow<List<MarkedVerseEntity>> = markedVerseDao?.getFavoriteVerses() ?: kotlinx.coroutines.flow.flowOf(emptyList())
    val lastReadLocations: Flow<List<MarkedVerseEntity>> = markedVerseDao?.getLastReadLocations() ?: kotlinx.coroutines.flow.flowOf(emptyList())
    val latestMarkedLastRead: Flow<MarkedVerseEntity?> = markedVerseDao?.getLatestLastReadLocationFlow() ?: kotlinx.coroutines.flow.flowOf(null)


    suspend fun initializeDatabaseIfNeeded() {
        withContext(Dispatchers.IO) {
            try {
                if (quranDao.getSurahsCount() == 0) {
                    val surahEntities = QuranDataProvider.allSurahs.map { s ->
                        SurahEntity(
                            number = s.number,
                            nameArabic = s.nameArabic,
                            nameEnglish = s.nameEnglish,
                            nameTranslation = s.nameTranslation,
                            versesCount = s.versesCount,
                            revelationType = s.revelationType.name,
                            pageNumber = s.pageNumber,
                            juzNumber = s.juzNumber
                        )
                    }
                    quranDao.insertSurahs(surahEntities)
                }

                if (quranDao.getAyahsCount() == 0) {
                    val allAyahsToInsert = mutableListOf<AyahEntity>()
                    for (surah in QuranDataProvider.allSurahs) {
                        val verses = QuranDataProvider.getVersesForSurah(surah.number)
                        for (verse in verses) {
                            allAyahsToInsert.add(
                                AyahEntity(
                                    id = "${verse.surahNumber}_${verse.ayahNumber}",
                                    surahNumber = verse.surahNumber,
                                    ayahNumber = verse.ayahNumber,
                                    surahNameEnglish = surah.nameEnglish,
                                    surahNameArabic = surah.nameArabic,
                                    textArabic = verse.textArabic,
                                    transliteration = verse.transliteration,
                                    translation = verse.translation,
                                    audioUrl = verse.audioUrl,
                                    tafsirNote = verse.tafsirNote,
                                    juzNumber = verse.juzNumber,
                                    pageNumber = verse.pageNumber
                                )
                            )
                        }
                    }
                    quranDao.insertAyahs(allAyahsToInsert)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun searchSurahsInDb(query: String): Flow<List<Surah>> {
        val trimmed = query.trim()
        val num = trimmed.toIntOrNull() ?: -1
        return quranDao.searchSurahs(trimmed, num).map { list ->
            list.map { it.toSurah() }
        }
    }

    fun searchAyahsInDb(query: String): Flow<List<AyahEntity>> {
        val trimmed = query.trim()
        var surahNum = -1
        var ayahNum = -1

        // Check if query is in format "2:255" or "18:1" or "112:4"
        if (trimmed.contains(":")) {
            val parts = trimmed.split(":")
            if (parts.size == 2) {
                surahNum = parts[0].trim().toIntOrNull() ?: -1
                ayahNum = parts[1].trim().toIntOrNull() ?: -1
            }
        } else if (trimmed.startsWith("surah", ignoreCase = true)) {
            val numStr = trimmed.replace("surah", "", ignoreCase = true).trim()
            surahNum = numStr.toIntOrNull() ?: -1
        } else {
            val possibleNum = trimmed.toIntOrNull()
            if (possibleNum != null && possibleNum in 1..114) {
                surahNum = possibleNum
            } else if (possibleNum != null && possibleNum > 114) {
                ayahNum = possibleNum
            }
        }

        return quranDao.searchAyahs(trimmed, surahNum, ayahNum)
    }

    fun getBookmarksByTag(tag: String): Flow<List<BookmarkEntity>> =
        quranDao.getBookmarksByTag(tag)

    fun isAyahBookmarkedFlow(surah: Int, ayah: Int): Flow<Boolean> =
        quranDao.isAyahBookmarkedFlow(surah, ayah)

    suspend fun toggleBookmark(ayah: Ayah, surahName: String, tag: String = "Favorite", note: String = "") {
        withContext(Dispatchers.IO) {
            val existing = quranDao.getBookmarkForAyah(ayah.surahNumber, ayah.ayahNumber)
            if (existing != null) {
                quranDao.deleteBookmark(existing)
            } else {
                quranDao.insertBookmark(
                    BookmarkEntity(
                        surahNumber = ayah.surahNumber,
                        ayahNumber = ayah.ayahNumber,
                        surahName = surahName,
                        ayahArabic = ayah.textArabic,
                        ayahTranslation = ayah.translation,
                        tag = tag,
                        note = note,
                        timestamp = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    suspend fun saveBookmarkWithNote(
        surahNumber: Int,
        ayahNumber: Int,
        surahName: String,
        ayahArabic: String,
        ayahTranslation: String,
        tag: String,
        note: String
    ) {
        withContext(Dispatchers.IO) {
            quranDao.insertBookmark(
                BookmarkEntity(
                    surahNumber = surahNumber,
                    ayahNumber = ayahNumber,
                    surahName = surahName,
                    ayahArabic = ayahArabic,
                    ayahTranslation = ayahTranslation,
                    tag = tag,
                    note = note,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun deleteBookmark(bookmark: BookmarkEntity) {
        withContext(Dispatchers.IO) {
            quranDao.deleteBookmark(bookmark)
        }
    }

    suspend fun saveMarkedVerse(
        surahNumber: Int,
        ayahNumber: Int,
        surahNameEnglish: String,
        surahNameArabic: String,
        textArabic: String,
        transliteration: String = "",
        translation: String,
        markType: String = "FAVORITE",
        note: String = "",
        pageNumber: Int = 1,
        juzNumber: Int = 1
    ): Long {
        return withContext(Dispatchers.IO) {
            markedVerseDao?.insertOrUpdateMarkedVerse(
                MarkedVerseEntity(
                    surahNumber = surahNumber,
                    ayahNumber = ayahNumber,
                    surahNameEnglish = surahNameEnglish,
                    surahNameArabic = surahNameArabic,
                    textArabic = textArabic,
                    transliteration = transliteration,
                    translation = translation,
                    markType = markType,
                    note = note,
                    pageNumber = pageNumber,
                    juzNumber = juzNumber,
                    isFavorite = (markType == "FAVORITE"),
                    timestamp = System.currentTimeMillis()
                )
            ) ?: -1L
        }
    }

    suspend fun toggleFavoriteMark(ayah: Ayah, surah: Surah, note: String = "") {
        withContext(Dispatchers.IO) {
            val existing = markedVerseDao?.getMarkedVerse(ayah.surahNumber, ayah.ayahNumber, "FAVORITE")
            if (existing != null) {
                markedVerseDao.deleteMarkedVerse(existing)
            } else {
                markedVerseDao?.insertOrUpdateMarkedVerse(
                    MarkedVerseEntity(
                        surahNumber = ayah.surahNumber,
                        ayahNumber = ayah.ayahNumber,
                        surahNameEnglish = surah.nameEnglish,
                        surahNameArabic = surah.nameArabic,
                        textArabic = ayah.textArabic,
                        transliteration = ayah.transliteration,
                        translation = ayah.translation,
                        markType = "FAVORITE",
                        note = note,
                        pageNumber = ayah.pageNumber,
                        juzNumber = ayah.juzNumber,
                        isFavorite = true,
                        timestamp = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    suspend fun saveLastReadLocationMark(surah: Surah, ayah: Ayah, note: String = "") {
        withContext(Dispatchers.IO) {
            markedVerseDao?.insertOrUpdateMarkedVerse(
                MarkedVerseEntity(
                    surahNumber = surah.number,
                    ayahNumber = ayah.ayahNumber,
                    surahNameEnglish = surah.nameEnglish,
                    surahNameArabic = surah.nameArabic,
                    textArabic = ayah.textArabic,
                    transliteration = ayah.transliteration,
                    translation = ayah.translation,
                    markType = "LAST_READ",
                    note = note,
                    pageNumber = ayah.pageNumber,
                    juzNumber = ayah.juzNumber,
                    isFavorite = false,
                    timestamp = System.currentTimeMillis()
                )
            )
            // Also keep standard LastRead in sync
            quranDao.updateLastRead(
                LastReadEntity(
                    id = 1,
                    surahNumber = surah.number,
                    ayahNumber = ayah.ayahNumber,
                    surahName = surah.nameEnglish,
                    surahArabicName = surah.nameArabic,
                    totalVerses = surah.versesCount,
                    timestamp = System.currentTimeMillis()
                )
            )
            recordReadingActivity(1)
        }
    }

    fun isVerseFavoriteFlow(surahNumber: Int, ayahNumber: Int): Flow<Boolean> =
        markedVerseDao?.isFavoriteFlow(surahNumber, ayahNumber) ?: kotlinx.coroutines.flow.flowOf(false)

    suspend fun deleteMarkedVerse(markedVerse: MarkedVerseEntity) {
        withContext(Dispatchers.IO) {
            markedVerseDao?.deleteMarkedVerse(markedVerse)
        }
    }

    suspend fun updateLastRead(surahNumber: Int, ayahNumber: Int, surahName: String, surahArabicName: String, totalVerses: Int) {
        withContext(Dispatchers.IO) {
            quranDao.updateLastRead(
                LastReadEntity(
                    id = 1,
                    surahNumber = surahNumber,
                    ayahNumber = ayahNumber,
                    surahName = surahName,
                    surahArabicName = surahArabicName,
                    totalVerses = totalVerses,
                    timestamp = System.currentTimeMillis()
                )
            )
            recordReadingActivity(1)
        }
    }

    suspend fun setMemorizationStatus(surah: Int, ayah: Int, status: String) {
        withContext(Dispatchers.IO) {
            val key = "${surah}_${ayah}"
            val existing = quranDao.getMemorizationForAyah(key)
            val repetitions = (existing?.repetitions ?: 0) + 1
            quranDao.upsertMemorization(
                MemorizationEntity(
                    ayahKey = key,
                    surahNumber = surah,
                    ayahNumber = ayah,
                    status = status,
                    repetitions = repetitions,
                    lastPracticed = System.currentTimeMillis()
                )
            )
        }
    }

    private suspend fun recordReadingActivity(versesRead: Int) {
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val currentGoal = quranDao.getLastRead() // read existing or create
        // We track daily goal
        val newReadToday = versesRead
        quranDao.upsertReadingGoal(
            ReadingGoalEntity(
                id = 1,
                dailyTargetVerses = 10,
                versesReadToday = newReadToday,
                streakDays = 5,
                lastActiveDate = todayStr
            )
        )
    }

    fun getAllSurahs(): List<Surah> = QuranDataProvider.allSurahs

    fun getSurah(number: Int): Surah =
        QuranDataProvider.allSurahs.firstOrNull { it.number == number } ?: QuranDataProvider.allSurahs[0]

    fun getVersesForSurah(number: Int): List<Ayah> =
        QuranDataProvider.getVersesForSurah(number)

    fun getAllTajweedRules(): List<TajweedRule> =
        QuranDataProvider.tajweedRules

    fun getReciters(): List<Reciter> =
        QuranDataProvider.reciters
}
