package com.yesmin.ai.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import com.yesmin.ai.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

class SpeechRecognizerManager(private val context: Context) {

    private var speechRecognizer: SpeechRecognizer? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var continuousMode = false
    private var isListeningInternal = false

    private val _rmsDb = MutableStateFlow(0f)
    val rmsDb: StateFlow<Float> = _rmsDb

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText

    var onResult: ((String) -> Unit)? = null
    var onErrorMessage: ((String) -> Unit)? = null
    var onListeningStateChanged: ((Boolean) -> Unit)? = null

    fun hasMicrophonePermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

    fun startListening(continuous: Boolean = true) {
        continuousMode = continuous
        if (!hasMicrophonePermission()) {
            onErrorMessage?.invoke(context.getString(R.string.err_mic_permission))
            return
        }

        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                onErrorMessage?.invoke("Speech recognition service is unavailable on this device.")
                return@post
            }

            if (speechRecognizer == null) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                    setRecognitionListener(createListener())
                }
            }

            if (isListeningInternal) return@post

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }

            isListeningInternal = true
            onListeningStateChanged?.invoke(true)
            speechRecognizer?.startListening(intent)
        }
    }

    fun stopListening() {
        continuousMode = false
        mainHandler.post {
            isListeningInternal = false
            _rmsDb.value = 0f
            _partialText.value = ""
            onListeningStateChanged?.invoke(false)
            speechRecognizer?.stopListening()
        }
    }

    fun destroy() {
        mainHandler.post {
            continuousMode = false
            isListeningInternal = false
            speechRecognizer?.destroy()
            speechRecognizer = null
        }
    }

    private fun createListener() = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {
            _rmsDb.value = rmsdB.coerceIn(0f, 12f) / 12f
        }
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {
            isListeningInternal = false
            _rmsDb.value = 0f
        }
        override fun onError(error: Int) {
            isListeningInternal = false
            _rmsDb.value = 0f
            onListeningStateChanged?.invoke(false)
            val shouldRestart = continuousMode && (
                error == SpeechRecognizer.ERROR_NO_MATCH ||
                    error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                )
            if (shouldRestart) {
                mainHandler.postDelayed({ startListening(continuous = true) }, 300)
            } else if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                onErrorMessage?.invoke(context.getString(R.string.err_mic_permission))
            }
        }
        override fun onResults(results: Bundle?) {
            isListeningInternal = false
            _partialText.value = ""
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val transcript = matches?.firstOrNull()?.trim().orEmpty()
            if (transcript.isNotEmpty()) {
                onResult?.invoke(transcript)
            } else if (continuousMode) {
                mainHandler.postDelayed({ startListening(continuous = true) }, 250)
            }
        }
        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                .orEmpty()
            _partialText.value = partial
        }
        override fun onEvent(eventType: Int, params: Bundle?) {}
    }
}
