package com.offlinepay.util

import com.offlinepay.domain.model.PaymentTarget
import java.util.Locale

/**
 * Execution details for offline USSD payment handoff.
 *
 * @property dialString Plain human-readable MMI code (e.g. `*99*1*1*9876543210*150#` or `*99#`).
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

    /**
     * Checks if a UPI ID (VPA) contains a 10-digit mobile number prefix.
     * Examples: `9876543210@paytm`, `919876543210@ybl`, `+919876543210@upi`
     *
     * @return The canonical 10-digit phone number if detected, or null if alphanumeric.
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
     */
    fun buildPlan(target: PaymentTarget, amount: Double, note: String? = null): UssdExecutionPlan {
        val finalNote = note ?: target.note

        return when (target) {
            is PaymentTarget.MobileNumber -> {
                val mmi = buildDirectMobileMmi(target.number, amount, finalNote)
                UssdExecutionPlan(
                    dialString = mmi,
                    dialerUri = toTelUriString(mmi),
                    isDirectMmi = true,
                    targetIdentifier = target.number,
                    clipboardText = target.number,
                    stepDescriptions = listOf(
                        "Tap 'Open Phone Dialer' below",
                        "Press Call on the SIM linked to your bank",
                        "Verify details on system screen and enter your UPI PIN"
                    )
                )
            }
            is PaymentTarget.UpiId -> {
                val extractedPhone = extractPhoneNumberFromVpa(target.vpa)
                if (extractedPhone != null) {
                    // Smart phone-number VPA optimization: use direct MMI!
                    val mmi = buildDirectMobileMmi(extractedPhone, amount, finalNote)
                    UssdExecutionPlan(
                        dialString = mmi,
                        dialerUri = toTelUriString(mmi),
                        isDirectMmi = true,
                        targetIdentifier = extractedPhone,
                        clipboardText = extractedPhone,
                        stepDescriptions = listOf(
                            "Phone number detected from UPI ID ($extractedPhone)",
                            "Tap 'Open Phone Dialer' to launch 1-tap direct MMI",
                            "Press Call on your bank SIM and enter your UPI PIN"
                        )
                    )
                } else {
                    // Alphanumeric / Named VPA
                    val mmi = USSD_ROOT
                    UssdExecutionPlan(
                        dialString = mmi,
                        dialerUri = toTelUriString(mmi),
                        isDirectMmi = false,
                        targetIdentifier = target.vpa,
                        clipboardText = target.vpa,
                        stepDescriptions = listOf(
                            "UPI ID copied to clipboard automatically",
                            "Tap 'Open Phone Dialer' and press Call (*99#)",
                            "Reply 1 (Send Money) → Reply 3 (UPI ID)",
                            "Long-press to paste UPI ID, enter ₹${formatAmountForMmi(amount)}, and enter PIN"
                        )
                    )
                }
            }
        }
    }
}

