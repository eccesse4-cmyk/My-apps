package com.example.audio

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import java.io.File

private const val TAG = "RecitationRecorder"

/**
 * Handles private user recitation recording/playback and optional on-device Arabic
 * SpeechRecognizer transcription. Never claims to certify Tajwid.
 */
class RecitationRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var playbackPlayer: MediaPlayer? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var lastRecordedFile: File? = null

    fun hasRecording(): Boolean = lastRecordedFile?.exists() == true && (lastRecordedFile?.length() ?: 0L) > 0L

    fun isSpeechRecognitionAvailable(): Boolean = try {
        SpeechRecognizer.isRecognitionAvailable(context)
    } catch (_: Exception) {
        false
    }

    fun startRecording(fileName: String = "ayati_practice.m4a"): Result<File> {
        stopRecording()
        stopPlayback()
        return try {
            val dir = File(context.cacheDir, "recitations").apply { mkdirs() }
            val outFile = File(dir, fileName)
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96_000)
                setAudioSamplingRate(44_100)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            recorder = mr
            lastRecordedFile = outFile
            Result.success(outFile)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start recording", e)
            stopRecording()
            Result.failure(e)
        }
    }

    fun stopRecording() {
        recorder?.let { mr ->
            try {
                mr.stop()
            } catch (_: Exception) {
            }
            try {
                mr.release()
            } catch (_: Exception) {
            }
        }
        recorder = null
    }

    fun playLastRecording(onComplete: () -> Unit, onError: (String) -> Unit) {
        val file = lastRecordedFile
        if (file == null || !file.exists()) {
            onError("No recording found.")
            return
        }
        stopPlayback()
        try {
            playbackPlayer = MediaPlayer().apply {
                setOnCompletionListener { onComplete() }
                setOnErrorListener { _, _, _ ->
                    onError("Unable to play recording.")
                    true
                }
                setDataSource(file.absolutePath)
                prepare()
                start()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to play recording", e)
            onError(e.localizedMessage ?: "Playback failed.")
        }
    }

    fun stopPlayback() {
        playbackPlayer?.let { mp ->
            try {
                if (mp.isPlaying) mp.stop()
            } catch (_: Exception) {
            }
            try {
                mp.release()
            } catch (_: Exception) {
            }
        }
        playbackPlayer = null
    }

    fun startArabicSpeechRecognition(
        localeTag: String = "ar-SA",
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        stopSpeechRecognition()
        if (!isSpeechRecognitionAvailable()) {
            onError("Speech recognition unavailable")
            return
        }
        try {
            val sr = SpeechRecognizer.createSpeechRecognizer(context)
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = Unit
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit
                override fun onPartialResults(partialResults: Bundle?) = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
                override fun onError(error: Int) {
                    onError("Code $error")
                }
                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val best = matches?.firstOrNull().orEmpty()
                    if (best.isBlank()) onError("No speech detected") else onResult(best)
                }
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            speechRecognizer = sr
            sr.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Speech recognition failed to start", e)
            onError(e.localizedMessage ?: "Speech recognition error")
        }
    }

    fun stopSpeechRecognition() {
        speechRecognizer?.let { sr ->
            try {
                sr.stopListening()
                sr.destroy()
            } catch (_: Exception) {
            }
        }
        speechRecognizer = null
    }

    fun release() {
        stopRecording()
        stopPlayback()
        stopSpeechRecognition()
    }
}
