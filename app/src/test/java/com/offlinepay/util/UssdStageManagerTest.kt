package com.offlinepay.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class UssdStageManagerTest {

    @Before
    fun setUp() {
        UssdStageManager.clearAll()
    }

    @Test
    fun `stage saves payment parameters and marks injection false`() {
        val now = 1_000_000L
        UssdStageManager.stage("merchant@ybl", 150.0, "Lunch", currentTime = now)

        assertEquals("merchant@ybl", UssdStageManager.getStagedVpa(currentTime = now + 1000L))
        assertEquals(150.0, UssdStageManager.getStagedAmount(currentTime = now + 1000L)!!, 0.001)
        assertFalse(UssdStageManager.wasVpaInjected())
    }

    @Test
    fun `getStagedVpa returns null after 90s TTL expiration`() {
        val now = 1_000_000L
        UssdStageManager.stage("merchant@ybl", 150.0, currentTime = now)

        // 80 seconds later -> still valid
        assertEquals("merchant@ybl", UssdStageManager.getStagedVpa(currentTime = now + 80_000L))

        // 95 seconds later -> expired
        assertNull(UssdStageManager.getStagedVpa(currentTime = now + 95_000L))
        assertNull(UssdStageManager.getStagedAmount(currentTime = now + 95_000L))
    }

    @Test
    fun `markVpaInjected sets flag to true`() {
        UssdStageManager.stage("test@upi", 50.0)
        assertFalse(UssdStageManager.wasVpaInjected())

        UssdStageManager.markVpaInjected()
        assertTrue(UssdStageManager.wasVpaInjected())
    }

    @Test
    fun `captureRefId records reference and expires after 5 minutes`() {
        val now = 1_000_000L
        UssdStageManager.captureRefId("185848014510", currentTime = now)

        assertEquals("185848014510", UssdStageManager.getLastCapturedRefId(currentTime = now + 60_000L))

        // 6 minutes later -> expired
        assertNull(UssdStageManager.getLastCapturedRefId(currentTime = now + 360_000L))
    }

    @Test
    fun `clearAll purges both staged payment and captured ref id`() {
        UssdStageManager.stage("test@upi", 100.0)
        UssdStageManager.captureRefId("REF999")

        UssdStageManager.clearAll()
        assertNull(UssdStageManager.getStagedVpa())
        assertNull(UssdStageManager.getLastCapturedRefId())
    }
}

