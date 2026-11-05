package com.offlinepay.util

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import java.util.Locale

object LocaleHelper {

    /**
     * Applies the selected language code ("SYSTEM", "en", "hi", "te") to the application context.
     */
    fun applyLocale(context: Context, languageCode: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            if (localeManager != null) {
                if (languageCode == "SYSTEM") {
                    localeManager.applicationLocales = LocaleList.getEmptyLocaleList()
                } else {
                    localeManager.applicationLocales = LocaleList.forLanguageTags(languageCode)
                }
                return
            }
        }

        // Fallback for API < 33
        val targetLocale = if (languageCode == "SYSTEM") {
            Resources.getSystem().configuration.locales[0] ?: Locale.getDefault()
        } else {
            Locale(languageCode)
        }
        Locale.setDefault(targetLocale)

        val config = Configuration(context.resources.configuration)
        config.setLocale(targetLocale)
        @Suppress("DEPRECATION")
        context.resources.updateConfiguration(config, context.resources.displayMetrics)
    }
}

