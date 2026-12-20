package com.qrgenie.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LinkQrTest {
    @Test
    fun addsHttpsWhenMissing() {
        assertEquals("https://example.com", LinkQr.normalize("example.com"))
        assertEquals("https://www.example.com/path?q=1", LinkQr.normalize("  www.example.com/path?q=1 "))
        assertEquals("https://example.com:8080/x", LinkQr.normalize("example.com:8080/x"))
    }

    @Test
    fun keepsExistingWebSchemes() {
        assertEquals("http://example.com", LinkQr.normalize("http://example.com"))
        assertEquals("HTTPS://Example.com/A", LinkQr.normalize("HTTPS://Example.com/A"))
        assertEquals("https://192.168.1.1/admin", LinkQr.normalize("192.168.1.1/admin"))
    }

    @Test
    fun rejectsThingsThatAreNotWebAddresses() {
        assertNull(LinkQr.normalize(""))
        assertNull(LinkQr.normalize("hello world"))
        assertNull(LinkQr.normalize("not a link"))
        assertNull(LinkQr.normalize("localhost-without-dot"))
        assertNull(LinkQr.normalize("javascript:alert(1)"))
        assertNull(LinkQr.normalize("mailto:a@b.com"))
        assertNull(LinkQr.normalize("ftp://example.com"))
        assertNull(LinkQr.normalize("https://"))
    }
}
