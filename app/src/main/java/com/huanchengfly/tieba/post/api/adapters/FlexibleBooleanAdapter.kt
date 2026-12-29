package com.huanchengfly.tieba.post.api.adapters

import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.JsonParseException
import com.google.gson.JsonPrimitive
import com.google.gson.JsonSerializationContext
import com.google.gson.JsonSerializer
import java.lang.reflect.Type

/**
 * Phase 728: the V22 form stack sends some booleans as a JSON
 * boolean, some as "true"/"false", some as "1"/"0" (Oolong's
 * ForumGuideResponse notes like_forum_has_more arrives as either
 * a boolean or a string). Gson's default Boolean adapter reads
 * "1" as false, which would silently truncate forumGuide
 * paging to the first page. Accept every spelling.
 */
class FlexibleBooleanAdapter : JsonDeserializer<Boolean>, JsonSerializer<Boolean> {
    @Throws(JsonParseException::class)
    override fun deserialize(
        json: JsonElement?,
        typeOfT: Type?,
        context: JsonDeserializationContext?
    ): Boolean {
        if (json == null || json.isJsonNull) return false
        val primitive = json.takeIf { it.isJsonPrimitive }?.asJsonPrimitive
            ?: return false
        return when {
            primitive.isBoolean -> primitive.asBoolean
            primitive.isNumber -> primitive.asNumber.toDouble() != 0.0
            else -> primitive.asString.trim().let {
                it.equals("true", ignoreCase = true) || it == "1"
            }
        }
    }

    override fun serialize(
        src: Boolean?,
        typeOfSrc: Type?,
        context: JsonSerializationContext?
    ): JsonElement {
        return JsonPrimitive(src == true)
    }
}
