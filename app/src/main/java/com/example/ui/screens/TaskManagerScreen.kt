package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.ActiveVirtualInstance
import com.example.ui.components.DrlGlassCard
import com.example.ui.components.DrlStatusPill
import com.example.ui.theme.DrlBorderSubtle
import com.example.ui.theme.DrlElectricCyan
import com.example.ui.theme.DrlObsidianCanvas
import com.example.ui.theme.DrlStatusDanger
import com.example.ui.theme.DrlStatusOnline
import com.example.ui.theme.DrlTextPrimary
import com.example.ui.theme.DrlTextSecondary
import com.example.ui.theme.DrlVirtualIndigo
import com.example.viewmodel.DrlMainViewModel

@Composable
fun TaskManagerScreen(
    viewModel: DrlMainViewModel,
    activeInstances: Map<String, ActiveVirtualInstance>,
    engineLogs: List<String>
) {
    val instanceList = activeInstances.values.toList()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        // Cabeçalho do Gerenciador de Tarefas e Sessões Virtuais
        item {
            DrlGlassCard(borderColor = DrlElectricCyan.copy(alpha = 0.4f)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Gerenciador de Tarefas VirtualDisplay",
                                style = MaterialTheme.typography.titleLarge,
                                color = DrlElectricCyan
                            )
                            Text(
                                text = "${instanceList.size} instância(s) isolada(s) em execução em segundo plano",
                                style = MaterialTheme.typography.bodyMedium,
                                color = DrlTextSecondary
                            )
                        }
                        if (instanceList.isNotEmpty()) {
                            Button(
                                onClick = { viewModel.terminateAllVirtualSessions() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DrlStatusDanger,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("kill_all_sessions_button")
                            ) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Encerrar Todos", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        if (instanceList.isEmpty()) {
            item {
                DrlGlassCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Memory,
                            contentDescription = "Nenhuma tarefa virtual ativa",
                            tint = DrlElectricCyan,
                            modifier = Modifier.size(42.dp)
                        )
                        Text(
                            text = "Nenhuma VirtualDisplay Ativa no Momento",
                            style = MaterialTheme.typography.titleMedium,
                            color = DrlTextPrimary
                        )
                        Text(
                            text = "Inicie um aplicativo na aba Início, na aba Apps ou diretamente pelo navegador Web Desktop para criar uma superfície virtual em segundo plano.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DrlTextSecondary
                        )
                    }
                }
            }
        } else {
            items(instanceList, key = { it.sessionId }) { instance ->
                val uptimeSeconds = ((System.currentTimeMillis() - instance.startedAtMillis) / 1000L).coerceAtLeast(1L)
                DrlGlassCard(borderColor = DrlVirtualIndigo.copy(alpha = 0.55f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = instance.appName,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = DrlTextPrimary
                                    )
                                    DrlStatusPill(
                                        label = "DISPLAY #${instance.virtualDisplayId}",
                                        color = DrlElectricCyan
                                    )
                                }
                                Text(
                                    text = "${instance.packageName} • Uptime: ${uptimeSeconds}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DrlTextSecondary
                                )
                            }

                            Button(
                                onClick = { viewModel.terminateVirtualSession(instance.sessionId) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DrlStatusDanger,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("kill_session_${instance.sessionId}")
                            ) {
                                Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Encerrar App", fontWeight = FontWeight.Bold)
                            }
                        }

                        // Telemetria da Janela Virtual
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(DrlObsidianCanvas)
                                .border(1.dp, DrlBorderSubtle, RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("RESOLUÇÃO", style = MaterialTheme.typography.labelSmall, color = DrlTextSecondary)
                                Text("${instance.width}x${instance.height} (${instance.orientation})", style = MaterialTheme.typography.labelLarge, color = DrlElectricCyan)
                            }
                            Column {
                                Text("TAXA / CODEC", style = MaterialTheme.typography.labelSmall, color = DrlTextSecondary)
                                Text("${instance.currentFps} FPS • ${instance.bitrateKbps / 1000} Mbps", style = MaterialTheme.typography.labelLarge, color = DrlStatusOnline)
                            }
                            Column {
                                Text("CONSUMO RAM", style = MaterialTheme.typography.labelSmall, color = DrlTextSecondary)
                                Text("~${instance.estimatedRamMb} MB", style = MaterialTheme.typography.labelLarge, color = DrlTextPrimary)
                            }
                        }

                        Text(
                            text = "Último Evento Injetado (AccessibilityService): ${instance.lastGestureDescription}",
                            style = MaterialTheme.typography.labelSmall,
                            color = DrlStatusOnline
                        )

                        // Ações de Controle Remoto Direto no Display Virtual
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.dispatchVirtualAction(instance.sessionId, "TAP", 0.5f, 0.5f)
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.TouchApp, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Toque Virtual", style = MaterialTheme.typography.labelSmall)
                            }

                            OutlinedButton(
                                onClick = {
                                    viewModel.dispatchVirtualAction(instance.sessionId, "HOME")
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Home Virtual", style = MaterialTheme.typography.labelSmall)
                            }

                            OutlinedButton(
                                onClick = {
                                    viewModel.rotateVirtualDisplay(instance.sessionId)
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.ScreenRotation, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Girar 9:16/16:9", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        // Console de Logs de Baixo Nível do Motor VirtualDisplay & AccessibilityService
        item {
            DrlGlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Telemetria & Logs do Kernel VirtualDisplay (Tempo Real)",
                        style = MaterialTheme.typography.titleMedium,
                        color = DrlElectricCyan
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(DrlObsidianCanvas)
                            .border(1.dp, DrlBorderSubtle, RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            engineLogs.take(10).forEach { logLine ->
                                Text(
                                    text = logLine,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if ("KILL" in logLine) DrlStatusDanger else DrlTextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
