package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        VerseEntity::class,
        MemorizationEntity::class,
        BookmarkEntity::class,
        ValidationEntity::class,
        OfflineSurahEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AyatiDatabase : RoomDatabase() {
    abstract fun ayatiDao(): AyatiDao

    companion object {
        @Volatile
        private var INSTANCE: AyatiDatabase? = null

        fun getInstance(context: Context): AyatiDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AyatiDatabase::class.java,
                    "ayati_quran.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
