package com.example.engine

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * ForegroundService Persistente do DRL — Droid Remote Link.
 * Mantém o servidor de virtualização, codificadores MediaProjection (60 FPS) e o portal Web Desktop Multi-Janela ativos
 * mesmo com a tela física do smartphone apagada ou bloqueada, usando:
 * - ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION | FOREGROUND_SERVICE_TYPE_DATA_SYNC
 * - PowerManager.PARTIAL_WAKE_LOCK
 * - WifiManager.WifiLock (WIFI_MODE_FULL_LOW_LATENCY)
 */
class DrlVirtualHostService : Service() {

    private var cpuWakeLock: PowerManager.WakeLock? = null
    private var wifiLowLatencyLock: WifiManager.WifiLock? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        acquireWakeAndWifiLocks()
        DrlEmbeddedWebServer.startServer(applicationContext)
        _isServerRunning.value = true
        _serverStartedAtMillis.value = System.currentTimeMillis()
        DrlVirtualDisplayEngine.appendLog("[HOST-ONLINE] ForegroundService iniciado com PARTIAL_WAKE_LOCK e WifiLock Low-Latency.")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_SERVER) {
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildPersistentNotification()
        val isMediaProjectionRequest = intent?.action == ACTION_START_MEDIA_PROJECTION

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val fgsType = if (isMediaProjectionRequest || DrlVirtualDisplayEngine.isMediaProjectionActive()) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC or
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                } else {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                }
                startForeground(NOTIFICATION_ID, notification, fgsType)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Aviso ao iniciar ForegroundService: ${e.message}")
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
            } catch (_: Exception) {
            }
        }

        if (isMediaProjectionRequest && intent != null) {
            val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
            @Suppress("DEPRECATION")
            val resultData: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
            } else {
                intent.getParcelableExtra(EXTRA_RESULT_DATA)
            }

            if (resultData != null) {
                val targetPkg = intent.getStringExtra(EXTRA_TARGET_PACKAGE).orEmpty()
                val targetName = intent.getStringExtra(EXTRA_TARGET_APP_NAME).orEmpty()
                val targetOrientation = intent.getStringExtra(EXTRA_TARGET_ORIENTATION) ?: "PORTRAIT"

                val activated = DrlVirtualDisplayEngine.activateHardwareMediaProjection(
                    context = applicationContext,
                    resultCode = resultCode,
                    resultData = resultData,
                    preferredTargetPackage = targetPkg
                )

                if (activated && targetPkg.isNotBlank()) {
                    DrlVirtualDisplayEngine.launchAppInVirtualDisplay(
                        context = applicationContext,
                        packageName = targetPkg,
                        appName = targetName.ifBlank { targetPkg },
                        orientation = targetOrientation
                    )
                }
            }
        }

        _isServerRunning.value = true
        return START_STICKY
    }

    override fun onDestroy() {
        releaseWakeAndWifiLocks()
        DrlEmbeddedWebServer.stopServer()
        _isServerRunning.value = false
        DrlVirtualDisplayEngine.appendLog("[HOST-STANDBY] ForegroundService encerrado e WakeLocks liberados.")
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun acquireWakeAndWifiLocks() {
        try {
            val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
            cpuWakeLock = powerManager.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "DRL::VirtualDisplayHostCpuWakeLock"
            ).apply {
                setReferenceCounted(false)
                acquire(12 * 60 * 60 * 1000L)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Falha ao adquirir PARTIAL_WAKE_LOCK: ${e.message}")
        }

        try {
            val wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            val lockMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                WifiManager.WIFI_MODE_FULL_LOW_LATENCY
            } else {
                @Suppress("DEPRECATION")
                WifiManager.WIFI_MODE_FULL_HIGH_PERF
            }
            wifiLowLatencyLock = wifiManager.createWifiLock(lockMode, "DRL::UltraLowLatencyWebRtcWifiLock").apply {
                setReferenceCounted(false)
                acquire()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Falha ao adquirir WifiLock: ${e.message}")
        }
    }

    private fun releaseWakeAndWifiLocks() {
        try {
            if (cpuWakeLock?.isHeld == true) {
                cpuWakeLock?.release()
            }
        } catch (_: Exception) {
        }
        try {
            if (wifiLowLatencyLock?.isHeld == true) {
                wifiLowLatencyLock?.release()
            }
        } catch (_: Exception) {
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.fgs_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.fgs_notification_content)
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    private fun buildPersistentNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingOpen = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val activeCount = DrlVirtualDisplayEngine.activeInstances.value.size
        val contentText = if (activeCount > 0) {
            "$activeCount app(s) real(is) em transmissão 60 FPS • Operando em segundo plano."
        } else {
            getString(R.string.fgs_notification_content)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_drl_logo)
            .setContentTitle(getString(R.string.fgs_notification_title))
            .setContentText(contentText)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingOpen)
            .build()
    }

    companion object {
        private const val TAG = "DrlVirtualHostService"
        private const val CHANNEL_ID = "drl_virtual_host_channel"
        private const val NOTIFICATION_ID = 202601

        const val ACTION_STOP_SERVER = "com.example.engine.STOP_DRL_SERVER"
        const val ACTION_START_MEDIA_PROJECTION = "com.example.engine.START_DRL_MEDIA_PROJECTION"
        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_RESULT_DATA = "extra_result_data"
        const val EXTRA_TARGET_PACKAGE = "extra_target_package"
        const val EXTRA_TARGET_APP_NAME = "extra_target_app_name"
        const val EXTRA_TARGET_ORIENTATION = "extra_target_orientation"

        private val _isServerRunning = MutableStateFlow(false)
        val isServerRunning: StateFlow<Boolean> = _isServerRunning.asStateFlow()

        private val _serverStartedAtMillis = MutableStateFlow(System.currentTimeMillis())
        val serverStartedAtMillis: StateFlow<Long> = _serverStartedAtMillis.asStateFlow()

        fun startHostService(context: Context) {
            val intent = Intent(context, DrlVirtualHostService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
                _isServerRunning.value = true
                _serverStartedAtMillis.value = System.currentTimeMillis()
                DrlEmbeddedWebServer.startServer(context.applicationContext)
            } catch (e: Exception) {
                Log.w(TAG, "Iniciando servidor embarcado em modo direto: ${e.message}")
                _isServerRunning.value = true
                _serverStartedAtMillis.value = System.currentTimeMillis()
                DrlEmbeddedWebServer.startServer(context.applicationContext)
            }
        }

        fun startMediaProjectionSession(
            context: Context,
            resultCode: Int,
            resultData: Intent,
            targetPackage: String = "",
            targetAppName: String = "",
            targetOrientation: String = "PORTRAIT"
        ) {
            val intent = Intent(context, DrlVirtualHostService::class.java).apply {
                action = ACTION_START_MEDIA_PROJECTION
                putExtra(EXTRA_RESULT_CODE, resultCode)
                putExtra(EXTRA_RESULT_DATA, resultData)
                putExtra(EXTRA_TARGET_PACKAGE, targetPackage)
                putExtra(EXTRA_TARGET_APP_NAME, targetAppName)
                putExtra(EXTRA_TARGET_ORIENTATION, targetOrientation)
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Falha ao iniciar FGS de MediaProjection: ${e.message}", e)
            }
        }

        fun stopHostService(context: Context) {
            try {
                val intent = Intent(context, DrlVirtualHostService::class.java)
                context.stopService(intent)
            } catch (_: Exception) {
            }
            DrlEmbeddedWebServer.stopServer()
            _isServerRunning.value = false
        }
    }
}
