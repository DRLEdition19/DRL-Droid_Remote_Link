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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.compose.ui.graphics.Color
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
import com.example.data.AppMetadata
import com.example.data.DrlFirestoreRepository
import com.example.ui.components.DrlStatusPill
import com.example.ui.components.DrlVectorLogoBadge
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AppWhitelistScreen
import com.example.ui.screens.DrlAuthScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TaskManagerScreen
import com.example.ui.screens.WebDesktopPreviewScreen
import com.example.ui.theme.DrlBorderSubtle
import com.example.ui.theme.DrlElectricCyan
import com.example.ui.theme.DrlObsidianCanvas
import com.example.ui.theme.DrlStatusOnline
import com.example.ui.theme.DrlStatusWarning
import com.example.ui.theme.DrlSurfaceCard
import com.example.ui.theme.DrlTextPrimary
import com.example.ui.theme.DrlTextSecondary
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
    HOME("home_dashboard", "Início", Icons.Default.Dashboard),
    APPS("app_whitelist", "Apps", Icons.Default.Apps),
    TASKS("task_manager", "Tarefas", Icons.Default.Memory),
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
                    color = DrlObsidianCanvas
                ) {
                    DrlRootAppNavigation()
                }
            }
        }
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
                userEmail = user.email ?: "Conta Google DRL Conectada"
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

    // ViewModel keyed by currentUserId and configured with custom firestore_database_id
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

    // Solicita POST_NOTIFICATIONS no Android 13+ para a notificação discreta do ForegroundService
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { /* Continua normalmente */ }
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

    var currentTab by rememberSaveable { mutableStateOf(DrlDestination.HOME) }
    var showWebDesktopPreview by rememberSaveable { mutableStateOf(false) }

    // BackHandler para retornar à aba Início quando estiver em abas secundárias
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
            DrlTopHeaderBar(
                userEmail = userEmail,
                isServerRunning = isServerRunning,
                activeDisplayCount = activeInstances.size,
                onOpenWebPreview = { showWebDesktopPreview = true },
                onNavigateSettings = { currentTab = DrlDestination.SETTINGS },
                onNavigateAbout = { currentTab = DrlDestination.ABOUT }
            )
        },
        bottomBar = {
            if (!isExpandedScreen) {
                NavigationBar(
                    containerColor = DrlSurfaceCard,
                    tonalElevation = 8.dp,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    DrlDestination.entries.forEach { dest ->
                        val selected = currentTab == dest
                        NavigationBarItem(
                            selected = selected,
                            onClick = { currentTab = dest },
                            modifier = Modifier.testTag("nav_tab_${dest.routeId}"),
                            icon = {
                                if (dest == DrlDestination.TASKS && activeInstances.isNotEmpty()) {
                                    BadgedBox(
                                        badge = {
                                            Badge(
                                                containerColor = DrlElectricCyan,
                                                contentColor = Color(0xFF04141C)
                                            ) {
                                                Text("${activeInstances.size}")
                                            }
                                        }
                                    ) {
                                        Icon(dest.icon, contentDescription = dest.title)
                                    }
                                } else {
                                    Icon(dest.icon, contentDescription = dest.title)
                                }
                            },
                            label = {
                                Text(
                                    text = dest.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color(0xFF04141C),
                                selectedTextColor = DrlElectricCyan,
                                indicatorColor = DrlElectricCyan,
                                unselectedIconColor = DrlTextSecondary,
                                unselectedTextColor = DrlTextSecondary
                            )
                        )
                    }
                }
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
                // Banner flutuante de confirmação de ações
                AnimatedVisibility(visible = bannerMessage != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(DrlElectricCyan.copy(alpha = 0.16f))
                            .border(1.dp, DrlElectricCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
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
                            isServerRunning = isServerRunning,
                            telemetry = telemetry,
                            activeInstances = activeInstances,
                            whitelistedAppsState = whitelistedAppsState,
                            aiState = aiState,
                            onOpenEmbeddedWebPreview = { showWebDesktopPreview = true },
                            onNavigateToTaskManager = { currentTab = DrlDestination.TASKS }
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
                        DrlDestination.ABOUT -> AboutScreen()
                    }
                }
            }
        }
    }
}

@Composable
private fun DrlTopHeaderBar(
    userEmail: String,
    isServerRunning: Boolean,
    activeDisplayCount: Int,
    onOpenWebPreview: () -> Unit,
    onNavigateSettings: () -> Unit,
    onNavigateAbout: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(DrlSurfaceCard)
            .border(1.dp, DrlBorderSubtle)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            DrlVectorLogoBadge(size = 40.dp)
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = AppMetadata.OFFICIAL_NAME,
                        style = MaterialTheme.typography.titleMedium,
                        color = DrlElectricCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = userEmail,
                    style = MaterialTheme.typography.labelSmall,
                    color = DrlTextSecondary
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DrlStatusPill(
                label = if (isServerRunning) "ONLINE ($activeDisplayCount)" else "STANDBY",
                color = if (isServerRunning) DrlStatusOnline else DrlStatusWarning
            )

            IconButton(
                onClick = onOpenWebPreview,
                modifier = Modifier.testTag("header_web_desktop_button")
            ) {
                Icon(
                    imageVector = Icons.Default.DesktopWindows,
                    contentDescription = "Abrir Web Desktop Multi-Janela",
                    tint = DrlElectricCyan
                )
            }

            IconButton(
                onClick = onNavigateSettings,
                modifier = Modifier.testTag("header_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Configurações",
                    tint = DrlTextPrimary
                )
            }

            IconButton(
                onClick = onNavigateAbout,
                modifier = Modifier.testTag("header_about_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Sobre o DRL",
                    tint = DrlTextPrimary
                )
            }
        }
    }
}
