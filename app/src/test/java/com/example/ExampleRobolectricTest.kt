package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.MarkedVerseDao
import com.example.data.local.QuranDao
import com.example.data.local.QuranDatabase
import com.example.data.local.QuranRepository
import com.example.data.model.Ayah
import com.example.data.model.MarkedVerseEntity
import com.example.data.model.Surah
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    private lateinit var db: QuranDatabase
    private lateinit var dao: QuranDao
    private lateinit var markedVerseDao: MarkedVerseDao
    private lateinit var repository: QuranRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, QuranDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.quranDao()
        markedVerseDao = db.markedVerseDao()
        repository = QuranRepository(dao, markedVerseDao)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `test database initialization and Surah search by name and number`() = runBlocking {
        repository.initializeDatabaseIfNeeded()

        // Test search by Surah name (English)
        val fatihahResults = repository.searchSurahsInDb("Fatihah").first()
        assertTrue(fatihahResults.isNotEmpty())
        assertEquals(1, fatihahResults[0].number)
        assertEquals("Al-Fatihah", fatihahResults[0].nameEnglish)

        // Test search by Surah number
        val baqarahResults = repository.searchSurahsInDb("2").first()
        assertTrue(baqarahResults.any { it.number == 2 })

        // Test search by Arabic name
        val kahfResults = repository.searchSurahsInDb("الكهف").first()
        assertTrue(kahfResults.any { it.number == 18 })
    }

    @Test
    fun `test Ayah search in Room database by verse reference and text`() = runBlocking {
        repository.initializeDatabaseIfNeeded()

        // Test search by verse reference "2:255" (Ayat al-Kursi)
        val ayatKursiResults = repository.searchAyahsInDb("2:255").first()
        assertTrue(ayatKursiResults.isNotEmpty())
        assertEquals(2, ayatKursiResults[0].surahNumber)
        assertEquals(255, ayatKursiResults[0].ayahNumber)

        // Test search by word translation "Mercy" or "Praise"
        val praiseResults = repository.searchAyahsInDb("Praise").first()
        assertTrue(praiseResults.isNotEmpty())
    }

    @Test
    fun `test MarkedVerseEntity persistence for Favorite verses in Room`() = runBlocking {
        repository.initializeDatabaseIfNeeded()

        val sampleSurah = Surah(
            number = 36,
            nameArabic = "يس",
            nameEnglish = "Ya-Sin",
            nameTranslation = "Ya-Sin",
            versesCount = 83,
            revelationType = com.example.data.model.RevelationType.MECCAN,
            juzNumber = 22,
            pageNumber = 440
        )
        val sampleAyah = Ayah(
            ayahNumber = 1,
            surahNumber = 36,
            textArabic = "يسٓ",
            transliteration = "Yaa-Seeen",
            translation = "Ya, Seen.",
            audioUrl = "",
            pageNumber = 440,
            juzNumber = 22
        )

        // Toggle favorite mark to save
        repository.toggleFavoriteMark(sampleAyah, sampleSurah)

        val favorites = repository.favoriteVerses.first()
        assertEquals(1, favorites.size)
        assertEquals(36, favorites[0].surahNumber)
        assertEquals(1, favorites[0].ayahNumber)
        assertEquals("Ya-Sin", favorites[0].surahNameEnglish)
        assertEquals("FAVORITE", favorites[0].markType)

        // Toggle again to remove favorite mark
        repository.toggleFavoriteMark(sampleAyah, sampleSurah)
        val favoritesAfterRemove = repository.favoriteVerses.first()
        assertTrue(favoritesAfterRemove.isEmpty())
    }

    @Test
    fun `test MarkedVerseEntity persistence for Saved Last-Read Location in Room`() = runBlocking {
        repository.initializeDatabaseIfNeeded()

        val surah = Surah(
            number = 18,
            nameArabic = "الكهف",
            nameEnglish = "Al-Kahf",
            nameTranslation = "The Cave",
            versesCount = 110,
            revelationType = com.example.data.model.RevelationType.MECCAN,
            juzNumber = 15,
            pageNumber = 293
        )
        val ayah = Ayah(
            ayahNumber = 10,
            surahNumber = 18,
            textArabic = "إِذْ أَوَى ٱلْفِتْيَةُ إِلَى ٱلْكَهْفِ",
            transliteration = "Iz awal fityatu ilal Kahfi",
            translation = "[Mention] when the youths retreated to the cave...",
            audioUrl = "",
            pageNumber = 293,
            juzNumber = 15
        )

        // Save last-read location mark
        repository.saveLastReadLocationMark(surah, ayah, "Friday recitation spot")

        val lastReadList = repository.lastReadLocations.first()
        assertTrue(lastReadList.isNotEmpty())
        val savedLocation = lastReadList.first()
        assertEquals(18, savedLocation.surahNumber)
        assertEquals(10, savedLocation.ayahNumber)
        assertEquals("LAST_READ", savedLocation.markType)
        assertEquals("Friday recitation spot", savedLocation.note)

        // Test direct retrieval via DAO
        val daoResult = markedVerseDao.getLatestLastReadLocation()
        assertNotNull(daoResult)
        assertEquals(18, daoResult?.surahNumber)
        assertEquals(10, daoResult?.ayahNumber)
    }

    @Test
    fun `test verse view search keywords and surah lookup`() = runBlocking {
        repository.initializeDatabaseIfNeeded()

        // 1. Keyword search across verses
        val mercifulAyahs = repository.searchAyahsInDb("Merciful").first()
        assertTrue("Expected matching verses for keyword 'Merciful'", mercifulAyahs.isNotEmpty())

        // 2. Exact Surah Lookup
        val yasinSurah = repository.searchSurahsInDb("36").first()
        assertTrue("Expected Surah 36 (Ya-Sin)", yasinSurah.any { it.number == 36 && it.nameEnglish == "Ya-Sin" })

        // 3. Search by Surah Name
        val kahfSurah = repository.searchSurahsInDb("Kahf").first()
        assertTrue("Expected Surah 18 (Al-Kahf)", kahfSurah.any { it.number == 18 })

        // 4. Arabic keyword search (e.g. "ٱلْحَمْدُ" or "ٱلرَّحِيمِ")
        val arabicSearch = repository.searchAyahsInDb("ٱلْحَمْدُ").first()
        assertTrue("Expected matching verses for Arabic 'ٱلْحَمْدُ'", arabicSearch.isNotEmpty())
    }
}

