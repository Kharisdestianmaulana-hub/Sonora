package com.sonora.music.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SonoraLoggerTest {

    @Test
    fun redact_removesSensitiveTokensAndCookies() {
        val raw = "Request failed with sp_dc=secret_cookie_123; SAPISID=xyz999 Authorization=Bearer abc.def.ghi"
        val redacted = SonoraLogger.redact(raw)

        assertFalse(redacted.contains("secret_cookie_123"))
        assertFalse(redacted.contains("xyz999"))
        assertFalse(redacted.contains("abc.def.ghi"))
        assertTrue(redacted.contains("sp_dc=[REDACTED]"))
        assertTrue(redacted.contains("SAPISID=[REDACTED]"))
    }
}
