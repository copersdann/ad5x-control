package com.zmod.ad5x.control.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class HistoryJob(
    @SerialName("job_id") val jobId: String = "",
    val filename: String = "",
    val status: String = "",
    @SerialName("start_time") val startTime: Double = 0.0,
    @SerialName("end_time") val endTime: Double = 0.0,
    @SerialName("print_duration") val printDuration: Double = 0.0,
    @SerialName("filament_used") val filamentUsed: Double = 0.0,
    val metadata: HistoryMetadata? = null,
)

@Serializable
data class HistoryMetadata(
    @SerialName("layer_count") val layerCount: Int = 0,
    @SerialName("estimated_time") val estimatedTime: Double = 0.0,
    val slicer: String = "",
)

@Serializable
data class HistoryResult(
    val count: Int = 0,
    val jobs: List<HistoryJob> = emptyList(),
)

data class SensorState(
    val ifsDetected: Boolean = false,
    val headDetected: Boolean = false,
    val ifsEnabled: Boolean = false,
    val headEnabled: Boolean = false,
)

data class UpdateEntry(
    val name: String = "",
    val version: String = "",
    val remoteVersion: String = "",
    val channel: String = "",
    val needsUpdate: Boolean = false,
)

data class TempSample(
    val time: Long = 0,
    val nozzle: Double = 0.0,
    val bed: Double = 0.0,
)

data class SystemInfo(
    val cpu: Double = 0.0,
    val memUsedMb: Long = 0,
    val memTotalMb: Long = 0,
    val uptimeSec: Double = 0.0,
    val klipperState: String = "",
    val hostname: String = "",
    val websocketConnections: Int = 0,
)

data class MeshProfile(
    val name: String = "",
    val points: List<List<Double>> = emptyList(),
    val minX: Double = 0.0,
    val maxX: Double = 0.0,
    val minY: Double = 0.0,
    val maxY: Double = 0.0,
)
