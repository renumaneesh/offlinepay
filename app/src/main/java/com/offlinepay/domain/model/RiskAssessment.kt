package com.offlinepay.domain.model

import com.offlinepay.data.local.entity.RiskLevel

/**
 * Result of on-device offline fraud and safety evaluation.
 *
 * @property riskScore Normalized risk score between 0.0f (safe) and 1.0f (extreme risk).
 * @property riskLevel Categorized risk level (LOW, MEDIUM, HIGH).
 * @property reasons Human-readable, transparent explanatory bullet points.
 * @property isUssdLimitExceeded Flag indicating if amount exceeds NPCI USSD ₹5,000 limit.
 */
data class RiskAssessment(
    val riskScore: Float,
    val riskLevel: RiskLevel,
    val reasons: List<String>,
    val isUssdLimitExceeded: Boolean = false
)

