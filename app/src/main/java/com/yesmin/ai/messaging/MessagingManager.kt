package com.yesmin.ai.messaging

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URLEncoder

/**
 * Dispatches messages strictly through official WhatsApp Intents after user confirmation.
 * Never bypasses Android permissions or sends messages silently in the background.
 */
class MessagingManager(private val context: Context) {

    fun openWhatsAppComposer(phoneNumber: String?, message: String): String {
        val encoded = URLEncoder.encode(message, "UTF-8")
        val cleanPhone = phoneNumber?.replace(Regex("[^\\d]"), "").orEmpty()

        val uri = if (cleanPhone.isNotEmpty()) {
            Uri.parse("https://wa.me/$cleanPhone?text=$encoded")
        } else {
            Uri.parse("https://wa.me/?text=$encoded")
        }

        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return try {
            context.startActivity(intent)
            "Opened WhatsApp with prepared message."
        } catch (_: Exception) {
            "WhatsApp is not installed on this device."
        }
    }
}
