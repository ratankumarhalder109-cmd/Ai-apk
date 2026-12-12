package com.yesmin.ai.commands

enum class ActionCategory {
    CHAT,
    OPEN_APP,
    CALL_CONTACT,
    SEND_MESSAGE,
    PLAY_YOUTUBE,
    CAMERA,
    IMAGE_ANALYSIS,
    MEMORY,
    SETTINGS,
    SYSTEM_ACTION
}

data class AssistantIntentResponse(
    val reply: String,
    val actionCategory: ActionCategory,
    val appName: String? = null,
    val contactName: String? = null,
    val messageText: String? = null,
    val youtubeQuery: String? = null,
    val requiresConfirmation: Boolean = false,
    val confirmationDecision: String = "NONE",
    val memoryFact: String? = null,
    val memoryCategory: String = "Fact"
)

sealed class PendingConfirmation {
    abstract val summary: String

    data class PhoneCall(
        val contactName: String,
        val phoneNumber: String,
        override val summary: String = "Call $contactName ($phoneNumber)"
    ) : PendingConfirmation()

    data class WhatsAppMessage(
        val contactName: String,
        val phoneNumber: String?,
        val messageText: String,
        override val summary: String = "WhatsApp $contactName: $messageText"
    ) : PendingConfirmation()
}

data class CommandExecutionOutcome(
    val statusMessage: String? = null,
    val pendingConfirmation: PendingConfirmation? = null,
    val openVisionCamera: Boolean = false,
    val openImageAnalysis: Boolean = false,
    val openSettings: Boolean = false
)
