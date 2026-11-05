package com.offlinepay.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.offlinepay.R
import com.offlinepay.ui.MainActivity

/**
 * Posts high-priority offline status bar notifications to assist the user
 * with payee details and step numbers while the telecom USSD dialog is open.
 */
object PaymentNotificationHelper {

    private const val CHANNEL_ID = "offlinepay_ussd_channel"
    private const val CHANNEL_NAME = "Offline Payment Guide"
    private const val NOTIFICATION_ID = 9901

    private fun ensureChannelCreated(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Shows step-by-step payment instructions during offline USSD calls"
                enableVibration(true)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.createNotificationChannel(channel)
        }
    }

    /**
     * Shows a status bar notification with the payment plan details.
     */
    fun showPaymentGuide(
        context: Context,
        plan: UssdExecutionPlan,
        payeeName: String,
        amount: Double
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasPermission) return
        }

        ensureChannelCreated(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val formattedAmt = UssdMmiBuilder.formatAmountForMmi(amount)
        val title = "OfflinePay: ₹$formattedAmt to $payeeName"

        val bodyText = if (plan.isDirectMmi) {
            "Dialing direct MMI (${plan.dialString}). Check phone screen and enter UPI PIN."
        } else {
            "Step: 1 (Send Money) → 3 (UPI ID) → Paste '${plan.targetIdentifier}' → Enter ₹$formattedAmt → PIN"
        }

        val bigText = buildString {
            appendLine(bodyText)
            appendLine()
            for ((idx, step) in plan.stepDescriptions.withIndex()) {
                appendLine("${idx + 1}. $step")
            }
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build())
        } catch (_: SecurityException) {
            // Ignored if notification permissions not granted
        }
    }

    /**
     * Clears the payment guide notification.
     */
    fun clearNotification(context: Context) {
        try {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        } catch (_: Exception) {
            // Ignored
        }
    }
}

