package com.offlinepay.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SmsRefParserTest {

    @Test
    fun `extractRefId parses standard USSD format from screenshot`() {
        val ussdBody = "Your payment to Pole Charan Teja, for Rs.1 is successful (RefId: 185848014510) . Select option to 1. Save contact 2. Exit"
        assertEquals("185848014510", SmsRefParser.extractRefId(ussdBody))
    }

    @Test
    fun `extractRefId parses SBI debit SMS format`() {
        val sbiSms = "Dear Customer, A/c *1234 debited by 500.00 on 09Nov26 by Transfer to RAMESH STORE. UPI Ref no 431411223344. Avl Bal 12500.00"
        assertEquals("431411223344", SmsRefParser.extractRefId(sbiSms))
    }

    @Test
    fun `extractRefId parses HDFC debit SMS format`() {
        val hdfcSms = "Rs 250.00 debited from A/C **5678 on 09-NOV-26 to KIRANA (UPI Ref: 426618991234). Balance Rs 4500.00"
        assertEquals("426618991234", SmsRefParser.extractRefId(hdfcSms))
    }

    @Test
    fun `extractRefId parses ICICI bank format`() {
        val iciciSms = "Acct XX987 debited for INR 150.00 on 09-Nov-26. Info: UPI*185848014510*shop@okaxis. Available Bal: INR 3,200.00"
        assertEquals("185848014510", SmsRefParser.extractRefId(iciciSms))
    }

    @Test
    fun `extractRefId parses Axis bank format with UTR`() {
        val axisSms = "INR 100.00 debited from A/C no. XX4321 on 09-11-26 12:05:30. UTR: 431499887766. Axis Bank."
        assertEquals("431499887766", SmsRefParser.extractRefId(axisSms))
    }

    @Test
    fun `extractRefId returns null for non-transactional messages`() {
        val otpSms = "Your OTP for login is 123456. Do not share it with anyone."
        assertNull(SmsRefParser.extractRefId(otpSms))

        val randomText = "Hello, your order has shipped."
        assertNull(SmsRefParser.extractRefId(randomText))
        assertNull(SmsRefParser.extractRefId(""))
        assertNull(SmsRefParser.extractRefId(null))
    }
}

