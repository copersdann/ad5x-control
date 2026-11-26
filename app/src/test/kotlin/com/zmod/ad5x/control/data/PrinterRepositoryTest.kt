package com.zmod.ad5x.control.data

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PrinterRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: PrinterRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val api = PrinterApi {
            AppSettings(host = "127.0.0.1", moonrakerPort = server.port, orcaPort = server.port)
        }
        repository = PrinterRepository(api)
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun dashboardReturnsNullErrorWhenAllEndpointsSucceed() = runBlocking {
        server.enqueue(MockResponse().setBody("""{"result":{"status":{"print_stats":{"state":"ready"}}}}"""))
        server.enqueue(MockResponse().setBody("""{"detail":{"status":"ready","matlStationInfo":{"slotInfos":[]}}}"""))
        server.enqueue(MockResponse().setBody("""{"result":[{"filename":"a.gcode","size":10}]}"""))
        val data = repository.dashboard(emptyList())
        assertNull(data.error)
        assertEquals("ready", data.printer.state)
        assertEquals(1, data.files.size)
    }

    @Test
    fun dashboardReportsEmptyOrcaResponse() = runBlocking {
        server.enqueue(MockResponse().setBody("""{"result":{"status":{"print_stats":{"state":"ready"}}}}"""))
        server.enqueue(MockResponse().setBody("{}"))
        server.enqueue(MockResponse().setBody("""{"result":[]}"""))
        val data = repository.dashboard(emptyList())
        assertTrue(data.error?.contains("ORCA_FF") == true)
    }

    @Test
    fun dashboardSkipsFilePollingWhenNotRequested() = runBlocking {
        server.enqueue(MockResponse().setBody("""{"result":{"status":{"print_stats":{"state":"ready"}}}}"""))
        server.enqueue(MockResponse().setBody("""{"detail":{"status":"ready"}}"""))
        val data = repository.dashboard(listOf(GcodeFile("cached.gcode")), includeFiles = false)
        assertEquals(2, server.requestCount)
        assertEquals(1, data.files.size)
        assertEquals("cached.gcode", data.files.first().name)
    }

    @Test
    fun dashboardSkipsMoonWhenWebsocketActive() = runBlocking {
        server.enqueue(MockResponse().setBody("""{"detail":{"status":"printing","printFileName":"a.gcode"}}"""))
        val data = repository.dashboard(
            previousFiles = emptyList(),
            includeFiles = false,
            includeMoon = false,
            previousState = PrinterState(state = "ready", nozzle = 42.0),
        )
        assertEquals(1, server.requestCount)
        assertEquals("ready", data.printer.state)
        assertEquals(42.0, data.printer.nozzle, 0.001)
        assertEquals("printing", data.orca?.status)
    }

    @Test
    fun dashboardCollectsEndpointErrors() = runBlocking {
        repeat(3) { server.enqueue(MockResponse().setResponseCode(500).setBody("boom")) }
        val data = repository.dashboard(emptyList())
        assertTrue(data.error?.contains("Moonraker") == true)
        assertTrue(data.error?.contains("ORCA_FF") == true)
        assertTrue(data.error?.contains("files") == true)
    }
}
