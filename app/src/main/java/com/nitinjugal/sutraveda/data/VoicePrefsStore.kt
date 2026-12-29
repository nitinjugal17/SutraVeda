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
    val waveStyle: String = "BARS"
)

class VoicePrefsStore(private val context: Context) {

    private val autoSpeakKey = booleanPreferencesKey("auto_speak")
    private val offlineSttKey = booleanPreferencesKey("prefer_offline_stt")
    private val rateKey = floatPreferencesKey("speech_rate")
    private val pitchKey = floatPreferencesKey("speech_pitch")
    private val darkKey = booleanPreferencesKey("dark_theme")
    private val waveStyleKey = stringPreferencesKey("wave_style")

    val settings: Flow<VoiceSettings> = context.voiceStore.data.map { data ->
        VoiceSettings(
            autoSpeak = data[autoSpeakKey] ?: true,
            preferOfflineStt = data[offlineSttKey] ?: true,
            speechRate = data[rateKey] ?: 0.96f,
            speechPitch = (data[pitchKey] ?: 1.0f).coerceIn(0.50f, 2.00f),
            darkTheme = data[darkKey] ?: true,
            waveStyle = data[waveStyleKey] ?: "BARS"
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
}
