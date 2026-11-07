package com.offlinepay.util

/**
 * Thread-safe singleton managing staged payment parameters for the USSD auto-fill service.
 *
 * When the user taps "Proceed to Pay", the target VPA and amount are staged here
 * with a time-to-live (TTL). When the system USSD dialog pops up from `com.android.phone`,
 * [com.offlinepay.service.UssdAutoFillService] reads the staged VPA, injects it into
 * the dialog's input box, and captures the transaction reference ID (RefId) upon success.
 */
object UssdStageManager {

    /** Staged data expires after 90 seconds to prevent accidental stale injections. */
    const val STAGE_TTL_MILLIS = 90_000L

    @Volatile
    private var stagedVpa: String? = null

    @Volatile
    private var stagedAmount: Double? = null

    @Volatile
    private var stagedNote: String? = null

    @Volatile
    private var stagedTimestamp: Long = 0L

    @Volatile
    private var vpaInjected: Boolean = false

    @Volatile
    private var lastCapturedRefId: String? = null

    @Volatile
    private var refIdTimestamp: Long = 0L

    /**
     * Stages a payment target before launching the system dialer.
     */
    @Synchronized
    fun stage(vpa: String, amount: Double, note: String? = null, currentTime: Long = System.currentTimeMillis()) {
        stagedVpa = vpa
        stagedAmount = amount
        stagedNote = note
        stagedTimestamp = currentTime
        vpaInjected = false
        lastCapturedRefId = null
    }

    /**
     * Retrieves the staged VPA if still within the TTL window.
     */
    @Synchronized
    fun getStagedVpa(currentTime: Long = System.currentTimeMillis()): String? {
        if (stagedVpa == null) return null
        if (currentTime - stagedTimestamp > STAGE_TTL_MILLIS) {
            clearStagedPayment()
            return null
        }
        return stagedVpa
    }

    /**
     * Retrieves the staged amount if still within TTL.
     */
    @Synchronized
    fun getStagedAmount(currentTime: Long = System.currentTimeMillis()): Double? {
        if (stagedAmount == null) return null
        if (currentTime - stagedTimestamp > STAGE_TTL_MILLIS) {
            clearStagedPayment()
            return null
        }
        return stagedAmount
    }

    /**
     * Marks that the staged VPA has been injected into the USSD input dialog,
     * preventing duplicate injections on subsequent window refresh events.
     */
    @Synchronized
    fun markVpaInjected() {
        vpaInjected = true
    }

    @Synchronized
    fun wasVpaInjected(): Boolean = vpaInjected

    /**
     * Captures a transaction reference ID extracted from the USSD completion screen.
     */
    @Synchronized
    fun captureRefId(refId: String, currentTime: Long = System.currentTimeMillis()) {
        lastCapturedRefId = refId
        refIdTimestamp = currentTime
    }

    /**
     * Returns the last captured RefId if recorded within the last 5 minutes.
     */
    @Synchronized
    fun getLastCapturedRefId(currentTime: Long = System.currentTimeMillis()): String? {
        if (lastCapturedRefId == null) return null
        if (currentTime - refIdTimestamp > 300_000L) {
            lastCapturedRefId = null
            return null
        }
        return lastCapturedRefId
    }

    /**
     * Clears only the active staged payment inputs.
     */
    @Synchronized
    fun clearStagedPayment() {
        stagedVpa = null
        stagedAmount = null
        stagedNote = null
        stagedTimestamp = 0L
        vpaInjected = false
    }

    /**
     * Clears all state including captured RefId.
     */
    @Synchronized
    fun clearAll() {
        clearStagedPayment()
        lastCapturedRefId = null
        refIdTimestamp = 0L
    }
}

