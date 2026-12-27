package com.example.core

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppLanguage(val code: String, val nativeLabel: String, val isRtl: Boolean) {
    ARABIC("ar", "العربية", true),
    FRENCH("fr", "Français", false),
    ENGLISH("en", "English", false);

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: FRENCH
    }
}

enum class Riwayah(val key: String, val labelAr: String, val labelFr: String, val labelEn: String) {
    HAFS("HAFS", "حفص عن عاصم", "Hafs 'an 'Asim", "Hafs 'an 'Asim"),
    WARSH("WARSH", "ورش عن نافع", "Warsh 'an Nafi'", "Warsh 'an Nafi'");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> labelAr
        AppLanguage.FRENCH -> labelFr
        AppLanguage.ENGLISH -> labelEn
    }

    companion object {
        fun fromKey(key: String?): Riwayah =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: HAFS
    }
}

enum class ScriptStyle(val key: String, val labelAr: String, val labelFr: String, val labelEn: String) {
    UTHMANI("UTHMANI", "الرسم العثماني", "Graphie Uthmani", "Uthmani Script"),
    MAGHRIBI("MAGHRIBI", "الخط المغربي", "Style Maghribi", "Maghribi Style");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> labelAr
        AppLanguage.FRENCH -> labelFr
        AppLanguage.ENGLISH -> labelEn
    }

    companion object {
        fun fromKey(key: String?): ScriptStyle =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: UTHMANI
    }
}

enum class MemorizationStatus(val key: String) {
    NEW("NEW"),
    LEARNING("LEARNING"),
    REVIEW("REVIEW"),
    MASTERED("MASTERED");

    companion object {
        fun fromKey(key: String?): MemorizationStatus =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: NEW
    }
}

enum class ReviewRating(val quality: Int) {
    AGAIN(1),
    HARD(3),
    GOOD(4),
    MASTERED(5)
}

enum class ValidationContentType(val key: String) {
    ARABIC_TEXT("ARABIC_TEXT"),
    TRANSLATION("TRANSLATION"),
    TAFSIR("TAFSIR"),
    AUDIO_SYNC("AUDIO_SYNC");

    companion object {
        fun fromKey(key: String?): ValidationContentType =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: TAFSIR
    }
}

enum class ValidationStatus(val key: String) {
    PENDING("PENDING"),
    FLAGGED("FLAGGED"),
    VERIFIED("VERIFIED");

    companion object {
        fun fromKey(key: String?): ValidationStatus =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: PENDING
    }
}

enum class RepeatMode(val count: Int, val label: String) {
    ONCE(1, "1×"),
    THREE(3, "3×"),
    FIVE(5, "5×"),
    INFINITE(-1, "∞")
}

data class SurahMeta(
    val number: Int,
    val nameAr: String,
    val transliteration: String,
    val nameFr: String,
    val nameEn: String,
    val ayahCount: Int,
    val isMakki: Boolean,
    val startJuz: Int,
    val startHizb: Int,
    val startPage: Int
) {
    fun localizedName(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> nameAr
        AppLanguage.FRENCH -> nameFr
        AppLanguage.ENGLISH -> nameEn
    }
}

data class JuzMeta(
    val number: Int,
    val startSurah: Int,
    val startAyah: Int,
    val labelAr: String
)

data class HizbMeta(
    val number: Int,
    val juzNumber: Int,
    val firstRubNumber: Int,
    val startSurah: Int,
    val startAyah: Int
)

data class RubMeta(
    val number: Int, // 1..240
    val hizbNumber: Int, // 1..60
    val quarterInHizb: Int, // 1..4
    val juzNumber: Int, // 1..30
    val startSurah: Int,
    val startAyah: Int
)

data class ReciterInfo(
    val id: String,
    val nameAr: String,
    val nameFr: String,
    val nameEn: String,
    val riwayah: Riwayah,
    val everyAyahFolder: String,
    val bitrateLabel: String
) {
    fun localizedName(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> nameAr
        AppLanguage.FRENCH -> nameFr
        AppLanguage.ENGLISH -> nameEn
    }

    fun audioUrl(surah: Int, ayah: Int): String {
        val s = surah.toString().padStart(3, '0')
        val a = ayah.toString().padStart(3, '0')
        return "https://everyayah.com/data/$everyAyahFolder/$s$a.mp3"
    }
}

data class VocabItem(
    val termArabic: String,
    val transliteration: String,
    val meaning: String
)

data class AiPedagogicalExplanation(
    val verseRef: String,
    val language: AppLanguage,
    val summary: String,
    val vocabulary: List<VocabItem>,
    val contextOfRevelation: String,
    val contextIsEstablished: Boolean,
    val teachings: List<String>,
    val classicalReferences: List<String>,
    val disclaimer: String
)

data class AudioPlaybackState(
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentSurah: Int = 0,
    val currentAyah: Int = 0,
    val reciterName: String = "",
    val riwayah: Riwayah = Riwayah.HAFS,
    val repeatMode: RepeatMode = RepeatMode.ONCE,
    val currentRepeatIteration: Int = 1,
    val errorMessage: String? = null
)

data class DivisionProgress(
    val index: Int,
    val label: String,
    val reviewedCount: Int,
    val masteredCount: Int,
    val averageMastery: Int
)

data class RecitationComparisonResult(
    val recognizedTranscript: String,
    val targetTextPlain: String,
    val matchedWordCount: Int,
    val totalWordCount: Int,
    val missedWords: List<String>,
    val approximateWordRatio: Float
)

data class VerseRef(
    val surah: Int,
    val ayah: Int
) {
    val key: String get() = "${surah}_${ayah}"
    val canonicalLabel: String get() = "S$surah:A$ayah"
}

data class UserPreferences(
    val language: AppLanguage = AppLanguage.FRENCH,
    val riwayah: Riwayah = Riwayah.HAFS,
    val scriptStyle: ScriptStyle = ScriptStyle.UTHMANI,
    val darkMode: Boolean = false,
    val arabicFontSizeSp: Float = 26f,
    val dailyGoalAyahs: Int = 10,
    val streakDays: Int = 1,
    val lastStudyEpochDay: Long = 0L,
    val preferredHafsReciterId: String = "alafasy",
    val preferredWarshReciterId: String = "aldosary_warsh",
    val lastReadSurah: Int = 1,
    val lastReadAyah: Int = 1,
    val showArabic: Boolean = true,
    val showTranslation: Boolean = true
)

data class ChecklistStatusItem(
    val key: String,
    val title: String,
    val detail: String,
    val isVerified: Boolean
)
