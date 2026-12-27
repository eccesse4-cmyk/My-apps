package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "verses",
    indices = [
        Index(value = ["surahNumber", "ayahNumber"], unique = true),
        Index(value = ["juzNumber"]),
        Index(value = ["hizbNumber"]),
        Index(value = ["rubNumber"])
    ]
)
data class VerseEntity(
    @PrimaryKey val verseKey: String, // "surah_ayah"
    val surahNumber: Int,
    val ayahNumber: Int,
    val globalNumber: Int,
    val juzNumber: Int, // 1..30
    val hizbNumber: Int, // 1..60
    val rubNumber: Int, // 1..240
    val pageNumber: Int,
    val textHafsUthmani: String,
    val textWarsh: String?,
    val translationFr: String,
    val translationEn: String,
    val tafsirMuyassarAr: String?,
    val contentVersion: String,
    val sourceAttribution: String
)

@Entity(tableName = "memorization_progress")
data class MemorizationEntity(
    @PrimaryKey val verseKey: String,
    val surahNumber: Int,
    val ayahNumber: Int,
    val juzNumber: Int,
    val hizbNumber: Int,
    val rubNumber: Int,
    val masteryScore: Int, // 0..100
    val easeFactor: Double,
    val intervalDays: Int,
    val repetitions: Int,
    val lapses: Int,
    val nextReviewEpochMs: Long,
    val lastReviewedEpochMs: Long,
    val status: String, // NEW, LEARNING, REVIEW, MASTERED
    val updatedAtEpochMs: Long,
    val isDirtyForSync: Boolean = true
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val verseKey: String,
    val surahNumber: Int,
    val ayahNumber: Int,
    val riwayah: String,
    val note: String?,
    val updatedAtEpochMs: Long,
    val isDirtyForSync: Boolean = true
)

@Entity(tableName = "validations")
data class ValidationEntity(
    @PrimaryKey val validationKey: String, // "surah_ayah_CONTENTTYPE"
    val surahNumber: Int,
    val ayahNumber: Int,
    val contentType: String,
    val reviewStatus: String,
    val comment: String?,
    val updatedAtEpochMs: Long,
    val isDirtyForSync: Boolean = true
)

@Entity(tableName = "offline_surahs")
data class OfflineSurahEntity(
    @PrimaryKey val surahNumber: Int,
    val ayahCount: Int,
    val hasWarshText: Boolean,
    val hasTafsir: Boolean,
    val contentVersion: String,
    val downloadedAtEpochMs: Long
)
