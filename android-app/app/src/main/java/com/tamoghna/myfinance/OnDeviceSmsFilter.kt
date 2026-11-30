package com.tamoghna.myfinance

import java.util.Locale

/** Keep aligned with bridge/ingest/otp.py. This runs before SQLite, WorkManager, or network access. */
internal object OnDeviceSmsFilter {
    private val keyword = Regex("\\b(?:otp|one[\\s-]?time[\\s-]?(?:password|passcode|pin|code)|verification\\s+code|security\\s+code|auth(?:entication|ori[sz]ation)?\\s+code|passcode|password|passwd|cvv2?|cvc|m-?pin|t-?pin|i-?pin|pin)\\b", RegexOption.IGNORE_CASE)
    private val codeGiven = listOf(
        Regex("\\bcode\\s*(?:is|:|-)\\s*\\d{4,8}\\b", RegexOption.IGNORE_CASE),
        Regex("\\b\\d{4,8}\\s+is\\s+(?:your|the)\\b", RegexOption.IGNORE_CASE),
        Regex("\\buse\\s+\\d{4,8}\\s+(?:to|for|as)\\b", RegexOption.IGNORE_CASE),
    )
    private val warning = Regex("\\b(?:never|do\\s*not|don't|dont|not\\s+to)\\s+(?:share|disclose|reveal|tell)\\b[^.!\\n]{0,40}", RegexOption.IGNORE_CASE)
    private val codeToken = Regex("(?<![\\w.,/:-])\\d{4,8}(?![\\w,/:-]|\\.\\d)")
    private val notCodeBefore = Regex("(?:rs\\.?|inr|₹|x|\\*|ending(?:\\s+with)?|a/c(?:\\s*no\\.?)?|acct|ac|card(?:\\s*no\\.?)?)\\s*$", RegexOption.IGNORE_CASE)

    fun isSecret(text: String): Boolean {
        val normalized = text.lowercase(Locale.ROOT).split(Regex("\\s+")).joinToString(" ")
        if (codeGiven.any { it.containsMatchIn(normalized) }) return true
        if (keyword.containsMatchIn(warning.replace(normalized, " "))) return true
        return keyword.findAll(normalized).any { match ->
            val start = (match.range.first - 15).coerceAtLeast(0)
            val end = (match.range.last + 16).coerceAtMost(normalized.length)
            codeToken.findAll(normalized.substring(start, end)).any { code ->
                val before = normalized.substring((start + code.range.first - 16).coerceAtLeast(0), start + code.range.first)
                !notCodeBefore.containsMatchIn(before)
            }
        }
    }
}

