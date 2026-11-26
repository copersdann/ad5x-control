package com.zmod.ad5x.control.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.ad5xDataStore: DataStore<Preferences> by preferencesDataStore("ad5x_settings")

/** Modern persistent settings (DataStore Preferences) — single source of truth. */
class PreferencesStore(private val context: Context) {
    private val ds = context.applicationContext.ad5xDataStore

    val settingsFlow: Flow<AppSettings> = ds.data.map { p ->
        AppSettings(
            host = p[KEY_HOST] ?: "192.168.1.183",
            moonrakerPort = p[KEY_MOON] ?: 7125,
            orcaPort = p[KEY_ORCA] ?: 8898,
            cameraPort = p[KEY_CAM] ?: 8080,
            serial = p[KEY_SERIAL] ?: "zmod",
            apiKey = p[KEY_KEY] ?: "zmod",
            pollSeconds = p[KEY_POLL] ?: 5,
            scaleBaseUrl = p[KEY_SCALE] ?: "http://192.168.1.50",
            spoolmanBaseUrl = p[KEY_SPOOLMAN] ?: "http://192.168.1.183:8765",
            theme = p[KEY_THEME] ?: "system",
            notifyOnFinish = p[KEY_NOTIFY] ?: true,
            monitorService = p[KEY_MONITOR] ?: false,
            dynamicColor = p[KEY_DYNAMIC] ?: false,
            autoRefresh = p[KEY_AUTO_REFRESH] ?: true,
            biometricEnabled = p[KEY_BIOMETRIC] ?: true,
            keepScreenOn = p[KEY_KEEP_ON] ?: false,
            showInternalMacros = p[KEY_INTERNAL_MACROS] ?: false,
            defaultSlot = p[KEY_DEFAULT_SLOT] ?: 2,
            printerAlias = p[KEY_ALIAS] ?: "AD5X",
            dashboardCards = p[KEY_DASHBOARD] ?: "status,temps,chart,control,quick,nav,camera",
            compactMode = p[KEY_COMPACT] ?: false,
            accent = p[KEY_ACCENT] ?: "default",
            widgetMode = p[KEY_WIDGET_MODE] ?: "status",
        )
    }

    suspend fun current(): AppSettings = settingsFlow.first()

    suspend fun save(s: AppSettings) {
        ds.edit { p ->
            p[KEY_HOST] = s.host.trim()
            p[KEY_MOON] = s.moonrakerPort
            p[KEY_ORCA] = s.orcaPort
            p[KEY_CAM] = s.cameraPort
            p[KEY_SERIAL] = s.serial
            p[KEY_KEY] = s.apiKey
            p[KEY_POLL] = s.pollSeconds.coerceIn(1, 60)
            p[KEY_SCALE] = s.scaleBaseUrl
            p[KEY_SPOOLMAN] = s.spoolmanBaseUrl
            p[KEY_THEME] = s.theme
            p[KEY_NOTIFY] = s.notifyOnFinish
            p[KEY_MONITOR] = s.monitorService
            p[KEY_DYNAMIC] = s.dynamicColor
            p[KEY_AUTO_REFRESH] = s.autoRefresh
            p[KEY_BIOMETRIC] = s.biometricEnabled
            p[KEY_KEEP_ON] = s.keepScreenOn
            p[KEY_INTERNAL_MACROS] = s.showInternalMacros
            p[KEY_DEFAULT_SLOT] = s.defaultSlot
            p[KEY_ALIAS] = s.printerAlias
            p[KEY_DASHBOARD] = s.dashboardCards
            p[KEY_COMPACT] = s.compactMode
            p[KEY_ACCENT] = s.accent
            p[KEY_WIDGET_MODE] = s.widgetMode
        }
    }

    private companion object {
        val KEY_HOST = stringPreferencesKey("host")
        val KEY_MOON = intPreferencesKey("moon_port")
        val KEY_ORCA = intPreferencesKey("orca_port")
        val KEY_CAM = intPreferencesKey("camera_port")
        val KEY_SERIAL = stringPreferencesKey("serial")
        val KEY_KEY = stringPreferencesKey("api_key")
        val KEY_POLL = intPreferencesKey("poll_seconds")
        val KEY_SCALE = stringPreferencesKey("scale_base_url")
        val KEY_SPOOLMAN = stringPreferencesKey("spoolman_base_url")
        val KEY_THEME = stringPreferencesKey("theme")
        val KEY_NOTIFY = androidx.datastore.preferences.core.booleanPreferencesKey("notify_on_finish")
        val KEY_MONITOR = androidx.datastore.preferences.core.booleanPreferencesKey("monitor_service")
        val KEY_DYNAMIC = androidx.datastore.preferences.core.booleanPreferencesKey("dynamic_color")
        val KEY_AUTO_REFRESH = androidx.datastore.preferences.core.booleanPreferencesKey("auto_refresh")
        val KEY_BIOMETRIC = androidx.datastore.preferences.core.booleanPreferencesKey("biometric")
        val KEY_KEEP_ON = androidx.datastore.preferences.core.booleanPreferencesKey("keep_screen_on")
        val KEY_INTERNAL_MACROS = androidx.datastore.preferences.core.booleanPreferencesKey("internal_macros")
        val KEY_DEFAULT_SLOT = intPreferencesKey("default_slot")
        val KEY_ALIAS = stringPreferencesKey("printer_alias")
        val KEY_DASHBOARD = stringPreferencesKey("dashboard_cards")
        val KEY_COMPACT = androidx.datastore.preferences.core.booleanPreferencesKey("compact_mode")
        val KEY_ACCENT = stringPreferencesKey("accent")
        val KEY_WIDGET_MODE = stringPreferencesKey("widget_mode")
    }
}
