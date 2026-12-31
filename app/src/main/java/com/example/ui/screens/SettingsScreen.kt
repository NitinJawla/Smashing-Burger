package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.AppConfig
import com.example.data.local.AddonOption
import com.example.data.local.MenuItemEntity
import com.example.data.remote.DownloadProgressState
import com.example.data.remote.GitHubReleaseInfo
import com.example.data.remote.UpdateChannel
import com.example.data.remote.UpdateCheckState
import com.example.ui.components.EntityImageThumbnail
import com.example.ui.components.ImagePickerField
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SmashingAmber
import com.example.ui.theme.SmashingAmberInk
import com.example.ui.theme.SmashingAmberSoft
import com.example.ui.theme.SmashingBlue
import com.example.ui.theme.SmashingBlueSoft
import com.example.ui.theme.SmashingGreen
import com.example.ui.theme.SmashingGreenSoft
import com.example.ui.theme.SmashingOrange
import com.example.ui.theme.SmashingOrangeSoft
import com.example.ui.theme.SmashingPurple
import com.example.ui.theme.SmashingPurpleSoft
import com.example.ui.theme.SmashingRed
import com.example.ui.theme.SmashingRedSoft
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.MainViewModel
import com.example.util.AppIconOption
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: MainUiState,
    viewModel: MainViewModel,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var labourInput by remember(state.settings.monthlyLabourBudget) {
        mutableStateOf(state.settings.monthlyLabourBudget.toInt().toString())
    }
    var showMenuEditor by remember { mutableStateOf(false) }
    var menuEditorTab by remember { mutableStateOf("ITEMS") }
    var editingMenuItem by remember { mutableStateOf<MenuItemEntity?>(null) }
    var addingMenuItem by remember { mutableStateOf(false) }
    var editingAddon by remember { mutableStateOf<AddonOption?>(null) }
    var addingAddon by remember { mutableStateOf(false) }
    var pendingDeleteMenuItem by remember { mutableStateOf<MenuItemEntity?>(null) }
    var pendingTestingRelease by remember { mutableStateOf<GitHubReleaseInfo?>(null) }

    val dbConfigured = state.settings.appsScriptUrl.isNotBlank()
    val githubConfigured = state.settings.githubRepo.isNotBlank()
    val activeIcon = AppIconOption.fromId(state.settings.selectedIconId)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // --- Active Workspace Mode (Live vs Testing Sandbox) ---
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = 1.5.dp,
                    color = if (state.isTestingMode) SmashingPurple else SmashingGreen.copy(alpha = 0.55f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (state.isTestingMode) Icons.Rounded.Science else Icons.Rounded.Storefront,
                                contentDescription = null,
                                tint = if (state.isTestingMode) SmashingPurple else SmashingGreen,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Workspace Mode", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                        }
                        StatusPill(
                            text = if (state.isTestingMode) "TESTING SANDBOX" else "LIVE PRODUCTION",
                            backgroundColor = if (state.isTestingMode) SmashingPurpleSoft else SmashingGreenSoft,
                            contentColor = if (state.isTestingMode) SmashingPurple else SmashingGreen
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (state.isTestingMode) {
                            "Isolated practice database active. Zero writes or reads reach your Google Sheet or live orders."
                        } else {
                            "Running live store records for Smashing Burger. Switch to Testing Version anytime to practice safely."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { viewModel.toggleEnvironmentMode() },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_switch_mode_button")
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (state.isTestingMode) "Switch to Live App" else "Switch to Testing Version",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // --- Order Workflow Toggles (Persisted across app restarts) ---
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Order Workflow", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                        }
                        StatusPill(
                            text = "SAVED",
                            backgroundColor = SmashingGreenSoft,
                            contentColor = SmashingGreen
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Choices below stay saved automatically every time you open the app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Payment type options",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (state.settings.showPaymentOptions) {
                                    "Choose Unpaid, UPI, or Cash on checkout."
                                } else {
                                    "Off • New orders default to Cash automatically."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.settings.showPaymentOptions,
                            onCheckedChange = { viewModel.saveShowPaymentOptions(it) },
                            modifier = Modifier.testTag("setting_toggle_payment_options")
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Mark Served step",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (state.settings.showMarkServedStep) {
                                    "New orders start Pending until you tap Mark Served."
                                } else {
                                    "Off • New orders are marked Served automatically."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.settings.showMarkServedStep,
                            onCheckedChange = { viewModel.saveShowMarkServedStep(it) },
                            modifier = Modifier.testTag("setting_toggle_mark_served")
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val paySummary = if (state.settings.showPaymentOptions) "Choose Unpaid / UPI / Cash" else "Auto Cash"
                        val statusSummary = if (state.settings.showMarkServedStep) "PENDING" else "Auto SERVED"
                        Text(
                            text = "New orders: $statusSummary • $paySummary",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // --- Bluetooth Thermal Printer (Posiflow KP307-UEWB 80mm ESC/POS) ---
        item {
            PrinterSettingsCard(
                state = state,
                viewModel = viewModel,
                onShowMessage = onShowMessage
            )
        }

        // --- App Icon Customizer (Real Android activity-alias switching) ---
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("App Icon", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Pick the Smashing Burger launcher icon for your phone home screen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppIconOption.entries.forEach { option ->
                            val selected = activeIcon == option
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) SmashingAmber.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) SmashingAmber else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { viewModel.switchAppIcon(option) }
                                    .testTag("app_icon_option_${option.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Image(
                                        painter = painterResource(id = option.previewRes),
                                        contentDescription = "${option.label} icon",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = option.label.substringBefore(" "),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                    if (selected) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = "Active icon",
                                            tint = SmashingGreen,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.height(16.dp))
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Active: ${activeIcon.label} • Home-screen icon updates within a few seconds.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // --- Menu Price, COGS & Photo Editor Trigger ---
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showMenuEditor = true }
                    .testTag("open_menu_editor_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Menu Items, Add-Ons & COGS", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            "${state.menuItems.size} items • ${state.settings.addons.size} add-ons. Add, edit, or delete anytime.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Rounded.Edit, contentDescription = "Open menu editor", tint = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        // --- Locked Read-Only Database Sync Card (No editable URL or Code.gs exposed to staff) ---
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Database Sync", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                        }
                        val live = !state.isTestingMode && dbConfigured && state.settings.lastSyncEpochMs > 0L
                        StatusPill(
                            text = when {
                                state.isTestingMode -> "BLOCKED (TEST)"
                                live -> "CONNECTED"
                                dbConfigured -> "LOCKED"
                                else -> "LOCAL MODE"
                            },
                            backgroundColor = when {
                                state.isTestingMode -> SmashingPurpleSoft
                                live -> SmashingGreenSoft
                                else -> SmashingOrangeSoft
                            },
                            contentColor = when {
                                state.isTestingMode -> SmashingPurple
                                live -> SmashingGreen
                                else -> SmashingOrange
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = when {
                            state.isTestingMode -> "Disabled in Testing Sandbox for data protection. Google Sheets are never touched."
                            dbConfigured -> "Managed by admin • ${state.settings.lastSyncStatus}"
                            else -> "Database endpoint is locked and managed centrally. Saving locally until admin locks the Web App URL."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { viewModel.syncAllNow() },
                        enabled = !state.isSyncing && !state.isTestingMode && dbConfigured,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SmashingAmber, contentColor = SmashingAmberInk),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sync_queue_button")
                    ) {
                        if (state.isSyncing) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = SmashingAmberInk)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Syncing…", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                when {
                                    state.isTestingMode -> "Sync Disabled in Testing Mode"
                                    state.pendingSyncCount > 0 -> "Sync Pending (${state.pendingSyncCount})"
                                    else -> "Sync Now"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // --- App Updates Card (Repo & Token hidden from staff; only Channel & Check button visible) ---
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, SmashingBlue.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = SmashingBlue, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("App Updates", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                        }
                        StatusPill(
                            text = if (state.isTestingMode) "TEST UPDATES" else "Live ${state.settings.installedLiveTag}",
                            backgroundColor = if (state.isTestingMode) SmashingPurpleSoft else SmashingGreenSoft,
                            contentColor = if (state.isTestingMode) SmashingPurple else SmashingGreen
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = when {
                            !githubConfigured ->
                                "Update source is locked and managed by admin. Once configured, updates download and install right here."
                            state.isTestingMode ->
                                "Checks Testing pre-releases only. Live Google Sheets are blocked while testing."
                            else ->
                                "Live Mode (${state.settings.installedLiveTag}) only checks promoted Live releases. Switch to Testing Mode above to test pre-release builds."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (state.isTestingMode && state.settings.installedTestingTag.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Installed Testing build: ${state.settings.installedTestingTag}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SmashingPurple
                        )
                    }
                    if (!state.isTestingMode && state.settings.installedTestingTag.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SmashingAmberSoft,
                            border = BorderStroke(1.dp, SmashingAmber),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("testing_build_installed_warning")
                        ) {
                            Text(
                                text = "This phone has Testing build ${state.settings.installedTestingTag} installed. Keep your shop's Live counter phone on promoted Live releases until testing finishes.",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = SmashingAmberInk,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    val modeChannel = if (state.isTestingMode) UpdateChannel.TESTING else UpdateChannel.LIVE
                    val checking = state.updateCheckState is UpdateCheckState.Checking
                    Button(
                        onClick = {
                            if (githubConfigured) {
                                viewModel.saveAndCheckGitHubUpdate(
                                    state.settings.githubRepo,
                                    state.settings.githubToken,
                                    modeChannel
                                )
                            } else {
                                onShowMessage("GitHub release source not locked in AppConfig yet.")
                            }
                        },
                        enabled = !checking,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.isTestingMode) SmashingPurple else SmashingBlue,
                            contentColor = PureWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("check_updates_button")
                    ) {
                        if (checking) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = PureWhite, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Checking for Updates…", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Check ${if (state.isTestingMode) "Testing" else "Live"} Updates",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (state.updateCheckState !is UpdateCheckState.Idle && state.updateCheckState !is UpdateCheckState.Checking) {
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    when (val chk = state.updateCheckState) {
                        is UpdateCheckState.UpToDate -> {
                            Surface(shape = RoundedCornerShape(12.dp), color = SmashingGreenSoft, modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = SmashingGreen, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "Up to date (${chk.currentTag})",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = SmashingGreen
                                    )
                                }
                            }
                        }
                        is UpdateCheckState.Error -> {
                            Surface(shape = RoundedCornerShape(12.dp), color = SmashingRedSoft, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    chk.message,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = SmashingRed,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        is UpdateCheckState.UpdateAvailable -> {
                            val rel = chk.release
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (rel.isPrerelease) SmashingPurpleSoft else SmashingGreenSoft,
                                border = BorderStroke(1.dp, if (rel.isPrerelease) SmashingPurple else SmashingGreen),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "${rel.name} (${rel.tagName})",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (rel.isPrerelease) SmashingPurple else SmashingGreen
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${String.format(Locale.US, "%.1f", rel.apkSizeBytes / 1_048_576f)} MB • ${rel.publishedAt}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    when (val dl = state.downloadState) {
                                        is DownloadProgressState.Downloading -> {
                                            LinearProgressIndicator(progress = { dl.progress }, modifier = Modifier.fillMaxWidth().height(8.dp), color = SmashingBlue)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text("Downloading ${(dl.progress * 100).toInt()}%…", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SmashingBlue)
                                        }
                                        is DownloadProgressState.ReadyToInstall -> {
                                            Button(
                                                onClick = { viewModel.launchDownloadedApk(dl.apkFile, dl.tagName, dl.isPrerelease) },
                                                colors = ButtonDefaults.buttonColors(containerColor = SmashingGreen, contentColor = PureWhite),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Install ${dl.tagName}", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        else -> {
                                            val isTestingRel = rel.isPrerelease || state.isTestingMode
                                            Button(
                                                onClick = {
                                                    if (isTestingRel) {
                                                        pendingTestingRelease = rel
                                                    } else {
                                                        viewModel.downloadAndInstallRelease(rel)
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (isTestingRel) SmashingPurple else SmashingAmber,
                                                    contentColor = if (isTestingRel) PureWhite else SmashingAmberInk
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("download_install_update_button")
                                            ) {
                                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    if (isTestingRel) "Download Testing Build" else "Download & Install",
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        UpdateCheckState.Idle, UpdateCheckState.Checking -> Unit
                    }

                    if (!AppConfig.ALLOW_IN_APP_ADMIN_CONFIG) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Configuration locked by admin",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Unit Economics Config
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Unit Economics", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Prices include 5% GST", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "Calculates Net Revenue = Price ÷ 1.05",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.settings.gstInclusive,
                            onCheckedChange = { viewModel.saveGstInclusive(it) },
                            modifier = Modifier.testTag("setting_toggle_gst_inclusive")
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = labourInput,
                            onValueChange = { labourInput = it },
                            label = { Text("Monthly Chef Labour (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val v = labourInput.toDoubleOrNull() ?: 40000.0
                                viewModel.saveLabourBudget(v)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SmashingAmber, contentColor = SmashingAmberInk),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Save", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showMenuEditor) {
        ModalBottomSheet(
            onDismissRequest = { showMenuEditor = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Menu Editor", style = MaterialTheme.typography.headlineMedium)
                    if (menuEditorTab == "ITEMS") {
                        Button(
                            onClick = { addingMenuItem = true },
                            colors = ButtonDefaults.buttonColors(containerColor = SmashingAmber, contentColor = SmashingAmberInk),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("add_menu_item_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add menu item", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Item", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = { addingAddon = true },
                            colors = ButtonDefaults.buttonColors(containerColor = SmashingAmber, contentColor = SmashingAmberInk),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("add_addon_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add add-on", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Add-On", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = menuEditorTab == "ITEMS",
                        onClick = { menuEditorTab = "ITEMS" },
                        label = { Text("Menu Items (${state.menuItems.size})", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SmashingAmber,
                            selectedLabelColor = SmashingAmberInk
                        ),
                        modifier = Modifier.testTag("menu_editor_tab_items")
                    )
                    FilterChip(
                        selected = menuEditorTab == "ADDONS",
                        onClick = { menuEditorTab = "ADDONS" },
                        label = { Text("Add-Ons (${state.settings.addons.size})", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SmashingAmber,
                            selectedLabelColor = SmashingAmberInk
                        ),
                        modifier = Modifier.testTag("menu_editor_tab_addons")
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (menuEditorTab == "ITEMS") {
                    LazyColumn(
                        modifier = Modifier.height(400.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (state.menuItems.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "No menu items yet. Tap Add Item to create your first dish.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            items(state.menuItems, key = { it.id }) { item ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    shadowElevation = 1.dp,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { editingMenuItem = item }
                                        .testTag("menu_editor_card_${item.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        EntityImageThumbnail(
                                            imagePath = item.imageUri,
                                            contentDescription = item.name,
                                            fallbackIcon = Icons.Rounded.Fastfood,
                                            size = 44.dp,
                                            cornerRadius = 10.dp
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                                            Text(
                                                "${item.category} • COGS ${formatInr(item.cogs, true)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(formatInr(item.sellingPrice), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                                        IconButton(
                                            onClick = { pendingDeleteMenuItem = item },
                                            modifier = Modifier.testTag("delete_menu_item_${item.id}")
                                        ) {
                                            Icon(
                                                Icons.Rounded.Delete,
                                                contentDescription = "Delete ${item.name}",
                                                tint = SmashingRed
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.height(400.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (state.settings.addons.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "No add-ons configured. Tap Add Add-On to create options like Extra Patty, Cheese Slice, or Peri Peri Dip.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            items(state.settings.addons, key = { it.id }) { addon ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    shadowElevation = 1.dp,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { editingAddon = addon }
                                        .testTag("addon_card_${addon.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = addon.name,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "COGS ${formatInr(addon.cogs, true)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "+${formatInr(addon.price, true)}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        IconButton(
                                            onClick = { viewModel.deleteAddon(addon.id) },
                                            modifier = Modifier.testTag("delete_addon_${addon.id}")
                                        ) {
                                            Icon(
                                                Icons.Rounded.Delete,
                                                contentDescription = "Delete ${addon.name}",
                                                tint = SmashingRed
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (addingAddon || editingAddon != null) {
        val isNewAddon = editingAddon == null
        val targetAddon = editingAddon ?: AddonOption(
            id = "ADD_${UUID.randomUUID().toString().take(6).uppercase()}",
            name = "",
            price = 20.0,
            cogs = 5.0
        )
        ModalBottomSheet(
            onDismissRequest = {
                addingAddon = false
                editingAddon = null
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            AddonEditorSheetContent(
                initial = targetAddon,
                isNew = isNewAddon,
                onSave = { updated ->
                    viewModel.saveAddon(updated) {
                        addingAddon = false
                        editingAddon = null
                    }
                },
                onDelete = if (!isNewAddon) {
                    {
                        viewModel.deleteAddon(targetAddon.id)
                        addingAddon = false
                        editingAddon = null
                    }
                } else null,
                onCancel = {
                    addingAddon = false
                    editingAddon = null
                }
            )
        }
    }

    if (addingMenuItem || editingMenuItem != null) {
        val isNew = editingMenuItem == null
        val target = editingMenuItem ?: MenuItemEntity(
            id = "MNU_${UUID.randomUUID().toString().take(6).uppercase()}",
            name = "",
            category = "Burgers",
            description = "",
            sellingPrice = 150.0,
            cogs = 45.0,
            costStatus = "Confirmed"
        )
        ModalBottomSheet(
            onDismissRequest = {
                addingMenuItem = false
                editingMenuItem = null
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            MenuItemEditorSheetContent(
                initial = target,
                isNew = isNew,
                viewModel = viewModel,
                onSave = { updated ->
                    viewModel.updateMenuItem(updated) {
                        addingMenuItem = false
                        editingMenuItem = null
                    }
                },
                onDelete = if (!isNew) {
                    { pendingDeleteMenuItem = target }
                } else null,
                onCancel = {
                    addingMenuItem = false
                    editingMenuItem = null
                }
            )
        }
    }

    if (pendingDeleteMenuItem != null) {
        val itemToDelete = pendingDeleteMenuItem!!
        AlertDialog(
            onDismissRequest = { pendingDeleteMenuItem = null },
            title = { Text("Delete ${itemToDelete.name}?") },
            text = {
                Text(
                    "This removes ${itemToDelete.name} from the app menu and deletes its row from Menu_Catalog in Google Sheets. Past orders keep their original item names and totals.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = SmashingRed, contentColor = PureWhite),
                    onClick = {
                        pendingDeleteMenuItem = null
                        viewModel.deleteMenuItem(itemToDelete) {
                            if (editingMenuItem?.id == itemToDelete.id) {
                                editingMenuItem = null
                            }
                        }
                    },
                    modifier = Modifier.testTag("confirm_delete_menu_item_button")
                ) {
                    Text("Delete Item", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteMenuItem = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (pendingTestingRelease != null) {
        val targetRel = pendingTestingRelease!!
        AlertDialog(
            onDismissRequest = { pendingTestingRelease = null },
            title = { Text("Install Testing Build on This Phone?") },
            text = {
                Text(
                    "Because Live and Testing share one app, installing ${targetRel.tagName} replaces the app code on this phone (your Live Google Sheet data stays safe).\n\nInstall this only on your test phone—keep the shop's Live counter phone on Live Mode until you promote this build on GitHub.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = SmashingPurple, contentColor = PureWhite),
                    onClick = {
                        pendingTestingRelease = null
                        viewModel.downloadAndInstallRelease(targetRel)
                    },
                    modifier = Modifier.testTag("confirm_install_testing_build")
                ) {
                    Text("Install on This Phone", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingTestingRelease = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun MenuItemEditorSheetContent(
    initial: MenuItemEntity,
    isNew: Boolean,
    viewModel: MainViewModel,
    onSave: (MenuItemEntity) -> Unit,
    onDelete: (() -> Unit)?,
    onCancel: () -> Unit
) {
    val categories = listOf("Burgers", "Frankies", "Sandwiches", "Fries", "Sides", "Drinks", "Meals")
    var name by remember(initial.id) { mutableStateOf(initial.name) }
    var category by remember(initial.id) { mutableStateOf(initial.category) }
    var description by remember(initial.id) { mutableStateOf(initial.description) }
    var priceText by remember(initial.id) { mutableStateOf(initial.sellingPrice.toInt().toString()) }
    var cogsText by remember(initial.id) { mutableStateOf(String.format(Locale.US, "%.2f", initial.cogs)) }
    var isBestSeller by remember(initial.id) { mutableStateOf(initial.isBestSeller) }
    var isNewBadge by remember(initial.id) { mutableStateOf(initial.isNew) }
    var imageUri by remember(initial.id) { mutableStateOf(initial.imageUri) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = if (isNew) "Add Menu Item" else "Edit ${initial.name}",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        ImagePickerField(
            imagePath = imageUri,
            label = "Menu Item Photo",
            fallbackIcon = Icons.Rounded.Fastfood,
            onPickUri = { uri ->
                viewModel.persistPickedImage(uri, "menu", initial.id) { path ->
                    imageUri = path
                }
            },
            onRemove = { imageUri = "" },
            testTagPrefix = "menu_image"
        )

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Item Name") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Text("Category", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categories) { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    label = { Text(cat, fontWeight = FontWeight.SemiBold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SmashingAmber,
                        selectedLabelColor = SmashingAmberInk
                    )
                )
            }
        }

        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Short Description") },
            maxLines = 2,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = priceText,
                onValueChange = { priceText = it },
                label = { Text("Price (₹ incl. GST)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = cogsText,
                onValueChange = { cogsText = it },
                label = { Text("Direct COGS (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = isBestSeller,
                onClick = { isBestSeller = !isBestSeller },
                label = { Text("Default Best Seller", fontWeight = FontWeight.SemiBold) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = SmashingRed,
                    selectedLabelColor = PureWhite
                )
            )
            FilterChip(
                selected = isNewBadge,
                onClick = { isNewBadge = !isNewBadge },
                label = { Text("NEW Badge", fontWeight = FontWeight.SemiBold) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = SmashingOrange,
                    selectedLabelColor = PureWhite
                )
            )
        }
        Text(
            text = "Live sales auto-crown the top-selling item in each category as Best Seller; this flag is only used when a category has no sales yet.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (onDelete != null) {
            OutlinedButton(
                onClick = onDelete,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = SmashingRed),
                border = BorderStroke(1.dp, SmashingRed.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("menu_item_editor_delete_button")
            ) {
                Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Delete Item", fontWeight = FontWeight.Bold)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = onCancel,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(50.dp)
            ) { Text("Cancel", fontWeight = FontWeight.Bold) }
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            initial.copy(
                                name = name.trim(),
                                category = category,
                                description = description.trim(),
                                sellingPrice = priceText.toDoubleOrNull() ?: initial.sellingPrice,
                                cogs = cogsText.toDoubleOrNull() ?: initial.cogs,
                                isBestSeller = isBestSeller,
                                isNew = isNewBadge,
                                costStatus = "Confirmed",
                                imageUri = imageUri
                            )
                        )
                    }
                },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SmashingAmber, contentColor = SmashingAmberInk),
                modifier = Modifier.weight(1f).height(50.dp).testTag("save_menu_item_button")
            ) { Text("Save Item", fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun AddonEditorSheetContent(
    initial: AddonOption,
    isNew: Boolean,
    onSave: (AddonOption) -> Unit,
    onDelete: (() -> Unit)?,
    onCancel: () -> Unit
) {
    var name by remember(initial.id) { mutableStateOf(initial.name) }
    var priceText by remember(initial.id) {
        mutableStateOf(
            if (initial.price % 1.0 == 0.0) initial.price.toInt().toString()
            else String.format(Locale.US, "%.2f", initial.price)
        )
    }
    var cogsText by remember(initial.id) {
        mutableStateOf(
            if (initial.cogs % 1.0 == 0.0) initial.cogs.toInt().toString()
            else String.format(Locale.US, "%.2f", initial.cogs)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = if (isNew) "Add Add-On" else "Edit ${initial.name}",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Add-On Name") },
            placeholder = { Text("e.g., Extra Patty, Cheese Slice") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("addon_name_input")
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = priceText,
                onValueChange = { priceText = it },
                label = { Text("Extra Price (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("addon_price_input")
            )
            OutlinedTextField(
                value = cogsText,
                onValueChange = { cogsText = it },
                label = { Text("Direct COGS (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("addon_cogs_input")
            )
        }

        if (onDelete != null) {
            OutlinedButton(
                onClick = onDelete,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = SmashingRed),
                border = BorderStroke(1.dp, SmashingRed.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("addon_editor_delete_button")
            ) {
                Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Delete Add-On", fontWeight = FontWeight.Bold)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = onCancel,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(50.dp)
            ) { Text("Cancel", fontWeight = FontWeight.Bold) }
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            initial.copy(
                                name = name.trim(),
                                price = (priceText.toDoubleOrNull() ?: initial.price).coerceAtLeast(0.0),
                                cogs = (cogsText.toDoubleOrNull() ?: initial.cogs).coerceAtLeast(0.0)
                            )
                        )
                    }
                },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SmashingAmber, contentColor = SmashingAmberInk),
                modifier = Modifier.weight(1f).height(50.dp).testTag("save_addon_button")
            ) { Text("Save Add-On", fontWeight = FontWeight.Bold) }
        }
    }
}
