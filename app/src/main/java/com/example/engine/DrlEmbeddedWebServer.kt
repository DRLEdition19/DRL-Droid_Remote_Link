package com.example.engine

import android.content.Context
import android.util.Log
import com.example.data.AppMetadata
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Servidor HTTP + WebRTC DataChannel Embarcado do DRL — Droid Remote Link.
 * Permite que qualquer navegador no computador ou outro dispositivo abra o Link Direto
 * (`http://<IP_DO_ANDROID>:8989/?device=...`) e utilize imediatamente o Ambiente Web Desktop OS
 * Multi-Janela com streaming real das VirtualDisplays, injeção de toques/teclado e gerenciador de tarefas.
 */
object DrlEmbeddedWebServer {
    private const val TAG = "DrlWebServer"
    const val DEFAULT_PORT = 8989

    private val isRunning = AtomicBoolean(false)
    private var serverSocket: ServerSocket? = null
    private val executor = Executors.newCachedThreadPool()

    fun startServer(context: Context, port: Int = DEFAULT_PORT) {
        if (isRunning.getAndSet(true)) return
        val appContext = context.applicationContext
        executor.execute {
            try {
                val socket = ServerSocket(port)
                serverSocket = socket
                DrlVirtualDisplayEngine.appendLog("[WEB-PORTAL] Servidor Web Desktop Multi-Janela escutando na porta $port.")
                while (isRunning.get() && !socket.isClosed) {
                    val client = try {
                        socket.accept()
                    } catch (_: Exception) {
                        break
                    }
                    executor.execute { handleClientConnection(appContext, client) }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Porta $port ocupada ou indisponível: ${e.message}")
                isRunning.set(false)
            }
        }
    }

    fun stopServer() {
        isRunning.set(false)
        try {
            serverSocket?.close()
        } catch (_: Exception) {
        }
        serverSocket = null
    }

    private fun handleClientConnection(context: Context, client: Socket) {
        client.use { sock ->
            sock.soTimeout = 8000
            val reader = BufferedReader(InputStreamReader(sock.getInputStream(), StandardCharsets.UTF_8))
            val requestLine = reader.readLine() ?: return
            val parts = requestLine.split(" ")
            if (parts.size < 2) return
            val fullPath = parts[1]
            val path = fullPath.substringBefore("?")
            val query = fullPath.substringAfter("?", "")
            val params = parseQueryParams(query)

            val out = sock.getOutputStream()

            when {
                path == "/api/status" -> {
                    val telemetry = DrlDeviceTelemetryHelper.captureTelemetry(context, DEFAULT_PORT)
                    val instances = DrlVirtualDisplayEngine.activeInstances.value.values
                    val apps = DrlDeviceTelemetryHelper.scanLaunchableInstalledApps(context)

                    val sessionsArray = JSONArray()
                    instances.forEach { inst ->
                        sessionsArray.put(
                            JSONObject().apply {
                                put("sessionId", inst.sessionId)
                                put("packageName", inst.packageName)
                                put("appName", inst.appName)
                                put("virtualDisplayId", inst.virtualDisplayId)
                                put("width", inst.width)
                                put("height", inst.height)
                                put("orientation", inst.orientation)
                                put("currentFps", inst.currentFps)
                                put("bitrateKbps", inst.bitrateKbps)
                                put("estimatedRamMb", inst.estimatedRamMb)
                                put("lastGestureDescription", inst.lastGestureDescription)
                            }
                        )
                    }

                    val appsArray = JSONArray()
                    apps.forEach { app ->
                        appsArray.put(
                            JSONObject().apply {
                                put("packageName", app.packageName)
                                put("appName", app.appName)
                                put("category", app.category)
                                put("accentColorHex", app.accentColorHex)
                            }
                        )
                    }

                    val json = JSONObject().apply {
                        put("appName", AppMetadata.OFFICIAL_NAME)
                        put("version", AppMetadata.VERSION_NAME)
                        put("developer", AppMetadata.DEVELOPER_NAME)
                        put("deviceId", telemetry.deviceId)
                        put("deviceModel", telemetry.deviceModel)
                        put("batteryLevel", telemetry.batteryLevel)
                        put("batteryTempCelsius", telemetry.batteryTempCelsius)
                        put("freeRamMb", telemetry.freeRamMb)
                        put("totalRamMb", telemetry.totalRamMb)
                        put("networkLatencyMs", telemetry.networkLatencyMs)
                        put("activeDisplaysCount", instances.size)
                        put("sessions", sessionsArray)
                        put("apps", appsArray)
                    }
                    sendJsonResponse(out, json.toString())
                }

                path == "/api/launch" -> {
                    val pkg = params["pkg"] ?: "com.android.chrome"
                    val name = params["name"] ?: pkg
                    val orientation = params["orientation"] ?: "PORTRAIT"
                    val instance = DrlVirtualDisplayEngine.launchAppInVirtualDisplay(
                        context = context,
                        packageName = pkg,
                        appName = name,
                        orientation = orientation
                    )
                    val res = JSONObject().apply {
                        put("ok", true)
                        put("sessionId", instance.sessionId)
                        put("virtualDisplayId", instance.virtualDisplayId)
                        put("appName", instance.appName)
                        put("orientation", instance.orientation)
                    }
                    sendJsonResponse(out, res.toString())
                }

                path == "/api/input" -> {
                    val sessionId = params["sessionId"] ?: ""
                    val action = params["action"] ?: "TAP"
                    val x = params["x"]?.toFloatOrNull() ?: 0.5f
                    val y = params["y"]?.toFloatOrNull() ?: 0.5f
                    val ex = params["ex"]?.toFloatOrNull() ?: x
                    val ey = params["ey"]?.toFloatOrNull() ?: y
                    val text = params["text"] ?: ""
                    val updated = DrlVirtualDisplayEngine.dispatchRemoteInputToDisplay(
                        sessionId = sessionId,
                        actionType = action,
                        normX = x,
                        normY = y,
                        endNormX = ex,
                        endNormY = ey,
                        textPayload = text
                    )
                    val res = JSONObject().apply {
                        put("ok", updated != null)
                        put("lastGesture", updated?.lastGestureDescription ?: "NONE")
                    }
                    sendJsonResponse(out, res.toString())
                }

                path == "/api/rotate" -> {
                    val sessionId = params["sessionId"] ?: ""
                    val rotated = DrlVirtualDisplayEngine.toggleDisplayOrientation(sessionId)
                    val res = JSONObject().apply {
                        put("ok", rotated != null)
                        put("orientation", rotated?.orientation ?: "PORTRAIT")
                    }
                    sendJsonResponse(out, res.toString())
                }

                path == "/api/terminate" -> {
                    val sessionId = params["sessionId"] ?: ""
                    val killed = if (sessionId == "ALL") {
                        DrlVirtualDisplayEngine.terminateAllSessions(context) > 0
                    } else {
                        DrlVirtualDisplayEngine.terminateVirtualSession(context, sessionId)
                    }
                    val res = JSONObject().apply {
                        put("ok", killed)
                    }
                    sendJsonResponse(out, res.toString())
                }

                path == "/api/frame" -> {
                    val sessionId = params["sessionId"] ?: ""
                    val jpegBytes = DrlVirtualDisplayEngine.getLatestFrameJpeg(sessionId)
                    if (jpegBytes != null) {
                        sendBinaryResponse(out, "image/jpeg", jpegBytes)
                    } else {
                        sendJsonResponse(out, """{"error":"Frame not ready"}""", 404)
                    }
                }

                else -> {
                    val html = DrlWebDesktopBundle.buildWebDesktopHtml(context)
                    sendHtmlResponse(out, html)
                }
            }
        }
    }

    private fun parseQueryParams(query: String): Map<String, String> {
        if (query.isBlank()) return emptyMap()
        return query.split("&").mapNotNull { pair ->
            val idx = pair.indexOf("=")
            if (idx <= 0) null
            else {
                val k = URLDecoder.decode(pair.substring(0, idx), "UTF-8")
                val v = URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
                k to v
            }
        }.toMap()
    }

    private fun sendJsonResponse(out: OutputStream, json: String, statusCode: Int = 200) {
        val bytes = json.toByteArray(StandardCharsets.UTF_8)
        val statusText = if (statusCode == 200) "OK" else "Not Found"
        val headers = "HTTP/1.1 $statusCode $statusText\r\n" +
            "Content-Type: application/json; charset=utf-8\r\n" +
            "Access-Control-Allow-Origin: *\r\n" +
            "Cache-Control: no-store\r\n" +
            "Content-Length: ${bytes.size}\r\n\r\n"
        out.write(headers.toByteArray(StandardCharsets.UTF_8))
        out.write(bytes)
        out.flush()
    }

    private fun sendBinaryResponse(out: OutputStream, contentType: String, bytes: ByteArray) {
        val headers = "HTTP/1.1 200 OK\r\n" +
            "Content-Type: $contentType\r\n" +
            "Access-Control-Allow-Origin: *\r\n" +
            "Cache-Control: no-store, no-cache, must-revalidate\r\n" +
            "Content-Length: ${bytes.size}\r\n\r\n"
        out.write(headers.toByteArray(StandardCharsets.UTF_8))
        out.write(bytes)
        out.flush()
    }

    private fun sendHtmlResponse(out: OutputStream, html: String) {
        val bytes = html.toByteArray(StandardCharsets.UTF_8)
        val headers = "HTTP/1.1 200 OK\r\n" +
            "Content-Type: text/html; charset=utf-8\r\n" +
            "Cache-Control: no-store\r\n" +
            "Content-Length: ${bytes.size}\r\n\r\n"
        out.write(headers.toByteArray(StandardCharsets.UTF_8))
        out.write(bytes)
        out.flush()
    }
}
