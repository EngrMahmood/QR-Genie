package com.qrgenie.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanTextCheckTest {
    @Test
    fun webLinksWithQueryStringsAreNotTreatedAsDamaged() {
        assertFalse(looksGarbled("https://www.youtube.com/watch?v=abc123"))
        assertFalse(looksGarbled("upi://pay?pa=shop@okicici&pn=Ravi%20Kumar&am=250&cu=INR&tn=Lunch"))
        assertFalse(looksGarbled("https://example.com/search?q=a&lang=en"))
        assertFalse(looksGarbled("اردو متن"))
    }

    @Test
    fun detectsTextDamagedByTheWrongCharacterSet() {
        assertTrue(looksGarbled("????"))
        assertTrue(looksGarbled("abc\uFFFDdef"))
    }
}
