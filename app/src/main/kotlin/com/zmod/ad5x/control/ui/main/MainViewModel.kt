package com.zmod.ad5x.control.ui.main

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zmod.ad5x.control.AD5XApp
import com.zmod.ad5x.control.StatusWidgetProvider
import com.zmod.ad5x.control.util.DynamicShortcuts
import com.zmod.ad5x.control.data.AppSettings
import com.zmod.ad5x.control.data.FileMetadata
import com.zmod.ad5x.control.data.HistoryResult
import com.zmod.ad5x.control.data.MeshProfile
import com.zmod.ad5x.control.data.SensorState
import com.zmod.ad5x.control.data.SystemInfo
import com.zmod.ad5x.control.data.UpdateEntry
import com.zmod.ad5x.control.data.TempSample
import com.zmod.ad5x.control.data.GcodeFile
import com.zmod.ad5x.control.data.OrcaDetail
import com.zmod.ad5x.control.data.OrcaSlot
import com.zmod.ad5x.control.data.PrinterState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class UiState(
    val settings: AppSettings = AppSettings(),
    val printer: PrinterState = PrinterState(),
    val orca: OrcaDetail? = null,
    val slots: List<OrcaSlot> = emptyList(),
    val files: List<GcodeFile> = emptyList(),
    val loading: Boolean = false,
    val busy: Boolean = false,
    val error: String? = null,
    val lastAction: String = "",
    val scaleText: String = "—",
    val spoolText: String = "—",
    val connected: Boolean = false,
    val activeSlot: Int = 2,
    val previewFile: FileMetadata? = null,
    val history: HistoryResult = HistoryResult(),
    val macros: List<String> = emptyList(),
    val mesh: MeshProfile? = null,
    val system: SystemInfo? = null,
    val tempHistory: List<TempSample> = emptyList(),
    val updates: List<UpdateEntry> = emptyList(),
    val consoleHistory: List<String> = emptyList(),
    val sensors: SensorState? = null,
    val logText: String = "",
    val meshProfiles: List<String> = emptyList(),
    val wsConnected: Boolean = false,
)

/** UI layer: only exposes StateFlow + intent-like methods; all work is in domain use cases. */
class MainViewModel(application: Application) : ViewModel() {
    private val app = application.applicationContext
    private val c = (application as AD5XApp).container
    private val _uiState = MutableStateFlow(UiState(settings = c.settings.value))
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()
    private var ws: com.zmod.ad5x.control.data.PrinterWebSocket? = null

    init {
        viewModelScope.launch {
            c.settingsFlow.collect { s -> _uiState.value = _uiState.value.copy(settings = s) }
        }
        viewModelScope.launch {
            while (isActive) {
                if (c.settings.value.autoRefresh) {
                    doRefresh(
                        includeFiles = false,
                        includeMoon = !_uiState.value.wsConnected,
                    )
                }
                delay(c.settings.value.pollSeconds * 1000L)
            }
        }
        ws = c.webSocket(
            scope = viewModelScope,
            currentState = { _uiState.value.printer },
            onStatus = { state -> onWebSocketStatus(state) },
            onConnection = { connected ->
                _uiState.value = _uiState.value.copy(wsConnected = connected)
            },
        )
        ws?.connect()
    }

    private fun onWebSocketStatus(state: com.zmod.ad5x.control.data.PrinterState) {
        val sample = TempSample(System.currentTimeMillis(), state.nozzle, state.bed)
        val history = (_uiState.value.tempHistory + sample).takeLast(60)
        _uiState.value = _uiState.value.copy(printer = state, tempHistory = history)
        com.zmod.ad5x.control.StatusWidgetProvider.update(
            app,
            status = state.state,
            file = _uiState.value.orca?.printFileName ?: state.filename,
            progress = (state.progress * 100).toInt(),
            temps = "${state.nozzle.toInt()}° / ${state.bed.toInt()}°",
            mode = c.settings.value.widgetMode,
        )
    }

    override fun onCleared() {
        ws?.disconnect()
        super.onCleared()
    }

    fun refresh() = viewModelScope.launch { doRefresh(includeFiles = true) }

    fun loadFiles() = action("Файлы обновлены") {
        val list = withContext(Dispatchers.IO) { c.filesList() }
        _uiState.value = _uiState.value.copy(files = list)
    }

    private suspend fun doRefresh(includeFiles: Boolean, includeMoon: Boolean = true) {
        _uiState.value = _uiState.value.copy(loading = true)
        val d = withContext(Dispatchers.IO) {
            c.dashboard(
                previousFiles = _uiState.value.files,
                includeFiles = includeFiles,
                includeMoon = includeMoon,
                previousState = _uiState.value.printer,
            )
        }
        val sample = TempSample(
            time = System.currentTimeMillis(),
            nozzle = d.orca?.rightTemp ?: d.printer.nozzle,
            bed = d.orca?.platTemp ?: d.printer.bed,
        )
        val history = (_uiState.value.tempHistory + sample).takeLast(60)
        _uiState.value = _uiState.value.copy(
            printer = d.printer,
            orca = d.orca,
            slots = d.orca?.matlStationInfo?.slotInfos ?: emptyList(),
            files = d.files,
            loading = false,
            connected = d.error == null,
            error = d.error?.takeIf { it.isNotBlank() },
            tempHistory = history,
        )
        StatusWidgetProvider.update(
            app,
            status = d.orca?.status ?: d.printer.state,
            file = d.orca?.printFileName ?: d.printer.filename,
            progress = ((d.orca?.printProgress ?: d.printer.progress) * 100).toInt(),
            temps = "${(d.orca?.rightTemp ?: d.printer.nozzle).toInt()}° / ${(d.orca?.platTemp ?: d.printer.bed).toInt()}°",
            mode = c.settings.value.widgetMode,
        )
    }

    fun saveSettings(s: AppSettings) = viewModelScope.launch {
        c.saveSettings(s)
        _uiState.value = _uiState.value.copy(lastAction = "Настройки сохранены")
        ws?.disconnect()
        ws?.connect()
        refresh()
    }

    fun setTheme(theme: String) = viewModelScope.launch {
        val s = c.settings.value.copy(theme = theme)
        c.saveSettings(s)
        _uiState.value = _uiState.value.copy(lastAction = "Тема: $theme")
    }

    private fun action(text: String, block: suspend () -> Unit) = viewModelScope.launch {
        _uiState.value = _uiState.value.copy(busy = true, error = null, lastAction = text)
        try {
            withContext(Dispatchers.IO) { block() }
            _uiState.value = _uiState.value.copy(lastAction = text)
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(error = "$text: ${e.message}")
        } finally {
            _uiState.value = _uiState.value.copy(busy = false)
            refresh()
        }
    }

    fun pause() = action("Пауза") { c.control.pause() }
    fun resume() = action("Продолжение") { c.control.resume() }
    fun cancel() = action("Отмена печати") { c.control.cancel() }
    fun gcode(script: String) {
        _uiState.value = _uiState.value.copy(
            consoleHistory = (listOf(script) + _uiState.value.consoleHistory).take(30)
        )
        action("Команда: $script") { c.gcode(script) }
    }

    fun clearConsole() {
        _uiState.value = _uiState.value.copy(consoleHistory = emptyList())
    }
    fun setExtruderSlot(slot: Int) {
        _uiState.value = _uiState.value.copy(activeSlot = slot)
        action("T0 → слот $slot") { c.ifs.setExtruderSlot(slot) }
    }
    fun loadSlot(slot: Int) = action("Заправка слота $slot") { c.ifs.loadSlot(slot) }
    fun unloadSlot(slot: Int) = action("Выгрузка слота $slot") { c.gcode("UNLOAD_FILAMENT") }
    fun changeColor(slot: Int, type: String, hex: String) =
        action("Слот $slot: $type #$hex") { c.ifs.changeColor(slot, type, hex) }
    fun resetColors() = action("Сброс цветов") { c.ifs.resetColors() }
    fun tare() = action("Тарировка весов") { c.ifs.tare() }
    fun startFile(name: String) = action("Старт: $name") { c.control.start(name) }
    fun uploadOrca(name: String, bytes: ByteArray, slot: Int) =
        action("Загрузка $name → слот $slot") { c.files.upload(name, bytes, slot) }
    fun uploadMoonraker(name: String, bytes: ByteArray) =
        action("Загрузка $name в Moonraker") { c.files.uploadToMoonraker(name, bytes) }

    fun openPreview(name: String) = viewModelScope.launch {
        _uiState.value = _uiState.value.copy(busy = true)
        try {
            val meta = withContext(Dispatchers.IO) { c.files.metadata(name) }
            _uiState.value = _uiState.value.copy(previewFile = meta, busy = false)
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(error = "Метаданные: ${e.message}", busy = false)
        }
    }

    fun closePreview() {
        _uiState.value = _uiState.value.copy(previewFile = null)
    }

    fun thumbnailUrl(path: String): String = c.thumbnailUrl(path)

    fun loadUpdates(refresh: Boolean = false) = action("Проверка обновлений") {
        val list = withContext(Dispatchers.IO) { c.updates(refresh) }
        _uiState.value = _uiState.value.copy(updates = list)
    }
    fun updateComponent(name: String) = action("Обновление $name") { c.updates.update(name) }
    fun loadMeshProfiles() = action("Профили стола обновлены") {
        val list = withContext(Dispatchers.IO) { c.meshProfiles() }
        _uiState.value = _uiState.value.copy(meshProfiles = list)
    }
    fun setSpoolWeight(id: Int, grams: Double) = action("Вес катушки $id → $grams г") {
        c.spoolWeight(id, grams)
    }
    fun loadSensors() = action("Датчики обновлены") {
        val s = withContext(Dispatchers.IO) { c.sensors() }
        _uiState.value = _uiState.value.copy(sensors = s)
    }
    fun loadLog(path: String) = action("Лог: $path") {
        val text = withContext(Dispatchers.IO) { c.sensors.log(path) }
        _uiState.value = _uiState.value.copy(logText = text)
    }
    fun loadSystem() = action("Система обновлена") {
        val s = withContext(Dispatchers.IO) { c.system() }
        _uiState.value = _uiState.value.copy(system = s)
    }
    fun loadHistory() = action("История загружена") {
        val h = withContext(Dispatchers.IO) { c.history(30) }
        _uiState.value = _uiState.value.copy(history = h)
        DynamicShortcuts.update(app, h.jobs.map { it.filename })
    }
    fun loadMacros() = action("Макросы загружены") {
        val m = withContext(Dispatchers.IO) { c.macros() }
        _uiState.value = _uiState.value.copy(macros = m)
    }
    fun loadMesh() = action("Карта стола загружена") {
        val m = withContext(Dispatchers.IO) { c.bedMesh() }
        _uiState.value = _uiState.value.copy(mesh = m)
    }
    fun runMacro(name: String) = action("Макрос: $name") { c.gcode(name) }
    fun setTemps(nozzle: Int, bed: Int) = action("Температуры $nozzle/$bed") {
        c.gcode("M104 S$nozzle")
        c.gcode("M140 S$bed")
    }

    fun loadScale() = action("Опрос весов") {
        val text = c.aux.scale(c.settings.value.scaleBaseUrl)
        _uiState.value = _uiState.value.copy(scaleText = text.take(500))
    }
    fun loadSpoolman() = action("Опрос Spoolman") {
        val text = c.aux.spoolman(c.settings.value.spoolmanBaseUrl)
        _uiState.value = _uiState.value.copy(spoolText = text.take(500))
    }
}
