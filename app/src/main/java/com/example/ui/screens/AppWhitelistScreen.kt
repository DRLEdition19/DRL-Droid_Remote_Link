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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import com.example.data.DrlWhitelistedApp
import com.example.engine.DrlDeviceTelemetryHelper
import com.example.ui.components.DrlGlassCard
import com.example.ui.theme.DrlBorderSubtle
import com.example.ui.theme.DrlElectricCyan
import com.example.ui.theme.DrlObsidianCanvas
import com.example.ui.theme.DrlStatusOnline
import com.example.ui.theme.DrlTextPrimary
import com.example.ui.theme.DrlTextSecondary
import com.example.ui.theme.DrlVirtualIndigo
import com.example.viewmodel.DrlMainViewModel
import com.example.viewmodel.FirestoreStreamState

@Composable
fun AppWhitelistScreen(
    viewModel: DrlMainViewModel,
    whitelistedAppsState: FirestoreStreamState<List<DrlWhitelistedApp>>,
    currentUserId: String
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf("TODOS") } // TODOS | LIBERADOS | FAVORITOS

    val localScannedApps = remember(context, currentUserId) {
        DrlDeviceTelemetryHelper.buildInitialWhitelistedApps(context, currentUserId)
    }

    val cloudApps = when (whitelistedAppsState) {
        is FirestoreStreamState.Success -> whitelistedAppsState.data
        else -> emptyList()
    }

    // Mescla a lista do Firestore com os pacotes detectados no dispositivo
    val mergedApps = remember(cloudApps, localScannedApps) {
        val cloudMap = cloudApps.associateBy { it.packageName }
        localScannedApps.map { local ->
            cloudMap[local.packageName] ?: local
        }
    }

    val filteredApps = remember(mergedApps, searchQuery, activeFilter) {
        mergedApps.filter { app ->
            val matchesQuery = searchQuery.isBlank() ||
                app.appName.contains(searchQuery, ignoreCase = true) ||
                app.packageName.contains(searchQuery, ignoreCase = true) ||
                app.category.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (activeFilter) {
                "LIBERADOS" -> app.allowedRemote
                "FAVORITOS" -> app.favorite
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(modifier = Modifier.height(4.dp))

        DrlGlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Seletor de Aplicativos Liberados (Whitelist)",
                    style = MaterialTheme.typography.titleLarge,
                    color = DrlElectricCyan
                )
                Text(
                    text = "Escolha quais apps instalados no Android podem ser iniciados remotamente em VirtualDisplays independentes pelo navegador.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DrlTextSecondary
                )

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Pesquisar por nome, pacote ou categoria...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("whitelist_search_input")
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf("TODOS", "LIBERADOS", "FAVORITOS").forEach { filter ->
                        FilterChip(
                            selected = activeFilter == filter,
                            onClick = { activeFilter = filter },
                            label = { Text(filter) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DrlElectricCyan.copy(alpha = 0.2f),
                                selectedLabelColor = DrlElectricCyan
                            )
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filteredApps, key = { it.packageName }) { app ->
                DrlGlassCard(
                    borderColor = if (app.allowedRemote) DrlElectricCyan.copy(alpha = 0.35f) else DrlBorderSubtle
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(DrlVirtualIndigo.copy(alpha = 0.25f))
                                        .border(1.dp, DrlElectricCyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = app.appName.take(2).uppercase(),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = DrlElectricCyan,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Column {
                                    Text(
                                        text = app.appName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = DrlTextPrimary
                                    )
                                    Text(
                                        text = app.packageName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DrlTextSecondary
                                    )
                                    Text(
                                        text = app.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DrlElectricCyan
                                    )
                                }
                            }

                            IconButton(
                                onClick = { viewModel.toggleAppFavorite(app, !app.favorite) },
                                modifier = Modifier.testTag("fav_${app.packageName}")
                            ) {
                                Icon(
                                    imageVector = if (app.favorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    contentDescription = "Favoritar ${app.appName}",
                                    tint = if (app.favorite) Color(0xFFF59E0B) else DrlTextSecondary
                                )
                            }

                            Switch(
                                checked = app.allowedRemote,
                                onCheckedChange = { viewModel.toggleAppRemotePermission(app, it) },
                                modifier = Modifier.testTag("toggle_whitelist_${app.packageName}"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFF04141C),
                                    checkedTrackColor = DrlStatusOnline
                                )
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val nextOrientation = if (app.preferredOrientation == "PORTRAIT") "LANDSCAPE" else "PORTRAIT"
                                    viewModel.updateAppPreferredOrientation(app, nextOrientation)
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("orientation_${app.packageName}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ScreenRotation,
                                    contentDescription = "Orientação padrão",
                                    modifier = Modifier.size(16.dp),
                                    tint = DrlElectricCyan
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (app.preferredOrientation == "PORTRAIT") "Retrato (9:16)" else "Paisagem (16:9)",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }

                            Button(
                                onClick = {
                                    viewModel.launchAppInBackgroundVirtualDisplay(
                                        packageName = app.packageName,
                                        appName = app.appName,
                                        orientation = app.preferredOrientation
                                    )
                                },
                                enabled = app.allowedRemote,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DrlElectricCyan,
                                    contentColor = Color(0xFF04141C)
                                ),
                                modifier = Modifier.testTag("launch_virtual_${app.packageName}")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Iniciar em 2º Plano", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
