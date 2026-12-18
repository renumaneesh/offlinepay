package com.offlinepay.util

import com.offlinepay.domain.model.PaymentTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class UssdMmiBuilderTest {

    @Test
    fun `extractPhoneNumberFromVpa extracts 10-digit number from various VPA handles`() {
        assertEquals("9876543210", UssdMmiBuilder.extractPhoneNumberFromVpa("9876543210@paytm"))
        assertEquals("9876543210", UssdMmiBuilder.extractPhoneNumberFromVpa("919876543210@ybl"))
        assertEquals("9876543210", UssdMmiBuilder.extractPhoneNumberFromVpa("+919876543210@upi"))
        assertEquals("9876543210", UssdMmiBuilder.extractPhoneNumberFromVpa("09876543210@axl"))
    }

    @Test
    fun `extractPhoneNumberFromVpa returns null for alphanumeric VPAs`() {
        assertNull(UssdMmiBuilder.extractPhoneNumberFromVpa("ramesh.store@okhdfcbank"))
        assertNull(UssdMmiBuilder.extractPhoneNumberFromVpa("support@upi"))
        assertNull(UssdMmiBuilder.extractPhoneNumberFromVpa("user123@icici"))
    }

    @Test
    fun `formatAmountForMmi formats integers and decimals properly`() {
        assertEquals("150", UssdMmiBuilder.formatAmountForMmi(150.0))
        assertEquals("5000", UssdMmiBuilder.formatAmountForMmi(5000.0))
        assertEquals("49.50", UssdMmiBuilder.formatAmountForMmi(49.50))
        assertEquals("99.99", UssdMmiBuilder.formatAmountForMmi(99.99))
    }

    @Test
    fun `sanitizeRemark cleans special chars and enforces 20 char limit`() {
        assertNull(UssdMmiBuilder.sanitizeRemark(null))
        assertNull(UssdMmiBuilder.sanitizeRemark("   "))
        assertEquals("Grocery Bill", UssdMmiBuilder.sanitizeRemark("Grocery*Bill#"))
        assertEquals("Payment for rent jan", UssdMmiBuilder.sanitizeRemark("Payment for rent january 2026"))
    }

    @Test
    fun `buildDirectMobileMmi constructs correct NPCI USSD template`() {
        val mmiNoRemark = UssdMmiBuilder.buildDirectMobileMmi("9876543210", 250.0)
        assertEquals("*99*1*1*9876543210*250#", mmiNoRemark)

        val mmiWithRemark = UssdMmiBuilder.buildDirectMobileMmi("9876543210", 250.50, "Dinner")
        assertEquals("*99*1*1*9876543210*250.50*Dinner#", mmiWithRemark)
    }

    @Test
    fun `toTelUriString encodes hash symbol as percent23`() {
        val mmi = "*99*1*1*9876543210*500#"
        val telUri = UssdMmiBuilder.toTelUriString(mmi)
        assertTrue(telUri.startsWith("tel:"))
        assertTrue(telUri.contains("%23"))
        assertFalse(telUri.contains("#"))
    }

    @Test
    fun `buildPlan for MobileNumber target uses 99-1-1 and copies number to clipboard`() {
        val target = PaymentTarget.MobileNumber(
            number = "9876543210",
            contactName = "Suresh",
            amount = BigDecimal("350.00")
        )

        val plan = UssdMmiBuilder.buildPlan(target, 350.0, "Tea")
        assertFalse(plan.isDirectMmi)
        assertEquals("*99*1*1#", plan.dialString)
        assertEquals("tel:*99*1*1%23", plan.dialerUri)
        assertEquals("9876543210", plan.targetIdentifier)
        assertEquals("9876543210", plan.clipboardText)
        assertTrue(plan.stepDescriptions.isNotEmpty())
    }

    @Test
    fun `buildPlan for MobileNumber starting with 99 uses 99-1-1 fallback and copies number`() {
        val target = PaymentTarget.MobileNumber(
            number = "9959591427",
            contactName = "Manishi",
            amount = BigDecimal("1.00")
        )

        val plan = UssdMmiBuilder.buildPlan(target, 1.0)
        assertFalse(plan.isDirectMmi)
        assertEquals("*99*1*1#", plan.dialString)
        assertEquals("tel:*99*1*1%23", plan.dialerUri)
        assertEquals("9959591427", plan.targetIdentifier)
        assertEquals("9959591427", plan.clipboardText)
    }

    @Test
    fun `buildPlan for phone-based VPA preserves UPI ID path and uses 99-1-3 MMI`() {
        val target = PaymentTarget.UpiId(
            vpa = "9876543210@paytm",
            name = "Vendor",
            amount = BigDecimal("100.00")
        )

        val plan = UssdMmiBuilder.buildPlan(target, 100.0)
        // In Version 1.7: Must NOT downgrade to mobile payment
        assertFalse(plan.isDirectMmi)
        assertEquals("*99*1*3#", plan.dialString)
        assertEquals("9876543210@paytm", plan.targetIdentifier)
        assertEquals("9876543210@paytm", plan.clipboardText)
    }

    @Test
    fun `buildPlan for alphanumeric VPA generates direct 99-1-3 UPI prompt plan`() {
        val target = PaymentTarget.UpiId(
            vpa = "kirana.store@okicici",
            name = "Kirana Store",
            amount = BigDecimal("450.00")
        )

        val plan = UssdMmiBuilder.buildPlan(target, 450.0)
        assertFalse(plan.isDirectMmi)
        assertEquals("*99*1*3#", plan.dialString)
        assertEquals("kirana.store@okicici", plan.clipboardText)
    }
}
