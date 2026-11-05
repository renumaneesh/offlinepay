package com.offlinepay.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "offlinepay_preferences")

enum class SimPreference(val displayNameRes: String) {
    ALWAYS_ASK("Always Ask (System Default)"),
    SIM_1("SIM 1"),
    SIM_2("SIM 2")
}

data class UserPreferences(
    val preferredSim: SimPreference = SimPreference.ALWAYS_ASK,
    val languageCode: String = "SYSTEM" // "SYSTEM", "en", "hi", "te"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val PREFERRED_SIM = stringPreferencesKey("preferred_sim")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
    }

    val userPreferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { preferences ->
        val simName = preferences[Keys.PREFERRED_SIM] ?: SimPreference.ALWAYS_ASK.name
        val simPref = try {
            SimPreference.valueOf(simName)
        } catch (_: Exception) {
            SimPreference.ALWAYS_ASK
        }
        val lang = preferences[Keys.LANGUAGE_CODE] ?: "SYSTEM"
        UserPreferences(preferredSim = simPref, languageCode = lang)
    }

    suspend fun setPreferredSim(sim: SimPreference) {
        context.dataStore.edit { preferences ->
            preferences[Keys.PREFERRED_SIM] = sim.name
        }
    }

    suspend fun setLanguage(languageCode: String) {
        context.dataStore.edit { preferences ->
            preferences[Keys.LANGUAGE_CODE] = languageCode
        }
    }
}

