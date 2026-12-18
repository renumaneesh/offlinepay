package com.offlinepay.domain.engine

import com.offlinepay.data.local.entity.RiskLevel
import com.offlinepay.domain.model.PaymentTarget
import com.offlinepay.domain.repository.PayeeMetrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class FraudRiskEngineTest {
    @Test
    fun trustedPayeeCannotHideImpersonationWarning() {
        val target = PaymentTarget.UpiId("sbihelpdesk.care@ybl", "Support", BigDecimal.TEN)
        val result = FraudRiskEngine.evaluate(target, 10.0, null, null, true)
        assertEquals(RiskLevel.HIGH, result.riskLevel)
    }

    @Test
    fun trustedPayeeCannotHideSuspiciousNote() {
        val target = PaymentTarget.MobileNumber("9876543210", null, BigDecimal.TEN)
        val result = FraudRiskEngine.evaluate(target, 10.0, "Claim lottery prize refund", null, true)
        assertEquals(RiskLevel.MEDIUM, result.riskLevel)
    }


    @Test
    fun `clean payee with normal amount evaluates to LOW risk`() {
        val target = PaymentTarget.UpiId(
            vpa = "rahul.sharma@okaxis",
            name = "Rahul Sharma",
            amount = BigDecimal("150.00")
        )
        val metrics = PayeeMetrics(
            isNewPayee = false,
            userAverageAmount = 200.0,
            txnsLast1Hour = 0,
            txnsLast24Hours = 1,
            payeeTxnCount = 2,
            isTrusted = false
        )

        val assessment = FraudRiskEngine.evaluate(
            target = target,
            amount = 150.0,
            note = "Lunch",
            metrics = metrics
        )

        assertEquals(RiskLevel.LOW, assessment.riskLevel)
        assertFalse(assessment.isUssdLimitExceeded)
        assertTrue(assessment.riskScore < 0.35f)
    }

    @Test
    fun `trusted payee receives score reduction and trusted reason`() {
        val target = PaymentTarget.UpiId(
            vpa = "kirana.store@paytm",
            name = "Kirana Store",
            amount = BigDecimal("450.00")
        )
        val metrics = PayeeMetrics(
            isNewPayee = false,
            userAverageAmount = 300.0,
            txnsLast1Hour = 0,
            txnsLast24Hours = 2,
            payeeTxnCount = 5,
            isTrusted = true
        )

        val assessment = FraudRiskEngine.evaluate(
            target = target,
            amount = 450.0,
            note = "Groceries",
            metrics = metrics,
            isTrustedOverride = true
        )

        assertEquals(RiskLevel.LOW, assessment.riskLevel)
        assertTrue(assessment.reasons.any { it.contains("Trusted Payee") })
    }

    @Test
    fun `amount exceeding NPCI USSD limit 5000 flags USSD limit and increases risk`() {
        val target = PaymentTarget.UpiId(
            vpa = "vendor@icici",
            name = "Vendor",
            amount = BigDecimal("6500.00")
        )

        val assessment = FraudRiskEngine.evaluate(
            target = target,
            amount = 6500.0,
            note = "Payment",
            metrics = null
        )

        assertTrue(assessment.isUssdLimitExceeded)
        assertTrue(assessment.riskScore >= 0.35f)
        assertTrue(assessment.reasons.any { it.contains("exceeds RBI/NPCI ₹5,000") })
    }

    @Test
    fun `phishing keyword in VPA flags impersonation scam and triggers HIGH risk`() {
        val target = PaymentTarget.UpiId(
            vpa = "sbihelpdesk.care@ybl",
            name = "Bank Support",
            amount = BigDecimal("1000.00")
        )

        val assessment = FraudRiskEngine.evaluate(
            target = target,
            amount = 1000.0,
            note = null,
            metrics = null
        )

        assertTrue(assessment.riskScore >= 0.50f)
        assertTrue(assessment.reasons.any { it.contains("impersonation scams") })
    }

    @Test
    fun `suspicious note keywords trigger warning reason`() {
        val target = PaymentTarget.MobileNumber(
            number = "9876543210",
            contactName = "Unknown",
            amount = BigDecimal("200.00")
        )

        val assessment = FraudRiskEngine.evaluate(
            target = target,
            amount = 200.0,
            note = "Claim lottery prize refund",
            metrics = null
        )

        assertTrue(assessment.reasons.any { it.contains("suspicious keyword") })
    }

    @Test
    fun `amount 4x higher than user average spend triggers spike warning`() {
        val target = PaymentTarget.UpiId(
            vpa = "merchant@upi",
            name = "Merchant",
            amount = BigDecimal("2000.00")
        )
        val metrics = PayeeMetrics(
            isNewPayee = false,
            userAverageAmount = 300.0,
            txnsLast1Hour = 0,
            txnsLast24Hours = 1,
            payeeTxnCount = 2,
            isTrusted = false
        )

        val assessment = FraudRiskEngine.evaluate(
            target = target,
            amount = 2000.0,
            note = null,
            metrics = metrics
        )

        assertTrue(assessment.reasons.any { it.contains("over 4x higher than your average") })
    }

    @Test
    fun `high velocity in 1 hour raises risk`() {
        val target = PaymentTarget.UpiId(
            vpa = "friend@okaxis",
            name = "Friend",
            amount = BigDecimal("500.00")
        )
        val metrics = PayeeMetrics(
            isNewPayee = false,
            userAverageAmount = 500.0,
            txnsLast1Hour = 5,
            txnsLast24Hours = 8,
            payeeTxnCount = 2,
            isTrusted = false
        )

        val assessment = FraudRiskEngine.evaluate(
            target = target,
            amount = 500.0,
            note = null,
            metrics = metrics
        )

        assertTrue(assessment.reasons.any { it.contains("High velocity: 5 payments") })
    }

    @Test
    fun `first time paying new payee adds notice`() {
        val target = PaymentTarget.UpiId(
            vpa = "stranger@upi",
            name = "New Person",
            amount = BigDecimal("100.00")
        )
        val metrics = PayeeMetrics(
            isNewPayee = true,
            userAverageAmount = 250.0,
            txnsLast1Hour = 0,
            txnsLast24Hours = 0,
            payeeTxnCount = 0,
            isTrusted = false
        )

        val assessment = FraudRiskEngine.evaluate(
            target = target,
            amount = 100.0,
            note = null,
            metrics = metrics
        )

        assertTrue(assessment.reasons.any { it.contains("First time paying this recipient") })
    }

    @Test
    fun `multiple severe risk factors compound into HIGH risk`() {
        // Exceeds limit + phishing keyword + suspicious note
        val target = PaymentTarget.UpiId(
            vpa = "airtelsupport@ybl",
            name = "Airtel Support",
            amount = BigDecimal("8000.00")
        )

        val assessment = FraudRiskEngine.evaluate(
            target = target,
            amount = 8000.0,
            note = "KYC fee penalty",
            metrics = null
        )

        assertEquals(RiskLevel.HIGH, assessment.riskLevel)
        assertTrue(assessment.riskScore >= 0.70f)
        assertTrue(assessment.isUssdLimitExceeded)
        assertTrue(assessment.reasons.size >= 2)
    }
}

