package com.yesmin.ai.network

import com.yesmin.ai.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

/**
 * Connects over HTTPS to your hosted AI Yesmin AI backend server.
 * API secrets remain strictly on the server and are never packaged inside the APK.
 */
class YesminBackendService(
    private val baseUrl: String = BuildConfig.BACKEND_BASE_URL
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    fun streamChat(
        message: String,
        language: String = "en",
        authToken: String? = null
    ): Flow<String> = flow {
        val body = JSONObject().apply {
            put("message", message)
            put("language", language)
        }

        val reqBuilder = Request.Builder()
            .url("$baseUrl/api/chat/stream")
            .post(body.toString().toRequestBody("application/json".toMediaType()))

        if (!authToken.isNullOrBlank()) {
            reqBuilder.addHeader("Authorization", "Bearer $authToken")
        }

        client.newCall(reqBuilder.build()).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Backend returned HTTP ${response.code}")
            }
            val stream = response.body?.byteStream() ?: return@use
            val reader = BufferedReader(InputStreamReader(stream))
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                val trimmed = line?.trim().orEmpty()
                if (trimmed.startsWith("data:")) {
                    val jsonStr = trimmed.removePrefix("data:").trim()
                    if (jsonStr.isNotEmpty()) {
                        val obj = JSONObject(jsonStr)
                        if (obj.has("error")) {
                            throw IllegalStateException(obj.getString("error"))
                        }
                        if (obj.has("text")) {
                            emit(obj.getString("text"))
                        }
                    }
                }
            }
        }
    }.flowOn(Dispatchers.IO)

    suspend fun analyzePdf(
        pdfBase64: String,
        fileName: String,
        question: String,
        language: String = "en"
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("pdfBase64", pdfBase64)
                put("fileName", fileName)
                put("question", question)
                put("language", language)
            }
            val request = Request.Builder()
                .url("$baseUrl/api/pdf/analyze")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(request).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                val json = JSONObject(text)
                if (!resp.isSuccessful) {
                    throw IllegalStateException(json.optString("error", "PDF analysis failed"))
                }
                json.getString("reply")
            }
        }
    }
}
