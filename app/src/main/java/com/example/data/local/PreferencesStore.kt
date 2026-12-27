package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.AppLanguage
import com.example.core.Riwayah
import com.example.core.ScriptStyle
import com.example.core.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ayatiPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "ayati_preferences")

class PreferencesStore(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val RIWAYAH = stringPreferencesKey("riwayah")
        val SCRIPT = stringPreferencesKey("script_style")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val ARABIC_FONT_SP = floatPreferencesKey("arabic_font_size_sp")
        val DAILY_GOAL = intPreferencesKey("daily_goal_ayahs")
        val STREAK_DAYS = intPreferencesKey("streak_days")
        val LAST_STUDY_DAY = longPreferencesKey("last_study_epoch_day")
        val HAFS_RECITER = stringPreferencesKey("hafs_reciter_id")
        val WARSH_RECITER = stringPreferencesKey("warsh_reciter_id")
        val LAST_SURAH = intPreferencesKey("last_read_surah")
        val LAST_AYAH = intPreferencesKey("last_read_ayah")
        val SHOW_ARABIC = booleanPreferencesKey("show_arabic")
        val SHOW_TRANSLATION = booleanPreferencesKey("show_translation")
    }

    val preferences: Flow<UserPreferences> = context.ayatiPrefsDataStore.data.map { p ->
        UserPreferences(
            language = AppLanguage.fromCode(p[Keys.LANGUAGE]),
            riwayah = Riwayah.fromKey(p[Keys.RIWAYAH]),
            scriptStyle = ScriptStyle.fromKey(p[Keys.SCRIPT]),
            darkMode = p[Keys.DARK_MODE] ?: false,
            arabicFontSizeSp = p[Keys.ARABIC_FONT_SP] ?: 26f,
            dailyGoalAyahs = p[Keys.DAILY_GOAL] ?: 10,
            streakDays = p[Keys.STREAK_DAYS] ?: 1,
            lastStudyEpochDay = p[Keys.LAST_STUDY_DAY] ?: 0L,
            preferredHafsReciterId = p[Keys.HAFS_RECITER] ?: "alafasy",
            preferredWarshReciterId = p[Keys.WARSH_RECITER] ?: "aldosary_warsh",
            lastReadSurah = p[Keys.LAST_SURAH] ?: 1,
            lastReadAyah = p[Keys.LAST_AYAH] ?: 1,
            showArabic = p[Keys.SHOW_ARABIC] ?: true,
            showTranslation = p[Keys.SHOW_TRANSLATION] ?: true
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.ayatiPrefsDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setRiwayah(riwayah: Riwayah) {
        context.ayatiPrefsDataStore.edit { it[Keys.RIWAYAH] = riwayah.key }
    }

    suspend fun setScriptStyle(style: ScriptStyle) {
        context.ayatiPrefsDataStore.edit { it[Keys.SCRIPT] = style.key }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.ayatiPrefsDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setArabicFontSize(sizeSp: Float) {
        context.ayatiPrefsDataStore.edit { it[Keys.ARABIC_FONT_SP] = sizeSp.coerceIn(18f, 40f) }
    }

    suspend fun setDailyGoal(goal: Int) {
        context.ayatiPrefsDataStore.edit { it[Keys.DAILY_GOAL] = goal.coerceIn(1, 200) }
    }

    suspend fun setReciter(riwayah: Riwayah, reciterId: String) {
        context.ayatiPrefsDataStore.edit {
            if (riwayah == Riwayah.HAFS) it[Keys.HAFS_RECITER] = reciterId
            else it[Keys.WARSH_RECITER] = reciterId
        }
    }

    suspend fun setLastRead(surah: Int, ayah: Int) {
        context.ayatiPrefsDataStore.edit {
            it[Keys.LAST_SURAH] = surah.coerceIn(1, 114)
            it[Keys.LAST_AYAH] = ayah.coerceAtLeast(1)
        }
    }

    suspend fun setVisibility(showArabic: Boolean, showTranslation: Boolean) {
        context.ayatiPrefsDataStore.edit {
            it[Keys.SHOW_ARABIC] = showArabic
            it[Keys.SHOW_TRANSLATION] = showTranslation
        }
    }

    suspend fun recordStudyActivity(todayEpochDay: Long) {
        context.ayatiPrefsDataStore.edit { prefs ->
            val last = prefs[Keys.LAST_STUDY_DAY] ?: 0L
            val streak = prefs[Keys.STREAK_DAYS] ?: 0
            prefs[Keys.STREAK_DAYS] = when {
                last == todayEpochDay -> streak.coerceAtLeast(1)
                last == todayEpochDay - 1 -> streak + 1
                else -> 1
            }
            prefs[Keys.LAST_STUDY_DAY] = todayEpochDay
        }
    }
}
