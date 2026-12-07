package com.yangzhen.audiotagger.util

sealed interface BilibiliVideoRef {
    data class Bv(val bvid: String, val page: Int = 1) : BilibiliVideoRef
    data class Av(val aid: Long, val page: Int = 1) : BilibiliVideoRef
    data class ShortLink(val url: String, val page: Int = 1) : BilibiliVideoRef
}

object BilibiliLinkParser {

    private val BV = Regex("""(?i)(?<![0-9A-Za-z])bv[0-9A-Za-z]{10}(?![0-9A-Za-z])""")
    private val AV = Regex("""(?i)(?<![0-9A-Za-z])av(\d+)(?![0-9A-Za-z])""")
    private val SHORT = Regex("""(?i)(?:https?://)?(?:b23\.tv|bili2233\.cn)/[A-Za-z0-9]+""")
    private val PAGE = Regex("""(?i)[?&]p=(\d+)""")

    fun parse(input: String): BilibiliVideoRef? {
        val text = input.trim()
        if (text.isEmpty()) return null
        val page = PAGE.find(text)
            ?.groupValues
            ?.getOrNull(1)
            ?.toIntOrNull()
            ?.takeIf { it > 0 }
            ?: 1

        BV.find(text)?.let { match ->
            return BilibiliVideoRef.Bv("BV" + match.value.substring(2), page)
        }

        AV.find(text)?.let { match ->
            val aid = match.groupValues[1].toLongOrNull() ?: return@let
            return BilibiliVideoRef.Av(aid, page)
        }

        SHORT.find(text)?.let { match ->
            val raw = match.value
            val url = when {
                raw.startsWith("http://") -> "https://" + raw.removePrefix("http://")
                raw.startsWith("https://") -> raw
                else -> "https://$raw"
            }
            return BilibiliVideoRef.ShortLink(url, page)
        }

        return null
    }
}
