package com.example.data

import android.content.Context
import android.util.Log
import com.example.core.QuranCatalog
import com.example.core.ReviewRating
import com.example.core.Riwayah
import com.example.core.UserPreferences
import com.example.core.ValidationContentType
import com.example.core.ValidationStatus
import com.example.data.local.AyatiDatabase
import com.example.data.local.BookmarkEntity
import com.example.data.local.MemorizationEntity
import com.example.data.local.OfflineSurahEntity
import com.example.data.local.PreferencesStore
import com.example.data.local.ValidationEntity
import com.example.data.local.VerseEntity
import com.example.data.remote.CloudSyncRepository
import com.example.data.remote.QuranApiService
import com.example.domain.MemorizationEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "QuranRepository"

/**
 * Offline-first repository combining Room local storage, verified Quran APIs
 * (AlQuran Cloud + Warsh CDN), DataStore preferences, and owner-isolated Firestore sync.
 */
class QuranRepository(
    context: Context,
    private val db: AyatiDatabase = AyatiDatabase.getInstance(context),
    val prefsStore: PreferencesStore = PreferencesStore(context),
    private val apiService: QuranApiService = QuranApiService(),
    val cloudSync: CloudSyncRepository = CloudSyncRepository(context)
) {
    private val dao = db.ayatiDao()

    val preferences: Flow<UserPreferences> = prefsStore.preferences
    val allProgress: Flow<List<MemorizationEntity>> = dao.observeAllProgress()
    val allBookmarks: Flow<List<BookmarkEntity>> = dao.observeBookmarks()
    val allValidations: Flow<List<ValidationEntity>> = dao.observeValidations()
    val offlineSurahs: Flow<List<OfflineSurahEntity>> = dao.observeOfflineSurahs()

    fun observeSurah(surahNumber: Int): Flow<List<VerseEntity>> = dao.observeVersesForSurah(surahNumber)
    fun observeJuz(juzNumber: Int): Flow<List<VerseEntity>> = dao.observeVersesForJuz(juzNumber)
    fun observeHizb(hizbNumber: Int): Flow<List<VerseEntity>> = dao.observeVersesForHizb(hizbNumber)
    fun observeRub(rubNumber: Int): Flow<List<VerseEntity>> = dao.observeVersesForRub(rubNumber)

    suspend fun getVerse(surah: Int, ayah: Int): VerseEntity? = dao.getVerse("${surah}_$ayah")

    /**
     * Seeds verified starter verses (1, 112, 113, 114) into Room on first launch
     * so offline reading works immediately before network calls complete.
     */
    suspend fun ensureSeeded() {
        if (dao.countVerses() == 0) {
            dao.upsertVerses(QuranCatalog.BUNDLED_STARTER_VERSES)
        }
    }

    /**
     * Hydrates a Surah from AlQuran Cloud (+ Warsh CDN) if missing or lacking Tafsir/Warsh.
     * Falls back seamlessly to cached Room verses when offline.
     */
    suspend fun ensureSurahLoaded(surahNumber: Int, forceRefresh: Boolean = false): Result<Unit> {
        val local = dao.getVersesForSurah(surahNumber)
        val hasCompleteLocal = local.isNotEmpty() &&
            local.size == QuranCatalog.surahByNumber(surahNumber).ayahCount &&
            local.first().tafsirMuyassarAr != null &&
            local.first().textWarsh != null

        if (!forceRefresh && hasCompleteLocal) {
            return Result.success(Unit)
        }

        val remoteResult = apiService.fetchSurahBundle(surahNumber)
        return remoteResult.fold(
            onSuccess = { verses ->
                dao.upsertVerses(verses)
                dao.upsertOfflineSurah(
                    OfflineSurahEntity(
                        surahNumber = surahNumber,
                        ayahCount = verses.size,
                        hasWarshText = verses.any { !it.textWarsh.isNullOrBlank() },
                        hasTafsir = verses.any { !it.tafsirMuyassarAr.isNullOrBlank() },
                        contentVersion = QuranCatalog.CONTENT_VERSION,
                        downloadedAtEpochMs = System.currentTimeMillis()
                    )
                )
                Result.success(Unit)
            },
            onFailure = { error ->
                if (local.isNotEmpty()) {
                    // Graceful offline reading with existing local copy
                    Result.success(Unit)
                } else {
                    Result.failure(error)
                }
            }
        )
    }

    suspend fun downloadSurahRange(
        surahs: IntRange,
        onProgress: (done: Int, total: Int, currentSurah: Int) -> Unit
    ): Result<Int> {
        val list = surahs.toList()
        var succeeded = 0
        for ((idx, surah) in list.withIndex()) {
            onProgress(idx, list.size, surah)
            val res = ensureSurahLoaded(surah, forceRefresh = false)
            if (res.isSuccess) succeeded++
        }
        onProgress(list.size, list.size, list.lastOrNull() ?: 1)
        return if (succeeded > 0) Result.success(succeeded)
        else Result.failure(IllegalStateException("Network unavailable to download surahs."))
    }

    suspend fun addVerseToMemorizationQueue(verse: VerseEntity): Result<Unit> {
        val existing = dao.getProgress(verse.verseKey)
        if (existing != null) return Result.success(Unit)
        val now = System.currentTimeMillis()
        val entry = MemorizationEntity(
            verseKey = verse.verseKey,
            surahNumber = verse.surahNumber,
            ayahNumber = verse.ayahNumber,
            juzNumber = verse.juzNumber,
            hizbNumber = verse.hizbNumber,
            rubNumber = verse.rubNumber,
            masteryScore = 10,
            easeFactor = 2.5,
            intervalDays = 0,
            repetitions = 0,
            lapses = 0,
            nextReviewEpochMs = now,
            lastReviewedEpochMs = 0L,
            status = "LEARNING",
            updatedAtEpochMs = now,
            isDirtyForSync = true
        )
        dao.upsertProgress(entry)
        cloudSync.upsertProgress(entry).onSuccess {
            dao.markProgressSynced(entry.verseKey)
        }
        return Result.success(Unit)
    }

    suspend fun recordVerseReview(
        verse: VerseEntity,
        rating: ReviewRating
    ): MemorizationEntity {
        val now = System.currentTimeMillis()
        val current = dao.getProgress(verse.verseKey)
        val updated = MemorizationEngine.computeNextReview(
            current = current,
            surah = verse.surahNumber,
            ayah = verse.ayahNumber,
            juz = verse.juzNumber,
            hizb = verse.hizbNumber,
            rub = verse.rubNumber,
            rating = rating,
            nowMs = now
        )
        dao.upsertProgress(updated)
        prefsStore.recordStudyActivity(now / 86_400_000L)
        cloudSync.upsertProgress(updated).onSuccess {
            dao.markProgressSynced(updated.verseKey)
        }
        return updated
    }

    suspend fun toggleBookmark(
        surah: Int,
        ayah: Int,
        riwayah: Riwayah,
        note: String?,
        currentlyBookmarked: Boolean
    ) {
        val key = "${surah}_$ayah"
        if (currentlyBookmarked && note.isNullOrBlank()) {
            dao.deleteBookmark(key)
            cloudSync.deleteBookmark(key)
        } else {
            val entity = BookmarkEntity(
                verseKey = key,
                surahNumber = surah,
                ayahNumber = ayah,
                riwayah = riwayah.key,
                note = note?.trim()?.take(1000)?.takeIf { it.isNotBlank() },
                updatedAtEpochMs = System.currentTimeMillis(),
                isDirtyForSync = true
            )
            dao.upsertBookmark(entity)
            cloudSync.upsertBookmark(entity)
        }
    }

    suspend fun saveValidationLog(
        surah: Int,
        ayah: Int,
        contentType: ValidationContentType,
        status: ValidationStatus,
        comment: String?
    ): Result<Unit> {
        val key = "${surah}_${ayah}_${contentType.key}"
        val entity = ValidationEntity(
            validationKey = key,
            surahNumber = surah,
            ayahNumber = ayah,
            contentType = contentType.key,
            reviewStatus = status.key,
            comment = comment?.trim()?.take(1000)?.takeIf { it.isNotBlank() },
            updatedAtEpochMs = System.currentTimeMillis(),
            isDirtyForSync = true
        )
        dao.upsertValidation(entity)
        return cloudSync.upsertValidation(entity)
    }

    /**
     * Two-way sync between local Room records and owner-isolated Firestore subcollections.
     */
    suspend fun syncWithCloud(prefs: UserPreferences): Result<Unit> {
        return try {
            cloudSync.upsertUserProfile(prefs)
            val localProgress = dao.getAllProgressSnapshot()
            for (p in localProgress.filter { it.isDirtyForSync }) {
                cloudSync.upsertProgress(p).onSuccess { dao.markProgressSynced(p.verseKey) }
            }
            val localBookmarks = dao.getBookmarksSnapshot()
            for (b in localBookmarks.filter { it.isDirtyForSync }) {
                cloudSync.upsertBookmark(b)
            }
            val localValidations = dao.getValidationsSnapshot()
            for (v in localValidations.filter { it.isDirtyForSync }) {
                cloudSync.upsertValidation(v)
            }
            // Pull cloud bookmarks & validations cleanly
            cloudSync.fetchAllBookmarksOnce().onSuccess { remote ->
                if (remote.isNotEmpty()) dao.upsertAllBookmarks(remote)
            }
            cloudSync.fetchAllValidationsOnce().onSuccess { remote ->
                if (remote.isNotEmpty()) dao.upsertAllValidations(remote)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Cloud sync error", e)
            Result.failure(e)
        }
    }

    suspend fun mergeRemoteProgress(remote: List<MemorizationEntity>) {
        if (remote.isEmpty()) return
        val localMap = dao.getAllProgressSnapshot().associateBy { it.verseKey }
        val toMerge = remote.filter { r ->
            val l = localMap[r.verseKey]
            l == null || r.updatedAtEpochMs >= l.updatedAtEpochMs
        }
        if (toMerge.isNotEmpty()) {
            dao.upsertAllProgress(toMerge)
        }
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("app", "Ayati")
        root.put("contentVersion", QuranCatalog.CONTENT_VERSION)
        root.put("exportedAtEpochMs", System.currentTimeMillis())

        val progressArr = JSONArray()
        for (p in dao.getAllProgressSnapshot()) {
            progressArr.put(JSONObject().apply {
                put("verseKey", p.verseKey)
                put("surahNumber", p.surahNumber)
                put("ayahNumber", p.ayahNumber)
                put("juzNumber", p.juzNumber)
                put("hizbNumber", p.hizbNumber)
                put("rubNumber", p.rubNumber)
                put("masteryScore", p.masteryScore)
                put("easeFactor", p.easeFactor)
                put("intervalDays", p.intervalDays)
                put("repetitions", p.repetitions)
                put("lapses", p.lapses)
                put("nextReviewEpochMs", p.nextReviewEpochMs)
                put("lastReviewedEpochMs", p.lastReviewedEpochMs)
                put("status", p.status)
                put("updatedAtEpochMs", p.updatedAtEpochMs)
            })
        }
        root.put("progress", progressArr)

        val bookmarkArr = JSONArray()
        for (b in dao.getBookmarksSnapshot()) {
            bookmarkArr.put(JSONObject().apply {
                put("verseKey", b.verseKey)
                put("surahNumber", b.surahNumber)
                put("ayahNumber", b.ayahNumber)
                put("riwayah", b.riwayah)
                put("note", b.note ?: "")
                put("updatedAtEpochMs", b.updatedAtEpochMs)
            })
        }
        root.put("bookmarks", bookmarkArr)
        root.toString(2)
    }

    suspend fun importBackupJson(jsonString: String): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject(jsonString)
            var count = 0
            val pArr = root.optJSONArray("progress")
            if (pArr != null) {
                val items = mutableListOf<MemorizationEntity>()
                for (i in 0 until pArr.length()) {
                    val o = pArr.getJSONObject(i)
                    items.add(
                        MemorizationEntity(
                            verseKey = o.getString("verseKey"),
                            surahNumber = o.getInt("surahNumber").coerceIn(1, 114),
                            ayahNumber = o.getInt("ayahNumber").coerceIn(1, 286),
                            juzNumber = o.optInt("juzNumber", 1).coerceIn(1, 30),
                            hizbNumber = o.optInt("hizbNumber", 1).coerceIn(1, 60),
                            rubNumber = o.optInt("rubNumber", 1).coerceIn(1, 240),
                            masteryScore = o.optInt("masteryScore", 0).coerceIn(0, 100),
                            easeFactor = o.optDouble("easeFactor", 2.5).coerceIn(1.3, 4.0),
                            intervalDays = o.optInt("intervalDays", 0).coerceIn(0, 3650),
                            repetitions = o.optInt("repetitions", 0).coerceAtLeast(0),
                            lapses = o.optInt("lapses", 0).coerceAtLeast(0),
                            nextReviewEpochMs = o.optLong("nextReviewEpochMs", 0L),
                            lastReviewedEpochMs = o.optLong("lastReviewedEpochMs", 0L),
                            status = o.optString("status", "LEARNING"),
                            updatedAtEpochMs = o.optLong("updatedAtEpochMs", System.currentTimeMillis()),
                            isDirtyForSync = true
                        )
                    )
                }
                dao.upsertAllProgress(items)
                count += items.size
            }
            val bArr = root.optJSONArray("bookmarks")
            if (bArr != null) {
                val items = mutableListOf<BookmarkEntity>()
                for (i in 0 until bArr.length()) {
                    val o = bArr.getJSONObject(i)
                    items.add(
                        BookmarkEntity(
                            verseKey = o.getString("verseKey"),
                            surahNumber = o.getInt("surahNumber").coerceIn(1, 114),
                            ayahNumber = o.getInt("ayahNumber").coerceIn(1, 286),
                            riwayah = o.optString("riwayah", "HAFS"),
                            note = o.optString("note", "").takeIf { it.isNotBlank() },
                            updatedAtEpochMs = o.optLong("updatedAtEpochMs", System.currentTimeMillis()),
                            isDirtyForSync = true
                        )
                    )
                }
                dao.upsertAllBookmarks(items)
                count += items.size
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Backup import failed", e)
            Result.failure(e)
        }
    }
}
