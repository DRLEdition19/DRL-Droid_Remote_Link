package com.example.engine

import android.content.Context
import android.util.Log
import com.example.data.AppMetadata
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Servidor HTTP + WebRTC DataChannel Embarcado do DRL — Droid Remote Link.
 * Permite que qualquer navegador (no próprio smartphone via 127.0.0.1 ou no PC/outro aparelho via IP Wi-Fi LAN)
 * abra o Link Direto (`http://<IP>:8989/?device=...`) e utilize imediatamente o Ambiente Web Desktop OS
 * Multi-Janela com streaming real das VirtualDisplays, injeção de toques/teclado e gerenciador de tarefas.
 */
object DrlEmbeddedWebServer {
    private const val TAG = "DrlWebServer"
    const val DEFAULT_PORT = 8989
    private val CANDIDATE_PORTS = listOf(8989, 8990, 8090, 9898)

    private val isRunning = AtomicBoolean(false)
    private val boundPort = AtomicInteger(DEFAULT_PORT)
    @Volatile
    private var serverSocket: ServerSocket? = null
    private val executor = Executors.newCachedThreadPool()

    fun getActivePort(): Int = boundPort.get()

    fun isServerAlive(): Boolean {
        val sock = serverSocket
        return isRunning.get() && sock != null && !sock.isClosed && sock.isBound
    }

    @Synchronized
    fun startServer(context: Context, preferredPort: Int = DEFAULT_PORT) {
        if (isServerAlive()) return

        isRunning.set(true)
        val appContext = context.applicationContext

        executor.execute {
            var socket: ServerSocket? = null
            val portsToTry = listOf(preferredPort) + CANDIDATE_PORTS.filter { it != preferredPort }

            for (candidate in portsToTry) {
                try {
                    val candidateSocket = ServerSocket()
                    candidateSocket.reuseAddress = true
                    candidateSocket.bind(InetSocketAddress("0.0.0.0", candidate), 50)
                    socket = candidateSocket
                    boundPort.set(candidate)
                    break
                } catch (e: Exception) {
                    Log.w(TAG, "Porta $candidate ocupada, tentando próxima porta: ${e.message}")
                }
            }

            if (socket == null) {
                Log.e(TAG, "Não foi possível abrir nenhuma porta HTTP para o servidor Web DRL.")
                isRunning.set(false)
                return@execute
            }

            serverSocket = socket
            val activePort = boundPort.get()
            DrlVirtualDisplayEngine.appendLog(
                "[WEB-PORTAL] Servidor Web Desktop Multi-Janela ONLINE em 0.0.0.0:$activePort (Local: http://127.0.0.1:$activePort)."
            )

            try {
                while (isRunning.get() && !socket.isClosed) {
                    val client = try {
                        socket.accept()
                    } catch (_: Exception) {
                        if (!isRunning.get() || socket.isClosed) break
                        continue
                    }
                    executor.execute {
                        try {
                            handleClientConnection(appContext, client)
                        } catch (e: Exception) {
                            Log.w(TAG, "Erro ao processar requisição HTTP: ${e.message}")
                        }
                    }
                }
            } finally {
                isRunning.set(false)
            }
        }
    }

    @Synchronized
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
            sock.soTimeout = 10000
            sock.tcpNoDelay = true
            val reader = BufferedReader(InputStreamReader(sock.getInputStream(), StandardCharsets.UTF_8))
            val requestLine = reader.readLine() ?: return

            // CRÍTICO: Drenar todos os cabeçalhos HTTP enviados pelo navegador (Chrome/Safari/Edge)
            // antes de responder e fechar o socket. Fechar o socket sem consumir os headers gera TCP RST (ERR_CONNECTION_RESET).
            while (true) {
                val headerLine = reader.readLine() ?: break
                if (headerLine.isEmpty()) break
            }

            val parts = requestLine.split(" ")
            if (parts.size < 2) return
            val method = parts[0].uppercase()
            val fullPath = parts[1]
            val path = fullPath.substringBefore("?")
            val query = fullPath.substringAfter("?", "")
            val params = parseQueryParams(query)

            val out = sock.getOutputStream()

            if (method == "OPTIONS") {
                sendCorsPreflightResponse(out)
                return
            }

            when {
                path == "/favicon.ico" -> {
                    val svgBytes = DrlWebDesktopBundle.DRL_CUSTOM_SVG_ICON.trim().toByteArray(StandardCharsets.UTF_8)
                    sendBinaryResponse(out, "image/svg+xml", svgBytes)
                }

                path == "/api/status" -> {
                    val telemetry = DrlDeviceTelemetryHelper.captureTelemetry(context, boundPort.get())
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
                                put("appLive", DrlVirtualDisplayEngine.isSessionAppCurrentlyLive(inst.sessionId))
                                put("isolationMode", DrlVirtualDisplayEngine.getSessionIsolationStatus(inst.sessionId))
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
                        put("localIpAddress", telemetry.localIpAddress)
                        put("localServerPort", boundPort.get())
                        put("accessibilityEnabled", telemetry.accessibilityEnabled)
                        put("activeDisplaysCount", instances.size)
                        put("sessions", sessionsArray)
                        put("apps", appsArray)
                    }
                    sendJsonResponse(out, json.toString())
                }

                path == "/api/launch" -> {
                    val pkg = params["pkg"] ?: "com.android.settings"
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
                        put("packageName", instance.packageName)
                        put("virtualDisplayId", instance.virtualDisplayId)
                        put("appName", instance.appName)
                        put("orientation", instance.orientation)
                        put("currentFps", instance.currentFps)
                        put("width", instance.width)
                        put("height", instance.height)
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
                        context = context,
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

                path == "/api/focus" -> {
                    val sessionId = params["sessionId"] ?: ""
                    val focused = DrlVirtualDisplayEngine.focusSessionApp(context, sessionId)
                    val res = JSONObject().apply {
                        put("ok", focused)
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
                    // Se ainda não houver nenhuma VirtualDisplay aberta quando o usuário abrir o Link Direto,
                    // garante que a interface já tenha os apps carregados e prontos para abrir com 1 toque.
                    val html = DrlWebDesktopBundle.buildWebDesktopHtml(context)
                    sendHtmlResponse(out, html)
                }
            }

            try {
                out.flush()
                sock.shutdownOutput()
            } catch (_: Exception) {
            }
        }
    }

    private fun parseQueryParams(query: String): Map<String, String> {
        if (query.isBlank()) return emptyMap()
        return query.split("&").mapNotNull { pair ->
            val idx = pair.indexOf("=")
            if (idx <= 0) null
            else {
                try {
                    val k = URLDecoder.decode(pair.substring(0, idx), "UTF-8")
                    val v = URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
                    k to v
                } catch (_: Exception) {
                    null
                }
            }
        }.toMap()
    }

    private fun sendCorsPreflightResponse(out: OutputStream) {
        val headers = "HTTP/1.1 204 No Content\r\n" +
            "Access-Control-Allow-Origin: *\r\n" +
            "Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n" +
            "Access-Control-Allow-Headers: *\r\n" +
            "Access-Control-Allow-Private-Network: true\r\n" +
            "Connection: close\r\n\r\n"
        out.write(headers.toByteArray(StandardCharsets.UTF_8))
        out.flush()
    }

    private fun sendJsonResponse(out: OutputStream, json: String, statusCode: Int = 200) {
        val bytes = json.toByteArray(StandardCharsets.UTF_8)
        val statusText = if (statusCode == 200) "OK" else "Not Found"
        val headers = "HTTP/1.1 $statusCode $statusText\r\n" +
            "Content-Type: application/json; charset=utf-8\r\n" +
            "Access-Control-Allow-Origin: *\r\n" +
            "Access-Control-Allow-Private-Network: true\r\n" +
            "Cache-Control: no-store, no-cache, must-revalidate\r\n" +
            "Connection: close\r\n" +
            "Content-Length: ${bytes.size}\r\n\r\n"
        out.write(headers.toByteArray(StandardCharsets.UTF_8))
        out.write(bytes)
        out.flush()
    }

    private fun sendBinaryResponse(out: OutputStream, contentType: String, bytes: ByteArray) {
        val headers = "HTTP/1.1 200 OK\r\n" +
            "Content-Type: $contentType\r\n" +
            "Access-Control-Allow-Origin: *\r\n" +
            "Access-Control-Allow-Private-Network: true\r\n" +
            "Cache-Control: no-store, no-cache, must-revalidate\r\n" +
            "Connection: close\r\n" +
            "Content-Length: ${bytes.size}\r\n\r\n"
        out.write(headers.toByteArray(StandardCharsets.UTF_8))
        out.write(bytes)
        out.flush()
    }

    private fun sendHtmlResponse(out: OutputStream, html: String) {
        val bytes = html.toByteArray(StandardCharsets.UTF_8)
        val headers = "HTTP/1.1 200 OK\r\n" +
            "Content-Type: text/html; charset=utf-8\r\n" +
            "Access-Control-Allow-Origin: *\r\n" +
            "Access-Control-Allow-Private-Network: true\r\n" +
            "Cache-Control: no-store, no-cache, must-revalidate\r\n" +
            "Connection: close\r\n" +
            "Content-Length: ${bytes.size}\r\n\r\n"
        out.write(headers.toByteArray(StandardCharsets.UTF_8))
        out.write(bytes)
        out.flush()
    }
}
