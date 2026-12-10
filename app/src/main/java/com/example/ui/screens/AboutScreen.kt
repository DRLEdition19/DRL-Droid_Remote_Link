package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppMetadata
import com.example.ui.components.DrlGlassCard
import com.example.ui.components.DrlStatusPill
import com.example.ui.components.DrlVectorLogoBadge
import com.example.ui.theme.DrlBorderSubtle
import com.example.ui.theme.DrlElectricCyan
import com.example.ui.theme.DrlObsidianCanvas
import com.example.ui.theme.DrlStatusOnline
import com.example.ui.theme.DrlTextPrimary
import com.example.ui.theme.DrlTextSecondary
import com.example.ui.theme.DrlVirtualIndigo

@Composable
fun AboutScreen(
    hasActiveStream: Boolean = false,
    onNavigateToApps: () -> Unit = {}
) {
    val context = LocalContext.current
    var showNoStreamDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        // 1. Cabeçalho Oficial da Marca DRL
        item {
            DrlGlassCard(borderColor = DrlElectricCyan.copy(alpha = 0.45f)) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    DrlVectorLogoBadge(size = 76.dp)
                    Text(
                        text = AppMetadata.OFFICIAL_NAME,
                        style = MaterialTheme.typography.headlineMedium,
                        color = DrlElectricCyan,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = AppMetadata.SLOGAN,
                        style = MaterialTheme.typography.bodyLarge,
                        color = DrlTextPrimary
                    )
                    DrlStatusPill(
                        label = "${AppMetadata.VERSION_NAME} • BUILD ${AppMetadata.BUILD_CODE}",
                        color = DrlStatusOnline
                    )
                }
            }
        }

        // 2. Card Oficial do Desenvolvedor Criador (Darley Santos Oliveira - @DRLEdition19)
        item {
            DrlGlassCard(borderColor = DrlVirtualIndigo.copy(alpha = 0.55f)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Desenvolvedor",
                            tint = DrlElectricCyan
                        )
                        Text(
                            text = "DESENVOLVEDOR OFICIAL & CRIADOR (${AppMetadata.DEVELOPER_GITHUB_HANDLE})",
                            style = MaterialTheme.typography.labelLarge,
                            color = DrlElectricCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = AppMetadata.DEVELOPER_NAME,
                            style = MaterialTheme.typography.headlineMedium,
                            color = DrlTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = "Verificado",
                            tint = DrlElectricCyan,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Text(
                        text = AppMetadata.DEVELOPER_ROLE,
                        style = MaterialTheme.typography.titleMedium,
                        color = DrlTextPrimary
                    )
                    Text(
                        text = "Especialidade: ${AppMetadata.DEVELOPER_SPECIALTY}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DrlTextSecondary
                    )

                    HorizontalDivider(color = DrlBorderSubtle)

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "E-mail: ${AppMetadata.DEVELOPER_EMAIL}",
                            style = MaterialTheme.typography.labelLarge,
                            color = DrlElectricCyan
                        )
                        Text(
                            text = "GitHub Oficial: ${AppMetadata.DEVELOPER_GITHUB}",
                            style = MaterialTheme.typography.labelSmall,
                            color = DrlTextPrimary
                        )
                        Text(
                            text = "Portal Web (GitHub Pages): ${AppMetadata.OFFICIAL_WEB_PORTAL_URL}",
                            style = MaterialTheme.typography.labelSmall,
                            color = DrlStatusOnline
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (hasActiveStream) {
                                    try {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(AppMetadata.OFFICIAL_WEB_PORTAL_URL)).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                        )
                                    } catch (_: Exception) {
                                    }
                                } else {
                                    showNoStreamDialog = true
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("about_open_web_portal_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DrlElectricCyan,
                                contentColor = Color(0xFF04141C)
                            )
                        ) {
                            Icon(Icons.Default.DesktopWindows, contentDescription = "Portal Web", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Portal Web DRL", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                try {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(AppMetadata.DEVELOPER_GITHUB)).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                } catch (_: Exception) {
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("about_open_github_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Code, contentDescription = "GitHub", tint = DrlElectricCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Repositório GitHub")
                        }
                    }
                }
            }
        }

        // 3. Arquitetura Técnica eEspecificações da Build
        item {
            DrlGlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Code,
                            contentDescription = "Arquitetura",
                            tint = DrlElectricCyan
                        )
                        Text(
                            text = "Arquitetura do Sistema & Especificações da Build",
                            style = MaterialTheme.typography.titleLarge,
                            color = DrlTextPrimary
                        )
                    }

                    Text(
                        text = AppMetadata.ARCHITECTURE_OVERVIEW,
                        style = MaterialTheme.typography.bodyMedium,
                        color = DrlTextSecondary
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(DrlObsidianCanvas)
                            .border(1.dp, DrlBorderSubtle, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Versão Oficial: ${AppMetadata.VERSION_NAME} (Build ${AppMetadata.BUILD_CODE})", style = MaterialTheme.typography.labelLarge, color = DrlElectricCyan)
                        Text("Data de Lançamento: ${AppMetadata.RELEASE_DATE}", style = MaterialTheme.typography.labelSmall, color = DrlTextPrimary)
                        Text("SDK Alvo: ${AppMetadata.TARGET_SDK}", style = MaterialTheme.typography.labelSmall, color = DrlTextPrimary)
                        Text("Stack: ${AppMetadata.TECH_STACK}", style = MaterialTheme.typography.labelSmall, color = DrlTextSecondary)
                    }
                }
            }
        }

        // 4. Histórico Completo de Versões (Changelogs)
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                Icon(Icons.Default.NewReleases, contentDescription = null, tint = DrlElectricCyan)
                Text(
                    text = "Histórico de Versões (Changelog Completo)",
                    style = MaterialTheme.typography.titleLarge,
                    color = DrlTextPrimary
                )
            }
        }

        items(AppMetadata.CHANGELOG_HISTORY, key = { it.version }) { release ->
            DrlGlassCard(borderColor = DrlElectricCyan.copy(alpha = 0.3f)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${release.version} (Build ${release.buildNumber})",
                            style = MaterialTheme.typography.titleLarge,
                            color = DrlElectricCyan,
                            fontWeight = FontWeight.Bold
                        )
                        DrlStatusPill(label = "${release.tag} • ${release.releaseDate}", color = DrlStatusOnline)
                    }

                    Text(
                        text = release.summary,
                        style = MaterialTheme.typography.titleMedium,
                        color = DrlTextPrimary
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        release.features.forEach { feat ->
                            Text(
                                text = "• $feat",
                                style = MaterialTheme.typography.bodyMedium,
                                color = DrlTextSecondary
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showNoStreamDialog) {
        AlertDialog(
            onDismissRequest = { showNoStreamDialog = false },
            containerColor = DrlObsidianCanvas,
            titleContentColor = DrlElectricCyan,
            title = {
                Text("Nenhum App Real em Transmissão", fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    text = "O link do GitHub Pages (Portal Web DRL) somente pode ser aberto quando houver pelo menos um aplicativo real em execução e sendo transmitido. Vá para a aba 'Apps' e inicie a transmissão de um aplicativo primeiro.",
                    color = DrlTextPrimary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showNoStreamDialog = false
                        onNavigateToApps()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DrlElectricCyan,
                        contentColor = Color(0xFF04141C)
                    )
                ) {
                    Text("Escolher App para Transmitir", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNoStreamDialog = false }) {
                    Text("Fechar", color = DrlTextSecondary)
                }
            }
        )
    }
}
