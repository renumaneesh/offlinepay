package com.offlinepay.domain.engine

import com.offlinepay.data.local.entity.RiskLevel
import com.offlinepay.domain.model.PaymentTarget
import com.offlinepay.domain.model.RiskAssessment
import com.offlinepay.domain.repository.PayeeMetrics
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/**
 * On-Device Fraud Risk & Safety Engine.
 * Evaluates payment safety completely offline without leaking user metadata or telemetry.
 */
object FraudRiskEngine {

    const val NPCI_USSD_MAX_LIMIT = 5000.0

    private val SUSPICIOUS_VPA_KEYWORDS = listOf(
        "support", "care", "helpdesk", "helpline", "tollfree",
        "refund", "cashback", "reward", "lottery", "winner",
        "prize", "kyc", "verification", "officer", "claim"
    )

    private val SUSPICIOUS_NOTE_KEYWORDS = listOf(
        "lottery", "prize", "winner", "refund", "cashback",
        "bonus", "kyc", "penalty", "urgent", "claim fee", "processing fee"
    )

    /**
     * Evaluates transaction risk dynamically based on payee data, amount, remarks, and user history.
     *
     * @param target Payment recipient (UPI ID or Contact Mobile Number)
     * @param amount Transaction amount in INR (if entered/known)
     * @param note Optional remark / description
     * @param metrics Historical behavioral metrics from local Room database
     * @param isTrustedOverride UI toggle state (user checking/unchecking 'Mark Payee as Trusted')
     */
    fun evaluate(
        target: PaymentTarget,
        amount: Double?,
        note: String?,
        metrics: PayeeMetrics?,
        isTrustedOverride: Boolean? = null
    ): RiskAssessment {
        var score = 0.10f // Baseline low risk score
        val reasons = mutableListOf<String>()
        var ussdLimitExceeded = false

        val isTrusted = isTrustedOverride ?: metrics?.isTrusted ?: false

        // 1. NPCI USSD Gateway Limit Check (*99# ceiling is ₹5,000)
        if (amount != null && amount > NPCI_USSD_MAX_LIMIT) {
            ussdLimitExceeded = true
            score += 0.45f
            reasons.add(
                "Amount ₹${"%.0f".format(amount)} exceeds RBI/NPCI ₹5,000 offline USSD limit"
            )
        }

        var minimumRisk = 0f
        // 2. Suspicious Phishing VPA Patterns
        if (target is PaymentTarget.UpiId) {
            val vpaUsername = target.vpa.substringBefore("@").lowercase(Locale.ROOT)
            val matchedVpaWord = SUSPICIOUS_VPA_KEYWORDS.firstOrNull { keyword ->
                vpaUsername.contains(keyword)
            }
            if (matchedVpaWord != null) {
                minimumRisk = 0.70f
                score += 0.45f
                reasons.add("Payee ID contains '$matchedVpaWord' (frequently seen in impersonation scams)")
            }
        }

        // 3. Suspicious Note / Remark Keywords
        if (!note.isNullOrBlank()) {
            val noteLower = note.lowercase(Locale.ROOT)
            val matchedNoteWord = SUSPICIOUS_NOTE_KEYWORDS.firstOrNull { keyword ->
                noteLower.contains(keyword)
            }
            if (matchedNoteWord != null) {
                minimumRisk = max(minimumRisk, 0.35f)
                score += 0.25f
                reasons.add("Note contains suspicious keyword '$matchedNoteWord'")
            }
        }

        // 4. Unusual Amount Spikes vs. User's Personal Historical Average
        val avgAmount = metrics?.userAverageAmount
        if (amount != null && avgAmount != null && avgAmount > 0.0) {
            if (amount >= avgAmount * 4.0 && amount >= 1000.0) {
                score += 0.30f
                reasons.add(
                    "Amount is over 4x higher than your average spend (₹${"%.0f".format(avgAmount)})"
                )
            } else if (amount >= avgAmount * 2.5 && amount >= 500.0) {
                score += 0.15f
                reasons.add(
                    "Amount is significantly higher than your typical average (₹${"%.0f".format(avgAmount)})"
                )
            }
        }

        // 5. Velocity Check (Spike in transactions over a short window)
        if (metrics != null) {
            if (metrics.txnsLast1Hour >= 4) {
                score += 0.30f
                reasons.add("High velocity: ${metrics.txnsLast1Hour} payments initiated in the last hour")
            } else if (metrics.txnsLast24Hours >= 10) {
                score += 0.15f
                reasons.add("Frequent activity: ${metrics.txnsLast24Hours} payments in the last 24 hours")
            }
        }

        // 6. Recipient Trust & History Evaluation
        if (isTrusted) {
            // Significant trust bonus
            score -= 0.35f
            reasons.add(0, "Trusted Payee · marked by you")
        } else if (metrics == null || metrics.isNewPayee) {
            if (amount != null && amount >= 2000.0) {
                score += 0.20f
                reasons.add("First-time transaction with this recipient for a high amount")
            } else {
                score += 0.05f
                reasons.add("First time paying this recipient")
            }
        } else if (metrics.payeeTxnCount >= 3) {
            score -= 0.15f
            reasons.add("Frequent recipient (${metrics.payeeTxnCount} prior payments)")
        }

        // Clamp final score between 0.0f and 1.0f
        val finalScore = max(minimumRisk, min(1.0f, score))

        // Determine Level
        val level = when {
            finalScore >= 0.70f -> RiskLevel.HIGH
            finalScore >= 0.35f -> RiskLevel.MEDIUM
            else -> RiskLevel.LOW
        }

        // Default explanatory message if safe and clean
        if (reasons.isEmpty() || (reasons.size == 1 && isTrusted)) {
            if (reasons.isEmpty()) {
                reasons.add("Check the recipient before paying.")
            }
        }

        return RiskAssessment(
            riskScore = finalScore,
            riskLevel = level,
            reasons = reasons,
            isUssdLimitExceeded = ussdLimitExceeded
        )
    }
}

