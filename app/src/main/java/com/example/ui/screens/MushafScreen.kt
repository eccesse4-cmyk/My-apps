package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.AppLanguage
import com.example.core.AyatiLocale
import com.example.core.QuranCatalog
import com.example.core.Riwayah
import com.example.core.ScriptStyle
import com.example.core.UiState
import com.example.core.UserPreferences
import com.example.data.local.BookmarkEntity
import com.example.data.local.MemorizationEntity
import com.example.data.local.OfflineSurahEntity
import com.example.data.local.VerseEntity
import com.example.ui.components.RubElHizbBadge
import com.example.ui.components.ScriptedArabicText
import com.example.ui.theme.AmiriFontFamily

@Composable
fun MushafScreen(
    prefs: UserPreferences,
    selectedSurah: Int,
    verses: List<VerseEntity>,
    loadState: UiState<Unit>,
    offlineSurahs: List<OfflineSurahEntity>,
    bookmarks: List<BookmarkEntity>,
    progressList: List<MemorizationEntity>,
    isReaderOpen: Boolean,
    onSetReaderOpen: (Boolean) -> Unit,
    onSelectSurah: (Int, Int) -> Unit,
    onRetryLoad: () -> Unit,
    onSetRiwayah: (Riwayah) -> Unit,
    onSetScriptStyle: (ScriptStyle) -> Unit,
    onSetFontSize: (Float) -> Unit,
    onToggleTranslation: (Boolean) -> Unit,
    onPlayVerse: (VerseEntity) -> Unit,
    onOpenStudy: (VerseEntity) -> Unit,
    onOpenPractice: (VerseEntity) -> Unit,
    onToggleBookmark: (VerseEntity) -> Unit,
    onAddToHifz: (VerseEntity) -> Unit
) {
    val strings = AyatiLocale.get(prefs.language)

    if (isReaderOpen) {
        BackHandler { onSetReaderOpen(false) }
        SurahReaderView(
            prefs = prefs,
            surahNumber = selectedSurah,
            verses = verses,
            loadState = loadState,
            bookmarks = bookmarks,
            progressMap = remember(progressList) { progressList.associateBy { it.verseKey } },
            onBack = { onSetReaderOpen(false) },
            onRetryLoad = onRetryLoad,
            onSetRiwayah = onSetRiwayah,
            onSetScriptStyle = onSetScriptStyle,
            onSetFontSize = onSetFontSize,
            onToggleTranslation = onToggleTranslation,
            onPlayVerse = onPlayVerse,
            onOpenStudy = onOpenStudy,
            onOpenPractice = onOpenPractice,
            onToggleBookmark = onToggleBookmark,
            onAddToHifz = onAddToHifz
        )
    } else {
        MushafIndexView(
            prefs = prefs,
            offlineSet = remember(offlineSurahs) { offlineSurahs.map { it.surahNumber }.toSet() },
            onOpenSurah = { surah, ayah ->
                onSelectSurah(surah, ayah)
                onSetReaderOpen(true)
            }
        )
    }
}

@Composable
private fun MushafIndexView(
    prefs: UserPreferences,
    offlineSet: Set<Int>,
    onOpenSurah: (surah: Int, ayah: Int) -> Unit
) {
    val strings = AyatiLocale.get(prefs.language)
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredSurahs = remember(searchQuery, prefs.language) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) QuranCatalog.ALL_SURAHS
        else QuranCatalog.ALL_SURAHS.filter {
            it.number.toString() == q ||
                it.transliteration.lowercase().contains(q) ||
                it.nameFr.lowercase().contains(q) ||
                it.nameEn.lowercase().contains(q) ||
                it.nameAr.contains(q)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 12.dp,
                containerColor = MaterialTheme.colorScheme.background
            ) {
                listOf(strings.tabSurahs, strings.tabJuz, strings.tabHizb, strings.tabRub).forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(title, maxLines = 1) },
                        modifier = Modifier.testTag("mushaf_tab_$idx")
                    )
                }
            }

            if (selectedTab == 0) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchPlaceholder) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("surah_search_input")
                )
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                when (selectedTab) {
                    0 -> {
                        items(filteredSurahs, key = { it.number }) { surah ->
                            val isOffline = surah.number in offlineSet || surah.number in setOf(1, 112, 113, 114)
                            val trueHizb = QuranCatalog.exactStartHizb(surah.number)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenSurah(surah.number, 1) }
                                    .testTag("surah_row_${surah.number}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    RubElHizbBadge(number = surah.number)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${surah.transliteration} · ${surah.localizedName(prefs.language)}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${if (surah.isMakki) strings.makki else strings.madani} · ${surah.ayahCount} ${strings.versesCount} · J${surah.startJuz} · H$trueHizb · p.${surah.startPage}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = surah.nameAr,
                                            fontFamily = AmiriFontFamily,
                                            fontSize = 22.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (isOffline) {
                                            Icon(
                                                Icons.Filled.CloudDone,
                                                contentDescription = strings.offlineReady,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        items(QuranCatalog.ALL_JUZ, key = { it.number }) { juz ->
                            val startMeta = QuranCatalog.surahByNumber(juz.startSurah)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenSurah(juz.startSurah, juz.startAyah) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    RubElHizbBadge(number = juz.number)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Juz ${juz.number} · ${startMeta.transliteration} (${juz.startSurah}:${juz.startAyah})",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "Hizb ${(juz.number - 1) * 2 + 1} – ${juz.number * 2}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = juz.labelAr,
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 20.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    2 -> {
                        items(QuranCatalog.ALL_HIZB, key = { it.number }) { hizb ->
                            val startMeta = QuranCatalog.surahByNumber(hizb.startSurah)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenSurah(hizb.startSurah, hizb.startAyah) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    RubElHizbBadge(number = hizb.number)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Hizb ${hizb.number} · ${startMeta.transliteration} (${hizb.startSurah}:${hizb.startAyah})",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "Juz ${hizb.juzNumber} · Rub' ${hizb.firstRubNumber}–${hizb.firstRubNumber + 3}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "الحزب ${hizb.number}",
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 20.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    3 -> {
                        items(QuranCatalog.ALL_RUB, key = { it.number }) { rub ->
                            val startMeta = QuranCatalog.surahByNumber(rub.startSurah)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenSurah(rub.startSurah, rub.startAyah) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    RubElHizbBadge(number = rub.number)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Rub' ${rub.number}/240 · Hizb ${rub.hizbNumber} (¼ #${rub.quarterInHizb})",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "Juz ${rub.juzNumber} · ${startMeta.transliteration} (${rub.startSurah}:${rub.startAyah})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SurahReaderView(
    prefs: UserPreferences,
    surahNumber: Int,
    verses: List<VerseEntity>,
    loadState: UiState<Unit>,
    bookmarks: List<BookmarkEntity>,
    progressMap: Map<String, MemorizationEntity>,
    onBack: () -> Unit,
    onRetryLoad: () -> Unit,
    onSetRiwayah: (Riwayah) -> Unit,
    onSetScriptStyle: (ScriptStyle) -> Unit,
    onSetFontSize: (Float) -> Unit,
    onToggleTranslation: (Boolean) -> Unit,
    onPlayVerse: (VerseEntity) -> Unit,
    onOpenStudy: (VerseEntity) -> Unit,
    onOpenPractice: (VerseEntity) -> Unit,
    onToggleBookmark: (VerseEntity) -> Unit,
    onAddToHifz: (VerseEntity) -> Unit
) {
    val strings = AyatiLocale.get(prefs.language)
    val meta = QuranCatalog.surahByNumber(surahNumber)
    val bookmarkedKeys = remember(bookmarks) { bookmarks.map { it.verseKey }.toSet() }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            // Reader header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("reader_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.back
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${meta.number}. ${meta.transliteration} — ${meta.nameAr}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${if (meta.isMakki) strings.makki else strings.madani} · ${meta.ayahCount} ${strings.versesCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { onSetFontSize(prefs.arabicFontSizeSp - 2f) },
                    modifier = Modifier.testTag("font_decrease_button")
                ) {
                    Icon(Icons.Outlined.Remove, contentDescription = "Smaller text", modifier = Modifier.size(20.dp))
                }
                IconButton(
                    onClick = { onSetFontSize(prefs.arabicFontSizeSp + 2f) },
                    modifier = Modifier.testTag("font_increase_button")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Larger text", modifier = Modifier.size(20.dp))
                }
            }

            // Riwayah / Script / Translation quick toggle strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Riwayah.entries.forEach { rw ->
                    FilterChip(
                        selected = prefs.riwayah == rw,
                        onClick = { onSetRiwayah(rw) },
                        label = { Text(rw.label(prefs.language)) },
                        modifier = Modifier.testTag("riwayah_chip_${rw.key}")
                    )
                }
                ScriptStyle.entries.forEach { sc ->
                    FilterChip(
                        selected = prefs.scriptStyle == sc,
                        onClick = { onSetScriptStyle(sc) },
                        label = { Text(sc.label(prefs.language)) },
                        modifier = Modifier.testTag("script_chip_${sc.key}")
                    )
                }
                FilterChip(
                    selected = prefs.showTranslation,
                    onClick = { onToggleTranslation(!prefs.showTranslation) },
                    label = { Text(strings.translationTitle) }
                )
            }

            // Transparent source / Maghribi / Warsh notice
            if (prefs.riwayah == Riwayah.WARSH || prefs.scriptStyle == ScriptStyle.MAGHRIBI) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = buildString {
                            if (prefs.riwayah == Riwayah.WARSH) append(strings.warshNote)
                            if (prefs.riwayah == Riwayah.WARSH && prefs.scriptStyle == ScriptStyle.MAGHRIBI) append(" ")
                            if (prefs.scriptStyle == ScriptStyle.MAGHRIBI) append(strings.maghribiNote)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (loadState is UiState.Loading && verses.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(strings.loadingSurah, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else if (loadState is UiState.Error && verses.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = loadState.message,
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.error
                        )
                        Button(onClick = onRetryLoad) {
                            Text(strings.retry)
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Bismillah banner (except Surah 1 where it's verse 1 and Surah 9)
                    if (surahNumber != 1 && surahNumber != 9) {
                        item {
                            Text(
                                text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                                fontFamily = AmiriFontFamily,
                                fontSize = 26.sp,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                            )
                        }
                    }

                    items(verses, key = { it.verseKey }) { verse ->
                        val isBookmarked = verse.verseKey in bookmarkedKeys
                        val memRecord = progressMap[verse.verseKey]
                        val displayArabic = if (prefs.riwayah == Riwayah.WARSH && !verse.textWarsh.isNullOrBlank()) {
                            verse.textWarsh
                        } else {
                            verse.textHafsUthmani
                        }
                        val warshUnavailable = prefs.riwayah == Riwayah.WARSH && verse.textWarsh.isNullOrBlank()
                        val translationText = when (prefs.language) {
                            AppLanguage.ENGLISH -> verse.translationEn
                            else -> verse.translationFr
                        }

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Canonical reference strip
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "S${verse.surahNumber}:A${verse.ayahNumber} · J${verse.juzNumber} · H${verse.hizbNumber} · R${verse.rubNumber}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    if (memRecord != null) {
                                        Text(
                                            text = "${strings.masteryLabel}: ${memRecord.masteryScore}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }

                                if (warshUnavailable) {
                                    Text(
                                        text = "Warsh CDN sync pending — showing canonical Hafs Uthmani text",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }

                                if (prefs.showArabic) {
                                    ScriptedArabicText(
                                        text = displayArabic,
                                        scriptStyle = prefs.scriptStyle,
                                        fontSizeSp = prefs.arabicFontSizeSp
                                    )
                                }

                                if (prefs.showTranslation && translationText.isNotBlank()) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Text(
                                        text = translationText,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                // Verse Action Bar (48.dp touch targets guaranteed)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row {
                                        IconButton(
                                            onClick = { onPlayVerse(verse) },
                                            modifier = Modifier.testTag("play_verse_${verse.verseKey}")
                                        ) {
                                            Icon(
                                                Icons.Filled.PlayArrow,
                                                contentDescription = strings.audioRecitation,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onOpenPractice(verse) },
                                            modifier = Modifier.testTag("practice_verse_${verse.verseKey}")
                                        ) {
                                            Icon(
                                                Icons.Outlined.Mic,
                                                contentDescription = strings.practiceRecitation,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onToggleBookmark(verse) },
                                            modifier = Modifier.testTag("bookmark_verse_${verse.verseKey}")
                                        ) {
                                            Icon(
                                                if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                                contentDescription = strings.bookmarkSaved,
                                                tint = if (isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onAddToHifz(verse) },
                                            modifier = Modifier.testTag("hifz_add_${verse.verseKey}")
                                        ) {
                                            Icon(
                                                Icons.Outlined.Psychology,
                                                contentDescription = strings.addToHifz,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    TextButton(
                                        onClick = { onOpenStudy(verse) },
                                        modifier = Modifier.testTag("study_verse_${verse.verseKey}")
                                    ) {
                                        Icon(
                                            Icons.Outlined.AutoStories,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.size(6.dp))
                                        Text(strings.openStudySheet)
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}
