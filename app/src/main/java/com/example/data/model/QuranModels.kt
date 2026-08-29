package com.example.data.model

import androidx.compose.ui.graphics.Color
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.ui.theme.*

enum class RevelationType {
    MECCAN, MEDINAN
}

data class Surah(
    val number: Int,
    val nameArabic: String,
    val nameEnglish: String,
    val nameTranslation: String,
    val versesCount: Int,
    val revelationType: RevelationType,
    val pageNumber: Int,
    val juzNumber: Int
)

enum class TajweedRuleType(val displayName: String, val arabicName: String) {
    NONE("Normal", "عادي"),
    MADD("Madd (Prolongation)", "المد"),
    GHUNNAH("Ghunnah (Nasalization)", "الغنة"),
    IKHFA("Ikhfa (Concealment)", "الإخفاء"),
    IDGHAM("Idgham (Assimilation)", "الإدغام"),
    IQLAB("Iqlab (Conversion)", "الإقلاب"),
    QALQALAH("Qalqalah (Echo/Bounce)", "القلقلة"),
    TAFKHEEM("Tafkheem (Thick/Heavy)", "التفخيم"),
    SILENT("Silent / Wasl", "الهمزة والوصل")
}

data class TajweedSegment(
    val text: String,
    val ruleType: TajweedRuleType,
    val note: String = ""
)

data class Ayah(
    val surahNumber: Int,
    val ayahNumber: Int,
    val textArabic: String,
    val transliteration: String,
    val translation: String,
    val audioUrl: String,
    val tajweedSegments: List<TajweedSegment> = emptyList(),
    val tafsirNote: String = "",
    val juzNumber: Int = 1,
    val pageNumber: Int = 1
)

data class TajweedExample(
    val arabicText: String,
    val transliteration: String,
    val explanation: String,
    val surahRef: String
)

data class TajweedRule(
    val id: String,
    val titleArabic: String,
    val titleEnglish: String,
    val category: String,
    val description: String,
    val ruleType: TajweedRuleType,
    val letters: String,
    val makhrajTip: String,
    val pronunciationGuide: String,
    val durationCounts: String = "2 Harakat",
    val examples: List<TajweedExample> = emptyList()
)

data class Reciter(
    val id: String,
    val name: String,
    val arabicName: String,
    val style: String,
    val subtext: String,
    val audioUrlPattern: String // formatted with surah/ayah
)

// Room Database Entities

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahName: String,
    val ayahArabic: String,
    val ayahTranslation: String,
    val tag: String = "Favorite", // e.g. "Daily Recite", "Memorization", "Tafsir Note", "Favorite"
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "last_read")
data class LastReadEntity(
    @PrimaryKey val id: Int = 1,
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahName: String,
    val surahArabicName: String,
    val totalVerses: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "memorization_progress")
data class MemorizationEntity(
    @PrimaryKey val ayahKey: String, // "surah_ayah" e.g. "1_1"
    val surahNumber: Int,
    val ayahNumber: Int,
    val status: String = "LEARNING", // "LEARNING", "MEMORIZED", "REVISION"
    val repetitions: Int = 0,
    val lastPracticed: Long = System.currentTimeMillis()
)

@Entity(tableName = "reading_goal")
data class ReadingGoalEntity(
    @PrimaryKey val id: Int = 1,
    val dailyTargetVerses: Int = 10,
    val versesReadToday: Int = 0,
    val streakDays: Int = 1,
    val lastActiveDate: String = ""
)

@Entity(tableName = "surahs")
data class SurahEntity(
    @PrimaryKey val number: Int,
    val nameArabic: String,
    val nameEnglish: String,
    val nameTranslation: String,
    val versesCount: Int,
    val revelationType: String, // "MECCAN" or "MEDINAN"
    val pageNumber: Int,
    val juzNumber: Int
) {
    fun toSurah(): Surah = Surah(
        number = number,
        nameArabic = nameArabic,
        nameEnglish = nameEnglish,
        nameTranslation = nameTranslation,
        versesCount = versesCount,
        revelationType = if (revelationType == "MEDINAN") RevelationType.MEDINAN else RevelationType.MECCAN,
        pageNumber = pageNumber,
        juzNumber = juzNumber
    )
}

@Entity(tableName = "ayahs")
data class AyahEntity(
    @PrimaryKey val id: String, // e.g. "surahNumber_ayahNumber"
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahNameEnglish: String,
    val surahNameArabic: String,
    val textArabic: String,
    val transliteration: String,
    val translation: String,
    val audioUrl: String,
    val tafsirNote: String = "",
    val juzNumber: Int = 1,
    val pageNumber: Int = 1
) {
    fun toAyah(): Ayah = Ayah(
        surahNumber = surahNumber,
        ayahNumber = ayahNumber,
        textArabic = textArabic,
        transliteration = transliteration,
        translation = translation,
        audioUrl = audioUrl,
        tafsirNote = tafsirNote,
        juzNumber = juzNumber,
        pageNumber = pageNumber
    )
}

@Entity(
    tableName = "marked_verses",
    indices = [
        Index(value = ["surahNumber", "ayahNumber", "markType"], unique = true)
    ]
)
data class MarkedVerseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahNameEnglish: String,
    val surahNameArabic: String,
    val textArabic: String,
    val transliteration: String = "",
    val translation: String,
    val markType: String = "FAVORITE", // "FAVORITE", "LAST_READ", "BOOKMARK", "REFLECTION"
    val note: String = "",
    val pageNumber: Int = 1,
    val juzNumber: Int = 1,
    val isFavorite: Boolean = (markType == "FAVORITE"),
    val timestamp: Long = System.currentTimeMillis()
)



