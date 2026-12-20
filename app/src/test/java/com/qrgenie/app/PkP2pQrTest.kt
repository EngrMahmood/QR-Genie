package com.qrgenie.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PkP2pQrTest {
    private val iban = "PK36SCBL0000001123456702"

    @Test
    fun crcMatchesEmvcoSpecExample() {
        val emv = "00020101021229300012D156000000000510A93FO3230Q31280012D15600000001030812345678520441115802CN" +
            "5914BEST TRANSPORT6007BEIJING64200002ZH0104最佳运输0202北京540523.7253031565502016233030412340603***" +
            "0708A60086670902ME91320016A0112233449988770708123456786304"
        assertEquals("A13A", PkP2pQr.crcHex(emv))
        assertEquals("29B1", PkP2pQr.crcHex("123456789"))
    }

    @Test
    fun buildsMinimalPayload() {
        assertEquals("0002020102110202300424PK36SCBL00000011234567021004E33C", PkP2pQr.build(iban))
    }

    @Test
    fun buildsPayloadWithBankAmountAndPurpose() {
        assertEquals(
            "0002020102110202300318Standard Chartered0424PK36SCBL000000112345670205071500.500604Rent1004E938",
            PkP2pQr.build(iban, "Standard Chartered", "1500.50", "Rent")
        )
    }

    @Test
    fun parsesWhatItBuilds() {
        val parsed = PkP2pQr.parse(PkP2pQr.build(iban, "Standard Chartered", "1500.50", "Rent"))!!
        assertEquals(iban, parsed.iban)
        assertEquals("Standard Chartered", parsed.bankName)
        assertEquals("1500.50", parsed.amount)
        assertEquals("Rent", parsed.particulars)
        assertEquals("30", parsed.scheme)
    }

    @Test
    fun rejectsWrongChecksumAndOtherText() {
        assertNull(PkP2pQr.parse("0002020102110202300424PK36SCBL00000011234567021004E33D"))
        assertNull(PkP2pQr.parse("BANKACCT:B:x;;"))
        assertNull(PkP2pQr.parse("hello"))
    }

    @Test
    fun validatesIbans() {
        assertTrue(PkP2pQr.isValidIban(iban))
        assertTrue(PkP2pQr.isValidIban("pk36 scbl 0000 0011 2345 6702"))
        assertFalse(PkP2pQr.isValidIban("PK36SCBL0000001123456703"))
        assertFalse(PkP2pQr.isValidIban("PK36SCBL00000011234567"))
        assertFalse(PkP2pQr.isValidIban("GB29NWBK60161331926819"))
    }

    @Test
    fun cleansAmounts() {
        assertEquals("1500.50", PkP2pQr.cleanAmount("1,500.50"))
        assertEquals("200", PkP2pQr.cleanAmount(" 200 "))
        assertNull(PkP2pQr.cleanAmount(""))
        assertNull(PkP2pQr.cleanAmount("abc"))
        assertNull(PkP2pQr.cleanAmount("0"))
        assertNull(PkP2pQr.cleanAmount("12345678901"))
    }

    @Test
    fun asciiPayloadIsEncodedWithoutEciMarker() {
        val payload = PkP2pQr.build(iban, "Standard Chartered", "1500.50", "Rent")
        assertFalse(qrEncodeHints(payload).containsKey(com.google.zxing.EncodeHintType.CHARACTER_SET))
        assertEquals("UTF-8", qrEncodeHints("اردو")[com.google.zxing.EncodeHintType.CHARACTER_SET])
        // Without a character-set hint ZXing writes no ECI header, so the code has 4 fewer bits of header.
        fun versionOf(hints: Map<com.google.zxing.EncodeHintType, Any>) = com.google.zxing.qrcode.encoder.Encoder.encode(
            payload, com.google.zxing.qrcode.decoder.ErrorCorrectionLevel.M, hints
        ).version.versionNumber
        assertTrue(versionOf(qrEncodeHints(payload)) <= versionOf(qrEncodeHints(payload) + (com.google.zxing.EncodeHintType.CHARACTER_SET to "UTF-8")))
    }

    @Test
    fun scannerShowsPayloadAsBankAccount() {
        val result = QrContentParser.parse(PkP2pQr.build(iban, "Meezan", "500", ""))
        val bank = result as QrContentType.BankAccount
        assertEquals(iban, bank.iban)
        assertEquals("Meezan", bank.bankName)
        assertEquals("PKR 500", bank.amount)
    }
}
