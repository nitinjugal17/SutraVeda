package com.nitinjugal.sutraveda.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.voiceStore by preferencesDataStore("sutraveda_voice_prefs")

data class VoiceSettings(
    val autoSpeak: Boolean = true,
    val preferOfflineStt: Boolean = true,
    val speechRate: Float = 0.96f,
    val speechPitch: Float = 1.0f,
    val darkTheme: Boolean = true,
    val waveStyle: String = "BARS",
    val simpleLearningMode: Boolean = true,
    val oracleLanguageId: String = "en",
    val translateAppUi: Boolean = false,
    val skipShlokaTts: Boolean = false,
    val showShlokaVerses: Boolean = true,
    val showHindiShlokaMeaning: Boolean = false,
    val keepScreenOn: Boolean = true,
    val sanskritVoiceMode: String = "hi_warm" // "hi_warm" (natural hi-IN pandit) or "sa_classical" (sa-IN)
)

class VoicePrefsStore(private val context: Context) {

    private val autoSpeakKey = booleanPreferencesKey("auto_speak")
    private val offlineSttKey = booleanPreferencesKey("prefer_offline_stt")
    private val rateKey = floatPreferencesKey("speech_rate")
    private val pitchKey = floatPreferencesKey("speech_pitch")
    private val darkKey = booleanPreferencesKey("dark_theme")
    private val waveStyleKey = stringPreferencesKey("wave_style")
    private val simpleModeKey = booleanPreferencesKey("simple_learning_mode")
    private val oracleLangKey = stringPreferencesKey("oracle_language_id")
    private val translateAppUiKey = booleanPreferencesKey("translate_app_ui")
    private val skipShlokaTtsKey = booleanPreferencesKey("skip_shloka_tts")
    private val showShlokaVersesKey = booleanPreferencesKey("show_shloka_verses")
    private val showHindiShlokaKey = booleanPreferencesKey("show_hindi_shloka_meaning")
    private val keepScreenOnKey = booleanPreferencesKey("keep_screen_on")
    private val sanskritVoiceModeKey = stringPreferencesKey("sanskrit_voice_mode")

    val settings: Flow<VoiceSettings> = context.voiceStore.data.map { data ->
        VoiceSettings(
            autoSpeak = data[autoSpeakKey] ?: true,
            preferOfflineStt = data[offlineSttKey] ?: true,
            speechRate = data[rateKey] ?: 0.96f,
            speechPitch = (data[pitchKey] ?: 1.0f).coerceIn(0.50f, 2.00f),
            darkTheme = data[darkKey] ?: true,
            waveStyle = data[waveStyleKey] ?: "BARS",
            simpleLearningMode = data[simpleModeKey] ?: true,
            oracleLanguageId = data[oracleLangKey] ?: "en",
            translateAppUi = data[translateAppUiKey] ?: false,
            skipShlokaTts = data[skipShlokaTtsKey] ?: false,
            showShlokaVerses = data[showShlokaVersesKey] ?: true,
            showHindiShlokaMeaning = data[showHindiShlokaKey] ?: false,
            keepScreenOn = data[keepScreenOnKey] ?: true,
            sanskritVoiceMode = data[sanskritVoiceModeKey] ?: "hi_warm"
        )
    }

    suspend fun updateAutoSpeak(value: Boolean) {
        context.voiceStore.edit { it[autoSpeakKey] = value }
    }

    suspend fun updateOfflineStt(value: Boolean) {
        context.voiceStore.edit { it[offlineSttKey] = value }
    }

    suspend fun updateRate(value: Float) {
        context.voiceStore.edit { it[rateKey] = value.coerceIn(0.65f, 1.6f) }
    }

    suspend fun updatePitch(value: Float) {
        context.voiceStore.edit { it[pitchKey] = value.coerceIn(0.50f, 2.00f) }
    }

    suspend fun updateDarkTheme(value: Boolean) {
        context.voiceStore.edit { it[darkKey] = value }
    }

    suspend fun updateWaveStyle(value: String) {
        context.voiceStore.edit { it[waveStyleKey] = value }
    }

    suspend fun updateSimpleLearningMode(value: Boolean) {
        context.voiceStore.edit { it[simpleModeKey] = value }
    }

    suspend fun updateOracleLanguage(languageId: String) {
        context.voiceStore.edit { it[oracleLangKey] = languageId }
    }

    suspend fun updateTranslateAppUi(enabled: Boolean) {
        context.voiceStore.edit { it[translateAppUiKey] = enabled }
    }

    suspend fun updateSkipShlokaTts(enabled: Boolean) {
        context.voiceStore.edit { it[skipShlokaTtsKey] = enabled }
    }

    suspend fun updateShowShlokaVerses(enabled: Boolean) {
        context.voiceStore.edit { it[showShlokaVersesKey] = enabled }
    }

    suspend fun updateShowHindiShlokaMeaning(enabled: Boolean) {
        context.voiceStore.edit { it[showHindiShlokaKey] = enabled }
    }

    suspend fun updateKeepScreenOn(enabled: Boolean) {
        context.voiceStore.edit { it[keepScreenOnKey] = enabled }
    }

    suspend fun updateSanskritVoiceMode(mode: String) {
        val safe = if (mode == "sa_classical") "sa_classical" else "hi_warm"
        context.voiceStore.edit { it[sanskritVoiceModeKey] = safe }
    }
}
