package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AyatiDao {

    // --- Verses ---
    @Query("SELECT * FROM verses WHERE surahNumber = :surah ORDER BY ayahNumber ASC")
    fun observeVersesForSurah(surah: Int): Flow<List<VerseEntity>>

    @Query("SELECT * FROM verses WHERE surahNumber = :surah ORDER BY ayahNumber ASC")
    suspend fun getVersesForSurah(surah: Int): List<VerseEntity>

    @Query("SELECT * FROM verses WHERE verseKey = :key LIMIT 1")
    suspend fun getVerse(key: String): VerseEntity?

    @Query("SELECT * FROM verses WHERE juzNumber = :juz ORDER BY globalNumber ASC")
    fun observeVersesForJuz(juz: Int): Flow<List<VerseEntity>>

    @Query("SELECT * FROM verses WHERE hizbNumber = :hizb ORDER BY globalNumber ASC")
    fun observeVersesForHizb(hizb: Int): Flow<List<VerseEntity>>

    @Query("SELECT * FROM verses WHERE rubNumber = :rub ORDER BY globalNumber ASC")
    fun observeVersesForRub(rub: Int): Flow<List<VerseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVerses(verses: List<VerseEntity>)

    @Query("UPDATE verses SET textWarsh = :warshText WHERE surahNumber = :surah AND ayahNumber = :ayah")
    suspend fun updateWarshText(surah: Int, ayah: Int, warshText: String)

    @Query("SELECT COUNT(*) FROM verses")
    suspend fun countVerses(): Int

    // --- Offline Surahs ---
    @Query("SELECT * FROM offline_surahs ORDER BY surahNumber ASC")
    fun observeOfflineSurahs(): Flow<List<OfflineSurahEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOfflineSurah(info: OfflineSurahEntity)

    @Query("SELECT surahNumber FROM offline_surahs")
    suspend fun getOfflineSurahNumbers(): List<Int>

    // --- Memorization ---
    @Query("SELECT * FROM memorization_progress ORDER BY nextReviewEpochMs ASC")
    fun observeAllProgress(): Flow<List<MemorizationEntity>>

    @Query("SELECT * FROM memorization_progress")
    suspend fun getAllProgressSnapshot(): List<MemorizationEntity>

    @Query("SELECT * FROM memorization_progress WHERE verseKey = :key LIMIT 1")
    suspend fun getProgress(key: String): MemorizationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(record: MemorizationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllProgress(records: List<MemorizationEntity>)

    @Query("UPDATE memorization_progress SET isDirtyForSync = 0 WHERE verseKey = :key")
    suspend fun markProgressSynced(key: String)

    // --- Bookmarks ---
    @Query("SELECT * FROM bookmarks ORDER BY updatedAtEpochMs DESC")
    fun observeBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks")
    suspend fun getBookmarksSnapshot(): List<BookmarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: BookmarkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllBookmarks(bookmarks: List<BookmarkEntity>)

    @Query("DELETE FROM bookmarks WHERE verseKey = :key")
    suspend fun deleteBookmark(key: String)

    // --- Validations ---
    @Query("SELECT * FROM validations ORDER BY updatedAtEpochMs DESC")
    fun observeValidations(): Flow<List<ValidationEntity>>

    @Query("SELECT * FROM validations")
    suspend fun getValidationsSnapshot(): List<ValidationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertValidation(validation: ValidationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllValidations(validations: List<ValidationEntity>)
}
