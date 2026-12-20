package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.SalesOrderEntity
import com.example.data.repository.CartLine
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SmashingAmber
import com.example.ui.theme.SmashingAmberInk
import com.example.ui.theme.SmashingAmberSoft
import com.example.ui.theme.SmashingBlue
import com.example.ui.theme.SmashingBlueSoft
import com.example.ui.theme.SmashingCharcoal
import com.example.ui.theme.SmashingGoldOnDark
import com.example.ui.theme.SmashingGreen
import com.example.ui.theme.SmashingGreenSoft
import com.example.ui.theme.SmashingOnCharcoal
import com.example.ui.theme.SmashingRed
import com.example.ui.theme.SmashingRedSoft
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersQueueView(
    state: MainUiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    var statusFilter by remember { mutableStateOf("All") }
    var orderToEdit by remember { mutableStateOf<SalesOrderEntity?>(null) }
    var orderToDelete by remember { mutableStateOf<SalesOrderEntity?>(null) }

    val pendingCount = remember(state.salesOrders) { state.salesOrders.count { it.orderStatus != "SERVED" } }
    val servedCount = remember(state.salesOrders) { state.salesOrders.count { it.orderStatus == "SERVED" } }

    val filtered = remember(state.salesOrders, statusFilter) {
        state.salesOrders.filter { order ->
            when (statusFilter) {
                "Pending" -> order.orderStatus != "SERVED"
                "Served" -> order.orderStatus == "SERVED"
                else -> true
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Filter strip
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val options = listOf(
                "All" to "All (${state.salesOrders.size})",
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
                        text = if (state.salesOrders.isEmpty()) "No orders placed yet" else "No $statusFilter orders",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Orders punched in POS appear here so you can mark them Served, edit changes, or cancel.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.orderId }) { order ->
                    OrderTicketCard(
                        order = order,
                        onToggleStatus = { viewModel.toggleOrderStatus(order) },
                        onEdit = { orderToEdit = order },
                        onDelete = { orderToDelete = order }
                    )
                }
                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }

    if (orderToEdit != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { orderToEdit = null },
            sheetState = sheetState
        ) {
            EditOrderSheetContent(
                order = orderToEdit!!,
                state = state,
                viewModel = viewModel,
                onClose = { orderToEdit = null }
            )
        }
    }

    if (orderToDelete != null) {
        val target = orderToDelete!!
        AlertDialog(
            onDismissRequest = { orderToDelete = null },
            title = { Text("Cancel & Delete Order?") },
            text = {
                Text(
                    "Delete ${target.orderId} (${formatInr(target.grossAmount)})?\n\n" +
                        if (state.isTestingMode) {
                            "This restores sandbox stock only. Live database and Google Sheets are untouched."
                        } else {
                            "This will restore used raw materials back into Inventory and remove the order from Google Sheets."
                        },
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = SmashingRed, contentColor = PureWhite),
                    onClick = {
                        viewModel.deleteCancelledOrder(target) {
                            orderToDelete = null
                        }
                    },
                    modifier = Modifier.testTag("confirm_delete_order_button")
                ) {
                    Text("Delete Order", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { orderToDelete = null }) { Text("Keep Order") }
            }
        )
    }
}

@Composable
private fun OrderTicketCard(
    order: SalesOrderEntity,
    onToggleStatus: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isServed = order.orderStatus == "SERVED"
    val timeLabel = remember(order.timestampMs) {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(Date(order.timestampMs))
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.5.dp,
            color = if (isServed) SmashingGreen.copy(alpha = 0.6f) else SmashingAmber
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
                            text = order.paymentMode,
                            backgroundColor = SmashingBlueSoft,
                            contentColor = SmashingBlue
                        )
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
                        text = "Profit ${formatInr(order.netProfit)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = SmashingGreen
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onToggleStatus,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isServed) MaterialTheme.colorScheme.surfaceVariant else SmashingGreen,
                        contentColor = if (isServed) MaterialTheme.colorScheme.onSurface else PureWhite
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("toggle_status_${order.orderId}")
                ) {
                    Icon(
                        imageVector = if (isServed) Icons.Rounded.Undo else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isServed) "Mark Pending" else "Mark Served",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                OutlinedButton(
                    onClick = onEdit,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("edit_order_${order.orderId}")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit order", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Edit", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_order_${order.orderId}")
                ) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Cancel and delete order",
                        tint = SmashingRed
                    )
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
    val filteredMenu = remember(state.menuItems, menuCategory, menuSearchQuery) {
        state.menuItems.filter { item ->
            val matchesCat = menuCategory == "All" || item.category == menuCategory
            val matchesSearch = menuSearchQuery.isBlank() ||
                item.name.contains(menuSearchQuery, ignoreCase = true) ||
                item.description.contains(menuSearchQuery, ignoreCase = true)
            matchesCat && matchesSearch
        }
    }

    val totalQty = lines.sumOf { it.qty }
    val gross = lines.sumOf { it.lineTotal }
    val gstRate = if (state.settings.gstInclusive) state.settings.gstRatePercent else 0.0
    val netRev = if (gstRate > 0.0) gross / (1.0 + gstRate / 100.0) else gross
    val cogs = lines.sumOf { it.lineCogs }
    val profit = netRev - cogs

    if (showAddMenu) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp)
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

            OutlinedTextField(
                value = menuSearchQuery,
                onValueChange = { menuSearchQuery = it },
                placeholder = { Text("Search burgers, frankies, mojitos…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (menuSearchQuery.isNotEmpty()) {
                        IconButton(onClick = { menuSearchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_order_menu_search")
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { cat ->
                    FilterChip(
                        selected = cat == menuCategory,
                        onClick = { menuCategory = cat },
                        label = { Text(cat, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SmashingAmber,
                            selectedLabelColor = SmashingAmberInk
                        ),
                        modifier = Modifier.testTag("edit_order_cat_${cat.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(400.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(filteredMenu, key = { it.id }) { m ->
                    val qtyInOrder = lines.filter { it.menuItem.id == m.id }.sumOf { it.qty }
                    MenuPosCard(
                        item = m,
                        qty = qtyInOrder,
                        gstInclusive = state.settings.gstInclusive,
                        gstRate = state.settings.gstRatePercent,
                        onAdd = {
                            val list = lines.toMutableList()
                            val idx = list.indexOfFirst { it.menuItem.id == m.id && !it.extraCheese && !it.makeSpicier }
                            if (idx >= 0) list[idx] = list[idx].copy(qty = list[idx].qty + 1)
                            else list.add(CartLine(m, 1))
                            lines = list
                        },
                        onRemove = {
                            val list = lines.toMutableList()
                            val idx = list.indexOfLast { it.menuItem.id == m.id }
                            if (idx >= 0) {
                                val line = list[idx]
                                if (line.qty <= 1) list.removeAt(idx)
                                else list[idx] = line.copy(qty = line.qty - 1)
                                lines = list
                            }
                        }
                    )
                }
                if (filteredMenu.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "No menu items match \"$menuSearchQuery\"",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SmashingCharcoal,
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
                                color = SmashingOnCharcoal
                            )
                            Text(
                                "Profit ${formatInr(profit)} • COGS ${formatInr(cogs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SmashingGoldOnDark
                            )
                        }
                    }
                    Text(
                        "Review →",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = SmashingGoldOnDark
                    )
                }
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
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

        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height((lines.size * 92).coerceIn(88, 220).dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(lines.indices.toList(), key = { "${lines[it].menuItem.id}_${lines[it].extraCheese}_${lines[it].makeSpicier}_$it" }) { idx ->
                val line = lines[idx]
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(line.menuItem.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text("${formatInr(line.unitPrice)} ea", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = {
                                    val list = lines.toMutableList()
                                    if (line.qty <= 1) list.removeAt(idx) else list[idx] = line.copy(qty = line.qty - 1)
                                    lines = list
                                }) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity", modifier = Modifier.size(18.dp))
                                }
                                Text("${line.qty}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                IconButton(onClick = {
                                    val list = lines.toMutableList()
                                    list[idx] = line.copy(qty = line.qty + 1)
                                    lines = list
                                }) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Increase quantity", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = line.extraCheese,
                                onClick = {
                                    val list = lines.toMutableList()
                                    list[idx] = line.copy(extraCheese = !line.extraCheese)
                                    lines = list
                                },
                                label = { Text("+Cheese ₹20", style = MaterialTheme.typography.labelSmall) },
                                leadingIcon = if (line.extraCheese) { { Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(14.dp)) } } else null,
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SmashingAmber, selectedLabelColor = SmashingAmberInk)
                            )
                            FilterChip(
                                selected = line.makeSpicier,
                                onClick = {
                                    val list = lines.toMutableList()
                                    list[idx] = line.copy(makeSpicier = !line.makeSpicier)
                                    lines = list
                                },
                                label = { Text("Spicier ₹20", style = MaterialTheme.typography.labelSmall) },
                                leadingIcon = if (line.makeSpicier) { { Icon(Icons.Rounded.Whatshot, contentDescription = null, modifier = Modifier.size(14.dp)) } } else null,
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SmashingAmber, selectedLabelColor = SmashingAmberInk)
                            )
                        }
                    }
                }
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
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("UPI", "Cash", "Card", "Swiggy/Zomato")) { mode ->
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
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Updated Total: ${formatInr(gross)}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            Text("Profit: ${formatInr(profit)} (COGS ${formatInr(cogs)})", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = SmashingGreen)
        }

        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = {
                viewModel.saveEditedOrder(order, lines, paymentMode, customerName, note, orderStatus) {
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
            Text("Save Changes & Adjust Stock", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
        }
    }
}
