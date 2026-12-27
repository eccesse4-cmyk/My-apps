package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.AppLanguage
import com.example.core.AyatiLocale
import com.example.core.configureAppCheck
import com.example.data.local.PreferencesStore
import com.example.ui.AyatiViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.components.MiniAudioBar
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MemorizationScreen
import com.example.ui.screens.MushafScreen
import com.example.ui.screens.RecitationPracticeDialog
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VerseStudySheet
import com.example.ui.theme.AyatiTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        // STEP 2: Enable Edge-to-Edge layout
        enableEdgeToEdge()

        setContent {
            AyatiRoot()
        }
    }
}

@Composable
private fun AyatiRoot() {
    val context = LocalContext.current
    val prefsStore = remember(context) { PreferencesStore(context) }
    val globalPrefs by prefsStore.preferences.collectAsStateWithLifecycle(
        initialValue = com.example.core.UserPreferences()
    )
    val scope = rememberCoroutineScope()

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val layoutDirection = if (globalPrefs.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        AyatiTheme(darkTheme = globalPrefs.darkMode) {
            if (currentUser == null) {
                AuthScreen(
                    language = globalPrefs.language,
                    onLanguageChange = { lang -> scope.launch { prefsStore.setLanguage(lang) } },
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                )
            } else {
                val uid = currentUser!!.uid
                key(uid) {
                    AyatiAppShell(
                        userId = uid,
                        userEmail = currentUser?.email,
                        onSignedOut = { currentUser = null }
                    )
                }
            }
        }
    }
}

@Composable
private fun AyatiAppShell(
    userId: String,
    userEmail: String?,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val viewModel: AyatiViewModel = viewModel(
        key = userId,
        factory = viewModelFactory {
            initializer {
                AyatiViewModel(userId = userId, appContext = appContext)
            }
        }
    )

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val progressList by viewModel.allProgress.collectAsStateWithLifecycle()
    val bookmarks by viewModel.allBookmarks.collectAsStateWithLifecycle()
    val validations by viewModel.allValidations.collectAsStateWithLifecycle()
    val offlineSurahs by viewModel.offlineSurahs.collectAsStateWithLifecycle()
    val selectedSurah by viewModel.selectedSurah.collectAsStateWithLifecycle()
    val verses by viewModel.currentSurahVerses.collectAsStateWithLifecycle()
    val surahLoadState by viewModel.surahLoadState.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val studyVerse by viewModel.studyVerse.collectAsStateWithLifecycle()
    val aiStudyState by viewModel.aiStudyState.collectAsStateWithLifecycle()
    val practiceVerse by viewModel.practiceVerse.collectAsStateWithLifecycle()
    val comparisonResult by viewModel.comparisonResult.collectAsStateWithLifecycle()
    val aiCoachState by viewModel.aiCoachState.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val strings = AyatiLocale.get(prefs.language)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    var isReaderOpen by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val navLabels = listOf(strings.navHome, strings.navMushaf, strings.navHifz, strings.navSettings)
    val selectedIcons = listOf(Icons.Filled.Home, Icons.Filled.MenuBook, Icons.Filled.Psychology, Icons.Filled.Settings)
    val unselectedIcons = listOf(Icons.Outlined.Home, Icons.Outlined.MenuBook, Icons.Outlined.Psychology, Icons.Outlined.Settings)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                    MiniAudioBar(
                        audioState = audioState,
                        onTogglePause = { viewModel.audioManager.togglePauseResume() },
                        onCycleRepeat = { viewModel.cycleRepeatMode() },
                        onStop = { viewModel.audioManager.stop() },
                        onJumpToVerse = { surah, ayah ->
                            viewModel.selectSurah(surah, ayah)
                            activeTab = 1
                            isReaderOpen = true
                        }
                    )
                    if (!useRail) {
                        NavigationBar {
                            navLabels.forEachIndexed { idx, label ->
                                NavigationBarItem(
                                    selected = activeTab == idx,
                                    onClick = { activeTab = idx },
                                    icon = {
                                        Icon(
                                            if (activeTab == idx) selectedIcons[idx] else unselectedIcons[idx],
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label, maxLines = 1) },
                                    modifier = Modifier.testTag("nav_item_$idx")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        navLabels.forEachIndexed { idx, label ->
                            NavigationRailItem(
                                selected = activeTab == idx,
                                onClick = { activeTab = idx },
                                icon = {
                                    Icon(
                                        if (activeTab == idx) selectedIcons[idx] else unselectedIcons[idx],
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("rail_item_$idx")
                            )
                        }
                    }
                }

                Surface(modifier = Modifier.weight(1f)) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        when (activeTab) {
                            0 -> HomeScreen(
                                prefs = prefs,
                                progressList = progressList,
                                bookmarks = bookmarks,
                                offlineSurahs = offlineSurahs,
                                onLanguageChange = viewModel::setLanguage,
                                onResumeReading = { surah, ayah ->
                                    viewModel.selectSurah(surah, ayah)
                                    activeTab = 1
                                    isReaderOpen = true
                                },
                                onOpenHifz = { activeTab = 2 },
                                onOpenMushaf = {
                                    activeTab = 1
                                    isReaderOpen = false
                                }
                            )

                            1 -> MushafScreen(
                                prefs = prefs,
                                selectedSurah = selectedSurah,
                                verses = verses,
                                loadState = surahLoadState,
                                offlineSurahs = offlineSurahs,
                                bookmarks = bookmarks,
                                progressList = progressList,
                                isReaderOpen = isReaderOpen,
                                onSetReaderOpen = { isReaderOpen = it },
                                onSelectSurah = viewModel::selectSurah,
                                onRetryLoad = viewModel::retrySurahLoad,
                                onSetRiwayah = viewModel::setRiwayah,
                                onSetScriptStyle = viewModel::setScriptStyle,
                                onSetFontSize = viewModel::setArabicFontSize,
                                onToggleTranslation = { show -> viewModel.setVisibility(true, show) },
                                onPlayVerse = viewModel::playVerse,
                                onOpenStudy = viewModel::openStudySheet,
                                onOpenPractice = viewModel::openPracticeDialog,
                                onToggleBookmark = { v ->
                                    viewModel.toggleBookmark(
                                        verse = v,
                                        addedMsg = strings.bookmarkSaved,
                                        removedMsg = strings.bookmarkRemoved
                                    )
                                },
                                onAddToHifz = { v ->
                                    viewModel.addVerseToHifz(v, "${strings.addToHifz}: S${v.surahNumber}:A${v.ayahNumber}")
                                }
                            )

                            2 -> MemorizationScreen(
                                prefs = prefs,
                                progressList = progressList,
                                loadVerse = { s, a -> viewModel.repository.getVerse(s, a) },
                                onPlayVerse = viewModel::playVerse,
                                onOpenPractice = viewModel::openPracticeDialog,
                                onSubmitRating = viewModel::submitReviewRating,
                                onOpenMushaf = {
                                    activeTab = 1
                                    isReaderOpen = true
                                }
                            )

                            3 -> SettingsScreen(
                                prefs = prefs,
                                userEmail = userEmail,
                                offlineSurahs = offlineSurahs,
                                downloadProgress = downloadProgress,
                                isSyncing = isSyncing,
                                selectedSurah = selectedSurah,
                                onLanguageChange = viewModel::setLanguage,
                                onRiwayahChange = viewModel::setRiwayah,
                                onScriptChange = viewModel::setScriptStyle,
                                onReciterChange = viewModel::setReciter,
                                onDarkModeChange = viewModel::setDarkMode,
                                onFontSizeChange = viewModel::setArabicFontSize,
                                onDailyGoalChange = viewModel::setDailyGoal,
                                onDownloadCurrentSurah = { viewModel.downloadSurahRange(selectedSurah..selectedSurah) },
                                onDownloadJuzAmma = { viewModel.downloadSurahRange(78..114) },
                                onSyncNow = { viewModel.syncCloudNow(strings.syncSuccess) },
                                onExportJson = { viewModel.exportBackupJson() },
                                onImportJson = { json -> viewModel.importBackupJson(json) },
                                onSignOut = {
                                    viewModel.audioManager.stop()
                                    signOutUser(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onSignOutComplete = onSignedOut
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    studyVerse?.let { verse ->
        VerseStudySheet(
            verse = verse,
            prefs = prefs,
            aiState = aiStudyState,
            validations = validations,
            onDismiss = viewModel::closeStudySheet,
            onGenerateAi = viewModel::generateAiStudyForCurrentVerse,
            onSaveValidation = { contentType, status, comment ->
                viewModel.saveValidation(verse, contentType, status, comment, strings.validationSaved)
            }
        )
    }

    practiceVerse?.let { verse ->
        RecitationPracticeDialog(
            verse = verse,
            prefs = prefs,
            recorder = viewModel.recorder,
            comparisonResult = comparisonResult,
            aiCoachState = aiCoachState,
            onPlayReference = { viewModel.playVerse(verse) },
            onTranscriptReady = { transcript -> viewModel.analyzeTranscript(verse, transcript) },
            onRequestAiTip = viewModel::requestAiCoachingTip,
            onDismiss = viewModel::closePracticeDialog
        )
    }
}
