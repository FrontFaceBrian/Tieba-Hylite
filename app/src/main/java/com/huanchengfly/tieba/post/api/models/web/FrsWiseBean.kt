package com.huanchengfly.tieba.post.api.models.web

import com.google.gson.annotations.SerializedName

/** Phase 410 TEMP: head image URL plus wise diagnostic text. */
data class ForumHeadImageResult(
    val url: String?,
    val diag: String,
)

/**
 * Phase 409: GET /c/f/frs/wise (the web frs bundle's data source).
 * Only the forum head image is consumed: activityhead.head_imgs[0]
 * (type 1 = ConfigBg configured image, 2 = default, anything else
 * = commercial image; when play_url is present cover_url is the
 * still cover). The nesting is not pinned down (root vs data), so
 * both levels are modelled and whichever carries activityhead wins.
 * Numeric fields are read as String: Gson accepts JSON numbers for
 * String fields, and the server is not consistent about quoting.
 */
data class FrsWiseBean(
    val activityhead: ActivityHead? = null,
    val data: Data? = null,
) {
    data class Data(
        val activityhead: ActivityHead? = null,
    )

    data class ActivityHead(
        val type: String? = null,
        @SerializedName("head_imgs")
        val headImgs: List<HeadImg>? = null,
    )

    data class HeadImg(
        val type: String? = null,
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
}
