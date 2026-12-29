package com.nitinjugal.sutraveda.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class VoiceRuntimeStatus(
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val sttAvailable: Boolean = false,
    val ttsReady: Boolean = false,
    val offlineVoiceCount: Int = 0,
    val partialTranscript: String = "",
    val lastFinalTranscript: String = "",
    val activeLocaleTag: String = Locale.getDefault().toLanguageTag(),
    val rmsLevel: Float = 0f,
    val activeMessageId: Long? = null,
    val statusNote: String? = null
)

class OfflineVoiceManager(
    private val context: Context,
    private val onFinalTranscript: (String) -> Unit
) {
    private val _status = MutableStateFlow(
        VoiceRuntimeStatus(
            sttAvailable = SpeechRecognizer.isRecognitionAvailable(context)
        )
    )
    val status: StateFlow<VoiceRuntimeStatus> = _status.asStateFlow()

    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var speechRate: Float = 0.96f
    private var speechPitch: Float = 1.0f

    init {
        initTts()
    }

    private fun initTts() {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { result ->
                if (result == TextToSpeech.SUCCESS) {
                    val engine = tts ?: return@TextToSpeech
                    val localeResult = engine.setLanguage(Locale.getDefault())
                    if (localeResult == TextToSpeech.LANG_MISSING_DATA ||
                        localeResult == TextToSpeech.LANG_NOT_SUPPORTED
                    ) {
                        engine.setLanguage(Locale.US)
                    }
                    // Prefer an offline-capable voice whenever available
                    val offlineVoices = runCatching {
                        engine.voices?.filter { !it.isNetworkConnectionRequired }.orEmpty()
                    }.getOrDefault(emptyList())
                    val preferredVoice = offlineVoices.firstOrNull {
                        it.locale.language == Locale.getDefault().language
                    } ?: offlineVoices.firstOrNull()
                    if (preferredVoice != null) {
                        runCatching { engine.voice = preferredVoice }
                    }
                    engine.setSpeechRate(speechRate)
                    engine.setPitch(speechPitch)
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _status.value = _status.value.copy(
                                isSpeaking = true,
                                activeMessageId = utteranceId?.toLongOrNull()
                            )
                        }

                        override fun onDone(utteranceId: String?) {
                            _status.value = _status.value.copy(
                                isSpeaking = false,
                                activeMessageId = null
                            )
                        }

                        @Deprecated("Deprecated in API")
                        override fun onError(utteranceId: String?) {
                            _status.value = _status.value.copy(
                                isSpeaking = false,
                                activeMessageId = null,
                                statusNote = "Offline speech playback encountered an error."
                            )
                        }
                    })
                    _status.value = _status.value.copy(
                        ttsReady = true,
                        offlineVoiceCount = offlineVoices.size
                    )
                } else {
                    _status.value = _status.value.copy(
                        ttsReady = false,
                        statusNote = "Device TTS engine unavailable."
                    )
                }
            }
        }
    }

    fun applyTtsSettings(rate: Float, pitch: Float) {
        speechRate = rate.coerceIn(0.65f, 1.6f)
        speechPitch = pitch.coerceIn(0.50f, 2.00f)
        tts?.setSpeechRate(speechRate)
        tts?.setPitch(speechPitch)
    }

    fun startListening(preferOffline: Boolean) {
        stopSpeaking()
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _status.value = _status.value.copy(
                sttAvailable = false,
                statusNote = "On-device speech recognizer not installed. Use text input below."
            )
            return
        }
        runCatching {
            if (recognizer == null) {
                recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                    setRecognitionListener(buildListener())
                }
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, preferOffline)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
            }
            _status.value = _status.value.copy(
                isListening = true,
                partialTranscript = "",
                statusNote = if (preferOffline) "Listening offline..." else "Listening..."
            )
            recognizer?.startListening(intent)
        }.onFailure {
            _status.value = _status.value.copy(
                isListening = false,
                statusNote = "Could not start microphone listening."
            )
        }
    }

    fun stopListening() {
        runCatching { recognizer?.stopListening() }
        _status.value = _status.value.copy(isListening = false, rmsLevel = 0f)
    }

    fun speak(text: String, messageId: Long? = null) {
        val engine = tts
        if (engine == null || !_status.value.ttsReady) {
            _status.value = _status.value.copy(statusNote = "TTS engine is still initializing.")
            return
        }
        stopListening()
        val humanized = com.nitinjugal.sutraveda.engine.OracleConversationalEngine.humanizeForSpeech(text)
        if (humanized.isEmpty()) return
        val baseId = messageId?.toString() ?: "utterance_${System.currentTimeMillis()}"
        // Split into natural sentences with soft 160ms breathing pauses so offline voice sounds human
        val sentences = humanized
            .split(Regex("(?<=[.!?])\\s+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (sentences.size <= 1) {
            engine.speak(humanized, TextToSpeech.QUEUE_FLUSH, null, baseId)
        } else {
            sentences.forEachIndexed { idx, sent ->
                val mode = if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
                val uttId = if (idx == sentences.lastIndex) baseId else "${baseId}_part_$idx"
                engine.speak(sent, mode, null, uttId)
                if (idx < sentences.lastIndex) {
                    engine.playSilentUtterance(160L, TextToSpeech.QUEUE_ADD, "${baseId}_pause_$idx")
                }
            }
        }
        _status.value = _status.value.copy(
            isSpeaking = true,
            activeMessageId = messageId,
            statusNote = null
        )
    }

    fun stopSpeaking() {
        runCatching { tts?.stop() }
        _status.value = _status.value.copy(isSpeaking = false, activeMessageId = null)
    }

    fun clearStatusNote() {
        _status.value = _status.value.copy(statusNote = null)
    }

    fun recheckAvailability() {
        _status.value = _status.value.copy(
            sttAvailable = SpeechRecognizer.isRecognitionAvailable(context),
            activeLocaleTag = Locale.getDefault().toLanguageTag()
        )
    }

    fun clearTranscript() {
        _status.value = _status.value.copy(partialTranscript = "", lastFinalTranscript = "")
    }

    fun release() {
        runCatching {
            recognizer?.destroy()
            recognizer = null
            tts?.stop()
            tts?.shutdown()
            tts = null
        }
    }

    private fun buildListener() = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _status.value = _status.value.copy(isListening = true)
        }

        override fun onBeginningOfSpeech() {}

        override fun onRmsChanged(rmsdB: Float) {
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            _status.value = _status.value.copy(rmsLevel = normalized)
        }

        override fun onBufferReceived(buffer: ByteArray?) {}

        override fun onEndOfSpeech() {
            _status.value = _status.value.copy(isListening = false, rmsLevel = 0f)
        }

        override fun onError(error: Int) {
            val note = when (error) {
                SpeechRecognizer.ERROR_NO_MATCH -> "No speech heard. Tap the orb and try again."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is needed for voice input."
                SpeechRecognizer.ERROR_AUDIO -> "Audio recording issue. Check mic access and retry."
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Offline speech pack unavailable for this locale."
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out. Tap the orb to speak again."
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer busy. Wait a moment and retry."
                else -> "Voice input paused. You can also type your question below."
            }
            _status.value = _status.value.copy(
                isListening = false,
                rmsLevel = 0f,
                statusNote = note
            )
        }

        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val best = matches?.firstOrNull()?.trim().orEmpty()
            _status.value = _status.value.copy(
                isListening = false,
                rmsLevel = 0f,
                partialTranscript = "",
                lastFinalTranscript = if (best.isNotEmpty()) best else _status.value.lastFinalTranscript,
                statusNote = null
            )
            if (best.isNotEmpty()) {
                onFinalTranscript(best)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                .orEmpty()
            _status.value = _status.value.copy(partialTranscript = partial)
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }
}
