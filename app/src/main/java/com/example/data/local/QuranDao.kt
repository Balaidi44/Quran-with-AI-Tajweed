package com.example.data.local

import androidx.room.*
import com.example.data.model.AyahEntity
import com.example.data.model.BookmarkEntity
import com.example.data.model.LastReadEntity
import com.example.data.model.MemorizationEntity
import com.example.data.model.ReadingGoalEntity
import com.example.data.model.SurahEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface QuranDao {

    // Surahs Pre-population & Search
    @Query("SELECT * FROM surahs ORDER BY number ASC")
    fun getAllSurahsFlow(): Flow<List<SurahEntity>>

    @Query("SELECT COUNT(*) FROM surahs")
    suspend fun getSurahsCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSurahs(surahs: List<SurahEntity>)

    @Query("""
        SELECT * FROM surahs 
        WHERE (:queryNum > 0 AND number = :queryNum)
           OR nameEnglish LIKE '%' || :query || '%'
           OR nameArabic LIKE '%' || :query || '%'
           OR nameTranslation LIKE '%' || :query || '%'
        ORDER BY number ASC
    """)
    fun searchSurahs(query: String, queryNum: Int): Flow<List<SurahEntity>>

    // Ayahs Pre-population & Search
    @Query("SELECT COUNT(*) FROM ayahs")
    suspend fun getAyahsCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAyahs(ayahs: List<AyahEntity>)

    @Query("""
        SELECT * FROM ayahs 
        WHERE (:surahNum > 0 AND :ayahNum > 0 AND surahNumber = :surahNum AND ayahNumber = :ayahNum)
           OR (:surahNum > 0 AND :ayahNum <= 0 AND surahNumber = :surahNum)
           OR (:surahNum <= 0 AND :ayahNum > 0 AND ayahNumber = :ayahNum)
           OR translation LIKE '%' || :query || '%'
           OR transliteration LIKE '%' || :query || '%'
           OR textArabic LIKE '%' || :query || '%'
           OR surahNameEnglish LIKE '%' || :query || '%'
        ORDER BY surahNumber ASC, ayahNumber ASC
        LIMIT 60
    """)
    fun searchAyahs(query: String, surahNum: Int, ayahNum: Int): Flow<List<AyahEntity>>

    @Query("SELECT * FROM ayahs WHERE surahNumber = :surahNumber ORDER BY ayahNumber ASC")
    fun getAyahsForSurah(surahNumber: Int): Flow<List<AyahEntity>>

    // Bookmarks
    @Query("SELECT * FROM bookmarks ORDER BY timestamp DESC")
    fun getAllBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE tag = :tag ORDER BY timestamp DESC")
    fun getBookmarksByTag(tag: String): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE surahNumber = :surah AND ayahNumber = :ayah LIMIT 1")
    suspend fun getBookmarkForAyah(surah: Int, ayah: Int): BookmarkEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE surahNumber = :surah AND ayahNumber = :ayah)")
    fun isAyahBookmarkedFlow(surah: Int, ayah: Int): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity): Long

    @Delete
    suspend fun deleteBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE surahNumber = :surah AND ayahNumber = :ayah")
    suspend fun deleteBookmarkByAyah(surah: Int, ayah: Int)

    // Last Read
    @Query("SELECT * FROM last_read WHERE id = 1 LIMIT 1")
    fun getLastReadFlow(): Flow<LastReadEntity?>

    @Query("SELECT * FROM last_read WHERE id = 1 LIMIT 1")
    suspend fun getLastRead(): LastReadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun updateLastRead(lastRead: LastReadEntity)

    // Memorization Progress
    @Query("SELECT * FROM memorization_progress")
    fun getAllMemorizationProgress(): Flow<List<MemorizationEntity>>

    @Query("SELECT * FROM memorization_progress WHERE ayahKey = :key LIMIT 1")
    suspend fun getMemorizationForAyah(key: String): MemorizationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMemorization(progress: MemorizationEntity)

    @Query("DELETE FROM memorization_progress WHERE ayahKey = :key")
    suspend fun deleteMemorization(key: String)

    // Reading Goal & Streak
    @Query("SELECT * FROM reading_goal WHERE id = 1 LIMIT 1")
    fun getReadingGoalFlow(): Flow<ReadingGoalEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReadingGoal(goal: ReadingGoalEntity)
}
