package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.AppLanguage
import com.example.core.AudioPlaybackState
import com.example.core.QuranCatalog
import com.example.core.ScriptStyle
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.ScheherazadeFontFamily

@Composable
fun LanguageToggleChips(
    selected: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppLanguage.entries.forEach { lang ->
            val isSelected = lang == selected
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(lang) },
                label = {
                    Text(
                        text = lang.nativeLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier.testTag("lang_chip_${lang.code}")
            )
        }
    }
}

/**
 * Geometric 8-pointed Islamic star (Rub el Hizb) badge drawn cleanly in Compose Canvas.
 */
@Composable
fun RubElHizbBadge(
    number: Int,
    modifier: Modifier = Modifier,
    strokeColor: Color = MaterialTheme.colorScheme.secondary,
    textColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Box(
        modifier = modifier.size(44.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(42.dp)) {
            val side = size.minDimension * 0.62f
            val left = (size.width - side) / 2f
            val top = (size.height - side) / 2f
            val square = Path().apply {
                addRect(
                    androidx.compose.ui.geometry.Rect(
                        offset = Offset(left, top),
                        size = androidx.compose.ui.geometry.Size(side, side)
                    )
                )
            }
            drawPath(path = square, color = strokeColor, style = Stroke(width = 2.6f))
            rotate(degrees = 45f) {
                drawPath(path = square, color = strokeColor, style = Stroke(width = 2.6f))
            }
        }
        Text(
            text = number.toString(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = textColor
        )
    }
}

/**
 * Always renders Quranic Arabic text right-to-left using the appropriate bundled script typeface:
 * - Uthmani: Amiri (classic Naskh/Uthmani feel)
 * - Maghribi: Scheherazade New (clean North-African-inspired legible vocalization)
 */
@Composable
fun ScriptedArabicText(
    text: String,
    scriptStyle: ScriptStyle,
    fontSizeSp: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onBackground,
    textAlign: TextAlign = TextAlign.Start
) {
    val family = if (scriptStyle == ScriptStyle.MAGHRIBI) ScheherazadeFontFamily else AmiriFontFamily
    val lineHeight = (fontSizeSp * 1.95f).sp
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Text(
            text = text,
            fontFamily = family,
            fontSize = fontSizeSp.sp,
            lineHeight = lineHeight,
            color = color,
            textAlign = textAlign,
            modifier = modifier.fillMaxWidth()
        )
    }
}

@Composable
fun MiniAudioBar(
    audioState: AudioPlaybackState,
    onTogglePause: () -> Unit,
    onCycleRepeat: () -> Unit,
    onStop: () -> Unit,
    onJumpToVerse: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val visible = audioState.currentSurah > 0
    AnimatedVisibility(visible = visible, modifier = modifier) {
        val surahName = QuranCatalog.surahByNumber(audioState.currentSurah).transliteration
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            tonalElevation = 4.dp,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onJumpToVerse(audioState.currentSurah, audioState.currentAyah) }
                    ) {
                        Text(
                            text = "$surahName · S${audioState.currentSurah}:A${audioState.currentAyah}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${audioState.reciterName} · ${audioState.riwayah.key} · ${audioState.repeatMode.label} (${audioState.currentRepeatIteration})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = onCycleRepeat,
                        modifier = Modifier.testTag("audio_repeat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Repeat,
                            contentDescription = "Repeat mode",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onTogglePause,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("audio_play_pause_button")
                    ) {
                        if (audioState.isBuffering) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        } else {
                            Icon(
                                imageVector = if (audioState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (audioState.isPlaying) "Pause" else "Play",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onStop,
                        modifier = Modifier.testTag("audio_stop_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Stop",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (audioState.errorMessage != null) {
                    SpacerLine()
                    Text(
                        text = audioState.errorMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun SpacerLine() {
    Box(modifier = Modifier.height(4.dp))
}
