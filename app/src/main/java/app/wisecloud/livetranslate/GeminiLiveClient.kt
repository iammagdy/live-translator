package app.wisecloud.livetranslate

import android.util.Base64
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

/**
 * Gemini Live API — BidiGenerateContent WebSocket — Live Translate model.
 *
 * Model: gemini-4-live-translate (dedicated speech-to-speech translation).
 * Docs (3.5 generation, same wire format): LiveConnectConfig with
 * responseModalities=["AUDIO"], input/output audio transcription, and
 * TranslationConfig { targetLanguageCode, echoTargetLanguage }.
 * Input: 16-bit PCM 16 kHz mono. Output: 16-bit PCM 24 kHz mono.
 * One session = ONE direction; the app opens a fresh session per direction.
 *
 * Auth: the AI Studio API key goes in the `x-goog-api-key` header.
 * The key is supplied by the caller (from SettingsStore) — never stored here.
 */
class GeminiLiveClient(
    private val apiKey: String,
    private val targetLanguageCode: String,
    private val echoTargetLanguage: Boolean,
    private val listener: Listener
) {
    interface Listener {
        fun onConnected()
        fun onAudioChunk(pcm24k: ByteArray)
        fun onInputTranscript(text: String) // partial, accumulates
        fun onOutputTranscript(text: String) // partial, accumulates
        fun onTurnComplete()
        fun onError(message: String) // raw/technical; ViewModel translates to Arabic
        fun onClosed()
    }

    companion object {
        const val MODEL_ID = "gemini-4-live-translate"
        private const val WS_URL =
            "wss://generativelanguage.googleapis.com/ws/" +
                "google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent"
        private const val MAX_MESSAGE_BYTES = 8 * 1024 * 1024
    }

    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.SECONDS) // long-lived stream
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    private var socket: WebSocket? = null
    @Volatile var isOpen = false
        private set

    fun connect() {
        val request = Request.Builder()
            .url(WS_URL)
            .header("x-goog-api-key", apiKey)
            .build()
        socket = http.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                isOpen = true
                webSocket.send(setupMessage())
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                handleServerMessage(text)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                isOpen = false
                webSocket.close(code, reason)
                listener.onClosed()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                isOpen = false
                val msg = when (t) {
                    is UnknownHostException -> "NO_INTERNET"
                    else -> "WS_FAILURE: ${response?.code ?: -1} ${t.message ?: t.javaClass.simpleName}"
                }
                listener.onError(msg)
            }
        })
    }

    fun sendAudioPcm16k(pcm: ByteArray) {
        if (!isOpen) return
        val msg = JSONObject().apply {
            put("realtimeInput", JSONObject().apply {
                put("audio", JSONObject().apply {
                    put("mimeType", "audio/pcm;rate=16000")
                    put("data", Base64.encodeToString(pcm, Base64.NO_WRAP))
                })
            })
        }
        socket?.send(msg.toString())
    }

    fun disconnect() {
        runCatching { socket?.close(1000, "client stop") }
        socket = null
        isOpen = false
        http.dispatcher.executorService.shutdown()
    }

    private fun setupMessage(): String {
        val targetName = when (targetLanguageCode) {
            "ar" -> "natural, clear standard Arabic (Modern Standard Arabic)"
            "en" -> "natural, clear English"
            "pt-PT" -> "natural, clear European Portuguese"
            else -> "natural, clear Brazilian Portuguese"
        }
        val instruction = "You are a live interpreter. Translate the speaker's speech into " +
            targetName + ", keeping the speaker's meaning, tone and direct address. " +
            "Keep proper names and product names untranslated. " +
            "Do not add explanations or extra words."
        return JSONObject().apply {
            put("setup", JSONObject().apply {
                put("model", "models/$MODEL_ID")
                put("generationConfig", JSONObject().apply {
                    put("responseModalities", JSONArray().put("AUDIO"))
                })
                put("inputAudioTranscription", JSONObject())
                put("outputAudioTranscription", JSONObject())
                put("translationConfig", JSONObject().apply {
                    put("targetLanguageCode", targetLanguageCode)
                    put("echoTargetLanguage", echoTargetLanguage)
                })
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", instruction)))
                })
            })
        }.toString()
    }

    private fun handleServerMessage(text: String) {
        runCatching {
            val root = JSONObject(text)
            if (root.has("setupComplete")) {
                listener.onConnected()
                return
            }
            val serverContent = root.optJSONObject("serverContent") ?: return
            if (serverContent.has("inputTranscription")) {
                val t = serverContent.getJSONObject("inputTranscription").optString("text")
                if (t.isNotEmpty()) listener.onInputTranscript(t)
            }
            if (serverContent.has("outputTranscription")) {
                val t = serverContent.getJSONObject("outputTranscription").optString("text")
                if (t.isNotEmpty()) listener.onOutputTranscript(t)
            }
            val modelTurn = serverContent.optJSONObject("modelTurn")
            val parts = modelTurn?.optJSONArray("parts")
            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val inline = parts.getJSONObject(i).optJSONObject("inlineData") ?: continue
                    val data = inline.optString("data")
                    if (data.isNotEmpty()) {
                        listener.onAudioChunk(Base64.decode(data, Base64.DEFAULT))
                    }
                }
            }
            if (serverContent.optBoolean("turnComplete", false)) {
                listener.onTurnComplete()
            }
        }
    }
}
