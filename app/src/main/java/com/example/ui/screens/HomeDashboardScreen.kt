package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DrlWhitelistedApp
import com.example.engine.ActiveVirtualInstance
import com.example.engine.DeviceTelemetrySnapshot
import com.example.ui.components.DrlDirectLinkQrCode
import com.example.ui.components.DrlGlassCard
import com.example.ui.components.DrlStatusPill
import com.example.ui.components.DrlTelemetryMetricTile
import com.example.ui.theme.DrlBorderSubtle
import com.example.ui.theme.DrlElectricCyan
import com.example.ui.theme.DrlObsidianCanvas
import com.example.ui.theme.DrlStatusDanger
import com.example.ui.theme.DrlStatusOnline
import com.example.ui.theme.DrlStatusWarning
import com.example.ui.theme.DrlTextPrimary
import com.example.ui.theme.DrlTextSecondary
import com.example.ui.theme.DrlVirtualIndigo
import com.example.viewmodel.AiDiagnosticUiState
import com.example.viewmodel.DrlMainViewModel
import com.example.viewmodel.FirestoreStreamState

@Composable
fun HomeDashboardScreen(
    viewModel: DrlMainViewModel,
    isServerRunning: Boolean,
    telemetry: DeviceTelemetrySnapshot,
    activeInstances: Map<String, ActiveVirtualInstance>,
    whitelistedAppsState: FirestoreStreamState<List<DrlWhitelistedApp>>,
    aiState: AiDiagnosticUiState,
    onOpenEmbeddedWebPreview: () -> Unit,
    onNavigateToTaskManager: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    var showQrModal by remember { mutableStateOf(false) }
    var showPermissionsModal by remember { mutableStateOf(false) }

    val directLanUrl = viewModel.buildDirectWebAccessLink()
    val cloudWebUrl = viewModel.buildCloudPortalAccessLink()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        // 1. Card de Status do Servidor Virtual em Segundo Plano
        item {
            DrlGlassCard(
                borderColor = if (isServerRunning) DrlStatusOnline.copy(alpha = 0.55f) else DrlStatusWarning.copy(alpha = 0.45f)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            DrlStatusPill(
                                label = if (isServerRunning) "ONLINE • SERVIDOR VIRTUAL ATIVO" else "STANDBY • SERVIDOR PAUSADO",
                                color = if (isServerRunning) DrlStatusOnline else DrlStatusWarning
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Motor DRL Background VirtualDisplay",
                                style = MaterialTheme.typography.titleLarge,
                                color = DrlTextPrimary
                            )
                            Text(
                                text = telemetry.deviceModel,
                                style = MaterialTheme.typography.labelLarge,
                                color = DrlElectricCyan
                            )
                        }
                        Switch(
                            checked = isServerRunning,
                            onCheckedChange = { viewModel.toggleVirtualHostServer(it) },
                            modifier = Modifier.testTag("master_server_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF04141C),
                                checkedTrackColor = DrlStatusOnline,
                                uncheckedThumbColor = DrlTextSecondary,
                                uncheckedTrackColor = DrlObsidianCanvas
                            )
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(DrlObsidianCanvas)
                            .border(1.dp, DrlBorderSubtle, RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Operação com tela apagada",
                                tint = if (isServerRunning) DrlStatusOnline else DrlStatusWarning
                            )
                            Text(
                                text = "Operando em segundo plano — Você pode apagar a tela ou usar outros apps normalmente sem qualquer interferência.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = DrlTextPrimary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showPermissionsModal = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_permissions_wizard_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = "Permissões",
                                tint = DrlElectricCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Assistente de Permissões")
                        }

                        Button(
                            onClick = onOpenEmbeddedWebPreview,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_web_desktop_preview_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DrlElectricCyan,
                                contentColor = Color(0xFF04141C)
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.DesktopWindows,
                                contentDescription = "Web Desktop",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Web Desktop Multi-Janela", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 2. Card de Link Direto de Acesso Web Universal
        item {
            DrlGlassCard(borderColor = DrlElectricCyan.copy(alpha = 0.4f)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Link Direto de Acesso no Navegador",
                            style = MaterialTheme.typography.titleMedium,
                            color = DrlElectricCyan
                        )
                        Text(
                            text = "PORTA ${telemetry.localServerPort}",
                            style = MaterialTheme.typography.labelSmall,
                            color = DrlStatusOnline
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(DrlObsidianCanvas)
                            .border(1.dp, DrlElectricCyan.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = directLanUrl,
                                style = MaterialTheme.typography.labelLarge,
                                color = DrlElectricCyan
                            )
                            Text(
                                text = "Túnel Cloud WebRTC: $cloudWebUrl",
                                style = MaterialTheme.typography.labelSmall,
                                color = DrlTextSecondary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(directLanUrl))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("copy_direct_link_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copiar", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copiar")
                        }

                        OutlinedButton(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Acesse o Ambiente Virtual Multi-Janela do meu Android via DRL — Droid Remote Link: $directLanUrl"
                                    )
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Compartilhar Link Direto DRL"))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_direct_link_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Compartilhar", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Enviar")
                        }

                        Button(
                            onClick = { showQrModal = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("show_qr_code_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DrlVirtualIndigo,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Default.QrCode2, contentDescription = "QR Code", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("QR Code")
                        }
                    }
                }
            }
        }

        // 3. Painel de Telemetria do Dispositivo em Tempo Real
        item {
            DrlGlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Telemetria de Hardware & VirtualDisplays",
                            style = MaterialTheme.typography.titleMedium,
                            color = DrlTextPrimary
                        )
                        IconButton(
                            onClick = { viewModel.refreshTelemetryNow() },
                            modifier = Modifier.testTag("refresh_telemetry_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Atualizar Telemetria",
                                tint = DrlElectricCyan
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DrlTelemetryMetricTile(
                            title = "BATERIA & TEMP",
                            value = "${telemetry.batteryLevel}%",
                            subtitle = "${telemetry.batteryTempCelsius}°C • ${if (telemetry.isCharging) "Carregando" else "Bateria"}",
                            accentColor = if (telemetry.batteryLevel > 20) DrlStatusOnline else DrlStatusWarning,
                            modifier = Modifier.weight(1f)
                        )
                        DrlTelemetryMetricTile(
                            title = "MEMÓRIA RAM LIVRE",
                            value = "${telemetry.freeRamMb} MB",
                            subtitle = "Total: ${telemetry.totalRamMb} MB",
                            accentColor = DrlElectricCyan,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DrlTelemetryMetricTile(
                            title = "LATÊNCIA WEBRTC",
                            value = "${telemetry.networkLatencyMs} ms",
                            subtitle = "H.264 / DTLS-SRTP",
                            accentColor = DrlStatusOnline,
                            modifier = Modifier.weight(1f)
                        )
                        DrlTelemetryMetricTile(
                            title = "DISPLAYS VIRTUAIS",
                            value = "${activeInstances.size} Ativo(s)",
                            subtitle = "Display#0 Intocado",
                            accentColor = DrlVirtualIndigo,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 4. Auto-Launch Rápido em Segundo Plano (Demonstração / Execução Direta em VirtualDisplay)
        item {
            DrlGlassCard(borderColor = DrlVirtualIndigo.copy(alpha = 0.45f)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Iniciar App em VirtualDisplay (2º Plano)",
                                style = MaterialTheme.typography.titleMedium,
                                color = DrlTextPrimary
                            )
                            Text(
                                text = "Instancia uma nova superfície virtual isolada e inicia o app mesmo se estiver fechado.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = DrlTextSecondary
                            )
                        }
                    }

                    val quickApps = when (whitelistedAppsState) {
                        is FirestoreStreamState.Success -> whitelistedAppsState.data.filter { it.allowedRemote }
                        else -> emptyList()
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(quickApps, key = { it.packageName }) { app ->
                            Button(
                                onClick = {
                                    viewModel.launchAppInBackgroundVirtualDisplay(
                                        packageName = app.packageName,
                                        appName = app.appName,
                                        orientation = app.preferredOrientation
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DrlObsidianCanvas,
                                    contentColor = DrlElectricCyan
                                ),
                                modifier = Modifier
                                    .border(1.dp, DrlElectricCyan.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                    .testTag("quick_launch_${app.packageName}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Iniciar ${app.appName}",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = app.appName)
                            }
                        }
                    }

                    if (activeInstances.isNotEmpty()) {
                        TextButton(
                            onClick = onNavigateToTaskManager,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text(
                                text = "Gerenciar ${activeInstances.size} janela(s) virtual(is) em execução →",
                                color = DrlElectricCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 5. Consultor Diagnóstico IA de Alta Complexidade (ThinkingLevel.HIGH)
        item {
            DrlGlassCard(borderColor = DrlElectricCyan.copy(alpha = 0.35f)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Psychology,
                                contentDescription = "Consultor IA",
                                tint = DrlElectricCyan
                            )
                            Column {
                                Text(
                                    text = "Diagnóstico Arquitetural IA (High Thinking)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = DrlTextPrimary
                                )
                                Text(
                                    text = "Otimização de bitrate WebRTC, MediaCodec H.264 e consumo com tela apagada",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DrlTextSecondary
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { viewModel.runDeepVirtualizationDiagnostic() },
                        enabled = aiState !is AiDiagnosticUiState.Loading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("run_ai_diagnostic_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DrlVirtualIndigo,
                            contentColor = Color.White
                        )
                    ) {
                        if (aiState is AiDiagnosticUiState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Analisando telemetria em modo Raciocínio Profundo...")
                        } else {
                            Icon(Icons.Default.Speed, contentDescription = "Executar Diagnóstico", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Analisar Telemetria & Otimizar Stream WebRTC")
                        }
                    }

                    when (aiState) {
                        is AiDiagnosticUiState.Streaming -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(DrlObsidianCanvas)
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = aiState.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DrlTextPrimary
                                )
                            }
                        }
                        is AiDiagnosticUiState.Success -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(DrlObsidianCanvas)
                                    .border(1.dp, DrlElectricCyan.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = aiState.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DrlTextPrimary
                                )
                            }
                        }
                        is AiDiagnosticUiState.Error -> {
                            Text(
                                text = aiState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = DrlStatusDanger
                            )
                        }
                        AiDiagnosticUiState.Idle,
                        AiDiagnosticUiState.Loading -> {}
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    // Modal QR Code do Link Direto
    if (showQrModal) {
        AlertDialog(
            onDismissRequest = { showQrModal = false },
            containerColor = DrlObsidianCanvas,
            titleContentColor = DrlElectricCyan,
            title = {
                Text("QR Code de Acesso Direto DRL", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DrlDirectLinkQrCode(url = directLanUrl)
                    Text(
                        text = directLanUrl,
                        style = MaterialTheme.typography.labelLarge,
                        color = DrlElectricCyan
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showQrModal = false }) {
                    Text("Fechar", color = DrlElectricCyan)
                }
            }
        )
    }

    // Modal Assistente de Permissões Críticas (PermissionsSetupModal)
    if (showPermissionsModal) {
        PermissionsSetupModal(
            telemetry = telemetry,
            onDismiss = {
                viewModel.refreshTelemetryNow()
                showPermissionsModal = false
            }
        )
    }
}

@Composable
fun PermissionsSetupModal(
    telemetry: DeviceTelemetrySnapshot,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DrlObsidianCanvas,
        titleContentColor = DrlElectricCyan,
        title = {
            Text("Assistente de Permissões & Blindagem DRL", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Configure os 3 pilares abaixo para manter a Acessibilidade ativa sem desativar sozinha e desbloquear as Configurações Restritas do Android 13/14/15/16:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DrlTextSecondary
                )

                PermissionChecklistRow(
                    title = "1. Isenção de Bateria (Evita Desativar Sozinho)",
                    subtitle = "PASSO 1 OBRIGATÓRIO: Se o Android otimizar a bateria do DRL, ele mata e desativa a Acessibilidade sozinho em 2º plano. Mude para 'Sem Restrições'.",
                    isGranted = telemetry.batteryOptimizationIgnored,
                    buttonLabel = if (telemetry.batteryOptimizationIgnored) "Sem Restrição" else "Tirar Restrição",
                    onOpenSettings = {
                        try {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                val intent = Intent(
                                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                    Uri.parse("package:${context.packageName}")
                                )
                                context.startActivity(intent)
                            }
                        } catch (_: Exception) {
                            try {
                                context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                            } catch (_: Exception) {
                            }
                        }
                    }
                )

                PermissionChecklistRow(
                    title = "2. Desbloquear 'Configurações Restritas' (App Info)",
                    subtitle = "No Android 13+, se o botão de Acessibilidade estiver cinza/bloqueado, toque em 'Abrir App Info', vá no menu ⋮ (canto superior direito) e toque em 'Permitir configurações restritas'.",
                    isGranted = telemetry.accessibilityEnabled,
                    buttonLabel = "Abrir App Info",
                    onOpenSettings = {
                        try {
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${context.packageName}")
                            )
                            context.startActivity(intent)
                        } catch (_: Exception) {
                        }
                    }
                )

                PermissionChecklistRow(
                    title = "3. Serviço de Acessibilidade DRL (Injeção Virtual)",
                    subtitle = if (telemetry.accessibilityEnabled) {
                        "ATIVO E BLINDADO: Injetando toques via setDisplayId(virtualDisplayId) com ForegroundService ativo."
                    } else {
                        "Após liberar as Configurações Restritas e a Bateria acima, toque em 'Ativar' para habilitar o DRL Motor de Injeção Virtual."
                    },
                    isGranted = telemetry.accessibilityEnabled,
                    buttonLabel = if (telemetry.accessibilityEnabled) "Ativo" else "Ativar",
                    onOpenSettings = {
                        try {
                            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                        } catch (_: Exception) {
                        }
                    }
                )

                PermissionChecklistRow(
                    title = "4. Motor VirtualDisplay Nativo (Sem Sobreposição)",
                    subtitle = "PRONTO: O DRL usa DisplayManager.createVirtualDisplay() isolado, portanto NÃO precisa da permissão 'Sobrepor a outros apps'!",
                    isGranted = true,
                    buttonLabel = "Ativo Nativamente",
                    onOpenSettings = { }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DrlElectricCyan,
                    contentColor = Color(0xFF04141C)
                )
            ) {
                Text("Atualizar Status & Fechar", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun PermissionChecklistRow(
    title: String,
    subtitle: String,
    isGranted: Boolean,
    buttonLabel: String = if (isGranted) "Revisar" else "Ativar",
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF111827))
            .border(
                1.dp,
                if (isGranted) DrlStatusOnline.copy(alpha = 0.45f) else DrlStatusWarning.copy(alpha = 0.45f),
                RoundedCornerShape(12.dp)
            )
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (isGranted) Icons.Default.CheckCircle else Icons.Default.Warning,
                    contentDescription = null,
                    tint = if (isGranted) DrlStatusOnline else DrlStatusWarning,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = DrlTextPrimary
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = DrlTextSecondary
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        OutlinedButton(
            onClick = onOpenSettings,
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(buttonLabel, style = MaterialTheme.typography.labelLarge)
        }
    }
}
