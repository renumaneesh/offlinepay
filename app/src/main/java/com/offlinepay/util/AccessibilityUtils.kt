package com.offlinepay.util

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.text.TextUtils
import com.offlinepay.service.UssdAutoFillService

/**
 * Helpers for querying and requesting Android Accessibility Service status.
 */
object AccessibilityUtils {

    /**
     * Checks whether [UssdAutoFillService] is currently enabled by the user in system settings.
     */
    fun isAutoFillServiceEnabled(context: Context): Boolean {
        return isAccessibilityServiceEnabled(context, UssdAutoFillService::class.java)
    }

    /**
     * Checks if a specific AccessibilityService class is enabled.
     */
    fun isAccessibilityServiceEnabled(
        context: Context,
        serviceClass: Class<out AccessibilityService>
    ): Boolean {
        val expectedComponent = ComponentName(context, serviceClass)
        val enabledServicesSetting = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val colonSplitter = TextUtils.SimpleStringSplitter(':')
        colonSplitter.setString(enabledServicesSetting)

        while (colonSplitter.hasNext()) {
            val componentNameString = colonSplitter.next()
            val enabledComponent = ComponentName.unflattenFromString(componentNameString)
            if (enabledComponent != null && enabledComponent == expectedComponent) {
                return true
            }
        }
        return false
    }

    /**
     * Opens system Accessibility Settings so the user can enable OfflinePay.
     */
    fun openAccessibilitySettings(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }

    /**
     * Opens App Info settings (required for Android 13+ sideloaded APKs to allow Restricted Settings:
     * App Info -> 3 dots menu -> "Allow restricted settings").
     */
    fun openAppDetailsSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }
}

