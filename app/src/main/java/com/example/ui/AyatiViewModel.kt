package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.RecitationAudioManager
import com.example.audio.RecitationRecorder
import com.example.core.AiPedagogicalExplanation
import com.example.core.AppLanguage
import com.example.core.AudioPlaybackState
import com.example.core.QuranCatalog
import com.example.core.RecitationComparisonResult
import com.example.core.RepeatMode
import com.example.core.ReviewRating
import com.example.core.Riwayah
import com.example.core.ScriptStyle
import com.example.core.UiState
import com.example.core.UserPreferences
import com.example.core.ValidationContentType
import com.example.core.ValidationStatus
import com.example.data.QuranRepository
import com.example.data.ai.AyatiAiRepository
import com.example.data.local.BookmarkEntity
import com.example.data.local.MemorizationEntity
import com.example.data.local.OfflineSurahEntity
import com.example.data.local.ValidationEntity
import com.example.data.local.VerseEntity
import com.example.domain.MemorizationEngine
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "AyatiViewModel"

data class DownloadProgressState(
    val isDownloading: Boolean = false,
    val doneCount: Int = 0,
    val totalCount: Int = 0,
    val currentSurah: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
class AyatiViewModel(
    private val userId: String,
    appContext: Context,
    val repository: QuranRepository = QuranRepository(appContext),
    private val aiRepository: AyatiAiRepository = AyatiAiRepository(),
    val audioManager: RecitationAudioManager = RecitationAudioManager(),
    val recorder: RecitationRecorder = RecitationRecorder(appContext)
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = repository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val allProgress: StateFlow<List<MemorizationEntity>> = repository.allProgress
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allBookmarks: StateFlow<List<BookmarkEntity>> = repository.allBookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allValidations: StateFlow<List<ValidationEntity>> = repository.allValidations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val offlineSurahs: StateFlow<List<OfflineSurahEntity>> = repository.offlineSurahs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val audioState: StateFlow<AudioPlaybackState> = audioManager.state

    private val _selectedSurah = MutableStateFlow(1)
    val selectedSurah: StateFlow<Int> = _selectedSurah.asStateFlow()

    private val _surahLoadState = MutableStateFlow<UiState<Unit>>(UiState.Idle)
    val surahLoadState: StateFlow<UiState<Unit>> = _surahLoadState.asStateFlow()

    val currentSurahVerses: StateFlow<List<VerseEntity>> = _selectedSurah
        .flatMapLatest { surah -> repository.observeSurah(surah) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _studyVerse = MutableStateFlow<VerseEntity?>(null)
    val studyVerse: StateFlow<VerseEntity?> = _studyVerse.asStateFlow()

    private val _aiStudyState = MutableStateFlow<UiState<AiPedagogicalExplanation>>(UiState.Idle)
    val aiStudyState: StateFlow<UiState<AiPedagogicalExplanation>> = _aiStudyState.asStateFlow()

    private val _practiceVerse = MutableStateFlow<VerseEntity?>(null)
    val practiceVerse: StateFlow<VerseEntity?> = _practiceVerse.asStateFlow()

    private val _comparisonResult = MutableStateFlow<RecitationComparisonResult?>(null)
    val comparisonResult: StateFlow<RecitationComparisonResult?> = _comparisonResult.asStateFlow()

    private val _aiCoachState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val aiCoachState: StateFlow<UiState<String>> = _aiCoachState.asStateFlow()

    private val _downloadProgress = MutableStateFlow(DownloadProgressState())
    val downloadProgress: StateFlow<DownloadProgressState> = _downloadProgress.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            selectSurah(preferences.value.lastReadSurah)
            // Start owner-scoped Firestore progress observer safely
            observeCloudProgressSafely()
        }
    }

    private fun observeCloudProgressSafely() {
        if (userId.isBlank()) return
        viewModelScope.launch {
            repository.cloudSync.observeProgress()
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    Log.w(TAG, "Cloud progress listener warning: ${(fsError ?: error).message}")
                }
                .collect { remote ->
                    repository.mergeRemoteProgress(remote)
                }
        }
    }

    fun selectSurah(surahNumber: Int, scrollAyah: Int = 1) {
        val target = surahNumber.coerceIn(1, 114)
        _selectedSurah.value = target
        viewModelScope.launch {
            repository.prefsStore.setLastRead(target, scrollAyah)
            _surahLoadState.value = UiState.Loading
            val res = repository.ensureSurahLoaded(target)
            _surahLoadState.value = res.fold(
                onSuccess = { UiState.Success(Unit) },
                onFailure = { UiState.Error(it.localizedMessage ?: "Failed to load surah $target") }
            )
        }
    }

    fun retrySurahLoad() {
        val current = _selectedSurah.value
        viewModelScope.launch {
            _surahLoadState.value = UiState.Loading
            val res = repository.ensureSurahLoaded(current, forceRefresh = true)
            _surahLoadState.value = res.fold(
                onSuccess = { UiState.Success(Unit) },
                onFailure = { UiState.Error(it.localizedMessage ?: "Network unavailable") }
            )
        }
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch {
            repository.prefsStore.setLanguage(lang)
            repository.cloudSync.upsertUserProfile(preferences.value.copy(language = lang))
        }
    }

    fun setRiwayah(riwayah: Riwayah) {
        viewModelScope.launch {
            repository.prefsStore.setRiwayah(riwayah)
            repository.cloudSync.upsertUserProfile(preferences.value.copy(riwayah = riwayah))
        }
    }

    fun setScriptStyle(style: ScriptStyle) {
        viewModelScope.launch {
            repository.prefsStore.setScriptStyle(style)
            repository.cloudSync.upsertUserProfile(preferences.value.copy(scriptStyle = style))
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { repository.prefsStore.setDarkMode(enabled) }
    }

    fun setArabicFontSize(sp: Float) {
        viewModelScope.launch { repository.prefsStore.setArabicFontSize(sp) }
    }

    fun setDailyGoal(goal: Int) {
        viewModelScope.launch {
            repository.prefsStore.setDailyGoal(goal)
            repository.cloudSync.upsertUserProfile(preferences.value.copy(dailyGoalAyahs = goal))
        }
    }

    fun setReciter(riwayah: Riwayah, reciterId: String) {
        viewModelScope.launch { repository.prefsStore.setReciter(riwayah, reciterId) }
    }

    fun setVisibility(showArabic: Boolean, showTranslation: Boolean) {
        viewModelScope.launch { repository.prefsStore.setVisibility(showArabic, showTranslation) }
    }

    fun playVerse(verse: VerseEntity) {
        val prefs = preferences.value
        val reciterId = if (prefs.riwayah == Riwayah.HAFS) prefs.preferredHafsReciterId else prefs.preferredWarshReciterId
        val reciter = QuranCatalog.reciterById(reciterId, prefs.riwayah)
        audioManager.playVerse(
            surah = verse.surahNumber,
            ayah = verse.ayahNumber,
            reciter = reciter,
            language = prefs.language
        )
    }

    fun cycleRepeatMode() {
        val current = audioState.value.repeatMode
        val next = when (current) {
            RepeatMode.ONCE -> RepeatMode.THREE
            RepeatMode.THREE -> RepeatMode.FIVE
            RepeatMode.FIVE -> RepeatMode.INFINITE
            RepeatMode.INFINITE -> RepeatMode.ONCE
        }
        audioManager.setRepeatMode(next)
    }

    fun openStudySheet(verse: VerseEntity) {
        _studyVerse.value = verse
        _aiStudyState.value = UiState.Idle
    }

    fun closeStudySheet() {
        _studyVerse.value = null
    }

    fun generateAiStudyForCurrentVerse() {
        val verse = _studyVerse.value ?: return
        val prefs = preferences.value
        val translation = when (prefs.language) {
            AppLanguage.ARABIC -> verse.tafsirMuyassarAr ?: verse.translationFr
            AppLanguage.FRENCH -> verse.translationFr
            AppLanguage.ENGLISH -> verse.translationEn
        }
        viewModelScope.launch {
            _aiStudyState.value = UiState.Loading
            val res = aiRepository.generatePedagogicalSheet(
                surahNumber = verse.surahNumber,
                ayahNumber = verse.ayahNumber,
                arabicVerse = verse.textHafsUthmani,
                translation = translation,
                tafsirHint = verse.tafsirMuyassarAr,
                language = prefs.language
            )
            _aiStudyState.value = res.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.localizedMessage ?: "AI analysis unavailable.") }
            )
        }
    }

    fun saveValidation(
        verse: VerseEntity,
        contentType: ValidationContentType,
        status: ValidationStatus,
        comment: String?,
        successMsg: String
    ) {
        viewModelScope.launch {
            repository.saveValidationLog(verse.surahNumber, verse.ayahNumber, contentType, status, comment)
            _statusMessage.value = successMsg
        }
    }

    fun toggleBookmark(verse: VerseEntity, note: String? = null, addedMsg: String, removedMsg: String) {
        val existing = allBookmarks.value.any { it.verseKey == verse.verseKey }
        viewModelScope.launch {
            repository.toggleBookmark(
                surah = verse.surahNumber,
                ayah = verse.ayahNumber,
                riwayah = preferences.value.riwayah,
                note = note,
                currentlyBookmarked = existing
            )
            _statusMessage.value = if (existing && note.isNullOrBlank()) removedMsg else addedMsg
        }
    }

    fun addVerseToHifz(verse: VerseEntity, confirmMsg: String) {
        viewModelScope.launch {
            repository.addVerseToMemorizationQueue(verse)
            _statusMessage.value = confirmMsg
        }
    }

    fun submitReviewRating(verse: VerseEntity, rating: ReviewRating) {
        viewModelScope.launch {
            repository.recordVerseReview(verse, rating)
        }
    }

    fun openPracticeDialog(verse: VerseEntity) {
        _practiceVerse.value = verse
        _comparisonResult.value = null
        _aiCoachState.value = UiState.Idle
    }

    fun closePracticeDialog() {
        recorder.stopRecording()
        recorder.stopPlayback()
        recorder.stopSpeechRecognition()
        _practiceVerse.value = null
    }

    fun analyzeTranscript(verse: VerseEntity, transcript: String) {
        val target = if (preferences.value.riwayah == Riwayah.WARSH && !verse.textWarsh.isNullOrBlank()) {
            verse.textWarsh
        } else {
            verse.textHafsUthmani
        }
        val result = MemorizationEngine.compareRecitationCautiously(target, transcript)
        _comparisonResult.value = result
    }

    fun requestAiCoachingTip() {
        val verse = _practiceVerse.value ?: return
        val missed = _comparisonResult.value?.missedWords.orEmpty()
        viewModelScope.launch {
            _aiCoachState.value = UiState.Loading
            val res = aiRepository.generateRecitationTip(
                surahNumber = verse.surahNumber,
                ayahNumber = verse.ayahNumber,
                targetArabic = verse.textHafsUthmani,
                missedWords = missed,
                language = preferences.value.language
            )
            _aiCoachState.value = res.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.localizedMessage ?: "AI coaching unavailable.") }
            )
        }
    }

    fun downloadSurahRange(range: IntRange) {
        if (_downloadProgress.value.isDownloading) return
        viewModelScope.launch {
            _downloadProgress.value = DownloadProgressState(
                isDownloading = true,
                doneCount = 0,
                totalCount = range.count(),
                currentSurah = range.first
            )
            val res = repository.downloadSurahRange(range) { done, total, current ->
                _downloadProgress.value = DownloadProgressState(
                    isDownloading = done < total,
                    doneCount = done,
                    totalCount = total,
                    currentSurah = current
                )
            }
            res.onFailure {
                _downloadProgress.value = DownloadProgressState()
                _statusMessage.value = it.localizedMessage ?: "Download failed."
            }
        }
    }

    fun syncCloudNow(successMsg: String) {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            val res = repository.syncWithCloud(preferences.value)
            _isSyncing.value = false
            _statusMessage.value = res.fold(
                onSuccess = { successMsg },
                onFailure = { it.localizedMessage ?: "Sync failed." }
            )
        }
    }

    suspend fun exportBackupJson(): String = repository.exportBackupJson()

    fun importBackupJson(json: String) {
        viewModelScope.launch {
            val res = repository.importBackupJson(json)
            _statusMessage.value = res.fold(
                onSuccess = { count -> "✓ $count records imported" },
                onFailure = { it.localizedMessage ?: "Invalid backup JSON" }
            )
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    override fun onCleared() {
        audioManager.release()
        recorder.release()
        super.onCleared()
    }
}
