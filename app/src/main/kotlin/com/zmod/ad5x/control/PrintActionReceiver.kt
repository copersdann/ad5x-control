package com.zmod.ad5x.control

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Notification actions (pause / resume / cancel) handled without opening the UI. */
class PrintActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.getStringExtra("action") ?: return
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val control = (context.applicationContext as AD5XApp).container.control
                when (action) {
                    "pause" -> control.pause()
                    "resume" -> control.resume()
                    "cancel" -> control.cancel()
                }
            } catch (_: Exception) {
            } finally {
                pending.finish()
            }
        }
    }
}
