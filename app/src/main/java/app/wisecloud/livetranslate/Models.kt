package app.wisecloud.livetranslate

import java.util.UUID

/**
 * Languages in v1: Arabic, English, Portuguese (Brazilian default, European
 * as a setting). Gemini 4 Live Translate supports all three.
 */
enum class Lang(val code: String) {
    AR("ar"),
    EN("en"),
    PT("pt"); // resolved to pt-BR / pt-PT via the setting

    fun code(ptVariant: String): String = when (this) {
        PT -> ptVariant // "pt-BR" or "pt-PT"
        else -> code
    }

    /** Native display name, used in the pair picker. */
    fun nativeName(): String = when (this) {
        AR -> "العربية"
        EN -> "English"
        PT -> "Português"
    }
}

/**
 * The user picks ONE pair, once (e.g. Arabic <-> Portuguese). Each turn the
 * app auto-detects which of the two is spoken and translates to the other —
 * no per-sentence direction button. Implementation: two parallel Live
 * Translate sessions, one per target language; with echoTargetLanguage=false
 * the session whose target matches the spoken language stays silent, so
 * only the right one speaks.
 */
enum class LangPair(val first: Lang, val second: Lang) {
    AR_PT(Lang.AR, Lang.PT),
    AR_EN(Lang.AR, Lang.EN),
    EN_PT(Lang.EN, Lang.PT);

    fun contains(lang: Lang): Boolean = lang == first || lang == second
    fun other(lang: Lang): Lang = if (lang == first) second else first
    fun label(): String = "${first.nativeName()} ⇄ ${second.nativeName()}"
}

/** One translated turn, for history. Direction is fixed per turn. */
enum class Direction(val source: Lang, val target: Lang) {
    PT_TO_AR(Lang.PT, Lang.AR),
    AR_TO_PT(Lang.AR, Lang.PT),
    PT_TO_EN(Lang.PT, Lang.EN),
    EN_TO_PT(Lang.EN, Lang.PT),
    AR_TO_EN(Lang.AR, Lang.EN),
    EN_TO_AR(Lang.EN, Lang.AR);

    companion object {
        fun of(source: Lang, target: Lang): Direction =
            entries.first { it.source == source && it.target == target }
    }
}

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val direction: Direction,
    val sourceText: String,
    val translatedText: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

enum class SessionState {
    IDLE, CONNECTING, LIVE, RECONNECTING, ERROR
}

data class TranslatorUiState(
    val sessionState: SessionState = SessionState.IDLE,
    val pair: LangPair = LangPair.AR_PT,
    val isListening: Boolean = false,
    val audioLevel: Float = 0f, // 0..1 mic level for the meter
    val elapsedSeconds: Long = 0L,
    val liveSourceText: String = "",
    val liveTranslatedText: String = "",
    val history: List<ChatMessage> = emptyList(),
    val errorMessage: String? = null, // plain language, user-facing
    val hasApiKey: Boolean = false,
    val uiLang: String = "ar" // "ar" | "en" | "pt"
)
