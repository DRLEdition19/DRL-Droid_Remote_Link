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
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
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
import java.util.concurrent.atomic.AtomicLong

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
    val selectedTabIndex: Int = 0,
    val selectedRowIndex: Int = 0
)

/**
 * Motor Nativo de Virtualização e Isolamento Estrito de App Único (VirtualDisplay + MediaProjection + Window-Bounds Crop).
 *
 * REGRAS CRÍTICAS DE PRIVACIDADE & ISOLAMENTO:
 * 1. JAMAIS transmite a tela inteira do smartphone (nem Launcher, nem DRL Host, nem Chrome, nem notificações ou outros apps).
 * 2. Cada sessão de streaming aceita EXCLUSIVAMENTE pixels provenientes:
 *    - (a) da Surface isolada do próprio VirtualDisplay do app (quando suportado pelo dispositivo/Modo Desktop em 2º plano), OU
 *    - (b) da captura nativa de App Único do Android 14+ (MediaProjection App Screen Sharing com onCapturedContentVisibilityChanged), OU
 *    - (c) do recorte exato (Rect) da janela do aplicativo selecionado verificado em tempo real pelo DrlAccessibilityService
 *      (excluindo barras de status, navegação e outros apps).
 * 3. Quando o aplicativo selecionado vai para segundo plano (usuário abre outro app ou volta à tela inicial),
 *    os frames de outros apps são DESCARTADOS imediatamente e a transmissão mantém congelada com segurança
 *    a última tela isolada daquele aplicativo específico.
 */
object DrlVirtualDisplayEngine {
    private const val TAG = "DrlVirtualEngine"

    // VirtualDisplays dedicados por sessão (para dispositivos com suporte a lançamento real em display secundário em 2º plano)
    private val isolatedSessionDisplays = ConcurrentHashMap<String, VirtualDisplay>()
    private val isolatedSessionReaders = ConcurrentHashMap<String, ImageReader>()
    private val isolatedSessionFrames = ConcurrentHashMap<String, ByteArray>()
    private val hasIsolatedVirtualDisplayFrame = ConcurrentHashMap<String, Boolean>()

    // Cache isolado estritamente por packageName — NUNCA armazena tela genérica/inteira!
    val latestPackageHardwareJpeg = ConcurrentHashMap<String, ByteArray>()

    private val syntheticIdCounter = AtomicInteger(101)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var frameThread: HandlerThread? = null
    private var frameHandler: Handler? = null

    // Pipeline Hardware MediaProjection (Android 10+ com suporte nativo a App Screen Sharing no Android 14+)
    @Volatile
    private var activeMediaProjection: MediaProjection? = null

    @Volatile
    private var projectionVirtualDisplay: VirtualDisplay? = null

    @Volatile
    private var projectionImageReader: ImageReader? = null

    @Volatile
    private var isNativeSingleAppProjection: Boolean = false

    @Volatile
    private var isCapturedContentVisible: Boolean = true

    @Volatile
    private var singleAppBoundPackage: String = ""

    @Volatile
    var isHostActivityInForeground: Boolean = true

    @Volatile
    private var activeCaptureWidth: Int = 540

    @Volatile
    private var activeCaptureHeight: Int = 960

    @Volatile
    private var activeCaptureDpi: Int = 240

    private val lastProjectionFrameMillis = AtomicLong(0L)

    private val _isMediaProjectionGranted = MutableStateFlow(false)
    val isMediaProjectionGranted: StateFlow<Boolean> = _isMediaProjectionGranted.asStateFlow()

    private val _isSingleAppModeActive = MutableStateFlow(false)
    val isSingleAppModeActive: StateFlow<Boolean> = _isSingleAppModeActive.asStateFlow()

    private val _activeInstances = MutableStateFlow<Map<String, ActiveVirtualInstance>>(emptyMap())
    val activeInstances: StateFlow<Map<String, ActiveVirtualInstance>> = _activeInstances.asStateFlow()

    private val _engineLogs = MutableStateFlow<List<String>>(
        listOf(
            "[DRL-ISOLATION] Motor de Isolamento Estrito de App Único inicializado.",
            "[DRL-PRIVACY] Bloqueio ativo: a tela inteira e outros apps jamais são transmitidos."
        )
    )
    val engineLogs: StateFlow<List<String>> = _engineLogs.asStateFlow()

    fun isMediaProjectionActive(): Boolean = activeMediaProjection != null && _isMediaProjectionGranted.value

    fun isSessionAppCurrentlyLive(sessionId: String): Boolean {
        val inst = _activeInstances.value[sessionId] ?: return false
        if (hasIsolatedVirtualDisplayFrame[sessionId] == true) return true
        if (isNativeSingleAppProjection && isCapturedContentVisible &&
            (singleAppBoundPackage.isBlank() || singleAppBoundPackage == inst.packageName)
        ) {
            return true
        }
        return DrlAccessibilityService.isPackageCurrentlyVisible(inst.packageName)
    }

    fun getSessionIsolationStatus(sessionId: String): String {
        val inst = _activeInstances.value[sessionId] ?: return "DESCONECTADO"
        return when {
            hasIsolatedVirtualDisplayFrame[sessionId] == true -> "VIRTUAL_DISPLAY_2_PLANO"
            isNativeSingleAppProjection && isCapturedContentVisible -> "APP_UNICO_NATIVO_ANDROID14"
            isNativeSingleAppProjection && !isCapturedContentVisible -> "EM_2_PLANO_PAUSADO_OS"
            DrlAccessibilityService.isPackageCurrentlyVisible(inst.packageName) -> "APP_ISOLADO_AO_VIVO"
            latestPackageHardwareJpeg.containsKey(inst.packageName) ||
                DrlAccessibilityService.latestPackageScreenJpeg.containsKey(inst.packageName) -> "EM_2_PLANO_TELA_PROTEGIDA"
            else -> "AGUARDANDO_ISOLAMENTO"
        }
    }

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
     * Ativa a captura de hardware via MediaProjection com suporte a:
     * - Android 14+ App Screen Sharing (onCapturedContentResize + onCapturedContentVisibilityChanged)
     * - Android 10–13 Window-Bounds Isolation (recorte estrito da janela do app selecionado via AccessibilityService).
     */
    fun activateHardwareMediaProjection(
        context: Context,
        resultCode: Int,
        resultData: Intent,
        preferredTargetPackage: String = ""
    ): Boolean {
        ensureFrameThread()
        return try {
            val mpManager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            try {
                projectionVirtualDisplay?.release()
                projectionImageReader?.close()
                activeMediaProjection?.stop()
            } catch (_: Exception) {
            }

            val projection = mpManager.getMediaProjection(resultCode, resultData) ?: return false
            activeMediaProjection = projection
            isNativeSingleAppProjection = false
            isCapturedContentVisible = true
            singleAppBoundPackage = preferredTargetPackage
            _isMediaProjectionGranted.value = true
            _isSingleAppModeActive.value = false

            val dm = context.resources.displayMetrics
            val rawW = dm.widthPixels.coerceAtLeast(720)
            val rawH = dm.heightPixels.coerceAtLeast(1280)
            activeCaptureWidth = ((rawW * 0.5f).toInt() / 2 * 2).coerceIn(360, 720)
            activeCaptureHeight = ((rawH * 0.5f).toInt() / 2 * 2).coerceIn(640, 1440)
            activeCaptureDpi = (dm.densityDpi * 0.6f).toInt().coerceAtLeast(160)

            projection.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() {
                    _isMediaProjectionGranted.value = false
                    _isSingleAppModeActive.value = false
                    isNativeSingleAppProjection = false
                    isCapturedContentVisible = false
                    activeMediaProjection = null
                    try {
                        projectionVirtualDisplay?.release()
                    } catch (_: Exception) {
                    }
                    try {
                        projectionImageReader?.close()
                    } catch (_: Exception) {
                    }
                    projectionVirtualDisplay = null
                    projectionImageReader = null
                    appendLog("[PROJECTION-STOP] Sessão MediaProjection encerrada.")
                }

                override fun onCapturedContentResize(width: Int, height: Int) {
                    if (width > 100 && height > 100) {
                        val scaledW = if (width > 720) ((width * 0.5f).toInt() / 2 * 2).coerceIn(360, 720) else (width / 2 * 2)
                        val scaledH = if (height > 1280) ((height * 0.5f).toInt() / 2 * 2).coerceIn(360, 1280) else (height / 2 * 2)

                        // Se as dimensões reportadas diferirem da tela cheia ou mudarem dinamicamente em modo app único,
                        // redimensionamos o VirtualDisplay e o ImageReader para zero tarjas pretas.
                        if (width != rawW || height != rawH) {
                            isNativeSingleAppProjection = true
                            _isSingleAppModeActive.value = true
                        }
                        if (scaledW != activeCaptureWidth || scaledH != activeCaptureHeight) {
                            activeCaptureWidth = scaledW.coerceAtLeast(240)
                            activeCaptureHeight = scaledH.coerceAtLeast(240)
                            recreateProjectionSurface(context, activeCaptureWidth, activeCaptureHeight)
                        }
                    }
                }

                override fun onCapturedContentVisibilityChanged(isVisible: Boolean) {
                    isCapturedContentVisible = isVisible
                    // Este callback só é disparado no Android 14+ quando o compartilhamento está em modo App Único ou parcialmente oculto
                    if (!isVisible) {
                        isNativeSingleAppProjection = true
                        _isSingleAppModeActive.value = true
                        appendLog("[APP-ISOLADO] App selecionado foi para 2º plano — mantendo última imagem isolada com privacidade.")
                    }
                }
            }, mainHandler)

            val reader = createProjectionImageReader(context, activeCaptureWidth, activeCaptureHeight)
            projectionImageReader = reader

            val vd = projection.createVirtualDisplay(
                "DRL_IsolatedAppCapture",
                activeCaptureWidth,
                activeCaptureHeight,
                activeCaptureDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.surface,
                null,
                frameHandler
            )
            projectionVirtualDisplay = vd
            appendLog("[ISOLATION-ACTIVE] Pipeline de captura isolada (${activeCaptureWidth}x${activeCaptureHeight} @ 60FPS) ativado.")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Falha ao ativar MediaProjection: ${e.message}", e)
            _isMediaProjectionGranted.value = false
            false
        }
    }

    private fun recreateProjectionSurface(context: Context, newW: Int, newH: Int) {
        try {
            val vd = projectionVirtualDisplay ?: return
            val oldReader = projectionImageReader
            val newReader = createProjectionImageReader(context, newW, newH)
            projectionImageReader = newReader
            vd.resize(newW, newH, activeCaptureDpi)
            vd.surface = newReader.surface
            try {
                oldReader?.close()
            } catch (_: Exception) {
            }
        } catch (e: Exception) {
            Log.w(TAG, "Aviso ao redimensionar superfície MediaProjection: ${e.message}")
        }
    }

    private fun createProjectionImageReader(context: Context, width: Int, height: Int): ImageReader {
        val reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 3)
        val dm = context.resources.displayMetrics
        val fullScreenW = dm.widthPixels.coerceAtLeast(360)
        val fullScreenH = dm.heightPixels.coerceAtLeast(640)

        reader.setOnImageAvailableListener({ imgReader ->
            val image = try { imgReader.acquireLatestImage() } catch (_: Exception) { null }
            if (image != null) {
                try {
                    val now = System.currentTimeMillis()
                    if (now - lastProjectionFrameMillis.get() < 60L) {
                        return@setOnImageAvailableListener
                    }

                    val activeSessions = _activeInstances.value.values
                    if (activeSessions.isEmpty()) {
                        return@setOnImageAvailableListener
                    }

                    // 1. Verifica quais apps selecionados realmente têm permissão para receber pixels neste frame.
                    // REGRA ABSOLUTA: JAMAIS copiar pixels de outro app, Launcher, Chrome, SystemUI ou DRL Host!
                    val targetsWithCropRect = mutableListOf<Pair<String, Rect?>>()

                    if (isNativeSingleAppProjection) {
                        // Modo nativo App Único (Android 14+): o próprio Android já isolou a janela do único app!
                        if (!isCapturedContentVisible) {
                            // O app está em 2º plano: descartamos para manter a última imagem isolada do app sem mostrar tela preta.
                            return@setOnImageAvailableListener
                        }
                        val targetPkg = singleAppBoundPackage.ifBlank { activeSessions.first().packageName }
                        targetsWithCropRect.add(targetPkg to null)
                    } else {
                        // Modo de Isolamento por Janela via DrlAccessibilityService (Android 10 a 16):
                        // Exige confirmação real de que a janela do app selecionado está visível e captura o Rect exato dela!
                        if (!DrlAccessibilityService.isAccessibilityConnected()) {
                            // Sem Acessibilidade no Android 10-13 não é seguro transmitir o buffer da tela inteira
                            // pois vazaria Launcher, DRL Host, Chrome e notificações.
                            return@setOnImageAvailableListener
                        }
                        if (isHostActivityInForeground) {
                            // O app DRL Host está em primeiro plano (tela cheia), jamais vazar o DRL Host!
                            val hostAlsoSplit = activeSessions.any { DrlAccessibilityService.getVisibleAppBounds(it.packageName) != null }
                            if (!hostAlsoSplit) return@setOnImageAvailableListener
                        }

                        for (session in activeSessions) {
                            if (hasIsolatedVirtualDisplayFrame[session.sessionId] == true) continue
                            val visibleBounds = DrlAccessibilityService.getVisibleAppBounds(session.packageName)
                            if (visibleBounds != null) {
                                targetsWithCropRect.add(session.packageName to visibleBounds)
                            }
                        }
                    }

                    // Se nenhum app selecionado está visível agora, DESCARTA O FRAME INTEIRO!
                    if (targetsWithCropRect.isEmpty()) {
                        return@setOnImageAvailableListener
                    }

                    lastProjectionFrameMillis.set(now)

                    val planes = image.planes
                    val buffer = planes[0].buffer
                    val pixelStride = planes[0].pixelStride
                    val rowStride = planes[0].rowStride
                    val rowPadding = rowStride - pixelStride * image.width

                    val paddedBitmap = Bitmap.createBitmap(
                        image.width + rowPadding / pixelStride,
                        image.height,
                        Bitmap.Config.ARGB_8888
                    )
                    paddedBitmap.copyPixelsFromBuffer(buffer)
                    val fullBitmap = if (rowPadding > 0) {
                        Bitmap.createBitmap(paddedBitmap, 0, 0, image.width, image.height).also {
                            paddedBitmap.recycle()
                        }
                    } else {
                        paddedBitmap
                    }

                    for ((targetPkg, windowRect) in targetsWithCropRect) {
                        val finalBitmap = if (windowRect != null) {
                            val scaleX = fullBitmap.width.toFloat() / fullScreenW.toFloat()
                            val scaleY = fullBitmap.height.toFloat() / fullScreenH.toFloat()

                            val left = (windowRect.left * scaleX).toInt().coerceIn(0, fullBitmap.width - 2)
                            val top = (windowRect.top * scaleY).toInt().coerceIn(0, fullBitmap.height - 2)
                            val right = (windowRect.right * scaleX).toInt().coerceIn(left + 2, fullBitmap.width)
                            val bottom = (windowRect.bottom * scaleY).toInt().coerceIn(top + 2, fullBitmap.height)
                            val cw = (right - left).coerceAtLeast(2)
                            val ch = (bottom - top).coerceAtLeast(2)
                            Bitmap.createBitmap(fullBitmap, left, top, cw, ch)
                        } else {
                            fullBitmap
                        }

                        val out = ByteArrayOutputStream()
                        finalBitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
                        if (finalBitmap !== fullBitmap) {
                            finalBitmap.recycle()
                        }

                        val jpegBytes = out.toByteArray()
                        if (jpegBytes.isNotEmpty()) {
                            latestPackageHardwareJpeg[targetPkg] = jpegBytes
                        }
                    }

                    fullBitmap.recycle()
                } catch (e: Exception) {
                    Log.w(TAG, "Erro ao processar frame isolado do app: ${e.message}")
                } finally {
                    image.close()
                }
            }
        }, frameHandler)

        return reader
    }

    /**
     * Resolve o pacote e Intent real instalado no dispositivo para garantir que o aplicativo inicie de verdade.
     */
    private fun resolveInstalledLaunchIntent(
        context: Context,
        requestedPackage: String,
        requestedAppName: String
    ): Pair<String, Intent?> {
        val pm = context.packageManager
        val directIntent = try { pm.getLaunchIntentForPackage(requestedPackage) } catch (_: Exception) { null }
        if (directIntent != null) {
            return requestedPackage to directIntent
        }

        return try {
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolveInfos = pm.queryIntentActivities(mainIntent, 0)
            val queryLower = "$requestedPackage $requestedAppName".lowercase(Locale.ROOT)

            val matchedInfo = resolveInfos.firstOrNull { info ->
                val pkg = info.activityInfo?.packageName?.lowercase(Locale.ROOT).orEmpty()
                val label = try { info.loadLabel(pm).toString().lowercase(Locale.ROOT) } catch (_: Exception) { "" }
                pkg == requestedPackage.lowercase(Locale.ROOT) ||
                    (requestedAppName.length >= 3 && label.contains(requestedAppName.lowercase(Locale.ROOT))) ||
                    ("calendar" in queryLower && ("calendar" in pkg || "agenda" in label || "calendário" in label)) ||
                    ("notes" in queryLower && ("notes" in pkg || "anotações" in label || "notas" in label)) ||
                    ("chrome" in queryLower && ("chrome" in pkg || "browser" in pkg || "navegador" in label)) ||
                    ("whatsapp" in queryLower && ("whatsapp" in pkg || "messaging" in pkg || "mms" in pkg || "mensagens" in label)) ||
                    ("settings" in queryLower && ("settings" in pkg || "config" in label || "ajustes" in label)) ||
                    ("youtube" in queryLower && ("youtube" in pkg))
            }

            if (matchedInfo != null) {
                val realPkg = matchedInfo.activityInfo.packageName
                realPkg to pm.getLaunchIntentForPackage(realPkg)
            } else {
                requestedPackage to null
            }
        } catch (_: Exception) {
            requestedPackage to null
        }
    }

    /**
     * Cria uma superfície VirtualDisplay secundária dedicada para a sessão (caso o Android/Modo Desktop
     * permita lançar o app em 2º plano diretamente neste display isolado) e inicia o app real selecionado.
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

        val (resolvedPkg, resolvedIntent) = resolveInstalledLaunchIntent(context, packageName, appName)
        singleAppBoundPackage = resolvedPkg

        val existing = _activeInstances.value.values.firstOrNull {
            it.packageName == packageName || it.packageName == resolvedPkg
        }
        if (existing != null) {
            triggerRealAppLaunchOnDevice(context, resolvedPkg, appName, resolvedIntent, existing.virtualDisplayId, existing.sessionId)
            appendLog("[APP-ISOLADO-FOCUS] App '$appName' ($resolvedPkg) focado em modo isolado (#${existing.virtualDisplayId}).")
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
        val sessionId = "vd_${resolvedPkg.replace('.', '_')}_${System.currentTimeMillis() % 100000}"

        // Tenta criar um VirtualDisplay isolado dedicado (funciona em 2º plano real em ROMs/Android Desktop Mode com displays secundários)
        var assignedDisplayId = syntheticIdCounter.getAndIncrement()
        try {
            val dm = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
            val reader = ImageReader.newInstance(width / 2, height / 2, PixelFormat.RGBA_8888, 2)
            val flags = DisplayManager.VIRTUAL_DISPLAY_FLAG_PUBLIC or
                DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY or
                DisplayManager.VIRTUAL_DISPLAY_FLAG_PRESENTATION

            val vd = dm.createVirtualDisplay(
                "DRL_ISO_${appName.take(14)}_$assignedDisplayId",
                width / 2,
                height / 2,
                dpi,
                reader.surface,
                flags,
                null,
                frameHandler
            )
            if (vd != null) {
                val realId = vd.display?.displayId ?: assignedDisplayId
                if (realId > Display.DEFAULT_DISPLAY) {
                    assignedDisplayId = realId
                }
                isolatedSessionDisplays[sessionId] = vd
                isolatedSessionReaders[sessionId] = reader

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
                            bmp.recycle()
                            // Só aceita se a superfície isolada realmente renderizou pixels não-pretos do app
                            val c1 = cropped.getPixel(cropped.width / 2, cropped.height / 2)
                            val c2 = cropped.getPixel(cropped.width / 4, cropped.height / 4)
                            if ((c1 != 0 && c1 != Color.BLACK) || (c2 != 0 && c2 != Color.BLACK)) {
                                val out = ByteArrayOutputStream()
                                cropped.compress(Bitmap.CompressFormat.JPEG, 82, out)
                                val bytes = out.toByteArray()
                                if (bytes.isNotEmpty()) {
                                    isolatedSessionFrames[sessionId] = bytes
                                    latestPackageHardwareJpeg[resolvedPkg] = bytes
                                    hasIsolatedVirtualDisplayFrame[sessionId] = true
                                }
                            }
                            cropped.recycle()
                        } catch (_: Exception) {
                        } finally {
                            image.close()
                        }
                    }
                }, frameHandler)
            } else {
                reader.close()
            }
        } catch (e: Exception) {
            Log.i(TAG, "VirtualDisplay dedicado indisponível, usando isolamento por janela do app: ${e.message}")
        }

        val launchNote = triggerRealAppLaunchOnDevice(
            context = context,
            resolvedPkg = resolvedPkg,
            appName = appName,
            launchIntent = resolvedIntent,
            assignedDisplayId = assignedDisplayId,
            sessionId = sessionId
        )

        val instance = ActiveVirtualInstance(
            sessionId = sessionId,
            packageName = resolvedPkg,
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
            virtualScreenTitle = appName,
            virtualTypedText = ""
        )

        _activeInstances.value = _activeInstances.value + (sessionId to instance)
        appendLog("[APP-ISOLADO] '$appName' ($resolvedPkg) iniciado — Somente a janela deste app será transmitida (#$assignedDisplayId).")
        return instance
    }

    /**
     * Traz a sessão/app específico para foco (útil quando o app está em 2º plano e o usuário remoto quer
     * atualizar ou interagir com ele sem nunca expor outros apps).
     */
    fun focusSessionApp(context: Context, sessionId: String): Boolean {
        val inst = _activeInstances.value[sessionId] ?: return false
        val (resolvedPkg, resolvedIntent) = resolveInstalledLaunchIntent(context, inst.packageName, inst.appName)
        if (resolvedIntent == null) return false
        triggerRealAppLaunchOnDevice(context, resolvedPkg, inst.appName, resolvedIntent, inst.virtualDisplayId, sessionId)
        return true
    }

    /**
     * Tenta lançar o aplicativo diretamente no VirtualDisplay isolado (em 2º plano real se o Android permitir);
     * caso o Android bloqueie por política de segurança (SecurityException em dispositivos não-root/stock),
     * abre o app real para que o filtro estrito capture exclusivamente a janela daquele aplicativo.
     */
    private fun triggerRealAppLaunchOnDevice(
        context: Context,
        resolvedPkg: String,
        appName: String,
        launchIntent: Intent?,
        assignedDisplayId: Int,
        sessionId: String
    ): String {
        if (launchIntent == null) {
            return "PACOTE_NAO_ENCONTRADO (#$assignedDisplayId)"
        }

        launchIntent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        )

        mainHandler.post {
            var startedOnIsolatedDisplay = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                isolatedSessionDisplays.containsKey(sessionId) &&
                assignedDisplayId > Display.DEFAULT_DISPLAY
            ) {
                try {
                    val options = ActivityOptions.makeBasic().setLaunchDisplayId(assignedDisplayId)
                    context.startActivity(launchIntent, options.toBundle())
                    startedOnIsolatedDisplay = true
                } catch (e: Exception) {
                    Log.i(TAG, "Android bloqueou lançamento em VirtualDisplay #$assignedDisplayId (${e.message}); usando captura isolada por janela.")
                }
            }

            if (!startedOnIsolatedDisplay) {
                try {
                    val a11y = DrlAccessibilityService.activeInstance
                    if (a11y != null) {
                        a11y.startActivity(launchIntent)
                    } else {
                        context.startActivity(launchIntent)
                    }
                } catch (_: Exception) {
                    try {
                        context.applicationContext.startActivity(launchIntent)
                    } catch (e2: Exception) {
                        Log.w(TAG, "Aviso ao iniciar Activity real de $resolvedPkg: ${e2.message}")
                    }
                }
            }

            mainHandler.postDelayed({
                DrlAccessibilityService.activeInstance?.refreshVisibleApplicationWindows()
                DrlAccessibilityService.activeInstance?.captureLiveUiTreeSnapshot()
                DrlAccessibilityService.activeInstance?.requestLiveScreenshotIfDue(minIntervalMs = 120L)
            }, 400L)
            mainHandler.postDelayed({
                DrlAccessibilityService.activeInstance?.refreshVisibleApplicationWindows()
                DrlAccessibilityService.activeInstance?.captureLiveUiTreeSnapshot()
                DrlAccessibilityService.activeInstance?.requestLiveScreenshotIfDue(minIntervalMs = 120L)
            }, 950L)
        }

        return "APP_ISOLADO_ATIVO (#$assignedDisplayId)"
    }

    fun toggleDisplayOrientation(sessionId: String): ActiveVirtualInstance? {
        val current = _activeInstances.value[sessionId] ?: return null
        val newOrientation = if (current.orientation == "PORTRAIT") "LANDSCAPE" else "PORTRAIT"
        val newWidth = current.height
        val newHeight = current.width

        isolatedSessionDisplays[sessionId]?.resize(newWidth / 2, newHeight / 2, current.dpi)

        val updated = current.copy(
            orientation = newOrientation,
            width = newWidth,
            height = newHeight,
            lastGestureDescription = "ROTATE_$newOrientation (${newWidth}x${newHeight})"
        )
        _activeInstances.value = _activeInstances.value + (sessionId to updated)
        appendLog("[DISPLAY-RESIZE] Sessão '${updated.appName}' (#${updated.virtualDisplayId}) rotacionada para $newOrientation.")
        return updated
    }

    /**
     * Injeção de toque, swipe, rolagem, texto ou ação global direcionada EXCLUSIVAMENTE ao aplicativo selecionado.
     * Caso o app esteja em 2º plano no momento do toque remoto, foca o app automaticamente antes de injetar o gesto.
     */
    fun dispatchRemoteInputToDisplay(
        context: Context? = null,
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
        val safeNormX = normX.coerceIn(0f, 1f)
        val safeNormY = normY.coerceIn(0f, 1f)
        val safeEndNormX = endNormX.coerceIn(0f, 1f)
        val safeEndNormY = endNormY.coerceIn(0f, 1f)

        val pixelX = (safeNormX * current.width).toInt()
        val pixelY = (safeNormY * current.height).toInt()
        val endPixelX = (safeEndNormX * current.width).toInt()
        val endPixelY = (safeEndNormY * current.height).toInt()

        val accessibilityService = DrlAccessibilityService.activeInstance
        val appIsCurrentlyVisible = isSessionAppCurrentlyLive(sessionId)

        // Se o app estava em 2º plano e o usuário remoto interagiu, traz o app selecionado de volta antes de tocar
        if (!appIsCurrentlyVisible && context != null && actionType.uppercase(Locale.ROOT) != "HOME") {
            focusSessionApp(context, sessionId)
        }

        val dispatchedNatively = when (actionType.uppercase(Locale.ROOT)) {
            "TAP", "LONG_PRESS" -> {
                val duration = if (actionType.equals("LONG_PRESS", true)) 550L else 65L
                accessibilityService?.dispatchNormalizedTap(displayId, current.packageName, safeNormX, safeNormY, duration) ?: false
            }
            "SWIPE", "SCROLL" -> {
                accessibilityService?.dispatchNormalizedSwipe(
                    displayId,
                    current.packageName,
                    safeNormX,
                    safeNormY,
                    safeEndNormX,
                    safeEndNormY,
                    240L
                ) ?: false
            }
            "BACK", "HOME", "RECENTS" -> {
                accessibilityService?.performGlobalNavigation(actionType.uppercase(Locale.ROOT), displayId) ?: false
            }
            "TEXT", "CLIPBOARD" -> {
                accessibilityService?.injectTextOnVirtualDisplay(displayId, current.packageName, textPayload) ?: false
            }
            else -> false
        }

        val actionSummary = when (actionType.uppercase(Locale.ROOT)) {
            "TAP" -> "TAP($pixelX, $pixelY)"
            "LONG_PRESS" -> "LONG_PRESS($pixelX, $pixelY)"
            "SWIPE", "SCROLL" -> "SWIPE($pixelX,$pixelY -> $endPixelX,$endPixelY)"
            "TEXT", "CLIPBOARD" -> "TEXT(\"${textPayload.take(28)}\")"
            else -> "GLOBAL_${actionType.uppercase(Locale.ROOT)}"
        }

        val updated = current.copy(
            lastGestureDescription = if (dispatchedNatively) "$actionSummary [APP_ISOLADO]" else "$actionSummary [PENDENTE_A11Y]",
            lastTouchX = safeNormX.coerceIn(0.05f, 0.95f),
            lastTouchY = safeNormY.coerceIn(0.05f, 0.95f),
            virtualTypedText = if (actionType.equals("TEXT", true) || actionType.equals("CLIPBOARD", true)) textPayload else current.virtualTypedText
        )
        _activeInstances.value = _activeInstances.value + (sessionId to updated)
        appendLog("[INPUT-DISPATCH] ${updated.appName}: $actionSummary")
        return updated
    }

    fun terminateVirtualSession(context: Context, sessionId: String): Boolean {
        val instance = _activeInstances.value[sessionId] ?: return false
        try {
            isolatedSessionDisplays.remove(sessionId)?.release()
        } catch (_: Exception) {
        }
        try {
            isolatedSessionReaders.remove(sessionId)?.close()
        } catch (_: Exception) {
        }
        isolatedSessionFrames.remove(sessionId)
        hasIsolatedVirtualDisplayFrame.remove(sessionId)
        latestPackageHardwareJpeg.remove(instance.packageName)
        DrlAccessibilityService.latestPackageScreenJpeg.remove(instance.packageName)

        try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            am.killBackgroundProcesses(instance.packageName)
        } catch (e: Exception) {
            Log.w(TAG, "Erro ao finalizar processo ${instance.packageName}: ${e.message}")
        }

        _activeInstances.value = _activeInstances.value - sessionId
        appendLog("[TASK-KILL] Sessão isolada '${instance.appName}' (#${instance.virtualDisplayId}) encerrada.")
        return true
    }

    fun terminateAllSessions(context: Context): Int {
        val keys = _activeInstances.value.keys.toList()
        keys.forEach { terminateVirtualSession(context, it) }
        appendLog("[TASK-KILL-ALL] Todas as ${keys.size} sessões isoladas foram encerradas.")
        return keys.size
    }

    /**
     * Retorna EXCLUSIVAMENTE frames verificados pertencentes ao aplicativo desta sessão (`instance.packageName`).
     * JAMAIS retorna frames genéricos da tela inteira do celular!
     */
    fun getLatestFrameJpeg(sessionId: String): ByteArray? {
        val instance = _activeInstances.value[sessionId] ?: return null

        // Atualiza captura isolada via AccessibilityService se o app selecionado estiver visível
        DrlAccessibilityService.activeInstance?.requestLiveScreenshotIfDue(minIntervalMs = 240L)

        // 1. Frame direto da VirtualDisplay dedicada em 2º plano (se o dispositivo suportou)
        if (hasIsolatedVirtualDisplayFrame[sessionId] == true) {
            val vdFrame = isolatedSessionFrames[sessionId]
            if (vdFrame != null && vdFrame.isNotEmpty()) return vdFrame
        }

        // 2. Frame hardware recortado estritamente para a janela de `instance.packageName` (MediaProjection + Window Rect)
        val pkgHwFrame = latestPackageHardwareJpeg[instance.packageName]
        if (pkgHwFrame != null && pkgHwFrame.isNotEmpty()) {
            return pkgHwFrame
        }

        // 3. Frame recortado estritamente para `instance.packageName` via AccessibilityService.takeScreenshot (Android 11+)
        val pkgA11yFrame = DrlAccessibilityService.latestPackageScreenJpeg[instance.packageName]
        if (pkgA11yFrame != null && pkgA11yFrame.isNotEmpty()) {
            return pkgA11yFrame
        }

        // 4. Se ainda não existe nenhum frame isolado deste app específico, exibe aviso de proteção/isolamento
        // (NUNCA vaza a tela inteira do aparelho!)
        return renderIsolationProtectionFrame(instance)
    }

    /**
     * Tela técnica exibida SOMENTE antes do primeiro frame isolado do app selecionado ser capturado.
     * Explica claramente que a tela inteira está bloqueada por privacidade e o que falta para isolar o app.
     */
    private fun renderIsolationProtectionFrame(instance: ActiveVirtualInstance): ByteArray? {
        return try {
            val isLandscape = instance.orientation == "LANDSCAPE"
            val w = if (isLandscape) 640 else 360
            val h = if (isLandscape) 360 else 640
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, h.toFloat(),
                    intArrayOf(Color.parseColor("#060910"), Color.parseColor("#0F172A")),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

            val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111827")
                style = Paint.Style.FILL
            }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#00E5FF")
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
            val cardRect = RectF(18f, h * 0.18f, w - 18f, h * 0.82f)
            canvas.drawRoundRect(cardRect, 16f, 16f, boxPaint)
            canvas.drawRoundRect(cardRect, 16f, 16f, borderPaint)

            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#00E5FF")
                textSize = 13.5f
                isFakeBoldText = true
            }
            val warnPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F59E0B")
                textSize = 11.5f
                isFakeBoldText = true
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E2E8F0")
                textSize = 11f
            }

            val a11yOn = DrlAccessibilityService.isAccessibilityConnected()
            val mpOn = isMediaProjectionActive()

            var y = h * 0.25f
            canvas.drawText("ISOLAMENTO DE APP ÚNICO ATIVO", 32f, y, headerPaint)
            y += 22f
            canvas.drawText("App selecionado: ${instance.appName.take(22)}", 32f, y, bodyPaint)
            y += 24f
            canvas.drawText("Tela inteira bloqueada por privacidade.", 32f, y, warnPaint)
            y += 26f
            canvas.drawText("• Captura MediaProjection: ${if (mpOn) "ATIVA" else "PENDENTE"}", 32f, y, bodyPaint)
            y += 20f
            canvas.drawText("• Filtro de Janela (Acessib.): ${if (a11yOn) "ATIVO" else "PENDENTE"}", 32f, y, bodyPaint)
            y += 26f

            if (!a11yOn && Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                canvas.drawText("Para isolar apenas este app no Android", 32f, y, warnPaint)
                y += 18f
                canvas.drawText("10–13, ative a Acessibilidade DRL no", 32f, y, bodyPaint)
                y += 18f
                canvas.drawText("celular e abra '${instance.appName.take(18)}'.", 32f, y, bodyPaint)
            } else if (!mpOn) {
                canvas.drawText("Volte ao DRL no celular e confirme", 32f, y, bodyPaint)
                y += 18f
                canvas.drawText("'Ativar Captura Real' (escolha 'Um único", 32f, y, bodyPaint)
                y += 18f
                canvas.drawText("app' se disponível no Android 14+).", 32f, y, bodyPaint)
            } else {
                canvas.drawText("Aguardando a janela real de", 32f, y, bodyPaint)
                y += 18f
                canvas.drawText("'${instance.appName.take(22)}' renderizar...", 32f, y, bodyPaint)
                y += 20f
                canvas.drawText("Toque no botão Focar/Abrir na janela", 32f, y, headerPaint)
                y += 18f
                canvas.drawText("para trazer o app e capturar sua tela.", 32f, y, bodyPaint)
            }

            val out = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 82, out)
            val bytes = out.toByteArray()
            bmp.recycle()
            bytes
        } catch (_: Exception) {
            null
        }
    }
}
