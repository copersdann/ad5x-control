package com.zmod.ad5x.control

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Quick Settings tile: toggles the print monitor service without opening the app. */
class MonitorTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        updateTile()
    }

    override fun onClick() {
        super.onClick()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            val container = (application as AD5XApp).container
            val enabled = container.settings.value.monitorService
            val next = container.settings.value.copy(monitorService = !enabled)
            container.saveSettings(next)
            if (next.monitorService) startMonitor(this@MonitorTileService) else stopMonitor(this@MonitorTileService)
            updateTile()
        }
    }

    private fun updateTile() {
        val tile = qsTile ?: return
        val enabled = (application as AD5XApp).container.settings.value.monitorService
        tile.state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = if (enabled) "AD5X вкл" else "AD5X выкл"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) tile.updateTile()
    }
}
