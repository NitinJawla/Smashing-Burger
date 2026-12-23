package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.StatusPill
import com.example.ui.theme.SmashingAmber
import com.example.ui.theme.SmashingAmberInk
import com.example.ui.theme.SmashingBlue
import com.example.ui.theme.SmashingBlueSoft
import com.example.ui.theme.SmashingGreen
import com.example.ui.theme.SmashingGreenSoft
import com.example.ui.theme.SmashingOrange
import com.example.ui.theme.SmashingOrangeSoft
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.MainViewModel
import com.example.util.EscPosPrinterManager
import com.example.util.PairedPrinter

@Composable
fun PrinterSettingsCard(
    state: MainUiState,
    viewModel: MainViewModel,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val settings = state.settings
    var showPicker by remember { mutableStateOf(false) }
    var pairedDevices by remember { mutableStateOf<List<PairedPrinter>>(emptyList()) }

    fun openPairedPrinterPicker() {
        EscPosPrinterManager.listPairedPrinters(context).fold(
            onSuccess = { list ->
                pairedDevices = list
                showPicker = true
            },
            onFailure = { err -> onShowMessage(err.message ?: "Could not load Bluetooth devices.") }
        )
    }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) openPairedPrinterPicker()
        else onShowMessage("Bluetooth permission is needed to connect your Posiflow printer.")
    }

    fun requestAndPickPrinter() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !EscPosPrinterManager.hasConnectPermission(context)) {
            btPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            openPairedPrinterPicker()
        }
    }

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
                        Icons.Rounded.Print,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Thermal Printer", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                }
                StatusPill(
                    text = when {
                        !settings.hasPrinter -> "NOT SET"
                        settings.printerEnabled -> "ACTIVE"
                        else -> "OFF"
                    },
                    backgroundColor = when {
                        settings.isPrinterActive -> SmashingGreenSoft
                        else -> SmashingOrangeSoft
                    },
                    contentColor = when {
                        settings.isPrinterActive -> SmashingGreen
                        else -> SmashingOrange
                    }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (settings.hasPrinter) {
                    "${settings.printerName.ifBlank { "Bluetooth Printer" }} • ${settings.printerMac}"
                } else {
                    "Built for Posiflow KP307-UEWB (80mm Bluetooth Auto-Cutter). Pair it in phone Bluetooth settings first, then pick it below."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))
            PrinterToggleRow(
                title = "Use printer",
                subtitle = if (settings.printerEnabled) {
                    "Shows Print Bill & Print KOT buttons on POS and Orders"
                } else {
                    "Off • Print buttons hidden until you turn this back on"
                },
                checked = settings.printerEnabled,
                onCheckedChange = { viewModel.savePrinterEnabled(it) },
                testTag = "setting_toggle_printer_enabled"
            )

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { requestAndPickPrinter() },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SmashingAmber, contentColor = SmashingAmberInk),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("select_printer_button")
                ) {
                    Icon(Icons.Rounded.Bluetooth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (settings.hasPrinter) "Change Printer" else "Pair Printer", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { viewModel.printTestSlip() },
                    enabled = settings.isPrinterActive && !state.isPrinting,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("test_print_button")
                ) {
                    if (state.isPrinting) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Test", fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text("Paper Roll Width", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(48 to "80mm (KP307)", 32 to "58mm Compact").forEach { (cols, label) ->
                    FilterChip(
                        selected = settings.paperWidthChars == cols,
                        onClick = {
                            viewModel.savePrinterSettings(
                                name = settings.printerName,
                                mac = settings.printerMac,
                                paperWidthChars = cols,
                                autoCut = settings.autoCutEnabled,
                                autoPrintBill = settings.printBillOnSubmit,
                                autoPrintKot = settings.printKotOnSubmit
                            )
                        },
                        label = { Text(label, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SmashingBlueSoft,
                            selectedLabelColor = SmashingBlue
                        ),
                        modifier = Modifier.testTag("paper_width_$cols")
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            PrinterToggleRow(
                title = "Auto-Cutter after print",
                subtitle = "Sends partial cut command (GS V 66 3)",
                checked = settings.autoCutEnabled,
                enabled = settings.printerEnabled,
                onCheckedChange = { viewModel.saveAutoCutEnabled(it) }
            )
            PrinterToggleRow(
                title = "Auto-print Customer Bill on submit",
                subtitle = "Prints GST bill right after placing an order",
                checked = settings.printBillOnSubmit,
                enabled = settings.printerEnabled,
                onCheckedChange = { viewModel.savePrintBillOnSubmit(it) }
            )
            PrinterToggleRow(
                title = "Auto-print KOT on submit",
                subtitle = "Prints Kitchen Order Ticket automatically",
                checked = settings.printKotOnSubmit,
                enabled = settings.printerEnabled,
                onCheckedChange = { viewModel.savePrintKotOnSubmit(it) }
            )
        }
    }

    if (showPicker) {
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text("Select Paired Printer") },
            text = {
                if (pairedDevices.isEmpty()) {
                    Text(
                        "No paired Bluetooth devices found. Pair your Posiflow KP307-UEWB in Android Bluetooth Settings (PIN is usually 0000 or 1234), then try again.",
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(pairedDevices, key = { it.address }) { dev ->
                            val selected = dev.address == settings.printerMac
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) SmashingGreenSoft else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) SmashingGreen else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.savePrinterSettings(
                                            name = dev.name,
                                            mac = dev.address,
                                            paperWidthChars = settings.paperWidthChars,
                                            autoCut = settings.autoCutEnabled,
                                            autoPrintBill = settings.printBillOnSubmit,
                                            autoPrintKot = settings.printKotOnSubmit
                                        )
                                        showPicker = false
                                        onShowMessage("Printer selected: ${dev.name}")
                                    }
                                    .testTag("printer_device_${dev.address}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(dev.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                            if (dev.isLikelyThermal) {
                                                StatusPill("PRINTER", SmashingBlueSoft, SmashingBlue)
                                            }
                                        }
                                        Text(dev.address, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (selected) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = SmashingGreen)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPicker = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun PrinterToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    testTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}
