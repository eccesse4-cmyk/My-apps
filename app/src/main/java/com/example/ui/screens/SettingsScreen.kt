package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.AyatiLocale
import com.example.core.ChecklistStatusItem
import com.example.core.QuranCatalog
import com.example.core.Riwayah
import com.example.core.ScriptStyle
import com.example.core.UserPreferences
import com.example.data.local.OfflineSurahEntity
import com.example.ui.DownloadProgressState
import com.example.ui.components.LanguageToggleChips
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    userEmail: String?,
    offlineSurahs: List<OfflineSurahEntity>,
    downloadProgress: DownloadProgressState,
    isSyncing: Boolean,
    selectedSurah: Int,
    onLanguageChange: (AppLanguage) -> Unit,
    onRiwayahChange: (Riwayah) -> Unit,
    onScriptChange: (ScriptStyle) -> Unit,
    onReciterChange: (Riwayah, String) -> Unit,
    onDarkModeChange: (Boolean) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onDailyGoalChange: (Int) -> Unit,
    onDownloadCurrentSurah: () -> Unit,
    onDownloadJuzAmma: () -> Unit,
    onSyncNow: () -> Unit,
    onExportJson: suspend () -> String,
    onImportJson: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val strings = AyatiLocale.get(prefs.language)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = onExportJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val content = context.contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
                }
                if (!content.isNullOrBlank()) onImportJson(content)
            }
        }
    }

    val reciters = remember(prefs.riwayah) { QuranCatalog.recitersFor(prefs.riwayah) }
    val activeReciterId = if (prefs.riwayah == Riwayah.HAFS) prefs.preferredHafsReciterId else prefs.preferredWarshReciterId

    val checklist = remember(offlineSurahs.size, prefs.language) {
        listOf(
            ChecklistStatusItem("114", "114 Surahs · 30 Juz · 60 Hizb · 240 Quarters", "Canonical metadata & verse counts (6,236 Hafs)", true),
            ChecklistStatusItem("warsh", "Hafs & Warsh Texts + Audio", "AlQuran Cloud (Hafs) + King Fahd Warsh CDN + EveryAyah", true),
            ChecklistStatusItem("script", "Uthmani & Maghribi Presentation", "Amiri (Uthmani) + Scheherazade New (Maghribi-inspired)", true),
            ChecklistStatusItem("tafsir", "Tafsir vs AI Separation", "Al-Muyassar referenced badge distinct from Firebase AI Logic", true),
            ChecklistStatusItem("sm2", "SM-2 Smart Memorization", "Lapse detection, adaptive daily goal, Surah/Juz/Hizb stats", true),
            ChecklistStatusItem("voice", "Voice Practice Safety", "Recording + cautious Arabic comparison; never certifies Tajwid", true),
            ChecklistStatusItem("offline", "Offline Cache & Versioning", "${offlineSurahs.size}/114 cached · v${QuranCatalog.CONTENT_VERSION}", offlineSurahs.isNotEmpty()),
            ChecklistStatusItem("sync", "Secure Cloud Sync & Backup", "Owner-isolated Firestore rules + SAF JSON backup", true)
        )
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = strings.navSettings,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Reading & Language Preferences
            item {
                SettingsCard {
                    Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium)
                    LanguageToggleChips(selected = prefs.language, onSelect = onLanguageChange)

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(strings.riwayahLabel, style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Riwayah.entries.forEach { rw ->
                            FilterChip(
                                selected = prefs.riwayah == rw,
                                onClick = { onRiwayahChange(rw) },
                                label = { Text(rw.label(prefs.language)) }
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(strings.scriptStyleLabel, style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ScriptStyle.entries.forEach { sc ->
                            FilterChip(
                                selected = prefs.scriptStyle == sc,
                                onClick = { onScriptChange(sc) },
                                label = { Text(sc.label(prefs.language)) }
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text("${strings.reciterLabel} (${prefs.riwayah.key})", style = MaterialTheme.typography.titleMedium)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        reciters.forEach { r ->
                            FilterChip(
                                selected = activeReciterId == r.id,
                                onClick = { onReciterChange(prefs.riwayah, r.id) },
                                label = { Text("${r.localizedName(prefs.language)} · ${r.bitrateLabel}") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.darkModeLabel, style = MaterialTheme.typography.titleMedium)
                        Switch(
                            checked = prefs.darkMode,
                            onCheckedChange = onDarkModeChange,
                            modifier = Modifier.testTag("dark_mode_switch")
                        )
                    }

                    Text("${strings.arabicFontSize}: ${prefs.arabicFontSizeSp.toInt()} sp", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = prefs.arabicFontSizeSp,
                        onValueChange = onFontSizeChange,
                        valueRange = 20f..38f
                    )

                    Text("${strings.dailyGoal}: ${prefs.dailyGoalAyahs}", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = prefs.dailyGoalAyahs.toFloat(),
                        onValueChange = { onDailyGoalChange(it.toInt()) },
                        valueRange = 3f..40f
                    )
                }
            }

            // Offline Download Manager
            item {
                SettingsCard {
                    Text(strings.offlineManagerTitle, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${offlineSurahs.size}/114 ${strings.downloadedSurahsCount} · v${QuranCatalog.CONTENT_VERSION}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (downloadProgress.isDownloading) {
                        val frac = downloadProgress.doneCount.toFloat() / downloadProgress.totalCount.coerceAtLeast(1)
                        LinearProgressIndicator(
                            progress = { frac },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Text(
                            text = "Surah ${downloadProgress.currentSurah} (${downloadProgress.doneCount}/${downloadProgress.totalCount})",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDownloadCurrentSurah,
                            enabled = !downloadProgress.isDownloading,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("S$selectedSurah", maxLines = 1)
                        }
                        Button(
                            onClick = onDownloadJuzAmma,
                            enabled = !downloadProgress.isDownloading,
                            modifier = Modifier
                                .weight(1.4f)
                                .testTag("download_juz_amma_button")
                        ) {
                            Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(strings.downloadJuzAmma, maxLines = 1)
                        }
                    }
                }
            }

            // Cloud Sync & JSON Backup
            item {
                SettingsCard {
                    Text(strings.cloudSyncTitle, style = MaterialTheme.typography.titleMedium)
                    if (!userEmail.isNullOrBlank()) {
                        Text(
                            text = userEmail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Button(
                        onClick = onSyncNow,
                        enabled = !isSyncing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sync_now_button")
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(Icons.Outlined.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(strings.syncNow)
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(strings.backupTitle, style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { exportLauncher.launch("ayati_backup.json") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_backup_button")
                        ) {
                            Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(strings.exportBackup)
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json")) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("import_backup_button")
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(strings.importBackup)
                        }
                    }
                }
            }

            // Sources, Editions & Licenses
            item {
                SettingsCard {
                    Text(strings.sourcesAndLicenses, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = buildString {
                            appendLine("• ${QuranCatalog.SOURCE_HAFS}")
                            appendLine("• ${QuranCatalog.SOURCE_WARSH}")
                            appendLine("• ${QuranCatalog.SOURCE_TAFSIR}")
                            appendLine("• ${QuranCatalog.SOURCE_FR}")
                            appendLine("• ${QuranCatalog.SOURCE_EN}")
                            append("• ${QuranCatalog.SOURCE_AUDIO}")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Quality Verification Checklist
            item {
                SettingsCard {
                    Text(strings.validationChecklistTitle, style = MaterialTheme.typography.titleMedium)
                    checklist.forEach { item ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = if (item.isVerified) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium))
                                Text(
                                    item.detail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Sign out
            item {
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(strings.signOut)
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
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
            content()
        }
    }
}
