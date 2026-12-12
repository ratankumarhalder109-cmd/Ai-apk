package com.yesmin.ai.calling

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat

class PhoneCallManager(private val context: Context) {

    fun placeCall(phoneNumber: String): String {
        val cleanNumber = phoneNumber.trim()
        if (cleanNumber.isEmpty()) return "Invalid phone number."

        val hasCallPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        val action = if (hasCallPermission) Intent.ACTION_CALL else Intent.ACTION_DIAL
        val intent = Intent(action, Uri.parse("tel:$cleanNumber")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)

        return if (hasCallPermission) {
            "Calling $cleanNumber"
        } else {
            "CALL_PHONE permission not granted; opened Dialer for $cleanNumber"
        }
    }
}
