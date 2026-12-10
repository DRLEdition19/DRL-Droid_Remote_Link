package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.DrlGoogleAuthManager
import com.example.auth.configureAppCheck
import com.example.data.DrlFirestoreRepository
import com.example.ui.components.DrlVectorLogoBadge
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AppWhitelistScreen
import com.example.ui.screens.DrlAuthScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TaskManagerScreen
import com.example.ui.screens.WebDesktopPreviewScreen
import com.example.ui.theme.DrlElectricCyan
import com.example.ui.theme.DrlObsidianCanvas
import com.example.ui.theme.DrlOnSurface
import com.example.ui.theme.DrlOnSurfaceVariant
import com.example.ui.theme.DrlOutlineVariant
import com.example.ui.theme.DrlPrimary
import com.example.ui.theme.DrlPrimaryContainer
import com.example.ui.theme.DrlSurface
import com.example.ui.theme.DrlSurfaceCard
import com.example.ui.theme.DrlSurfaceContainerHigh
import com.example.ui.theme.DrlSurfaceContainerLow
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.DrlMainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

enum class DrlDestination(
    val routeId: String,
    val title: String,
    val icon: ImageVector
) {
    HOME("home_dashboard", "Início", Icons.Default.Home),
    APPS("app_whitelist", "Apps", Icons.Default.Apps),
    TASKS("task_manager", "Tarefas", Icons.Default.Assignment),
    SETTINGS("settings", "Ajustes", Icons.Default.Settings),
    ABOUT("about", "Sobre", Icons.Default.Info)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = DrlSurface
                ) {
                    DrlRootAppNavigation()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        com.example.engine.DrlVirtualDisplayEngine.isHostActivityInForeground = true
    }

    override fun onPause() {
        com.example.engine.DrlVirtualDisplayEngine.isHostActivityInForeground = false
        super.onPause()
    }
}

@Composable
fun DrlRootAppNavigation() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        DrlAuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = user.uid
        key(uid) {
            DrlAuthenticatedHostWorkspace(
                currentUserId = uid,
                userEmail = user.email ?: "drledition20@gmail.com"
            )
        }
    }
}

@Composable
fun DrlAuthenticatedHostWorkspace(
    currentUserId: String,
    userEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: DrlMainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                DrlMainViewModel(
                    repository = DrlFirestoreRepository(db),
                    currentUserId = currentUserId,
                    appContext = app.applicationContext
                )
            }
        }
    )

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { }
    )
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val mediaProjectionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val granted = result.resultCode == android.app.Activity.RESULT_OK && result.data != null
        viewModel.onMediaProjectionPermissionResult(
            granted = granted,
            resultCode = result.resultCode,
            resultData = result.data
        )
    }

    val pendingProjectionRequest by viewModel.pendingProjectionLaunchRequest.collectAsStateWithLifecycle()
    LaunchedEffect(pendingProjectionRequest) {
        if (pendingProjectionRequest != null) {
            try {
                val mpManager = context.getSystemService(android.content.Context.MEDIA_PROJECTION_SERVICE) as android.media.projection.MediaProjectionManager
                val captureIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    // Android 14+: habilita explicitamente a seleção de "Um único app" (Single-App Screen Sharing)
                    val config = android.media.projection.MediaProjectionConfig.createConfigForUserChoice()
                    mpManager.createScreenCaptureIntent(config)
                } else {
                    mpManager.createScreenCaptureIntent()
                }
                mediaProjectionLauncher.launch(captureIntent)
            } catch (_: Exception) {
                viewModel.onMediaProjectionPermissionResult(false, android.app.Activity.RESULT_CANCELED, null)
            }
        }
    }

    var currentTab by rememberSaveable { mutableStateOf(DrlDestination.HOME) }
    var showWebDesktopPreview by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = !showWebDesktopPreview && currentTab != DrlDestination.HOME) {
        currentTab = DrlDestination.HOME
    }

    val isServerRunning by viewModel.isServerRunning.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val activeInstances by viewModel.activeLocalInstances.collectAsStateWithLifecycle()
    val engineLogs by viewModel.engineLogs.collectAsStateWithLifecycle()
    val whitelistedAppsState by viewModel.whitelistedAppsState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.statusBannerMessage.collectAsStateWithLifecycle()

    if (showWebDesktopPreview) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            WebDesktopPreviewScreen(
                viewModel = viewModel,
                activeInstances = activeInstances,
                whitelistedAppsState = whitelistedAppsState,
                telemetry = telemetry,
                onClosePreview = { showWebDesktopPreview = false }
            )
        }
        return
    }

    val configuration = LocalConfiguration.current
    val isExpandedScreen = configuration.screenWidthDp >= 600

    Scaffold(
        containerColor = DrlObsidianCanvas,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            DrlHostTopAppBar(
                onOpenWebPreview = {
                    if (activeInstances.isNotEmpty()) {
                        showWebDesktopPreview = true
                    } else {
                        currentTab = DrlDestination.APPS
                    }
                },
                onNavigateSettings = { currentTab = DrlDestination.SETTINGS },
                onNavigateAbout = { currentTab = DrlDestination.ABOUT }
            )
        },
        bottomBar = {
            if (!isExpandedScreen) {
                DrlHostBottomNavigationBar(
                    currentTab = currentTab,
                    onSelectTab = { currentTab = it }
                )
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isExpandedScreen) {
                NavigationRail(
                    containerColor = DrlSurfaceCard,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    DrlDestination.entries.forEach { dest ->
                        NavigationRailItem(
                            selected = currentTab == dest,
                            onClick = { currentTab = dest },
                            icon = { Icon(dest.icon, contentDescription = dest.title) },
                            label = { Text(dest.title) }
                        )
                    }
                }
            }

            Column(modifier = Modifier.fillMaxSize()) {
                AnimatedVisibility(visible = bannerMessage != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(DrlPrimaryContainer.copy(alpha = 0.70f))
                            .border(1.dp, DrlElectricCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .clickable { viewModel.dismissBanner() }
                            .padding(12.dp)
                    ) {
                        Text(
                            text = bannerMessage ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DrlElectricCyan,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (currentTab) {
                        DrlDestination.HOME -> HomeDashboardScreen(
                            viewModel = viewModel,
                            userEmail = userEmail,
                            isServerRunning = isServerRunning,
                            telemetry = telemetry,
                            activeInstances = activeInstances,
                            whitelistedAppsState = whitelistedAppsState,
                            aiState = aiState,
                            onOpenEmbeddedWebPreview = { showWebDesktopPreview = true },
                            onNavigateToTaskManager = { currentTab = DrlDestination.TASKS },
                            onNavigateToApps = { currentTab = DrlDestination.APPS }
                        )
                        DrlDestination.APPS -> AppWhitelistScreen(
                            viewModel = viewModel,
                            whitelistedAppsState = whitelistedAppsState,
                            currentUserId = currentUserId
                        )
                        DrlDestination.TASKS -> TaskManagerScreen(
                            viewModel = viewModel,
                            activeInstances = activeInstances,
                            engineLogs = engineLogs
                        )
                        DrlDestination.SETTINGS -> SettingsScreen(
                            viewModel = viewModel,
                            currentSettings = settings,
                            userEmail = userEmail,
                            onSignOutClicked = {
                                DrlGoogleAuthManager.signOut(
                                    credentialManager = credentialManager,
                                    scope = scope
                                )
                            }
                        )
                        DrlDestination.ABOUT -> AboutScreen(
                            hasActiveStream = activeInstances.isNotEmpty(),
                            onNavigateToApps = { currentTab = DrlDestination.APPS }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Top App Bar idêntica ao Design System DRL Android Host — Painel do Servidor:
 * bg-surface-container-low/90 border-b border-outline-variant, ícone DRL squircle 40dp,
 * título "DRL" + badge mono "HOST" + subtítulo "Droid Remote Link", e botões quadrados 36dp.
 */
@Composable
private fun DrlHostTopAppBar(
    onOpenWebPreview: () -> Unit,
    onNavigateSettings: () -> Unit,
    onNavigateAbout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DrlSurfaceContainerLow.copy(alpha = 0.94f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DrlVectorLogoBadge(size = 40.dp)
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "DRL",
                            style = MaterialTheme.typography.titleLarge,
                            color = DrlOnSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(DrlPrimaryContainer.copy(alpha = 0.65f))
                                .border(1.dp, DrlPrimary.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "HOST",
                                style = MaterialTheme.typography.labelSmall,
                                color = DrlPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = "Droid Remote Link",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DrlOnSurfaceVariant
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DrlHeaderSquareIconButton(
                    icon = Icons.Default.DesktopWindows,
                    contentDescription = "Área de Trabalho Virtual Web",
                    testTag = "header_web_desktop_button",
                    onClick = onOpenWebPreview
                )
                DrlHeaderSquareIconButton(
                    icon = Icons.Default.Settings,
                    contentDescription = "Configurações do servidor",
                    testTag = "header_settings_button",
                    onClick = onNavigateSettings
                )
                DrlHeaderSquareIconButton(
                    icon = Icons.Default.Info,
                    contentDescription = "Sobre o aplicativo",
                    testTag = "header_about_button",
                    onClick = onNavigateAbout
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(DrlOutlineVariant)
                .padding(top = 1.dp)
        )
    }
}

@Composable
private fun DrlHeaderSquareIconButton(
    icon: ImageVector,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(DrlSurfaceContainerHigh.copy(alpha = 0.85f))
            .border(1.dp, DrlOutlineVariant, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = DrlOnSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

/**
 * Bottom Navigation (5 abas obrigatórias: Início, Apps, Tarefas, Ajustes, Sobre)
 * fiel ao layout grid-cols-5 bg-surface-container-low/95 border-t border-outline-variant.
 */
@Composable
private fun DrlHostBottomNavigationBar(
    currentTab: DrlDestination,
    onSelectTab: (DrlDestination) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DrlSurfaceContainerLow.copy(alpha = 0.96f))
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(DrlOutlineVariant)
                .padding(top = 1.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DrlDestination.entries.forEach { dest ->
                val selected = currentTab == dest
                val tintColor = if (selected) DrlPrimary else DrlOnSurfaceVariant
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelectTab(dest) }
                        .padding(vertical = 4.dp)
                        .testTag("nav_tab_${dest.routeId}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = dest.icon,
                        contentDescription = dest.title,
                        tint = tintColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = dest.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = tintColor,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}
