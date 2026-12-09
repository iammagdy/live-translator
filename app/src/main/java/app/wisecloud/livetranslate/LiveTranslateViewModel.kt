package app.wisecloud.livetranslate

import android.app.Application
import android.content.Context
import android.media.AudioManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.wisecloud.livetranslate.ui.stringsFor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * AUTO-DETECTION design (the main flow — no per-sentence direction button):
 * The user picks ONE pair once (AR<->PT, AR<->EN or EN<->PT). The app then
 * runs TWO parallel Live Translate sessions on the SAME mic stream, one per
 * target language of the pair. With echoTargetLanguage=false, the session
 * whose target matches the spoken language stays silent — so only the
 * session translating into the OTHER language speaks. Gemini auto-detects
 * the spoken language; the app never asks who is speaking.
 *
 * A turn is committed from the session that actually produced translated
 * audio/text. Both sessions share one timer; at 9:30 both reconnect
 * together, silently, before the ~10-minute server limit.
 *
 * SPEAKERPHONE: during a live session the phone is forced to speakerphone
 * (AudioManager MODE_IN_COMMUNICATION + speakerphone on) and the translated
 * audio plays at full AudioTrack volume, so the other person hears it
 * across the room — not text only. Restored when the session stops.
 */
class LiveTranslateViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val SESSION_SOFT_LIMIT_SECONDS = 570L // 9:30, reconnect before ~10 min
        private const val MAX_RECONNECT_TRIES = 3
    }

    private val appContext = application.applicationContext
    private val settings = SettingsStore(appContext)
    private val historyStore = HistoryStore(appContext)
    private val audio = AudioEngine()
    private val audioManager =
        appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val _state = MutableStateFlow(
        TranslatorUiState(
            history = historyStore.load(),
            hasApiKey = settings.hasApiKey,
            uiLang = settings.uiLang
        )
    )
    val state: StateFlow<TranslatorUiState> = _state.asStateFlow()

    private var clients: List<GeminiLiveClient> = emptyList()
    private var connectedCount = 0
    private var timerJob: Job? = null
    private var levelJob: Job? = null
    private var sessionStartEpoch = 0L
    private var reconnectTries = 0
    private var wantLive = false
    private var previousAudioMode = AudioManager.MODE_NORMAL

    /** Per-session accumulators, keyed by target language code. */
    private data class TurnAcc(var source: StringBuilder = StringBuilder(), var translated: StringBuilder = StringBuilder())
    private val accs = mutableMapOf<String, TurnAcc>()

    fun refreshKeyState() {
        _state.update { it.copy(hasApiKey = settings.hasApiKey, uiLang = settings.uiLang) }
    }

    /** Pair picked once by the user; changing it restarts the live session. */
    fun setPair(pair: LangPair) {
        if (pair == _state.value.pair) return
        val wasLive = _state.value.isListening
        if (wasLive) stopSession()
        _state.update { it.copy(pair = pair, liveSourceText = "", liveTranslatedText = "") }
        if (wasLive) startSession()
    }

    fun toggleListening() {
        if (_state.value.isListening) stopSession() else startSession()
    }

    fun startSession() {
        if (!settings.hasApiKey) {
            val s = stringsFor(settings.uiLang)
            _state.update {
                it.copy(sessionState = SessionState.ERROR, errorMessage = s.noKey)
            }
            return
        }
        wantLive = true
        reconnectTries = 0
        _state.update { it.copy(sessionState = SessionState.CONNECTING, errorMessage = null) }
        openSessions()
    }

    fun stopSession() {
        wantLive = false
        closeSessionResources()
        _state.update {
            it.copy(
                sessionState = SessionState.IDLE,
                isListening = false,
                audioLevel = 0f,
                elapsedSeconds = 0L,
                liveSourceText = "",
                liveTranslatedText = ""
            )
        }
    }

    /** Opens one session per target language of the chosen pair. */
    private fun openSessions() {
        val pair = _state.value.pair
        val ptVariant = settings.ptVariant
        accs.clear()
        connectedCount = 0
        val targets = listOf(pair.first, pair.second)
        clients = targets.map { targetLang ->
            val targetCode = targetLang.code(ptVariant)
            accs[targetCode] = TurnAcc()
            GeminiLiveClient(
                apiKey = settings.apiKey,
                targetLanguageCode = targetCode,
                echoTargetLanguage = settings.echoTargetLanguage,
                listener = sessionListener(targetCode, pair.other(targetLang))
            )
        }
        clients.forEach { it.connect() }
    }

    /** One listener per session; `target` is what this session translates INTO. */
    private fun sessionListener(targetCode: String, sourceLang: Lang) =
        object : GeminiLiveClient.Listener {
            override fun onConnected() {
                connectedCount++
                if (connectedCount == 1) {
                    // First session up: start capturing once, fan out to both.
                    sessionStartEpoch = System.currentTimeMillis()
                    reconnectTries = 0
                    _state.update { it.copy(sessionState = SessionState.LIVE, isListening = true) }
                    enableSpeakerphone()
                    startCaptureAndPlayback()
                    startTimer()
                }
            }

            override fun onAudioChunk(pcm24k: ByteArray) {
                if (settings.playbackEnabled) audio.playChunk(pcm24k)
            }

            override fun onInputTranscript(text: String) {
                accs[targetCode]?.source?.append(text)
                renderLive()
            }

            override fun onOutputTranscript(text: String) {
                accs[targetCode]?.translated?.append(text)
                renderLive()
            }

            override fun onTurnComplete() {
                val acc = accs[targetCode] ?: return
                val src = acc.source.toString().trim()
                val tr = acc.translated.toString().trim()
                acc.source.clear()
                acc.translated.clear()
                // Only the session that actually translated commits a turn.
                // The silent session (spoken language == its target) has no
                // translated text, so its turn is dropped.
                if (tr.isEmpty()) return
                val msg = ChatMessage(
                    direction = Direction.of(sourceLang, targetLangOf(targetCode)),
                    sourceText = src.ifEmpty { "…" },
                    translatedText = tr
                )
                val updated = (_state.value.history + msg).takeLast(200)
                historyStore.save(updated)
                _state.update {
                    it.copy(history = updated, liveSourceText = "", liveTranslatedText = "")
                }
            }

            override fun onError(message: String) {
                if (!wantLive) return
                handleError(message)
            }

            override fun onClosed() {
                if (!wantLive) return
                scheduleReconnect()
            }
        }

    /** The live bubble shows the turn in progress (from whichever session is speaking). */
    private fun renderLive() {
        val speaking = accs.values.firstOrNull { it.translated.isNotEmpty() }
            ?: accs.values.firstOrNull { it.source.isNotEmpty() }
            ?: return
        _state.update {
            it.copy(
                liveSourceText = speaking.source.toString(),
                liveTranslatedText = speaking.translated.toString()
            )
        }
    }

    private fun targetLangOf(code: String): Lang = when (code) {
        "ar" -> Lang.AR
        "en" -> Lang.EN
        else -> Lang.PT
    }

    private fun handleError(raw: String) {
        val s = stringsFor(settings.uiLang)
        val arabic = when {
            raw == "NO_INTERNET" -> s.errNoInternet
            raw.contains("1008") || raw.contains("401") || raw.contains("403") -> s.errBadKey
            raw.contains("429") -> s.errQuota
            else -> null // transient: silent reconnect
        }
        if (arabic != null && (raw.contains("1008") || raw.contains("401") || raw.contains("403"))) {
            wantLive = false
            closeSessionResources()
            _state.update {
                it.copy(sessionState = SessionState.ERROR, isListening = false, errorMessage = arabic)
            }
        } else if (arabic != null) {
            _state.update { it.copy(errorMessage = arabic) }
            scheduleReconnect()
        } else {
            scheduleReconnect()
        }
    }

    private fun scheduleReconnect() {
        if (!wantLive) return
        if (reconnectTries >= MAX_RECONNECT_TRIES) {
            val s = stringsFor(settings.uiLang)
            wantLive = false
            closeSessionResources()
            _state.update {
                it.copy(
                    sessionState = SessionState.ERROR,
                    isListening = false,
                    errorMessage = s.errReconnect
                )
            }
            return
        }
        reconnectTries++
        closeSessionResources(keepWantLive = true)
        _state.update { it.copy(sessionState = SessionState.RECONNECTING) }
        viewModelScope.launch {
            delay(1500L * reconnectTries)
            if (wantLive) openSessions()
        }
    }

    private fun startCaptureAndPlayback() {
        audio.startPlayback()
        audio.startCapture(
            onChunk = { pcm -> clients.forEach { it.sendAudioPcm16k(pcm) } },
            onError = { msg -> _state.update { it.copy(errorMessage = msg) } }
        )
        levelJob?.cancel()
        levelJob = viewModelScope.launch {
            while (_state.value.isListening) {
                _state.update { it.copy(audioLevel = audio.lastLevel) }
                delay(100)
            }
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_state.value.isListening) {
                val elapsed = (System.currentTimeMillis() - sessionStartEpoch) / 1000
                _state.update { it.copy(elapsedSeconds = elapsed) }
                if (elapsed >= SESSION_SOFT_LIMIT_SECONDS) {
                    closeSessionResources(keepWantLive = true)
                    _state.update { it.copy(sessionState = SessionState.RECONNECTING) }
                    openSessions()
                    return@launch
                }
                delay(1000)
            }
        }
    }

    /** Loud speakerphone for the translated voice; restored on stop. */
    private fun enableSpeakerphone() {
        previousAudioMode = audioManager.mode
        runCatching {
            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
            audioManager.isSpeakerphoneOn = true
        }
    }

    private fun disableSpeakerphone() {
        runCatching {
            audioManager.isSpeakerphoneOn = false
            audioManager.mode = previousAudioMode
        }
    }

    private fun closeSessionResources(keepWantLive: Boolean = false) {
        if (!keepWantLive) wantLive = false
        timerJob?.cancel()
        levelJob?.cancel()
        audio.stopCapture()
        audio.stopPlayback()
        disableSpeakerphone()
        clients.forEach { it.disconnect() }
        clients = emptyList()
        connectedCount = 0
    }

    fun clearHistory() {
        historyStore.clear()
        _state.update { it.copy(history = emptyList()) }
    }

    fun dismissError() {
        _state.update { it.copy(errorMessage = null, sessionState = SessionState.IDLE) }
    }

    override fun onCleared() {
        closeSessionResources()
        super.onCleared()
    }
}
