package com.zmod.ad5x.control.data

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Base64

class PrinterApiTest {
    private lateinit var server: MockWebServer
    private lateinit var api: PrinterApi

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = PrinterApi {
            AppSettings(
                host = "127.0.0.1",
                moonrakerPort = server.port,
                orcaPort = server.port,
                cameraPort = server.port,
                serial = "zmod",
                apiKey = "zmod",
            )
        }
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun orcaDetailParsesStatusAndSlots() = runBlocking {
        server.enqueue(MockResponse().setBody(
            """{"detail":{"status":"printing","printFileName":"cube.gcode","printProgress":0.42,"printLayer":5,"targetPrintLayer":10,"rightTemp":255.0,"platTemp":85.0,"matlStationInfo":{"slotInfos":[{"slotId":2,"hasFilament":true,"materialName":"PETG","materialColor":"#26A69A"}]}}}"""
        ))
        val detail = api.orcaDetail()
        assertEquals("printing", detail.status)
        assertEquals("cube.gcode", detail.printFileName)
        assertEquals(1, detail.matlStationInfo?.slotInfos?.size)
        assertEquals(2, detail.matlStationInfo?.slotInfos?.first()?.slotId)
        assertTrue(detail.matlStationInfo?.slotInfos?.first()?.hasFilament == true)
    }

    @Test
    fun moonStateParsesTempsProgressAndLayers() = runBlocking {
        server.enqueue(MockResponse().setBody(
            """{"result":{"status":{"print_stats":{"state":"printing","filename":"a.gcode","filament_used":12.5,"info":{"current_layer":3,"total_layer":20}},"virtual_sdcard":{"progress":0.15},"extruder":{"temperature":250.0,"target":255.0},"heater_bed":{"temperature":80.0,"target":85.0},"toolhead":{"extruder":"extruder"}}}}"""
        ))
        val state = api.moonState()
        assertEquals("printing", state.state)
        assertEquals(250.0, state.nozzle, 0.001)
        assertEquals(85.0, state.bedTarget, 0.001)
        assertEquals(0.15, state.progress, 0.001)
        assertEquals(3, state.layer)
        assertEquals(20, state.totalLayer)
    }

    @Test
    fun listFilesSupportsArrayResponse() = runBlocking {
        server.enqueue(MockResponse().setBody(
            """{"result":[{"filename":"a.gcode","size":1000,"modified":1795689764.0,"slicer":"OrcaSlicer"}]}"""
        ))
        val files = api.listFiles()
        assertEquals(1, files.size)
        assertEquals("a.gcode", files.first().name)
        assertEquals(1000L, files.first().size)
    }

    @Test
    fun listFilesSupportsObjectResponse() = runBlocking {
        server.enqueue(MockResponse().setBody(
            """{"result":{"files":[{"path":"b.3mf","size":2048,"modified":1795689000.0}]}}"""
        ))
        val files = api.listFiles()
        assertEquals(1, files.size)
        assertEquals("b.3mf", files.first().name)
    }

    @Test
    fun orcaUploadSendsMaterialMappingsBase64() = runBlocking {
        server.enqueue(MockResponse().setBody("""{"code":0,"message":"Success"}"""))
        api.uploadOrca("a.gcode", "G28\n".toByteArray(), slotId = 3, printNow = true)
        val request = server.takeRequest()
        assertEquals("/uploadGcode", request.path)
        assertEquals("true", request.getHeader("printNow"))
        assertEquals("1", request.getHeader("gcodeToolCnt"))
        val encoded = request.getHeader("materialMappings") ?: ""
        val decoded = String(Base64.getDecoder().decode(encoded))
        assertTrue(decoded.contains("\"slotId\":3"))
        assertTrue(decoded.contains("\"toolId\":0"))
    }

    @Test
    fun parseStatusDeltaMergesWithCurrentState() {
        val delta = Json.parseToJsonElement(
            """{"print_stats":{"state":"printing","filename":"cube.gcode"},"extruder":{"temperature":255.0}}"""
        ).jsonObject
        val merged = api.parseStatus(delta, PrinterState(state = "ready", nozzle = 20.0, bed = 30.0))
        assertEquals("printing", merged.state)
        assertEquals("cube.gcode", merged.filename)
        assertEquals(255.0, merged.nozzle, 0.001)
        assertEquals(30.0, merged.bed, 0.001)
    }

    @Test
    fun fileMetadataReadsThumbnail() = runBlocking {
        server.enqueue(MockResponse().setBody(
            """{"result":{"filename":"a.gcode","slicer":"OrcaSlicer","slicer_version":"2.5.2","layer_count":125,"estimated_time":1162.0,"thumbnails":[{"width":32,"height":25,"relative_path":".thumbs/a-32x32.png"}]}}"""
        ))
        val meta = api.fileMetadata("a.gcode")
        assertEquals("OrcaSlicer", meta.slicer)
        assertEquals(125, meta.layerCount)
        assertEquals(".thumbs/a-32x32.png", meta.thumbnails.first().relativePath)
    }
}
