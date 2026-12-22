package com.gradproject.routery

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.gradproject.routery.ui.navigation.Screen
import com.gradproject.routery.ui.screens.*
import com.gradproject.routery.ui.theme.RouteryTheme
import com.gradproject.routery.viewmodel.RouterViewModel
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                RouteryTheme {
                    MedooApp()
                }
            }
        }
    }
}

@Composable
fun MedooApp(vm: RouterViewModel = viewModel()) {
    val state by vm.uiState.collectAsState()
    val updateState by vm.updateState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.onAppResumed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        vm.snackbarMessage.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    if (updateState.showUpdateDialog && updateState.availableUpdate != null) {
        UpdateDialog(
            updateState = updateState,
            onStartDownload = vm::startUpdateDownload,
            onCancelDownload = vm::cancelUpdateDownload,
            onInstallApk = vm::installDownloadedUpdate,
            onOpenInstallPermission = vm::openUnknownSourcesSettings,
            onDismiss = vm::dismissUpdateDialog
        )
    }

    if (!state.isLoggedIn) {
        Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
            Surface(modifier = Modifier.padding(padding)) {
                LoginScreen(
                    state = state,
                    updateState = updateState,
                    onGatewayChange = vm::updateGateway,
                    onUsernameChange = vm::updateUsername,
                    onPasswordChange = vm::updatePassword,
                    onVendorChange = vm::updateVendor,
                    onLogin = { vm.login(useDemoMode = false) },
                    onDemoLogin = { vm.login(useDemoMode = true) },
                    onCheckUpdates = { vm.checkForUpdates(silent = false) },
                    onSaveUpdateUrl = vm::saveUpdateUrl,
                    onShowUpdateDialog = vm::showUpdateDialog
                )
            }
        }
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                Screen.bottomItems.forEach { screen ->
                    NavigationBarItem(
                        selected = currentRoute == screen.route,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(Screen.Dashboard.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(screen.icon, contentDescription = screen.label) },
                        label = { Text(screen.label) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Dashboard.route,
            modifier = Modifier.padding(padding)
        ) {
            composable(Screen.Dashboard.route) {
                DashboardScreen(
                    state = state,
                    onRefresh = vm::refreshAll,
                    onNavigateDevices = { navController.navigate(Screen.Devices.route) }
                )
            }
            composable(Screen.Devices.route) {
                DevicesScreen(
                    state = state,
                    onToggleBlock = vm::toggleDeviceBlock,
                    onRenameDevice = vm::renameDevice
                )
            }
            composable(Screen.Wifi.route) {
                WifiSettingsScreen(
                    state = state,
                    onSaveWifi = vm::saveWifiConfig
                )
            }
            composable(Screen.Tools.route) {
                ToolsScreen(
                    state = state,
                    updateState = updateState,
                    onApplyDns = vm::applyDns,
                    onRunPing = vm::runPing,
                    onRunSpeedCheck = vm::runSpeedCheck,
                    onSaveUpdateUrl = vm::saveUpdateUrl,
                    onCheckUpdates = { url -> vm.checkForUpdates(silent = false, overrideUrl = url) },
                    onToggleAutoCheck = vm::setAutoCheckUpdates,
                    onShowUpdateDialog = vm::showUpdateDialog,
                    onReboot = vm::rebootRouter,
                    onLogout = vm::logout
                )
            }
        }
    }
}
