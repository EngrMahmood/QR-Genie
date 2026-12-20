package com.qrgenie.app

import java.net.URLDecoder
import java.net.URLEncoder

/** IBAN helpers shared by the Pakistan (Raast) and Europe (SEPA) bank QR codes. */
object IbanUtil {
    fun normalize(input: String): String = input.filterNot { it.isWhitespace() || it == '-' }.uppercase()

    /** Any IBAN: 2 letters, 2 check digits, up to 30 letters/digits, ISO 7064 mod 97-10. */
    fun isValid(input: String): Boolean {
        val iban = normalize(input)
        if (!Regex("[A-Z]{2}\\d{2}[A-Z0-9]{11,30}").matches(iban)) return false
        return mod97(iban) == 1
    }

    fun mod97(iban: String): Int {
        val rearranged = iban.substring(4) + iban.substring(0, 4)
        var remainder = 0
        for (ch in rearranged) {
            val digits = if (ch.isDigit()) ch.toString() else (ch - 'A' + 10).toString()
            for (d in digits) remainder = (remainder * 10 + (d - '0')) % 97
        }
        return remainder
    }
}

/**
 * European Payments Council "SEPA credit transfer" QR (EPC069-12, often called the BCD / GiroCode QR).
 * Banks across the euro area read it to pre-fill a transfer.
 */
object EpcQr {
    private const val MAX_NAME = 70
    private const val MAX_REMITTANCE = 140

    data class Payload(
        val bic: String?,
        val name: String,
        val iban: String,
        val amount: String?,
        val remittance: String?
    )

    fun isValidBic(input: String): Boolean = Regex("[A-Za-z]{6}[A-Za-z0-9]{2}([A-Za-z0-9]{3})?").matches(input.trim())

    fun build(name: String, iban: String, bic: String = "", amountEur: String? = null, remittance: String = ""): String {
        val lines = listOf(
            "BCD",
            "002",
            "1",
            "SCT",
            bic.trim().uppercase(),
            name.trim().take(MAX_NAME),
            IbanUtil.normalize(iban),
            if (amountEur != null) "EUR$amountEur" else "",
            "",
            "",
            remittance.trim().take(MAX_REMITTANCE)
        )
        // Optional trailing lines may be left out; the standard allows the QR to end after the last used line.
        return lines.dropLastWhile { it.isEmpty() }.joinToString("\n")
    }

    fun parse(raw: String): Payload? {
        val lines = raw.replace("\r\n", "\n").split("\n")
        if (lines.size < 7 || lines[0] != "BCD" || lines[3] != "SCT") return null
        val name = lines[5].takeIf { it.isNotBlank() } ?: return null
        val iban = lines[6].takeIf { it.isNotBlank() } ?: return null
        val amount = lines.getOrNull(7)?.removePrefix("EUR")?.takeIf { it.isNotBlank() }
        val remittance = (lines.getOrNull(9)?.takeIf { it.isNotBlank() } ?: lines.getOrNull(10)?.takeIf { it.isNotBlank() })
        return Payload(lines[4].takeIf { it.isNotBlank() }, name, iban, amount, remittance)
    }
}

/** UPI payment QR used by banks and payment apps in India ("upi://pay?..."). */
object UpiQr {
    data class Payload(val vpa: String, val name: String?, val amount: String?, val note: String?)

    fun isValidVpa(input: String): Boolean =
        Regex("[a-zA-Z0-9.\\-_]{2,256}@[a-zA-Z][a-zA-Z0-9.]{1,63}").matches(input.trim())

    fun build(vpa: String, name: String, amountInr: String? = null, note: String = ""): String {
        val params = mutableListOf("pa=" + encode(vpa.trim()).replace("%40", "@"), "pn=" + encode(name.trim()))
        amountInr?.let { params += "am=$it" }
        params += "cu=INR"
        note.trim().takeIf { it.isNotEmpty() }?.let { params += "tn=" + encode(it.take(50)) }
        return "upi://pay?" + params.joinToString("&")
    }

    fun parse(raw: String): Payload? {
        val text = raw.trim()
        if (!text.startsWith("upi://pay?", ignoreCase = true)) return null
        val query = text.substringAfter("?")
        val values = query.split("&").mapNotNull {
            val parts = it.split("=", limit = 2)
            if (parts.size == 2) parts[0].lowercase() to decode(parts[1]) else null
        }.toMap()
        val vpa = values["pa"]?.takeIf { it.isNotBlank() } ?: return null
        return Payload(vpa, values["pn"]?.takeIf { it.isNotBlank() }, values["am"]?.takeIf { it.isNotBlank() }, values["tn"]?.takeIf { it.isNotBlank() })
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private fun decode(value: String): String = try { URLDecoder.decode(value, "UTF-8") } catch (_: Exception) { value }
}
