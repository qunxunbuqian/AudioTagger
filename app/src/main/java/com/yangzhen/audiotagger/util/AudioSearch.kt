package com.yangzhen.audiotagger.util

import java.util.Locale

object AudioSearch {
    fun matches(query: String, vararg fields: String): Boolean {
        val terms = query
            .trim()
            .lowercase(Locale.ROOT)
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
        if (terms.isEmpty()) return true

        val text = fields.joinToString("\n") { it.lowercase(Locale.ROOT) }
        return terms.all(text::contains)
    }
}
