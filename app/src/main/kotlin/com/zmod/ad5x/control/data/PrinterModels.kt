package com.zmod.ad5x.control.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class OrcaSlot(
    val slotId: Int = 0,
    val hasFilament: Boolean = false,
    val materialName: String? = null,
    val materialColor: String? = null,
)

@Serializable
data class MatlStationInfo(
    val slotInfos: List<OrcaSlot> = emptyList(),
)

@Serializable
data class OrcaDetail(
    val name: String? = null,
    val ipAddr: String? = null,
    val status: String? = null,
    val printFileName: String? = null,
    val printProgress: Double? = null,
    val printLayer: Int? = null,
    val targetPrintLayer: Int? = null,
    val rightTemp: Double? = null,
    val rightTargetTemp: Double? = null,
    val platTemp: Double? = null,
    val platTargetTemp: Double? = null,
    @SerialName("errorCode") val errorCode: String? = null,
    val matlStationInfo: MatlStationInfo? = null,
)

@Serializable
data class OrcaDetailResponse(val detail: OrcaDetail? = null)

/** Normalized state shown in the UI, gathered from Moonraker + ORCA_FF. */
data class PrinterState(
    val state: String = "unknown",
    val filename: String = "",
    val message: String = "",
    val nozzle: Double = 0.0,
    val nozzleTarget: Double = 0.0,
    val bed: Double = 0.0,
    val bedTarget: Double = 0.0,
    val progress: Double = 0.0,
    val filamentUsed: Double = 0.0,
    val printDuration: Double = 0.0,
    val layer: Int = 0,
    val totalLayer: Int = 0,
    val extruder: String = "extruder",
)

data class GcodeFile(
    val name: String,
    val size: Long = 0,
    val modified: Double = 0.0,
    val slicer: String = "",
)

@Serializable
data class FileThumbnail(
    val width: Int = 0,
    val height: Int = 0,
    val size: Int = 0,
    @SerialName("relative_path") val relativePath: String = "",
)

@Serializable
data class FileMetadata(
    val filename: String = "",
    val slicer: String = "",
    @SerialName("slicer_version") val slicerVersion: String = "",
    @SerialName("estimated_time") val estimatedTime: Double = 0.0,
    @SerialName("layer_count") val layerCount: Int = 0,
    @SerialName("filament_type") val filamentType: String = "",
    @SerialName("filament_total") val filamentTotal: Double = 0.0,
    val thumbnails: List<FileThumbnail> = emptyList(),
)

data class AppSettings(
    val host: String = "192.168.1.183",
    val moonrakerPort: Int = 7125,
    val orcaPort: Int = 8898,
    val cameraPort: Int = 8080,
    val serial: String = "zmod",
    val apiKey: String = "zmod",
    val pollSeconds: Int = 5,
    val scaleBaseUrl: String = "http://192.168.1.50",
    val spoolmanBaseUrl: String = "http://192.168.1.183:8765",
    val theme: String = "system",
    val notifyOnFinish: Boolean = true,
    val monitorService: Boolean = false,
    val dynamicColor: Boolean = false,
    val autoRefresh: Boolean = true,
    val biometricEnabled: Boolean = true,
    val keepScreenOn: Boolean = false,
    val showInternalMacros: Boolean = false,
    val defaultSlot: Int = 2,
    val printerAlias: String = "AD5X",
    val dashboardCards: String = "status,temps,chart,control,quick,nav,camera",
    val compactMode: Boolean = false,
    val accent: String = "default",
    val widgetMode: String = "status",
)
