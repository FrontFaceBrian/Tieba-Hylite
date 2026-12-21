package com.huanchengfly.tieba.post.api.models.web

import com.google.gson.annotations.SerializedName

/**
 * Phase 411: POST /c/f/frs/frsBottom_pc (captured from PC web).
 * Only the forum head image is consumed: activityhead.head_imgs[0]
 * (type 1 = ConfigBg configured image, 2 = default, anything else
 * = commercial image; when play_url is present cover_url is the
 * still cover). The nesting is not pinned down (root vs data), so
 * both levels are modelled and whichever carries activityhead wins.
 * Numeric fields are read as String: Gson accepts JSON numbers for
 * String fields, and the server is not consistent about quoting.
 */
data class FrsBottomBean(
    val activityhead: ActivityHead? = null,
    val data: Data? = null,
    // Phase 534: official theme colour (6-digit hex, e.g.
    // "114745"). Its exact nesting is not pinned down
    // either, so every level is modelled and the first
    // parseable value wins.
    @SerializedName("theme_color")
    val themeColor: String? = null,
) {
    data class Data(
        val activityhead: ActivityHead? = null,
        @SerializedName("theme_color")
        val themeColor: String? = null,
    )

    data class ActivityHead(
        val type: String? = null,
        @SerializedName("head_imgs")
        val headImgs: List<HeadImg>? = null,
        @SerializedName("theme_color")
        val themeColor: String? = null,
    )

    data class HeadImg(
        val type: String? = null,
        @SerializedName("theme_color")
        val themeColor: String? = null,
        @SerializedName("img_url")
        val imgUrl: String? = null,
        @SerializedName("cover_url")
        val coverUrl: String? = null,
        @SerializedName("play_url")
        val playUrl: String? = null,
    )

    /** Head image URL, or null when the forum has none. */
    fun headImageUrl(): String? {
        val head = (activityhead ?: data?.activityhead)
            ?.headImgs?.firstOrNull() ?: return null
        val raw = if (!head.playUrl.isNullOrBlank()) {
            head.coverUrl?.takeIf { it.isNotBlank() } ?: head.imgUrl
        } else {
            head.imgUrl?.takeIf { it.isNotBlank() } ?: head.coverUrl
        }?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return when {
            raw.startsWith("//") -> "https:$raw"
            raw.startsWith("http://") -> "https://" + raw.removePrefix("http://")
            else -> raw
        }
    }

    /**
     * Phase 534: official theme colour as ARGB, or null
     * when absent/unparseable (caller falls back to
     * Palette extraction). Accepts 6-digit hex with an
     * optional leading '#' and 8-digit ARGB hex.
     */
    fun themeColorArgb(): Int? {
        val head = activityhead ?: data?.activityhead
        val candidates = listOf(
            head?.headImgs?.firstOrNull()?.themeColor,
            head?.themeColor,
            themeColor,
            data?.themeColor,
        )
        for (raw in candidates) {
            val hex = raw?.trim()?.removePrefix("#")
                ?.removePrefix("0x")?.removePrefix("0X")
                ?: continue
            val value = when (hex.length) {
                6 -> hex.toLongOrNull(16)?.plus(0xFF000000L)
                8 -> hex.toLongOrNull(16)
                else -> null
            } ?: continue
            val argb = value.toInt()
            if (argb != 0) return argb
        }
        return null
    }

    fun head(): ForumHead = ForumHead(
        imageUrl = headImageUrl(),
        themeColorArgb = themeColorArgb(),
    )
}

/** Phase 534: head image + official theme colour. */
data class ForumHead(
    val imageUrl: String?,
    val themeColorArgb: Int?,
)
