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
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.BluetoothSearching
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.graphics.Color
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
import com.example.ui.components.CyberAmoledBackground
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AudioControlsScreen
import com.example.ui.screens.BatteryMonitorScreen
import com.example.ui.screens.ConnectedDeviceScreen
import com.example.ui.screens.DeviceLibraryScreen
import com.example.ui.screens.DeviceScannerScreen
import com.example.ui.screens.DiagnosticsScreen
import com.example.ui.screens.EqualizerScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CyberAmoledSurface
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.ERDControlTheme
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonCyan

object ErdRoutes {
    const val HOME = "home_dashboard"
    const val SCANNER = "device_scanner"
    const val CONNECTED = "connected_device"
    const val AUDIO = "universal_audio_controls"
    const val BATTERY = "battery_monitor"
    const val EQUALIZER = "equalizer"
    const val DIAGNOSTICS = "device_diagnostics"
    const val LIBRARY = "device_library"
    const val SETTINGS = "settings"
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
    TopNavItem(ErdRoutes.HOME, "Hub", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_home"),
    TopNavItem(ErdRoutes.SCANNER, "Scan", Icons.Rounded.BluetoothSearching, Icons.Outlined.BluetoothSearching, "nav_scanner"),
    TopNavItem(ErdRoutes.AUDIO, "Audio", Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq, "nav_audio"),
    TopNavItem(ErdRoutes.BATTERY, "Battery", Icons.Rounded.BatteryStd, Icons.Outlined.BatteryStd, "nav_battery"),
    TopNavItem(ErdRoutes.SETTINGS, "Config", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
)

class MainActivity : ComponentActivity() {

    private val viewModel: ErdControlViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ERDControlTheme {
                ErdControlApp(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshState()
    }
}

@Composable
fun ErdControlApp(viewModel: ErdControlViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ErdRoutes.HOME

    val snackbarHostState = remember { SnackbarHostState() }

    val devices by viewModel.devices.collectAsStateWithLifecycle()
    val selectedDevice by viewModel.selectedDevice.collectAsStateWithLifecycle()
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
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val scannerCatFilter by viewModel.scannerCategoryFilter.collectAsStateWithLifecycle()
    val libraryQuery by viewModel.librarySearchQuery.collectAsStateWithLifecycle()
    val libraryFavOnly by viewModel.libraryFavoritesOnly.collectAsStateWithLifecycle()
    val toastMsg by viewModel.userToastMessage.collectAsStateWithLifecycle()

    LaunchedEffect(toastMsg) {
        toastMsg?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeToast()
        }
    }

    val context = androidx.compose.ui.platform.LocalContext.current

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

    val requestAllPermissions: () -> Unit = {
        val perms = buildList {
            addAll(BluetoothPermissions.requiredRuntimePermissions())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
        permissionsLauncher.launch(perms)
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

    val connectedSpotlight = devices.firstOrNull { it.isConnected }

    CyberAmoledBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp

            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = CyberAmoledSurface.copy(alpha = 0.96f),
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
                                        selectedIconColor = NeonCyan,
                                        selectedTextColor = NeonCyan,
                                        indicatorColor = ElectricPurple.copy(alpha = 0.25f),
                                        unselectedIconColor = CyberTextMuted,
                                        unselectedTextColor = CyberTextMuted
                                    ),
                                    modifier = Modifier.testTag(item.testTag)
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
                    if (useRail) {
                        NavigationRail(
                            containerColor = CyberAmoledSurface.copy(alpha = 0.96f),
                            modifier = Modifier
                                .fillMaxHeight()
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .background(CyberAmoledSurface)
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
                                        selectedIconColor = NeonCyan,
                                        selectedTextColor = NeonCyan,
                                        indicatorColor = ElectricPurple.copy(alpha = 0.25f),
                                        unselectedIconColor = CyberTextMuted,
                                        unselectedTextColor = CyberTextMuted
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
                                    connectedDevice = connectedSpotlight,
                                    mediaState = mediaState,
                                    hasPermissions = hasPermissions,
                                    isBluetoothAvailable = isBtAvailable,
                                    isBluetoothEnabled = isBtEnabled,
                                    isScanning = isScanning,
                                    compactHud = settings.compactHudMode,
                                    statusMessage = statusMessage,
                                    onRequestPermissions = requestAllPermissions,
                                    onEnableBluetooth = requestEnableBluetooth,
                                    onRefresh = { viewModel.refreshState() },
                                    onOpenScanner = { navigateTop(ErdRoutes.SCANNER) },
                                    onOpenConnected = { addr ->
                                        viewModel.selectDevice(addr)
                                        navController.navigate(ErdRoutes.CONNECTED)
                                    },
                                    onOpenDiagnostics = { addr ->
                                        if (addr.isNotBlank()) viewModel.selectDevice(addr)
                                        navController.navigate(ErdRoutes.DIAGNOSTICS)
                                    },
                                    onOpenEqualizer = { navController.navigate(ErdRoutes.EQUALIZER) },
                                    onOpenLibrary = { navController.navigate(ErdRoutes.LIBRARY) },
                                    onOpenSettings = { navigateTop(ErdRoutes.SETTINGS) },
                                    onOpenAbout = { navController.navigate(ErdRoutes.ABOUT) },
                                    onOpenBattery = { navigateTop(ErdRoutes.BATTERY) },
                                    onConnectToggle = { dev ->
                                        if (dev.isConnected) viewModel.disconnectOrManage(dev.address)
                                        else viewModel.connectOrManage(dev.address)
                                    },
                                    onToggleFavorite = { viewModel.toggleFavorite(it) }
                                )
                            }

                            composable(ErdRoutes.SCANNER) {
                                DeviceScannerScreen(
                                    devices = devices,
                                    scanMode = scanMode,
                                    isScanning = isScanning,
                                    selectedCategory = scannerCatFilter,
                                    hasPermissions = hasPermissions,
                                    isBluetoothAvailable = isBtAvailable,
                                    isBluetoothEnabled = isBtEnabled,
                                    statusMessage = statusMessage,
                                    onSetScanMode = { viewModel.setScanMode(it) },
                                    onToggleScan = { viewModel.toggleScan() },
                                    onSelectCategory = { viewModel.setScannerCategoryFilter(it) },
                                    onRequestPermissions = requestAllPermissions,
                                    onEnableBluetooth = requestEnableBluetooth,
                                    onOpenDevice = { addr ->
                                        viewModel.selectDevice(addr)
                                        navController.navigate(ErdRoutes.CONNECTED)
                                    },
                                    onInspectGatt = { addr ->
                                        viewModel.inspectGatt(addr)
                                        navController.navigate(ErdRoutes.DIAGNOSTICS)
                                    },
                                    onConnectToggle = { dev ->
                                        if (dev.isConnected) viewModel.disconnectOrManage(dev.address)
                                        else viewModel.connectOrManage(dev.address)
                                    },
                                    onToggleFavorite = { viewModel.toggleFavorite(it) }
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

                            composable(ErdRoutes.AUDIO) {
                                AudioControlsScreen(
                                    mediaState = mediaState,
                                    connectedDevice = connectedSpotlight,
                                    onPlayPause = { viewModel.playPause() },
                                    onNext = { viewModel.nextTrack() },
                                    onPrevious = { viewModel.previousTrack() },
                                    onVolumeUp = { viewModel.volumeUp() },
                                    onVolumeDown = { viewModel.volumeDown() },
                                    onSetVolume = { viewModel.setVolume(it) },
                                    onToggleMute = { viewModel.toggleMute() },
                                    onOpenOutputSwitcher = { viewModel.openAudioOutputSwitcher() },
                                    onOpenEqualizer = { navController.navigate(ErdRoutes.EQUALIZER) }
                                )
                            }

                            composable(ErdRoutes.BATTERY) {
                                BatteryMonitorScreen(
                                    devices = devices,
                                    selectedDevice = selectedDevice,
                                    history = batteryHistory,
                                    settings = settings,
                                    onSelectDevice = { viewModel.selectDevice(it) },
                                    onSetThreshold = { viewModel.setLowBatteryThreshold(it) },
                                    onToggleNotifications = { viewModel.setLowBatteryNotifications(it) },
                                    onClearHistory = { viewModel.clearBatteryHistory() }
                                )
                            }

                            composable(ErdRoutes.EQUALIZER) {
                                EqualizerScreen(
                                    eqState = eqState,
                                    presets = eqPresets,
                                    onBack = { navController.popBackStack() },
                                    onToggleEnabled = { viewModel.toggleEq(it) },
                                    onBandChange = { idx, level -> viewModel.setEqBand(idx, level) },
                                    onBassBoostChange = { viewModel.setBassBoost(it) },
                                    onVirtualizerChange = { viewModel.setVirtualizer(it) },
                                    onApplyPreset = { viewModel.applyEqPreset(it) },
                                    onSaveCustomPreset = { viewModel.saveCustomPreset(it) },
                                    onDeleteCustomPreset = { viewModel.deleteCustomPreset(it) }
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
                                    permissionSummary = remember(hasPermissions, currentRoute) {
                                        viewModel.getPermissionSummary()
                                    },
                                    onBack = { navigateTop(ErdRoutes.HOME) },
                                    onSetLowBatteryThreshold = { viewModel.setLowBatteryThreshold(it) },
                                    onSetLowBatteryNotifs = { viewModel.setLowBatteryNotifications(it) },
                                    onSetAutoGattInspect = { viewModel.setAutoGattInspect(it) },
                                    onSetClassicScanDuration = { viewModel.setClassicScanDuration(it) },
                                    onSetShowUnsupported = { viewModel.setShowUnsupportedFeatures(it) },
                                    onSetCompactHud = { viewModel.setCompactHudMode(it) },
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
}
