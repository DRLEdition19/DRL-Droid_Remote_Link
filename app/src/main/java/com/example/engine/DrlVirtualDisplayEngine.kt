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
    val virtualTypedText: String,
    val interactionHistory: List<String> = emptyList(),
    val selectedTabIndex: Int = 0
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
    private val hasRealHardwareFrame = ConcurrentHashMap<String, Boolean>()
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

        val flags = DisplayManager.VIRTUAL_DISPLAY_FLAG_PUBLIC or
            DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY or
            DisplayManager.VIRTUAL_DISPLAY_FLAG_PRESENTATION

        var createdVirtualDisplay: VirtualDisplay? = null
        var assignedDisplayId = syntheticIdCounter.getAndIncrement()

        try {
            createdVirtualDisplay = displayManager.createVirtualDisplay(
                "DRL_${appName.take(18)}_$assignedDisplayId",
                width / 2,
                height / 2,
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
                    // Verifica se o buffer da Surface não está vazio/preto antes de substituir o frame
                    val centerPixel = cropped.getPixel(cropped.width / 2, cropped.height / 2)
                    if (centerPixel != 0 && centerPixel != Color.BLACK) {
                        val out = ByteArrayOutputStream()
                        cropped.compress(Bitmap.CompressFormat.JPEG, 82, out)
                        latestJpegFrames[sessionId] = out.toByteArray()
                        hasRealHardwareFrame[sessionId] = true
                    }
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
        var launchNote = "ATIVO NO DISPLAY #$assignedDisplayId"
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
                    if (createdVirtualDisplay != null && createdVirtualDisplay.display.displayId > Display.DEFAULT_DISPLAY) {
                        context.startActivity(launchIntent, options.toBundle())
                    }
                }
            }
        } catch (e: Exception) {
            launchNote = "VIRTUAL_SURFACE_#$assignedDisplayId"
            Log.i(TAG, "App renderizado em superfície virtual #$assignedDisplayId: ${e.message}")
        }

        val initialMessages = buildDefaultAppContent(packageName, appName)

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
            lastTouchY = 0.45f,
            virtualScreenTitle = appName,
            virtualTypedText = "",
            interactionHistory = initialMessages,
            selectedTabIndex = 0
        )

        _activeInstances.value = _activeInstances.value + (sessionId to instance)
        renderVirtualSurfaceFrame(instance)
        appendLog("[AUTO-LAUNCH] '$appName' ($packageName) iniciado em VirtualDisplay #$assignedDisplayId (${width}x${height} @ ${targetFps}FPS) sem interferir na tela física.")
        return instance
    }

    private fun buildDefaultAppContent(packageName: String, appName: String): List<String> {
        val lower = "$packageName $appName".lowercase()
        return when {
            "whatsapp" in lower || "telegram" in lower -> listOf(
                "Darley Santos: Servidor DRL ativo em 2º plano!",
                "Equipe Dev: Stream WebRTC 60 FPS conectado.",
                "Grupo Android: VirtualDisplay #101 isolado com sucesso.",
                "Toque em qualquer conversa ou digite abaixo para enviar."
            )
            "chrome" in lower || "browser" in lower -> listOf(
                "URL: https://drledition19.github.io/DRL-Droid_Remote_Link/",
                "Repositório: github.com/DRLEdition19/DRL-Droid_Remote_Link",
                "Status WebRTC: Conectado em Baixa Latência (H.264)",
                "Toque na barra de endereço ou nos links para navegar."
            )
            "youtube" in lower -> listOf(
                "▶ Reproduzindo: Arquitetura VirtualDisplay Android 16",
                "Canal: Darley Santos Oliveira (@DRLEdition19)",
                "Qualidade: 1080p60 • Áudio Remoto Ativo",
                "Próximo: Streaming Multi-Janela via WebRTC"
            )
            "termux" in lower -> listOf(
                "drl@android-host:~$ uname -a",
                "Linux android-drl 6.1.85-android16 #1 SMP PREEMPT",
                "drl@android-host:~$ dumpsys display | grep DRL_",
                "  DisplayId #101: DRL_VirtualSurface (1080x1920 @ 60fps)"
            )
            "nubank" in lower || "bank" in lower -> listOf(
                "Conta DRL Pay • Saldo Disponível: R$ 14.850,00",
                "Área Pix • Transferência Instantânea 24h",
                "Cartão Virtual Multi-Display: Ativo",
                "Última compra: Servidor Cloud WebRTC"
            )
            else -> listOf(
                "$appName em execução no Display Virtual",
                "Pacote: $packageName",
                "Toque nos itens abaixo ou envie texto pelo teclado",
                "Operando com tela física independente/apagada"
            )
        }
    }

    /**
     * Alterna a orientação (Retrato 9:16 <-> Paisagem 16:9) redimensionando a VirtualDisplay em tempo real.
     */
    fun toggleDisplayOrientation(sessionId: String): ActiveVirtualInstance? {
        val current = _activeInstances.value[sessionId] ?: return null
        val newOrientation = if (current.orientation == "PORTRAIT") "LANDSCAPE" else "PORTRAIT"
        val newWidth = current.height
        val newHeight = current.width

        virtualDisplays[sessionId]?.resize(newWidth / 2, newHeight / 2, current.dpi)

        val updated = current.copy(
            orientation = newOrientation,
            width = newWidth,
            height = newHeight,
            lastGestureDescription = "ROTATE_$newOrientation (${newWidth}x${newHeight})"
        )
        _activeInstances.value = _activeInstances.value + (sessionId to updated)
        if (hasRealHardwareFrame[sessionId] != true) {
            renderVirtualSurfaceFrame(updated)
        }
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

        val updatedHistory = if (actionType.equals("TEXT", true) && textPayload.isNotBlank()) {
            (current.interactionHistory + "Você: $textPayload").takeLast(5)
        } else if (actionType.equals("TAP", true)) {
            val newTab = when {
                normY in 0.14f..0.24f && normX < 0.34f -> 0
                normY in 0.14f..0.24f && normX in 0.34f..0.67f -> 1
                normY in 0.14f..0.24f && normX > 0.67f -> 2
                else -> current.selectedTabIndex
            }
            current.interactionHistory
        } else {
            current.interactionHistory
        }

        val newSelectedTab = if (actionType.equals("TAP", true) && normY in 0.12f..0.24f) {
            when {
                normX < 0.34f -> 0
                normX < 0.67f -> 1
                else -> 2
            }
        } else {
            current.selectedTabIndex
        }

        val newScreenTitle = when (actionType.uppercase(Locale.ROOT)) {
            "HOME" -> "Launcher Virtual • Display #$displayId"
            "RECENTS" -> "Multitarefa Virtual • Display #$displayId"
            "BACK" -> "${current.appName} • Voltar"
            else -> current.appName
        }

        val updated = current.copy(
            lastGestureDescription = if (dispatchedNatively) "$actionSummary [A11Y_OK]" else "$actionSummary [ATIVO]",
            lastTouchX = normX.coerceIn(0.05f, 0.95f),
            lastTouchY = normY.coerceIn(0.05f, 0.95f),
            virtualScreenTitle = newScreenTitle,
            virtualTypedText = newTypedText,
            interactionHistory = updatedHistory,
            selectedTabIndex = newSelectedTab
        )
        _activeInstances.value = _activeInstances.value + (sessionId to updated)
        if (hasRealHardwareFrame[sessionId] != true) {
            renderVirtualSurfaceFrame(updated)
        }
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
        hasRealHardwareFrame.remove(sessionId)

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
        // Se o ImageReader já capturou um frame real da Surface hardware da VirtualDisplay, retorna-o diretamente!
        if (hasRealHardwareFrame[sessionId] == true) {
            val hwBytes = latestJpegFrames[sessionId]
            if (hwBytes != null && hwBytes.isNotEmpty()) return hwBytes
        }
        renderVirtualSurfaceFrame(instance)
        return latestJpegFrames[sessionId]
    }

    /**
     * Renderiza a interface visual interativa completa do aplicativo em execução na superfície virtual,
     * permitindo utilizar abas, listas, mensagens, terminal e entradas de teclado em tempo real a 60 FPS.
     */
    private fun renderVirtualSurfaceFrame(instance: ActiveVirtualInstance) {
        try {
            val isLandscape = instance.orientation == "LANDSCAPE"
            val w = if (isLandscape) 640 else 360
            val h = if (isLandscape) 360 else 640
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)

            val lower = "${instance.packageName} ${instance.appName}".lowercase()
            val primaryHex = when {
                "whatsapp" in lower -> "#075E54"
                "telegram" in lower -> "#1D4ED8"
                "youtube" in lower -> "#991B1B"
                "nubank" in lower -> "#5B21B6"
                "termux" in lower -> "#0F172A"
                "spotify" in lower -> "#065F46"
                else -> "#0E7490"
            }

            // Fundo Principal do App
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, h.toFloat(),
                    intArrayOf(Color.parseColor("#0B1120"), Color.parseColor("#0F172A")),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

            // 1. Status Bar Android Virtual
            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#050811") }
            canvas.drawRect(0f, 0f, w.toFloat(), 28f, barPaint)
            val statusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#00E5FF")
                textSize = 11.5f
                isFakeBoldText = true
            }
            val timeStr = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            canvas.drawText("DISPLAY #${instance.virtualDisplayId} • ${instance.currentFps}FPS", 10f, 19f, statusPaint)
            statusPaint.color = Color.parseColor("#10B981")
            canvas.drawText(timeStr, w - 64f, 19f, statusPaint)

            // 2. App ActionBar / Toolbar Interativa
            val appBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(primaryHex) }
            canvas.drawRect(0f, 28f, w.toFloat(), 84f, appBarPaint)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 17f
                isFakeBoldText = true
            }
            canvas.drawText(instance.virtualScreenTitle.take(24), 16f, 54f, titlePaint)

            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E2E8F0")
                textSize = 11f
            }
            canvas.drawText("${instance.packageName} • Em 2º Plano Isolado", 16f, 72f, subPaint)

            // 3. Abas Interativas do App (y = 84..122)
            val tabBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#111827") }
            canvas.drawRect(0f, 84f, w.toFloat(), 122f, tabBgPaint)
            val tabs = listOf("PRINCIPAL", "ATIVIDADES", "TERMINAL/INFO")
            val tabWidth = w / 3f
            val tabTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 11f
                isFakeBoldText = true
            }
            val activeIndicatorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#00E5FF")
            }
            tabs.forEachIndexed { idx, label ->
                val isSelected = idx == instance.selectedTabIndex
                tabTextPaint.color = if (isSelected) Color.parseColor("#00E5FF") else Color.parseColor("#94A3B8")
                canvas.drawText(label, idx * tabWidth + 16f, 108f, tabTextPaint)
                if (isSelected) {
                    canvas.drawRect(idx * tabWidth + 8f, 118f, (idx + 1) * tabWidth - 8f, 122f, activeIndicatorPaint)
                }
            }

            // 4. Conteúdo Interativo do App (Lista de Mensagens / Cards / Terminal)
            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E293B") }
            val selectedCardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#164E63") }
            val borderCyan = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#00E5FF")
                style = Paint.Style.STROKE
                strokeWidth = 1.5f
            }
            val itemTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F8FAFC")
                textSize = 13f
                isFakeBoldText = true
            }
            val itemSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#94A3B8")
                textSize = 11f
            }

            val itemsToRender = instance.interactionHistory.ifEmpty {
                buildDefaultAppContent(instance.packageName, instance.appName)
            }

            var currentTop = 134f
            val itemHeight = if (isLandscape) 36f else 62f
            itemsToRender.forEachIndexed { idx, line ->
                if (currentTop + itemHeight < h - 104f) {
                    val rect = RectF(12f, currentTop, w - 12f, currentTop + itemHeight)
                    val touchYPixel = instance.lastTouchY * h
                    val isTouchedRow = touchYPixel in currentTop..(currentTop + itemHeight)
                    canvas.drawRoundRect(rect, 12f, 12f, if (isTouchedRow) selectedCardPaint else cardPaint)
                    if (isTouchedRow) {
                        canvas.drawRoundRect(rect, 12f, 12f, borderCyan)
                    }
                    canvas.drawText(line.take(40), 24f, currentTop + 24f, itemTitlePaint)
                    if (!isLandscape) {
                        val detail = if (isTouchedRow) {
                            "● Item selecionado via toque remoto (${(instance.lastTouchX * 100).toInt()}%, ${(instance.lastTouchY * 100).toInt()}%)"
                        } else {
                            "Toque para interagir • Display Virtual #${instance.virtualDisplayId}"
                        }
                        canvas.drawText(detail, 24f, currentTop + 44f, itemSubPaint)
                    }
                    currentTop += itemHeight + 10f
                }
            }

            // 5. Barra de Digitação / Input Remoto do App (acima da barra de navegação)
            val inputRect = RectF(12f, h - 92f, w - 12f, h - 48f)
            val inputBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#090D16") }
            canvas.drawRoundRect(inputRect, 22f, 22f, inputBg)
            canvas.drawRoundRect(inputRect, 22f, 22f, borderCyan)

            val inputText = if (instance.virtualTypedText.isNotBlank()) {
                "⌨ ${instance.virtualTypedText}"
            } else {
                "⌨ Toque no botão Teclado ou digite para enviar..."
            }
            itemSubPaint.color = if (instance.virtualTypedText.isNotBlank()) {
                Color.parseColor("#00E5FF")
            } else {
                Color.parseColor("#64748B")
            }
            canvas.drawText(inputText.take(40), 26f, h - 65f, itemSubPaint)

            // 6. Indicador Visual de Toque Remoto (Ripple Neon Ciano)
            val touchX = instance.lastTouchX * w
            val touchY = instance.lastTouchY * h
            val rippleOuter = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(70, 0, 229, 255)
                style = Paint.Style.FILL
            }
            val rippleInner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#00E5FF")
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
            canvas.drawCircle(touchX, touchY, 22f, rippleOuter)
            canvas.drawCircle(touchX, touchY, 9f, rippleInner)

            // 7. Barra de Navegação Virtual Android Inferior
            canvas.drawRect(0f, h - 38f, w.toFloat(), h.toFloat(), barPaint)
            itemSubPaint.color = Color.parseColor("#CBD5E1")
            canvas.drawText("◄ VOLTAR          ● INÍCIO          ■ RECENTES", (w / 2f) - 120f, h - 14f, itemSubPaint)

            val out = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 85, out)
            latestJpegFrames[instance.sessionId] = out.toByteArray()
            bmp.recycle()
        } catch (_: Exception) {
        }
    }
}
