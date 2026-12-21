package com.huanchengfly.tieba.post.api.models.web

import com.google.gson.JsonElement
import com.google.gson.JsonObject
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
    // Phase 537: labelled candidates so the diagnostic
    // can show which level carried the value (or that
    // every modelled level was null).
    private fun themeColorCandidates():
        List<Pair<String, String?>> {
        val head = activityhead ?: data?.activityhead
        return listOf(
            "head_imgs[0]" to
                head?.headImgs?.firstOrNull()?.themeColor,
            "activityhead" to head?.themeColor,
            "root" to themeColor,
            "data" to data?.themeColor,
        )
    }

    private fun parseThemeColor(raw: String?): Int? {
        val hex = raw?.trim()?.removePrefix("#")
            ?.removePrefix("0x")?.removePrefix("0X")
            ?: return null
        val value = when (hex.length) {
            6 -> hex.toLongOrNull(16)?.plus(0xFF000000L)
            8 -> hex.toLongOrNull(16)
            else -> null
        } ?: return null
        return value.toInt().takeIf { it != 0 }
    }

    fun themeColorArgb(): Int? =
        themeColorCandidates()
            .firstNotNullOfOrNull { parseThemeColor(it.second) }

    /**
     * Phase 537 diagnostic (user screenshots this):
     * raw theme_color at every modelled level plus the
     * parsed result and its source level. All null with
     * a head image present means the field lives at a
     * level this bean does not model.
     */
    fun themeColorDiagnostic(): String {
        val head = activityhead ?: data?.activityhead
        val headLevel = when {
            activityhead != null -> "root"
            data?.activityhead != null -> "data"
            else -> "none"
        }
        val candidates = themeColorCandidates()
        val winner = candidates.firstOrNull {
            parseThemeColor(it.second) != null
        }
        val parsed = winner?.let {
            parseThemeColor(it.second)
        }
        return buildString {
            append("activityhead=").append(headLevel)
            append(" head_imgs=")
                .append(head?.headImgs?.size ?: 0)
            append(" type=")
                .append(head?.headImgs?.firstOrNull()?.type)
            candidates.forEach { (level, raw) ->
                append("\n").append(level)
                    .append(" theme_color=").append(raw)
            }
            append("\nparsed=")
            if (parsed != null) {
                append(
                    "#%08X".format(parsed)
                ).append(" (").append(winner?.first)
                    .append(")")
            } else {
                append("null")
            }
            append(" headImage=")
                .append(if (headImageUrl() != null) "有" else "无")
        }
    }

    fun head(raw: JsonObject? = null): ForumHead =
        ForumHead(
            imageUrl = headImageUrl(),
            themeColorArgb = themeColorArgb(),
            themeColorDiagnostic = themeColorDiagnostic() +
                (raw?.let { "\n" + rawKeysDiagnostic(it) }
                    ?: ""),
        )

    /**
     * Phase 546 diagnostic: the modelled levels were
     * all null on device, so list the raw response keys
     * at root / data / activityhead / head_imgs[0] and
     * every key anywhere whose name mentions theme or
     * colour, with its path, to locate theme_color.
     */
    private fun rawKeysDiagnostic(root: JsonObject): String {
        fun obj(element: JsonElement?): JsonObject? =
            element?.takeIf { it.isJsonObject }?.asJsonObject
        fun keys(label: String, element: JsonElement?): String {
            val jsonObject = obj(element)
                ?: return "$label keys=无"
            return "$label keys=" +
                jsonObject.keySet().joinToString(",")
        }
        val data = obj(root.get("data"))
        val head = obj(root.get("activityhead"))
            ?: obj(data?.get("activityhead"))
        val headImg = head?.get("head_imgs")
            ?.takeIf { it.isJsonArray }
            ?.asJsonArray?.firstOrNull()
        val hits = mutableListOf<String>()
        fun walk(
            element: JsonElement,
            path: String,
            depth: Int,
        ) {
            if (depth > 6 || hits.size >= 12) return
            when {
                element.isJsonObject ->
                    element.asJsonObject.entrySet()
                        .forEach { (key, value) ->
                            val childPath =
                                if (path.isEmpty()) key
                                else "$path.$key"
                            if (key.contains(
                                    "theme", true
                                ) || key.contains(
                                    "color", true
                                ) || key.contains(
                                    "colour", true
                                )
                            ) {
                                hits += childPath + "=" +
                                    value.toString()
                                        .take(40)
                            }
                            walk(value, childPath, depth + 1)
                        }
                element.isJsonArray ->
                    element.asJsonArray.forEachIndexed {
                            index, value ->
                        walk(
                            value,
                            "$path[$index]",
                            depth + 1,
                        )
                    }
            }
        }
        walk(root, "", 0)
        return buildString {
            append(keys("root", root))
            append("\n").append(keys("data", data))
            append("\n")
                .append(keys("activityhead", head))
            append("\n")
                .append(keys("head_imgs[0]", headImg))
            append("\ntheme/color键=")
                .append(
                    if (hits.isEmpty()) "无"
                    else hits.joinToString(" | ")
                )
        }
    }
}

/** Phase 534: head image + official theme colour. */
data class ForumHead(
    val imageUrl: String?,
    val themeColorArgb: Int?,
    // Phase 537: diagnostic text for the forum page.
    val themeColorDiagnostic: String? = null,
)
