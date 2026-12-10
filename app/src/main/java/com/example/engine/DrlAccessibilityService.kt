package com.example.engine

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

data class LiveAccessibilityNodeSnapshot(
    val text: String,
    val contentDesc: String,
    val className: String,
    val bounds: Rect,
    val isClickable: Boolean,
    val isEditable: Boolean
)

data class LiveWindowTreeSnapshot(
    val packageName: String,
    val screenWidth: Int,
    val screenHeight: Int,
    val capturedAtMillis: Long,
    val nodes: List<LiveAccessibilityNodeSnapshot>
)

/**
 * Serviço de Acessibilidade Proprietário do DRL (Droid Remote Link).
 * Responsável por:
 * 1. Iniciar aplicativos remotamente mesmo em segundo plano (isento de bloqueio BAL do Android).
 * 2. Capturar frames reais da tela do aplicativo em execução via takeScreenshot (Android 11+)
 *    e inspecionar a árvore de UI real (AccessibilityNodeInfo) em tempo real.
 * 3. Injetar toques, swipes, texto (ACTION_SET_TEXT) e botões globais (Voltar, Início, Recentes)
 *    nas coordenadas exatas enviadas pelo navegador Web Desktop OS.
 */
class DrlAccessibilityService : AccessibilityService() {

    private val screenshotExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val isCapturingScreenshot = AtomicBoolean(false)
    private val lastScreenshotMillis = AtomicLong(0L)

    override fun onServiceConnected() {
        super.onServiceConnected()
        activeInstance = this

        try {
            val currentInfo = serviceInfo ?: AccessibilityServiceInfo()
            currentInfo.eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or
                AccessibilityEvent.TYPE_VIEW_FOCUSED or
                AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
            currentInfo.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            currentInfo.flags = AccessibilityServiceInfo.DEFAULT or
                AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS or
                AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
            currentInfo.notificationTimeout = 100L
            serviceInfo = currentInfo
        } catch (e: Exception) {
            Log.w(TAG, "Aviso ao aplicar serviceInfo dinâmico: ${e.message}")
        }

        try {
            DrlVirtualHostService.startHostService(applicationContext)
        } catch (_: Exception) {
        }

        DrlVirtualDisplayEngine.appendLog("[A11Y-CONNECTED] DrlAccessibilityService ativo com captura de tela em tempo real e injeção de gestos.")
        startPeriodicCaptureLoop()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        activeInstance = this
        return START_STICKY
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (activeInstance == null) {
            activeInstance = this
        }
        val pkg = event?.packageName?.toString().orEmpty()
        if (pkg.isNotBlank() && !pkg.startsWith("com.aistudio.") && pkg != packageName) {
            lastObservedForegroundPackage = pkg
        }
        captureLiveUiTreeSnapshot()
        requestLiveScreenshotIfDue(minIntervalMs = 550L)
    }

    override fun onInterrupt() {
        DrlVirtualDisplayEngine.appendLog("[A11Y-INTERRUPT] DrlAccessibilityService recebeu interrupção temporária.")
    }

    override fun onUnbind(intent: Intent?): Boolean {
        if (activeInstance === this) {
            activeInstance = null
        }
        return true
    }

    override fun onRebind(intent: Intent?) {
        super.onRebind(intent)
        activeInstance = this
        startPeriodicCaptureLoop()
    }

    override fun onDestroy() {
        if (activeInstance === this) {
            activeInstance = null
        }
        super.onDestroy()
    }

    private fun startPeriodicCaptureLoop() {
        mainHandler.postDelayed(object : Runnable {
            override fun run() {
                if (activeInstance === this@DrlAccessibilityService) {
                    if (DrlVirtualDisplayEngine.activeInstances.value.isNotEmpty()) {
                        captureLiveUiTreeSnapshot()
                        requestLiveScreenshotIfDue(minIntervalMs = 650L)
                    }
                    mainHandler.postDelayed(this, 650L)
                }
            }
        }, 650L)
    }

    /**
     * Captura a árvore real de elementos visíveis na janela ativa do Android.
     */
    fun captureLiveUiTreeSnapshot(): LiveWindowTreeSnapshot? {
        return try {
            val root = rootInActiveWindow ?: return latestUiTreeSnapshot
            val pkg = root.packageName?.toString().orEmpty()
            val dm = resources.displayMetrics
            val screenW = dm.widthPixels.coerceAtLeast(360)
            val screenH = dm.heightPixels.coerceAtLeast(640)
            val collected = mutableListOf<LiveAccessibilityNodeSnapshot>()
            collectVisibleNodes(root, collected, 0)
            if (collected.isNotEmpty()) {
                val snapshot = LiveWindowTreeSnapshot(
                    packageName = pkg,
                    screenWidth = screenW,
                    screenHeight = screenH,
                    capturedAtMillis = System.currentTimeMillis(),
                    nodes = collected
                )
                latestUiTreeSnapshot = snapshot
                if (pkg.isNotBlank() && !pkg.startsWith("com.aistudio.") && pkg != packageName) {
                    latestAppUiTreeSnapshots[pkg] = snapshot
                }
                snapshot
            } else {
                latestUiTreeSnapshot
            }
        } catch (_: Exception) {
            latestUiTreeSnapshot
        }
    }

    private fun collectVisibleNodes(
        node: AccessibilityNodeInfo?,
        out: MutableList<LiveAccessibilityNodeSnapshot>,
        depth: Int
    ) {
        if (node == null || depth > 14 || out.size >= 90) return
        if (!node.isVisibleToUser) return

        val rect = Rect()
        node.getBoundsInScreen(rect)
        val txt = node.text?.toString()?.trim().orEmpty()
        val desc = node.contentDescription?.toString()?.trim().orEmpty()
        val cls = node.className?.toString()?.substringAfterLast('.') ?: "View"

        if (rect.width() > 8 && rect.height() > 8 && (txt.isNotEmpty() || desc.isNotEmpty() || node.isClickable || node.isEditable)) {
            out.add(
                LiveAccessibilityNodeSnapshot(
                    text = txt,
                    contentDesc = desc,
                    className = cls,
                    bounds = rect,
                    isClickable = node.isClickable,
                    isEditable = node.isEditable
                )
            )
        }

        val count = node.childCount
        for (i in 0 until count) {
            collectVisibleNodes(node.getChild(i), out, depth + 1)
        }
    }

    /**
     * Solicita captura real de screenshot via AccessibilityService.takeScreenshot() (Android 11 / API 30+).
     */
    fun requestLiveScreenshotIfDue(minIntervalMs: Long = 500L) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val now = System.currentTimeMillis()
        if (now - lastScreenshotMillis.get() < minIntervalMs) return
        if (!isCapturingScreenshot.compareAndSet(false, true)) return
        lastScreenshotMillis.set(now)

        try {
            takeScreenshot(
                Display.DEFAULT_DISPLAY,
                screenshotExecutor,
                object : TakeScreenshotCallback {
                    override fun onSuccess(screenshot: ScreenshotResult) {
                        try {
                            val hwBuffer = screenshot.hardwareBuffer
                            val colorSpace = screenshot.colorSpace
                            val wrapped = Bitmap.wrapHardwareBuffer(hwBuffer, colorSpace)
                            if (wrapped != null) {
                                val swBitmap = wrapped.copy(Bitmap.Config.ARGB_8888, false)
                                wrapped.recycle()
                                hwBuffer.close()
                                if (swBitmap != null) {
                                    // Redimensiona proporcionalmente para streaming rápido (largura ~480px)
                                    val targetW = if (swBitmap.width > swBitmap.height) 720 else 420
                                    val targetH = ((swBitmap.height.toFloat() / swBitmap.width.toFloat()) * targetW).toInt().coerceAtLeast(360)
                                    val scaled = Bitmap.createScaledBitmap(swBitmap, targetW, targetH, true)
                                    swBitmap.recycle()

                                    val out = ByteArrayOutputStream()
                                    scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)
                                    scaled.recycle()

                                    val bytes = out.toByteArray()
                                    if (bytes.isNotEmpty()) {
                                        latestRealScreenJpeg = bytes
                                        latestRealScreenTimestamp = System.currentTimeMillis()
                                        val activePkg = rootInActiveWindow?.packageName?.toString().orEmpty()
                                        if (activePkg.isNotBlank() && activePkg != packageName && !activePkg.startsWith("com.aistudio.")) {
                                            latestPackageScreenJpeg[activePkg] = bytes
                                        }
                                    }
                                }
                            } else {
                                hwBuffer.close()
                            }
                        } catch (e: Exception) {
                            Log.w(TAG, "Erro ao converter ScreenshotResult: ${e.message}")
                        } finally {
                            isCapturingScreenshot.set(false)
                        }
                    }

                    override fun onFailure(errorCode: Int) {
                        isCapturingScreenshot.set(false)
                    }
                }
            )
        } catch (e: Exception) {
            isCapturingScreenshot.set(false)
        }
    }

    private fun resolveTargetDisplayId(virtualDisplayId: Int): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && virtualDisplayId > Display.DEFAULT_DISPLAY) {
            try {
                val windowsOnVirtual = windowsOnAllDisplays.get(virtualDisplayId)
                if (windowsOnVirtual != null && windowsOnVirtual.isNotEmpty()) {
                    return virtualDisplayId
                }
            } catch (_: Exception) {
            }
        }
        return Display.DEFAULT_DISPLAY
    }

    /**
     * Injeta um toque simples ou longo nas coordenadas normalizadas (normX, normY) mapeadas para a tela real ou virtual.
     */
    fun dispatchNormalizedTap(
        virtualDisplayId: Int,
        normX: Float,
        normY: Float,
        durationMs: Long = 65L
    ): Boolean {
        val targetDisplay = resolveTargetDisplayId(virtualDisplayId)
        val dm = resources.displayMetrics
        val screenW = dm.widthPixels.coerceAtLeast(360)
        val screenH = dm.heightPixels.coerceAtLeast(640)
        val x = (normX.coerceIn(0.01f, 0.99f) * screenW)
        val y = (normY.coerceIn(0.01f, 0.99f) * screenH)

        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs.coerceIn(25L, 2000L))
        val builder = GestureDescription.Builder().addStroke(stroke)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && targetDisplay > Display.DEFAULT_DISPLAY) {
            builder.setDisplayId(targetDisplay)
        }

        val dispatched = try {
            dispatchGesture(
                builder.build(),
                object : GestureResultCallback() {
                    override fun onCompleted(gestureDescription: GestureDescription?) {
                        mainHandler.postDelayed({
                            captureLiveUiTreeSnapshot()
                            requestLiveScreenshotIfDue(minIntervalMs = 250L)
                        }, 180L)
                    }
                },
                mainHandler
            )
        } catch (e: Exception) {
            Log.w(TAG, "Falha ao despachar toque: ${e.message}")
            false
        }

        // Fallback complementar: aciona ACTION_CLICK no nó clicável sob a coordenada (x, y)
        if (!dispatched) {
            performNodeClickAt(x.toInt(), y.toInt())
        }
        return dispatched
    }

    private fun performNodeClickAt(px: Int, py: Int): Boolean {
        return try {
            val root = rootInActiveWindow ?: return false
            val target = findSmallestClickableNodeAt(root, px, py)
            val result = target?.performAction(AccessibilityNodeInfo.ACTION_CLICK) ?: false
            mainHandler.postDelayed({
                captureLiveUiTreeSnapshot()
                requestLiveScreenshotIfDue(minIntervalMs = 250L)
            }, 180L)
            result
        } catch (_: Exception) {
            false
        }
    }

    private fun findSmallestClickableNodeAt(node: AccessibilityNodeInfo?, px: Int, py: Int): AccessibilityNodeInfo? {
        if (node == null || !node.isVisibleToUser) return null
        val rect = Rect()
        node.getBoundsInScreen(rect)
        if (!rect.contains(px, py)) return null

        for (i in 0 until node.childCount) {
            val childMatch = findSmallestClickableNodeAt(node.getChild(i), px, py)
            if (childMatch != null) return childMatch
        }
        return if (node.isClickable || node.isFocusable) node else null
    }

    /**
     * Injeta um gesto de arrasto (swipe) ou rolagem em coordenadas normalizadas (0..1).
     */
    fun dispatchNormalizedSwipe(
        virtualDisplayId: Int,
        startNormX: Float,
        startNormY: Float,
        endNormX: Float,
        endNormY: Float,
        durationMs: Long = 240L
    ): Boolean {
        val targetDisplay = resolveTargetDisplayId(virtualDisplayId)
        val dm = resources.displayMetrics
        val screenW = dm.widthPixels.coerceAtLeast(360)
        val screenH = dm.heightPixels.coerceAtLeast(640)

        val sx = (startNormX.coerceIn(0.01f, 0.99f) * screenW)
        val sy = (startNormY.coerceIn(0.01f, 0.99f) * screenH)
        val ex = (endNormX.coerceIn(0.01f, 0.99f) * screenW)
        val ey = (endNormY.coerceIn(0.01f, 0.99f) * screenH)

        val path = Path().apply {
            moveTo(sx, sy)
            lineTo(ex, ey)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs.coerceIn(50L, 3000L))
        val builder = GestureDescription.Builder().addStroke(stroke)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && targetDisplay > Display.DEFAULT_DISPLAY) {
            builder.setDisplayId(targetDisplay)
        }
        return try {
            dispatchGesture(
                builder.build(),
                object : GestureResultCallback() {
                    override fun onCompleted(gestureDescription: GestureDescription?) {
                        mainHandler.postDelayed({
                            captureLiveUiTreeSnapshot()
                            requestLiveScreenshotIfDue(minIntervalMs = 250L)
                        }, 200L)
                    }
                },
                mainHandler
            )
        } catch (e: Exception) {
            Log.w(TAG, "Falha ao despachar swipe: ${e.message}")
            false
        }
    }

    /**
     * Injeta texto diretamente no campo editável em foco (ou no primeiro EditText visível da janela) via ACTION_SET_TEXT.
     */
    fun injectTextOnVirtualDisplay(virtualDisplayId: Int, text: String): Boolean {
        if (text.isEmpty()) return false
        return try {
            val targetDisplay = resolveTargetDisplayId(virtualDisplayId)
            val targetRoot = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && targetDisplay > Display.DEFAULT_DISPLAY) {
                windowsOnAllDisplays.get(targetDisplay)?.firstOrNull()?.root ?: rootInActiveWindow
            } else {
                rootInActiveWindow
            }
            val editableNode = targetRoot?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
                ?.takeIf { it.isEditable }
                ?: findFirstEditableNode(targetRoot)

            if (editableNode != null) {
                val args = Bundle().apply {
                    putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
                }
                editableNode.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
                val ok = editableNode.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
                mainHandler.postDelayed({
                    captureLiveUiTreeSnapshot()
                    requestLiveScreenshotIfDue(minIntervalMs = 250L)
                }, 180L)
                ok
            } else {
                false
            }
        } catch (e: Exception) {
            Log.w(TAG, "Falha ao injetar texto via Accessibility: ${e.message}")
            false
        }
    }

    private fun findFirstEditableNode(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        if (node == null) return null
        if (node.isEditable && node.isVisibleToUser) return node
        for (i in 0 until node.childCount) {
            val found = findFirstEditableNode(node.getChild(i))
            if (found != null) return found
        }
        return null
    }

    /**
     * Executa ações globais de sistema (BACK, HOME, RECENTS).
     */
    fun performGlobalNavigation(actionName: String, virtualDisplayId: Int): Boolean {
        val actionConst = when (actionName.uppercase()) {
            "BACK" -> GLOBAL_ACTION_BACK
            "HOME" -> GLOBAL_ACTION_HOME
            "RECENTS" -> GLOBAL_ACTION_RECENTS
            else -> return false
        }
        return try {
            val ok = performGlobalAction(actionConst)
            mainHandler.postDelayed({
                captureLiveUiTreeSnapshot()
                requestLiveScreenshotIfDue(minIntervalMs = 250L)
            }, 220L)
            ok
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        private const val TAG = "DrlAccessibility"

        @Volatile
        var activeInstance: DrlAccessibilityService? = null
            private set

        @Volatile
        var latestRealScreenJpeg: ByteArray? = null
            private set

        @Volatile
        var latestRealScreenTimestamp: Long = 0L
            private set

        @Volatile
        var latestUiTreeSnapshot: LiveWindowTreeSnapshot? = null
            private set

        @Volatile
        var lastObservedForegroundPackage: String = ""
            private set

        val latestPackageScreenJpeg = java.util.concurrent.ConcurrentHashMap<String, ByteArray>()
        val latestAppUiTreeSnapshots = java.util.concurrent.ConcurrentHashMap<String, LiveWindowTreeSnapshot>()

        fun isAccessibilityConnected(): Boolean = activeInstance != null
    }
}
