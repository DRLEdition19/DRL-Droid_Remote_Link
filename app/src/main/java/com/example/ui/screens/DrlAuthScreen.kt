package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.DrlGoogleAuthManager
import com.example.data.AppMetadata
import com.example.ui.components.DrlGlassCard
import com.example.ui.components.DrlStatusPill
import com.example.ui.components.DrlVectorLogoBadge
import com.example.ui.theme.DrlBorderSubtle
import com.example.ui.theme.DrlElectricCyan
import com.example.ui.theme.DrlObsidianCanvas
import com.example.ui.theme.DrlStatusDanger
import com.example.ui.theme.DrlStatusOnline
import com.example.ui.theme.DrlStatusWarning
import com.example.ui.theme.DrlSurfaceCard
import com.example.ui.theme.DrlTextPrimary
import com.example.ui.theme.DrlTextSecondary
import com.example.ui.theme.DrlVirtualIndigo

@Composable
fun DrlAuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var authErrorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var showEmailForm by remember { mutableStateOf(false) }

    // 1. Tentativa silenciosa de Auto-Sign-In no arranque
    LaunchedEffect(Unit) {
        DrlGoogleAuthManager.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = { /* Aguarda clique interativo do usuário */ },
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DrlObsidianCanvas, Color(0xFF0D1425), DrlObsidianCanvas)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Banner Ilustrado
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(
                        1.dp,
                        Brush.horizontalGradient(listOf(DrlElectricCyan, DrlVirtualIndigo)),
                        RoundedCornerShape(22.dp)
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_drl_hero_banner_1796902098320),
                    contentDescription = "Banner DRL Virtualização Multi-Janela",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, DrlObsidianCanvas.copy(alpha = 0.92f))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DrlVectorLogoBadge(size = 52.dp)
                    Column {
                        Text(
                            text = AppMetadata.OFFICIAL_NAME,
                            style = MaterialTheme.typography.titleLarge,
                            color = DrlElectricCyan,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = AppMetadata.SLOGAN,
                            style = MaterialTheme.typography.bodyMedium,
                            color = DrlTextPrimary
                        )
                    }
                }
            }

            DrlStatusPill(
                label = "MOTOR VIRTUALDISPLAY • WEBRTC • ZERO INTERFERÊNCIA FÍSICA",
                color = DrlElectricCyan
            )

            // Card Principal de Autenticação Unificada Firebase
            DrlGlassCard(borderColor = DrlElectricCyan.copy(alpha = 0.35f)) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Autenticação Unificada Host & Navegador",
                        style = MaterialTheme.typography.titleLarge,
                        color = DrlTextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Conecte sua conta Google para sincronizar o servidor Android e o cliente Web Desktop com isolamento criptográfico por UID (Cloud Firestore + DTLS-SRTP).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DrlTextSecondary,
                        textAlign = TextAlign.Center
                    )

                    // Botão Primário Obrigatório: Google Sign-In via Jetpack Credential Manager
                    Button(
                        onClick = {
                            isLoading = true
                            authErrorMessage = null
                            infoMessage = null
                            DrlGoogleAuthManager.onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    authErrorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isLoading = false
                                }
                            )
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("google_sign_in_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DrlElectricCyan,
                            contentColor = Color(0xFF04141C)
                        )
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color(0xFF04141C),
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = "Ícone Google",
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.size(10.dp))
                            Text(
                                text = "Entrar com o Google (Sign in with Google)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Mensagem de Erro caso ocorra
                    if (authErrorMessage != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(DrlStatusDanger.copy(alpha = 0.15f))
                                .border(1.dp, DrlStatusDanger.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Alerta de autenticação",
                                tint = DrlStatusDanger
                            )
                            Text(
                                text = authErrorMessage ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = DrlStatusDanger
                            )
                        }
                    }

                    HorizontalDivider(color = DrlBorderSubtle)

                    TextButton(
                        onClick = { showEmailForm = !showEmailForm },
                        modifier = Modifier.testTag("toggle_email_panel_button")
                    ) {
                        Text(
                            text = if (showEmailForm) "Ocultar formulário de E-mail/Senha" else "Opções de E-mail/Senha & Console Firebase",
                            color = DrlTextSecondary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    AnimatedVisibility(visible = showEmailForm) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = emailInput,
                                onValueChange = { emailInput = it },
                                label = { Text("E-mail da Conta DRL") },
                                leadingIcon = {
                                    Icon(Icons.Default.Email, contentDescription = "E-mail")
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("email_input")
                            )
                            OutlinedTextField(
                                value = passwordInput,
                                onValueChange = { passwordInput = it },
                                label = { Text("Senha") },
                                leadingIcon = {
                                    Icon(Icons.Default.Lock, contentDescription = "Senha")
                                },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("password_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        infoMessage = "O provedor Google Sign-In está ativo e provisionado automaticamente neste ambiente. Para habilitar também E-mail/Senha ou recuperação por e-mail, ative o provedor Email/Password no Console do Firebase e utilize o botão 'Entrar com o Google' acima para acesso imediato."
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("email_login_guide_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Autenticar / Criar Conta")
                                }
                            }

                            if (infoMessage != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(DrlStatusWarning.copy(alpha = 0.14f))
                                        .border(1.dp, DrlStatusWarning.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Security,
                                        contentDescription = "Guia do Provedor",
                                        tint = DrlStatusWarning
                                    )
                                    Text(
                                        text = infoMessage ?: "",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = DrlTextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Resumo Técnico de Isolamento e Segurança
            DrlGlassCard(borderColor = DrlBorderSubtle) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Segurança",
                            tint = DrlStatusOnline,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Isolamento Total em Segundo Plano (Tela Física Apagada)",
                            style = MaterialTheme.typography.titleMedium,
                            color = DrlTextPrimary
                        )
                    }
                    Text(
                        text = "• DisplayManager.createVirtualDisplay() + ActivityOptions.setLaunchDisplayId()\n• Injeção de gestos via AccessibilityService direcionada ao virtualDisplayId\n• Desenvolvido por ${AppMetadata.DEVELOPER_NAME} (${AppMetadata.VERSION_NAME})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DrlTextSecondary
                    )
                }
            }
        }
    }
}
