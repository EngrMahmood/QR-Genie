package com.qrgenie.app

/**
 * Person-to-person payment QR defined by the State Bank of Pakistan
 * ("Standard for Interoperable QR Code", DI&SD Circular Letter No. 01 of 2022, Annex-I).
 *
 * The payload is EMV-style TLV: a 2-digit tag, a 2-digit length, then the value.
 * Tags in order: 00 format ("02" = P2P), 01 initiation ("11" static / "12" dynamic),
 * 02 scheme (30 Raast, 31 1-Link), 03 bank name, 04 IBAN, 05 amount, 06 particulars,
 * and 10 CRC (CRC-16/CCITT-FALSE over everything before it plus "1004").
 */
object PkP2pQr {
    const val SCHEME_RAAST = "30"
    private const val MAX_BANK_NAME = 25
    private const val MAX_PARTICULARS = 30
    private const val MAX_AMOUNT = 10

    data class Payload(
        val scheme: String,
        val bankName: String?,
        val iban: String,
        val amount: String?,
        val particulars: String?
    )

    /** Removes spaces and upper-cases, so "pk36 sci..." and "PK36SCI..." are the same IBAN. */
    fun normalizeIban(input: String): String = IbanUtil.normalize(input)

    /** A Pakistani IBAN: "PK", 2 check digits, 4-letter bank code, 16 letters/digits, ISO 7064 mod 97-10. */
    fun isValidIban(input: String): Boolean {
        val iban = normalizeIban(input)
        return Regex("PK\\d{2}[A-Z]{4}[A-Z0-9]{16}").matches(iban) && IbanUtil.mod97(iban) == 1
    }

    /** Amount with at most one decimal point and up to 10 characters, or null if blank/invalid. */
    fun cleanAmount(input: String): String? {
        val amount = input.trim().replace(",", "")
        if (amount.isEmpty()) return null
        if (!Regex("\\d+(\\.\\d{1,2})?").matches(amount) || amount.length > MAX_AMOUNT) return null
        if (amount.toDouble() <= 0.0) return null
        return amount
    }

    fun build(
        iban: String,
        bankName: String = "",
        amount: String? = null,
        particulars: String = "",
        scheme: String = SCHEME_RAAST
    ): String {
        val sb = StringBuilder()
        sb.append(tlv("00", "02"))
        sb.append(tlv("01", "11"))
        sb.append(tlv("02", scheme))
        bankName.trim().take(MAX_BANK_NAME).takeIf { it.isNotEmpty() }?.let { sb.append(tlv("03", it)) }
        sb.append(tlv("04", normalizeIban(iban)))
        amount?.let { sb.append(tlv("05", it)) }
        particulars.trim().take(MAX_PARTICULARS).takeIf { it.isNotEmpty() }?.let { sb.append(tlv("06", it)) }
        sb.append("1004")
        sb.append(crcHex(sb.toString()))
        return sb.toString()
    }

    /** Returns the decoded fields if [raw] is a P2P QR with a correct CRC, otherwise null. */
    fun parse(raw: String): Payload? {
        val text = raw.trim()
        if (!text.startsWith("000202") || text.length < 12) return null
        val crcAt = text.length - 8
        if (!text.regionMatches(crcAt, "1004", 0, 4)) return null
        if (!text.substring(crcAt + 4).equals(crcHex(text.substring(0, crcAt + 4)), ignoreCase = true)) return null
        val fields = mutableMapOf<String, String>()
        var i = 0
        while (i + 4 <= crcAt) {
            val tag = text.substring(i, i + 2)
            val length = text.substring(i + 2, i + 4).toIntOrNull() ?: return null
            if (i + 4 + length > crcAt) return null
            fields[tag] = text.substring(i + 4, i + 4 + length)
            i += 4 + length
        }
        if (i != crcAt) return null
        val iban = fields["04"] ?: return null
        return Payload(fields["02"] ?: SCHEME_RAAST, fields["03"], iban, fields["05"], fields["06"])
    }

    private fun tlv(tag: String, value: String): String = tag + value.length.toString().padStart(2, '0') + value

    /** CRC-16/CCITT-FALSE (polynomial 0x1021, initial value 0xFFFF), as EMVCo specifies. */
    fun crcHex(data: String): String {
        var crc = 0xFFFF
        for (byte in data.toByteArray(Charsets.UTF_8)) {
            crc = crc xor ((byte.toInt() and 0xFF) shl 8)
            repeat(8) {
                crc = if (crc and 0x8000 != 0) ((crc shl 1) xor 0x1021) and 0xFFFF else (crc shl 1) and 0xFFFF
            }
        }
        return crc.toString(16).uppercase().padStart(4, '0')
    }
}
