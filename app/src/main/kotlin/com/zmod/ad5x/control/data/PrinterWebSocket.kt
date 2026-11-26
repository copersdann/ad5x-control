package com.zmod.ad5x.control.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.TimeUnit

/** Real-time Moonraker status via WebSocket, with exponential backoff reconnects. */
class PrinterWebSocket(
    private val settings: () -> AppSettings,
    private val api: PrinterApi,
    private val scope: CoroutineScope,
    private val currentState: () -> PrinterState,
    private val onStatus: (PrinterState) -> Unit,
    private val onConnection: (Boolean) -> Unit,
) {
    private val client = OkHttpClient.Builder().pingInterval(20, TimeUnit.SECONDS).build()
    private val json = Json { ignoreUnknownKeys = true }
    private var socket: WebSocket? = null
    private var reconnectJob: Job? = null
    private var retrySeconds = 1
    private var manuallyClosed = false

    fun connect() {
        manuallyClosed = false
        reconnectJob?.cancel()
        val s = settings()
        val url = "ws://${s.host}:${s.moonrakerPort}/websocket"
        val request = Request.Builder().url(url).build()
        socket?.cancel()
        socket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                retrySeconds = 1
                onConnection(true)
                webSocket.send(
                    "{\"jsonrpc\":\"2.0\",\"method\":\"subscribe\"," +
                        "\"params\":[\"notify_status_update\",\"notify_proc_stat_update\"],\"id\":1}"
                )
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val root = json.parseToJsonElement(text).jsonObject
                    if (root["method"]?.jsonPrimitive?.content != "notify_status_update") return
                    val delta = root["params"]?.jsonArray?.firstOrNull() as? kotlinx.serialization.json.JsonObject
                        ?: return
                    onStatus(api.parseStatus(delta, currentState()))
                } catch (_: Exception) {
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                onConnection(false)
                scheduleReconnect()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                onConnection(false)
                if (!manuallyClosed) scheduleReconnect()
            }
        })
    }

    fun disconnect() {
        manuallyClosed = true
        reconnectJob?.cancel()
        socket?.close(1000, "app closed")
        socket = null
    }

    private fun scheduleReconnect() {
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            delay(retrySeconds * 1000L)
            retrySeconds = (retrySeconds * 2).coerceAtMost(30)
            if (isActive && !manuallyClosed) connect()
        }
    }
}
