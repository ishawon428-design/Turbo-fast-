package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.notification.NotificationHelper
import com.example.ui.screens.AlertsAndMatrixScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DeviceDiagnosticsScreen
import com.example.ui.screens.DualCellLabScreen
import com.example.ui.screens.HealthCenterScreen
import com.example.ui.screens.OptimizeScreen
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CyanGlowSoft
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.UltraChargeTheme
import com.example.ui.viewmodel.UltraChargeViewModel

enum class AppTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("dashboard", "Charge", Icons.Rounded.Bolt, Icons.Outlined.Bolt),
    OPTIMIZE("optimize", "Turbo", Icons.Rounded.Speed, Icons.Outlined.Speed),
    LAB("lab", "Lab", Icons.Rounded.Science, Icons.Outlined.Science),
    HEALTH("health", "Health", Icons.Rounded.Favorite, Icons.Outlined.FavoriteBorder),
    STATUS("status", "Alerts", Icons.Rounded.Notifications, Icons.Outlined.Notifications)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            UltraChargeTheme {
                UltraChargeRoot()
            }
        }
    }
}

@Composable
private fun UltraChargeRoot(
    viewModel: UltraChargeViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
    var currentTab by rememberSaveable { mutableStateOf(AppTab.DASHBOARD) }
    var showDiagnostics by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.emitBanner("Notifications enabled")
        } else {
            viewModel.emitBanner("Notifications denied — alarms won't display")
        }
    }

    val requestNotificationsIfNeeded: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Lifecycle-aware polling: conserve battery when app moves to background and FGS is off
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.startForegroundMonitorPolling()
                Lifecycle.Event.ON_PAUSE -> viewModel.stopForegroundMonitorPollingIfServiceDisabled()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearBanner()
    }

    // Return from Diagnostics or secondary tabs when pressing back
    BackHandler(enabled = showDiagnostics || currentTab != AppTab.DASHBOARD) {
        if (showDiagnostics) {
            showDiagnostics = false
        } else {
            currentTab = AppTab.DASHBOARD
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = AmoledBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = ObsidianCardElevated,
                        contentColor = TextPrimary,
                        actionColor = ElectricCyan
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = ObsidianBase,
                        tonalElevation = 0.dp
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                modifier = Modifier.testTag("nav_${tab.route}"),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = CyanGlowSoft,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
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
                if (useRail) {
                    NavigationRail(
                        containerColor = ObsidianBase,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets(0, 0, 0, 0))
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                modifier = Modifier.testTag("rail_${tab.route}"),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = CyanGlowSoft,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(Color.Black)
                ) {
                    if (showDiagnostics) {
                        DeviceDiagnosticsScreen(
                            state = uiState,
                            onBack = { showDiagnostics = false },
                            onRefresh = viewModel::refreshNow,
                            onNotify = viewModel::emitBanner
                        )
                    } else {
                        when (currentTab) {
                            AppTab.DASHBOARD -> DashboardScreen(
                                state = uiState,
                                onRefresh = viewModel::refreshNow,
                                onToggleService = { enable ->
                                    if (enable) requestNotificationsIfNeeded()
                                    viewModel.toggleBackgroundService(enable)
                                },
                                onOpenTurbo = { currentTab = AppTab.OPTIMIZE },
                                onOpenLab = { currentTab = AppTab.LAB }
                            )

                            AppTab.OPTIMIZE -> OptimizeScreen(
                                state = uiState,
                                onSelectMode = viewModel::selectChargingMode,
                                onUpdatePreviewBrightness = viewModel::updatePreviewBrightness,
                                onApplySystemBrightness = viewModel::applySystemBrightness,
                                onApplyScreenTimeout = viewModel::applyScreenTimeout,
                                onRefreshSystemState = viewModel::refreshOptimizationState,
                                onRunTurboEngine = { apply -> viewModel.runTurboOptimization(apply) }
                            )

                            AppTab.LAB -> DualCellLabScreen(
                                state = uiState,
                                onOpenDiagnostics = { showDiagnostics = true }
                            )

                            AppTab.HEALTH -> HealthCenterScreen(
                                state = uiState,
                                onRecordSnapshot = viewModel::recordManualSnapshot,
                                onDeleteSession = viewModel::deleteSession,
                                onClearHistory = viewModel::clearAllHistory
                            )

                            AppTab.STATUS -> AlertsAndMatrixScreen(
                                state = uiState,
                                onToggleFullAlarm = viewModel::setFullChargeAlarm,
                                onTargetPercentChange = viewModel::setTargetChargePercent,
                                onToggleThermalAlert = viewModel::setThermalAlert,
                                onThermalThresholdChange = viewModel::setThermalThresholdC,
                                onToggleLiveNotification = viewModel::setLiveNotificationEnabled,
                                onToggleSound = viewModel::setCustomSoundEnabled,
                                onToggleAnimation = viewModel::setChargingAnimationEnabled,
                                onToggleCareReminder = viewModel::setBatteryCareReminderEnabled,
                                onRequestNotificationPermission = requestNotificationsIfNeeded,
                                onNotifyTestSent = viewModel::emitBanner,
                                onOpenDiagnostics = { showDiagnostics = true }
                            )
                        }
                    }
                }
            }
        }
    }
}
