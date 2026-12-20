package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.InventoryItemEntity
import com.example.ui.components.EntityImageThumbnail
import com.example.ui.components.ImagePickerField
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.components.formatQty
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SmashingAmber
import com.example.ui.theme.SmashingAmberInk
import com.example.ui.theme.SmashingBlue
import com.example.ui.theme.SmashingBlueSoft
import com.example.ui.theme.SmashingCharcoal
import com.example.ui.theme.SmashingGoldOnDark
import com.example.ui.theme.SmashingGreen
import com.example.ui.theme.SmashingGreenSoft
import com.example.ui.theme.SmashingOnCharcoal
import com.example.ui.theme.SmashingOrange
import com.example.ui.theme.SmashingOrangeSoft
import com.example.ui.theme.SmashingRed
import com.example.ui.theme.SmashingRedSoft
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.MainViewModel
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockScreen(
    state: MainUiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val filters = listOf("All", "Low Stock", "Assembly", "Core", "Vegetable", "Masala", "Packaging", "Beverage")
    var selectedFilter by remember { mutableStateOf("All") }
    var restockTarget by remember { mutableStateOf<InventoryItemEntity?>(null) }
    var editingItem by remember { mutableStateOf<InventoryItemEntity?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }

    LaunchedEffect(state.preselectRestockItemId) {
        val targetId = state.preselectRestockItemId
        if (targetId != null) {
            restockTarget = state.inventoryItems.find { it.id == targetId }
            viewModel.requestRestockFor(null)
        }
    }

    val filtered = remember(state.inventoryItems, selectedFilter) {
        state.inventoryItems.filter { item ->
            when (selectedFilter) {
                "All" -> true
                "Low Stock" -> item.isLowStock
                else -> item.category.equals(selectedFilter, ignoreCase = true)
            }
        }
    }

    val totalStockValue = remember(state.inventoryItems) { state.inventoryItems.sumOf { it.stockValue } }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddSheet = true },
                containerColor = SmashingAmber,
                contentColor = SmashingAmberInk,
                modifier = Modifier.testTag("add_inventory_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add new raw material")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Spacer(modifier = Modifier.height(10.dp))
            // High-Contrast Summary Banner
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SmashingCharcoal,
                border = BorderStroke(1.dp, SmashingAmber.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "INVENTORY VALUE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = SmashingGoldOnDark
                        )
                        Text(
                            text = formatInr(totalStockValue),
                            style = MaterialTheme.typography.headlineMedium,
                            color = SmashingOnCharcoal
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (state.lowStockItems.isNotEmpty()) SmashingRedSoft else SmashingGreenSoft
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = if (state.lowStockItems.isNotEmpty()) SmashingRed else SmashingGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${state.lowStockItems.size} Low Stock",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (state.lowStockItems.isNotEmpty()) SmashingRed else SmashingGreen
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filters) { filter ->
                    FilterChip(
                        selected = filter == selectedFilter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SmashingAmber,
                            selectedLabelColor = SmashingAmberInk
                        )
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id }) { item ->
                    InventoryRowCard(
                        item = item,
                        onRestock = { restockTarget = item },
                        onEdit = { editingItem = item }
                    )
                }
            }
        }
    }

    if (restockTarget != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { restockTarget = null },
            sheetState = sheetState
        ) {
            RestockSheetContent(
                item = restockTarget!!,
                defaultPaidBy = state.settings.defaultPaidBy,
                isSubmitting = state.isSubmitting,
                isTestingMode = state.isTestingMode,
                onSubmit = { qty, cost, paidBy, note ->
                    viewModel.recordRestock(restockTarget!!, qty, cost, paidBy, note) {
                        restockTarget = null
                    }
                }
            )
        }
    }

    if (showAddSheet || editingItem != null) {
        val isNew = editingItem == null
        val target = editingItem ?: InventoryItemEntity(
            id = "INV_${UUID.randomUUID().toString().take(6).uppercase()}",
            name = "",
            category = "Core",
            unit = "kg",
            currentStock = 1.0,
            reorderLevel = 1.0,
            unitCost = 100.0,
            pricingSource = "Confirmed"
        )
        ModalBottomSheet(
            onDismissRequest = {
                showAddSheet = false
                editingItem = null
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            InventoryEditorSheetContent(
                initial = target,
                isNew = isNew,
                viewModel = viewModel,
                onSave = { updated ->
                    viewModel.saveInventoryItem(updated) {
                        showAddSheet = false
                        editingItem = null
                    }
                },
                onCancel = {
                    showAddSheet = false
                    editingItem = null
                }
            )
        }
    }
}

@Composable
private fun InventoryRowCard(
    item: InventoryItemEntity,
    onRestock: () -> Unit,
    onEdit: () -> Unit
) {
    val sourceColors = when {
        item.pricingSource.contains("Wholesale", true) -> SmashingGreenSoft to SmashingGreen
        item.pricingSource.contains("Metro", true) -> SmashingBlueSoft to SmashingBlue
        item.pricingSource.contains("Confirmed", true) -> SmashingGreenSoft to SmashingGreen
        else -> SmashingOrangeSoft to SmashingOrange
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (item.isLowStock) 1.5.dp else 1.dp,
            color = if (item.isLowStock) SmashingRed else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (item.imageUri.isNotBlank()) {
                EntityImageThumbnail(
                    imagePath = item.imageUri,
                    contentDescription = item.name,
                    fallbackIcon = Icons.Rounded.Inventory2,
                    size = 48.dp,
                    cornerRadius = 10.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (item.isLowStock) {
                        StatusPill("LOW", SmashingRedSoft, SmashingRed)
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${formatQty(item.currentStock)} ${item.unit} left",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (item.isLowStock) SmashingRed else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Min ${formatQty(item.reorderLevel)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${formatInr(item.unitCost, item.unitCost < 100)}/${item.unit}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                StatusPill(item.pricingSource, sourceColors.first, sourceColors.second)
            }

            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("edit_inv_${item.id}")
            ) {
                Icon(
                    Icons.Rounded.Edit,
                    contentDescription = "Edit ${item.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }

            Button(
                onClick = onRestock,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (item.isLowStock) SmashingRed else SmashingAmber,
                    contentColor = if (item.isLowStock) PureWhite else SmashingAmberInk
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier.testTag("restock_btn_${item.id}")
            ) {
                Icon(Icons.Rounded.AddShoppingCart, contentDescription = "Restock ${item.name}", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Buy", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

@Composable
private fun RestockSheetContent(
    item: InventoryItemEntity,
    defaultPaidBy: String,
    isSubmitting: Boolean,
    isTestingMode: Boolean,
    onSubmit: (qty: Double, totalCost: Double, paidBy: String, note: String) -> Unit
) {
    var qtyText by remember { mutableStateOf(formatQty(maxOf(1.0, item.reorderLevel))) }
    var costText by remember {
        mutableStateOf((maxOf(1.0, item.reorderLevel) * item.unitCost).toInt().toString())
    }
    var paidBy by remember { mutableStateOf(defaultPaidBy) }
    var note by remember { mutableStateOf(item.pricingSource) }
    val payers = listOf("Aakash", "Jatin", "Cart Cash")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
    ) {
        Text("Buy / Restock ${item.name}", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(
            if (isTestingMode) "Sandbox only — zero impact on live Sheets or stock" else "Increases stock & auto-logs purchase in Expenses_Salary",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(14.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = qtyText,
                onValueChange = { qtyText = it },
                label = { Text("Qty (${item.unit})") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = costText,
                onValueChange = { costText = it },
                label = { Text("Total Cost (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Supplier / Note (Metro, Wholesale, Zepto…)") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text("Paid By", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            payers.forEach { p ->
                FilterChip(
                    selected = paidBy == p,
                    onClick = { paidBy = p },
                    label = { Text(p, fontWeight = FontWeight.SemiBold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SmashingAmber,
                        selectedLabelColor = SmashingAmberInk
                    )
                )
            }
        }

        val parsedQty = qtyText.toDoubleOrNull() ?: 0.0
        val parsedCost = costText.toDoubleOrNull() ?: 0.0
        if (parsedQty > 0 && parsedCost > 0) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Updated rate: ${formatInr(parsedCost / parsedQty, true)}/${item.unit}  •  New stock: ${formatQty(item.currentStock + parsedQty)} ${item.unit}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = SmashingGreen
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = { onSubmit(parsedQty, parsedCost, paidBy, note) },
            enabled = !isSubmitting && parsedQty > 0 && parsedCost >= 0,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SmashingAmber,
                contentColor = SmashingAmberInk
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("confirm_restock_button")
        ) {
            Text(
                if (isTestingMode) "Save Purchase (Sandbox)" else "Save Purchase & Sync Expense",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
private fun InventoryEditorSheetContent(
    initial: InventoryItemEntity,
    isNew: Boolean,
    viewModel: MainViewModel,
    onSave: (InventoryItemEntity) -> Unit,
    onCancel: () -> Unit
) {
    val sources = listOf("Confirmed", "Wholesale", "Metro", "Working Avg")
    var name by remember(initial.id) { mutableStateOf(initial.name) }
    var category by remember(initial.id) { mutableStateOf(initial.category) }
    var unit by remember(initial.id) { mutableStateOf(initial.unit) }
    var stock by remember(initial.id) { mutableStateOf(formatQty(initial.currentStock)) }
    var reorder by remember(initial.id) { mutableStateOf(formatQty(initial.reorderLevel)) }
    var cost by remember(initial.id) { mutableStateOf(formatQty(initial.unitCost)) }
    var pricingSource by remember(initial.id) { mutableStateOf(initial.pricingSource) }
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
            text = if (isNew) "New Raw Material" else "Edit ${initial.name}",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        ImagePickerField(
            imagePath = imageUri,
            label = "Item Photo",
            fallbackIcon = Icons.Rounded.Inventory2,
            onPickUri = { uri ->
                viewModel.persistPickedImage(uri, "inventory", initial.id) { path ->
                    imageUri = path
                }
            },
            onRemove = { imageUri = "" },
            testTagPrefix = "inventory_image"
        )

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Item Name") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
            OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = stock, onValueChange = { stock = it }, label = { Text("Stock") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
            OutlinedTextField(value = reorder, onValueChange = { reorder = it }, label = { Text("Min Alert") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
            OutlinedTextField(value = cost, onValueChange = { cost = it }, label = { Text("₹/Unit") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
        }

        Text("Pricing Source", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(sources) { src ->
                FilterChip(
                    selected = pricingSource == src,
                    onClick = { pricingSource = src },
                    label = { Text(src, fontWeight = FontWeight.SemiBold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SmashingAmber,
                        selectedLabelColor = SmashingAmberInk
                    )
                )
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
                                category = category.trim().ifBlank { "Core" },
                                unit = unit.trim().ifBlank { "unit" },
                                currentStock = stock.toDoubleOrNull() ?: initial.currentStock,
                                reorderLevel = reorder.toDoubleOrNull() ?: initial.reorderLevel,
                                unitCost = cost.toDoubleOrNull() ?: initial.unitCost,
                                pricingSource = pricingSource,
                                imageUri = imageUri
                            )
                        )
                    }
                },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SmashingAmber, contentColor = SmashingAmberInk),
                modifier = Modifier.weight(1f).height(50.dp).testTag("save_inventory_button")
            ) { Text("Save Item", fontWeight = FontWeight.Bold) }
        }
    }
}
