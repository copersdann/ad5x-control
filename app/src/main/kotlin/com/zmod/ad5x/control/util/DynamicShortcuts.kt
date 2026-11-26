package com.zmod.ad5x.control.util

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.os.Build
import com.zmod.ad5x.control.MainActivity

/** Dynamic app shortcuts for the most recent prints. */
object DynamicShortcuts {
    fun update(context: Context, filenames: List<String>) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return
        val manager = context.getSystemService(ShortcutManager::class.java) ?: return
        val shortcuts = filenames.take(3).mapIndexed { index, name ->
            ShortcutInfo.Builder(context, "recent_print_$index")
                .setShortLabel("Повтор: ${name.take(18)}")
                .setLongLabel("Повторить печать $name")
                .setIntent(
                    Intent(context, MainActivity::class.java).apply {
                        action = Intent.ACTION_VIEW
                        putExtra("nav", "files")
                        putExtra("file", name)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                )
                .build()
        }
        try { manager.setDynamicShortcuts(shortcuts) } catch (_: Exception) { }
    }
}
