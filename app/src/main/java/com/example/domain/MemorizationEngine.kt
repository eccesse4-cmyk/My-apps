package com.example.domain

import com.example.core.DivisionProgress
import com.example.core.MemorizationStatus
import com.example.core.QuranCatalog
import com.example.core.RecitationComparisonResult
import com.example.core.ReviewRating
import com.example.data.local.MemorizationEntity
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * SM-2 spaced repetition engine with forgetting detection, adaptive daily goal,
 * division aggregations (Surah/Juz/Hizb), and conservative Arabic lexical matching.
 * Never certifies Tajwid or phonetic correctness.
 */
object MemorizationEngine {

    private const val ONE_DAY_MS = 86_400_000L
    private const val MIN_EASE_FACTOR = 1.3
    private const val MAX_EASE_FACTOR = 4.0

    fun computeNextReview(
        current: MemorizationEntity?,
        surah: Int,
        ayah: Int,
        juz: Int,
        hizb: Int,
        rub: Int,
        rating: ReviewRating,
        nowMs: Long = System.currentTimeMillis()
    ): MemorizationEntity {
        val prevEase = current?.easeFactor ?: 2.5
        val prevInterval = current?.intervalDays ?: 0
        val prevReps = current?.repetitions ?: 0
        val prevLapses = current?.lapses ?: 0
        val prevMastery = current?.masteryScore ?: 0
        val q = rating.quality

        val newEase = (prevEase + (0.1 - (5 - q) * (0.08 + (5 - q) * 0.02)))
            .coerceIn(MIN_EASE_FACTOR, MAX_EASE_FACTOR)

        val newReps: Int
        val newLapses: Int
        val newIntervalDays: Int
        val newMastery: Int
        val newStatus: MemorizationStatus

        if (q < 3) {
            // Forgetting detected -> reset interval, increment lapses
            newReps = 0
            newLapses = prevLapses + 1
            newIntervalDays = 1
            newMastery = max(10, prevMastery - 25)
            newStatus = MemorizationStatus.LEARNING
        } else {
            newReps = prevReps + 1
            newLapses = prevLapses
            newIntervalDays = when (newReps) {
                1 -> if (rating == ReviewRating.HARD) 1 else 2
                2 -> if (rating == ReviewRating.HARD) 3 else 6
                else -> (prevInterval * newEase * when (rating) {
                    ReviewRating.HARD -> 0.85
                    ReviewRating.MASTERED -> 1.25
                    else -> 1.0
                }).roundToInt().coerceIn(1, 3650)
            }
            val boost = when (rating) {
                ReviewRating.HARD -> 10
                ReviewRating.GOOD -> 20
                ReviewRating.MASTERED -> 30
                ReviewRating.AGAIN -> 0
            }
            newMastery = min(100, prevMastery + boost)
            newStatus = if (newMastery >= 85 && newReps >= 2) {
                MemorizationStatus.MASTERED
            } else {
                MemorizationStatus.REVIEW
            }
        }

        val nextReviewMs = nowMs + newIntervalDays * ONE_DAY_MS

        return MemorizationEntity(
            verseKey = "${surah}_$ayah",
            surahNumber = surah,
            ayahNumber = ayah,
            juzNumber = juz,
            hizbNumber = hizb,
            rubNumber = rub,
            masteryScore = newMastery,
            easeFactor = newEase,
            intervalDays = newIntervalDays,
            repetitions = newReps,
            lapses = newLapses,
            nextReviewEpochMs = nextReviewMs,
            lastReviewedEpochMs = nowMs,
            status = newStatus.key,
            updatedAtEpochMs = nowMs,
            isDirtyForSync = true
        )
    }

    /**
     * Adjusts daily goal gently based on overdue queue and lapse rate.
     */
    fun recommendedDailyGoal(baseGoal: Int, dueCount: Int, streakDays: Int): Int {
        val adjustment = when {
            dueCount >= baseGoal * 2 -> -2 // Reduce load to prevent burnout
            dueCount == 0 && streakDays >= 7 -> 2 // Gently increase when consistent
            else -> 0
        }
        return (baseGoal + adjustment).coerceIn(3, 50)
    }

    fun isDueForReview(record: MemorizationEntity, nowMs: Long = System.currentTimeMillis()): Boolean =
        record.status != MemorizationStatus.MASTERED.key && record.nextReviewEpochMs <= nowMs

    fun isForgettingRisk(record: MemorizationEntity, nowMs: Long = System.currentTimeMillis()): Boolean =
        record.lapses >= 2 || (record.nextReviewEpochMs < nowMs - 2 * ONE_DAY_MS)

    fun aggregateBySurah(records: List<MemorizationEntity>): List<DivisionProgress> =
        records.groupBy { it.surahNumber }
            .entries
            .sortedBy { it.key }
            .map { (surahNum, items) ->
                val meta = QuranCatalog.surahByNumber(surahNum)
                DivisionProgress(
                    index = surahNum,
                    label = "${surahNum}. ${meta.transliteration}",
                    reviewedCount = items.size,
                    masteredCount = items.count { it.status == MemorizationStatus.MASTERED.key },
                    averageMastery = items.map { it.masteryScore }.average().roundToInt()
                )
            }

    fun aggregateByJuz(records: List<MemorizationEntity>): List<DivisionProgress> =
        records.groupBy { it.juzNumber }
            .entries
            .sortedBy { it.key }
            .map { (juzNum, items) ->
                DivisionProgress(
                    index = juzNum,
                    label = "Juz $juzNum",
                    reviewedCount = items.size,
                    masteredCount = items.count { it.status == MemorizationStatus.MASTERED.key },
                    averageMastery = items.map { it.masteryScore }.average().roundToInt()
                )
            }

    fun aggregateByHizb(records: List<MemorizationEntity>): List<DivisionProgress> =
        records.groupBy { it.hizbNumber }
            .entries
            .sortedBy { it.key }
            .map { (hizbNum, items) ->
                DivisionProgress(
                    index = hizbNum,
                    label = "Hizb $hizbNum",
                    reviewedCount = items.size,
                    masteredCount = items.count { it.status == MemorizationStatus.MASTERED.key },
                    averageMastery = items.map { it.masteryScore }.average().roundToInt()
                )
            }

    /**
     * Strips Arabic diacritics (tashkeel), Tatweel, and normalizes Alef/Ya/Ta-Marbuta forms
     * solely for conservative word-level recall comparison. Never evaluates Tajwid.
     */
    fun normalizeArabicForComparison(input: String): String {
        val tashkeelRegex = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
        return input
            .replace(tashkeelRegex, "")
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ٱ', 'ا')
            .replace('ى', 'ي')
            .replace('ة', 'ه')
            .replace(Regex("[^\\u0621-\\u064A\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun compareRecitationCautiously(
        targetArabic: String,
        transcript: String
    ): RecitationComparisonResult {
        val targetPlain = normalizeArabicForComparison(targetArabic)
        val transcriptPlain = normalizeArabicForComparison(transcript)
        val targetWords = targetPlain.split(' ').filter { it.isNotBlank() }
        val transcriptWords = transcriptPlain.split(' ').filter { it.isNotBlank() }.toMutableList()

        if (targetWords.isEmpty()) {
            return RecitationComparisonResult(transcript, targetPlain, 0, 0, emptyList(), 0f)
        }

        val missed = mutableListOf<String>()
        var matched = 0
        for (word in targetWords) {
            val foundIndex = transcriptWords.indexOfFirst { it == word }
            if (foundIndex >= 0) {
                matched++
                transcriptWords.removeAt(foundIndex)
            } else {
                missed.add(word)
            }
        }
        val ratio = matched.toFloat() / targetWords.size.toFloat()
        return RecitationComparisonResult(
            recognizedTranscript = transcript,
            targetTextPlain = targetPlain,
            matchedWordCount = matched,
            totalWordCount = targetWords.size,
            missedWords = missed,
            approximateWordRatio = ratio
        )
    }

    /**
     * Produces a masked recall prompt hiding the second half of the verse words.
     */
    fun maskVerseForRecall(arabicText: String, revealRatio: Float = 0.4f): String {
        val words = arabicText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.size <= 2) return "•••"
        val visibleCount = (words.size * revealRatio).roundToInt().coerceIn(1, words.size - 1)
        val visiblePart = words.take(visibleCount).joinToString(" ")
        val hiddenPart = (visibleCount until words.size).joinToString(" ") { "____" }
        return "$visiblePart $hiddenPart"
    }
}
