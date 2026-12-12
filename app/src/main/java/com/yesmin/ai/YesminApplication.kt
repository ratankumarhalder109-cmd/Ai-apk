package com.yesmin.ai

import android.app.Application
import com.yesmin.ai.actions.AndroidActionExecutor
import com.yesmin.ai.calling.PhoneCallManager
import com.yesmin.ai.commands.CommandRouter
import com.yesmin.ai.contacts.ContactsRepository
import com.yesmin.ai.elevenlabs.ElevenLabsTtsManager
import com.yesmin.ai.gemini.GeminiRepository
import com.yesmin.ai.memory.MemoryRepository
import com.yesmin.ai.memory.YesminDatabase
import com.yesmin.ai.messaging.MessagingManager
import com.yesmin.ai.settings.SecureSettingsRepository
import com.yesmin.ai.youtube.YouTubeController

class YesminApplication : Application() {

    lateinit var settingsRepository: SecureSettingsRepository
        private set
    lateinit var memoryRepository: MemoryRepository
        private set
    lateinit var geminiRepository: GeminiRepository
        private set
    lateinit var elevenLabsTtsManager: ElevenLabsTtsManager
        private set
    lateinit var contactsRepository: ContactsRepository
        private set
    lateinit var actionExecutor: AndroidActionExecutor
        private set
    lateinit var phoneCallManager: PhoneCallManager
        private set
    lateinit var messagingManager: MessagingManager
        private set
    lateinit var youTubeController: YouTubeController
        private set
    lateinit var commandRouter: CommandRouter
        private set

    override fun onCreate() {
        super.onCreate()
        settingsRepository = SecureSettingsRepository(this)
        val database = YesminDatabase.getInstance(this)
        memoryRepository = MemoryRepository(database.memoryDao(), settingsRepository)
        geminiRepository = GeminiRepository(this, settingsRepository)
        elevenLabsTtsManager = ElevenLabsTtsManager(this, settingsRepository)
        contactsRepository = ContactsRepository(this)
        actionExecutor = AndroidActionExecutor(this)
        phoneCallManager = PhoneCallManager(this)
        messagingManager = MessagingManager(this)
        youTubeController = YouTubeController(this)
        commandRouter = CommandRouter(
            contactsRepository = contactsRepository,
            actionExecutor = actionExecutor,
            phoneCallManager = phoneCallManager,
            messagingManager = messagingManager,
            youTubeController = youTubeController,
            memoryRepository = memoryRepository
        )
    }
}
