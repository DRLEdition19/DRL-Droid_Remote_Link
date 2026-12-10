package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.DrlWhitelistedApp
import com.example.engine.ActiveVirtualInstance
import com.example.engine.DeviceTelemetrySnapshot
import com.example.engine.DrlVirtualDisplayEngine
import com.example.ui.components.DrlStatusPill
import com.example.ui.components.DrlVectorLogoBadge
import com.example.ui.theme.DrlBorderSubtle
import com.example.ui.theme.DrlElectricCyan
import com.example.ui.theme.DrlObsidianCanvas
import com.example.ui.theme.DrlStatusDanger
import com.example.ui.theme.DrlStatusOnline
import com.example.ui.theme.DrlSurfaceCard
import com.example.ui.theme.DrlTextPrimary
import com.example.ui.theme.DrlTextSecondary
import com.example.ui.theme.DrlVirtualIndigo
import com.example.viewmodel.DrlMainViewModel
import com.example.viewmodel.FirestoreStreamState
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun WebDesktopPreviewScreen(
    viewModel: DrlMainViewModel,
    activeInstances: Map<String, ActiveVirtualInstance>,
    whitelistedAppsState: FirestoreStreamState<List<DrlWhitelistedApp>>,
    telemetry: DeviceTelemetrySnapshot,
    onClosePreview: () -> Unit
) {
    BackHandler { onClosePreview() }

    val windowOffsets = remember { mutableStateMapOf<String, Offset>() }
    var frameRefreshTick by remember { mutableIntStateOf(0) }
    var textTargetSessionId by remember { mutableStateOf<String?>(null) }
    var clipboardTextInput by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        while (true) {
            delay(500L)
            frameRefreshTick++
        }
    }

    val instances = activeInstances.values.toList()
    val availableApps = when (whitelistedAppsState) {
        is FirestoreStreamState.Success -> whitelistedAppsState.data.filter { it.allowedRemote }
        else -> emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DrlObsidianCanvas)
    ) {
        // 1. Barra Superior do Web Desktop OS (Simulador & Cliente MDI Integrado)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DrlSurfaceCard)
                .border(1.dp, DrlBorderSubtle)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = onClosePreview,
                    modifier = Modifier.testTag("close_web_desktop_preview_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Voltar ao Host Android",
                        tint = DrlElectricCyan
                    )
                }
                DrlVectorLogoBadge(size = 32.dp)
                Column {
                    Text(
                        text = "DRL Web Desktop OS • Multi-Window MDI",
                        style = MaterialTheme.typography.titleMedium,
                        color = DrlElectricCyan,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${viewModel.buildDirectWebAccessLink()} • BAT ${telemetry.batteryLevel}% • ${telemetry.networkLatencyMs}ms",
                        style = MaterialTheme.typography.labelSmall,
                        color = DrlTextSecondary
                    )
                }
            }

            DrlStatusPill(
                label = "${instances.size} JANELA(S)",
                color = DrlStatusOnline
            )
        }

        // 2. Gaveta Horizontal de Auto-Launch Rápido (AppLauncherDrawer)
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0D1322))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                Text(
                    text = "ABRIR JANELA VIRTUAL:",
                    style = MaterialTheme.typography.labelSmall,
                    color = DrlElectricCyan,
                    fontWeight = FontWeight.Bold
                )
            }
            items(availableApps, key = { it.packageName }) { app ->
                Button(
                    onClick = {
                        viewModel.launchAppInBackgroundVirtualDisplay(
                            packageName = app.packageName,
                            appName = app.appName,
                            orientation = app.preferredOrientation
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DrlSurfaceCard,
                        contentColor = DrlTextPrimary
                    ),
                    modifier = Modifier.height(34.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = DrlElectricCyan, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(app.appName, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // 3. Desktop Multi-Window Canvas (Janelas Flutuantes Arrastáveis Lado a Lado)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            if (instances.isEmpty()) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Área de Trabalho Virtual DRL Pronta",
                        style = MaterialTheme.typography.titleLarge,
                        color = DrlElectricCyan
                    )
                    Text(
                        text = "Toque em qualquer aplicativo na barra superior para abrir múltiplas janelas Android flutuantes lado a lado.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DrlTextSecondary
                    )
                }
            } else {
                instances.forEachIndexed { index, inst ->
                    val currentOffset = windowOffsets.getOrPut(inst.sessionId) {
                        Offset((index * 28f), (index * 36f))
                    }
                    val isLandscape = inst.orientation == "LANDSCAPE"
                    val winWidth = if (isLandscape) 330.dp else 235.dp
                    val winHeight = if (isLandscape) 230.dp else 360.dp

                    Surface(
                        modifier = Modifier
                            .offset { IntOffset(currentOffset.x.roundToInt(), currentOffset.y.roundToInt()) }
                            .size(width = winWidth, height = winHeight)
                            .border(1.5.dp, DrlElectricCyan.copy(alpha = 0.65f), RoundedCornerShape(16.dp)),
                        shape = RoundedCornerShape(16.dp),
                        color = DrlSurfaceCard,
                        shadowElevation = 12.dp
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Barra de Título Arrastável da Janela Flutuante
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF070B12))
                                    .pointerInput(inst.sessionId) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            val prev = windowOffsets[inst.sessionId] ?: Offset.Zero
                                            windowOffsets[inst.sessionId] = prev + dragAmount
                                        }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = inst.appName.take(14),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = DrlTextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "#${inst.virtualDisplayId}•${inst.currentFps}FPS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DrlElectricCyan
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(
                                        onClick = { viewModel.rotateVirtualDisplay(inst.sessionId) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ScreenRotation,
                                            contentDescription = "Girar Janela",
                                            tint = DrlElectricCyan,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.terminateVirtualSession(inst.sessionId) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Encerrar App no Android",
                                            tint = DrlStatusDanger,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }

                            // Viewport WebRTC + Barra Lateral de Ações Rápidas do Android
                            Row(modifier = Modifier.weight(1f)) {
                                val frameBytes = remember(inst.sessionId, inst.lastGestureDescription, inst.orientation, frameRefreshTick) {
                                    DrlVirtualDisplayEngine.getLatestFrameJpeg(inst.sessionId)
                                }
                                val bitmap = remember(frameBytes) {
                                    frameBytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .background(DrlObsidianCanvas)
                                        .pointerInput(inst.sessionId) {
                                            detectTapGestures { tapOffset ->
                                                val normX = (tapOffset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                val normY = (tapOffset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                viewModel.dispatchVirtualAction(inst.sessionId, "TAP", normX, normY)
                                            }
                                        }
                                ) {
                                    if (bitmap != null) {
                                        Image(
                                            bitmap = bitmap,
                                            contentDescription = "Stream VirtualDisplay ${inst.appName}",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.FillBounds
                                        )
                                    }
                                }

                                // Barra Lateral de Ações Rápidas do Android (Voltar, Home, Recentes, Clipboard)
                                Column(
                                    modifier = Modifier
                                        .width(34.dp)
                                        .fillMaxHeight()
                                        .background(Color(0xFF0B101B))
                                        .padding(vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    IconButton(
                                        onClick = { viewModel.dispatchVirtualAction(inst.sessionId, "BACK") },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Voltar",
                                            tint = DrlTextSecondary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.dispatchVirtualAction(inst.sessionId, "HOME") },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Home,
                                            contentDescription = "Início",
                                            tint = DrlElectricCyan,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.dispatchVirtualAction(inst.sessionId, "RECENTS") },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ViewAgenda,
                                            contentDescription = "Recentes",
                                            tint = DrlTextSecondary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { textTargetSessionId = inst.sessionId },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentPaste,
                                            contentDescription = "Enviar Texto / Clipboard",
                                            tint = DrlVirtualIndigo,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal para Injeção de Texto / Clipboard direto na VirtualDisplay
    if (textTargetSessionId != null) {
        val targetId = textTargetSessionId!!
        AlertDialog(
            onDismissRequest = { textTargetSessionId = null },
            containerColor = DrlObsidianCanvas,
            titleContentColor = DrlElectricCyan,
            title = { Text("Injetar Texto / Clipboard no App Virtual") },
            text = {
                OutlinedTextField(
                    value = clipboardTextInput,
                    onValueChange = { clipboardTextInput = it },
                    label = { Text("Texto para digitar remotamente") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (clipboardTextInput.isNotBlank()) {
                            viewModel.dispatchVirtualAction(
                                sessionId = targetId,
                                actionType = "TEXT",
                                textPayload = clipboardTextInput
                            )
                        }
                        clipboardTextInput = ""
                        textTargetSessionId = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DrlElectricCyan,
                        contentColor = Color(0xFF04141C)
                    )
                ) {
                    Text("Injetar no Display Virtual", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { textTargetSessionId = null }) {
                    Text("Cancelar", color = DrlTextSecondary)
                }
            }
        )
    }
}
