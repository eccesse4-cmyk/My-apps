package com.example.data.ai

import android.util.Log
import com.example.core.AiPedagogicalExplanation
import com.example.core.AppLanguage
import com.example.core.VocabItem
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AyatiAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

/**
 * Generates clearly labeled AI pedagogical study sheets via Firebase AI Logic.
 * Uses gemini-4-hydrogen (ThinkingLevel.LOW) with automatic failover to
 * gemini-3.5-flash-lite (ThinkingLevel.MINIMAL) on transient errors only.
 */
class AyatiAiRepository {

    private val studySheetSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Concise pedagogical explanation in the target language"),
            "vocabulary" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "termArabic" to Schema.string(description = "Exact Arabic word or phrase from the verse"),
                        "transliteration" to Schema.string(description = "Latin transliteration or concise morphological root"),
                        "meaning" to Schema.string(description = "Clear meaning in the target language")
                    )
                ),
                description = "2 to 6 key vocabulary items from the verse"
            ),
            "contextIsEstablished" to Schema.boolean(description = "True only if a well-established authentic Asbab al-Nuzul report exists"),
            "contextOfRevelation" to Schema.string(description = "Context of revelation if established, otherwise state honestly that no specific report is established"),
            "teachings" to Schema.array(
                items = Schema.string(),
                description = "2 to 4 grounded spiritual and practical teachings"
            ),
            "classicalReferences" to Schema.array(
                items = Schema.string(),
                description = "Well-known classical Tafsir works to consult for scholarly verification (e.g. Tafsir Ibn Kathir, At-Tabari, Al-Qurtubi, As-Sa'di)"
            )
        )
    )

    private val studySystemInstruction = content {
        text(
            "You are a respectful, academically rigorous Quran study assistant. " +
                "Never invent Quranic text, fabricated Hadith, or fictional Asbab al-Nuzul. " +
                "Always distinguish pedagogical AI summaries from authoritative classical Tafsir. " +
                "If a specific occasion of revelation (Asbab al-Nuzul) is not established with certainty, " +
                "set contextIsEstablished=false and state clearly that no specific occasion is established. " +
                "Never claim to issue fatwas or certify Tajwid."
        )
    }

    private fun buildStructuredConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = studySheetSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun buildTextConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 1024
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryStudyModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildStructuredConfig(ThinkingLevel.LOW),
            systemInstruction = studySystemInstruction
        )
    }

    private val fallbackStudyModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildStructuredConfig(ThinkingLevel.MINIMAL),
            systemInstruction = studySystemInstruction
        )
    }

    private val primaryCoachModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildTextConfig(ThinkingLevel.LOW),
            systemInstruction = studySystemInstruction
        )
    }

    private val fallbackCoachModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildTextConfig(ThinkingLevel.MINIMAL),
            systemInstruction = studySystemInstruction
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over to gemini-3.5-flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generatePedagogicalSheet(
        surahNumber: Int,
        ayahNumber: Int,
        arabicVerse: String,
        translation: String,
        tafsirHint: String?,
        language: AppLanguage
    ): Result<AiPedagogicalExplanation> {
        val targetLangName = when (language) {
            AppLanguage.ARABIC -> "Arabic (العربية الفصحى الميسرة)"
            AppLanguage.FRENCH -> "French (Français clair et respectueux)"
            AppLanguage.ENGLISH -> "English (clear and respectful)"
        }
        val prompt = buildString {
            appendLine("Prepare an educational pedagogical study aid in $targetLangName for Surah $surahNumber, Ayah $ayahNumber.")
            appendLine("Canonical Arabic verse: $arabicVerse")
            appendLine("Translation reference: $translation")
            if (!tafsirHint.isNullOrBlank()) {
                appendLine("Traditional Tafsir Al-Muyassar reference (do not copy blindly; summarize respectfully): $tafsirHint")
            }
            appendLine("Return ONLY the requested structured JSON fields in $targetLangName.")
        }

        return try {
            val jsonText = runWithFallback(primaryStudyModel, fallbackStudyModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonText.isBlank()) {
                return Result.failure(IllegalStateException("Empty AI response."))
            }
            val root = JSONObject(jsonText)
            val vocabList = mutableListOf<VocabItem>()
            val vArr = root.optJSONArray("vocabulary")
            if (vArr != null) {
                for (i in 0 until vArr.length()) {
                    val obj = vArr.getJSONObject(i)
                    vocabList.add(
                        VocabItem(
                            termArabic = obj.optString("termArabic"),
                            transliteration = obj.optString("transliteration"),
                            meaning = obj.optString("meaning")
                        )
                    )
                }
            }
            val teachings = mutableListOf<String>()
            val tArr = root.optJSONArray("teachings")
            if (tArr != null) {
                for (i in 0 until tArr.length()) {
                    teachings.add(tArr.getString(i))
                }
            }
            val refs = mutableListOf<String>()
            val rArr = root.optJSONArray("classicalReferences")
            if (rArr != null) {
                for (i in 0 until rArr.length()) {
                    refs.add(rArr.getString(i))
                }
            }
            val disclaimer = when (language) {
                AppLanguage.ARABIC -> "شرح تربوي مولد بالذكاء الاصطناعي — للمراجعة العلمية يُرجى الرجوع إلى التفاسير المعتمدة والعلماء."
                AppLanguage.FRENCH -> "Explication pédagogique générée par IA — ne remplace pas un tafsir classique validé par un savant."
                AppLanguage.ENGLISH -> "AI-generated pedagogical aid — does not replace classical scholar-validated Tafsir."
            }
            Result.success(
                AiPedagogicalExplanation(
                    verseRef = "S$surahNumber:A$ayahNumber",
                    language = language,
                    summary = root.optString("summary"),
                    vocabulary = vocabList,
                    contextOfRevelation = root.optString("contextOfRevelation"),
                    contextIsEstablished = root.optBoolean("contextIsEstablished", false),
                    teachings = teachings,
                    classicalReferences = refs,
                    disclaimer = disclaimer
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI pedagogical sheet timed out", e)
            Result.failure(Exception("AI request timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI pedagogical generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateRecitationTip(
        surahNumber: Int,
        ayahNumber: Int,
        targetArabic: String,
        missedWords: List<String>,
        language: AppLanguage
    ): Result<String> {
        val targetLang = when (language) {
            AppLanguage.ARABIC -> "Arabic"
            AppLanguage.FRENCH -> "French"
            AppLanguage.ENGLISH -> "English"
        }
        val prompt = """
            Give 2–3 short, encouraging memorization and articulation study tips in $targetLang for Surah $surahNumber, Ayah $ayahNumber ($targetArabic).
            Words flagged by a rough automated lexical check (possibly missed or misread): ${missedWords.joinToString(", ").ifBlank { "none" }}.
            Remind gently at the end that automated speech tools cannot certify Tajwid and a qualified teacher should listen.
        """.trimIndent()

        return try {
            val text = runWithFallback(primaryCoachModel, fallbackCoachModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (text.isBlank()) Result.failure(IllegalStateException("Empty coaching response."))
            else Result.success(text.trim())
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI coaching timed out", e)
            Result.failure(Exception("AI request timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI coaching failed", e)
            Result.failure(e)
        }
    }
}
