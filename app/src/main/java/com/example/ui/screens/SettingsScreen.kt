package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DrlHostSettings
import com.example.ui.components.DrlGlassCard
import com.example.ui.theme.DrlBorderSubtle
import com.example.ui.theme.DrlElectricCyan
import com.example.ui.theme.DrlStatusDanger
import com.example.ui.theme.DrlStatusOnline
import com.example.ui.theme.DrlTextPrimary
import com.example.ui.theme.DrlTextSecondary
import com.example.viewmodel.DrlMainViewModel

@Composable
fun SettingsScreen(
    viewModel: DrlMainViewModel,
    currentSettings: DrlHostSettings,
    userEmail: String,
    onSignOutClicked: () -> Unit
) {
    var draft by remember(currentSettings) { mutableStateOf(currentSettings) }
    var bitrateSlider by remember(currentSettings) { mutableFloatStateOf(currentSettings.bitrateMbps.toFloat()) }
    var batteryCutoffSlider by remember(currentSettings) { mutableFloatStateOf(currentSettings.lowBatteryCutoffPercent.toFloat()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        // 1. Vídeo & Transmissão (MediaCodec + WebRTC)
        item {
            DrlGlassCard(borderColor = DrlElectricCyan.copy(alpha = 0.35f)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "1. Vídeo & Transmissão (MediaCodec Hardware)",
                        style = MaterialTheme.typography.titleLarge,
                        color = DrlElectricCyan
                    )

                    Text("Resolução Máxima das VirtualDisplays", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("480p", "720p", "1080p", "Native").forEach { res ->
                            FilterChip(
                                selected = draft.videoResolution == res,
                                onClick = { draft = draft.copy(videoResolution = res) },
                                label = { Text(res) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = DrlElectricCyan.copy(alpha = 0.22f),
                                    selectedLabelColor = DrlElectricCyan
                                )
                            )
                        }
                    }

                    Text("Taxa de Quadros Alvo (Frame Rate)", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(30, 60).forEach { fps ->
                            FilterChip(
                                selected = draft.targetFps == fps,
                                onClick = { draft = draft.copy(targetFps = fps) },
                                label = { Text("$fps FPS") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = DrlElectricCyan.copy(alpha = 0.22f),
                                    selectedLabelColor = DrlElectricCyan
                                )
                            )
                        }
                    }

                    Text(
                        text = "Bitrate Máximo por Janela: ${bitrateSlider.toInt()} Mbps ${if (draft.adaptiveBitrate) "(Adaptativo)" else "(Fixo)"}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Slider(
                        value = bitrateSlider,
                        onValueChange = {
                            bitrateSlider = it
                            draft = draft.copy(bitrateMbps = it.toInt())
                        },
                        valueRange = 1f..12f,
                        steps = 10,
                        colors = SliderDefaults.colors(
                            thumbColor = DrlElectricCyan,
                            activeTrackColor = DrlElectricCyan
                        )
                    )

                    Text("Codec Preferencial de Hardware", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("H.264 Hardware", "VP8").forEach { codec ->
                            FilterChip(
                                selected = draft.preferredCodec == codec,
                                onClick = { draft = draft.copy(preferredCodec = codec) },
                                label = { Text(codec) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = DrlElectricCyan.copy(alpha = 0.22f),
                                    selectedLabelColor = DrlElectricCyan
                                )
                            )
                        }
                    }
                }
            }
        }

        // 2. Áudio Remoto (AudioPlaybackCaptureConfiguration)
        item {
            DrlGlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "2. Áudio Remoto Interno (Android 10+)",
                        style = MaterialTheme.typography.titleLarge,
                        color = DrlElectricCyan
                    )

                    SettingToggleRow(
                        title = "Transmitir áudio interno dos apps virtualizados",
                        subtitle = "Captura o som via AudioPlaybackCaptureConfiguration direto para o navegador.",
                        checked = draft.remoteAudioEnabled,
                        onCheckedChange = { draft = draft.copy(remoteAudioEnabled = it) }
                    )

                    HorizontalDivider(color = DrlBorderSubtle)

                    SettingToggleRow(
                        title = "Modo Silencioso no Celular Físico",
                        subtitle = "Silencia o alto-falante do smartphone enquanto o áudio toca no computador.",
                        checked = draft.mutePhoneSpeaker,
                        onCheckedChange = { draft = draft.copy(mutePhoneSpeaker = it) }
                    )
                }
            }
        }

        // 3. Energia, Tela Apagada & Segundo Plano
        item {
            DrlGlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "3. Energia, Tela Apagada & Segundo Plano",
                        style = MaterialTheme.typography.titleLarge,
                        color = DrlElectricCyan
                    )

                    SettingToggleRow(
                        title = "Modo Economia com Tela Física Apagada",
                        subtitle = "Mantém PARTIAL_WAKE_LOCK ativo com consumo mínimo de display físico.",
                        checked = draft.screenOffPowerSaving,
                        onCheckedChange = { draft = draft.copy(screenOffPowerSaving = it) }
                    )

                    SettingToggleRow(
                        title = "Iniciar Servidor DRL ao Ligar o Celular (BootReceiver)",
                        subtitle = "Inicia automaticamente o DrlVirtualHostService após reinicialização.",
                        checked = draft.autoStartOnBoot,
                        onCheckedChange = { draft = draft.copy(autoStartOnBoot = it) }
                    )

                    SettingToggleRow(
                        title = "Wi-Fi Lock de Ultra-Baixa Latência",
                        subtitle = "Ativa WIFI_MODE_FULL_LOW_LATENCY para eliminar jitter nos pacotes WebRTC.",
                        checked = draft.lowLatencyWifiLock,
                        onCheckedChange = { draft = draft.copy(lowLatencyWifiLock = it) }
                    )

                    Text(
                        text = "Desligar servidor automaticamente se bateria cair abaixo de: ${batteryCutoffSlider.toInt()}%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DrlTextPrimary
                    )
                    Slider(
                        value = batteryCutoffSlider,
                        onValueChange = {
                            batteryCutoffSlider = it
                            draft = draft.copy(lowBatteryCutoffPercent = it.toInt())
                        },
                        valueRange = 5f..35f,
                        colors = SliderDefaults.colors(
                            thumbColor = DrlStatusOnline,
                            activeTrackColor = DrlStatusOnline
                        )
                    )
                }
            }
        }

        // 4. Segurança, PIN & Área de Transferência
        item {
            DrlGlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "4. Segurança, PIN & Área de Transferência",
                        style = MaterialTheme.typography.titleLarge,
                        color = DrlElectricCyan
                    )

                    SettingToggleRow(
                        title = "Sincronização Bidirecional de Clipboard",
                        subtitle = "Permite colar textos copiados no PC diretamente nos apps virtualizados.",
                        checked = draft.bidirectionalClipboard,
                        onCheckedChange = { draft = draft.copy(bidirectionalClipboard = it) }
                    )

                    SettingToggleRow(
                        title = "Exigir PIN adicional ao abrir o painel DRL",
                        subtitle = "Protege as configurações locais do servidor Host.",
                        checked = draft.requirePinLock,
                        onCheckedChange = { draft = draft.copy(requirePinLock = it) }
                    )

                    if (draft.requirePinLock) {
                        OutlinedTextField(
                            value = draft.pinCode,
                            onValueChange = { draft = draft.copy(pinCode = it.take(8)) },
                            label = { Text("Código PIN de Segurança") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // 5. Rede & Servidores STUN / TURN (NAT Traversal)
        item {
            DrlGlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "5. Rede & WebRTC Avançado (STUN / TURN)",
                        style = MaterialTheme.typography.titleLarge,
                        color = DrlElectricCyan
                    )

                    OutlinedTextField(
                        value = draft.stunServerUrl,
                        onValueChange = { draft = draft.copy(stunServerUrl = it) },
                        label = { Text("Servidor STUN Primário") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = draft.turnServerUrl,
                        onValueChange = { draft = draft.copy(turnServerUrl = it) },
                        label = { Text("Servidor TURN Relay (4G/5G NAT Traversal)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = draft.turnUsername,
                            onValueChange = { draft = draft.copy(turnUsername = it) },
                            label = { Text("Usuário TURN") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = draft.turnCredential,
                            onValueChange = { draft = draft.copy(turnCredential = it) },
                            label = { Text("Credencial TURN") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Button(
                        onClick = { viewModel.updateHostSettings(draft) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_settings_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DrlElectricCyan,
                            contentColor = Color(0xFF04141C)
                        )
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Spacer(modifier = Modifier.padding(4.dp))
                        Text("Salvar e Aplicar Configurações no Servidor DRL", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 6. Conta Conectada & Logout Seguro
        item {
            DrlGlassCard(borderColor = DrlStatusDanger.copy(alpha = 0.35f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Conta Firebase Conectada", style = MaterialTheme.typography.titleMedium)
                        Text(userEmail, style = MaterialTheme.typography.labelLarge, color = DrlElectricCyan)
                    }
                    OutlinedButton(
                        onClick = onSignOutClicked,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Encerrar Sessão",
                            tint = DrlStatusDanger
                        )
                        Spacer(modifier = Modifier.padding(4.dp))
                        Text("Sair da Conta", color = DrlStatusDanger)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = DrlTextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = DrlTextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF04141C),
                checkedTrackColor = DrlElectricCyan
            )
        )
    }
}
