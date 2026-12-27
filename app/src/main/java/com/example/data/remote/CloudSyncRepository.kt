package com.example.data.remote

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.core.QuranCatalog
import com.example.core.UserPreferences
import com.example.data.local.BookmarkEntity
import com.example.data.local.MemorizationEntity
import com.example.data.local.ValidationEntity
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class CloudProgressDoc(
    val userId: String = "",
    val surahNumber: Long = 1L,
    val ayahNumber: Long = 1L,
    val juzNumber: Long = 1L,
    val hizbNumber: Long = 1L,
    val rubNumber: Long = 1L,
    val masteryScore: Long = 0L,
    val easeFactor: Double = 2.5,
    val intervalDays: Long = 0L,
    val repetitions: Long = 0L,
    val lapses: Long = 0L,
    val nextReviewEpochMs: Long = 0L,
    val lastReviewedEpochMs: Long = 0L,
    val status: String = "NEW",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudBookmarkDoc(
    val userId: String = "",
    val surahNumber: Long = 1L,
    val ayahNumber: Long = 1L,
    val riwayah: String = "HAFS",
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudValidationDoc(
    val userId: String = "",
    val surahNumber: Long = 1L,
    val ayahNumber: Long = 1L,
    val contentType: String = "TAFSIR",
    val reviewStatus: String = "PENDING",
    val comment: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

class CloudSyncRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing cloud sync.")

    fun observeProgress(): Flow<List<MemorizationEntity>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/progress"
        emitAll(
            db.collection("users").document(uid).collection("progress")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        val item = doc.toObject(
                            CloudProgressDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: return@mapNotNull null
                        MemorizationEntity(
                            verseKey = doc.id,
                            surahNumber = item.surahNumber.toInt().coerceIn(1, 114),
                            ayahNumber = item.ayahNumber.toInt().coerceAtLeast(1),
                            juzNumber = item.juzNumber.toInt().coerceIn(1, 30),
                            hizbNumber = item.hizbNumber.toInt().coerceIn(1, 60),
                            rubNumber = item.rubNumber.toInt().coerceIn(1, 240),
                            masteryScore = item.masteryScore.toInt().coerceIn(0, 100),
                            easeFactor = item.easeFactor.coerceIn(1.3, 4.0),
                            intervalDays = item.intervalDays.toInt().coerceIn(0, 3650),
                            repetitions = item.repetitions.toInt().coerceAtLeast(0),
                            lapses = item.lapses.toInt().coerceAtLeast(0),
                            nextReviewEpochMs = item.nextReviewEpochMs.coerceAtLeast(0L),
                            lastReviewedEpochMs = item.lastReviewedEpochMs.coerceAtLeast(0L),
                            status = item.status,
                            updatedAtEpochMs = item.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                            isDirtyForSync = false
                        )
                    }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertUserProfile(prefs: UserPreferences): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val user = auth.currentUser
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            val activeReciter = if (prefs.riwayah.key == "HAFS") {
                prefs.preferredHafsReciterId
            } else {
                prefs.preferredWarshReciterId
            }
            if (!existing.exists()) {
                val createPayload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "language" to prefs.language.code,
                    "riwayah" to prefs.riwayah.key,
                    "scriptStyle" to prefs.scriptStyle.key,
                    "dailyGoalAyahs" to prefs.dailyGoalAyahs.coerceIn(1, 200),
                    "streakDays" to prefs.streakDays.coerceIn(0, 10000),
                    "preferredReciterId" to activeReciter.take(80).ifBlank { "alafasy" },
                    "contentVersion" to QuranCatalog.CONTENT_VERSION,
                    "displayName" to user?.displayName?.take(100),
                    "email" to user?.email?.take(200),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createPayload).await()
            } else {
                val updatePayload = mutableMapOf<String, Any?>(
                    "language" to prefs.language.code,
                    "riwayah" to prefs.riwayah.key,
                    "scriptStyle" to prefs.scriptStyle.key,
                    "dailyGoalAyahs" to prefs.dailyGoalAyahs.coerceIn(1, 200),
                    "streakDays" to prefs.streakDays.coerceIn(0, 10000),
                    "preferredReciterId" to activeReciter.take(80).ifBlank { "alafasy" },
                    "contentVersion" to QuranCatalog.CONTENT_VERSION,
                    "displayName" to user?.displayName?.take(100),
                    "email" to user?.email?.take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertProgress(record: MemorizationEntity): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/progress/${record.verseKey}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("progress").document(record.verseKey)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "surahNumber" to record.surahNumber.coerceIn(1, 114),
                    "ayahNumber" to record.ayahNumber.coerceIn(1, 286),
                    "juzNumber" to record.juzNumber.coerceIn(1, 30),
                    "hizbNumber" to record.hizbNumber.coerceIn(1, 60),
                    "rubNumber" to record.rubNumber.coerceIn(1, 240),
                    "masteryScore" to record.masteryScore.coerceIn(0, 100),
                    "easeFactor" to record.easeFactor.coerceIn(1.3, 4.0),
                    "intervalDays" to record.intervalDays.coerceIn(0, 3650),
                    "repetitions" to record.repetitions.coerceIn(0, 10000),
                    "lapses" to record.lapses.coerceIn(0, 10000),
                    "nextReviewEpochMs" to record.nextReviewEpochMs.coerceAtLeast(0L),
                    "lastReviewedEpochMs" to record.lastReviewedEpochMs.coerceAtLeast(0L),
                    "status" to record.status,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val payload = mapOf(
                    "juzNumber" to record.juzNumber.coerceIn(1, 30),
                    "hizbNumber" to record.hizbNumber.coerceIn(1, 60),
                    "rubNumber" to record.rubNumber.coerceIn(1, 240),
                    "masteryScore" to record.masteryScore.coerceIn(0, 100),
                    "easeFactor" to record.easeFactor.coerceIn(1.3, 4.0),
                    "intervalDays" to record.intervalDays.coerceIn(0, 3650),
                    "repetitions" to record.repetitions.coerceIn(0, 10000),
                    "lapses" to record.lapses.coerceIn(0, 10000),
                    "nextReviewEpochMs" to record.nextReviewEpochMs.coerceAtLeast(0L),
                    "lastReviewedEpochMs" to record.lastReviewedEpochMs.coerceAtLeast(0L),
                    "status" to record.status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertBookmark(bookmark: BookmarkEntity): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/bookmarks/${bookmark.verseKey}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("bookmarks").document(bookmark.verseKey)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "surahNumber" to bookmark.surahNumber.coerceIn(1, 114),
                    "ayahNumber" to bookmark.ayahNumber.coerceIn(1, 286),
                    "riwayah" to bookmark.riwayah,
                    "note" to bookmark.note?.take(1000)?.takeIf { it.isNotBlank() },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val payload = mutableMapOf<String, Any?>(
                    "riwayah" to bookmark.riwayah,
                    "note" to bookmark.note?.take(1000)?.takeIf { it.isNotBlank() },
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteBookmark(verseKey: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/bookmarks/$verseKey"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("bookmarks").document(verseKey)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertValidation(validation: ValidationEntity): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/validations/${validation.validationKey}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("validations").document(validation.validationKey)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "surahNumber" to validation.surahNumber.coerceIn(1, 114),
                    "ayahNumber" to validation.ayahNumber.coerceIn(1, 286),
                    "contentType" to validation.contentType,
                    "reviewStatus" to validation.reviewStatus,
                    "comment" to validation.comment?.take(1000)?.takeIf { it.isNotBlank() },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val payload = mutableMapOf<String, Any?>(
                    "contentType" to validation.contentType,
                    "reviewStatus" to validation.reviewStatus,
                    "comment" to validation.comment?.take(1000)?.takeIf { it.isNotBlank() },
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchAllBookmarksOnce(): Result<List<BookmarkEntity>> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/bookmarks"
        return try {
            val snapshot = db.collection("users").document(uid).collection("bookmarks").get().await()
            val items = snapshot.documents.mapNotNull { doc ->
                val item = doc.toObject(
                    CloudBookmarkDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: return@mapNotNull null
                BookmarkEntity(
                    verseKey = doc.id,
                    surahNumber = item.surahNumber.toInt().coerceIn(1, 114),
                    ayahNumber = item.ayahNumber.toInt().coerceAtLeast(1),
                    riwayah = item.riwayah,
                    note = item.note,
                    updatedAtEpochMs = item.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                    isDirtyForSync = false
                )
            }
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun fetchAllValidationsOnce(): Result<List<ValidationEntity>> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/validations"
        return try {
            val snapshot = db.collection("users").document(uid).collection("validations").get().await()
            val items = snapshot.documents.mapNotNull { doc ->
                val item = doc.toObject(
                    CloudValidationDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: return@mapNotNull null
                ValidationEntity(
                    validationKey = doc.id,
                    surahNumber = item.surahNumber.toInt().coerceIn(1, 114),
                    ayahNumber = item.ayahNumber.toInt().coerceAtLeast(1),
                    contentType = item.contentType,
                    reviewStatus = item.reviewStatus,
                    comment = item.comment,
                    updatedAtEpochMs = item.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                    isDirtyForSync = false
                )
            }
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }
}
