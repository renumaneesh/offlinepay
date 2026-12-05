package com.offlinepay.util

import com.offlinepay.domain.model.PaymentTarget
import java.util.Locale

/**
 * Execution details for offline USSD payment handoff.
 *
 * @property dialString Plain human-readable MMI code (e.g. `*99*1*1*9876543210*150#` or `*99*1*3#`).
 * @property dialerUri Encoded tel URI for `Intent.ACTION_DIAL` (where `#` is `%23`).
 * @property isDirectMmi True if the phone can jump directly to confirmation without manual navigation.
 * @property targetIdentifier Mobile number or VPA string.
 * @property clipboardText The exact identifier copied to the system clipboard for the user.
 * @property stepDescriptions Human-readable steps to guide the user during the call.
 */
data class UssdExecutionPlan(
    val dialString: String,
    val dialerUri: String,
    val isDirectMmi: Boolean,
    val targetIdentifier: String,
    val clipboardText: String,
    val stepDescriptions: List<String>
)

/**
 * Utility for constructing smart NPCI USSD MMI strings and execution plans.
 */
object UssdMmiBuilder {

    const val USSD_ROOT = "*99#"
    /** Shortcut MMI for Send Money (1) -> To Mobile Number (1) on NPCI *99# */
    const val USSD_MOBILE_PATH = "*99*1*1#"
    /** Shortcut MMI for Send Money (1) -> To UPI ID (3) on NPCI *99# */
    const val USSD_UPI_PATH = "*99*1*3#"

    /**
     * Checks if a UPI ID (VPA) contains a 10-digit mobile number prefix.
     * Retained for risk evaluation and heuristic metrics, but NOT used
     * to downgrade UPI ID payments to mobile number transfers.
     */
    fun extractPhoneNumberFromVpa(vpa: String): String? {
        val username = vpa.substringBefore("@").trim()
        val normResult = ContactNormalizer.normalize(username)
        return normResult.getOrNull()
    }

    /**
     * Formats an amount double for MMI strings:
     * - Whole numbers formatted without trailing decimals (e.g., `150` instead of `150.0`).
     * - Fractions formatted to 2 decimal places (e.g., `150.75`).
     */
    fun formatAmountForMmi(amount: Double): String {
        return if (amount % 1.0 == 0.0) {
            amount.toLong().toString()
        } else {
            String.format(Locale.ROOT, "%.2f", amount)
        }
    }

    /**
     * Cleans and sanitizes remarks for USSD transmission (max 20 characters, no `*` or `#`).
     */
    fun sanitizeRemark(note: String?): String? {
        if (note.isNullOrBlank()) return null
        val clean = note.replace(Regex("[*#%]"), " ").trim()
        return if (clean.length > 20) {
            clean.substring(0, 20).trim()
        } else {
            clean.ifEmpty { null }
        }
    }

    /**
     * Constructs a direct MMI string for mobile payments:
     * `*99*1*1*{mobile}*{amount}*{remark}#` or `*99*1*1*{mobile}*{amount}#`
     */
    fun buildDirectMobileMmi(mobile: String, amount: Double, remark: String? = null): String {
        val cleanAmount = formatAmountForMmi(amount)
        val cleanRemark = sanitizeRemark(remark)
        return if (cleanRemark != null) {
            "*99*1*1*$mobile*$cleanAmount*$cleanRemark#"
        } else {
            "*99*1*1*$mobile*$cleanAmount#"
        }
    }

    /**
     * Encodes an MMI string into a valid `tel:` URI string for `Intent.ACTION_DIAL`.
     * `#` characters are encoded as `%23` so the phone dialer correctly parses the full MMI code.
     * Uses pure Kotlin encoding to run without unmocked Android framework dependencies in tests.
     */
    fun toTelUriString(mmiString: String): String {
        val encoded = buildString {
            for (ch in mmiString) {
                when (ch) {
                    '#' -> append("%23")
                    ' ' -> append("%20")
                    else -> append(ch)
                }
            }
        }
        return "tel:$encoded"
    }

    /**
     * Builds the complete execution plan for a payment target.
     *
     * In Version 1.7+:
     * - Any [PaymentTarget.UpiId] (even if starting with 10 digits like `9876543210@ybl`)
     *   is preserved as a UPI ID payment via `*99*1*3#`. It is NEVER degraded to a mobile-number
     *   payment, ensuring the merchant VPA and soundbox receive credit notification properly.
     * - [PaymentTarget.MobileNumber] (from explicit contact picker) uses direct mobile MMI `*99*1*1*...#`.
     */
    fun buildPlan(target: PaymentTarget, amount: Double, note: String? = null): UssdExecutionPlan {
        val finalNote = note ?: target.note

        return when (target) {
            is PaymentTarget.MobileNumber -> {
                if (target.number.startsWith("99")) {
                    // Targeted fallback: carrier *99# gateways strip leading '99' in chained
                    // *99*1*1*99xxxxxxxx*amount# strings, so jump to the mobile prompt via *99*1*1#
                    // with the 10-digit number copied to clipboard.
                    UssdExecutionPlan(
                        dialString = USSD_MOBILE_PATH,
                        dialerUri = toTelUriString(USSD_MOBILE_PATH),
                        isDirectMmi = false,
                        targetIdentifier = target.number,
                        clipboardText = target.number,
                        stepDescriptions = listOf(
                            "Dials *99*1*1# to jump directly to Mobile Number prompt",
                            "Mobile number '${target.number}' is copied to clipboard",
                            "Long-press the text box and tap 'Paste'",
                            "Enter ₹${formatAmountForMmi(amount)} and your UPI PIN"
                        )
                    )
                } else {
                    val mmi = buildDirectMobileMmi(target.number, amount, finalNote)
                    UssdExecutionPlan(
                        dialString = mmi,
                        dialerUri = toTelUriString(mmi),
                        isDirectMmi = true,
                        targetIdentifier = target.number,
                        clipboardText = target.number,
                        stepDescriptions = listOf(
                            "Tap 'Call & Pay' below",
                            "Verify details on system screen and enter your UPI PIN"
                        )
                    )
                }
            }
            is PaymentTarget.UpiId -> {
                // Version 1.7: All UPI IDs route through USSD_UPI_PATH (*99*1*3#)
                // This jumps directly to the "Enter Beneficiary UPI ID" prompt on *99#.
                val mmi = USSD_UPI_PATH
                UssdExecutionPlan(
                    dialString = mmi,
                    dialerUri = toTelUriString(mmi),
                    isDirectMmi = false,
                    targetIdentifier = target.vpa,
                    clipboardText = target.vpa,
                    stepDescriptions = listOf(
                        "Dials *99*1*3# to jump directly to UPI ID prompt",
                        "UPI ID '${target.vpa}' is copied to clipboard",
                        "Long-press the text box and tap 'Paste'",
                        "Enter ₹${formatAmountForMmi(amount)} and your UPI PIN"
                    )
                )
            }
        }
    }
}
