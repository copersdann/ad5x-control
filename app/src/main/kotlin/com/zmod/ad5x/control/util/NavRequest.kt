package com.zmod.ad5x.control.util

import kotlinx.coroutines.flow.MutableStateFlow

/** App shortcuts and share intents request a screen via this bridge. */
object NavRequest {
    val target = MutableStateFlow<String?>(null)
    val file = MutableStateFlow<String?>(null)

    fun clear() {
        target.value = null
        file.value = null
    }
}
