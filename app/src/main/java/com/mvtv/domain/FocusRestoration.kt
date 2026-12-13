package com.mvtv.domain

/**
 * Chooses what to focus after a list changes: the same item if it survived, otherwise whatever
 * now sits where it was (the last item if the list shrank past it).
 */
fun focusKeyAfterChange(before: List<String>, after: List<String>, focused: String?): String? {
    if (after.isEmpty()) return null
    if (focused != null && focused in after) return focused
    val index = before.indexOf(focused)
    return if (index < 0) after.first() else after[index.coerceAtMost(after.lastIndex)]
}
