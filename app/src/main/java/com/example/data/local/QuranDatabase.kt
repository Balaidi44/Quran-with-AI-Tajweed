package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.AyahEntity
import com.example.data.model.BookmarkEntity
import com.example.data.model.LastReadEntity
import com.example.data.model.MarkedVerseEntity
import com.example.data.model.MemorizationEntity
import com.example.data.model.ReadingGoalEntity
import com.example.data.model.SurahEntity

@Database(
    entities = [
        BookmarkEntity::class,
        LastReadEntity::class,
        MemorizationEntity::class,
        ReadingGoalEntity::class,
        SurahEntity::class,
        AyahEntity::class,
        MarkedVerseEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class QuranDatabase : RoomDatabase() {
    abstract fun quranDao(): QuranDao
    abstract fun markedVerseDao(): MarkedVerseDao

    companion object {
        @Volatile
        private var INSTANCE: QuranDatabase? = null

        fun getDatabase(context: Context): QuranDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    QuranDatabase::class.java,
                    "quran_recitation_db"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
