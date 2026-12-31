package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.SalesOrderEntity
import com.example.data.repository.CartLine
import com.example.data.repository.SmashingRepository
import com.example.data.repository.computeOrderTotals
import com.example.data.repository.toggleCartLineUnitAddon
import com.example.data.repository.toggleCartLineUnitCustomAddon
import com.example.ui.components.AdminPasswordDialog
import com.example.ui.components.AdminUnlockBanner
import com.example.ui.components.LockStatusPill
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.util.EditLockPolicy
import com.example.ui.theme.GlassHighlight
import com.example.ui.theme.GlassInkPrimary
import com.example.ui.theme.GlassInkSecondary
import com.example.ui.theme.GlassSurfaceStrong
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SmashingAmber
import com.example.ui.theme.SmashingAmberInk
import com.example.ui.theme.SmashingAmberSoft
import com.example.ui.theme.SmashingBlue
import com.example.ui.theme.SmashingBlueSoft
import com.example.ui.theme.SmashingGreen
import com.example.ui.theme.SmashingGreenSoft
import com.example.ui.theme.SmashingRed
import com.example.ui.theme.SmashingRedSoft
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val orderTimeFormatter: ThreadLocal<SimpleDateFormat> = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat = SimpleDateFormat("dd MMM, hh:mm a", Locale.US)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersQueueView(
    state: MainUiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    var dateSection by remember { mutableStateOf("Today") }
    var statusFilter by remember { mutableStateOf("All") }
    var orderToEdit by remember { mutableStateOf<SalesOrderEntity?>(null) }
    var orderToEditPassword by remember { mutableStateOf<String?>(null) }
    var orderToDelete by remember { mutableStateOf<SalesOrderEntity?>(null) }
    var orderToDeletePassword by remember { mutableStateOf<String?>(null) }
    var pendingOrderUnlock by remember { mutableStateOf<Pair<SalesOrderEntity, Boolean>?>(null) }
    var nowMs by remember(state.settings.serverClockOffsetMs) {
        mutableLongStateOf(EditLockPolicy.effectiveNowMs(state.settings.serverClockOffsetMs))
    }
    LaunchedEffect(state.settings.serverClockOffsetMs) {
        while (true) {
            delay(60_000L)
            nowMs = EditLockPolicy.effectiveNowMs(state.settings.serverClockOffsetMs)
        }
    }
    val undoHistory by viewModel.orderUndoHistory.collectAsStateWithLifecycle()

    val todayIso = remember { viewModel.todayIso() }
    val todayOrders = remember(state.salesOrders, todayIso) {
        state.salesOrders.filter { it.dateIso == todayIso }
    }
    val historyOrders = remember(state.salesOrders, todayIso) {
        state.salesOrders.filter { it.dateIso != todayIso }
    }
    val earlierPendingCount = remember(historyOrders) {
        historyOrders.count { it.orderStatus != "SERVED" }
    }

    val sectionOrders = if (dateSection == "Today") todayOrders else historyOrders
    val pendingCount = remember(sectionOrders) { sectionOrders.count { it.orderStatus != "SERVED" } }
    val servedCount = remember(sectionOrders) { sectionOrders.count { it.orderStatus == "SERVED" } }

    val filtered = remember(sectionOrders, statusFilter) {
        sectionOrders.filter { order ->
            when (statusFilter) {
                "Pending" -> order.orderStatus != "SERVED"
                "Served" -> order.orderStatus == "SERVED"
                else -> true
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Today vs Earlier segmented toggle (defaults to Today for live order management)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                "Today" to "Today (${todayOrders.size})",
                "History" to "Earlier (${historyOrders.size})"
            ).forEach { (key, label) ->
                val active = dateSection == key
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) GlassHighlight else androidx.compose.ui.graphics.Color.Transparent,
                    shadowElevation = if (active) 2.dp else 0.dp,
                    border = if (active) BorderStroke(1.dp, SmashingAmber) else null,
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            dateSection = key
                            statusFilter = "All"
                        }
                        .testTag("orders_section_${key.lowercase()}")
                ) {
                    Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (active) GlassInkPrimary else GlassInkSecondary
                        )
                    }
                }
            }
        }

        // Safety alert if an earlier-day order is still Pending
        if (dateSection == "Today" && earlierPendingCount > 0) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SmashingAmberSoft,
                border = BorderStroke(1.dp, SmashingAmber),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clickable {
                        dateSection = "History"
                        statusFilter = "Pending"
                    }
                    .testTag("earlier_pending_orders_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$earlierPendingCount earlier order${if (earlierPendingCount == 1) "" else "s"} still Pending",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = SmashingAmberInk
                    )
                    Text(
                        text = "View →",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = SmashingAmberInk
                    )
                }
            }
        }

        // Status filter strip scoped to active section
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val options = listOf(
                "All" to "All (${sectionOrders.size})",
                "Pending" to "Pending ($pendingCount)",
                "Served" to "Served ($servedCount)"
            )
            items(options) { (key, label) ->
                FilterChip(
                    selected = statusFilter == key,
                    onClick = { statusFilter = key },
                    label = { Text(label, fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = when (key) {
                            "Pending" -> SmashingAmber
                            "Served" -> SmashingGreen
                            else -> MaterialTheme.colorScheme.primary
                        },
                        selectedLabelColor = when (key) {
                            "Pending" -> SmashingAmberInk
                            "Served" -> PureWhite
                            else -> MaterialTheme.colorScheme.onPrimary
                        }
                    ),
                    modifier = Modifier.testTag("orders_filter_${key.lowercase()}")
                )
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = when {
                            dateSection == "Today" && todayOrders.isEmpty() -> "No orders placed today yet"
                            dateSection == "History" && historyOrders.isEmpty() -> "No earlier orders yet"
                            else -> "No $statusFilter orders"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (dateSection == "Today") {
                            "Orders punched in POS today appear here. Previous days move automatically to Earlier."
                        } else {
                            "Orders from previous days appear here."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (dateSection == "Today" && historyOrders.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                dateSection = "History"
                                statusFilter = "All"
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("View Earlier (${historyOrders.size})", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.orderId }, contentType = { "order_ticket" }) { order ->
                    val isLocked = EditLockPolicy.isOrderLocked(order, nowMs)
                    val isCompleted = EditLockPolicy.isCompletedOrder(order.orderStatus, order.paymentMode)
                    val remainingLabel = if (isCompleted && !isLocked) {
                        EditLockPolicy.formatRemainingTime(EditLockPolicy.remainingUnlockMs(order.timestampMs, nowMs))
                    } else {
                        null
                    }
                    OrderTicketCard(
                        order = order,
                        hasPrinter = state.settings.isPrinterActive,
                        hasUndoState = undoHistory.containsKey(order.orderId),
                        isLocked = isLocked,
                        remainingUnlockLabel = remainingLabel,
                        onMarkServedNow = { viewModel.markOrderServedImmediately(order) },
                        onSetPaymentMode = { mode -> viewModel.setOrderPaymentMode(order, mode) },
                        onUndo = { viewModel.undoOrderChange(order) },
                        onPrintBill = { viewModel.printOrderBill(order) },
                        onPrintKot = { viewModel.printOrderKot(order) },
                        onEdit = {
                            val checkNow = EditLockPolicy.effectiveNowMs(state.settings.serverClockOffsetMs)
                            if (EditLockPolicy.isOrderLocked(order, checkNow)) {
                                pendingOrderUnlock = order to false
                            } else {
                                orderToEditPassword = null
                                orderToEdit = order
                            }
                        },
                        onDelete = {
                            val checkNow = EditLockPolicy.effectiveNowMs(state.settings.serverClockOffsetMs)
                            if (EditLockPolicy.isOrderLocked(order, checkNow)) {
                                pendingOrderUnlock = order to true
                            } else {
                                orderToDeletePassword = null
                                orderToDelete = order
                            }
                        }
                    )
                }
                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }

    if (pendingOrderUnlock != null) {
        val (target, isDeleteAction) = pendingOrderUnlock!!
        AdminPasswordDialog(
            title = if (isDeleteAction) "Unlock to Delete Order" else "Unlock to Edit Order",
            subtitle = "Order ${target.orderId} is older than 12 hours. Enter the admin password to ${if (isDeleteAction) "delete" else "update"} this completed order.",
            confirmLabel = if (isDeleteAction) "Unlock & Delete" else "Unlock & Edit",
            verifyPassword = viewModel::verifyAdminPasswordOnServer,
            onUnlocked = { verifiedPassword ->
                pendingOrderUnlock = null
                if (isDeleteAction) {
                    orderToDeletePassword = verifiedPassword
                    orderToDelete = target
                } else {
                    orderToEditPassword = verifiedPassword
                    orderToEdit = target
                }
            },
            onDismiss = { pendingOrderUnlock = null }
        )
    }

    if (orderToEdit != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                orderToEdit = null
                orderToEditPassword = null
            },
            sheetState = sheetState
        ) {
            EditOrderSheetContent(
                order = orderToEdit!!,
                state = state,
                viewModel = viewModel,
                overridePassword = orderToEditPassword,
                onClose = {
                    orderToEdit = null
                    orderToEditPassword = null
                }
            )
        }
    }

    if (orderToDelete != null) {
        val target = orderToDelete!!
        val deletePassword = orderToDeletePassword
        AlertDialog(
            onDismissRequest = {
                orderToDelete = null
                orderToDeletePassword = null
            },
            title = { Text("Cancel & Delete Order?") },
            text = {
                Text(
                    "Delete ${target.orderId} (${formatInr(target.grossAmount)})?\n\n" +
                        if (state.isTestingMode) {
                            "This deletes the order from Testing Sandbox only. Live database and Google Sheets are untouched."
                        } else {
                            "This will permanently remove the order from the app and from Google Sheets."
                        },
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = SmashingRed, contentColor = PureWhite),
                    onClick = {
                        viewModel.deleteCancelledOrder(target, overridePassword = deletePassword) {
                            orderToDelete = null
                            orderToDeletePassword = null
                        }
                    },
                    modifier = Modifier.testTag("confirm_delete_order_button")
                ) {
                    Text("Delete Order", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    orderToDelete = null
                    orderToDeletePassword = null
                }) { Text("Keep Order") }
            }
        )
    }
}

@Composable
private fun OrderTicketCard(
    order: SalesOrderEntity,
    hasPrinter: Boolean,
    hasUndoState: Boolean,
    isLocked: Boolean,
    remainingUnlockLabel: String?,
    onMarkServedNow: () -> Unit,
    onSetPaymentMode: (String) -> Unit,
    onUndo: () -> Unit,
    onPrintBill: () -> Unit,
    onPrintKot: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isServed = order.orderStatus == "SERVED"
    val timeLabel = remember(order.timestampMs) {
        orderTimeFormatter.get()?.format(Date(order.timestampMs)).orEmpty()
    }
    val payLabel = order.paymentMode.ifBlank { SmashingRepository.PAYMENT_MODE_UNPAID }
    val isUnpaid = payLabel.equals(SmashingRepository.PAYMENT_MODE_UNPAID, ignoreCase = true)
    val payBg = when {
        isUnpaid -> MaterialTheme.colorScheme.surfaceVariant
        payLabel.equals(SmashingRepository.PAYMENT_MODE_CASH, ignoreCase = true) -> SmashingGreenSoft
        else -> SmashingBlueSoft
    }
    val payFg = when {
        isUnpaid -> MaterialTheme.colorScheme.onSurfaceVariant
        payLabel.equals(SmashingRepository.PAYMENT_MODE_CASH, ignoreCase = true) -> SmashingGreen
        else -> SmashingBlue
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isLocked) 1.dp else 1.5.dp,
            color = when {
                isLocked -> MaterialTheme.colorScheme.outline
                isServed -> SmashingGreen.copy(alpha = 0.6f)
                else -> SmashingAmber
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("order_ticket_${order.orderId}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(
                            text = if (isServed) "SERVED" else "PENDING",
                            backgroundColor = if (isServed) SmashingGreenSoft else SmashingAmberSoft,
                            contentColor = if (isServed) SmashingGreen else SmashingAmberInk
                        )
                        StatusPill(
                            text = payLabel,
                            backgroundColor = payBg,
                            contentColor = payFg
                        )
                        if (isLocked) {
                            LockStatusPill(
                                isLocked = true,
                                text = "12h+",
                                modifier = Modifier.testTag("order_locked_badge_${order.orderId}")
                            )
                        } else if (remainingUnlockLabel != null) {
                            LockStatusPill(
                                isLocked = false,
                                text = remainingUnlockLabel
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = buildString {
                            append(order.orderId)
                            if (order.customerName.isNotBlank()) append(" • ${order.customerName}")
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatInr(order.grossAmount),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${order.totalQty} item${if (order.totalQty == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Column {
                    Text(
                        text = order.summaryText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (order.note.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Note: ${order.note}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SmashingRed
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            // Keep UPI & Cash quick-pay buttons visible whenever the order is Unpaid (Pending or Served).
            if (isUnpaid) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { onSetPaymentMode(SmashingRepository.PAYMENT_MODE_UPI) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SmashingBlue,
                            contentColor = PureWhite
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("serve_upi_${order.orderId}")
                    ) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("UPI", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    }

                    Button(
                        onClick = { onSetPaymentMode(SmashingRepository.PAYMENT_MODE_CASH) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SmashingGreen,
                            contentColor = PureWhite
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("serve_cash_${order.orderId}")
                    ) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cash", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isServed) {
                    Button(
                        onClick = onMarkServedNow,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SmashingGreen,
                            contentColor = PureWhite
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("toggle_status_${order.orderId}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Mark Served",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                } else if (isUnpaid) {
                    Button(
                        onClick = onUndo,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("undo_order_${order.orderId}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Undo,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hasUndoState) "Undo" else "Mark Pending",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                OutlinedButton(
                    onClick = onEdit,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = (if (isServed && !isUnpaid) Modifier.weight(1f) else Modifier)
                        .height(48.dp)
                        .testTag("edit_order_${order.orderId}")
                ) {
                    Icon(
                        imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.Edit,
                        contentDescription = if (isLocked) "Unlock with password to edit order" else "Edit order",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isLocked) "Unlock & Edit" else "Edit",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_order_${order.orderId}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = if (isLocked) "Unlock with password to delete order" else "Cancel and delete order",
                        tint = if (isLocked) MaterialTheme.colorScheme.onSurfaceVariant else SmashingRed
                    )
                }
            }

            if (!isServed && hasUndoState) {
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onUndo,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("undo_order_${order.orderId}")
                ) {
                    Icon(Icons.Rounded.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Undo last change",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            if (hasPrinter) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPrintBill,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("print_bill_${order.orderId}")
                    ) {
                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Print Bill", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                    OutlinedButton(
                        onClick = onPrintKot,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("print_kot_${order.orderId}")
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Print KOT", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

@Composable
private fun EditOrderSheetContent(
    order: SalesOrderEntity,
    state: MainUiState,
    viewModel: MainViewModel,
    overridePassword: String? = null,
    onClose: () -> Unit
) {
    var lines by remember(order.orderId) {
        mutableStateOf(viewModel.parseOrderLines(order, state.menuItems))
    }
    var paymentMode by remember(order.orderId) { mutableStateOf(order.paymentMode) }
    var customerName by remember(order.orderId) { mutableStateOf(order.customerName) }
    var note by remember(order.orderId) { mutableStateOf(order.note) }
    var orderStatus by remember(order.orderId) { mutableStateOf(order.orderStatus) }
    var showAddMenu by remember { mutableStateOf(false) }
    var menuSearchQuery by remember { mutableStateOf("") }
    var menuCategory by remember { mutableStateOf("All") }

    val categories = remember(state.menuItems) {
        listOf("All") + state.menuItems.map { it.category }.distinct()
    }
    val totals = computeOrderTotals(lines, state.settings.gstInclusive, state.settings.gstRatePercent)
    val totalQty = totals.totalQty
    val gross = totals.gross
    val gstAmount = totals.gstAmount

    if (showAddMenu) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.8f)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showAddMenu = false },
                        modifier = Modifier.testTag("edit_order_menu_back")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to order",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column {
                        Text(
                            "Add Menu Items",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "Order ${order.orderId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Button(
                    onClick = { showAddMenu = false },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SmashingAmber,
                        contentColor = SmashingAmberInk
                    ),
                    modifier = Modifier.testTag("edit_order_menu_done_top")
                ) {
                    Text("Done ($totalQty)", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            MenuItemPickerSection(
                menuItems = state.menuItems,
                categories = categories,
                selectedCategory = menuCategory,
                onCategorySelected = { menuCategory = it },
                searchQuery = menuSearchQuery,
                onSearchQueryChange = { menuSearchQuery = it },
                gstInclusive = state.settings.gstInclusive,
                gstRate = state.settings.gstRatePercent,
                qtyForItem = { id -> lines.filter { it.menuItem.id == id }.sumOf { it.qty } },
                onAdd = { m ->
                    val list = lines.toMutableList()
                    val idx = list.indexOfFirst { it.menuItem.id == m.id && it.effectiveAddons.isEmpty() }
                    if (idx >= 0) list[idx] = list[idx].copy(qty = list[idx].qty + 1)
                    else list.add(CartLine(m, 1))
                    lines = list
                },
                onRemove = { m ->
                    val list = lines.toMutableList()
                    val idx = list.indexOfLast { it.menuItem.id == m.id }
                    if (idx >= 0) {
                        val line = list[idx]
                        if (line.qty <= 1) list.removeAt(idx)
                        else list[idx] = line.copy(qty = line.qty - 1)
                        lines = list
                    }
                },
                searchTestTag = "edit_order_menu_search",
                catTagPrefix = "edit_order_cat_",
                bestSellerIds = state.bestSellerIds,
                soldQtyByItemId = state.soldQtyByItemId,
                horizontalPadding = 0.dp,
                bottomPadding = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )

            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = GlassSurfaceStrong,
                shadowElevation = 4.dp,
                border = BorderStroke(1.5.dp, SmashingAmber),
                onClick = { showAddMenu = false },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_order_menu_done_bar")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(SmashingAmber),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "$totalQty",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = SmashingAmberInk
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                "Updated Bill ${formatInr(gross)}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = GlassInkPrimary
                            )
                            Text(
                                "$totalQty item${if (totalQty == 1) "" else "s"} • Tap to review",
                                style = MaterialTheme.typography.labelSmall,
                                color = GlassInkSecondary
                            )
                        }
                    }
                    Text(
                        "Review →",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = GlassInkPrimary
                    )
                }
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.8f)
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Edit Order", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(order.orderId, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(
                onClick = { showAddMenu = true },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SmashingAmber,
                    contentColor = SmashingAmberInk
                ),
                modifier = Modifier.testTag("edit_order_open_menu_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Items", fontWeight = FontWeight.Bold)
            }
        }

        if (overridePassword != null) {
            Spacer(modifier = Modifier.height(8.dp))
            AdminUnlockBanner()
        }

        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(lines.indices.toList(), key = { "${lines[it].menuItem.id}_${lines[it].addonSignature}_$it" }) { idx ->
                val line = lines[idx]
                CartLineCustomizationCard(
                    line = line,
                    availableAddons = state.settings.addons,
                    onDecrement = {
                        val list = lines.toMutableList()
                        if (line.qty <= 1) list.removeAt(idx) else list[idx] = line.copy(qty = line.qty - 1)
                        lines = list
                    },
                    onIncrement = {
                        val list = lines.toMutableList()
                        list[idx] = line.copy(qty = line.qty + 1)
                        lines = list
                    },
                    onToggleCustomAddon = { unitIdx, addon ->
                        lines = toggleCartLineUnitCustomAddon(
                            lines = lines,
                            lineIndex = idx,
                            unitIndex = unitIdx,
                            addon = addon
                        )
                    },
                    showLineTotal = false,
                    tagPrefix = "edit_line"
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("PENDING", "SERVED").forEach { st ->
                FilterChip(
                    selected = orderStatus == st,
                    onClick = { orderStatus = st },
                    label = { Text(st, fontWeight = FontWeight.Bold) },
                    leadingIcon = {
                        Icon(
                            if (st == "SERVED") Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (st == "SERVED") SmashingGreen else SmashingAmber,
                        selectedLabelColor = if (st == "SERVED") PureWhite else SmashingAmberInk
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        val editPaymentModes = remember(order.paymentMode) {
            (listOf(SmashingRepository.PAYMENT_MODE_UNPAID, "UPI", "Cash", "Card", "Swiggy/Zomato") +
                listOf(order.paymentMode).filter { it.isNotBlank() }).distinct()
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(editPaymentModes) { mode ->
                FilterChip(
                    selected = paymentMode == mode,
                    onClick = { paymentMode = mode },
                    label = { Text(mode) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SmashingAmber, selectedLabelColor = SmashingAmberInk)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = customerName, onValueChange = { customerName = it }, label = { Text("Customer") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note") }, singleLine = true, modifier = Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Gross Bill: ${formatInr(gross, true)}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            if (state.settings.gstInclusive && state.settings.gstRatePercent > 0.0) {
                Text(
                    "GST (${state.settings.gstRatePercent.toInt()}%): ${formatInr(gstAmount, true)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = {
                viewModel.saveEditedOrder(
                    original = order,
                    newLines = lines,
                    paymentMode = paymentMode,
                    customerName = customerName,
                    note = note,
                    orderStatus = orderStatus,
                    overridePassword = overridePassword
                ) {
                    onClose()
                }
            },
            enabled = lines.isNotEmpty() && !state.isSubmitting,
            colors = ButtonDefaults.buttonColors(containerColor = SmashingAmber, contentColor = SmashingAmberInk),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("save_edited_order_button")
        ) {
            Text("Save Order Changes", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
        }
    }
}
