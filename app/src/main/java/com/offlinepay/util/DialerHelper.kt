package com.offlinepay.util

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.offlinepay.R

/**
 * Shared helper for clipboard copy and offline USSD call handoff.
 */
object DialerHelper {

    /**
     * Checks whether runtime `CALL_PHONE` permission is granted.
     */
    fun hasCallPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Copies [text] to the system clipboard, optionally showing a confirmation toast.
     */
    fun copyToClipboard(
        context: Context,
        label: String,
        text: String,
        showToast: Boolean = false
    ) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = ClipData.newPlainText(label, text)
        clipboard?.setPrimaryClip(clip)
        if (showToast) {
            Toast.makeText(
                context,
                context.getString(R.string.copied_to_clipboard),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    /**
     * Launches the USSD code directly via `Intent.ACTION_CALL` when `CALL_PHONE`
     * is granted and [forceDial] is false, or opens the Phone dialer via `Intent.ACTION_DIAL`.
     */
    fun launchUssdCall(context: Context, telUri: String, forceDial: Boolean = false) {
        val action = if (!forceDial && hasCallPermission(context)) {
            Intent.ACTION_CALL
        } else {
            Intent.ACTION_DIAL
        }
        val intent = Intent(action, Uri.parse(telUri)).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }
}

