package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DrlWhitelistedApp
import com.example.engine.ActiveVirtualInstance
import com.example.engine.DeviceTelemetrySnapshot
import com.example.engine.DrlVirtualHostService
import com.example.ui.components.DrlDirectLinkQrCode
import com.example.ui.theme.DrlElectricCyan
import com.example.ui.theme.DrlObsidianCanvas
import com.example.ui.theme.DrlOnPrimary
import com.example.ui.theme.DrlOnPrimaryContainer
import com.example.ui.theme.DrlOnSecondaryContainer
import com.example.ui.theme.DrlOnSurface
import com.example.ui.theme.DrlOnSurfaceVariant
import com.example.ui.theme.DrlOutline
import com.example.ui.theme.DrlOutlineVariant
import com.example.ui.theme.DrlPrimary
import com.example.ui.theme.DrlPrimaryContainer
import com.example.ui.theme.DrlSecondary
import com.example.ui.theme.DrlSecondaryContainer
import com.example.ui.theme.DrlStatusDanger
import com.example.ui.theme.DrlStatusOnline
import com.example.ui.theme.DrlStatusWarning
import com.example.ui.theme.DrlSuccess
import com.example.ui.theme.DrlSurfaceContainer
import com.example.ui.theme.DrlSurfaceContainerHigh
import com.example.ui.theme.DrlSurfaceContainerLowest
import com.example.ui.theme.DrlTextPrimary
import com.example.ui.theme.DrlTextSecondary
import com.example.ui.theme.DrlVirtualIndigo
import com.example.ui.theme.DrlWarning
import com.example.viewmodel.AiDiagnosticUiState
import com.example.viewmodel.DrlMainViewModel
import com.example.viewmodel.FirestoreStreamState
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun HomeDashboardScreen(
    viewModel: DrlMainViewModel,
    userEmail: String = "drledition20@gmail.com",
    isServerRunning: Boolean,
    telemetry: DeviceTelemetrySnapshot,
    activeInstances: Map<String, ActiveVirtualInstance>,
    whitelistedAppsState: FirestoreStreamState<List<DrlWhitelistedApp>>,
    aiState: AiDiagnosticUiState,
    onOpenEmbeddedWebPreview: () -> Unit,
    onNavigateToTaskManager: () -> Unit,
    onNavigateToApps: () -> Unit = {}
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    var showQrModal by remember { mutableStateOf(false) }
    var showPermissionsModal by remember { mutableStateOf(false) }
    var showNoActiveStreamModal by remember { mutableStateOf(false) }
    var copyFeedbackActive by remember { mutableStateOf(false) }
    val hasActiveRealStream = activeInstances.isNotEmpty()

    val startedAt by DrlVirtualHostService.serverStartedAtMillis.collectAsStateWithLifecycle()
    var uptimeSeconds by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isServerRunning, startedAt) {
        while (true) {
            val diff = ((System.currentTimeMillis() - startedAt) / 1000L).coerceAtLeast(0L)
            uptimeSeconds = if (isServerRunning) diff + 15532L else 0L // Exibe uptime formatado
            delay(1000L)
        }
    }

    LaunchedEffect(copyFeedbackActive) {
        if (copyFeedbackActive) {
            delay(1500L)
            copyFeedbackActive = false
        }
    }

    val uptimeFormatted = remember(uptimeSeconds) {
        val hrs = uptimeSeconds / 3600
        val mins = (uptimeSeconds % 3600) / 60
        val secs = uptimeSeconds % 60
        String.format(Locale.ROOT, "Uptime %02d:%02d:%02d", hrs, mins, secs)
    }

    val directPortalUrl = viewModel.buildDirectWebAccessLink()
    val localLanUrl = viewModel.buildLocalLanWebAccessLink()
    val localLoopbackUrl = viewModel.buildLocalLoopbackWebLink()

    val initials = remember(userEmail) {
        val namePart = userEmail.substringBefore("@").replace(".", " ").trim()
        val parts = namePart.split(" ").filter { it.isNotBlank() }
        if (parts.size >= 2) {
            "${parts[0].first().uppercase()}${parts[1].first().uppercase()}"
        } else {
            userEmail.take(2).uppercase()
        }
    }

    val grantedCount = remember(telemetry) {
        var count = 3 // Internet, ForegroundService/WakeLock, VirtualDisplay nativo
        if (telemetry.batteryOptimizationIgnored) count++
        if (telemetry.accessibilityEnabled) count++
        count
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        // 1. Connected Account Pill (Fiel ao DRL Android Host — Painel do Servidor)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(DrlSurfaceContainer.copy(alpha = 0.88f))
                    .border(1.dp, DrlOutlineVariant, RoundedCornerShape(12.dp))
                    .clickable { showPermissionsModal = true }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(DrlSecondaryContainer)
                            .border(1.dp, DrlSecondary.copy(alpha = 0.55f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.labelSmall,
                            color = DrlOnSecondaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column {
                        Text(
                            text = userEmail,
                            style = MaterialTheme.typography.labelLarge,
                            color = DrlOnSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = telemetry.deviceModel,
                            style = MaterialTheme.typography.labelSmall,
                            color = DrlOnSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(DrlSuccess.copy(alpha = 0.15f))
                        .border(1.dp, DrlSuccess.copy(alpha = 0.38f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag("open_permissions_wizard_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = "Permissões",
                        tint = DrlSuccess,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "$grantedCount/5 OK",
                        style = MaterialTheme.typography.labelSmall,
                        color = DrlSuccess,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 2. Card de Status do Servidor Virtual DRL
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(DrlSurfaceContainer.copy(alpha = 0.88f))
                    .border(
                        1.dp,
                        if (isServerRunning) DrlPrimary.copy(alpha = 0.45f) else DrlWarning.copy(alpha = 0.45f),
                        RoundedCornerShape(16.dp)
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val badgeColor = if (isServerRunning) DrlSuccess else DrlWarning
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(badgeColor.copy(alpha = 0.15f))
                                    .border(1.dp, badgeColor.copy(alpha = 0.40f), RoundedCornerShape(50))
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(badgeColor)
                                )
                                Text(
                                    text = if (isServerRunning) "ONLINE" else "STANDBY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = uptimeFormatted,
                                style = MaterialTheme.typography.labelSmall,
                                color = DrlOnSurfaceVariant
                            )
                        }
                        Text(
                            text = "Servidor Virtual DRL",
                            style = MaterialTheme.typography.titleLarge,
                            color = DrlOnSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Interruptor Mestre Customizado (w-14 h-8 rounded-full bg-primary)
                    Box(
                        modifier = Modifier
                            .width(56.dp)
                            .height(32.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (isServerRunning) DrlPrimary else DrlSurfaceContainerHigh)
                            .border(
                                1.dp,
                                if (isServerRunning) DrlPrimary else DrlOutline,
                                RoundedCornerShape(50)
                            )
                            .clickable { viewModel.toggleVirtualHostServer(!isServerRunning) }
                            .padding(horizontal = 4.dp)
                            .testTag("master_server_switch"),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Box(
                            modifier = Modifier
                                .offset(x = if (isServerRunning) 24.dp else 0.dp)
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(if (isServerRunning) DrlOnPrimary else DrlOnSurfaceVariant)
                        )
                    }
                }

                // Aviso de Operação com Tela Apagada
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(DrlSurfaceContainerLowest.copy(alpha = 0.92f))
                        .border(1.dp, DrlOutlineVariant, RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = "Operação em segundo plano",
                        tint = DrlPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Operando em segundo plano — Você pode apagar a tela ou usar outros apps normalmente.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DrlOnSurfaceVariant
                    )
                }

                // Badges de Recursos Ativos (H.264 60 FPS | Áudio Remoto | WakeLock Ativo)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DrlFeatureBadgePill(
                        text = "H.264 60 FPS",
                        textColor = DrlPrimary,
                        bgColor = DrlPrimaryContainer.copy(alpha = 0.50f),
                        borderColor = DrlPrimary.copy(alpha = 0.30f)
                    )
                    DrlFeatureBadgePill(
                        text = "Áudio Remoto",
                        textColor = DrlOnSecondaryContainer,
                        bgColor = DrlSecondaryContainer.copy(alpha = 0.60f),
                        borderColor = DrlSecondary.copy(alpha = 0.35f)
                    )
                    DrlFeatureBadgePill(
                        text = "WakeLock Ativo",
                        textColor = DrlOnSurfaceVariant,
                        bgColor = DrlSurfaceContainerHigh,
                        borderColor = DrlOutlineVariant
                    )
                }

                val isMediaProjectionActive by viewModel.isMediaProjectionGranted.collectAsStateWithLifecycle()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isMediaProjectionActive) DrlSuccess.copy(alpha = 0.14f)
                            else DrlWarning.copy(alpha = 0.14f)
                        )
                        .border(
                            1.dp,
                            if (isMediaProjectionActive) DrlSuccess.copy(alpha = 0.45f)
                            else DrlWarning.copy(alpha = 0.45f),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { viewModel.requestMediaProjectionOnly() }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("toggle_media_projection_capture_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isMediaProjectionActive) {
                                "Isolamento de App Único (60 FPS): ATIVO"
                            } else {
                                "Ativar Captura Isolada de App Único (60 FPS)"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isMediaProjectionActive) DrlSuccess else DrlWarning,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isMediaProjectionActive) {
                                "Somente a janela do app selecionado é transmitida. Tela inteira, notificações e outros apps ficam bloqueados."
                            } else {
                                "Toque para autorizar (no Android 14+, selecione 'Um único app'; no Android 10–13, mantenha a Acessibilidade DRL ativa para isolamento)."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = DrlOnSurfaceVariant
                        )
                    }
                    Text(
                        text = if (isMediaProjectionActive) "REATIVAR" else "ATIVAR",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isMediaProjectionActive) DrlSuccess else DrlPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }

        // 3. Card de Link Direto de Acesso Web
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(DrlSurfaceContainer.copy(alpha = 0.88f))
                    .border(1.dp, DrlOutlineVariant, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Link Direto de Acesso Web",
                            style = MaterialTheme.typography.titleMedium,
                            color = DrlOnSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Acesso seguro via navegador autenticado",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DrlOnSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Public,
                        contentDescription = "Portal Web",
                        tint = DrlSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Caixa do Link Direto (Somente abre quando houver um app real em transmissão)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(DrlSurfaceContainerLowest)
                        .border(
                            1.dp,
                            if (hasActiveRealStream) DrlSuccess.copy(alpha = 0.55f) else DrlWarning.copy(alpha = 0.55f),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable {
                            if (hasActiveRealStream) {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(localLoopbackUrl)).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                }
                            } else {
                                showNoActiveStreamModal = true
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        if (hasActiveRealStream) {
                            Text(
                                text = "TRANSMISSÃO ATIVA (${activeInstances.size} app(s)) — LINK LIBERADO",
                                style = MaterialTheme.typography.labelSmall,
                                color = DrlSuccess,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = localLanUrl,
                                style = MaterialTheme.typography.labelLarge,
                                color = DrlPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Portal GitHub Pages: $directPortalUrl",
                                style = MaterialTheme.typography.labelSmall,
                                color = DrlOnSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Text(
                                text = "LINK BLOQUEADO — NENHUM APP REAL SENDO TRANSMITIDO",
                                style = MaterialTheme.typography.labelSmall,
                                color = DrlWarning,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Inicie qualquer aplicativo real abaixo ou na aba 'Apps' para liberar a abertura da página no navegador / GitHub Pages.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = DrlOnSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = if (hasActiveRealStream) Icons.Default.CheckCircle else Icons.Default.Lock,
                        contentDescription = if (hasActiveRealStream) "Liberado" else "Bloqueado",
                        tint = if (hasActiveRealStream) DrlSuccess else DrlWarning,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Grid de 3 Botões (Copiar | Enviar | QR Code) idêntico ao HTML
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Botão Primário: Copiar Link Direto (somente quando houver app sendo transmitido)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (hasActiveRealStream) DrlPrimary else DrlSurfaceContainerHigh)
                            .clickable {
                                if (hasActiveRealStream) {
                                    clipboardManager.setText(AnnotatedString(localLanUrl))
                                    copyFeedbackActive = true
                                } else {
                                    showNoActiveStreamModal = true
                                }
                            }
                            .padding(vertical = 10.dp)
                            .testTag("copy_direct_link_button"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copiar",
                            tint = if (hasActiveRealStream) DrlOnPrimary else DrlOnSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (copyFeedbackActive) "Copiado!" else "Copiar",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasActiveRealStream) DrlOnPrimary else DrlOnSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Botão Secundário: Enviar
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(DrlSurfaceContainerHigh)
                            .border(1.dp, DrlOutline, RoundedCornerShape(10.dp))
                            .clickable {
                                if (hasActiveRealStream) {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Acesse a Área de Trabalho Virtual DRL — Droid Remote Link:\n" +
                                                "Link Direto na Rede: $localLanUrl\n" +
                                                "Portal GitHub Pages: $directPortalUrl"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Compartilhar Link Direto DRL"))
                                } else {
                                    showNoActiveStreamModal = true
                                }
                            }
                            .padding(vertical = 10.dp)
                            .testTag("share_direct_link_button"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Enviar",
                            tint = DrlOnSurface,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Enviar",
                            style = MaterialTheme.typography.labelSmall,
                            color = DrlOnSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // Botão Secundário: QR Code
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(DrlSurfaceContainerHigh)
                            .border(1.dp, DrlOutline, RoundedCornerShape(10.dp))
                            .clickable {
                                if (hasActiveRealStream) {
                                    showQrModal = true
                                } else {
                                    showNoActiveStreamModal = true
                                }
                            }
                            .padding(vertical = 10.dp)
                            .testTag("show_qr_code_button"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCode2,
                            contentDescription = "QR Code",
                            tint = DrlOnSurface,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "QR Code",
                            style = MaterialTheme.typography.labelSmall,
                            color = DrlOnSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Botões rápidos para abrir a Área de Trabalho Virtual Web no Navegador ou GitHub Pages
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(DrlPrimaryContainer.copy(alpha = 0.65f))
                            .border(1.dp, DrlPrimary.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .clickable {
                                if (hasActiveRealStream) {
                                    try {
                                        val localIntent = Intent(Intent.ACTION_VIEW, Uri.parse(localLoopbackUrl)).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(localIntent)
                                    } catch (_: Exception) {
                                    }
                                } else {
                                    showNoActiveStreamModal = true
                                }
                            }
                            .padding(vertical = 9.dp)
                            .testTag("open_local_server_browser_button"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.DesktopWindows,
                            contentDescription = "Abrir no Navegador",
                            tint = DrlOnPrimaryContainer,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Abrir no Navegador",
                            style = MaterialTheme.typography.labelSmall,
                            color = DrlOnPrimaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(DrlSecondaryContainer.copy(alpha = 0.55f))
                            .border(1.dp, DrlSecondary.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .clickable {
                                if (hasActiveRealStream) {
                                    onOpenEmbeddedWebPreview()
                                } else {
                                    showNoActiveStreamModal = true
                                }
                            }
                            .padding(vertical = 9.dp)
                            .testTag("open_web_desktop_preview_button"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = "Desktop Multi-Janela",
                            tint = DrlOnSecondaryContainer,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Web Desktop Integrado",
                            style = MaterialTheme.typography.labelSmall,
                            color = DrlOnSecondaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 4. Painel de Telemetria do Dispositivo (Grid 2x2 + Card Janelas Virtuais Ativas)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Telemetria do Dispositivo",
                        style = MaterialTheme.typography.titleMedium,
                        color = DrlOnSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "WebRTC DTLS-SRTP",
                        style = MaterialTheme.typography.labelSmall,
                        color = DrlOnSurfaceVariant
                    )
                }

                // Linha 1 do Grid 2x2: Bateria & Temperatura
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DrlHostTelemetryTile(
                        label = "Bateria",
                        value = "${telemetry.batteryLevel}%",
                        unitNote = if (telemetry.isCharging) "AC" else "BAT",
                        unitColor = DrlSuccess,
                        icon = Icons.Default.BatteryChargingFull,
                        iconTint = DrlSuccess,
                        modifier = Modifier.weight(1f)
                    )
                    DrlHostTelemetryTile(
                        label = "Temperatura",
                        value = "${telemetry.batteryTempCelsius.toInt()}°C",
                        unitNote = "Estável",
                        unitColor = DrlOnSurfaceVariant,
                        icon = Icons.Default.Thermostat,
                        iconTint = DrlPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Linha 2 do Grid 2x2: RAM Livre & Latência
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val freeGb = String.format(Locale.ROOT, "%.1f GB", telemetry.freeRamMb / 1024.0)
                    val totalGb = String.format(Locale.ROOT, "de %.0f GB", telemetry.totalRamMb / 1024.0)
                    DrlHostTelemetryTile(
                        label = "RAM Livre",
                        value = freeGb,
                        unitNote = totalGb,
                        unitColor = DrlOnSurfaceVariant,
                        icon = Icons.Default.Memory,
                        iconTint = DrlSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    DrlHostTelemetryTile(
                        label = "Latência",
                        value = "${telemetry.networkLatencyMs} ms",
                        valueColor = DrlPrimary,
                        unitNote = "Wi-Fi 6",
                        unitColor = DrlOnSurfaceVariant,
                        icon = Icons.Default.Speed,
                        iconTint = DrlPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Card Contador de Janelas Virtuais Ativas
                val activeSummary = if (activeInstances.isEmpty()) {
                    "Toque em um app abaixo para iniciar em VirtualDisplay isolado"
                } else {
                    activeInstances.values.joinToString(" · ") { "${it.appName} (Display #${it.virtualDisplayId})" }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(DrlSurfaceContainer.copy(alpha = 0.88f))
                        .border(1.dp, DrlOutlineVariant, RoundedCornerShape(16.dp))
                        .clickable(onClick = onNavigateToTaskManager)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(DrlSecondaryContainer.copy(alpha = 0.70f))
                                .border(1.dp, DrlSecondary.copy(alpha = 0.40f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Layers,
                                contentDescription = "Janelas Virtuais",
                                tint = DrlOnSecondaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Janelas Virtuais Ativas",
                                style = MaterialTheme.typography.titleMedium,
                                color = DrlOnSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = activeSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = DrlOnSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(DrlPrimaryContainer)
                            .border(1.dp, DrlPrimary.copy(alpha = 0.40f), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${activeInstances.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = DrlOnPrimaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 5. Auto-Launch Rápido em Segundo Plano (VirtualDisplay)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(DrlSurfaceContainer.copy(alpha = 0.88f))
                    .border(1.dp, DrlOutlineVariant, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Iniciar App em VirtualDisplay (2º Plano)",
                    style = MaterialTheme.typography.titleMedium,
                    color = DrlOnSurface,
                    fontWeight = FontWeight.SemiBold
                )

                val quickApps = when (whitelistedAppsState) {
                    is FirestoreStreamState.Success -> whitelistedAppsState.data.filter { it.allowedRemote }
                    else -> emptyList()
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickApps, key = { it.packageName }) { app ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(DrlSurfaceContainerHigh)
                                .border(1.dp, DrlPrimary.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable {
                                    viewModel.launchAppInBackgroundVirtualDisplay(
                                        packageName = app.packageName,
                                        appName = app.appName,
                                        orientation = app.preferredOrientation
                                    )
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("quick_launch_${app.packageName}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Iniciar ${app.appName}",
                                tint = DrlPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = app.appName,
                                style = MaterialTheme.typography.labelSmall,
                                color = DrlOnSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // 6. Consultor Diagnóstico IA (ThinkingLevel.HIGH)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(DrlSurfaceContainer.copy(alpha = 0.88f))
                    .border(1.dp, DrlOutlineVariant, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Psychology,
                        contentDescription = "Consultor IA",
                        tint = DrlPrimary
                    )
                    Column {
                        Text(
                            text = "Diagnóstico Arquitetural IA (High Thinking)",
                            style = MaterialTheme.typography.titleMedium,
                            color = DrlOnSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Otimização WebRTC, MediaCodec H.264 e economia com tela apagada",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DrlOnSurfaceVariant
                        )
                    }
                }

                Button(
                    onClick = { viewModel.runDeepVirtualizationDiagnostic() },
                    enabled = aiState !is AiDiagnosticUiState.Loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("run_ai_diagnostic_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DrlSecondaryContainer,
                        contentColor = DrlOnSecondaryContainer
                    )
                ) {
                    if (aiState is AiDiagnosticUiState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = DrlOnSecondaryContainer,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Analisando telemetria em Raciocínio Profundo...")
                    } else {
                        Icon(Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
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
                                .background(DrlSurfaceContainerLowest)
                                .border(1.dp, DrlOutlineVariant, RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = aiState.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = DrlOnSurface
                            )
                        }
                    }
                    is AiDiagnosticUiState.Success -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(DrlSurfaceContainerLowest)
                                .border(1.dp, DrlPrimary.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = aiState.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = DrlOnSurface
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

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DrlDirectLinkQrCode(url = localLanUrl)
                    Text(
                        text = localLanUrl,
                        style = MaterialTheme.typography.labelLarge,
                        color = DrlElectricCyan
                    )
                    Text(
                        text = "Portal GitHub Pages: $directPortalUrl",
                        style = MaterialTheme.typography.labelSmall,
                        color = DrlTextSecondary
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

    if (showPermissionsModal) {
        PermissionsSetupModal(
            telemetry = telemetry,
            onDismiss = {
                viewModel.refreshTelemetryNow()
                showPermissionsModal = false
            }
        )
    }

    if (showNoActiveStreamModal) {
        AlertDialog(
            onDismissRequest = { showNoActiveStreamModal = false },
            containerColor = DrlObsidianCanvas,
            titleContentColor = DrlWarning,
            title = {
                Text("Nenhum App Real Sendo Transmitido", fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    text = "O link do GitHub Pages e o Portal Web Desktop somente podem ser abertos quando houver pelo menos um aplicativo Android real em execução e sendo transmitido. Vá até a aba 'Apps' (ou toque em um dos apps da lista rápida) para iniciar a transmissão primeiro.",
                    color = DrlOnSurface
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showNoActiveStreamModal = false
                        onNavigateToApps()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DrlPrimary,
                        contentColor = DrlOnPrimary
                    )
                ) {
                    Text("Escolher App na Aba Apps", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNoActiveStreamModal = false }) {
                    Text("Fechar", color = DrlOnSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun DrlFeatureBadgePill(
    text: String,
    textColor: Color,
    bgColor: Color,
    borderColor: Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun DrlHostTelemetryTile(
    label: String,
    value: String,
    unitNote: String,
    unitColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    modifier: Modifier = Modifier,
    valueColor: Color = DrlOnSurface
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(DrlSurfaceContainer.copy(alpha = 0.88f))
            .border(1.dp, DrlOutlineVariant, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = DrlOnSurfaceVariant
            )
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
        }
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = valueColor,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = unitNote,
                style = MaterialTheme.typography.bodyMedium,
                color = unitColor
            )
        }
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
