package com.zmod.ad5x.control.util

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext

data class SharedFileData(val name: String, val bytes: ByteArray)

/** Bridge between Android ACTION_SEND and the Files screen. */
object SharedFile {
    val pending = MutableStateFlow<SharedFileData?>(null)

    suspend fun accept(context: Context, uri: Uri) = withContext(Dispatchers.IO) {
        var displayName: String? = null
        context.contentResolver.query(uri, null, null, null, null)?.use { c ->
            val idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && c.moveToFirst()) displayName = c.getString(idx)
        }
        val name = displayName ?: uri.lastPathSegment ?: "shared.gcode"
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        if (bytes != null) pending.value = SharedFileData(name, bytes)
    }

    fun consume() {
        pending.value = null
    }
}
