package app.wisecloud.livetranslate

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * API key storage.
 *
 * HARD RULE: the key is NEVER hardcoded, NEVER in git, NEVER pasted in chat.
 * Magdy types it once on his own phone, in the app's Settings screen.
 * It lives only here, in EncryptedSharedPreferences on the device.
 */
class SettingsStore(context: Context) {

    companion object {
        const val KEY_API_KEY = "api_key"
        const val KEY_PT_VARIANT = "pt_variant" // "pt-BR" (default) or "pt-PT"
        const val KEY_ECHO_TARGET = "echo_target" // echo speech already in target lang
        const val KEY_PLAYBACK = "playback" // play translated audio out loud
        const val KEY_UI_LANG = "ui_lang" // "ar" (default) | "en" | "pt"
        const val DEFAULT_PT_VARIANT = "pt-BR"
    }

    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val prefs: SharedPreferences = EncryptedSharedPreferences.create(
        context,
        "live_translator_settings",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    var apiKey: String
        get() = prefs.getString(KEY_API_KEY, "") ?: ""
        set(value) { prefs.edit().putString(KEY_API_KEY, value.trim()).apply() }

    val hasApiKey: Boolean get() = apiKey.isNotBlank()

    var ptVariant: String
        get() = prefs.getString(KEY_PT_VARIANT, DEFAULT_PT_VARIANT) ?: DEFAULT_PT_VARIANT
        set(value) { prefs.edit().putString(KEY_PT_VARIANT, value).apply() }

    var echoTargetLanguage: Boolean
        get() = prefs.getBoolean(KEY_ECHO_TARGET, false)
        set(value) { prefs.edit().putBoolean(KEY_ECHO_TARGET, value).apply() }

    var uiLang: String
        get() = prefs.getString(KEY_UI_LANG, "ar") ?: "ar"
        set(value) { prefs.edit().putString(KEY_UI_LANG, value).apply() }

    var playbackEnabled: Boolean
        get() = prefs.getBoolean(KEY_PLAYBACK, true)
        set(value) { prefs.edit().putBoolean(KEY_PLAYBACK, value).apply() }

    fun clearApiKey() {
        prefs.edit().remove(KEY_API_KEY).apply()
    }
}
