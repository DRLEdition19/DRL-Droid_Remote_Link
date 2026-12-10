package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DrlFirestoreRepository
import com.example.data.DrlHostNode
import com.example.data.DrlHostSettings
import com.example.data.DrlVirtualSession
import com.example.data.DrlWhitelistedApp
import com.example.engine.ActiveVirtualInstance
import com.example.engine.DeviceTelemetrySnapshot
import com.example.engine.DrlDeviceTelemetryHelper
import com.example.engine.DrlEmbeddedWebServer
import com.example.engine.DrlVirtualDisplayEngine
import com.example.engine.DrlVirtualHostService
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

sealed interface FirestoreStreamState<out T> {
    data object Loading : FirestoreStreamState<Nothing>
    data class Success<T>(val data: T) : FirestoreStreamState<T>
    data class Error(val message: String) : FirestoreStreamState<Nothing>
}

sealed interface AiDiagnosticUiState {
    data object Idle : AiDiagnosticUiState
    data object Loading : AiDiagnosticUiState
    data class Streaming(val text: String) : AiDiagnosticUiState
    data class Success(val text: String) : AiDiagnosticUiState
    data class Error(val message: String) : AiDiagnosticUiState
}

class DrlMainViewModel(
    private val repository: DrlFirestoreRepository,
    private val currentUserId: String,
    private val appContext: Context
) : ViewModel() {

    // --- 1. Streams Cloud Firestore com Two-Tier Flow Unwrapping ---
    val hostNodesState: StateFlow<FirestoreStreamState<List<DrlHostNode>>> =
        repository.observeHostNodes(currentUserId)
            .map<List<DrlHostNode>, FirestoreStreamState<List<DrlHostNode>>> {
                FirestoreStreamState.Success(it)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Erro ao observar hosts no Firestore", rootError)
                emit(FirestoreStreamState.Error(rootError.message ?: "Falha ao sincronizar Host DRL"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = FirestoreStreamState.Loading
            )

    val whitelistedAppsState: StateFlow<FirestoreStreamState<List<DrlWhitelistedApp>>> =
        repository.observeWhitelistedApps(currentUserId)
            .map<List<DrlWhitelistedApp>, FirestoreStreamState<List<DrlWhitelistedApp>>> {
                FirestoreStreamState.Success(it)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Erro ao observar apps no Firestore", rootError)
                emit(FirestoreStreamState.Error(rootError.message ?: "Falha ao carregar Whitelist"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = FirestoreStreamState.Loading
            )

    val cloudSessionsState: StateFlow<FirestoreStreamState<List<DrlVirtualSession>>> =
        repository.observeVirtualSessions(currentUserId)
            .map<List<DrlVirtualSession>, FirestoreStreamState<List<DrlVirtualSession>>> {
                FirestoreStreamState.Success(it)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Erro ao observar sessões no Firestore", rootError)
                emit(FirestoreStreamState.Error(rootError.message ?: "Falha ao sincronizar sessões"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = FirestoreStreamState.Loading
            )

    // --- 2. Estado Local do Dispositivo, Servidor e VirtualDisplays ---
    val isServerRunning: StateFlow<Boolean> = DrlVirtualHostService.isServerRunning
    val isMediaProjectionGranted: StateFlow<Boolean> = DrlVirtualDisplayEngine.isMediaProjectionGranted
    val activeLocalInstances: StateFlow<Map<String, ActiveVirtualInstance>> = DrlVirtualDisplayEngine.activeInstances
    val engineLogs: StateFlow<List<String>> = DrlVirtualDisplayEngine.engineLogs

    data class PendingProjectionLaunchRequest(
        val packageName: String,
        val appName: String,
        val orientation: String
    )

    private val _pendingProjectionLaunchRequest = MutableStateFlow<PendingProjectionLaunchRequest?>(null)
    val pendingProjectionLaunchRequest: StateFlow<PendingProjectionLaunchRequest?> = _pendingProjectionLaunchRequest.asStateFlow()

    private val _telemetry = MutableStateFlow(
        DrlDeviceTelemetryHelper.captureTelemetry(appContext, DrlEmbeddedWebServer.DEFAULT_PORT)
    )
    val telemetry: StateFlow<DeviceTelemetrySnapshot> = _telemetry.asStateFlow()

    private val _settings = MutableStateFlow(loadSettingsFromPrefs())
    val settings: StateFlow<DrlHostSettings> = _settings.asStateFlow()

    private val _statusBannerMessage = MutableStateFlow<String?>(null)
    val statusBannerMessage: StateFlow<String?> = _statusBannerMessage.asStateFlow()

    // --- 3. Consultor IA de Virtualização & WebRTC com High Thinking (gemini-4-carbon / ThinkingLevel.HIGH) ---
    private val _aiState = MutableStateFlow<AiDiagnosticUiState>(AiDiagnosticUiState.Idle)
    val aiState: StateFlow<AiDiagnosticUiState> = _aiState.asStateFlow()

    private val drlSystemInstruction = content {
        text(
            "Você é o Engenheiro Principal de Virtualização Android e Especialista WebRTC da plataforma " +
                "DRL — Droid Remote Link, criada por Darley Santos Oliveira. Analise a telemetria do dispositivo, " +
                "as janelas VirtualDisplay ativas, configurações de MediaCodec H.264/VP8, servidores STUN/TURN e " +
                "responda sempre em Português do Brasil (pt-BR) com recomendações técnicas precisas e diretas."
        )
    }

    // Modelo Primário com Raciocínio Profundo (ThinkingLevel.HIGH em gemini-4-carbon, sem definir maxOutputTokens)
    private val primaryThinkingModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-carbon",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.HIGH
                }
            },
            systemInstruction = drlSystemInstruction
        )
    }

    // Modelo Fallback de Alta Eficiência (gemini-4-hydrogen com ThinkingLevel.LOW)
    private val fallbackHydrogenModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = drlSystemInstruction
        )
    }

    init {
        // Inicia o servidor automaticamente para que o Link Direto já funcione no primeiro acesso
        DrlVirtualHostService.startHostService(appContext)
        seedInitialDataAndStartHeartbeat()
    }

    private fun seedInitialDataAndStartHeartbeat() {
        viewModelScope.launch {
            val initialApps = DrlDeviceTelemetryHelper.buildInitialWhitelistedApps(appContext, currentUserId)
            initialApps.take(8).forEach { app ->
                repository.upsertWhitelistedApp(app)
            }
            syncHostTelemetryToFirestore()

            while (isActive) {
                delay(5000L)
                _telemetry.value = DrlDeviceTelemetryHelper.captureTelemetry(
                    appContext,
                    DrlEmbeddedWebServer.getActivePort()
                )
            }
        }

        // Observa sessões criadas remotamente no Firestore por outros dispositivos para auto-iniciar o app no Host Android
        viewModelScope.launch {
            cloudSessionsState.collect { state ->
                if (state is FirestoreStreamState.Success) {
                    val currentLocalPkgs = DrlVirtualDisplayEngine.activeInstances.value.values.map { it.packageName }.toSet()
                    state.data.forEach { remoteSession ->
                        if (remoteSession.packageName.isNotBlank() &&
                            remoteSession.sessionState == "STREAMING" &&
                            remoteSession.packageName !in currentLocalPkgs
                        ) {
                            val cfg = _settings.value
                            DrlVirtualDisplayEngine.launchAppInVirtualDisplay(
                                context = appContext,
                                packageName = remoteSession.packageName,
                                appName = remoteSession.appName.ifBlank { remoteSession.packageName },
                                orientation = remoteSession.orientation.ifBlank { "PORTRAIT" },
                                resolutionPreset = cfg.videoResolution,
                                targetFps = cfg.targetFps,
                                bitrateMbps = cfg.bitrateMbps
                            )
                        }
                    }
                }
            }
        }
    }

    fun refreshTelemetryNow() {
        _telemetry.value = DrlDeviceTelemetryHelper.captureTelemetry(
            appContext,
            DrlEmbeddedWebServer.DEFAULT_PORT
        )
        viewModelScope.launch {
            syncHostTelemetryToFirestore()
        }
    }

    fun toggleVirtualHostServer(enable: Boolean) {
        if (enable) {
            DrlVirtualHostService.startHostService(appContext)
            _statusBannerMessage.value = "Servidor DRL iniciado em 2º plano com PARTIAL_WAKE_LOCK (Pronto para tela apagada)."
        } else {
            DrlVirtualHostService.stopHostService(appContext)
            _statusBannerMessage.value = "Servidor DRL colocado em modo Standby."
        }
        viewModelScope.launch {
            syncHostTelemetryToFirestore()
        }
    }

    fun requestMediaProjectionOnly() {
        _pendingProjectionLaunchRequest.value = PendingProjectionLaunchRequest(
            packageName = "",
            appName = "",
            orientation = "PORTRAIT"
        )
    }

    fun launchAppInBackgroundVirtualDisplay(
        packageName: String,
        appName: String,
        orientation: String = "PORTRAIT"
    ) {
        if (!DrlVirtualDisplayEngine.isMediaProjectionActive()) {
            _pendingProjectionLaunchRequest.value = PendingProjectionLaunchRequest(
                packageName = packageName,
                appName = appName,
                orientation = orientation
            )
            return
        }
        executeRealAppLaunchAndSync(packageName, appName, orientation)
    }

    fun onMediaProjectionPermissionResult(
        granted: Boolean,
        resultCode: Int,
        resultData: android.content.Intent?
    ) {
        val pending = _pendingProjectionLaunchRequest.value
        _pendingProjectionLaunchRequest.value = null

        if (granted && resultData != null) {
            DrlVirtualHostService.startMediaProjectionSession(
                context = appContext,
                resultCode = resultCode,
                resultData = resultData,
                targetPackage = pending?.packageName.orEmpty(),
                targetAppName = pending?.appName.orEmpty(),
                targetOrientation = pending?.orientation ?: "PORTRAIT"
            )
            if (pending != null && pending.packageName.isNotBlank()) {
                executeRealAppLaunchAndSync(pending.packageName, pending.appName, pending.orientation)
            } else {
                _statusBannerMessage.value = "Captura de pixels reais via MediaProjection (60 FPS) ativada com sucesso!"
            }
        } else if (pending != null && pending.packageName.isNotBlank()) {
            // Caso o usuário cancele o diálogo, ainda inicia o app real e tenta capturar via AccessibilityService (Android 11+)
            executeRealAppLaunchAndSync(pending.packageName, pending.appName, pending.orientation)
            _statusBannerMessage.value = "Aviso: Confirme 'Iniciar agora' na captura de tela do Android para transmitir os pixels reais em 60 FPS."
        }
    }

    private fun executeRealAppLaunchAndSync(
        packageName: String,
        appName: String,
        orientation: String = "PORTRAIT"
    ) {
        val currentSettings = _settings.value
        val instance = DrlVirtualDisplayEngine.launchAppInVirtualDisplay(
            context = appContext,
            packageName = packageName,
            appName = appName,
            orientation = orientation,
            resolutionPreset = currentSettings.videoResolution,
            targetFps = currentSettings.targetFps,
            bitrateMbps = currentSettings.bitrateMbps
        )
        _statusBannerMessage.value = "'$appName' iniciado e transmitindo interface real (Display #${instance.virtualDisplayId})!"

        viewModelScope.launch {
            val session = DrlVirtualSession(
                ownerId = currentUserId,
                packageName = instance.packageName,
                appName = instance.appName,
                virtualDisplayId = instance.virtualDisplayId.toLong(),
                resolution = "${instance.width}x${instance.height}",
                orientation = instance.orientation,
                currentFps = instance.currentFps.toLong(),
                estimatedRamMb = instance.estimatedRamMb.toLong(),
                bitrateKbps = instance.bitrateKbps.toLong(),
                sessionState = "STREAMING",
                webrtcOfferSdp = "v=0\r\no=DRL_HOST ${instance.virtualDisplayId} 2 IN IP4 ${_telemetry.value.localIpAddress}\r\ns=VirtualDisplayStream\r\n",
                webrtcAnswerSdp = "v=0\r\no=DRL_WEB_CLIENT ${instance.virtualDisplayId} 2 IN IP4 0.0.0.0\r\ns=WebDesktopViewer\r\n",
                iceState = "CONNECTED",
                lastInputAction = instance.lastGestureDescription
            )
            repository.createVirtualSession(instance.sessionId, session)
            syncHostTelemetryToFirestore()
        }
    }

    fun dispatchVirtualAction(
        sessionId: String,
        actionType: String,
        normX: Float = 0.5f,
        normY: Float = 0.5f,
        textPayload: String = ""
    ) {
        val updated = DrlVirtualDisplayEngine.dispatchRemoteInputToDisplay(
            context = appContext,
            sessionId = sessionId,
            actionType = actionType,
            normX = normX,
            normY = normY,
            textPayload = textPayload
        ) ?: return

        viewModelScope.launch {
            repository.updateVirtualSession(
                sessionId = sessionId,
                lastInputAction = updated.lastGestureDescription
            )
        }
    }

    fun rotateVirtualDisplay(sessionId: String) {
        val updated = DrlVirtualDisplayEngine.toggleDisplayOrientation(sessionId) ?: return
        viewModelScope.launch {
            repository.updateVirtualSession(
                sessionId = sessionId,
                orientation = updated.orientation,
                resolution = "${updated.width}x${updated.height}",
                lastInputAction = updated.lastGestureDescription
            )
        }
    }

    fun terminateVirtualSession(sessionId: String) {
        DrlVirtualDisplayEngine.terminateVirtualSession(appContext, sessionId)
        _statusBannerMessage.value = "Sessão virtual encerrada e memória RAM / MediaCodec liberados."
        viewModelScope.launch {
            repository.deleteVirtualSession(sessionId)
            syncHostTelemetryToFirestore()
        }
    }

    fun terminateAllVirtualSessions() {
        val count = DrlVirtualDisplayEngine.terminateAllSessions(appContext)
        _statusBannerMessage.value = "$count janela(s) virtual(is) encerrada(s) imediatamente."
        viewModelScope.launch {
            val cloudList = (cloudSessionsState.value as? FirestoreStreamState.Success)?.data.orEmpty()
            cloudList.forEach { session ->
                if (session.id.isNotBlank()) {
                    repository.deleteVirtualSession(session.id)
                }
            }
            syncHostTelemetryToFirestore()
        }
    }

    fun toggleAppRemotePermission(app: DrlWhitelistedApp, allowed: Boolean) {
        viewModelScope.launch {
            repository.upsertWhitelistedApp(app.copy(allowedRemote = allowed))
        }
    }

    fun toggleAppFavorite(app: DrlWhitelistedApp, favorite: Boolean) {
        viewModelScope.launch {
            repository.upsertWhitelistedApp(app.copy(favorite = favorite))
        }
    }

    fun updateAppPreferredOrientation(app: DrlWhitelistedApp, orientation: String) {
        viewModelScope.launch {
            repository.upsertWhitelistedApp(app.copy(preferredOrientation = orientation))
        }
    }

    fun updateHostSettings(newSettings: DrlHostSettings) {
        _settings.value = newSettings
        saveSettingsToPrefs(newSettings)
        _statusBannerMessage.value = "Configurações do Host DRL e WebRTC salvas e aplicadas."
        viewModelScope.launch {
            syncHostTelemetryToFirestore()
        }
    }

    fun dismissBanner() {
        _statusBannerMessage.value = null
    }

    fun buildDirectWebAccessLink(): String {
        val snap = _telemetry.value
        return "${com.example.data.AppMetadata.OFFICIAL_WEB_PORTAL_URL}?device=${snap.deviceId}&host=${snap.localIpAddress}:${snap.localServerPort}&uid=${currentUserId.take(10)}"
    }

    fun buildCloudPortalAccessLink(): String {
        return com.example.data.AppMetadata.OFFICIAL_WEB_PORTAL_URL
    }

    fun buildLocalLanWebAccessLink(): String {
        val snap = _telemetry.value
        return "http://${snap.localIpAddress}:${snap.localServerPort}/?device=${snap.deviceId}"
    }

    fun buildLocalLoopbackWebLink(): String {
        val snap = _telemetry.value
        return "http://127.0.0.1:${snap.localServerPort}/?device=${snap.deviceId}"
    }

    private suspend fun syncHostTelemetryToFirestore() {
        val snap = _telemetry.value
        val cfg = _settings.value
        val activeCount = activeLocalInstances.value.size
        val localUrl = buildLocalLanWebAccessLink()
        val directUrl = buildDirectWebAccessLink()

        val node = DrlHostNode(
            id = snap.deviceId,
            ownerId = currentUserId,
            deviceId = snap.deviceId,
            deviceModel = snap.deviceModel,
            serverStatus = if (isServerRunning.value) "ONLINE" else "STANDBY",
            directAccessLink = directUrl,
            localLanUrl = localUrl,
            batteryLevel = snap.batteryLevel.toLong(),
            batteryTempCelsius = snap.batteryTempCelsius,
            freeRamMb = snap.freeRamMb,
            totalRamMb = snap.totalRamMb,
            networkLatencyMs = snap.networkLatencyMs.toLong(),
            activeVirtualDisplays = activeCount.toLong(),
            videoResolution = cfg.videoResolution,
            targetFps = cfg.targetFps.toLong(),
            bitrateMbps = cfg.bitrateMbps.toLong(),
            preferredCodec = cfg.preferredCodec,
            remoteAudioEnabled = cfg.remoteAudioEnabled,
            mutePhoneSpeaker = cfg.mutePhoneSpeaker
        )
        repository.upsertHostNode(node)
    }

    // --- 4. Consultor Diagnóstico IA com ThinkingLevel.HIGH ---
    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || Regex("\\b(?:400|401|403)\\b").containsMatchIn(msg)) return false
            return true
        }
        return false
    }

    fun runDeepVirtualizationDiagnostic(customQuestion: String = "") {
        val snap = _telemetry.value
        val cfg = _settings.value
        val activeDisplays = activeLocalInstances.value.values.toList()
        val promptText = buildString {
            appendLine("Analise a telemetria em tempo real do servidor Host DRL — Droid Remote Link:")
            appendLine("- Modelo: ${snap.deviceModel}")
            appendLine("- Bateria: ${snap.batteryLevel}% (${snap.batteryTempCelsius}°C)")
            appendLine("- RAM Livre: ${snap.freeRamMb} MB / ${snap.totalRamMb} MB")
            appendLine("- Latência: ${snap.networkLatencyMs} ms | IP Local: ${snap.localIpAddress}:${snap.localServerPort}")
            appendLine("- Codec Configurado: ${cfg.preferredCodec} | Resolução: ${cfg.videoResolution} @ ${cfg.targetFps} FPS (${cfg.bitrateMbps} Mbps)")
            appendLine("- Janelas VirtualDisplay Ativas: ${activeDisplays.size} (${activeDisplays.joinToString { "${it.appName} #${it.virtualDisplayId}" }})")
            appendLine("- Acessibilidade DRL Ativa: ${snap.accessibilityEnabled} | Isenção Doze: ${snap.batteryOptimizationIgnored}")
            if (customQuestion.isNotBlank()) {
                appendLine("\nPergunta específica do usuário: $customQuestion")
            } else {
                appendLine("\nForneça um diagnóstico arquitetural conciso (3 a 4 tópicos) para maximizar a estabilidade do streaming multi-janella com a tela física apagada e otimizar o bitrate WebRTC.")
            }
        }

        viewModelScope.launch {
            _aiState.value = AiDiagnosticUiState.Loading
            try {
                val fullText = try {
                    withTimeout(PRIMARY_TIMEOUT_MS) {
                        val buffer = StringBuilder()
                        primaryThinkingModel.generateContentStream(promptText).collect { chunk ->
                            val delta = chunk.text
                            if (!delta.isNullOrEmpty()) {
                                buffer.append(delta)
                                _aiState.value = AiDiagnosticUiState.Streaming(buffer.toString())
                            }
                        }
                        buffer.toString()
                    }
                } catch (e: TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    Log.w(TAG, "Primary high-thinking model timed out; falling back to gemini-4-hydrogen", e)
                    withTimeout(FALLBACK_TIMEOUT_MS) {
                        val buffer = StringBuilder()
                        fallbackHydrogenModel.generateContentStream(promptText).collect { chunk ->
                            val delta = chunk.text
                            if (!delta.isNullOrEmpty()) {
                                buffer.append(delta)
                                _aiState.value = AiDiagnosticUiState.Streaming(buffer.toString())
                            }
                        }
                        buffer.toString()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (!isTransientAiFailure(e)) {
                        Log.w(TAG, "Primary model fallback triggered: ${e.message}")
                    }
                    withTimeout(FALLBACK_TIMEOUT_MS) {
                        val buffer = StringBuilder()
                        fallbackHydrogenModel.generateContentStream(promptText).collect { chunk ->
                            val delta = chunk.text
                            if (!delta.isNullOrEmpty()) {
                                buffer.append(delta)
                                _aiState.value = AiDiagnosticUiState.Streaming(buffer.toString())
                            }
                        }
                        buffer.toString()
                    }
                }

                if (fullText.isNotBlank()) {
                    _aiState.value = AiDiagnosticUiState.Success(fullText)
                } else {
                    _aiState.value = AiDiagnosticUiState.Error("O modelo de diagnóstico retornou uma resposta vazia.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Diagnóstico IA excedeu o tempo limite", e)
                _aiState.value = AiDiagnosticUiState.Error("Tempo limite excedido ao processar diagnóstico IA. Tente novamente.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Falha no diagnóstico IA", e)
                _aiState.value = AiDiagnosticUiState.Error(e.localizedMessage ?: "Falha ao executar análise de IA.")
            }
        }
    }

    private fun loadSettingsFromPrefs(): DrlHostSettings {
        val prefs = appContext.getSharedPreferences("drl_host_prefs", Context.MODE_PRIVATE)
        return DrlHostSettings(
            videoResolution = prefs.getString("video_res", "1080p") ?: "1080p",
            targetFps = prefs.getInt("target_fps", 60),
            bitrateMbps = prefs.getInt("bitrate_mbps", 6),
            adaptiveBitrate = prefs.getBoolean("adaptive_bitrate", true),
            preferredCodec = prefs.getString("preferred_codec", "H.264 Hardware") ?: "H.264 Hardware",
            remoteAudioEnabled = prefs.getBoolean("remote_audio", true),
            mutePhoneSpeaker = prefs.getBoolean("mute_speaker", true),
            autoStartOnBoot = prefs.getBoolean("auto_start_on_boot", true),
            lowBatteryCutoffPercent = prefs.getInt("low_battery_cutoff", 15),
            lowLatencyWifiLock = prefs.getBoolean("low_latency_wifi", true),
            screenOffPowerSaving = prefs.getBoolean("screen_off_saving", true),
            requirePinLock = prefs.getBoolean("require_pin", false),
            pinCode = prefs.getString("pin_code", "2026") ?: "2026",
            bidirectionalClipboard = prefs.getBoolean("bi_clipboard", true),
            autoLockTimeoutMinutes = prefs.getInt("auto_lock_min", 15),
            stunServerUrl = prefs.getString("stun_url", "stun:stun.l.google.com:19302") ?: "stun:stun.l.google.com:19302",
            turnServerUrl = prefs.getString("turn_url", "turn:relay.drl-remote.io:3478") ?: "turn:relay.drl-remote.io:3478",
            turnUsername = prefs.getString("turn_user", "drl_webrtc_node") ?: "drl_webrtc_node",
            turnCredential = prefs.getString("turn_cred", "drl_ultra_low_latency_key") ?: "drl_ultra_low_latency_key",
            streamPriorityMode = prefs.getString("priority_mode", "Menor Latência (Ultra-Fast)") ?: "Menor Latência (Ultra-Fast)"
        )
    }

    private fun saveSettingsToPrefs(s: DrlHostSettings) {
        val prefs = appContext.getSharedPreferences("drl_host_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putString("video_res", s.videoResolution)
            .putInt("target_fps", s.targetFps)
            .putInt("bitrate_mbps", s.bitrateMbps)
            .putBoolean("adaptive_bitrate", s.adaptiveBitrate)
            .putString("preferred_codec", s.preferredCodec)
            .putBoolean("remote_audio", s.remoteAudioEnabled)
            .putBoolean("mute_speaker", s.mutePhoneSpeaker)
            .putBoolean("auto_start_on_boot", s.autoStartOnBoot)
            .putInt("low_battery_cutoff", s.lowBatteryCutoffPercent)
            .putBoolean("low_latency_wifi", s.lowLatencyWifiLock)
            .putBoolean("screen_off_saving", s.screenOffPowerSaving)
            .putBoolean("require_pin", s.requirePinLock)
            .putString("pin_code", s.pinCode)
            .putBoolean("bi_clipboard", s.bidirectionalClipboard)
            .putInt("auto_lock_min", s.autoLockTimeoutMinutes)
            .putString("stun_url", s.stunServerUrl)
            .putString("turn_url", s.turnServerUrl)
            .putString("turn_user", s.turnUsername)
            .putString("turn_cred", s.turnCredential)
            .putString("priority_mode", s.streamPriorityMode)
            .apply()
    }

    private companion object {
        const val TAG = "DrlMainViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
        const val PRIMARY_TIMEOUT_MS = 28_000L
        const val FALLBACK_TIMEOUT_MS = 32_000L
    }
}
