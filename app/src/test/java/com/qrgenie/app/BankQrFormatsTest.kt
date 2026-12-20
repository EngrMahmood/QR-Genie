package com.qrgenie.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BankQrFormatsTest {
    @Test
    fun validatesIbansFromSeveralCountries() {
        assertTrue(IbanUtil.isValid("DE89 3704 0044 0532 0130 00"))
        assertTrue(IbanUtil.isValid("GB82WEST12345698765432"))
        assertTrue(IbanUtil.isValid("FR1420041010050500013M02606"))
        assertFalse(IbanUtil.isValid("DE89370400440532013001"))
        assertFalse(IbanUtil.isValid("DE89"))
    }

    @Test
    fun buildsEpcQrWithAllFields() {
        val qr = EpcQr.build("Red Cross of Belgium", "BE72 0000 0000 1616", "BPOTBEB1", "12.50", "Donation")
        assertEquals(
            listOf("BCD", "002", "1", "SCT", "BPOTBEB1", "Red Cross of Belgium", "BE72000000001616", "EUR12.50", "", "", "Donation"),
            qr.split("\n")
        )
        assertTrue(IbanUtil.isValid("BE72000000001616"))
    }

    @Test
    fun epcQrLinesFollowTheStandard() {
        val qr = EpcQr.build("Max Müller", "DE89370400440532013000", "", "10.00", "Invoice 42")
        val lines = qr.split("\n")
        assertEquals(listOf("BCD", "002", "1", "SCT", "", "Max Müller", "DE89370400440532013000", "EUR10.00", "", "", "Invoice 42"), lines)
    }

    @Test
    fun epcQrWithoutAmountOrReferenceStopsAfterTheIban() {
        assertEquals("BCD\n002\n1\nSCT\n\nAcme GmbH\nDE89370400440532013000", EpcQr.build("Acme GmbH", "de89 3704 0044 0532 0130 00"))
    }

    @Test
    fun epcQrRoundTrips() {
        val parsed = EpcQr.parse(EpcQr.build("Acme GmbH", "DE89370400440532013000", "cobadeff", "99.90", "Order 7"))!!
        assertEquals("Acme GmbH", parsed.name)
        assertEquals("DE89370400440532013000", parsed.iban)
        assertEquals("COBADEFF", parsed.bic)
        assertEquals("99.90", parsed.amount)
        assertEquals("Order 7", parsed.remittance)
        assertNull(EpcQr.parse("hello"))
        assertNull(EpcQr.parse("BCD\n002\n1\nXXX\n\nName\nIBAN"))
    }

    @Test
    fun validatesBics() {
        assertTrue(EpcQr.isValidBic("COBADEFF"))
        assertTrue(EpcQr.isValidBic("cobadeffxxx"))
        assertFalse(EpcQr.isValidBic("COBADE"))
    }

    @Test
    fun buildsUpiLink() {
        assertEquals(
            "upi://pay?pa=shop@okicici&pn=Ravi%20Kumar&am=250.50&cu=INR&tn=Lunch%20%26%20tea",
            UpiQr.build("shop@okicici", "Ravi Kumar", "250.50", "Lunch & tea")
        )
        assertEquals("upi://pay?pa=a.b@ybl&pn=Shop&cu=INR", UpiQr.build("a.b@ybl", "Shop"))
    }

    @Test
    fun upiRoundTripsAndValidates() {
        val parsed = UpiQr.parse(UpiQr.build("shop@okicici", "Ravi Kumar", "250.50", "Lunch & tea"))!!
        assertEquals("shop@okicici", parsed.vpa)
        assertEquals("Ravi Kumar", parsed.name)
        assertEquals("250.50", parsed.amount)
        assertEquals("Lunch & tea", parsed.note)
        assertNull(UpiQr.parse("https://example.com"))
        assertTrue(UpiQr.isValidVpa("9876543210@paytm"))
        assertFalse(UpiQr.isValidVpa("not a vpa"))
        assertFalse(UpiQr.isValidVpa("name@"))
    }

    @Test
    fun scannerShowsEpcAndUpiAsBankAccounts() {
        val epc = QrContentParser.parse(EpcQr.build("Acme GmbH", "DE89370400440532013000", "", "10.00")) as QrContentType.BankAccount
        assertEquals("Acme GmbH", epc.accountTitle)
        assertEquals("EUR 10.00", epc.amount)
        val upi = QrContentParser.parse(UpiQr.build("shop@okicici", "Shop", "5")) as QrContentType.BankAccount
        assertEquals("shop@okicici", upi.upiId)
        assertEquals("INR 5", upi.amount)
    }
}
