package com.yesmin.ai.calling

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telecom.Call
import android.telecom.InCallService
import android.telecom.TelecomManager
import android.telecom.VideoProfile
import androidx.core.content.ContextCompat

/**
 * Architecture for the Incoming Call Assistant.
 * Platform limitation notice:
 * - On Android 10+, receiving InCallService callbacks requires the user to set YESMIN
 *   as the default Phone app (RoleManager.ROLE_DIALER).
 * - Programmatic call answering via TelecomManager.acceptRingingCall() requires
 *   ANSWER_PHONE_CALLS runtime permission on Android 8+.
 */
class YesminInCallService : InCallService() {

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        activeCall = call
        val number = call.details?.handle?.schemeSpecificPart ?: "Unknown"
        onIncomingCallerDetected?.invoke(number)
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        if (activeCall == call) activeCall = null
    }

    companion object {
        var activeCall: Call? = null
        var onIncomingCallerDetected: ((String) -> Unit)? = null

        fun isDefaultDialer(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = context.getSystemService(RoleManager::class.java)
                roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true
            } else {
                val telecom = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
                telecom.defaultDialerPackage == context.packageName
            }
        }

        fun answerActiveCallSafely(context: Context): Boolean {
            val call = activeCall
            if (call != null) {
                call.answer(VideoProfile.STATE_AUDIO_ONLY)
                return true
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val hasPerm = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ANSWER_PHONE_CALLS
                ) == PackageManager.PERMISSION_GRANTED
                if (hasPerm) {
                    val telecom =
                        context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
                    @Suppress("DEPRECATION")
                    telecom.acceptRingingCall()
                    return true
                }
            }
            return false
        }
    }
}
