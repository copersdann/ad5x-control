package com.zmod.ad5x.control.di

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import com.zmod.ad5x.control.data.AppSettings
import com.zmod.ad5x.control.data.PreferencesStore
import com.zmod.ad5x.control.data.PrinterState
import com.zmod.ad5x.control.data.PrinterWebSocket
import com.zmod.ad5x.control.data.PrinterApi
import com.zmod.ad5x.control.data.PrinterRepository
import com.zmod.ad5x.control.domain.ControlPrint
import com.zmod.ad5x.control.domain.GetAuxiliaryData
import com.zmod.ad5x.control.domain.GetBedMesh
import com.zmod.ad5x.control.domain.GetDashboard
import com.zmod.ad5x.control.domain.GetFiles
import com.zmod.ad5x.control.domain.GetHistory
import com.zmod.ad5x.control.domain.GetMacros
import com.zmod.ad5x.control.domain.ManageFiles
import com.zmod.ad5x.control.domain.ManageIfs
import com.zmod.ad5x.control.domain.SendGcode
import com.zmod.ad5x.control.domain.GetMeshProfiles
import com.zmod.ad5x.control.domain.GetSensors
import com.zmod.ad5x.control.domain.SetSpoolWeight
import com.zmod.ad5x.control.domain.GetSystemInfo
import com.zmod.ad5x.control.domain.GetUpdates
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking

/** Manual DI container — app-scoped, no heavy DI framework required. */
class AppContainer(context: Context) {
    private val prefs = PreferencesStore(context.applicationContext)

    val settings: MutableStateFlow<AppSettings> = MutableStateFlow(runBlocking { prefs.current() })
    val settingsFlow: StateFlow<AppSettings> = settings

    private val api = PrinterApi { settings.value }
    private val repository = PrinterRepository(api)

    val dashboard = GetDashboard(repository)
    val filesList = GetFiles(repository)
    val control = ControlPrint(repository)
    val gcode = SendGcode(repository)
    val files = ManageFiles(repository)
    val ifs = ManageIfs(repository)
    val aux = GetAuxiliaryData(repository)
    val history = GetHistory(repository)
    val macros = GetMacros(repository)
    val bedMesh = GetBedMesh(repository)
    val system = GetSystemInfo(repository)
    val sensors = GetSensors(repository)
    val meshProfiles = GetMeshProfiles(repository)
    val spoolWeight = SetSpoolWeight(repository)
    val updates = GetUpdates(repository)

    suspend fun saveSettings(value: AppSettings) {
        prefs.save(value)
        settings.value = value
    }

    fun cameraUrl(): String = api.cameraUrl()

    fun webSocket(
        scope: CoroutineScope,
        currentState: () -> PrinterState,
        onStatus: (PrinterState) -> Unit,
        onConnection: (Boolean) -> Unit,
    ) = PrinterWebSocket({ settings.value }, api, scope, currentState, onStatus, onConnection)
    fun thumbnailUrl(path: String): String = api.thumbnailUrl(path)
}
