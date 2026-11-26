package com.zmod.ad5x.control.data

import java.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/** All network I/O for AD5X: Moonraker REST + Z-Mod ORCA_FF local API. */
class PrinterApi(
    private val settings: () -> AppSettings,
) {
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private fun moon(path: String): HttpUrl = HttpUrl.Builder()
        .scheme("http").host(settings().host).port(settings().moonrakerPort)
        .addPathSegments(path.trimStart('/')).build()

    private fun orca(path: String): HttpUrl = HttpUrl.Builder()
        .scheme("http").host(settings().host).port(settings().orcaPort)
        .addPathSegments(path.trimStart('/')).build()

    fun cameraUrl(): String = "http://${settings().host}:${settings().cameraPort}/?action=stream"

    /** Generic GET for auxiliary services (ESP32 scale, Spoolman). */
    suspend fun getText(url: String): String = call(Request.Builder().url(url).build())

    private suspend fun call(request: Request): String = withContext(Dispatchers.IO) {
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw RuntimeException("HTTP ${response.code}: ${body.take(240)}")
            body
        }
    }

    private fun post(url: HttpUrl, bodyText: String): Request = Request.Builder()
        .url(url)
        .post(bodyText.toRequestBody("application/json".toMediaType()))
        .build()

    suspend fun sensorStates(): SensorState {
        val url = moon("printer/objects/query").newBuilder()
            .addQueryParameter("filament_motion_sensor ifs_motion_sensor", "")
            .addQueryParameter("filament_switch_sensor head_switch_sensor", "")
            .build()
        val root = json.parseToJsonElement(call(Request.Builder().url(url).build())).jsonObject
        val status = root["result"]?.jsonObject?.get("status")?.jsonObject
        fun obj(key: String): JsonObject? = status?.get(key)?.jsonObject
        val ifs = obj("filament_motion_sensor ifs_motion_sensor")
        val head = obj("filament_switch_sensor head_switch_sensor")
        return SensorState(
            ifsDetected = ifs?.get("filament_detected")?.jsonPrimitive?.content == "true",
            ifsEnabled = ifs?.get("enabled")?.jsonPrimitive?.content == "true",
            headDetected = head?.get("filament_detected")?.jsonPrimitive?.content == "true",
            headEnabled = head?.get("enabled")?.jsonPrimitive?.content == "true",
        )
    }

    suspend fun logTail(path: String, lines: Int = 40): String {
        val encoded = path.split('/').joinToString("/") { java.net.URLEncoder.encode(it, "UTF-8") }
        val text = call(Request.Builder().url(moon("server/files/logs/$encoded")).build())
        return text.split('\n').takeLast(lines).joinToString("\n")
    }

    suspend fun updateStatus(refresh: Boolean): List<UpdateEntry> {
        val url = moon("machine/update/status").newBuilder()
            .addQueryParameter("refresh", refresh.toString()).build()
        val root = json.parseToJsonElement(call(Request.Builder().url(url).build())).jsonObject
        val info = root["result"]?.jsonObject?.get("version_info")?.jsonObject ?: return emptyList()
        return info.entries.mapNotNull { (name, el) ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val version = o["version"]?.jsonPrimitive?.content ?: ""
            val remote = o["remote_version"]?.jsonPrimitive?.content ?: ""
            UpdateEntry(
                name = name,
                version = version,
                remoteVersion = remote,
                channel = o["channel"]?.jsonPrimitive?.content ?: "",
                needsUpdate = version.isNotBlank() && remote.isNotBlank() && version != remote,
            )
        }.sortedBy { it.name }
    }

    suspend fun updateComponent(name: String): String =
        call(post(moon("machine/update/update"), "{\"name\":${json.encodeToString(name)}}"))

    suspend fun systemInfo(): SystemInfo {
        val stats = json.parseToJsonElement(call(Request.Builder().url(moon("machine/proc_stats")).build())).jsonObject
        val printer = json.parseToJsonElement(call(Request.Builder().url(moon("printer/info")).build())).jsonObject
        val r = stats["result"]?.jsonObject
        val p = printer["result"]?.jsonObject
        val cpu = r?.get("system_cpu_usage")?.jsonObject?.get("cpu")?.jsonPrimitive?.doubleOrNull ?: 0.0
        val mem = r?.get("system_memory")?.jsonObject
        return SystemInfo(
            cpu = cpu,
            memUsedMb = (mem?.get("used")?.jsonPrimitive?.doubleOrNull ?: 0.0).toLong() / 1024,
            memTotalMb = (mem?.get("total")?.jsonPrimitive?.doubleOrNull ?: 0.0).toLong() / 1024,
            uptimeSec = r?.get("system_uptime")?.jsonPrimitive?.doubleOrNull ?: 0.0,
            klipperState = p?.get("state")?.jsonPrimitive?.content ?: "",
            hostname = p?.get("hostname")?.jsonPrimitive?.content ?: "",
            websocketConnections = r?.get("websocket_connections")?.jsonPrimitive?.intOrNull ?: 0,
        )
    }

    suspend fun history(limit: Int = 20): HistoryResult {
        val url = moon("server/history/list").newBuilder().addQueryParameter("limit", limit.toString()).build()
        val root = json.parseToJsonElement(call(Request.Builder().url(url).build())).jsonObject
        return json.decodeFromString<HistoryResult>(root["result"]?.toString() ?: "{}")
    }

    suspend fun macros(): List<String> {
        val root = json.parseToJsonElement(call(Request.Builder().url(moon("printer/objects/list")).build())).jsonObject
        val objects = root["result"]?.jsonObject?.get("objects")?.jsonArray ?: return emptyList()
        return objects.mapNotNull { el ->
            val s = el.jsonPrimitive.content
            s.takeIf { it.startsWith("gcode_macro ") }?.removePrefix("gcode_macro ")
        }.sorted()
    }

    suspend fun bedMeshProfiles(): List<String> {
        val url = moon("printer/objects/query").newBuilder().addQueryParameter("bed_mesh", "").build()
        val root = json.parseToJsonElement(call(Request.Builder().url(url).build())).jsonObject
        val profiles = root["result"]?.jsonObject?.get("status")?.jsonObject
            ?.get("bed_mesh")?.jsonObject?.get("profiles")?.jsonObject ?: return emptyList()
        return profiles.keys.toList().sorted()
    }

    suspend fun spoolmanSetWeight(id: Int, remaining: Double): String {
        val url = "${settings().spoolmanBaseUrl.trimEnd('/')}/api/v1/spool/$id"
        val body = "{\"remaining_weight\":$remaining}".toRequestBody("application/json".toMediaType())
        return call(Request.Builder().url(url).patch(body).build())
    }

    suspend fun bedMesh(): MeshProfile? {
        val url = moon("printer/objects/query").newBuilder().addQueryParameter("bed_mesh", "").build()
        val root = json.parseToJsonElement(call(Request.Builder().url(url).build())).jsonObject
        val bm = root["result"]?.jsonObject?.get("status")?.jsonObject?.get("bed_mesh")?.jsonObject ?: return null
        val profiles = bm["profiles"]?.jsonObject ?: return null
        val chosen = profiles["auto"]?.jsonObject ?: profiles.values.firstOrNull() as? JsonObject ?: return null
        val pts = chosen["points"]?.jsonArray?.mapNotNull { row ->
            (row as? JsonArray)?.mapNotNull { it.jsonPrimitive.doubleOrNull }
        }?.filter { it.isNotEmpty() } ?: return null
        val params = chosen["mesh_params"]?.jsonObject
        fun d(key: String) = params?.get(key)?.jsonPrimitive?.doubleOrNull ?: 0.0
        return MeshProfile(
            name = if (profiles["auto"] != null) "auto" else profiles.keys.first(),
            points = pts,
            minX = d("min_x"), maxX = d("max_x"), minY = d("min_y"), maxY = d("max_y"),
        )
    }

    /** ORCA_FF emulates the native screen; Moonraker print_stats does not see these prints. */
    suspend fun orcaDetail(): OrcaDetail {
        val s = settings()
        val body = "{\"serialNumber\":\"${s.serial}\",\"checkCode\":\"${s.apiKey}\"}"
        val request = Request.Builder().url(orca("detail"))
            .header("Content-Type", "application/json")
            .header("serialNumber", s.serial)
            .header("checkCode", s.apiKey)
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()
        return json.decodeFromString<OrcaDetailResponse>(call(request)).detail
            ?: throw RuntimeException("Empty ORCA_FF response")
    }

    suspend fun moonState(): PrinterState {
        val url = moon("printer/objects/query").newBuilder()
            .addQueryParameter("print_stats", "")
            .addQueryParameter("virtual_sdcard", "")
            .addQueryParameter("extruder", "")
            .addQueryParameter("heater_bed", "")
            .addQueryParameter("toolhead", "")
            .build()
        val root = json.parseToJsonElement(call(Request.Builder().url(url).build())).jsonObject
        val status = root["result"]?.jsonObject?.get("status")?.jsonObject
            ?: return PrinterState(state = "error")
        return parseStatus(status)
    }

    /** Shared parser for HTTP object queries and WebSocket status deltas. */
    fun parseStatus(status: JsonObject, base: PrinterState = PrinterState()): PrinterState {
        val ps = status["print_stats"]?.jsonObject
        val sd = status["virtual_sdcard"]?.jsonObject
        val ext = status["extruder"]?.jsonObject
        val bed = status["heater_bed"]?.jsonObject
        val th = status["toolhead"]?.jsonObject
        fun str(obj: JsonObject?, key: String, fallback: String): String =
            obj?.get(key)?.jsonPrimitive?.content ?: fallback
        fun num(obj: JsonObject?, key: String, fallback: Double): Double =
            obj?.get(key)?.jsonPrimitive?.doubleOrNull ?: fallback
        fun int(obj: JsonObject?, key: String, fallback: Int): Int =
            obj?.get(key)?.jsonPrimitive?.intOrNull ?: fallback
        return base.copy(
            state = str(ps, "state", base.state),
            filename = str(ps, "filename", base.filename),
            message = str(ps, "message", base.message),
            nozzle = num(ext, "temperature", base.nozzle),
            nozzleTarget = num(ext, "target", base.nozzleTarget),
            bed = num(bed, "temperature", base.bed),
            bedTarget = num(bed, "target", base.bedTarget),
            progress = num(sd, "progress", base.progress),
            filamentUsed = num(ps, "filament_used", base.filamentUsed),
            printDuration = num(ps, "print_duration", base.printDuration),
            layer = int(ps?.get("info")?.jsonObject, "current_layer", base.layer),
            totalLayer = int(ps?.get("info")?.jsonObject, "total_layer", base.totalLayer),
            extruder = str(th, "extruder", base.extruder),
        )
    }

    suspend fun listFiles(): List<GcodeFile> {
        val url = moon("server/files/list").newBuilder().addQueryParameter("root", "gcodes").build()
        val root = json.parseToJsonElement(call(Request.Builder().url(url).build())).jsonObject
        // Moonraker returns either {"result":{... "files":[...]}} or {"result":[...]} depending
        // on version; support both so the app never crashes on a differently-shaped reply.
        val arr: JsonArray = when (val r = root["result"]) {
            is JsonArray -> r
            is JsonObject -> r["files"]?.jsonArray ?: JsonArray(emptyList())
            else -> JsonArray(emptyList())
        }
        return arr.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val name = (o["filename"] ?: o["path"])?.jsonPrimitive?.content ?: return@mapNotNull null
            GcodeFile(
                name = name,
                size = o["size"]?.jsonPrimitive?.doubleOrNull?.toLong() ?: 0,
                modified = o["modified"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                slicer = o["slicer"]?.jsonPrimitive?.content ?: "",
            )
        }.sortedByDescending { it.modified }
    }

    suspend fun fileMetadata(name: String): FileMetadata {
        val url = moon("server/files/metadata").newBuilder()
            .addQueryParameter("filename", name).build()
        val root = json.parseToJsonElement(call(Request.Builder().url(url).build())).jsonObject
        val body = root["result"]?.toString() ?: "{}"
        return json.decodeFromString(body)
    }

    fun thumbnailUrl(relativePath: String): String {
        val encoded = relativePath.split('/').joinToString("/") { java.net.URLEncoder.encode(it, "UTF-8") }
        return "${moon("server/files/gcodes/$encoded")}"
    }

    suspend fun console(script: String): String {
        val body = "{\"script\":${json.encodeToString(script)}}"
        return call(post(moon("printer/gcode/script"), body))
    }

    suspend fun job(action: String): String {
        require(action in setOf("pause", "resume", "cancel", "start"))
        if (action == "start") throw IllegalArgumentException("Use startFile()")
        return call(post(moon("printer/print/$action"), "{}"))
    }

    /** Start via Moonraker; mapping must be applied by Z-Mod/Orca before this call. */
    suspend fun startFile(filename: String): String =
        call(post(moon("printer/print/start"), "{\"filename\":${json.encodeToString(filename)}}"))

    suspend fun uploadMoonraker(name: String, bytes: ByteArray): String {
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("root", "gcodes")
            .addFormDataPart("file", name, bytes.toRequestBody("application/octet-stream".toMediaType()))
            .build()
        return call(Request.Builder().url(moon("server/files/upload")).post(body).build())
    }

    /**
     * Exact OrcaSlicer FlashForge upload (ORCA_FF): multipart `gcodeFile` + mapping headers.
     */
    suspend fun uploadOrca(name: String, bytes: ByteArray, slotId: Int, printNow: Boolean): String {
        val s = settings()
        val mapping = "[{\"toolId\":0,\"slotId\":$slotId,\"materialName\":\"PETG\"," +
            "\"toolMaterialColor\":\"#26A69A\",\"slotMaterialColor\":\"#26A69A\"}]"
        val encoded = Base64.getEncoder().encodeToString(mapping.toByteArray())
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("gcodeFile", name, bytes.toRequestBody("application/octet-stream".toMediaType()))
            .build()
        val request = Request.Builder().url(orca("uploadGcode"))
            .header("serialNumber", s.serial)
            .header("checkCode", s.apiKey)
            .header("fileSize", bytes.size.toString())
            .header("printNow", printNow.toString())
            .header("levelingBeforePrint", "true")
            .header("flowCalibration", "false")
            .header("firstLayerInspection", "false")
            .header("timeLapseVideo", "false")
            .header("useMatlStation", "true")
            .header("gcodeToolCnt", "1")
            .header("materialMappings", encoded)
            .post(body).build()
        return call(request)
    }

    // ---- IFS helpers (Z-Mod macros) ----
    suspend fun setExtruderSlot(slot: Int) = console("SET_EXTRUDER_SLOT SLOT=$slot")
    suspend fun loadSlot(slot: Int) = console("IN_ZCOLOR SLOT=$slot NAPR=0")
    suspend fun changeColor(slot: Int, type: String, hex: String) =
        console("CHANGE_ZCOLOR SLOT=$slot TYPE=$type HEX=${hex.trimStart('#')}")
    suspend fun resetColors() = console("RESET_ZCOLOR")
    suspend fun tare() = console("LOAD_CELL_TARE")
}
