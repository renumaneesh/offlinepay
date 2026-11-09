package com.offlinepay.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.offlinepay.util.SmsRefParser
import com.offlinepay.util.SmsVerificationManager

/**
 * Listens for incoming bank debit SMS notifications to automatically extract
 * the original NPCI / Bank reference ID (RefId/UTR) for the merchant proof screen.
 */
class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent?.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        try {
            val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
            for (sms in messages) {
                val body = sms?.displayMessageBody ?: continue
                val refId = SmsRefParser.extractRefId(body)
                if (refId != null) {
                    SmsVerificationManager.onRefIdDetected(refId)
                    break
                }
            }
        } catch (_: Exception) {
            // Guard against malformed vendor SMS PDUs
        }
    }
}

