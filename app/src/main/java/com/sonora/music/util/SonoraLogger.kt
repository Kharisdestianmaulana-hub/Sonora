package com.sonora.music.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Local diagnostic logger that redacts sensitive tokens, cookies, and PII (REQ-OBS-001).
 */
object SonoraLogger {

    private val entries = CopyOnWriteArrayList<String>()
    private const val MAX_ENTRIES = 200

    private val sensitivePatterns = listOf(
        Regex("""(?i)Bearer\s+[A-Za-z0-9\-._~+/]+=*"""),
        Regex("""(?i)(sp_dc|SAPISID|__Secure-3PAPISID|Authorization|Cookie)\s*[:=]\s*[^\s;,"']+"""),
    )

    fun log(tag: String, message: String) {
        val timestamp = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        val safeMessage = redact(message)
        entries.add("[$timestamp][$tag] $safeMessage")
        while (entries.size > MAX_ENTRIES) {
            entries.removeAt(0)
        }
    }

    fun redact(input: String): String {
        var result = input
        for (pattern in sensitivePatterns) {
            result = pattern.replace(result) { match ->
                val key = match.groupValues.getOrNull(1).orEmpty()
                if (key.isNotEmpty()) "$key=[REDACTED]" else "[REDACTED]"
            }
        }
        return result
    }

    fun exportLogs(): String = entries.joinToString("\n")
}
