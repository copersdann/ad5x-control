package com.zmod.ad5x.control.data

import android.content.Context

/** Lightweight persistent settings (no extra dependency). */
class SettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("ad5x_control", Context.MODE_PRIVATE)

    fun load(): AppSettings = AppSettings(
        host = prefs.getString("host", "192.168.1.183") ?: "192.168.1.183",
        moonrakerPort = prefs.getInt("moonPort", 7125),
        orcaPort = prefs.getInt("orcaPort", 8898),
        cameraPort = prefs.getInt("cameraPort", 8080),
        serial = prefs.getString("serial", "zmod") ?: "zmod",
        apiKey = prefs.getString("apiKey", "zmod") ?: "zmod",
        pollSeconds = prefs.getInt("pollSeconds", 5),
    )

    fun save(s: AppSettings) {
        prefs.edit()
            .putString("host", s.host.trim())
            .putInt("moonPort", s.moonrakerPort)
            .putInt("orcaPort", s.orcaPort)
            .putInt("cameraPort", s.cameraPort)
            .putString("serial", s.serial)
            .putString("apiKey", s.apiKey)
            .putInt("pollSeconds", s.pollSeconds.coerceIn(1, 60))
            .apply()
    }
}
