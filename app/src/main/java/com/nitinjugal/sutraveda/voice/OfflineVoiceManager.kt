package com.nitinjugal.sutraveda.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.nitinjugal.sutraveda.engine.IndicScriptTransliterator
import com.nitinjugal.sutraveda.engine.SacredSpeechEngine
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
    val activePrimaryVoiceLabel: String = "",
    val activeHindiVoiceLabel: String = "",
    val activeSanskritVoiceLabel: String = "",
    val regionalFallbackToHindi: Boolean = false,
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

    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var speechRate: Float = 0.96f
    private var speechPitch: Float = 1.0f
    private var targetLocaleTag: String = "en-IN"
    private var targetLanguageLabel: String = "English"
    private var sanskritVoiceMode: String = "hi_warm" // "hi_warm" (natural hi-IN pandit) or "sa_classical" (sa-IN)
    private var regionalFallbackToHindi: Boolean = false

    // 3 dedicated offline voice slots so sa-IN NEVER ruins Hindi prose or Hindi meanings!
    private var primaryVoice: Voice? = null
    private var englishVoice: Voice? = null
    private var hindiVoice: Voice? = null
    private var sanskritVoice: Voice? = null
    private var cachedOfflineVoices: List<Voice> = emptyList()

    // Race-free sequential utterance queue so every segment genuinely switches voice/rate/pitch
    private var activeSegments: List<SacredSpeechEngine.SpeechSegment> = emptyList()
    private var activeSegmentIndex: Int = 0
    private var activeBaseId: String = ""
    private var activeMessageId: Long? = null
    private var lastVoiceInQueue: Voice? = null
    private var queueGeneration: Long = 0L

    init {
        initTts()
    }

    /**
     * Ranks offline TTS voices to pick the MOST natural Indian neural/high-quality voice
     * instead of grabbing the first robotic compact voice alphabetically.
     */
    private fun rankBestVoice(voices: List<Voice>, langCode: String, preferredCountry: String = "IN"): Voice? {
        val candidates = voices.filter { it.locale.language.equals(langCode, ignoreCase = true) }
        if (candidates.isEmpty()) return null
        return candidates.maxByOrNull { v ->
            var score = 0
            val name = v.name.lowercase(Locale.US)
            if (v.locale.country.equals(preferredCountry, ignoreCase = true)) score += 60
            else if (v.locale.country.equals("IN", ignoreCase = true)) score += 40
            else if (v.locale.country.equals("GB", ignoreCase = true) && langCode == "en") score += 10
            score += when (v.quality) {
                Voice.QUALITY_VERY_HIGH -> 50
                Voice.QUALITY_HIGH -> 35
                Voice.QUALITY_NORMAL -> 15
                else -> 0
            }
            if (name.contains("neural") || name.contains("wavenet") || name.contains("natural")) score += 25
            // Prefer modern Google named offline neural voices (e.g. en-in-x-enc-local, hi-in-x-hia-local, bn-in-x-*-local)
            if (name.contains("-x-") && name.contains("local")) score += 20
            if (name.endsWith("-language")) score -= 10
            if (name.contains("ene") || name.contains("enc") || name.contains("hid") || name.contains("hia")) score += 12
            if (name.contains("compact") || name.contains("pico") || name.contains("espeak")) score -= 35
            score
        }
    }

    private fun friendlyVoiceLabel(v: Voice?): String {
        if (v == null) return "Device default"
        val q = when (v.quality) {
            Voice.QUALITY_VERY_HIGH -> "HD"
            Voice.QUALITY_HIGH -> "High"
            else -> "Standard"
        }
        return "${v.locale.toLanguageTag()} ($q)"
    }

    private fun initTts() {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { result ->
                if (result == TextToSpeech.SUCCESS) {
                    val engine = tts ?: return@TextToSpeech
                    val offlineVoices = runCatching {
                        engine.voices?.filter { !it.isNetworkConnectionRequired }.orEmpty()
                    }.getOrDefault(emptyList())
                    cachedOfflineVoices = offlineVoices

                    // Select highest-quality offline English, Hindi, and Sanskrit voices separately
                    val indicSummary = listOf("en", "hi", "sa", "or", "bn", "kn", "ta", "te", "mr").joinToString(" | ") { code ->
                        val matches = offlineVoices.filter { it.locale.language.equals(code, ignoreCase = true) }
                        val best = rankBestVoice(offlineVoices, code, "IN")
                        if (code in setOf("hi", "sa", "or", "bn", "ta")) {
                            Log.i("SutraVoice", "Voices[$code]: ${matches.joinToString { "${it.name}:q=${it.quality}" }}")
                        }
                        "$code=${matches.size}(best=${best?.name ?: "none"}:q=${best?.quality ?: -1})"
                    }
                    Log.i("SutraVoice", "Offline Indic voices: $indicSummary")

                    hindiVoice = rankBestVoice(offlineVoices, "hi", "IN")
                    sanskritVoice = rankBestVoice(offlineVoices, "sa", "IN")
                    englishVoice = rankBestVoice(offlineVoices, "en", "IN")
                        ?: offlineVoices.firstOrNull()
                    primaryVoice = englishVoice

                    primaryVoice?.let { runCatching { engine.voice = it } }
                    engine.setSpeechRate(speechRate)
                    engine.setPitch(speechPitch)
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            mainHandler.post {
                                if (utteranceId == null || !utteranceId.startsWith(activeBaseId)) return@post
                                _status.value = _status.value.copy(
                                    isSpeaking = true,
                                    activeMessageId = activeMessageId
                                )
                            }
                        }

                        override fun onDone(utteranceId: String?) {
                            mainHandler.post {
                                handleUtteranceFinished(utteranceId, errored = false)
                            }
                        }

                        @Deprecated("Deprecated in API")
                        override fun onError(utteranceId: String?) {
                            mainHandler.post {
                                handleUtteranceFinished(utteranceId, errored = true)
                            }
                        }
                    })
                    _status.value = _status.value.copy(
                        ttsReady = true,
                        offlineVoiceCount = offlineVoices.size,
                        activePrimaryVoiceLabel = friendlyVoiceLabel(primaryVoice),
                        activeHindiVoiceLabel = friendlyVoiceLabel(hindiVoice),
                        activeSanskritVoiceLabel = friendlyVoiceLabel(sanskritVoice ?: hindiVoice),
                        regionalFallbackToHindi = regionalFallbackToHindi
                    )
                    if (targetLocaleTag.isNotBlank()) {
                        applyLanguage(targetLocaleTag, targetLanguageLabel)
                    }
                } else {
                    _status.value = _status.value.copy(
                        ttsReady = false,
                        statusNote = "Device TTS engine unavailable."
                    )
                }
            }
        }
    }

    private fun handleUtteranceFinished(utteranceId: String?, errored: Boolean) {
        if (utteranceId == null || activeBaseId.isBlank() || !utteranceId.startsWith(activeBaseId)) return
        val expectedGen = queueGeneration
        val currentIdx = activeSegmentIndex
        val finishedSeg = activeSegments.getOrNull(currentIdx)
        val nextIdx = currentIdx + 1

        if (finishedSeg == null || nextIdx >= activeSegments.size) {
            finishQueue(errored)
            return
        }
        val pauseMs = if (errored) 60L else finishedSeg.pauseMsAfter.coerceIn(0L, 900L)
        activeSegmentIndex = nextIdx
        if (pauseMs > 0L) {
            mainHandler.postDelayed({
                if (queueGeneration == expectedGen) {
                    dispatchCurrentSegment(expectedGen)
                }
            }, pauseMs)
        } else {
            dispatchCurrentSegment(expectedGen)
        }
    }

    private fun dispatchCurrentSegment(expectedGen: Long) {
        if (queueGeneration != expectedGen) return
        val engine = tts ?: run {
            finishQueue(errored = true)
            return
        }
        val seg = activeSegments.getOrNull(activeSegmentIndex) ?: run {
            finishQueue(errored = false)
            return
        }
        val targetVoice = when (seg.script) {
            SacredSpeechEngine.SpeechScript.HINDI_PROSE ->
                if (targetLocaleTag.startsWith("mr", ignoreCase = true) && primaryVoice?.locale?.language.equals("mr", ignoreCase = true)) {
                    primaryVoice
                } else {
                    hindiVoice ?: primaryVoice
                }
            SacredSpeechEngine.SpeechScript.SANSKRIT_VERSE ->
                if (sanskritVoiceMode == "sa_classical" && sanskritVoice != null) {
                    sanskritVoice
                } else {
                    hindiVoice ?: sanskritVoice ?: primaryVoice
                }
            SacredSpeechEngine.SpeechScript.INDIC_REGIONAL ->
                primaryVoice ?: hindiVoice
            SacredSpeechEngine.SpeechScript.LATIN ->
                if (targetLocaleTag.startsWith("en", ignoreCase = true)) primaryVoice
                else englishVoice ?: primaryVoice
        }
        if (targetVoice != null && targetVoice != lastVoiceInQueue) {
            runCatching { engine.voice = targetVoice }
            lastVoiceInQueue = targetVoice
        }
        engine.setSpeechRate((speechRate * seg.rateMultiplier).coerceIn(0.65f, 1.55f))
        engine.setPitch((speechPitch * seg.pitchMultiplier).coerceIn(0.60f, 1.75f))

        val uttId = "${activeBaseId}_part_${activeSegmentIndex}"
        val statusCode = runCatching {
            engine.speak(seg.text, TextToSpeech.QUEUE_FLUSH, null, uttId)
        }.getOrDefault(TextToSpeech.ERROR)
        if (statusCode == TextToSpeech.ERROR) {
            // Skip failing segment gracefully rather than stalling playback
            handleUtteranceFinished(uttId, errored = true)
        }
    }

    private fun finishQueue(errored: Boolean) {
        val engine = tts
        if (engine != null) {
            primaryVoice?.let { runCatching { engine.voice = it } }
            engine.setSpeechRate(speechRate)
            engine.setPitch(speechPitch)
        }
        activeSegments = emptyList()
        activeSegmentIndex = 0
        lastVoiceInQueue = null
        activeBaseId = ""
        activeMessageId = null
        _status.value = _status.value.copy(
            isSpeaking = false,
            activeMessageId = null,
            statusNote = if (errored) "Offline speech playback paused on one phrase." else null
        )
    }

    fun applyTtsSettings(rate: Float, pitch: Float) {
        speechRate = rate.coerceIn(0.65f, 1.6f)
        speechPitch = pitch.coerceIn(0.50f, 2.00f)
        if (!_status.value.isSpeaking) {
            tts?.setSpeechRate(speechRate)
            tts?.setPitch(speechPitch)
        }
    }

    fun applySanskritVoiceMode(mode: String) {
        sanskritVoiceMode = if (mode == "sa_classical") "sa_classical" else "hi_warm"
    }

    /**
     * Switches both offline STT locale and highest-quality offline TTS voice cleanly,
     * keeping Hindi (hi-IN) separate from Sanskrit (sa-IN), and transliterating missing
     * regional dialects (e.g. Odia/Sambalpuri/Desiya/Ganjami/Baleshwari) cleanly to hi-IN.
     */
    fun applyLanguage(bcp47Tag: String, displayName: String) {
        targetLocaleTag = bcp47Tag.ifBlank { "en-IN" }
        targetLanguageLabel = displayName
        val engine = tts
        var note: String? = null
        regionalFallbackToHindi = false
        if (engine != null && _status.value.ttsReady) {
            val targetLocale = Locale.forLanguageTag(targetLocaleTag)
            val offlineVoices = cachedOfflineVoices.ifEmpty {
                runCatching { engine.voices?.filter { !it.isNetworkConnectionRequired }.orEmpty() }
                    .getOrDefault(emptyList()).also { cachedOfflineVoices = it }
            }
            val bestTarget = rankBestVoice(offlineVoices, targetLocale.language, targetLocale.country.ifBlank { "IN" })
            hindiVoice = rankBestVoice(offlineVoices, "hi", "IN")
            sanskritVoice = rankBestVoice(offlineVoices, "sa", "IN")
            englishVoice = rankBestVoice(offlineVoices, "en", "IN") ?: offlineVoices.firstOrNull()
            if (bestTarget != null) {
                primaryVoice = bestTarget
                runCatching { engine.voice = bestTarget }
            } else {
                val res = runCatching { engine.setLanguage(targetLocale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    val isIndicFallback = IndicScriptTransliterator.isNonDevanagariIndicTag(targetLocaleTag) && hindiVoice != null
                    val fallback = if (targetLocaleTag.startsWith("mr", ignoreCase = true) || isIndicFallback) {
                        hindiVoice ?: englishVoice
                    } else {
                        englishVoice
                    }
                    if (isIndicFallback) {
                        regionalFallbackToHindi = true
                        note = "$displayName speaks offline via natural Hindi (hi-IN) phonetic voice until its native pack is downloaded."
                    } else {
                        note = "$displayName text replies work 100% offline. Download its Android TTS voice pack for native audio."
                    }
                    if (fallback != null) {
                        primaryVoice = fallback
                        runCatching { engine.voice = fallback }
                    }
                }
            }
        }
        _status.value = _status.value.copy(
            activeLocaleTag = targetLocaleTag,
            activePrimaryVoiceLabel = friendlyVoiceLabel(primaryVoice),
            activeHindiVoiceLabel = friendlyVoiceLabel(hindiVoice),
            activeSanskritVoiceLabel = friendlyVoiceLabel(sanskritVoice ?: hindiVoice),
            regionalFallbackToHindi = regionalFallbackToHindi,
            statusNote = note
        )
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
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, targetLocaleTag)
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
            _status.value = _status.value.copy(statusNote = "Sacred voice is still waking up — tap play again in a moment.")
            return
        }
        stopListening()
        val maxLen = runCatching { TextToSpeech.getMaxSpeechInputLength() }.getOrDefault(3500).coerceIn(500, 3200)
        val selectedEnglish = if (targetLocaleTag.startsWith("en", ignoreCase = true)) primaryVoice else englishVoice
        val isIndianEnglish = selectedEnglish?.locale?.country.equals("IN", ignoreCase = true)
        val segments = SacredSpeechEngine.buildSpeechSegments(
            rawText = text,
            activeLocaleTag = targetLocaleTag,
            maxSegmentLen = maxLen,
            isIndianEnglishVoice = isIndianEnglish,
            transliterateRegionalToDevanagari = regionalFallbackToHindi
        )
        if (segments.isEmpty()) return

        mainHandler.removeCallbacksAndMessages(null)
        queueGeneration += 1L
        val expectedGen = queueGeneration
        activeSegments = segments
        activeSegmentIndex = 0
        activeMessageId = messageId
        activeBaseId = "sv_${expectedGen}_${messageId ?: 0L}"
        lastVoiceInQueue = null

        _status.value = _status.value.copy(
            isSpeaking = true,
            activeMessageId = messageId,
            statusNote = null
        )
        dispatchCurrentSegment(expectedGen)
    }

    fun stopSpeaking() {
        mainHandler.removeCallbacksAndMessages(null)
        queueGeneration += 1L
        activeSegments = emptyList()
        activeSegmentIndex = 0
        activeBaseId = ""
        activeMessageId = null
        lastVoiceInQueue = null
        runCatching { tts?.stop() }
        primaryVoice?.let { runCatching { tts?.voice = it } }
        tts?.setSpeechRate(speechRate)
        tts?.setPitch(speechPitch)
        _status.value = _status.value.copy(isSpeaking = false, activeMessageId = null)
    }

    fun clearStatusNote() {
        _status.value = _status.value.copy(statusNote = null)
    }

    fun recheckAvailability() {
        _status.value = _status.value.copy(
            sttAvailable = SpeechRecognizer.isRecognitionAvailable(context),
            activeLocaleTag = targetLocaleTag.ifBlank { Locale.getDefault().toLanguageTag() }
        )
    }

    fun clearTranscript() {
        _status.value = _status.value.copy(partialTranscript = "", lastFinalTranscript = "")
    }

    fun release() {
        mainHandler.removeCallbacksAndMessages(null)
        queueGeneration += 1L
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
