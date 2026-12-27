package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.audio.RecitationRecorder
import com.example.core.AyatiLocale
import com.example.core.RecitationComparisonResult
import com.example.core.UiState
import com.example.core.UserPreferences
import com.example.data.local.VerseEntity
import com.example.ui.components.ScriptedArabicText
import com.example.ui.theme.AiBadgeBg
import com.example.ui.theme.AiBadgeText
import com.example.ui.theme.WarningAmberBg
import com.example.ui.theme.WarningAmberText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecitationPracticeDialog(
    verse: VerseEntity,
    prefs: UserPreferences,
    recorder: RecitationRecorder,
    comparisonResult: RecitationComparisonResult?,
    aiCoachState: UiState<String>,
    onPlayReference: () -> Unit,
    onTranscriptReady: (String) -> Unit,
    onRequestAiTip: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = AyatiLocale.get(prefs.language)
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var isRecording by remember { mutableStateOf(false) }
    var isListeningSpeech by remember { mutableStateOf(false) }
    var hasRecordedFile by remember { mutableStateOf(recorder.hasRecording()) }
    var localError by remember { mutableStateOf<String?>(null) }
    val speechAvailable = remember { recorder.isSpeechRecognitionAvailable() }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (!granted) localError = strings.micPermissionRequired
    }

    DisposableEffect(Unit) {
        onDispose {
            recorder.stopRecording()
            recorder.stopPlayback()
            recorder.stopSpeechRecognition()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "${strings.practiceRecitation} · S${verse.surahNumber}:A${verse.ayahNumber}",
                style = MaterialTheme.typography.headlineMedium
            )

            // Mandatory Non-Certification Tajwid Disclaimer
            Surface(
                color = WarningAmberBg,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = WarningAmberText,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.tajwidDisclaimerTitle,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = WarningAmberText
                        )
                        Text(
                            text = strings.tajwidDisclaimerBody,
                            style = MaterialTheme.typography.labelSmall,
                            color = WarningAmberText
                        )
                    }
                }
            }

            ScriptedArabicText(
                text = verse.textHafsUthmani,
                scriptStyle = prefs.scriptStyle,
                fontSizeSp = (prefs.arabicFontSizeSp - 2f).coerceAtLeast(22f)
            )

            OutlinedButton(
                onClick = onPlayReference,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text("${strings.audioRecitation} (${prefs.riwayah.key})")
            }

            if (!hasMicPermission) {
                Button(
                    onClick = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("grant_mic_button")
                ) {
                    Icon(Icons.Outlined.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(strings.grantPermission)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            localError = null
                            if (isRecording) {
                                recorder.stopRecording()
                                isRecording = false
                                hasRecordedFile = recorder.hasRecording()
                            } else {
                                val res = recorder.startRecording("practice_${verse.verseKey}.m4a")
                                res.onSuccess { isRecording = true }
                                    .onFailure { localError = it.localizedMessage }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("record_toggle_button")
                    ) {
                        Icon(
                            if (isRecording) Icons.Outlined.Stop else Icons.Outlined.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(if (isRecording) strings.stopRecording else strings.startRecording, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = {
                            localError = null
                            recorder.playLastRecording(
                                onComplete = {},
                                onError = { localError = it }
                            )
                        },
                        enabled = hasRecordedFile && !isRecording,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(strings.playRecording, maxLines = 1)
                    }
                }

                if (speechAvailable) {
                    OutlinedButton(
                        onClick = {
                            localError = null
                            if (isListeningSpeech) {
                                recorder.stopSpeechRecognition()
                                isListeningSpeech = false
                            } else {
                                isListeningSpeech = true
                                recorder.startArabicSpeechRecognition(
                                    localeTag = "ar-SA",
                                    onResult = { transcript ->
                                        isListeningSpeech = false
                                        onTranscriptReady(transcript)
                                    },
                                    onError = { code ->
                                        isListeningSpeech = false
                                        localError = "($code) ${strings.speechUnavailable}"
                                    }
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("speech_compare_button")
                    ) {
                        Icon(Icons.Outlined.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(if (isListeningSpeech) strings.stopRecording else strings.voiceAnalyze)
                    }
                } else {
                    Text(
                        text = strings.speechUnavailable,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (localError != null) {
                Text(
                    text = localError!!,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (comparisonResult != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${strings.approximateMatch}: ${(comparisonResult.approximateWordRatio * 100).toInt()}% (${comparisonResult.matchedWordCount}/${comparisonResult.totalWordCount})",
                            style = MaterialTheme.typography.titleMedium
                        )
                        LinearProgressIndicator(
                            progress = { comparisonResult.approximateWordRatio.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        if (comparisonResult.missedWords.isNotEmpty()) {
                            Text(
                                text = "${strings.missedWordsLabel}: ${comparisonResult.missedWords.joinToString(" · ")}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = WarningAmberText
                            )
                        }
                    }
                }
            }

            // Optional AI Pedagogical Tip
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AiBadgeBg.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.aiPedagogicalBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = AiBadgeText
                    )
                    when (aiCoachState) {
                        is UiState.Idle -> {
                            OutlinedButton(
                                onClick = onRequestAiTip,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(strings.generateAiStudy)
                            }
                        }
                        is UiState.Loading -> {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        }
                        is UiState.Error -> {
                            Text(aiCoachState.message, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                        }
                        is UiState.Success -> {
                            Text(aiCoachState.data, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}
