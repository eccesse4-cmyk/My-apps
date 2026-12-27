package com.example.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import com.example.core.AppLanguage
import com.example.core.AudioPlaybackState
import com.example.core.QuranCatalog
import com.example.core.ReciterInfo
import com.example.core.RepeatMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

private const val TAG = "RecitationAudio"

/**
 * Streams authentic Hafs & Warsh ayah-by-ayah recitations from EveryAyah CDN
 * with configurable automatic repeat (1×, 3×, 5×, ∞) and sequential Surah progression.
 */
class RecitationAudioManager {

    private var mediaPlayer: MediaPlayer? = null
    private var maxAyahInSurah: Int = 7
    private var activeReciter: ReciterInfo = QuranCatalog.RECITERS.first()
    private var activeLanguage: AppLanguage = AppLanguage.FRENCH

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    fun setRepeatMode(mode: RepeatMode) {
        _state.update { it.copy(repeatMode = mode) }
    }

    fun playVerse(
        surah: Int,
        ayah: Int,
        reciter: ReciterInfo,
        language: AppLanguage,
        repeatMode: RepeatMode = _state.value.repeatMode,
        iteration: Int = 1
    ) {
        releasePlayer()
        activeReciter = reciter
        activeLanguage = language
        maxAyahInSurah = QuranCatalog.surahByNumber(surah).ayahCount

        val url = reciter.audioUrl(surah, ayah)
        _state.value = AudioPlaybackState(
            isPlaying = false,
            isBuffering = true,
            currentSurah = surah,
            currentAyah = ayah,
            reciterName = reciter.localizedName(language),
            riwayah = reciter.riwayah,
            repeatMode = repeatMode,
            currentRepeatIteration = iteration,
            errorMessage = null
        )

        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setOnPreparedListener { player ->
                    player.start()
                    _state.update { it.copy(isPlaying = true, isBuffering = false, errorMessage = null) }
                }
                setOnCompletionListener {
                    handleCompletion()
                }
                setOnErrorListener { _, what, extra ->
                    Log.e(TAG, "MediaPlayer error what=$what extra=$extra url=$url")
                    _state.update {
                        it.copy(
                            isPlaying = false,
                            isBuffering = false,
                            errorMessage = when (language) {
                                AppLanguage.ARABIC -> "تعذر تشغيل التلاوة الصوتية. تحقق من الاتصال بالإنترنت."
                                AppLanguage.ENGLISH -> "Unable to play audio recitation. Check your connection."
                                AppLanguage.FRENCH -> "Impossible de lire la récitation audio. Vérifiez la connexion."
                            }
                        )
                    }
                    true
                }
                setDataSource(url)
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start audio stream", e)
            _state.update {
                it.copy(isPlaying = false, isBuffering = false, errorMessage = e.localizedMessage)
            }
        }
    }

    private fun handleCompletion() {
        val current = _state.value
        val repeat = current.repeatMode
        when {
            repeat == RepeatMode.INFINITE -> {
                playVerse(
                    surah = current.currentSurah,
                    ayah = current.currentAyah,
                    reciter = activeReciter,
                    language = activeLanguage,
                    repeatMode = repeat,
                    iteration = current.currentRepeatIteration + 1
                )
            }
            current.currentRepeatIteration < repeat.count -> {
                playVerse(
                    surah = current.currentSurah,
                    ayah = current.currentAyah,
                    reciter = activeReciter,
                    language = activeLanguage,
                    repeatMode = repeat,
                    iteration = current.currentRepeatIteration + 1
                )
            }
            current.currentAyah < maxAyahInSurah -> {
                playVerse(
                    surah = current.currentSurah,
                    ayah = current.currentAyah + 1,
                    reciter = activeReciter,
                    language = activeLanguage,
                    repeatMode = repeat,
                    iteration = 1
                )
            }
            else -> {
                _state.update { it.copy(isPlaying = false, isBuffering = false, currentRepeatIteration = 1) }
            }
        }
    }

    fun togglePauseResume() {
        val mp = mediaPlayer ?: return
        try {
            if (mp.isPlaying) {
                mp.pause()
                _state.update { it.copy(isPlaying = false) }
            } else {
                mp.start()
                _state.update { it.copy(isPlaying = true) }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Pause/resume failed", e)
        }
    }

    fun stop() {
        releasePlayer()
        _state.value = AudioPlaybackState(repeatMode = _state.value.repeatMode)
    }

    private fun releasePlayer() {
        mediaPlayer?.let { mp ->
            try {
                if (mp.isPlaying) mp.stop()
            } catch (_: Exception) {
            }
            try {
                mp.reset()
                mp.release()
            } catch (_: Exception) {
            }
        }
        mediaPlayer = null
    }

    fun release() = releasePlayer()
}
