package com.yesmin.ai.gemini

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.yesmin.ai.R
import com.yesmin.ai.commands.ActionCategory
import com.yesmin.ai.commands.AssistantIntentResponse
import com.yesmin.ai.memory.MemoryEntity
import com.yesmin.ai.settings.SecureSettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class GeminiRepository(
    private val context: Context,
    private val settingsRepository: SecureSettingsRepository
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val modelName = "gemini-4-hydrogen"

    fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun generateAssistantResponse(
        userText: String,
        memories: List<MemoryEntity>,
        pendingSummary: String?,
        liveCallMode: Boolean
    ): Result<AssistantIntentResponse> = withContext(Dispatchers.IO) {
        if (!isNetworkAvailable()) {
            return@withContext Result.failure(
                IllegalStateException(context.getString(R.string.err_no_internet))
            )
        }

        val apiKey = settingsRepository.getGeminiApiKey()
        if (apiKey.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException(context.getString(R.string.err_gemini_unavailable))
            )
        }

        val memoryBlock = if (memories.isEmpty()) {
            "No saved memories."
        } else {
            memories.joinToString("\n") { "- [${it.category}] ${it.content}" }
        }

        val systemInstruction = """
            You are YESMIN, a futuristic JARVIS-inspired Android personal AI voice assistant.
            Respond concisely in the user's language (English, Hindi, or natural Hinglish), addressing the user respectfully as "Sir" when natural.
            ${if (liveCallMode) "Live Call Mode is active: reply in 1-2 short natural sentences." else ""}
            Saved Memories:
            $memoryBlock
            ${if (pendingSummary != null) "Pending confirmation: $pendingSummary" else ""}
            Classify actionCategory strictly as one of:
            CHAT, OPEN_APP, CALL_CONTACT, SEND_MESSAGE, PLAY_YOUTUBE, CAMERA, IMAGE_ANALYSIS, MEMORY, SETTINGS, SYSTEM_ACTION.
        """.trimIndent()

        val schema = JSONObject().apply {
            put("type", "OBJECT")
            put("properties", JSONObject().apply {
                put("reply", JSONObject().put("type", "STRING"))
                put("actionCategory", JSONObject().put("type", "STRING"))
                put("appName", JSONObject().put("type", "STRING"))
                put("contactName", JSONObject().put("type", "STRING"))
                put("messageText", JSONObject().put("type", "STRING"))
                put("youtubeQuery", JSONObject().put("type", "STRING"))
                put("requiresConfirmation", JSONObject().put("type", "BOOLEAN"))
                put("confirmationDecision", JSONObject().put("type", "STRING"))
                put("memoryFact", JSONObject().put("type", "STRING"))
                put("memoryCategory", JSONObject().put("type", "STRING"))
            })
            put("required", JSONArray().put("reply").put("actionCategory"))
        }

        val bodyJson = JSONObject().apply {
            put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemInstruction))))
            put("contents", JSONArray().put(
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", userText)))
            ))
            put("generationConfig", JSONObject().apply {
                put("responseMimeType", "application/json")
                put("responseSchema", schema)
            })
        }

        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent")
            .addHeader("x-goog-api-key", apiKey)
            .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException(context.getString(R.string.err_gemini_unavailable))
                }
                val rawBody = response.body?.string().orEmpty()
                val root = JSONObject(rawBody)
                val text = root
                    .getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")

                val parsed = JSONObject(text)
                val catStr = parsed.optString("actionCategory", "CHAT")
                val category = ActionCategory.entries.find { it.name == catStr } ?: ActionCategory.CHAT

                AssistantIntentResponse(
                    reply = parsed.optString("reply", "Sir, samajh gaya."),
                    actionCategory = category,
                    appName = parsed.optString("appName").takeIf { it.isNotBlank() },
                    contactName = parsed.optString("contactName").takeIf { it.isNotBlank() },
                    messageText = parsed.optString("messageText").takeIf { it.isNotBlank() },
                    youtubeQuery = parsed.optString("youtubeQuery").takeIf { it.isNotBlank() },
                    requiresConfirmation = parsed.optBoolean("requiresConfirmation", false),
                    confirmationDecision = parsed.optString("confirmationDecision", "NONE"),
                    memoryFact = parsed.optString("memoryFact").takeIf { it.isNotBlank() },
                    memoryCategory = parsed.optString("memoryCategory", "Fact")
                )
            }
        }.recoverCatching {
            throw IllegalStateException(context.getString(R.string.err_gemini_unavailable))
        }
    }

    suspend fun analyzeImageBase64(
        base64Image: String,
        mimeType: String,
        question: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!isNetworkAvailable()) {
            return@withContext Result.failure(
                IllegalStateException(context.getString(R.string.err_no_internet))
            )
        }
        val apiKey = settingsRepository.getGeminiApiKey()
        if (apiKey.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException(context.getString(R.string.err_gemini_unavailable))
            )
        }

        val parts = JSONArray().apply {
            put(JSONObject().put("inlineData", JSONObject().apply {
                put("mimeType", mimeType)
                put("data", base64Image)
            }))
            put(JSONObject().put("text", "$question\nRespond accurately as YESMIN, addressing the user respectfully as Sir."))
        }

        val bodyJson = JSONObject().apply {
            put("contents", JSONArray().put(JSONObject().put("parts", parts)))
        }

        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent")
            .addHeader("x-goog-api-key", apiKey)
            .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException(context.getString(R.string.err_gemini_unavailable))
                }
                val root = JSONObject(response.body?.string().orEmpty())
                root.getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
            }
        }.recoverCatching {
            throw IllegalStateException(context.getString(R.string.err_gemini_unavailable))
        }
    }
}
