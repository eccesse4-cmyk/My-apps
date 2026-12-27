package com.example.ui.screens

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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AiPedagogicalExplanation
import com.example.core.AppLanguage
import com.example.core.AyatiLocale
import com.example.core.QuranCatalog
import com.example.core.UiState
import com.example.core.UserPreferences
import com.example.core.ValidationContentType
import com.example.core.ValidationStatus
import com.example.data.local.ValidationEntity
import com.example.data.local.VerseEntity
import com.example.ui.components.ScriptedArabicText
import com.example.ui.theme.AiBadgeBg
import com.example.ui.theme.AiBadgeText
import com.example.ui.theme.TraditionalBadgeBg
import com.example.ui.theme.TraditionalBadgeText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerseStudySheet(
    verse: VerseEntity,
    prefs: UserPreferences,
    aiState: UiState<AiPedagogicalExplanation>,
    validations: List<ValidationEntity>,
    onDismiss: () -> Unit,
    onGenerateAi: () -> Unit,
    onSaveValidation: (ValidationContentType, ValidationStatus, String?) -> Unit
) {
    val strings = AyatiLocale.get(prefs.language)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var reviewerComment by remember(verse.verseKey) { mutableStateOf("") }
    val verseValidations = remember(validations, verse.verseKey) {
        validations.filter { it.surahNumber == verse.surahNumber && it.ayahNumber == verse.ayahNumber }
    }
    val surahMeta = QuranCatalog.surahByNumber(verse.surahNumber)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${surahMeta.localizedName(prefs.language)} · S${verse.surahNumber}:A${verse.ayahNumber}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Juz ${verse.juzNumber} · Hizb ${verse.hizbNumber} · Rub' ${verse.rubNumber} · p.${verse.pageNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = strings.close)
                }
            }

            ScriptedArabicText(
                text = verse.textHafsUthmani,
                scriptStyle = prefs.scriptStyle,
                fontSizeSp = (prefs.arabicFontSizeSp - 2f).coerceAtLeast(22f)
            )

            // ========== TRADITIONAL REFERENCED SECTION ==========
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = TraditionalBadgeBg,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Outlined.MenuBook,
                                contentDescription = null,
                                tint = TraditionalBadgeText,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = strings.traditionalSourceBadge,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = TraditionalBadgeText
                            )
                        }
                    }

                    Text(strings.translationTitle, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "FR — ${verse.translationFr}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "EN — ${verse.translationEn}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!verse.tafsirMuyassarAr.isNullOrBlank()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(strings.tafsirTitle, style = MaterialTheme.typography.titleMedium)
                        ScriptedArabicText(
                            text = verse.tafsirMuyassarAr,
                            scriptStyle = prefs.scriptStyle,
                            fontSizeSp = 19f,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(strings.sourcesTitle, style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = "• ${QuranCatalog.SOURCE_HAFS}\n• ${QuranCatalog.SOURCE_FR}\n• ${QuranCatalog.SOURCE_EN}\n• ${QuranCatalog.SOURCE_TAFSIR}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // ========== AI PEDAGOGICAL AID SECTION (DISTINCTLY SEPARATED) ==========
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.25f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = AiBadgeBg,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = AiBadgeText,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = strings.aiPedagogicalBadge,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = AiBadgeText
                            )
                        }
                    }

                    Text(
                        text = strings.aiDisclaimerShort,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    when (aiState) {
                        is UiState.Idle -> {
                            Button(
                                onClick = onGenerateAi,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AiBadgeText),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("generate_ai_study_button")
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(8.dp))
                                Text(strings.generateAiStudy)
                            }
                        }

                        is UiState.Loading -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.size(10.dp))
                                Text("…", style = MaterialTheme.typography.bodyMedium)
                            }
                        }

                        is UiState.Error -> {
                            Text(
                                text = aiState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                            OutlinedButton(onClick = onGenerateAi) {
                                Text(strings.retry)
                            }
                        }

                        is UiState.Success -> {
                            val data = aiState.data
                            Text(
                                text = data.summary,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            if (data.vocabulary.isNotEmpty()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Text(strings.vocabularyTitle, style = MaterialTheme.typography.titleMedium)
                                data.vocabulary.forEach { v ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${v.termArabic} (${v.transliteration})",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = v.meaning,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1.2f)
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(strings.contextTitle, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (data.contextIsEstablished) data.contextOfRevelation
                                else "${strings.contextNotEstablished}\n${data.contextOfRevelation}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (data.teachings.isNotEmpty()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Text(strings.teachingsTitle, style = MaterialTheme.typography.titleMedium)
                                data.teachings.forEach { t ->
                                    Text("• $t", style = MaterialTheme.typography.bodyMedium)
                                }
                            }

                            if (data.classicalReferences.isNotEmpty()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Text(strings.sourcesTitle, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = data.classicalReferences.joinToString(" · "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            OutlinedButton(onClick = onGenerateAi) {
                                Text(strings.regenerateAiStudy)
                            }
                        }
                    }
                }
            }

            // ========== HUMAN VALIDATION WORKFLOW ==========
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(strings.humanValidationTitle, style = MaterialTheme.typography.titleMedium)
                    val currentStatus = verseValidations.firstOrNull()?.reviewStatus ?: strings.validationPending
                    Text(
                        text = currentStatus,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    OutlinedTextField(
                        value = reviewerComment,
                        onValueChange = { reviewerComment = it },
                        placeholder = { Text(strings.addNotePlaceholder) },
                        singleLine = false,
                        maxLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onSaveValidation(
                                    ValidationContentType.TAFSIR,
                                    ValidationStatus.FLAGGED,
                                    reviewerComment
                                )
                                reviewerComment = ""
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("flag_validation_button")
                        ) {
                            Icon(Icons.Outlined.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(strings.flagForReview, maxLines = 1)
                        }
                        Button(
                            onClick = {
                                onSaveValidation(
                                    ValidationContentType.TAFSIR,
                                    ValidationStatus.VERIFIED,
                                    reviewerComment
                                )
                                reviewerComment = ""
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("verify_validation_button")
                        ) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(strings.markVerified, maxLines = 1)
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
