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
import android.view.accessibility.AccessibilityWindowInfo
import java.io.ByteArrayOutputStream
import java.util.concurrent.ConcurrentHashMap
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
 * 1. Detectar com precisão milimétrica quais aplicativos estão visíveis na tela e suas fronteiras (Rect)
 *    para garantir ISOLAMENTO ESTRITO DE APP ÚNICO (jamais vazar a tela inteira, launcher, notificações ou outros apps).
 * 2. Capturar frames recortados exclusivamente da janela do aplicativo selecionado via takeScreenshot (Android 11+).
 * 3. Injetar toques, swipes, texto (ACTION_SET_TEXT) e ações globais diretamente dentro da janela do app selecionado.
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
                AccessibilityEvent.TYPE_WINDOWS_CHANGED or
                AccessibilityEvent.TYPE_VIEW_FOCUSED or
                AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
            currentInfo.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            currentInfo.flags = AccessibilityServiceInfo.DEFAULT or
                AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS or
                AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
            currentInfo.notificationTimeout = 60L
            serviceInfo = currentInfo
        } catch (e: Exception) {
            Log.w(TAG, "Aviso ao aplicar serviceInfo dinâmico: ${e.message}")
        }

        try {
            DrlVirtualHostService.startHostService(applicationContext)
        } catch (_: Exception) {
        }

        refreshVisibleApplicationWindows()
        DrlVirtualDisplayEngine.appendLog("[A11Y-ISOLATION] DrlAccessibilityService ativo com filtro estrito de janela de app único.")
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

        // Atualiza SEMPRE o pacote real em primeiro plano (incluindo launcher, DRL Host, Chrome, SystemUI)
        // para jamais confundir outro app com o app selecionado para transmissão!
        val eventPkg = event?.packageName?.toString().orEmpty()
        if (eventPkg.isNotBlank() && event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            currentExactForegroundPackage = eventPkg
        }

        refreshVisibleApplicationWindows()

        if (DrlVirtualDisplayEngine.activeInstances.value.isNotEmpty()) {
            captureLiveUiTreeSnapshot()
            requestLiveScreenshotIfDue(minIntervalMs = 300L)
        }
    }

    override fun onInterrupt() {
        DrlVirtualDisplayEngine.appendLog("[A11Y-INTERRUPT] DrlAccessibilityService recebeu interrupção temporária.")
    }

    override fun onUnbind(intent: Intent?): Boolean {
        if (activeInstance === this) {
            activeInstance = null
        }
        visibleAppWindowBounds.clear()
        currentExactForegroundPackage = ""
        return true
    }

    override fun onRebind(intent: Intent?) {
        super.onRebind(intent)
        activeInstance = this
        refreshVisibleApplicationWindows()
        startPeriodicCaptureLoop()
    }

    override fun onDestroy() {
        if (activeInstance === this) {
            activeInstance = null
        }
        visibleAppWindowBounds.clear()
        super.onDestroy()
    }

    private fun startPeriodicCaptureLoop() {
        mainHandler.postDelayed(object : Runnable {
            override fun run() {
                if (activeInstance === this@DrlAccessibilityService) {
                    refreshVisibleApplicationWindows()
                    if (DrlVirtualDisplayEngine.activeInstances.value.isNotEmpty()) {
                        captureLiveUiTreeSnapshot()
                        requestLiveScreenshotIfDue(minIntervalMs = 350L)
                    }
                    mainHandler.postDelayed(this, 350L)
                }
            }
        }, 350L)
    }

    /**
     * Inspeciona TODAS as janelas de aplicativo atualmente visíveis na tela (suportando tela cheia,
     * tela dividida / split-screen e janelas flutuantes / freeform) e registra o Rect exato de cada pacote.
     * Exclui automaticamente barras de status, barras de navegação e notificações do sistema.
     */
    fun refreshVisibleApplicationWindows(): Map<String, Rect> {
        val freshBounds = mutableMapOf<String, Rect>()
        val dm = resources.displayMetrics
        val screenW = dm.widthPixels.coerceAtLeast(360)
        val screenH = dm.heightPixels.coerceAtLeast(640)
        val statusBarHeight = getSystemBarHeight("status_bar_height", (screenH * 0.035f).toInt())
        val navBarHeight = getSystemBarHeight("navigation_bar_height", (screenH * 0.055f).toInt())

        try {
            val allWindows = windows
            if (!allWindows.isNullOrEmpty()) {
                for (win in allWindows) {
                    if (win.type != AccessibilityWindowInfo.TYPE_APPLICATION) continue
                    val root = try { win.root } catch (_: Exception) { null } ?: continue
                    val pkg = root.packageName?.toString().orEmpty()
                    if (pkg.isBlank()) continue

                    val rect = Rect()
                    win.getBoundsInScreen(rect)

                    // Recorta barras do sistema caso a janela ocupe a tela inteira para exibir apenas a interface limpa do app
                    val clampedTop = if (rect.top < statusBarHeight) statusBarHeight else rect.top
                    val clampedBottom = if (rect.bottom > screenH - navBarHeight) screenH - navBarHeight else rect.bottom
                    val cleanRect = Rect(
                        rect.left.coerceIn(0, screenW),
                        clampedTop.coerceIn(0, screenH),
                        rect.right.coerceIn(0, screenW),
                        clampedBottom.coerceIn(0, screenH)
                    )

                    if (cleanRect.width() >= 120 && cleanRect.height() >= 120) {
                        freshBounds[pkg] = cleanRect
                        if (win.isActive || win.isFocused) {
                            currentExactForegroundPackage = pkg
                        }
                    }
                }
            }

            // Fallback complementar via rootInActiveWindow (caso a lista `windows` esteja vazia em alguma ROM)
            val activeRoot = rootInActiveWindow
            val activePkg = activeRoot?.packageName?.toString().orEmpty()
            if (activePkg.isNotBlank()) {
                currentExactForegroundPackage = activePkg
                if (!freshBounds.containsKey(activePkg)) {
                    val rect = Rect()
                    activeRoot.getBoundsInScreen(rect)
                    val clampedTop = if (rect.top < statusBarHeight) statusBarHeight else rect.top
                    val clampedBottom = if (rect.bottom > screenH - navBarHeight) screenH - navBarHeight else rect.bottom
                    val cleanRect = Rect(
                        rect.left.coerceIn(0, screenW),
                        clampedTop.coerceIn(0, screenH),
                        rect.right.coerceIn(0, screenW),
                        clampedBottom.coerceIn(0, screenH)
                    )
                    if (cleanRect.width() >= 120 && cleanRect.height() >= 120) {
                        freshBounds[activePkg] = cleanRect
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Erro ao inspecionar janelas visíveis: ${e.message}")
        }

        visibleAppWindowBounds.clear()
        visibleAppWindowBounds.putAll(freshBounds)
        freshBounds.forEach { (pkg, rect) ->
            lastKnownAppWindowBounds[pkg] = Rect(rect)
        }
        return freshBounds
    }

    private fun getSystemBarHeight(resourceName: String, fallbackPx: Int): Int {
        return try {
            val resId = resources.getIdentifier(resourceName, "dimen", "android")
            if (resId > 0) resources.getDimensionPixelSize(resId) else fallbackPx
        } catch (_: Exception) {
            fallbackPx
        }
    }

    /**
     * Captura a árvore real de elementos visíveis na janela ativa do Android (apenas para pacotes reais externos).
     */
    fun captureLiveUiTreeSnapshot(): LiveWindowTreeSnapshot? {
        return try {
            val root = rootInActiveWindow ?: return latestUiTreeSnapshot
            val pkg = root.packageName?.toString().orEmpty()
            if (pkg.isBlank() || pkg == packageName || pkg.startsWith("com.aistudio.") || pkg.startsWith("com.example")) {
                return latestUiTreeSnapshot
            }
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
                latestAppUiTreeSnapshots[pkg] = snapshot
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
     * Solicita captura real via AccessibilityService.takeScreenshot() (Android 11 / API 30+)
     * SOMENTE quando pelo menos um dos aplicativos selecionados pelo usuário estiver visível,
     * recortando o bitmap estritamente para o Rect da janela daquele aplicativo.
     */
    fun requestLiveScreenshotIfDue(minIntervalMs: Long = 350L) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val activeSessions = DrlVirtualDisplayEngine.activeInstances.value.values
        if (activeSessions.isEmpty()) return

        val visibleMap = refreshVisibleApplicationWindows()
        // Verifica se algum app selecionado está realmente visível agora
        val matchingVisibleTargets = activeSessions.mapNotNull { session ->
            val rect = visibleMap[session.packageName]
            if (rect != null) session.packageName to Rect(rect) else null
        }
        if (matchingVisibleTargets.isEmpty()) {
            // Nenhum app selecionado está visível (ex: usuário abriu Home, DRL Host, Chrome ou outro app).
            // NÃO captura nada para jamais vazar a tela inteira!
            return
        }

        val now = System.currentTimeMillis()
        if (now - lastScreenshotMillis.get() < minIntervalMs) return
        if (!isCapturingScreenshot.compareAndSet(false, true)) return
        lastScreenshotMillis.set(now)

        val dm = resources.displayMetrics
        val screenW = dm.widthPixels.coerceAtLeast(360)
        val screenH = dm.heightPixels.coerceAtLeast(640)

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
                                    for ((targetPkg, windowRect) in matchingVisibleTargets) {
                                        val scaleX = swBitmap.width.toFloat() / screenW.toFloat()
                                        val scaleY = swBitmap.height.toFloat() / screenH.toFloat()

                                        val cropLeft = (windowRect.left * scaleX).toInt().coerceIn(0, swBitmap.width - 2)
                                        val cropTop = (windowRect.top * scaleY).toInt().coerceIn(0, swBitmap.height - 2)
                                        val cropRight = (windowRect.right * scaleX).toInt().coerceIn(cropLeft + 2, swBitmap.width)
                                        val cropBottom = (windowRect.bottom * scaleY).toInt().coerceIn(cropTop + 2, swBitmap.height)
                                        val cropW = (cropRight - cropLeft).coerceAtLeast(2)
                                        val cropH = (cropBottom - cropTop).coerceAtLeast(2)

                                        val cropped = Bitmap.createBitmap(swBitmap, cropLeft, cropTop, cropW, cropH)
                                        val targetW = if (cropW > cropH) 720 else 440
                                        val targetH = ((cropH.toFloat() / cropW.toFloat()) * targetW).toInt().coerceAtLeast(240)
                                        val scaled = Bitmap.createScaledBitmap(cropped, targetW, targetH, true)
                                        cropped.recycle()

                                        val out = ByteArrayOutputStream()
                                        scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
                                        scaled.recycle()

                                        val bytes = out.toByteArray()
                                        if (bytes.isNotEmpty()) {
                                            latestPackageScreenJpeg[targetPkg] = bytes
                                            DrlVirtualDisplayEngine.latestPackageHardwareJpeg[targetPkg] = bytes
                                        }
                                    }
                                    swBitmap.recycle()
                                }
                            } else {
                                hwBuffer.close()
                            }
                        } catch (e: Exception) {
                            Log.w(TAG, "Erro ao recortar ScreenshotResult por janela: ${e.message}")
                        } finally {
                            isCapturingScreenshot.set(false)
                        }
                    }

                    override fun onFailure(errorCode: Int) {
                        isCapturingScreenshot.set(false)
                    }
                }
            )
        } catch (_: Exception) {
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
     * Injeta um toque nas coordenadas normalizadas (0..1) mapeadas EXCLUSIVAMENTE dentro do Rect
     * da janela do aplicativo selecionado.
     */
    fun dispatchNormalizedTap(
        virtualDisplayId: Int,
        targetPackage: String,
        normX: Float,
        normY: Float,
        durationMs: Long = 65L
    ): Boolean {
        val targetDisplay = resolveTargetDisplayId(virtualDisplayId)
        val dm = resources.displayMetrics
        val fallbackBounds = Rect(0, 0, dm.widthPixels.coerceAtLeast(360), dm.heightPixels.coerceAtLeast(640))
        val bounds = getVisibleAppBounds(targetPackage)
            ?: lastKnownAppWindowBounds[targetPackage]
            ?: fallbackBounds

        val x = bounds.left + (normX.coerceIn(0.01f, 0.99f) * bounds.width())
        val y = bounds.top + (normY.coerceIn(0.01f, 0.99f) * bounds.height())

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
                            requestLiveScreenshotIfDue(minIntervalMs = 200L)
                        }, 180L)
                    }
                },
                mainHandler
            )
        } catch (e: Exception) {
            Log.w(TAG, "Falha ao despachar toque: ${e.message}")
            false
        }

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
                requestLiveScreenshotIfDue(minIntervalMs = 200L)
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
     * Injeta um gesto de arrasto (swipe) ou rolagem dentro do Rect da janela do aplicativo selecionado.
     */
    fun dispatchNormalizedSwipe(
        virtualDisplayId: Int,
        targetPackage: String,
        startNormX: Float,
        startNormY: Float,
        endNormX: Float,
        endNormY: Float,
        durationMs: Long = 240L
    ): Boolean {
        val targetDisplay = resolveTargetDisplayId(virtualDisplayId)
        val dm = resources.displayMetrics
        val fallbackBounds = Rect(0, 0, dm.widthPixels.coerceAtLeast(360), dm.heightPixels.coerceAtLeast(640))
        val bounds = getVisibleAppBounds(targetPackage)
            ?: lastKnownAppWindowBounds[targetPackage]
            ?: fallbackBounds

        val sx = bounds.left + (startNormX.coerceIn(0.01f, 0.99f) * bounds.width())
        val sy = bounds.top + (startNormY.coerceIn(0.01f, 0.99f) * bounds.height())
        val ex = bounds.left + (endNormX.coerceIn(0.01f, 0.99f) * bounds.width())
        val ey = bounds.top + (endNormY.coerceIn(0.01f, 0.99f) * bounds.height())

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
                            requestLiveScreenshotIfDue(minIntervalMs = 200L)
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
     * Injeta texto diretamente no campo editável em foco da janela do aplicativo selecionado via ACTION_SET_TEXT.
     */
    fun injectTextOnVirtualDisplay(virtualDisplayId: Int, targetPackage: String, text: String): Boolean {
        if (text.isEmpty()) return false
        return try {
            val targetRoot = windows?.firstOrNull {
                it.type == AccessibilityWindowInfo.TYPE_APPLICATION &&
                    it.root?.packageName?.toString() == targetPackage
            }?.root ?: rootInActiveWindow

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
                    requestLiveScreenshotIfDue(minIntervalMs = 200L)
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
                requestLiveScreenshotIfDue(minIntervalMs = 200L)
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
        var currentExactForegroundPackage: String = ""

        @Volatile
        var latestUiTreeSnapshot: LiveWindowTreeSnapshot? = null
            private set

        val visibleAppWindowBounds = ConcurrentHashMap<String, Rect>()
        val lastKnownAppWindowBounds = ConcurrentHashMap<String, Rect>()
        val latestPackageScreenJpeg = ConcurrentHashMap<String, ByteArray>()
        val latestAppUiTreeSnapshots = ConcurrentHashMap<String, LiveWindowTreeSnapshot>()

        fun isAccessibilityConnected(): Boolean = activeInstance != null

        /**
         * Retorna o Rect exato da janela do pacote SE E SOMENTE SE ele estiver realmente visível agora na tela
         * (suportando tela cheia, tela dividida ou janela flutuante). Retorna null se estiver em segundo plano.
         */
        fun getVisibleAppBounds(targetPackage: String): Rect? {
            val direct = visibleAppWindowBounds[targetPackage]
            if (direct != null) return Rect(direct)

            // Match flexível para pacotes que abrem sub-pacotes do mesmo app (ex: com.google.android.calendar / com.android.calendar)
            val prefix = targetPackage.substringBeforeLast('.')
            if (prefix.length >= 8) {
                val matched = visibleAppWindowBounds.entries.firstOrNull { (pkg, _) ->
                    pkg == targetPackage || pkg.startsWith("$targetPackage.")
                }
                if (matched != null) return Rect(matched.value)
            }
            return null
        }

        fun isPackageCurrentlyVisible(targetPackage: String): Boolean {
            return getVisibleAppBounds(targetPackage) != null
        }
    }
}
