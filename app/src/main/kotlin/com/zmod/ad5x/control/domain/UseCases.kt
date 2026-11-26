package com.zmod.ad5x.control.domain

import com.zmod.ad5x.control.data.GcodeFile
import com.zmod.ad5x.control.data.PrinterRepository

/** Domain layer: each user action is a separate, testable use case. */
class GetDashboard(private val repo: PrinterRepository) {
    suspend operator fun invoke(
        previousFiles: List<GcodeFile> = emptyList(),
        includeFiles: Boolean = true,
        includeMoon: Boolean = true,
        previousState: com.zmod.ad5x.control.data.PrinterState = com.zmod.ad5x.control.data.PrinterState(),
    ) = repo.dashboard(previousFiles, includeFiles, includeMoon, previousState)
}

class GetFiles(private val repo: PrinterRepository) {
    suspend operator fun invoke() = repo.listFiles()
}

class ControlPrint(private val repo: PrinterRepository) {
    suspend fun pause() = repo.pause()
    suspend fun resume() = repo.resume()
    suspend fun cancel() = repo.cancel()
    suspend fun start(name: String) = repo.start(name)
}

class SendGcode(private val repo: PrinterRepository) {
    suspend operator fun invoke(script: String) = repo.console(script)
}

class ManageFiles(private val repo: PrinterRepository) {
    suspend fun upload(name: String, bytes: ByteArray, slot: Int) = repo.upload(name, bytes, slot)
    suspend fun uploadToMoonraker(name: String, bytes: ByteArray) = repo.uploadMoonraker(name, bytes)
    suspend fun metadata(name: String) = repo.fileMetadata(name)
}

class ManageIfs(private val repo: PrinterRepository) {
    suspend fun setExtruderSlot(slot: Int) = repo.setExtruderSlot(slot)
    suspend fun loadSlot(slot: Int) = repo.loadSlot(slot)
    suspend fun changeColor(slot: Int, type: String, hex: String) = repo.changeColor(slot, type, hex)
    suspend fun resetColors() = repo.resetColors()
    suspend fun tare() = repo.tare()
}

class GetUpdates(private val repo: PrinterRepository) {
    suspend operator fun invoke(refresh: Boolean) = repo.updateStatus(refresh)
    suspend fun update(name: String) = repo.updateComponent(name)
}

class GetMeshProfiles(private val repo: PrinterRepository) {
    suspend operator fun invoke() = repo.bedMeshProfiles()
}

class SetSpoolWeight(private val repo: PrinterRepository) {
    suspend operator fun invoke(id: Int, grams: Double) = repo.spoolmanSetWeight(id, grams)
}

class GetSensors(private val repo: PrinterRepository) {
    suspend operator fun invoke() = repo.sensorStates()
    suspend fun log(path: String) = repo.logTail(path)
}

class GetSystemInfo(private val repo: PrinterRepository) {
    suspend operator fun invoke() = repo.systemInfo()
}

class GetHistory(private val repo: PrinterRepository) {
    suspend operator fun invoke(limit: Int = 20) = repo.history(limit)
}

class GetMacros(private val repo: PrinterRepository) {
    suspend operator fun invoke() = repo.macros()
}

class GetBedMesh(private val repo: PrinterRepository) {
    suspend operator fun invoke() = repo.bedMesh()
}

class GetAuxiliaryData(private val repo: PrinterRepository) {
    suspend fun scale(url: String) = repo.scaleWeights(url)
    suspend fun spoolman(url: String) = repo.spoolmanSpools(url)
}
