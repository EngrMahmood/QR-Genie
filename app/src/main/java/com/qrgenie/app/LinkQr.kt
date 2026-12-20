package com.qrgenie.app

import java.net.URI

/** Turns what the user typed into a clean web address for a link QR code, or null if it isn't one. */
object LinkQr {
    private val explicitScheme = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:")
    private val webScheme = Regex("^https?://", RegexOption.IGNORE_CASE)
    private val hostName = Regex("^([a-zA-Z0-9]([a-zA-Z0-9-]*[a-zA-Z0-9])?\\.)+[a-zA-Z]{2,}$")
    private val ipv4 = Regex("^(\\d{1,3}\\.){3}\\d{1,3}$")

    fun normalize(input: String): String? {
        val text = input.trim()
        if (text.isEmpty() || text.any { it.isWhitespace() }) return null
        val withScheme = when {
            webScheme.containsMatchIn(text) -> text
            // "example.com:8080/x" is a host and port, but "mailto:a@b.com" or "ftp://x" are other schemes.
            explicitScheme.containsMatchIn(text) && !Regex("^[^/:]+:\\d+(/|$)").containsMatchIn(text) -> return null
            else -> "https://$text"
        }
        val host = try { URI(withScheme).host } catch (_: Exception) { null } ?: return null
        val valid = hostName.matches(host) || ipv4.matches(host) || host.equals("localhost", ignoreCase = true)
        return if (valid) withScheme else null
    }
}
