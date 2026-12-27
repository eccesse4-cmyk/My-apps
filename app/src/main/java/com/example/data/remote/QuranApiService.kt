package com.example.data.remote

import android.util.Log
import com.example.core.QuranCatalog
import com.example.data.local.VerseEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "QuranApiService"

/**
 * Fetches verified, authentic Quranic text, translations, and referenced Tafsir:
 * - Hafs Uthmani + French (Hamidullah) + English (Saheeh International) + Arabic Tafsir (Al-Muyassar)
 *   from AlQuran Cloud multi-edition endpoint.
 * - Warsh text from King Fahd Complex digital edition (ara-quranwarsh) via jsDelivr CDN.
 */
class QuranApiService {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    suspend fun fetchSurahBundle(surahNumber: Int): Result<List<VerseEntity>> = withContext(Dispatchers.IO) {
        try {
            require(surahNumber in 1..114) { "Invalid surah number: $surahNumber" }
            val url =
                "https://api.alquran.cloud/v1/surah/$surahNumber/editions/quran-uthmani,fr.hamidullah,en.sahih,ar.muyassar"
            val request = Request.Builder().url(url).build()
            val bodyString = client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("HTTP ${response.code} fetching surah $surahNumber")
                }
                response.body?.string() ?: throw IllegalStateException("Empty body for surah $surahNumber")
            }

            val root = JSONObject(bodyString)
            val dataArray = root.getJSONArray("data")
            if (dataArray.length() < 4) {
                throw IllegalStateException("Incomplete edition bundle for surah $surahNumber")
            }

            val hafsAyahs = dataArray.getJSONObject(0).getJSONArray("ayahs")
            val frAyahs = dataArray.getJSONObject(1).getJSONArray("ayahs")
            val enAyahs = dataArray.getJSONObject(2).getJSONArray("ayahs")
            val tafsirAyahs = dataArray.getJSONObject(3).getJSONArray("ayahs")

            val warshMap = fetchWarshMapSafe(surahNumber)

            val entities = ArrayList<VerseEntity>(hafsAyahs.length())
            for (i in 0 until hafsAyahs.length()) {
                val hObj = hafsAyahs.getJSONObject(i)
                val ayahNum = hObj.getInt("numberInSurah")
                val globalNum = hObj.getInt("number")
                val juzNum = hObj.optInt("juz", 1).coerceIn(1, 30)
                val rubNum = hObj.optInt("hizbQuarter", 1).coerceIn(1, 240)
                val hizbNum = ((rubNum - 1) / 4) + 1
                val pageNum = hObj.optInt("page", 1).coerceIn(1, 604)

                val textHafs = hObj.getString("text")
                val textFr = if (i < frAyahs.length()) frAyahs.getJSONObject(i).optString("text", "") else ""
                val textEn = if (i < enAyahs.length()) enAyahs.getJSONObject(i).optString("text", "") else ""
                val tafsirAr = if (i < tafsirAyahs.length()) tafsirAyahs.getJSONObject(i).optString("text", "").takeIf { it.isNotBlank() } else null

                entities.add(
                    VerseEntity(
                        verseKey = "${surahNumber}_$ayahNum",
                        surahNumber = surahNumber,
                        ayahNumber = ayahNum,
                        globalNumber = globalNum,
                        juzNumber = juzNum,
                        hizbNumber = hizbNum,
                        rubNumber = rubNum,
                        pageNumber = pageNum,
                        textHafsUthmani = textHafs,
                        textWarsh = warshMap[ayahNum],
                        translationFr = textFr,
                        translationEn = textEn,
                        tafsirMuyassarAr = tafsirAr,
                        contentVersion = QuranCatalog.CONTENT_VERSION,
                        sourceAttribution = QuranCatalog.SOURCE_HAFS
                    )
                )
            }
            Result.success(entities)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to fetch surah $surahNumber bundle", e)
            Result.failure(e)
        }
    }

    /**
     * Fetches authentic Warsh verses chapter-by-chapter from fawazahmed0/quran-api CDN.
     * Returns an empty map cleanly if the CDN is temporarily unavailable so Hafs/Tafsir still load.
     */
    suspend fun fetchWarshMapSafe(surahNumber: Int): Map<Int, String> = withContext(Dispatchers.IO) {
        try {
            val url = "https://cdn.jsdelivr.net/gh/fawazahmed0/quran-api@1/editions/ara-quranwarsh/$surahNumber.json"
            val request = Request.Builder().url(url).build()
            val bodyString = client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.w(TAG, "Warsh CDN returned HTTP ${response.code} for surah $surahNumber")
                    return@withContext emptyMap()
                }
                response.body?.string() ?: return@withContext emptyMap()
            }
            val root = JSONObject(bodyString)
            val chapterArr = root.optJSONArray("chapter") ?: return@withContext emptyMap()
            val map = HashMap<Int, String>(chapterArr.length())
            for (i in 0 until chapterArr.length()) {
                val obj = chapterArr.getJSONObject(i)
                val verseNum = obj.optInt("verse", 0)
                val text = obj.optString("text", "")
                if (verseNum > 0 && text.isNotBlank()) {
                    map[verseNum] = text
                }
            }
            map
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Could not fetch Warsh edition for surah $surahNumber: ${e.message}")
            emptyMap()
        }
    }
}
