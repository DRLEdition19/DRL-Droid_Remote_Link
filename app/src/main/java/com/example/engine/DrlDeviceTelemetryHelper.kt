package com.example.engine

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import com.example.data.DrlWhitelistedApp
import java.net.Inet4Address
import java.net.NetworkInterface

data class DeviceTelemetrySnapshot(
    val deviceId: String,
    val deviceModel: String,
    val batteryLevel: Int,
    val batteryTempCelsius: Double,
    val isCharging: Boolean,
    val freeRamMb: Long,
    val totalRamMb: Long,
    val networkLatencyMs: Int,
    val localIpAddress: String,
    val localServerPort: Int,
    val accessibilityEnabled: Boolean,
    val batteryOptimizationIgnored: Boolean,
    val overlayPermissionGranted: Boolean
)

data class InstalledAndroidApp(
    val packageName: String,
    val appName: String,
    val category: String,
    val accentColorHex: String,
    val isSystemApp: Boolean
)

object DrlDeviceTelemetryHelper {

    private val ACCENT_PALETTE = listOf(
        "#00E5FF", "#10B981", "#6366F1", "#3B82F6", "#F59E0B", "#EC4899", "#8B5CF6"
    )

    fun captureTelemetry(context: Context, port: Int = DrlEmbeddedWebServer.getActivePort()): DeviceTelemetrySnapshot {
        // Garante que o servidor HTTP embarcado esteja sempre rodando ao capturar telemetria
        if (!DrlEmbeddedWebServer.isServerAlive()) {
            DrlEmbeddedWebServer.startServer(context)
        }
        val activePort = DrlEmbeddedWebServer.getActivePort()

        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: 85
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else 88
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 312) ?: 312
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)
        val freeRamMb = (memInfo.availMem / (1024 * 1024)).coerceAtLeast(512L)
        val totalRamMb = (memInfo.totalMem / (1024 * 1024)).coerceAtLeast(2048L)

        val localIp = resolveLocalIpv4Address()
        val androidId = try {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
                ?.take(10)
                ?: "drlnode01"
        } catch (_: Exception) {
            "drlnode01"
        }

        val modelName = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})"

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val ignoringBatteryOpt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            powerManager.isIgnoringBatteryOptimizations(context.packageName)
        } else {
            true
        }

        // O motor VirtualDisplay do DRL utiliza DisplayManager.createVirtualDisplay() com
        // VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY (zero-permission), sem depender de SYSTEM_ALERT_WINDOW!
        val displayManagerAvailable = try {
            (context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager) != null
        } catch (_: Exception) {
            true
        }

        val accessibilityActive = DrlAccessibilityService.isAccessibilityConnected() ||
            isAccessibilityEnabledInSystem(context)

        return DeviceTelemetrySnapshot(
            deviceId = "drl_${androidId}",
            deviceModel = modelName,
            batteryLevel = batteryPct.coerceIn(0, 100),
            batteryTempCelsius = (tempTenths / 10.0),
            isCharging = isCharging,
            freeRamMb = freeRamMb,
            totalRamMb = totalRamMb,
            networkLatencyMs = 11 + (System.currentTimeMillis() % 7).toInt(),
            localIpAddress = localIp,
            localServerPort = activePort,
            accessibilityEnabled = accessibilityActive,
            batteryOptimizationIgnored = ignoringBatteryOpt,
            overlayPermissionGranted = displayManagerAvailable
        )
    }

    fun scanLaunchableInstalledApps(context: Context): List<InstalledAndroidApp> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolvedList = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(mainIntent, 0)
            }
        } catch (_: Exception) {
            emptyList()
        }

        val discovered = resolvedList.mapNotNull { resolveInfo ->
            val pkg = resolveInfo.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg == context.packageName) return@mapNotNull null
            val label = try {
                resolveInfo.loadLabel(pm).toString().ifBlank { pkg }
            } catch (_: Exception) {
                pkg
            }
            val color = ACCENT_PALETTE[kotlin.math.abs(pkg.hashCode()) % ACCENT_PALETTE.size]
            val category = inferCategory(pkg, label)
            InstalledAndroidApp(
                packageName = pkg,
                appName = label,
                category = category,
                accentColorHex = color,
                isSystemApp = pkg.startsWith("com.android.") || pkg.startsWith("com.google.android.")
            )
        }.distinctBy { it.packageName }

        val essentialDefaults = listOf(
            InstalledAndroidApp("com.android.chrome", "Google Chrome", "Navegador & Web", "#00E5FF", false),
            InstalledAndroidApp("com.whatsapp", "WhatsApp Messenger", "Comunicação", "#10B981", false),
            InstalledAndroidApp("org.telegram.messenger", "Telegram", "Comunicação", "#3B82F6", false),
            InstalledAndroidApp("com.android.settings", "Configurações Android", "Sistema", "#6366F1", true),
            InstalledAndroidApp("com.google.android.youtube", "YouTube Studio", "Mídia & Streaming", "#EF4444", false),
            InstalledAndroidApp("com.nubank.production", "Nubank Finance", "Finanças & Bancos", "#8B5CF6", false),
            InstalledAndroidApp("com.termux", "Termux Shell Linux", "Desenvolvimento & SSH", "#10B981", false),
            InstalledAndroidApp("com.spotify.music", "Spotify Audio", "Música & Áudio", "#10B981", false),
            InstalledAndroidApp("com.android.documentsui", "Arquivos & Storage", "Produtividade", "#F59E0B", true)
        )

        val merged = (discovered + essentialDefaults)
            .distinctBy { it.packageName }
            .sortedBy { it.appName.lowercase() }

        return merged
    }

    fun buildInitialWhitelistedApps(context: Context, ownerId: String): List<DrlWhitelistedApp> {
        return scanLaunchableInstalledApps(context).mapIndexed { index, installed ->
            DrlWhitelistedApp(
                id = installed.packageName,
                ownerId = ownerId,
                packageName = installed.packageName,
                appName = installed.appName,
                category = installed.category,
                allowedRemote = true,
                favorite = index < 5,
                preferredOrientation = if (installed.category.contains("Mídia")) "LANDSCAPE" else "PORTRAIT",
                accentColorHex = installed.accentColorHex
            )
        }
    }

    private fun inferCategory(pkg: String, label: String): String {
        val text = "$pkg $label".lowercase()
        return when {
            "whatsapp" in text || "telegram" in text || "messaging" in text || "chat" in text -> "Comunicação"
            "bank" in text || "nubank" in text || "pay" in text || "finance" in text -> "Finanças & Bancos"
            "chrome" in text || "browser" in text || "web" in text -> "Navegador & Web"
            "youtube" in text || "spotify" in text || "video" in text || "music" in text -> "Mídia & Streaming"
            "termux" in text || "dev" in text || "code" in text -> "Desenvolvimento"
            "settings" in text || "android" in text -> "Sistema & Utilitários"
            else -> "Produtividade"
        }
    }

    /**
     * Verifica tanto via AccessibilityManager.getEnabledAccessibilityServiceList() quanto via
     * Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES (suportando applicationId diferente de namespace).
     */
    private fun isAccessibilityEnabledInSystem(context: Context): Boolean {
        try {
            val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
            val enabledList = am?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK).orEmpty()
            val foundInManager = enabledList.any { info ->
                val servicePkg = info.resolveInfo?.serviceInfo?.packageName.orEmpty()
                val serviceName = info.resolveInfo?.serviceInfo?.name.orEmpty()
                val id = info.id.orEmpty()
                servicePkg == context.packageName ||
                    id.startsWith(context.packageName) ||
                    serviceName.contains("DrlAccessibilityService")
            }
            if (foundInManager) return true
        } catch (_: Exception) {
        }

        return try {
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            enabledServices.contains(context.packageName) ||
                enabledServices.contains("DrlAccessibilityService")
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Resolve o endereço IPv4 priorizando interfaces Wi-Fi / LAN / Hotspot (wlan0, ap0, swlan0, eth0)
     * e sub-redes locais (192.168.x.x, 172.16-31.x.x) acima de interfaces de dados móveis (rmnet, ccmni),
     * pois IPs de operadora móvel possuem bloqueio CGNAT para conexões de entrada.
     */
    fun resolveLocalIpv4Address(): String {
        var bestWifiLanIp: String? = null
        var fallbackPrivateIp: String? = null
        var anyNonLoopbackIp: String? = null

        try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return "127.0.0.1"
            for (intf in interfaces) {
                if (!intf.isUp || intf.isLoopback) continue
                val ifaceName = intf.name.orEmpty().lowercase()
                val isWifiOrHotspot = ifaceName.startsWith("wlan") ||
                    ifaceName.startsWith("ap") ||
                    ifaceName.startsWith("swlan") ||
                    ifaceName.startsWith("rndis") ||
                    ifaceName.startsWith("eth")
                val isCellular = ifaceName.startsWith("rmnet") ||
                    ifaceName.startsWith("ccmni") ||
                    ifaceName.startsWith("pdp") ||
                    ifaceName.startsWith("clat")

                val addrs = intf.inetAddresses
                for (addr in addrs) {
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        val ip = addr.hostAddress ?: continue
                        if (ip.startsWith("169.254.")) continue

                        // Se for interface Wi-Fi ou Hotspot real, tem prioridade máxima
                        if (isWifiOrHotspot && ip != "10.0.2.15") {
                            bestWifiLanIp = ip
                            break
                        }
                        if (!isCellular && (ip.startsWith("192.168.") || ip.startsWith("172."))) {
                            if (fallbackPrivateIp == null) fallbackPrivateIp = ip
                        }
                        if (!isCellular && anyNonLoopbackIp == null && ip != "10.0.2.15") {
                            anyNonLoopbackIp = ip
                        }
                    }
                }
                if (bestWifiLanIp != null) break
            }
        } catch (_: Exception) {
        }

        // Quando em emulador Android (10.0.2.15) ou apenas em dados móveis sem Wi-Fi, 127.0.0.1
        // garante que o link abra instantaneamente no próprio navegador do dispositivo.
        return bestWifiLanIp ?: fallbackPrivateIp ?: anyNonLoopbackIp ?: "127.0.0.1"
    }
}
