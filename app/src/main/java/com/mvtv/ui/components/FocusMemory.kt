package com.mvtv.ui.components

import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged

/** Remembers which element of a screen had focus so it can be given back. */
class FocusMemory {
    var lastKey: String? = null

    /** False until the screen has placed its own initial focus. */
    var settled = false
    private val requesters = HashMap<String, FocusRequester>()

    fun requester(key: String): FocusRequester = requesters.getOrPut(key) { FocusRequester() }

    /**
     * Focuses what [lastKey] names now, else the first available fallback. Waits a few frames because the target
     * may not be composed yet.
     */
    suspend fun restore(vararg fallbacks: String?) {
        // Read before waiting: the system may focus some other element in the meantime, which
        // would overwrite lastKey with the wrong target.
        val target = lastKey
        repeat(ATTEMPTS) { attempt ->
            withFrameNanos { }
            // Early attempts insist on the preferred target; later ones accept a fallback.
            val keys = if (attempt < ATTEMPTS / 2) {
                listOfNotNull(target ?: fallbacks.firstOrNull { it != null })
            } else {
                listOfNotNull(target, *fallbacks)
            }
            for (key in keys) {
                // Throws if the element is not attached; that just means "try the next one".
                if (runCatching { requesters[key]?.requestFocus() == true }.getOrDefault(false)) return
            }
        }
    }

    private companion object {
        const val ATTEMPTS = 60
    }
}

fun Modifier.remembersFocus(memory: FocusMemory, key: String): Modifier =
    focusRequester(memory.requester(key)).onFocusChanged { if (it.isFocused) memory.lastKey = key }
