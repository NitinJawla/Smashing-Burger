package com.example.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SystemUpdate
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
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.BrandTopHeader
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.PosScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.GlassBackdropBrush
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassInkPrimary
import com.example.ui.theme.GlassSurfaceStrong
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SmashingAmber
import com.example.ui.theme.SmashingAmberInk
import com.example.ui.theme.SmashingAmberSoft
import com.example.ui.theme.SmashingBlue
import com.example.ui.theme.SmashingBlueSoft
import com.example.ui.theme.SmashingPurple
import com.example.ui.theme.SmashingRed
import com.example.ui.viewmodel.AppMode
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val subtitle: String,
    val testTag: String
) {
    POS("POS", Icons.Rounded.PointOfSale, Icons.Outlined.PointOfSale, "Vivek Vihar • 100% Veg • GST 5%", "nav_pos"),
    EXPENSES("Spend", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong, "Expenses, Salaries & Team", "nav_expenses"),
    ATTENDANCE("Attend", Icons.Rounded.EventAvailable, Icons.Outlined.EventAvailable, "Staff Check-In, Hours & Absents", "nav_attendance"),
    DASHBOARD("Stats", Icons.Rounded.Analytics, Icons.Outlined.Analytics, "Live KPIs & Yearly Growth", "nav_dashboard"),
    SETTINGS("Setup", Icons.Rounded.Settings, Icons.Outlined.Settings, "Mode, Icon, Menu & Updates", "nav_settings")
}

@Composable
fun SmashingApp(
    viewModel: MainViewModel = viewModel()
) {
    val selectedMode by viewModel.selectedMode.collectAsStateWithLifecycle()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var currentTab by remember { mutableStateOf(AppTab.POS) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.setAppForeground(true)
                Lifecycle.Event.ON_STOP -> viewModel.setAppForeground(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        launch {
            viewModel.toasts.collect { msg ->
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(msg)
            }
        }
        launch {
            viewModel.undoableOrderToasts.collect { evt ->
                snackbarHostState.currentSnackbarData?.dismiss()
                val result = snackbarHostState.showSnackbar(
                    message = evt.message,
                    actionLabel = "UNDO",
                    duration = SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.restoreOrderState(
                        order = evt.order,
                        status = evt.previousStatus,
                        paymentMode = evt.previousPaymentMode
                    )
                }
            }
        }
    }

    val isTesting = selectedMode == AppMode.TESTING
    val isConnected = !isTesting && state.settings.appsScriptUrl.isNotBlank() && state.settings.lastSyncEpochMs > 0L
    val availableUpdate = state.availableUpdateRelease

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(GlassBackdropBrush)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    Surface(
                        color = GlassSurfaceStrong,
                        shadowElevation = 6.dp,
                        border = BorderStroke(0.5.dp, GlassBorder)
                    ) {
                        NavigationBar(
                            containerColor = Color.Transparent,
                            tonalElevation = 0.dp
                        ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            when {
                                                tab == AppTab.POS && state.cartTotalQty > 0 -> {
                                                    Badge(containerColor = SmashingAmber, contentColor = SmashingAmberInk) {
                                                        Text("${state.cartTotalQty}", fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                                tab == AppTab.POS && state.pendingOrdersCount > 0 -> {
                                                    Badge(containerColor = SmashingRed, contentColor = PureWhite) {
                                                        Text("${state.pendingOrdersCount}")
                                                    }
                                                }
                                                tab == AppTab.SETTINGS && availableUpdate != null -> {
                                                    Badge(containerColor = SmashingBlue, contentColor = PureWhite) {
                                                        Text("1")
                                                    }
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        softWrap = false,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                        )
                                    )
                                },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = SmashingAmberInk,
                                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        indicatorColor = SmashingAmberSoft
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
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
                    Surface(
                        color = GlassSurfaceStrong,
                        border = BorderStroke(0.5.dp, GlassBorder)
                    ) {
                        NavigationRail(
                            containerColor = Color.Transparent,
                            modifier = Modifier.windowInsetsPadding(WindowInsets(0, 0, 0, 0))
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = SmashingAmberInk,
                                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        indicatorColor = SmashingAmberSoft
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    BrandTopHeader(
                        title = if (currentTab == AppTab.POS) "Smashing Burger" else currentTab.label,
                        subtitle = if (isTesting) "TESTING SANDBOX • Isolated Data" else currentTab.subtitle,
                        isSheetConnected = isConnected,
                        pendingSyncCount = state.pendingSyncCount,
                        isSyncing = state.isSyncing,
                        onSyncClick = {
                            if (isTesting) {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Testing Sandbox active — Google Sheets sync is blocked.")
                                }
                            } else if (state.settings.appsScriptUrl.isBlank()) {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Database sync URL not locked yet by admin.")
                                }
                            } else {
                                viewModel.syncAllNow()
                            }
                        }
                    )

                    // Prominent Testing Sandbox Banner (Zero impact on Google Sheets or Live DB)
                    AnimatedVisibility(visible = isTesting) {
                        Surface(
                            color = SmashingPurple,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        Icons.Rounded.Science,
                                        contentDescription = null,
                                        tint = PureWhite,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "TESTING MODE • Google Sheets protected",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = PureWhite
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = PureWhite.copy(alpha = 0.2f),
                                    modifier = Modifier
                                        .clickable { viewModel.enterEnvironment(AppMode.LIVE) }
                                        .testTag("switch_mode_banner_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Rounded.SwapHoriz,
                                            contentDescription = "Switch to Live app",
                                            tint = PureWhite,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            "Go Live",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = PureWhite
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // High-contrast Update Available Banner when newer GitHub APK is detected
                    AnimatedVisibility(visible = availableUpdate != null && currentTab != AppTab.SETTINGS) {
                        availableUpdate?.let { rel ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SmashingBlueSoft,
                                border = BorderStroke(1.dp, SmashingBlue.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .clickable { currentTab = AppTab.SETTINGS }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = SmashingBlue, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "New ${if (rel.isPrerelease) "Testing" else "Live"} update: ${rel.tagName}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = SmashingBlue
                                        )
                                    }
                                    Text(
                                        text = "Install →",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = SmashingBlue
                                    )
                                }
                            }
                        }
                    }

                    Crossfade(targetState = currentTab, label = "tab_switch", modifier = Modifier.weight(1f)) { tab ->
                        when (tab) {
                            AppTab.POS -> PosScreen(state = state, viewModel = viewModel)
                            AppTab.EXPENSES -> ExpensesScreen(state = state, viewModel = viewModel)
                            AppTab.ATTENDANCE -> AttendanceScreen(state = state, viewModel = viewModel)
                            AppTab.DASHBOARD -> DashboardScreen(state = state, viewModel = viewModel)
                            AppTab.SETTINGS -> SettingsScreen(
                                state = state,
                                viewModel = viewModel,
                                onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                            )
                        }
                    }
                }
            }
        }

        // Top-aligned frosted glass toast/snackbar so bottom controls stay completely unobstructed
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                )
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .widthIn(max = 520.dp)
                .testTag("top_snackbar_host")
        ) { data ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = GlassSurfaceStrong,
                shadowElevation = 8.dp,
                border = BorderStroke(1.2.dp, SmashingAmber),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = data.visuals.message,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = GlassInkPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    data.visuals.actionLabel?.let { actionLabel ->
                        TextButton(
                            onClick = { data.performAction() },
                            modifier = Modifier.testTag("top_snackbar_action")
                        ) {
                            Text(
                                text = actionLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = SmashingBlue
                            )
                        }
                    }
                    IconButton(
                        onClick = { data.dismiss() },
                        modifier = Modifier.testTag("top_snackbar_dismiss")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss message",
                            tint = GlassInkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
