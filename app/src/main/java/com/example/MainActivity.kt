package com.example

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.VpnConnectionStatus
import com.example.model.VpnServer
import com.example.ui.VpnViewModel
import com.example.ui.components.TurboBottomNavBar
import com.example.ui.components.TurboNavigationRail
import com.example.ui.components.VpnTab
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ServersScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.theme.MidnightBgBottom
import com.example.ui.theme.MidnightBgMid
import com.example.ui.theme.MidnightBgTop
import com.example.ui.theme.TurboShieldTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            TurboShieldTheme {
                TurboShieldAppRoot()
            }
        }
    }
}

@Composable
private fun TurboShieldAppRoot(
    viewModel: VpnViewModel = viewModel()
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var currentTab by rememberSaveable { mutableStateOf(VpnTab.HOME) }
    var pendingServerToConnect by remember { mutableStateOf<VpnServer?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusBannerMessage) {
        val msg = state.statusBannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBannerMessage()
        }
    }

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val target = pendingServerToConnect
            pendingServerToConnect = null
            if (target != null) {
                viewModel.selectServer(target, connectImmediately = true)
            } else {
                viewModel.connectSelectedServer()
            }
        } else {
            pendingServerToConnect = null
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Proceed to VPN consent check regardless of notification permission
        val prepareIntent = VpnService.prepare(context)
        if (prepareIntent != null) {
            vpnPermissionLauncher.launch(prepareIntent)
        } else {
            val target = pendingServerToConnect
            pendingServerToConnect = null
            if (target != null) {
                viewModel.selectServer(target, connectImmediately = true)
            } else {
                viewModel.toggleConnection()
            }
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importConfigFromUri(uri)
        }
    }

    fun requestConnectFlow(serverOverride: VpnServer? = null) {
        val status = state.engine.status
        if (serverOverride == null &&
            (status == VpnConnectionStatus.CONNECTED || status == VpnConnectionStatus.CONNECTING)
        ) {
            viewModel.toggleConnection()
            return
        }

        pendingServerToConnect = serverOverride

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }

        val prepareIntent = VpnService.prepare(context)
        if (prepareIntent != null) {
            vpnPermissionLauncher.launch(prepareIntent)
        } else {
            pendingServerToConnect = null
            if (serverOverride != null) {
                viewModel.selectServer(serverOverride, connectImmediately = true)
            } else {
                viewModel.toggleConnection()
            }
        }
    }

    if (currentTab != VpnTab.HOME) {
        BackHandler {
            currentTab = VpnTab.HOME
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(MidnightBgTop, MidnightBgMid, MidnightBgBottom)
                )
            )
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        TurboBottomNavBar(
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
                        .statusBarsPadding()
                ) {
                    if (useRail) {
                        TurboNavigationRail(
                            currentTab = currentTab,
                            onSelectTab = { currentTab = it }
                        )
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (currentTab) {
                            VpnTab.HOME -> HomeScreen(
                                state = state,
                                onPowerClick = { requestConnectFlow() },
                                onOpenServers = { currentTab = VpnTab.SERVERS },
                                onOpenTools = { currentTab = VpnTab.TOOLS },
                                onImportProfile = { filePickerLauncher.launch(arrayOf("*/*")) },
                                onRefreshIp = { viewModel.refreshPublicIp(captureBaseline = false) }
                            )
                            VpnTab.SERVERS -> ServersScreen(
                                state = state,
                                onSearchChange = viewModel::updateSearchQuery,
                                onSelectCountry = viewModel::selectCountryFilter,
                                onSelectSort = viewModel::selectSortOption,
                                onRefreshServers = { viewModel.refreshServers(forceRefresh = true) },
                                onPingTopServers = viewModel::pingTopServers,
                                onPingSingleServer = viewModel::pingSingleServer,
                                onSelectAndConnect = { server ->
                                    currentTab = VpnTab.HOME
                                    requestConnectFlow(serverOverride = server)
                                },
                                onDeleteCustom = viewModel::deleteCustomServer,
                                onImportProfile = { filePickerLauncher.launch(arrayOf("*/*")) }
                            )
                            VpnTab.STATS -> StatsScreen(
                                state = state,
                                onRefreshIp = { viewModel.refreshPublicIp(captureBaseline = false) }
                            )
                            VpnTab.TOOLS -> ToolsScreen(
                                state = state,
                                onSelectDns = viewModel::setDnsPreset,
                                onToggleAutoReconnect = viewModel::setAutoReconnect,
                                onToggleBypassLan = viewModel::setBypassLan,
                                onLoadApps = viewModel::loadInstalledApps,
                                onToggleBypassApp = viewModel::toggleBypassedApp,
                                onImportProfile = { filePickerLauncher.launch(arrayOf("*/*")) }
                            )
                        }
                    }
                }
            }
        }
    }
}
