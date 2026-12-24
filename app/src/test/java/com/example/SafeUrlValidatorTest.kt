package com.example

import com.example.security.SafeUrlValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SafeUrlValidatorTest {

    @Test
    fun acceptsValidPublicHttpsUrls() {
        assertTrue(SafeUrlValidator.isSafeHttpsUrl("https://example.com/media/hope.mp3"))
        assertTrue(SafeUrlValidator.isSafeHttpsUrl("https://cdn.hikmatix.org/video.mp4?v=1"))
    }

    @Test
    fun blocksHttpAndEmbeddedCredentials() {
        assertFalse(SafeUrlValidator.isSafeHttpsUrl("http://example.com/media.mp3"))
        assertFalse(SafeUrlValidator.isSafeHttpsUrl("https://user:pass@example.com/media.mp3"))
        assertFalse(SafeUrlValidator.isSafeHttpsUrl("file:///etc/passwd"))
        assertFalse(SafeUrlValidator.isSafeHttpsUrl("javascript:alert(1)"))
    }

    @Test
    fun blocksLoopbackPrivateAndMetadataAddresses() {
        assertFalse(SafeUrlValidator.isSafeHttpsUrl("https://localhost/admin"))
        assertFalse(SafeUrlValidator.isSafeHttpsUrl("https://127.0.0.1/status"))
        assertFalse(SafeUrlValidator.isSafeHttpsUrl("https://10.0.0.5/internal"))
        assertFalse(SafeUrlValidator.isSafeHttpsUrl("https://192.168.1.1/router"))
        assertFalse(SafeUrlValidator.isSafeHttpsUrl("https://169.254.169.254/latest/meta-data"))
        assertFalse(SafeUrlValidator.isSafeHttpsUrl("https://metadata.google.internal/computeMetadata/v1/"))
        assertFalse(SafeUrlValidator.isSafeHttpsUrl("https://100.64.0.1/private"))
        assertFalse(SafeUrlValidator.isSafeHttpsUrl("https://[::1]/secret"))
    }

    @Test
    fun sanitizesDialerPhoneNumbers() {
        assertEquals("+8801712345678", SafeUrlValidator.sanitizePhoneForDialer("+880 1712-345678"))
        assertEquals("999", SafeUrlValidator.sanitizePhoneForDialer("999"))
        assertNull(SafeUrlValidator.sanitizePhoneForDialer("tel:12"))
        assertNull(SafeUrlValidator.sanitizePhoneForDialer("ab"))
    }

    @Test
    fun validatesStrictAccentHex() {
        assertEquals("#10B981", SafeUrlValidator.sanitizeAccentHex("#10b981"))
        assertEquals("#10B981", SafeUrlValidator.sanitizeAccentHex("red"))
        assertEquals("#FFFFFF", SafeUrlValidator.sanitizeAccentHex("#fff", "#FFFFFF"))
    }
}
