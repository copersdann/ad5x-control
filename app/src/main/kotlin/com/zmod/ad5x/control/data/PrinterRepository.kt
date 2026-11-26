package com.zmod.ad5x.control.data

/** Repository layer: UI never talks to the network client directly. */
class PrinterRepository(private val api: PrinterApi) {
    suspend fun dashboard(
        previousFiles: List<GcodeFile> = emptyList(),
        includeFiles: Boolean = true,
        includeMoon: Boolean = true,
        previousState: PrinterState = PrinterState(),
    ): DashboardData {
        var state = previousState
        var detail: OrcaDetail? = null
        var files = previousFiles
        val errors = mutableListOf<String>()
        if (includeMoon) {
            try { state = api.moonState() } catch (e: Exception) { errors += "Moonraker: ${e.message}" }
        }
        try { detail = api.orcaDetail() } catch (e: Exception) { errors += "ORCA_FF: ${e.message}" }
        if (includeFiles) {
            try { files = api.listFiles() } catch (e: Exception) { errors += "files: ${e.message}" }
        }
        return DashboardData(state, detail, files, errors.joinToString(" · ").trim().ifBlank { null })
    }

    suspend fun pause() = api.job("pause")
    suspend fun resume() = api.job("resume")
    suspend fun cancel() = api.job("cancel")
    suspend fun start(name: String) = api.startFile(name)
    suspend fun console(script: String) = api.console(script)
    suspend fun history(limit: Int) = api.history(limit)
    suspend fun systemInfo() = api.systemInfo()
    suspend fun sensorStates() = api.sensorStates()
    suspend fun logTail(path: String, lines: Int = 40) = api.logTail(path, lines)
    suspend fun updateStatus(refresh: Boolean) = api.updateStatus(refresh)
    suspend fun updateComponent(name: String) = api.updateComponent(name)
    suspend fun macros() = api.macros()
    suspend fun bedMesh() = api.bedMesh()
    suspend fun fileMetadata(name: String) = api.fileMetadata(name)
    suspend fun listFiles() = api.listFiles()
    suspend fun bedMeshProfiles() = api.bedMeshProfiles()
    suspend fun spoolmanSetWeight(id: Int, remaining: Double) = api.spoolmanSetWeight(id, remaining)
    fun thumbnailUrl(path: String) = api.thumbnailUrl(path)
    suspend fun upload(name: String, bytes: ByteArray, slot: Int) = api.uploadOrca(name, bytes, slot, true)
    suspend fun uploadMoonraker(name: String, bytes: ByteArray) = api.uploadMoonraker(name, bytes)
    suspend fun setExtruderSlot(slot: Int) = api.setExtruderSlot(slot)
    suspend fun loadSlot(slot: Int) = api.loadSlot(slot)
    suspend fun changeColor(slot: Int, type: String, hex: String) = api.changeColor(slot, type, hex)
    suspend fun resetColors() = api.resetColors()
    suspend fun tare() = api.tare()
    suspend fun scaleWeights(baseUrl: String): String = api.getText("$baseUrl/weight")
    suspend fun spoolmanSpools(baseUrl: String): String = api.getText("$baseUrl/api/v1/spool")
    fun cameraUrl() = api.cameraUrl()
}

data class DashboardData(
    val printer: PrinterState,
    val orca: OrcaDetail?,
    val files: List<GcodeFile>,
    val error: String?,
)
