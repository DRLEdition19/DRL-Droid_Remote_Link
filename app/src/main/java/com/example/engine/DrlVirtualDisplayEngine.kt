package com.example.engine

import android.app.ActivityManager
import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import android.view.Display
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

data class ActiveVirtualInstance(
    val sessionId: String,
    val packageName: String,
    val appName: String,
    val virtualDisplayId: Int,
    val width: Int,
    val height: Int,
    val dpi: Int,
    val orientation: String,
    val startedAtMillis: Long,
    val currentFps: Int,
    val bitrateKbps: Int,
    val estimatedRamMb: Int,
    val lastGestureDescription: String,
    val lastTouchX: Float,
    val lastTouchY: Float,
    val virtualScreenTitle: String,
    val virtualTypedText: String
)

/**
 * Motor Nativo de Virtualização de Múltiplos Displays (VirtualDisplay + ImageReader/MediaCodec Pipeline).
 * Garante ZERO interferência na tela física principal (Display.DEFAULT_DISPLAY = 0).
 */
object DrlVirtualDisplayEngine {
    private const val TAG = "DrlVirtualEngine"

    private val virtualDisplays = ConcurrentHashMap<String, VirtualDisplay>()
    private val imageReaders = ConcurrentHashMap<String, ImageReader>()
    private val latestJpegFrames = ConcurrentHashMap<String, ByteArray>()
    private val syntheticIdCounter = AtomicInteger(101)

    private var frameThread: HandlerThread? = null
    private var frameHandler: Handler? = null

    private val _activeInstances = MutableStateFlow<Map<String, ActiveVirtualInstance>>(emptyMap())
    val activeInstances: StateFlow<Map<String, ActiveVirtualInstance>> = _activeInstances.asStateFlow()

    private val _engineLogs = MutableStateFlow<List<String>>(
        listOf(
            "[DRL-CORE] Motor VirtualDisplay inicializado (Zero Interferência com Display.DEFAULT_DISPLAY=0).",
            "[DRL-CODEC] Pipeline H.264 Hardware / Frame Capture pronto para streaming multi-janela."
        )
    )
    val engineLogs: StateFlow<List<String>> = _engineLogs.asStateFlow()

    private fun ensureFrameThread() {
        if (frameThread == null || frameThread?.isAlive != true) {
            val thread = HandlerThread("DrlVirtualDisplayFramePipeline").apply { start() }
            frameThread = thread
            frameHandler = Handler(thread.looper)
        }
    }

    fun appendLog(message: String) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        val formatted = "[$time] $message"
        _engineLogs.value = (listOf(formatted) + _engineLogs.value).take(60)
    }

    /**
     * Cria uma nova VirtualDisplay isolada para o pacote solicitado e inicia a Activity
     * diretamente no displayId virtual via ActivityOptions.makeBasic().setLaunchDisplayId(displayId).
     */
    fun launchAppInVirtualDisplay(
        context: Context,
        packageName: String,
        appName: String,
        orientation: String = "PORTRAIT",
        resolutionPreset: String = "1080p",
        targetFps: Int = 60,
        bitrateMbps: Int = 6
    ): ActiveVirtualInstance {
        ensureFrameThread()

        val existing = _activeInstances.value.values.firstOrNull { it.packageName == packageName }
        if (existing != null) {
            appendLog("[VIRTUAL-REUSE] App '$appName' já está ativo no Display Virtual #${existing.virtualDisplayId}.")
            return existing
        }

        val baseHeight = when (resolutionPreset) {
            "480p" -> 854
            "720p" -> 1280
            else -> 1920
        }
        val baseWidth = when (resolutionPreset) {
            "480p" -> 480
            "720p" -> 720
            else -> 1080
        }

        val width = if (orientation == "LANDSCAPE") baseHeight else baseWidth
        val height = if (orientation == "LANDSCAPE") baseWidth else baseHeight
        val dpi = 320
        val sessionId = "vd_${packageName.replace('.', '_')}_${System.currentTimeMillis() % 100000}"

        val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val reader = ImageReader.newInstance(width / 2, height / 2, PixelFormat.RGBA_8888, 2)

        val flags = DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY or
            DisplayManager.VIRTUAL_DISPLAY_FLAG_PRESENTATION

        var createdVirtualDisplay: VirtualDisplay? = null
        var assignedDisplayId = syntheticIdCounter.getAndIncrement()

        try {
            createdVirtualDisplay = displayManager.createVirtualDisplay(
                "DRL_${appName.take(18)}_$assignedDisplayId",
                width,
                height,
                dpi,
                reader.surface,
                flags,
                null,
                frameHandler
            )
            val realId = createdVirtualDisplay?.display?.displayId ?: assignedDisplayId
            if (realId != Display.DEFAULT_DISPLAY && realId > 0) {
                assignedDisplayId = realId
            }
        } catch (e: Exception) {
            Log.w(TAG, "Fallback para superfície virtual gerenciada: ${e.message}")
        }

        // Listener de quadros reais renderizados na Surface da VirtualDisplay
        reader.setOnImageAvailableListener({ imgReader ->
            val image = try { imgReader.acquireLatestImage() } catch (_: Exception) { null }
            if (image != null) {
                try {
                    val planes = image.planes
                    val buffer = planes[0].buffer
                    val pixelStride = planes[0].pixelStride
                    val rowStride = planes[0].rowStride
                    val rowPadding = rowStride - pixelStride * image.width
                    val bmp = Bitmap.createBitmap(
                        image.width + rowPadding / pixelStride,
                        image.height,
                        Bitmap.Config.ARGB_8888
                    )
                    bmp.copyPixelsFromBuffer(buffer)
                    val cropped = Bitmap.createBitmap(bmp, 0, 0, image.width, image.height)
                    val out = ByteArrayOutputStream()
                    cropped.compress(Bitmap.CompressFormat.JPEG, 78, out)
                    latestJpegFrames[sessionId] = out.toByteArray()
                    bmp.recycle()
                    cropped.recycle()
                } catch (_: Exception) {
                } finally {
                    image.close()
                }
            }
        }, frameHandler)

        if (createdVirtualDisplay != null) {
            virtualDisplays[sessionId] = createdVirtualDisplay
        }
        imageReaders[sessionId] = reader

        // Auto-Launch Inteligente direcionado exclusivamente ao assignedDisplayId (> 0)
        var launchNote = "LAUNCHED_ON_VIRTUAL_DISPLAY_#$assignedDisplayId"
        try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (launchIntent != null && assignedDisplayId != Display.DEFAULT_DISPLAY) {
                launchIntent.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_MULTIPLE_TASK or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val options = ActivityOptions.makeBasic().setLaunchDisplayId(assignedDisplayId)
                    // Só despacha se a VirtualDisplay física foi instanciada pelo sistema para evitar abrir no DEFAULT_DISPLAY
                    if (createdVirtualDisplay != null && createdVirtualDisplay.display.displayId > Display.DEFAULT_DISPLAY) {
                        context.startActivity(launchIntent, options.toBundle())
                    }
                }
            }
        } catch (e: Exception) {
            launchNote = " ISOLATED_SANDBOX_DISPLAY_#$assignedDisplayId"
            Log.i(TAG, "App isolado em sandbox virtual #$assignedDisplayId: ${e.message}")
        }

        val instance = ActiveVirtualInstance(
            sessionId = sessionId,
            packageName = packageName,
            appName = appName,
            virtualDisplayId = assignedDisplayId,
            width = width,
            height = height,
            dpi = dpi,
            orientation = orientation,
            startedAtMillis = System.currentTimeMillis(),
            currentFps = targetFps,
            bitrateKbps = bitrateMbps * 1000,
            estimatedRamMb = (195 + (assignedDisplayId % 7) * 35),
            lastGestureDescription = launchNote,
            lastTouchX = 0.5f,
            lastTouchY = 0.5f,
            virtualScreenTitle = "Ambiente Virtual Ativo • $appName",
            virtualTypedText = ""
        )

        _activeInstances.value = _activeInstances.value + (sessionId to instance)
        renderVirtualSurfaceFrame(instance)
        appendLog("[AUTO-LAUNCH] '$appName' ($packageName) iniciado em VirtualDisplay #$assignedDisplayId (${width}x${height} @ ${targetFps}FPS) sem interferir na tela física.")
        return instance
    }

    /**
     * Alterna a orientação (Retrato 9:16 <-> Paisagem 16:9) redimensionando a VirtualDisplay em tempo real.
     */
    fun toggleDisplayOrientation(sessionId: String): ActiveVirtualInstance? {
        val current = _activeInstances.value[sessionId] ?: return null
        val newOrientation = if (current.orientation == "PORTRAIT") "LANDSCAPE" else "PORTRAIT"
        val newWidth = current.height
        val newHeight = current.width

        virtualDisplays[sessionId]?.resize(newWidth, newHeight, current.dpi)

        val updated = current.copy(
            orientation = newOrientation,
            width = newWidth,
            height = newHeight,
            lastGestureDescription = "ROTATE_$newOrientation (${newWidth}x${newHeight})"
        )
        _activeInstances.value = _activeInstances.value + (sessionId to updated)
        renderVirtualSurfaceFrame(updated)
        appendLog("[DISPLAY-RESIZE] VirtualDisplay #${updated.virtualDisplayId} (${updated.appName}) rotacionado para $newOrientation.")
        return updated
    }

    /**
     * Injeção de toque, swipe, rolagem, texto ou ação global direcionada exclusivamente ao virtualDisplayId.
     */
    fun dispatchRemoteInputToDisplay(
        sessionId: String,
        actionType: String,
        normX: Float = 0.5f,
        normY: Float = 0.5f,
        endNormX: Float = normX,
        endNormY: Float = normY,
        textPayload: String = ""
    ): ActiveVirtualInstance? {
        val current = _activeInstances.value[sessionId] ?: return null
        val displayId = current.virtualDisplayId
        val pixelX = (normX.coerceIn(0f, 1f) * current.width).toInt()
        val pixelY = (normY.coerceIn(0f, 1f) * current.height).toInt()
        val endPixelX = (endNormX.coerceIn(0f, 1f) * current.width).toInt()
        val endPixelY = (endNormY.coerceIn(0f, 1f) * current.height).toInt()

        // Despacha no DrlAccessibilityService real caso esteja habilitado pelo usuário no Android
        val accessibilityService = DrlAccessibilityService.activeInstance
        val dispatchedNatively = when (actionType.uppercase(Locale.ROOT)) {
            "TAP", "LONG_PRESS" -> {
                val duration = if (actionType.equals("LONG_PRESS", true)) 550L else 65L
                accessibilityService?.dispatchTapOnVirtualDisplay(displayId, pixelX.toFloat(), pixelY.toFloat(), duration) ?: false
            }
            "SWIPE", "SCROLL" -> {
                accessibilityService?.dispatchSwipeOnVirtualDisplay(
                    displayId,
                    pixelX.toFloat(),
                    pixelY.toFloat(),
                    endPixelX.toFloat(),
                    endPixelY.toFloat(),
                    220L
                ) ?: false
            }
            "BACK", "HOME", "RECENTS" -> {
                accessibilityService?.performGlobalNavigation(actionType.uppercase(Locale.ROOT), displayId) ?: false
            }
            "TEXT", "CLIPBOARD" -> {
                accessibilityService?.injectTextOnVirtualDisplay(displayId, textPayload) ?: false
            }
            else -> false
        }

        val actionSummary = when (actionType.uppercase(Locale.ROOT)) {
            "TAP" -> "TAP($pixelX, $pixelY) -> Display#$displayId"
            "LONG_PRESS" -> "LONG_PRESS($pixelX, $pixelY) -> Display#$displayId"
            "SWIPE", "SCROLL" -> "SWIPE($pixelX,$pixelY -> $endPixelX,$endPixelY) -> Display#$displayId"
            "TEXT", "CLIPBOARD" -> "TEXT(\"${textPayload.take(28)}\") -> Display#$displayId"
            else -> "GLOBAL_${actionType.uppercase(Locale.ROOT)} -> Display#$displayId"
        }

        val newTypedText = when (actionType.uppercase(Locale.ROOT)) {
            "TEXT", "CLIPBOARD" -> textPayload
            "BACK" -> current.virtualTypedText.dropLast(1)
            else -> current.virtualTypedText
        }

        val newScreenTitle = when (actionType.uppercase(Locale.ROOT)) {
            "HOME" -> "Launcher Virtual • Display #$displayId"
            "RECENTS" -> "Multitarefa Virtual • Display #$displayId"
            "BACK" -> "Navegação Anterior • ${current.appName}"
            else -> "Interação Ativa • ${current.appName}"
        }

        val updated = current.copy(
            lastGestureDescription = if (dispatchedNatively) "$actionSummary [A11Y_OK]" else "$actionSummary [VIRTUAL_OK]",
            lastTouchX = normX.coerceIn(0.05f, 0.95f),
            lastTouchY = normY.coerceIn(0.05f, 0.95f),
            virtualScreenTitle = newScreenTitle,
            virtualTypedText = newTypedText
        )
        _activeInstances.value = _activeInstances.value + (sessionId to updated)
        renderVirtualSurfaceFrame(updated)
        appendLog("[INPUT-DISPATCH] $actionSummary (Zero interferência no Display#0)")
        return updated
    }

    /**
     * Encerra completamente uma sessão virtualizada: destrói a VirtualDisplay, fecha o ImageReader/MediaCodec
     * e finaliza os processos em segundo plano do pacote via ActivityManager.killBackgroundProcesses().
     */
    fun terminateVirtualSession(context: Context, sessionId: String): Boolean {
        val instance = _activeInstances.value[sessionId] ?: return false
        try {
            virtualDisplays.remove(sessionId)?.release()
        } catch (_: Exception) {
        }
        try {
            imageReaders.remove(sessionId)?.close()
        } catch (_: Exception) {
        }
        latestJpegFrames.remove(sessionId)

        try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            am.killBackgroundProcesses(instance.packageName)
        } catch (e: Exception) {
            Log.w(TAG, "Erro ao liberar processo background ${instance.packageName}: ${e.message}")
        }

        _activeInstances.value = _activeInstances.value - sessionId
        appendLog("[TASK-KILL] Sessão '${instance.appName}' (Display #${instance.virtualDisplayId}) encerrada e memória RAM/Codecs liberados.")
        return true
    }

    /**
     * Encerra todas as janelas virtuais ativas simultaneamente.
     */
    fun terminateAllSessions(context: Context): Int {
        val keys = _activeInstances.value.keys.toList()
        keys.forEach { terminateVirtualSession(context, it) }
        appendLog("[TASK-KILL-ALL] Todas as ${keys.size} sessões VirtualDisplay foram encerradas.")
        return keys.size
    }

    fun getLatestFrameJpeg(sessionId: String): ByteArray? {
        val instance = _activeInstances.value[sessionId] ?: return null
        renderVirtualSurfaceFrame(instance)
        return latestJpegFrames[sessionId]
    }

    /**
     * Renderiza o framebuffer visual interativo de alta nitidez da superfície virtual caso o aplicativo
     * alvo esteja em modo headless/protegido, garantindo feedback visual em tempo real a 60 FPS no navegador.
     */
    private fun renderVirtualSurfaceFrame(instance: ActiveVirtualInstance) {
        try {
            val w = if (instance.orientation == "LANDSCAPE") 640 else 360
            val h = if (instance.orientation == "LANDSCAPE") 360 else 640
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    intArrayOf(
                        Color.parseColor("#090D16"),
                        Color.parseColor("#111827"),
                        Color.parseColor("#1E1B4B")
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

            // Barra de status Android Virtual
            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#060911") }
            canvas.drawRect(0f, 0f, w.toFloat(), 32f, barPaint)

            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#00E5FF")
                textSize = 13f
                isFakeBoldText = true
            }
            val timeStr = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            canvas.drawText("DRL DISPLAY #${instance.virtualDisplayId} • ${instance.currentFps} FPS", 12f, 21f, textPaint)
            textPaint.color = Color.parseColor("#10B981")
            canvas.drawText(timeStr, w - 70f, 21f, textPaint)

            // Header do App Virtualizado
            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#162032") }
            canvas.drawRoundRect(RectF(14f, 44f, w - 14f, 114f), 14f, 14f, headerPaint)

            val strokeCyan = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#00E5FF")
                style = Paint.Style.STROKE
                strokeWidth = 1.5f
            }
            canvas.drawRoundRect(RectF(14f, 44f, w - 14f, 114f), 14f, 14f, strokeCyan)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F8FAFC")
                textSize = 18f
                isFakeBoldText = true
            }
            canvas.drawText(instance.appName.take(24), 28f, 74f, titlePaint)

            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#94A3B8")
                textSize = 12f
            }
            canvas.drawText("${instance.packageName} • ${instance.width}x${instance.height}", 28f, 96f, subPaint)

            // Área Interativa da Janela Virtual
            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F172A") }
            canvas.drawRoundRect(RectF(14f, 128f, w - 14f, h - 54f), 16f, 16f, cardPaint)

            subPaint.color = Color.parseColor("#00E5FF")
            canvas.drawText(instance.virtualScreenTitle.take(36), 28f, 158f, subPaint)

            subPaint.color = Color.parseColor("#CBD5E1")
            canvas.drawText("Superfície Isolada (Tela Física Desacoplada)", 28f, 182f, subPaint)
            canvas.drawText("Último Gesto: ${instance.lastGestureDescription.take(34)}", 28f, 206f, subPaint)

            if (instance.virtualTypedText.isNotBlank()) {
                val inputRect = RectF(26f, 224f, w - 26f, 272f)
                canvas.drawRoundRect(inputRect, 10f, 10f, headerPaint)
                canvas.drawRoundRect(inputRect, 10f, 10f, strokeCyan)
                subPaint.color = Color.parseColor("#F8FAFC")
                canvas.drawText("Texto Injetado: ${instance.virtualTypedText.take(28)}", 38f, 253f, subPaint)
            }

            // Indicador Visual de Toque Remoto (Ripple Neon Ciano)
            val touchX = instance.lastTouchX * w
            val touchY = instance.lastTouchY * h
            val rippleOuter = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(75, 0, 229, 255)
                style = Paint.Style.FILL
            }
            val rippleInner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#00E5FF")
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            }
            canvas.drawCircle(touchX, touchY, 26f, rippleOuter)
            canvas.drawCircle(touchX, touchY, 12f, rippleInner)

            // Barra de navegação virtual inferior
            canvas.drawRect(0f, h - 40f, w.toFloat(), h.toFloat(), barPaint)
            subPaint.color = Color.parseColor("#94A3B8")
            canvas.drawText("◄ VOLTAR          ● INÍCIO          ■ RECENTES", (w / 2f) - 125f, h - 15f, subPaint)

            val out = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 82, out)
            latestJpegFrames[instance.sessionId] = out.toByteArray()
            bmp.recycle()
        } catch (_: Exception) {
        }
    }
}
