package com.yesmin.ai.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Stores Gemini credentials and ElevenLabs credentials in completely separate
 * EncryptedSharedPreferences vaults. API keys are never hardcoded or logged.
 */
class SecureSettingsRepository(context: Context) {

    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val geminiPrefs: SharedPreferences = EncryptedSharedPreferences.create(
        context,
        "yesmin_gemini_secure_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    private val elevenLabsPrefs: SharedPreferences = EncryptedSharedPreferences.create(
        context,
        "yesmin_elevenlabs_secure_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    private val appPrefs: SharedPreferences =
        context.getSharedPreferences("yesmin_app_preferences", Context.MODE_PRIVATE)

    fun getGeminiApiKey(): String =
        geminiPrefs.getString(KEY_GEMINI_API, "")?.trim().orEmpty()

    fun saveGeminiApiKey(apiKey: String) {
        geminiPrefs.edit().putString(KEY_GEMINI_API, apiKey.trim()).apply()
    }

    fun getElevenLabsApiKey(): String =
        elevenLabsPrefs.getString(KEY_ELEVENLABS_API, "")?.trim().orEmpty()

    fun getElevenLabsVoiceId(): String =
        elevenLabsPrefs.getString(KEY_ELEVENLABS_VOICE_ID, DEFAULT_VOICE_ID)?.trim()
            .takeUnless { it.isNullOrEmpty() } ?: DEFAULT_VOICE_ID

    fun saveElevenLabsSettings(apiKey: String, voiceId: String) {
        elevenLabsPrefs.edit()
            .putString(KEY_ELEVENLABS_API, apiKey.trim())
            .putString(KEY_ELEVENLABS_VOICE_ID, voiceId.trim().ifEmpty { DEFAULT_VOICE_ID })
            .apply()
    }

    fun isMemoryEnabled(): Boolean = appPrefs.getBoolean(KEY_MEMORY_ENABLED, true)

    fun setMemoryEnabled(enabled: Boolean) {
        appPrefs.edit().putBoolean(KEY_MEMORY_ENABLED, enabled).apply()
    }

    companion object {
        private const val KEY_GEMINI_API = "gemini_api_key"
        private const val KEY_ELEVENLABS_API = "elevenlabs_api_key"
        private const val KEY_ELEVENLABS_VOICE_ID = "elevenlabs_voice_id"
        private const val KEY_MEMORY_ENABLED = "memory_enabled"
        const val DEFAULT_VOICE_ID = "21m00Tcm4TlvDq8ikWAM"
    }
}
