package app.wisecloud.livetranslate

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Conversation history, kept on-device only, newest last. Max 200 messages. */
class HistoryStore(context: Context) {

    companion object {
        private const val PREFS = "live_translator_history"
        private const val KEY_MESSAGES = "messages"
        private const val MAX_MESSAGES = 200
    }

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(): List<ChatMessage> {
        val raw = prefs.getString(KEY_MESSAGES, "[]") ?: "[]"
        val out = mutableListOf<ChatMessage>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out += ChatMessage(
                    id = o.optString("id"),
                    direction = Direction.valueOf(o.optString("direction", "PT_TO_AR")),
                    sourceText = o.optString("source"),
                    translatedText = o.optString("translated"),
                    timestampMillis = o.optLong("ts")
                )
            }
        }
        return out
    }

    fun save(messages: List<ChatMessage>) {
        val kept = messages.takeLast(MAX_MESSAGES)
        val arr = JSONArray()
        for (m in kept) {
            arr.put(JSONObject().apply {
                put("id", m.id)
                put("direction", m.direction.name)
                put("source", m.sourceText)
                put("translated", m.translatedText)
                put("ts", m.timestampMillis)
            })
        }
        prefs.edit().putString(KEY_MESSAGES, arr.toString()).apply()
    }

    fun clear() {
        prefs.edit().remove(KEY_MESSAGES).apply()
    }
}
