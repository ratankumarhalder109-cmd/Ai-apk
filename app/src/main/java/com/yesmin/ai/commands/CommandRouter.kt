package com.yesmin.ai.commands

import com.yesmin.ai.actions.AndroidActionExecutor
import com.yesmin.ai.calling.PhoneCallManager
import com.yesmin.ai.contacts.ContactsRepository
import com.yesmin.ai.memory.MemoryRepository
import com.yesmin.ai.messaging.MessagingManager
import com.yesmin.ai.youtube.YouTubeController

class CommandRouter(
    private val contactsRepository: ContactsRepository,
    private val actionExecutor: AndroidActionExecutor,
    private val phoneCallManager: PhoneCallManager,
    private val messagingManager: MessagingManager,
    private val youTubeController: YouTubeController,
    private val memoryRepository: MemoryRepository
) {
    suspend fun route(
        intent: AssistantIntentResponse,
        currentPending: PendingConfirmation?
    ): CommandExecutionOutcome {
        intent.memoryFact?.let { fact ->
            memoryRepository.saveFact(intent.memoryCategory, fact)
        }

        if (currentPending != null && intent.actionCategory == ActionCategory.SYSTEM_ACTION) {
            return when (intent.confirmationDecision.uppercase()) {
                "CONFIRMED" -> executeConfirmed(currentPending)
                "CANCELLED" -> CommandExecutionOutcome(
                    statusMessage = "Action cancelled.",
                    pendingConfirmation = null
                )
                else -> CommandExecutionOutcome(pendingConfirmation = currentPending)
            }
        }

        return when (intent.actionCategory) {
            ActionCategory.OPEN_APP -> {
                val app = intent.appName.orEmpty()
                val launched = actionExecutor.openAppByName(app)
                CommandExecutionOutcome(
                    statusMessage = if (launched) "Opening $app" else "$app is not installed."
                )
            }

            ActionCategory.PLAY_YOUTUBE -> {
                val query = intent.youtubeQuery ?: intent.appName.orEmpty()
                youTubeController.searchAndPlay(query)
                CommandExecutionOutcome(statusMessage = "Searching YouTube: $query")
            }

            ActionCategory.CALL_CONTACT -> {
                val contactName = intent.contactName.orEmpty()
                val contact = contactsRepository.findContactByName(contactName)
                if (contact == null) {
                    CommandExecutionOutcome(
                        statusMessage = "Contact $contactName not found or READ_CONTACTS permission missing."
                    )
                } else {
                    CommandExecutionOutcome(
                        pendingConfirmation = PendingConfirmation.PhoneCall(
                            contactName = contact.name,
                            phoneNumber = contact.phoneNumber
                        )
                    )
                }
            }

            ActionCategory.SEND_MESSAGE -> {
                val contactName = intent.contactName.orEmpty()
                val msg = intent.messageText.orEmpty()
                val contact = contactsRepository.findContactByName(contactName)
                CommandExecutionOutcome(
                    pendingConfirmation = PendingConfirmation.WhatsAppMessage(
                        contactName = contact?.name ?: contactName,
                        phoneNumber = contact?.phoneNumber,
                        messageText = msg
                    )
                )
            }

            ActionCategory.CAMERA -> CommandExecutionOutcome(openVisionCamera = true)
            ActionCategory.IMAGE_ANALYSIS -> CommandExecutionOutcome(openImageAnalysis = true)
            ActionCategory.SETTINGS -> CommandExecutionOutcome(openSettings = true)
            ActionCategory.CHAT, ActionCategory.MEMORY, ActionCategory.SYSTEM_ACTION ->
                CommandExecutionOutcome()
        }
    }

    private fun executeConfirmed(pending: PendingConfirmation): CommandExecutionOutcome =
        when (pending) {
            is PendingConfirmation.PhoneCall -> {
                val result = phoneCallManager.placeCall(pending.phoneNumber)
                CommandExecutionOutcome(statusMessage = result, pendingConfirmation = null)
            }
            is PendingConfirmation.WhatsAppMessage -> {
                val result = messagingManager.openWhatsAppComposer(
                    phoneNumber = pending.phoneNumber,
                    message = pending.messageText
                )
                CommandExecutionOutcome(statusMessage = result, pendingConfirmation = null)
            }
        }
}
