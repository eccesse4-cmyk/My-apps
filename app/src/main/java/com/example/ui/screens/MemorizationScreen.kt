package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AyatiLocale
import com.example.core.QuranCatalog
import com.example.core.ReviewRating
import com.example.core.UserPreferences
import com.example.data.local.MemorizationEntity
import com.example.data.local.VerseEntity
import com.example.domain.MemorizationEngine
import com.example.ui.components.ScriptedArabicText
import com.example.ui.theme.WarningAmberBg
import com.example.ui.theme.WarningAmberText

@Composable
fun MemorizationScreen(
    prefs: UserPreferences,
    progressList: List<MemorizationEntity>,
    loadVerse: suspend (Int, Int) -> VerseEntity?,
    onPlayVerse: (VerseEntity) -> Unit,
    onOpenPractice: (VerseEntity) -> Unit,
    onSubmitRating: (VerseEntity, ReviewRating) -> Unit,
    onOpenMushaf: () -> Unit
) {
    val strings = AyatiLocale.get(prefs.language)
    val nowMs = System.currentTimeMillis()
    val dueRecords = remember(progressList, nowMs / 60_000L) {
        progressList.filter { MemorizationEngine.isDueForReview(it, nowMs) }
    }
    val forgettingRisks = remember(progressList, nowMs / 60_000L) {
        progressList.count { MemorizationEngine.isForgettingRisk(it, nowMs) }
    }
    val adaptiveGoal = MemorizationEngine.recommendedDailyGoal(
        baseGoal = prefs.dailyGoalAyahs,
        dueCount = dueRecords.size,
        streakDays = prefs.streakDays
    )

    val activeRecord = dueRecords.firstOrNull()
    var activeVerse by remember(activeRecord?.verseKey) { mutableStateOf<VerseEntity?>(null) }
    var isRevealed by remember(activeRecord?.verseKey) { mutableStateOf(false) }

    LaunchedEffect(activeRecord?.verseKey) {
        activeVerse = if (activeRecord != null) {
            loadVerse(activeRecord.surahNumber, activeRecord.ayahNumber)
        } else null
    }

    var breakdownTab by remember { mutableIntStateOf(0) } // 0=Surah, 1=Juz, 2=Hizb
    val divisions = remember(progressList, breakdownTab) {
        when (breakdownTab) {
            1 -> MemorizationEngine.aggregateByJuz(progressList)
            2 -> MemorizationEngine.aggregateByHizb(progressList)
            else -> MemorizationEngine.aggregateBySurah(progressList)
        }
    }

    val previewMedallion = if (LocalInspectionMode.current) painterResource(R.drawable.img_mushaf_medallion) else null

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header with subtle medallion crest
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AsyncImage(
                        model = R.drawable.img_mushaf_medallion,
                        contentDescription = null,
                        placeholder = previewMedallion,
                        error = previewMedallion,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(28.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.memorizationTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${strings.dailyGoal}: $adaptiveGoal · ${strings.dueReviews}: ${dueRecords.size}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.adaptiveGoalNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (forgettingRisks > 0) {
                item {
                    Surface(
                        color = WarningAmberBg,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = WarningAmberText,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "$forgettingRisks ${strings.lapsesLabel} · ${strings.dueReviews}",
                                style = MaterialTheme.typography.labelLarge,
                                color = WarningAmberText
                            )
                        }
                    }
                }
            }

            // Active Recall SM-2 Card
            item {
                if (activeRecord != null && activeVerse != null) {
                    val verse = activeVerse!!
                    val meta = QuranCatalog.surahByNumber(verse.surahNumber)
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.recallExerciseTitle,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = "${meta.localizedName(prefs.language)} · S${verse.surahNumber}:A${verse.ayahNumber}",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Row {
                                    IconButton(onClick = { onPlayVerse(verse) }) {
                                        Icon(Icons.Outlined.PlayArrow, contentDescription = strings.audioRecitation)
                                    }
                                    IconButton(onClick = { onOpenPractice(verse) }) {
                                        Icon(Icons.Outlined.Mic, contentDescription = strings.practiceRecitation)
                                    }
                                }
                            }

                            val displayedArabic = if (isRevealed) {
                                verse.textHafsUthmani
                            } else {
                                MemorizationEngine.maskVerseForRecall(verse.textHafsUthmani)
                            }
                            ScriptedArabicText(
                                text = displayedArabic,
                                scriptStyle = prefs.scriptStyle,
                                fontSizeSp = (prefs.arabicFontSizeSp - 1f).coerceAtLeast(22f)
                            )

                            AnimatedVisibility(visible = isRevealed) {
                                Text(
                                    text = if (prefs.language.code == "en") verse.translationEn else verse.translationFr,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (!isRevealed) {
                                Button(
                                    onClick = { isRevealed = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("reveal_verse_button")
                                ) {
                                    Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(8.dp))
                                    Text(strings.revealVerse)
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    RatingButton(strings.rateAgain, MaterialTheme.colorScheme.error, Modifier.weight(1f)) {
                                        onSubmitRating(verse, ReviewRating.AGAIN)
                                    }
                                    RatingButton(strings.rateHard, MaterialTheme.colorScheme.secondary, Modifier.weight(1f)) {
                                        onSubmitRating(verse, ReviewRating.HARD)
                                    }
                                    RatingButton(strings.rateGood, MaterialTheme.colorScheme.primary, Modifier.weight(1f)) {
                                        onSubmitRating(verse, ReviewRating.GOOD)
                                    }
                                    RatingButton(strings.rateMastered, MaterialTheme.colorScheme.primary, Modifier.weight(1f)) {
                                        onSubmitRating(verse, ReviewRating.MASTERED)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Psychology,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = strings.noReviewsDue,
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = strings.noReviewsTip,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            OutlinedButton(onClick = onOpenMushaf) {
                                Text(strings.navMushaf)
                            }
                        }
                    }
                }
            }

            // Progress Breakdown Tabs (Surah / Juz / Hizb)
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = breakdownTab == 0,
                        onClick = { breakdownTab = 0 },
                        label = { Text(strings.progressBySurah, maxLines = 1) }
                    )
                    FilterChip(
                        selected = breakdownTab == 1,
                        onClick = { breakdownTab = 1 },
                        label = { Text(strings.progressByJuz, maxLines = 1) }
                    )
                    FilterChip(
                        selected = breakdownTab == 2,
                        onClick = { breakdownTab = 2 },
                        label = { Text(strings.progressByHizb, maxLines = 1) }
                    )
                }
            }

            items(divisions, key = { "${breakdownTab}_${it.index}" }) { div ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = div.label,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                text = "${div.averageMastery}% · ${div.masteredCount}/${div.reviewedCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (div.averageMastery / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun RatingButton(
    label: String,
    containerColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = containerColor),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
        modifier = modifier
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}
