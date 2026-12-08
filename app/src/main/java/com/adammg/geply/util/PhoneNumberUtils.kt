package com.adammg.geply.util

object PhoneNumberUtils {

    /**
     * Normalizes a phone number string by removing spaces, hyphens, parentheses, and dots,
     * while retaining an optional leading '+' for international format.
     */
    fun normalize(rawNumber: String): String {
        val trimmed = rawNumber.trim()
        if (trimmed.isEmpty()) return ""
        val hasPlus = trimmed.startsWith("+")
        val digitsOnly = trimmed.replace(Regex("[^0-9]"), "")
        return if (hasPlus) "+$digitsOnly" else digitsOnly
    }

    /**
     * Checks if two phone numbers match, accounting for national vs international formats.
     */
    fun isSameNumber(num1: String, num2: String): Boolean {
        val n1 = normalize(num1)
        val n2 = normalize(num2)
        if (n1.isEmpty() || n2.isEmpty()) return false
        if (n1 == n2) return true

        // Compare last 7 to 10 digits for standard mobile matching
        val digits1 = n1.replace("+", "")
        val digits2 = n2.replace("+", "")

        return if (digits1.length >= 7 && digits2.length >= 7) {
            digits1.takeLast(7) == digits2.takeLast(7)
        } else {
            digits1 == digits2
        }
    }
}
