package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AddonOption
import com.example.data.local.MenuItemEntity
import com.example.data.repository.CartLine
import com.example.data.repository.SmashingRepository
import com.example.ui.components.EntityImageThumbnail
import com.example.ui.components.PureVegBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.theme.GlassHighlight
import com.example.ui.theme.GlassInkPrimary
import com.example.ui.theme.GlassInkSecondary
import com.example.ui.theme.GlassSurfaceStrong
import com.example.ui.theme.SmashingAmber
import com.example.ui.theme.SmashingAmberInk
import com.example.ui.theme.SmashingAmberSoft
import com.example.ui.theme.SmashingBlue
import com.example.ui.theme.SmashingBlueSoft
import com.example.ui.theme.SmashingGreen
import com.example.ui.theme.SmashingGreenSoft
import com.example.ui.theme.SmashingOrange
import com.example.ui.theme.SmashingOrangeSoft
import com.example.ui.theme.SmashingRed
import com.example.ui.theme.SmashingRedSoft
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosScreen(
    state: MainUiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val categories = remember(state.menuItems) {
        listOf("All") + state.menuItems.map { it.category }.distinct()
    }
    var selectedCategory by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var showCartSheet by remember { mutableStateOf(false) }
    var showOrdersQueue by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(modifier = Modifier.height(8.dp))
            // Frosted glass segmented toggle: New Order vs Placed Orders Queue
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (!showOrdersQueue) GlassHighlight else androidx.compose.ui.graphics.Color.Transparent,
                    shadowElevation = if (!showOrdersQueue) 2.dp else 0.dp,
                    border = if (!showOrdersQueue) BorderStroke(1.dp, SmashingAmber) else null,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showOrdersQueue = false }
                        .testTag("pos_mode_new_order")
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "New Order",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (!showOrdersQueue) GlassInkPrimary else GlassInkSecondary
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (showOrdersQueue) GlassHighlight else androidx.compose.ui.graphics.Color.Transparent,
                    shadowElevation = if (showOrdersQueue) 2.dp else 0.dp,
                    border = if (showOrdersQueue) BorderStroke(1.dp, SmashingAmber) else null,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showOrdersQueue = true }
                        .testTag("pos_mode_orders_queue")
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (state.pendingOrdersCount > 0) "Orders (${state.pendingOrdersCount} Pending)" else "Orders (${state.salesOrders.size})",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (showOrdersQueue) GlassInkPrimary else GlassInkSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (showOrdersQueue) {
                OrdersQueueView(state = state, viewModel = viewModel, modifier = Modifier.weight(1f))
            } else {
                MenuItemPickerSection(
                    menuItems = state.menuItems,
                    categories = categories,
                    selectedCategory = selectedCategory,
                    onCategorySelected = { selectedCategory = it },
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    gstInclusive = state.settings.gstInclusive,
                    gstRate = state.settings.gstRatePercent,
                    qtyForItem = { id -> state.cart.filter { it.menuItem.id == id }.sumOf { it.qty } },
                    onAdd = { viewModel.addToCart(it) },
                    onRemove = { viewModel.decrementCartItem(it.id) },
                    searchTestTag = "pos_search_input",
                    catTagPrefix = "pos_cat_",
                    bestSellerIds = state.bestSellerIds,
                    soldQtyByItemId = state.soldQtyByItemId,
                    bottomPadding = if (state.cartTotalQty > 0) 108.dp else 20.dp,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Frosted White Glass Sticky Checkout Bar
        AnimatedVisibility(
            visible = !showOrdersQueue && state.cartTotalQty > 0,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = GlassSurfaceStrong,
                border = BorderStroke(1.5.dp, SmashingAmber),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showCartSheet = true }
                    .testTag("pos_view_cart_bar")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(SmashingAmber),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${state.cartTotalQty}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = SmashingAmberInk
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Bill ${formatInr(state.cartGross)}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = GlassInkPrimary
                            )
                            Text(
                                text = if (state.settings.gstInclusive && state.settings.gstRatePercent > 0.0) {
                                    "${state.cartTotalQty} item${if (state.cartTotalQty == 1) "" else "s"}  •  Incl. ${state.settings.gstRatePercent.toInt()}% GST"
                                } else {
                                    "${state.cartTotalQty} item${if (state.cartTotalQty == 1) "" else "s"}  •  Tap to checkout"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = GlassInkSecondary
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Checkout",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = GlassInkPrimary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            Icons.Rounded.ShoppingBag,
                            contentDescription = "Open checkout",
                            tint = GlassInkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    if (showCartSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCartSheet = false },
            sheetState = sheetState
        ) {
            CheckoutBottomSheetContent(
                state = state,
                viewModel = viewModel,
                onClose = { showCartSheet = false }
            )
        }
    }
}

@Composable
internal fun MenuItemPickerSection(
    menuItems: List<MenuItemEntity>,
    categories: List<String>,
    selectedCategory: String,
    onCategorySelected: (String) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    gstInclusive: Boolean,
    gstRate: Double,
    qtyForItem: (String) -> Int,
    onAdd: (MenuItemEntity) -> Unit,
    onRemove: (MenuItemEntity) -> Unit,
    searchTestTag: String,
    catTagPrefix: String,
    bestSellerIds: Set<String>? = null,
    soldQtyByItemId: Map<String, Int> = emptyMap(),
    horizontalPadding: androidx.compose.ui.unit.Dp = 16.dp,
    bottomPadding: androidx.compose.ui.unit.Dp = 16.dp,
    modifier: Modifier = Modifier
) {
    val effectiveBestSellers = remember(menuItems, bestSellerIds) {
        bestSellerIds ?: menuItems.filter { it.isBestSeller }.map { it.id }.toSet()
    }
    val filtered = remember(menuItems, selectedCategory, searchQuery, effectiveBestSellers, soldQtyByItemId) {
        val matched = menuItems.filter { item ->
            val matchesCat = selectedCategory == "All" || item.category == selectedCategory
            val matchesSearch = searchQuery.isBlank() ||
                item.name.contains(searchQuery, ignoreCase = true) ||
                item.description.contains(searchQuery, ignoreCase = true)
            matchesCat && matchesSearch
        }
        matched.sortedWith(
            compareBy<MenuItemEntity> { it.category }
                .thenBy { if (it.id in effectiveBestSellers) 0 else 1 }
                .thenByDescending { soldQtyByItemId[it.id] ?: 0 }
                .thenBy { it.name.lowercase() }
        )
    }
    Column(modifier = modifier) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Search burgers, frankies, mojitos…") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding)
                .testTag(searchTestTag)
        )
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = horizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories) { cat ->
                FilterChip(
                    selected = cat == selectedCategory,
                    onClick = { onCategorySelected(cat) },
                    label = {
                        Text(
                            text = cat,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SmashingAmber,
                        selectedLabelColor = SmashingAmberInk
                    ),
                    modifier = Modifier.testTag("$catTagPrefix${cat.lowercase()}")
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        LazyColumn(
            contentPadding = PaddingValues(
                start = horizontalPadding,
                end = horizontalPadding,
                top = 6.dp,
                bottom = bottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filtered, key = { it.id }, contentType = { "menu_item" }) { item ->
                MenuPosCard(
                    item = item,
                    qty = qtyForItem(item.id),
                    isBestSeller = item.id in effectiveBestSellers,
                    soldCount = soldQtyByItemId[item.id] ?: 0,
                    gstInclusive = gstInclusive,
                    gstRate = gstRate,
                    onAdd = { onAdd(item) },
                    onRemove = { onRemove(item) }
                )
            }
            if (filtered.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No menu items match \"$searchQuery\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun MenuPosCard(
    item: MenuItemEntity,
    qty: Int,
    isBestSeller: Boolean = item.isBestSeller,
    soldCount: Int = 0,
    gstInclusive: Boolean,
    gstRate: Double,
    onAdd: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = if (qty > 0) 3.dp else 2.dp,
        border = BorderStroke(
            width = if (qty > 0) 2.dp else 1.dp,
            color = if (qty > 0) SmashingAmber else GlassHighlight
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("menu_card_${item.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (item.imageUri.isNotBlank()) {
                EntityImageThumbnail(
                    imagePath = item.imageUri,
                    contentDescription = item.name,
                    size = 56.dp,
                    cornerRadius = 12.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PureVegBadge()
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isBestSeller || item.isNew) {
                    Spacer(modifier = Modifier.height(5.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isBestSeller) {
                            val badgeLabel = if (soldCount > 0) "BEST SELLER • $soldCount sold" else "BEST SELLER"
                            StatusPill(badgeLabel, SmashingRedSoft, SmashingRed)
                        }
                        if (item.isNew) {
                            StatusPill("NEW", SmashingOrangeSoft, SmashingOrange)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = formatInr(item.sellingPrice),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (gstInclusive && gstRate > 0.0) {
                        Text(
                            text = "Incl. ${gstRate.toInt()}% GST",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            if (qty == 0) {
                Button(
                    onClick = onAdd,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SmashingAmber,
                        contentColor = SmashingAmberInk
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("add_item_${item.id}")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add ${item.name}", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(2.dp))
                    Text("ADD", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SmashingAmberSoft,
                    border = BorderStroke(1.2.dp, SmashingAmber)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onRemove,
                            modifier = Modifier.testTag("dec_item_${item.id}")
                        ) {
                            Icon(
                                Icons.Rounded.Remove,
                                contentDescription = "Remove one ${item.name}",
                                tint = GlassInkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = "$qty",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = GlassInkPrimary
                        )
                        IconButton(
                            onClick = onAdd,
                            modifier = Modifier.testTag("inc_item_${item.id}")
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = "Add one more ${item.name}",
                                tint = GlassInkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckoutBottomSheetContent(
    state: MainUiState,
    viewModel: MainViewModel,
    onClose: () -> Unit
) {
    val askPaymentType = state.settings.showPaymentOptions
    val defaultPaymentMode = if (askPaymentType) {
        SmashingRepository.PAYMENT_MODE_UNPAID
    } else {
        SmashingRepository.PAYMENT_MODE_CASH
    }
    var paymentMode by remember(askPaymentType) { mutableStateOf(defaultPaymentMode) }
    var customerName by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var printBill by remember(state.settings.printBillOnSubmit) { mutableStateOf(state.settings.printBillOnSubmit) }
    var printKot by remember(state.settings.printKotOnSubmit) { mutableStateOf(state.settings.printKotOnSubmit) }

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
            Text("Order Summary", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
            TextButton(onClick = {
                viewModel.clearCart()
                onClose()
            }) {
                Text("Clear Cart", color = SmashingRed, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(
                items = state.cart,
                key = { idx, it -> "${it.menuItem.id}_${it.addonSignature}_$idx" }
            ) { _, line ->
                CartLineCustomizationCard(
                    line = line,
                    availableAddons = state.settings.addons,
                    onDecrement = { viewModel.updateCartLineQty(line, -1) },
                    onIncrement = { viewModel.updateCartLineQty(line, 1) },
                    onToggleCustomAddon = { unitIdx, addon ->
                        viewModel.toggleLineUnitCustomAddon(line, unitIdx, addon)
                    },
                    showLineTotal = true,
                    tagPrefix = "checkout_line"
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        if (askPaymentType) {
            Text(
                text = "Payment Mode",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    listOf(
                        Triple(SmashingRepository.PAYMENT_MODE_UNPAID, Icons.Rounded.Schedule, "checkout_pay_unpaid"),
                        Triple(SmashingRepository.PAYMENT_MODE_UPI, Icons.Rounded.QrCode2, "checkout_pay_upi"),
                        Triple(SmashingRepository.PAYMENT_MODE_CASH, Icons.Rounded.Payments, "checkout_pay_cash")
                    )
                ) { (mode, icon, tag) ->
                    val selected = paymentMode == mode
                    val selectedBg = when (mode) {
                        SmashingRepository.PAYMENT_MODE_UPI -> SmashingBlueSoft
                        SmashingRepository.PAYMENT_MODE_CASH -> SmashingGreenSoft
                        else -> SmashingAmberSoft
                    }
                    val selectedFg = when (mode) {
                        SmashingRepository.PAYMENT_MODE_UPI -> SmashingBlue
                        SmashingRepository.PAYMENT_MODE_CASH -> SmashingGreen
                        else -> GlassInkPrimary
                    }
                    FilterChip(
                        selected = selected,
                        onClick = { paymentMode = mode },
                        label = { Text(mode, fontWeight = FontWeight.Bold) },
                        leadingIcon = {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = selectedBg,
                            selectedLabelColor = selectedFg,
                            selectedLeadingIconColor = selectedFg
                        ),
                        modifier = Modifier.testTag(tag)
                    )
                }
            }
        } else {
            Text(
                text = "Payment mode: Cash (default from Settings)",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = SmashingGreen,
                modifier = Modifier.testTag("checkout_default_cash_hint")
            )
        }
        if (!state.settings.showMarkServedStep) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Status: Marked Served automatically on submit",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = SmashingGreen,
                modifier = Modifier.testTag("checkout_auto_served_hint")
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = customerName,
                onValueChange = { customerName = it },
                label = { Text("Customer (opt)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (no onion…)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(8.dp))

        if (state.settings.gstInclusive && state.settings.gstRatePercent > 0.0) {
            UnitEconRow("GST Included (${state.settings.gstRatePercent.toInt()}%)", formatInr(state.cartGst, true))
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Gross Bill", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
            Text(formatInr(state.cartGross, true), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
        }

        if (state.settings.isPrinterActive) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = printBill,
                    onClick = { printBill = !printBill },
                    label = { Text("Print Bill", fontWeight = FontWeight.Bold) },
                    leadingIcon = { Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SmashingGreenSoft,
                        selectedLabelColor = SmashingGreen,
                        selectedLeadingIconColor = SmashingGreen
                    ),
                    modifier = Modifier.testTag("checkout_print_bill_chip")
                )
                FilterChip(
                    selected = printKot,
                    onClick = { printKot = !printKot },
                    label = { Text("Print KOT", fontWeight = FontWeight.Bold) },
                    leadingIcon = { Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SmashingAmber,
                        selectedLabelColor = SmashingAmberInk,
                        selectedLeadingIconColor = SmashingAmberInk
                    ),
                    modifier = Modifier.testTag("checkout_print_kot_chip")
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Button(
            onClick = {
                viewModel.submitOrder(
                    paymentMode = if (askPaymentType) paymentMode else SmashingRepository.PAYMENT_MODE_CASH,
                    customerName = customerName,
                    note = note,
                    printBill = printBill,
                    printKot = printKot
                ) {
                    onClose()
                }
            },
            enabled = !state.isSubmitting && state.cart.isNotEmpty(),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SmashingAmber,
                contentColor = SmashingAmberInk
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("submit_order_button")
        ) {
            if (state.isSubmitting) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = SmashingAmberInk, strokeWidth = 2.dp)
            } else {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Submit Order • ${formatInr(state.cartGross)}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

@Composable
internal fun CartLineCustomizationCard(
    line: CartLine,
    availableAddons: List<AddonOption>,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onToggleCustomAddon: (unitIndex: Int, addon: AddonOption) -> Unit,
    showLineTotal: Boolean,
    tagPrefix: String = "cart_line",
    modifier: Modifier = Modifier
) {
    val activeAddons = line.effectiveAddons
    val hasAddons = activeAddons.isNotEmpty()
    val lineSig = line.addonSignature
    var showAllUnits by remember(line.menuItem.id, lineSig) { mutableStateOf(false) }
    val addonTag = remember(lineSig, activeAddons) { line.addonTags() }
    val chipAddons = remember(availableAddons, activeAddons) {
        val extras = activeAddons.filter { sel -> availableAddons.none { it.id == sel.id } }
        availableAddons + extras
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = if (hasAddons) BorderStroke(1.2.dp, SmashingAmber.copy(alpha = 0.75f)) else null,
        modifier = modifier
            .fillMaxWidth()
            .testTag("${tagPrefix}_${line.menuItem.id}")
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${line.qty}× ${line.menuItem.name}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (addonTag.isNotEmpty()) {
                            StatusPill(
                                text = addonTag,
                                backgroundColor = SmashingAmberSoft,
                                contentColor = SmashingAmberInk
                            )
                        }
                    }
                    Text(
                        text = if (line.qty > 1 && chipAddons.isNotEmpty()) {
                            "${formatInr(line.unitPrice)} ea • Customize each below"
                        } else {
                            "${formatInr(line.unitPrice)} ea"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onDecrement,
                        modifier = Modifier.testTag("${tagPrefix}_dec_${line.menuItem.id}")
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity", modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = if (showLineTotal) formatInr(line.lineTotal) else "${line.qty}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = onIncrement,
                        modifier = Modifier.testTag("${tagPrefix}_inc_${line.menuItem.id}")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase quantity", modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (chipAddons.isNotEmpty()) {
                if (line.qty <= 1) {
                    AddonChipRow(
                        availableAddons = chipAddons,
                        selectedAddonIds = activeAddons.map { it.id }.toSet(),
                        onToggleAddon = { addon -> onToggleCustomAddon(0, addon) },
                        tagPrefix = "${tagPrefix}_${line.menuItem.id}_u0"
                    )
                } else {
                    Spacer(modifier = Modifier.height(6.dp))
                    val visibleCount = if (line.qty <= 4 || showAllUnits) line.qty else 2
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = GlassHighlight,
                        border = BorderStroke(0.6.dp, SmashingAmber.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            for (unitIdx in 0 until visibleCount) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "#${unitIdx + 1}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = GlassInkSecondary,
                                        modifier = Modifier.width(24.dp)
                                    )
                                    AddonChipRow(
                                        availableAddons = chipAddons,
                                        selectedAddonIds = activeAddons.map { it.id }.toSet(),
                                        onToggleAddon = { addon -> onToggleCustomAddon(unitIdx, addon) },
                                        tagPrefix = "${tagPrefix}_${line.menuItem.id}_u$unitIdx",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            if (line.qty > 4) {
                                TextButton(
                                    onClick = { showAllUnits = !showAllUnits },
                                    modifier = Modifier
                                        .align(Alignment.Start)
                                        .testTag("${tagPrefix}_expand_${line.menuItem.id}")
                                ) {
                                    Text(
                                        text = if (showAllUnits) "Show less" else "Customize all ${line.qty} items",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = SmashingBlue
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddonChipRow(
    availableAddons: List<AddonOption>,
    selectedAddonIds: Set<String>,
    onToggleAddon: (AddonOption) -> Unit,
    tagPrefix: String,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        availableAddons.forEach { addon ->
            val selected = addon.id in selectedAddonIds
            val tagSuffix = when (addon.id) {
                AddonOption.ID_EXTRA_CHEESE -> "cheese"
                AddonOption.ID_MAKE_SPICIER -> "spicy"
                else -> addon.id.lowercase()
            }
            val priceLabel = if (addon.price % 1.0 == 0.0) {
                "₹${addon.price.toInt()}"
            } else {
                formatInr(addon.price, true)
            }
            val chipLabel = if (addon.id == AddonOption.ID_EXTRA_CHEESE && addon.name.equals("Extra Cheese", ignoreCase = true)) {
                "+Cheese $priceLabel"
            } else if (addon.id == AddonOption.ID_MAKE_SPICIER && addon.name.equals("Make Spicier", ignoreCase = true)) {
                "Spicier $priceLabel"
            } else {
                "+${addon.name} $priceLabel"
            }
            FilterChip(
                selected = selected,
                onClick = { onToggleAddon(addon) },
                label = { Text(chipLabel, style = MaterialTheme.typography.labelSmall) },
                leadingIcon = if (selected) {
                    {
                        Icon(
                            if (addon.id == AddonOption.ID_MAKE_SPICIER) Icons.Rounded.Whatshot else Icons.Rounded.Star,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                } else null,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = SmashingAmber,
                    selectedLabelColor = SmashingAmberInk,
                    selectedLeadingIconColor = SmashingAmberInk
                ),
                modifier = Modifier.testTag("${tagPrefix}_$tagSuffix")
            )
        }
    }
}

@Composable
private fun UnitEconRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
    }
}
