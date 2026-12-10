package com.example.engine

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Serviço de Acessibilidade Proprietário do DRL (Droid Remote Link).
 * Configurado com START_STICKY, auto-reconexão e escopo leve de eventos para evitar
 * que gerenciadores de bateria OEM desativem o serviço em segundo plano.
 */
class DrlAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        activeInstance = this

        try {
            val currentInfo = serviceInfo ?: AccessibilityServiceInfo()
            currentInfo.eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or
                AccessibilityEvent.TYPE_VIEW_FOCUSED
            currentInfo.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            currentInfo.flags = AccessibilityServiceInfo.DEFAULT or
                AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS or
                AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
            currentInfo.notificationTimeout = 120L
            serviceInfo = currentInfo
        } catch (e: Exception) {
            Log.w(TAG, "Aviso ao aplicar serviceInfo dinâmico: ${e.message}")
        }

        // Garante que o ForegroundService persistente (PARTIAL_WAKE_LOCK) esteja ativo
        // para proteger o processo contra encerramento em segundo plano (OEM Killers).
        try {
            DrlVirtualHostService.startHostService(applicationContext)
        } catch (_: Exception) {
        }

        DrlVirtualDisplayEngine.appendLog("[A11Y-CONNECTED] DrlAccessibilityService vinculado com proteção ForegroundService anti-desconexão.")
        Log.i(TAG, "DrlAccessibilityService conectado e blindado.")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        activeInstance = this
        return START_STICKY
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (activeInstance == null) {
            activeInstance = this
        }
    }

    override fun onInterrupt() {
        DrlVirtualDisplayEngine.appendLog("[A11Y-INTERRUPT] DrlAccessibilityService recebeu interrupção temporária (mantendo instância ativa).")
    }

    override fun onUnbind(intent: Intent?): Boolean {
        if (activeInstance === this) {
            activeInstance = null
        }
        DrlVirtualDisplayEngine.appendLog("[A11Y-UNBIND] O sistema desvinculou o serviço de acessibilidade. Solicite reativação ou verifique Restrições de Bateria.")
        // Retorna true para permitir onRebind caso o sistema reconecte o serviço
        return true
    }

    override fun onRebind(intent: Intent?) {
        super.onRebind(intent)
        activeInstance = this
        DrlVirtualDisplayEngine.appendLog("[A11Y-REBIND] DrlAccessibilityService reconectado automaticamente pelo sistema.")
    }

    override fun onDestroy() {
        if (activeInstance === this) {
            activeInstance = null
        }
        super.onDestroy()
    }

    /**
     * Injeta um toque simples ou longo nas coordenadas (x, y) exclusivamente no virtualDisplayId.
     */
    fun dispatchTapOnVirtualDisplay(
        virtualDisplayId: Int,
        x: Float,
        y: Float,
        durationMs: Long = 65L
    ): Boolean {
        if (virtualDisplayId == Display.DEFAULT_DISPLAY) {
            Log.w(TAG, "Bloqueado despacho no DEFAULT_DISPLAY (0) para preservar isolamento físico.")
            return false
        }
        val path = Path().apply { moveTo(x.coerceAtLeast(1f), y.coerceAtLeast(1f)) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs.coerceIn(20L, 2000L))
        val builder = GestureDescription.Builder().addStroke(stroke)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setDisplayId(virtualDisplayId)
        }
        return try {
            dispatchGesture(builder.build(), null, null)
        } catch (e: Exception) {
            Log.w(TAG, "Falha ao despachar toque no display #$virtualDisplayId: ${e.message}")
            false
        }
    }

    /**
     * Injeta um gesto de arrasto (swipe) ou rolagem exclusivamente no virtualDisplayId.
     */
    fun dispatchSwipeOnVirtualDisplay(
        virtualDisplayId: Int,
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        durationMs: Long = 220L
    ): Boolean {
        if (virtualDisplayId == Display.DEFAULT_DISPLAY) {
            return false
        }
        val path = Path().apply {
            moveTo(startX.coerceAtLeast(1f), startY.coerceAtLeast(1f))
            lineTo(endX.coerceAtLeast(1f), endY.coerceAtLeast(1f))
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs.coerceIn(40L, 3000L))
        val builder = GestureDescription.Builder().addStroke(stroke)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setDisplayId(virtualDisplayId)
        }
        return try {
            dispatchGesture(builder.build(), null, null)
        } catch (e: Exception) {
            Log.w(TAG, "Falha ao despachar swipe no display #$virtualDisplayId: ${e.message}")
            false
        }
    }

    /**
     * Injeta texto diretamente no campo editável em foco na janela virtual via ACTION_SET_TEXT.
     */
    fun injectTextOnVirtualDisplay(virtualDisplayId: Int, text: String): Boolean {
        if (virtualDisplayId == Display.DEFAULT_DISPLAY || text.isEmpty()) return false
        return try {
            val targetRoot = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                windowsOnAllDisplays.get(virtualDisplayId)
                    ?.firstOrNull()
                    ?.root
            } else {
                rootInActiveWindow
            }
            val focusedNode = targetRoot?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            if (focusedNode != null && focusedNode.isEditable) {
                val args = Bundle().apply {
                    putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
                }
                val ok = focusedNode.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
                focusedNode.recycle()
                ok
            } else {
                false
            }
        } catch (e: Exception) {
            Log.w(TAG, "Injeção de texto em display #$virtualDisplayId via buffer virtual: ${e.message}")
            false
        }
    }

    /**
     * Executa ações de sistema (BACK, HOME, RECENTS).
     */
    fun performGlobalNavigation(actionName: String, virtualDisplayId: Int): Boolean {
        if (virtualDisplayId == Display.DEFAULT_DISPLAY) return false
        val actionConst = when (actionName) {
            "BACK" -> GLOBAL_ACTION_BACK
            "HOME" -> GLOBAL_ACTION_HOME
            "RECENTS" -> GLOBAL_ACTION_RECENTS
            else -> return false
        }
        return try {
            performGlobalAction(actionConst)
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        private const val TAG = "DrlAccessibility"

        @Volatile
        var activeInstance: DrlAccessibilityService? = null
            private set

        fun isAccessibilityConnected(): Boolean = activeInstance != null
    }
}
