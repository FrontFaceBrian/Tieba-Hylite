package com.huanchengfly.tieba.post.ui.common

/**
 * Phase 781: stable LazyColumn keys from item ids.
 *
 * The thread/feed lists keyed items as "${index}_$id",
 * which changes every key when a refresh prepends or
 * reorders, so Compose threw away item identity (full
 * recompose + image rebind) on every refresh. Keying by
 * id alone risks a duplicate-key crash when the server
 * repeats a thread in one list, so repeats get an
 * occurrence suffix: the first occurrence keeps the
 * plain id (stable across refreshes), later ones are
 * "id#2", "id#3", ...
 */
fun stableItemKeys(ids: List<*>): List<String> {
    val seen = HashMap<Any?, Int>()
    return ids.map { id ->
        val occurrence = (seen[id] ?: 0) + 1
        seen[id] = occurrence
        if (occurrence == 1) "$id" else "$id#$occurrence"
    }
}
