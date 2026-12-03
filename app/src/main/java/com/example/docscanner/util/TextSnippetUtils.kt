package com.example.docscanner.util

object TextSnippetUtils {
    fun buildSnippet(
        extractedText: String?,
        query: String,
        radius: Int = 55
    ): String? {
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank() || extractedText.isNullOrBlank()) return null

        val normalized = extractedText.replace(Regex("\\s+"), " ").trim()
        val matchIndex = normalized.indexOf(cleanQuery, ignoreCase = true)
        if (matchIndex < 0) return null

        val start = (matchIndex - radius).coerceAtLeast(0)
        val end = (matchIndex + cleanQuery.length + radius).coerceAtMost(normalized.length)

        val prefix = if (start > 0) "..." else ""
        val suffix = if (end < normalized.length) "..." else ""
        return prefix + normalized.substring(start, end).trim() + suffix
    }
}
