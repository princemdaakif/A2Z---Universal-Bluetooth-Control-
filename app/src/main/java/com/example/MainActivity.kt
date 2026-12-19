package com.example

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DevicesOther
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.bluetooth.BluetoothPermissions
import com.example.ui.ErdControlViewModel
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AudioControlsScreen
import com.example.ui.screens.BatteryMonitorScreen
import com.example.ui.screens.ConnectedDeviceScreen
import com.example.ui.screens.DeviceLibraryScreen
import com.example.ui.screens.DeviceScannerScreen
import com.example.ui.screens.DiagnosticsScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.SettingsScreen
import com.example.service.LiveAudioStateBridge
import com.example.ui.theme.A2ZAudioTheme
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealDim
import com.example.ui.theme.MatteBackground
import com.example.ui.theme.MatteDivider
import com.example.ui.theme.MatteSurfaceNav
import com.example.ui.theme.TextMuted

object ErdRoutes {
    const val HOME = "home_dashboard"
    const val DEVICES = "devices"
    const val AUDIO = "audio"
    const val SETTINGS = "settings"
    const val CONNECTED = "connected_device"
    const val BATTERY = "battery_monitor"
    const val DIAGNOSTICS = "device_diagnostics"
    const val LIBRARY = "device_library"
    const val ABOUT = "about"
}

private data class TopNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topNavItems = listOf(
    TopNavItem(ErdRoutes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    TopNavItem(ErdRoutes.DEVICES, "Devices", Icons.Rounded.DevicesOther, Icons.Outlined.DevicesOther, "nav_devices"),
    TopNavItem(ErdRoutes.AUDIO, "Audio", Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq, "nav_audio"),
    TopNavItem(ErdRoutes.SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
)

class MainActivity : ComponentActivity() {

    private val viewModel: ErdControlViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val initialTab = intent?.getStringExtra(LiveAudioStateBridge.EXTRA_OPEN_TAB)
        setContent {
            A2ZAudioTheme {
                ErdControlApp(viewModel = viewModel, initialTabExtra = initialTab)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshState()
    }
}

@Composable
fun ErdControlApp(viewModel: ErdControlViewModel, initialTabExtra: String? = null) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ErdRoutes.HOME

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(initialTabExtra) {
        if (initialTabExtra == "audio") {
            navController.navigate(ErdRoutes.AUDIO) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val devices by viewModel.devices.collectAsStateWithLifecycle()
    val selectedDevice by viewModel.selectedDevice.collectAsStateWithLifecycle()
    val selectedAddress by viewModel.selectedDeviceAddress.collectAsStateWithLifecycle()
    val mediaState by viewModel.mediaState.collectAsStateWithLifecycle()
    val eqState by viewModel.eqState.collectAsStateWithLifecycle()
    val eqPresets by viewModel.eqPresets.collectAsStateWithLifecycle()
    val batteryHistory by viewModel.batteryHistory.collectAsStateWithLifecycle()
    val capabilityRecords by viewModel.capabilityRecords.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val hasPermissions by viewModel.hasBtPermissions.collectAsStateWithLifecycle()
    val isBtAvailable by viewModel.isBluetoothAvailable.collectAsStateWithLifecycle()
    val isBtEnabled by viewModel.isBluetoothEnabled.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val isInspectingGatt by viewModel.isInspectingGatt.collectAsStateWithLifecycle()
    val scanMode by viewModel.scanMode.collectAsStateWithLifecycle()
    val libraryQuery by viewModel.librarySearchQuery.collectAsStateWithLifecycle()
    val libraryFavOnly by viewModel.libraryFavoritesOnly.collectAsStateWithLifecycle()
    val toastMsg by viewModel.userToastMessage.collectAsStateWithLifecycle()

    LaunchedEffect(toastMsg) {
        toastMsg?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeToast()
        }
    }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.onPermissionsResult()
    }

    val enableBtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshState()
    }

    val recordAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.onPermissionsResult()
    }

    val requestAllPermissions: () -> Unit = {
        val perms = buildList {
            addAll(BluetoothPermissions.requiredRuntimePermissions())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
            add(Manifest.permission.RECORD_AUDIO)
        }.toTypedArray()
        permissionsLauncher.launch(perms)
    }

    val requestRecordAudio: () -> Unit = {
        recordAudioLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    val requestEnableBluetooth: () -> Unit = {
        try {
            enableBtLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
        } catch (_: SecurityException) {
            requestAllPermissions()
        } catch (_: Exception) {
            viewModel.openBluetoothSettings()
        }
    }

    val navigateTop: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val activeDevice = selectedDevice ?: devices.firstOrNull { it.isConnected }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBackground)
    ) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = MatteBackground,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    Box {
                        NavigationBar(
                            containerColor = MatteSurfaceNav,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            topNavItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTop(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = AccentTeal,
                                        selectedTextColor = AccentTeal,
                                        indicatorColor = AccentTealDim,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted
                                    ),
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                        HorizontalDivider(color = MatteDivider, thickness = 1.dp)
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MatteSurfaceNav,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        topNavItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTop(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = AccentTeal,
                                    selectedTextColor = AccentTeal,
                                    indicatorColor = AccentTealDim,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ErdRoutes.HOME,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp)
                    ) {
                        composable(ErdRoutes.HOME) {
                            HomeDashboardScreen(
                                devices = devices,
                                activeDevice = activeDevice,
                                mediaState = mediaState,
                                eqState = eqState,
                                hasPermissions = hasPermissions,
                                isBluetoothAvailable = isBtAvailable,
                                isBluetoothEnabled = isBtEnabled,
                                onRequestPermissions = requestAllPermissions,
                                onEnableBluetooth = requestEnableBluetooth,
                                onRefresh = { viewModel.refreshState() },
                                onOpenDevices = { navigateTop(ErdRoutes.DEVICES) },
                                onOpenAudio = { navigateTop(ErdRoutes.AUDIO) },
                                onOpenDiagnostics = { addr ->
                                    if (addr.isNotBlank()) viewModel.selectDevice(addr)
                                    navController.navigate(ErdRoutes.DIAGNOSTICS)
                                },
                                onOpenBattery = { navController.navigate(ErdRoutes.BATTERY) },
                                onConnectToggle = { dev ->
                                    if (dev.isConnected) viewModel.disconnectOrManage(dev.address)
                                    else viewModel.connectOrManage(dev.address)
                                }
                            )
                        }

                        composable(ErdRoutes.DEVICES) {
                            DeviceScannerScreen(
                                devices = devices,
                                activeDeviceAddress = selectedAddress ?: activeDevice?.address,
                                scanMode = scanMode,
                                isScanning = isScanning,
                                hasPermissions = hasPermissions,
                                isBluetoothAvailable = isBtAvailable,
                                isBluetoothEnabled = isBtEnabled,
                                onSetScanMode = { viewModel.setScanMode(it) },
                                onToggleScan = { viewModel.toggleScan() },
                                onRequestPermissions = requestAllPermissions,
                                onEnableBluetooth = requestEnableBluetooth,
                                onSetActive = { viewModel.selectDevice(it) },
                                onRenameAlias = { addr, alias, notes ->
                                    viewModel.updateDeviceMetadata(addr, alias, notes)
                                },
                                onInspectDiagnostics = { addr ->
                                    viewModel.selectDevice(addr)
                                    navController.navigate(ErdRoutes.DIAGNOSTICS)
                                },
                                onOpenSystemBtSettings = { viewModel.openBluetoothSettings() },
                                onConnectToggle = { dev ->
                                    if (dev.isConnected) viewModel.disconnectOrManage(dev.address)
                                    else viewModel.connectOrManage(dev.address)
                                },
                                onToggleFavorite = { viewModel.toggleFavorite(it) }
                            )
                        }

                        composable(ErdRoutes.AUDIO) {
                            AudioControlsScreen(
                                mediaState = mediaState,
                                eqState = eqState,
                                presets = eqPresets,
                                activeDevice = activeDevice,
                                onNoiseModeChange = { viewModel.setNoiseControlMode(it) },
                                onRunAudioCheck = { viewModel.runAudioAndAncCheck() },
                                onRequestMicPermission = requestRecordAudio,
                                onToggleEq = { viewModel.toggleEq(it) },
                                onBandChange = { idx, level -> viewModel.setEqBand(idx, level) },
                                onApplyPreset = { viewModel.applyEqPreset(it) },
                                onSaveCustomPreset = { viewModel.saveCustomPreset(it) },
                                onDeleteCustomPreset = { viewModel.deleteCustomPreset(it) },
                                onBassBoostChange = { viewModel.setBassBoost(it) },
                                onVirtualizerChange = { viewModel.setVirtualizer(it) },
                                onVolumeBoostToggle = { viewModel.setVolumeBoostEnabled(it) },
                                onVolumeBoostGainChange = { viewModel.setVolumeBoostGain(it) },
                                onLowLatencyToggle = { viewModel.setLowLatencyEnabled(it) },
                                onMicNsToggle = { viewModel.setMicNoiseSuppressionEnabled(it) },
                                onLrBalanceChange = { viewModel.setLrBalance(it) },
                                onPlayPause = { viewModel.playPause() },
                                onNext = { viewModel.nextTrack() },
                                onPrevious = { viewModel.previousTrack() },
                                onSetVolume = { viewModel.setVolume(it) },
                                onToggleMute = { viewModel.toggleMute() },
                                onOpenOutputSwitcher = { viewModel.openAudioOutputSwitcher() }
                            )
                        }

                        composable(ErdRoutes.CONNECTED) {
                            ConnectedDeviceScreen(
                                device = selectedDevice,
                                isInspectingGatt = isInspectingGatt,
                                showUnsupportedFeatures = settings.showUnsupportedFeatures,
                                onBack = { navController.popBackStack() },
                                onConnectToggle = { dev ->
                                    if (dev.isConnected) viewModel.disconnectOrManage(dev.address)
                                    else viewModel.connectOrManage(dev.address)
                                },
                                onInspectGatt = { viewModel.inspectGatt(it) },
                                onOpenAudioControls = { navigateTop(ErdRoutes.AUDIO) },
                                onOpenSystemBtSettings = { viewModel.openBluetoothSettings() }
                            )
                        }

                        composable(ErdRoutes.BATTERY) {
                            BatteryMonitorScreen(
                                devices = devices,
                                selectedDevice = selectedDevice,
                                history = batteryHistory,
                                settings = settings,
                                onBack = { navController.popBackStack() },
                                onSelectDevice = { viewModel.selectDevice(it) },
                                onSetThreshold = { viewModel.setLowBatteryThreshold(it) },
                                onToggleNotifications = { viewModel.setLowBatteryNotifications(it) },
                                onClearHistory = { viewModel.clearBatteryHistory() }
                            )
                        }

                        composable(ErdRoutes.DIAGNOSTICS) {
                            DiagnosticsScreen(
                                device = selectedDevice,
                                isInspectingGatt = isInspectingGatt,
                                onBack = { navController.popBackStack() },
                                onRunGattInspection = { viewModel.inspectGatt(it) },
                                onExportTxt = { viewModel.exportDiagnosticReport(it, asJson = false) },
                                onExportJson = { viewModel.exportDiagnosticReport(it, asJson = true) }
                            )
                        }

                        composable(ErdRoutes.LIBRARY) {
                            DeviceLibraryScreen(
                                devices = devices,
                                capabilityRecords = capabilityRecords,
                                searchQuery = libraryQuery,
                                favoritesOnly = libraryFavOnly,
                                onBack = { navController.popBackStack() },
                                onSearchChange = { viewModel.setLibrarySearchQuery(it) },
                                onToggleFavoritesOnly = { viewModel.toggleLibraryFavoritesOnly() },
                                onOpenDevice = { addr ->
                                    viewModel.selectDevice(addr)
                                    navController.navigate(ErdRoutes.CONNECTED)
                                },
                                onUpdateMetadata = { addr, alias, notes ->
                                    viewModel.updateDeviceMetadata(addr, alias, notes)
                                },
                                onDeleteDevice = { viewModel.deleteDevice(it) }
                            )
                        }

                        composable(ErdRoutes.SETTINGS) {
                            SettingsScreen(
                                settings = settings,
                                permissionSummary = remember(hasPermissions, currentRoute, eqState.hasRecordAudioPermission) {
                                    viewModel.getPermissionSummary()
                                },
                                onOpenDiagnostics = { navController.navigate(ErdRoutes.DIAGNOSTICS) },
                                onOpenLibrary = { navController.navigate(ErdRoutes.LIBRARY) },
                                onOpenBattery = { navController.navigate(ErdRoutes.BATTERY) },
                                onOpenAbout = { navController.navigate(ErdRoutes.ABOUT) },
                                onSetLowBatteryThreshold = { viewModel.setLowBatteryThreshold(it) },
                                onSetLowBatteryNotifs = { viewModel.setLowBatteryNotifications(it) },
                                onSetLiveStatusNotif = { viewModel.setLiveStatusNotificationEnabled(it) },
                                onSetLiveNotifStyle = { viewModel.setLiveNotificationStyle(it) },
                                onSetAutoHideOnDisconnect = { viewModel.setAutoHideNotificationOnDisconnect(it) },
                                onSetAutoGattInspect = { viewModel.setAutoGattInspect(it) },
                                onSetClassicScanDuration = { viewModel.setClassicScanDuration(it) },
                                onSetShowUnsupported = { viewModel.setShowUnsupportedFeatures(it) },
                                onSetHaptics = { viewModel.setHapticFeedback(it) },
                                onRequestPermissions = requestAllPermissions,
                                onClearBatteryHistory = { viewModel.clearBatteryHistory() },
                                onClearDeviceHistory = { viewModel.clearDeviceHistory() }
                            )
                        }

                        composable(ErdRoutes.ABOUT) {
                            AboutScreen(
                                plugins = remember { viewModel.getLoadedPlugins() },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
