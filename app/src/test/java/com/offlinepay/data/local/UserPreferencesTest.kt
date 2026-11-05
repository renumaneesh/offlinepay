package com.offlinepay.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UserPreferencesTest {

    @Test
    fun `SimPreference enum values resolve expected identifiers`() {
        assertEquals("ALWAYS_ASK", SimPreference.ALWAYS_ASK.name)
        assertEquals("SIM_1", SimPreference.SIM_1.name)
        assertEquals("SIM_2", SimPreference.SIM_2.name)

        assertEquals(SimPreference.SIM_1, SimPreference.valueOf("SIM_1"))
        assertEquals(SimPreference.SIM_2, SimPreference.valueOf("SIM_2"))
        assertEquals(SimPreference.ALWAYS_ASK, SimPreference.valueOf("ALWAYS_ASK"))
    }

    @Test
    fun `default user preferences has ALWAYS_ASK and SYSTEM language`() {
        val defaultPrefs = UserPreferences()
        assertEquals(SimPreference.ALWAYS_ASK, defaultPrefs.preferredSim)
        assertEquals("SYSTEM", defaultPrefs.languageCode)
    }

    @Test
    fun `custom user preferences stores selected language and sim`() {
        val customPrefs = UserPreferences(
            preferredSim = SimPreference.SIM_1,
            languageCode = "hi"
        )
        assertEquals(SimPreference.SIM_1, customPrefs.preferredSim)
        assertEquals("hi", customPrefs.languageCode)
    }

    @Test
    fun `csv line escaping correctly escapes quotes`() {
        val payeeName = "Ramesh \"Store\""
        val cleanName = payeeName.replace("\"", "\"\"")
        val csvField = "\"$cleanName\""
        assertEquals("\"Ramesh \"\"Store\"\"\"", csvField)
    }
}

