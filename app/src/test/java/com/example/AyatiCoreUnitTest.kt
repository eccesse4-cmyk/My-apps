package com.example

import com.example.core.QuranCatalog
import com.example.core.ReviewRating
import com.example.core.Riwayah
import com.example.domain.MemorizationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AyatiCoreUnitTest {

    @Test
    fun quranCatalog_hasExact114SurahsAnd6236HafsVerses() {
        assertEquals(114, QuranCatalog.ALL_SURAHS.size)
        assertEquals(6236, QuranCatalog.ALL_SURAHS.sumOf { it.ayahCount })
        assertEquals(30, QuranCatalog.ALL_JUZ.size)
        assertEquals(60, QuranCatalog.ALL_HIZB.size)
        assertEquals(240, QuranCatalog.ALL_RUB.size)
        assertTrue(QuranCatalog.ALL_SURAHS.indices.all { QuranCatalog.ALL_SURAHS[it].number == it + 1 })
    }

    @Test
    fun quranCatalog_hizbAndReciterUrlsMatchRiwayah() {
        val fatihahHizb = QuranCatalog.exactStartHizb(1)
        val nabaHizb = QuranCatalog.exactStartHizb(78)
        assertEquals(1, fatihahHizb)
        assertEquals(59, nabaHizb)

        val hafsReciter = QuranCatalog.recitersFor(Riwayah.HAFS).first()
        val warshReciter = QuranCatalog.recitersFor(Riwayah.WARSH).first()
        assertTrue(hafsReciter.audioUrl(1, 1).endsWith("/001001.mp3"))
        assertTrue(warshReciter.audioUrl(2, 255).contains("warsh"))
        assertTrue(warshReciter.audioUrl(2, 255).endsWith("/002255.mp3"))
    }

    @Test
    fun sm2Engine_handlesLearningForgettingAndMastery() {
        val now = 1_700_000_000_000L
        val first = MemorizationEngine.computeNextReview(
            current = null,
            surah = 1, ayah = 1, juz = 1, hizb = 1, rub = 1,
            rating = ReviewRating.GOOD,
            nowMs = now
        )
        assertEquals(1, first.repetitions)
        assertEquals(2, first.intervalDays)
        assertEquals(20, first.masteryScore)

        val forgotten = MemorizationEngine.computeNextReview(
            current = first,
            surah = 1, ayah = 1, juz = 1, hizb = 1, rub = 1,
            rating = ReviewRating.AGAIN,
            nowMs = now
        )
        assertEquals(0, forgotten.repetitions)
        assertEquals(1, forgotten.lapses)
        assertEquals(1, forgotten.intervalDays)
        assertTrue(forgotten.nextReviewEpochMs > now)

        var prog = first
        repeat(4) {
            prog = MemorizationEngine.computeNextReview(
                current = prog,
                surah = 1, ayah = 1, juz = 1, hizb = 1, rub = 1,
                rating = ReviewRating.MASTERED,
                nowMs = now
            )
        }
        assertEquals("MASTERED", prog.status)
        assertTrue(prog.masteryScore >= 85)
    }

    @Test
    fun arabicComparison_normalizesDiacriticsAndFlagsMissedWords() {
        val target = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"
        val exactPlain = "بسم الله الرحمن الرحيم"
        val resExact = MemorizationEngine.compareRecitationCautiously(target, exactPlain)
        assertEquals(resExact.totalWordCount, resExact.matchedWordCount)
        assertTrue(resExact.missedWords.isEmpty())

        val partial = "بسم الله الرحيم"
        val resPartial = MemorizationEngine.compareRecitationCautiously(target, partial)
        assertFalse(resPartial.missedWords.isEmpty())
        assertTrue(resPartial.approximateWordRatio in 0.5f..0.9f)
    }

    @Test
    fun maskVerseForRecall_hidesTrailingWords() {
        val masked = MemorizationEngine.maskVerseForRecall("إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ", 0.5f)
        assertTrue(masked.contains("____"))
        assertTrue(masked.startsWith("إِيَّاكَ"))
    }
}
