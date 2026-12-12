package com.yesmin.ai.livecall

import com.yesmin.ai.commands.CommandRouter
import com.yesmin.ai.commands.PendingConfirmation
import com.yesmin.ai.elevenlabs.ElevenLabsTtsManager
import com.yesmin.ai.gemini.GeminiRepository
import com.yesmin.ai.memory.MemoryRepository
import com.yesmin.ai.voice.SpeechRecognizerManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

enum class AssistantUiState {
    IDLE, LISTENING, THINKING, SPEAKING
}

data class ConversationEntry(
    val id: Long = System.nanoTime(),
    val isUser: Boolean,
    val text: String,
    val actionBadge: String? = null
)

class LiveCallCoordinator(
    private val scope: CoroutineScope,
    private val sttManager: SpeechRecognizerManager,
    private val geminiRepository: GeminiRepository,
    private val ttsManager: ElevenLabsTtsManager,
    private val memoryRepository: MemoryRepository,
    private val commandRouter: CommandRouter
) {
    private val _state = MutableStateFlow(AssistantUiState.IDLE)
    val state: StateFlow<AssistantUiState> = _state

    private val _messages = MutableStateFlow<List<ConversationEntry>>(emptyList())
    val messages: StateFlow<List<ConversationEntry>> = _messages

    private val _liveCallActive = MutableStateFlow(false)
    val liveCallActive: StateFlow<Boolean> = _liveCallActive

    private var continuousConversation = true
    private var pendingConfirmation: PendingConfirmation? = null
    private var activeSpeechJob: Job? = null

    init {
        sttManager.onResult = { transcript ->
            handleUserUtterance(transcript)
        }
        sttManager.onErrorMessage = { err ->
            appendSystemMessage(err)
            _state.value = AssistantUiState.IDLE
        }
    }

    fun startListeningLoop(liveCall: Boolean = false) {
        _liveCallActive.value = liveCall
        continuousConversation = true
        _state.value = AssistantUiState.LISTENING
        sttManager.startListening(continuous = true)
    }

    fun stopAll() {
        continuousConversation = false
        _liveCallActive.value = false
        activeSpeechJob?.cancel()
        ttsManager.stop()
        sttManager.stopListening()
        _state.value = AssistantUiState.IDLE
    }

    fun stopSpeakingOnly() {
        activeSpeechJob?.cancel()
        ttsManager.stop()
        if (continuousConversation) {
            _state.value = AssistantUiState.LISTENING
            sttManager.startListening(continuous = true)
        } else {
            _state.value = AssistantUiState.IDLE
        }
    }

    fun handleUserUtterance(text: String) {
        if (text.isBlank()) return
        sttManager.stopListening()
        _messages.value = _messages.value + ConversationEntry(isUser = true, text = text)
        _state.value = AssistantUiState.THINKING

        activeSpeechJob = scope.launch {
            val memories = memoryRepository.getActiveMemories()
            val result = geminiRepository.generateAssistantResponse(
                userText = text,
                memories = memories,
                pendingSummary = pendingConfirmation?.summary,
                liveCallMode = _liveCallActive.value
            )

            result.onSuccess { intent ->
                val outcome = commandRouter.route(intent, pendingConfirmation)
                pendingConfirmation = outcome.pendingConfirmation

                _messages.value = _messages.value + ConversationEntry(
                    isUser = false,
                    text = intent.reply,
                    actionBadge = intent.actionCategory.name
                )

                _state.value = AssistantUiState.SPEAKING
                val ttsRes = ttsManager.speak(intent.reply)
                ttsRes.onFailure { err ->
                    appendSystemMessage(err.message ?: "Sir, voice service temporarily unavailable hai.")
                }

                if (continuousConversation) {
                    _state.value = AssistantUiState.LISTENING
                    sttManager.startListening(continuous = true)
                } else {
                    _state.value = AssistantUiState.IDLE
                }
            }.onFailure { err ->
                val errMsg = err.message ?: "Sir, Gemini se response nahi aa raha."
                appendSystemMessage(errMsg)
                _state.value = AssistantUiState.IDLE
            }
        }
    }

    private fun appendSystemMessage(msg: String) {
        _messages.value = _messages.value + ConversationEntry(isUser = false, text = msg)
    }
}
