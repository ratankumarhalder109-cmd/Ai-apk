package com.yesmin.ai.elevenlabs

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import com.yesmin.ai.R
import com.yesmin.ai.settings.SecureSettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

class ElevenLabsTtsManager(
    private val context: Context,
    private val settingsRepository: SecureSettingsRepository
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private var mediaPlayer: MediaPlayer? = null

    suspend fun speak(text: String): Result<Unit> {
        val apiKey = settingsRepository.getElevenLabsApiKey()
        val voiceId = settingsRepository.getElevenLabsVoiceId()

        if (apiKey.isEmpty() || text.isBlank()) {
            return Result.failure(
                IllegalStateException(context.getString(R.string.err_elevenlabs_unavailable))
            )
        }

        val audioFileResult = withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject().apply {
                    put("text", text)
                    put("model_id", "eleven_multilingual_v2")
                    put("voice_settings", JSONObject().apply {
                        put("stability", 0.52)
                        put("similarity_boost", 0.78)
                    })
                }

                val request = Request.Builder()
                    .url("https://api.elevenlabs.io/v1/text-to-speech/$voiceId")
                    .addHeader("xi-api-key", apiKey)
                    .addHeader("Accept", "audio/mpeg")
                    .post(payload.toString().toRequestBody("application/json".toMediaType()))
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException(
                            context.getString(R.string.err_elevenlabs_unavailable)
                        )
                    }
                    val bytes = response.body?.bytes()
                        ?: throw IllegalStateException(
                            context.getString(R.string.err_elevenlabs_unavailable)
                        )
                    val tempFile = File.createTempFile("yesmin_tts_", ".mp3", context.cacheDir)
                    tempFile.writeBytes(bytes)
                    tempFile
                }
            }
        }

        val file = audioFileResult.getOrElse {
            return Result.failure(
                IllegalStateException(context.getString(R.string.err_elevenlabs_unavailable))
            )
        }

        return playFile(file)
    }

    private suspend fun playFile(file: File): Result<Unit> =
        suspendCancellableCoroutine { continuation ->
            stop()
            try {
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .setUsage(AudioAttributes.USAGE_ASSISTANT)
                            .build()
                    )
                    setDataSource(file.absolutePath)
                    setOnCompletionListener {
                        it.release()
                        mediaPlayer = null
                        file.delete()
                        if (continuation.isActive) continuation.resume(Result.success(Unit))
                    }
                    setOnErrorListener { mp, _, _ ->
                        mp.release()
                        mediaPlayer = null
                        file.delete()
                        if (continuation.isActive) {
                            continuation.resume(
                                Result.failure(
                                    IllegalStateException(
                                        context.getString(R.string.err_elevenlabs_unavailable)
                                    )
                                )
                            )
                        }
                        true
                    }
                    prepare()
                    start()
                }
                mediaPlayer = player

                continuation.invokeOnCancellation {
                    stop()
                    file.delete()
                }
            } catch (_: Exception) {
                file.delete()
                if (continuation.isActive) {
                    continuation.resume(
                        Result.failure(
                            IllegalStateException(
                                context.getString(R.string.err_elevenlabs_unavailable)
                            )
                        )
                    )
                }
            }
        }

    fun stop() {
        mediaPlayer?.let { player ->
            try {
                if (player.isPlaying) player.stop()
                player.release()
            } catch (_: Exception) {
            }
        }
        mediaPlayer = null
    }
}
