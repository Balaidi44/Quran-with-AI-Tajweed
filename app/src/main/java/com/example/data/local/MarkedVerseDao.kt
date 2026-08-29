package com.example.data.local

import androidx.room.*
import com.example.data.model.MarkedVerseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MarkedVerseDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateMarkedVerse(markedVerse: MarkedVerseEntity): Long

    @Query("SELECT * FROM marked_verses ORDER BY timestamp DESC")
    fun getAllMarkedVerses(): Flow<List<MarkedVerseEntity>>

    @Query("SELECT * FROM marked_verses WHERE markType = :type ORDER BY timestamp DESC")
    fun getMarkedVersesByType(type: String): Flow<List<MarkedVerseEntity>>

    @Query("SELECT * FROM marked_verses WHERE markType = 'FAVORITE' ORDER BY timestamp DESC")
    fun getFavoriteVerses(): Flow<List<MarkedVerseEntity>>

    @Query("SELECT * FROM marked_verses WHERE markType = 'LAST_READ' ORDER BY timestamp DESC")
    fun getLastReadLocations(): Flow<List<MarkedVerseEntity>>

    @Query("SELECT * FROM marked_verses WHERE markType = 'LAST_READ' ORDER BY timestamp DESC LIMIT 1")
    fun getLatestLastReadLocationFlow(): Flow<MarkedVerseEntity?>

    @Query("SELECT * FROM marked_verses WHERE markType = 'LAST_READ' ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestLastReadLocation(): MarkedVerseEntity?

    @Query("SELECT * FROM marked_verses WHERE surahNumber = :surah AND ayahNumber = :ayah AND markType = :type LIMIT 1")
    suspend fun getMarkedVerse(surah: Int, ayah: Int, type: String): MarkedVerseEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM marked_verses WHERE surahNumber = :surah AND ayahNumber = :ayah AND markType = :type)")
    fun isVerseMarkedFlow(surah: Int, ayah: Int, type: String): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM marked_verses WHERE surahNumber = :surah AND ayahNumber = :ayah AND markType = 'FAVORITE')")
    fun isFavoriteFlow(surah: Int, ayah: Int): Flow<Boolean>

    @Delete
    suspend fun deleteMarkedVerse(markedVerse: MarkedVerseEntity)

    @Query("DELETE FROM marked_verses WHERE surahNumber = :surah AND ayahNumber = :ayah AND markType = :type")
    suspend fun deleteMarkedVerseByRef(surah: Int, ayah: Int, type: String)

    @Query("DELETE FROM marked_verses WHERE id = :id")
    suspend fun deleteMarkedVerseById(id: Long)

    @Query("""
        SELECT * FROM marked_verses 
        WHERE surahNameEnglish LIKE '%' || :query || '%' 
           OR textArabic LIKE '%' || :query || '%' 
           OR translation LIKE '%' || :query || '%'
           OR note LIKE '%' || :query || '%'
        ORDER BY timestamp DESC
    """)
    fun searchMarkedVerses(query: String): Flow<List<MarkedVerseEntity>>
}
