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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MoneyOff
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.SmashingSeedData
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.MonthlyBarPoint
import com.example.ui.components.OwnerSpendSplitBar
import com.example.ui.components.RevenueVsExpenseBarChart
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.components.formatQty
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
import com.example.ui.viewmodel.DashboardTimeframe
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.MainViewModel

@Composable
fun DashboardScreen(
    state: MainUiState,
    viewModel: MainViewModel,
    onJumpToRestock: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { viewModel.todayIso() }
    val opsHistory = remember(state.monthlyHistory) {
        state.monthlyHistory.filter { !it.isCapitalPeriod }
    }

    val liveSalesByMonth = remember(state.salesOrders) {
        state.salesOrders.groupBy { it.monthKey }.mapValues { e -> e.value.sumOf { it.grossAmount } }
    }
    val liveExpByMonth = remember(state.expenses) {
        state.expenses.filter { !it.isHistoricalSeed }.groupBy { it.monthKey }.mapValues { e -> e.value.sumOf { it.amount } }
    }

    val (displaySales, displayExp, displayProfit, displayItems) = remember(
        state.timeframe, state.salesOrders, state.expenses, opsHistory
    ) {
        when (state.timeframe) {
            DashboardTimeframe.TODAY -> {
                val todayOrders = state.salesOrders.filter { it.dateIso == today }
                val todayExp = state.expenses.filter { !it.isHistoricalSeed && it.dateIso == today }
                val rev = todayOrders.sumOf { it.grossAmount }
                val exp = todayExp.sumOf { it.amount }
                val profit = todayOrders.sumOf { it.netProfit }
                val items = todayOrders.sumOf { it.totalQty }
                listOf(rev, exp, profit, items.toDouble())
            }
            DashboardTimeframe.DEC -> {
                val base = opsHistory.find { it.monthKey == "2026-12" }
                val rev = (base?.baseSales ?: 0.0) + (liveSalesByMonth["2026-12"] ?: 0.0)
                val exp = (base?.baseExpenses ?: 0.0) + (liveExpByMonth["2026-12"] ?: 0.0)
                val items = (base?.totalItemsSold ?: 0) + state.salesOrders.filter { it.monthKey == "2026-12" }.sumOf { it.totalQty }
                listOf(rev, exp, rev - exp, items.toDouble())
            }
            DashboardTimeframe.NOV -> {
                val base = opsHistory.find { it.monthKey == "2026-11" }
                val rev = (base?.baseSales ?: 0.0) + (liveSalesByMonth["2026-11"] ?: 0.0)
                val exp = (base?.baseExpenses ?: 0.0) + (liveExpByMonth["2026-11"] ?: 0.0)
                val items = (base?.totalItemsSold ?: 0) + state.salesOrders.filter { it.monthKey == "2026-11" }.sumOf { it.totalQty }
                listOf(rev, exp, rev - exp, items.toDouble())
            }
            DashboardTimeframe.OCT -> {
                val base = opsHistory.find { it.monthKey == "2026-10" }
                val rev = (base?.baseSales ?: 0.0) + (liveSalesByMonth["2026-10"] ?: 0.0)
                val exp = (base?.baseExpenses ?: 0.0) + (liveExpByMonth["2026-10"] ?: 0.0)
                val items = (base?.totalItemsSold ?: 0) + state.salesOrders.filter { it.monthKey == "2026-10" }.sumOf { it.totalQty }
                listOf(rev, exp, rev - exp, items.toDouble())
            }
            DashboardTimeframe.ALL_OPS -> {
                val rev = opsHistory.sumOf { it.baseSales } + state.salesOrders.sumOf { it.grossAmount }
                val exp = opsHistory.sumOf { it.baseExpenses } + state.expenses.filter { !it.isHistoricalSeed }.sumOf { it.amount }
                val items = opsHistory.sumOf { it.totalItemsSold } + state.salesOrders.sumOf { it.totalQty }
                listOf(rev, exp, rev - exp, items.toDouble())
            }
        }
    }

    val chartPoints = remember(opsHistory, liveSalesByMonth, liveExpByMonth) {
        opsHistory.map { m ->
            MonthlyBarPoint(
                label = m.label.replace(" 2026", ""),
                revenue = m.baseSales + (liveSalesByMonth[m.monthKey] ?: 0.0),
                expenses = m.baseExpenses + (liveExpByMonth[m.monthKey] ?: 0.0)
            )
        }
    }

    val jatinTotal = SmashingSeedData.historicalJatinTotal +
        state.expenses.filter { !it.isHistoricalSeed && it.paidBy == "Jatin" }.sumOf { it.amount }
    val aakashTotal = SmashingSeedData.historicalAakashTotal +
        state.expenses.filter { !it.isHistoricalSeed && it.paidBy == "Aakash" }.sumOf { it.amount }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DashboardTimeframe.entries) { tf ->
                    FilterChip(
                        selected = state.timeframe == tf,
                        onClick = { viewModel.setTimeframe(tf) },
                        label = { Text(tf.label, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SmashingAmber,
                            selectedLabelColor = SmashingAmberInk
                        )
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        label = "Revenue",
                        value = formatInr(displaySales),
                        caption = if (state.timeframe == DashboardTimeframe.TODAY) "${state.salesOrders.count { it.dateIso == today }} live orders" else "Incl. attached tracker",
                        icon = Icons.Rounded.TrendingUp,
                        accentColor = SmashingGreen,
                        accentBg = SmashingGreenSoft,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        label = "Expenses",
                        value = formatInr(displayExp),
                        caption = "Kitchen, Chef & Ops",
                        icon = Icons.Rounded.MoneyOff,
                        accentColor = SmashingRed,
                        accentBg = SmashingRedSoft,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val isPositive = displayProfit >= 0
                    KpiMetricCard(
                        label = if (state.timeframe == DashboardTimeframe.TODAY) "Gross Profit" else "Net Balance",
                        value = formatInr(displayProfit),
                        caption = if (isPositive) "Contribution positive" else "Capex / High spend",
                        icon = Icons.Rounded.AccountBalance,
                        accentColor = if (isPositive) SmashingGreen else SmashingOrange,
                        accentBg = if (isPositive) SmashingGreenSoft else SmashingOrangeSoft,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        label = "Items Sold",
                        value = displayItems.toInt().toString(),
                        caption = if (displayItems > 0) "Avg ${formatInr(displaySales / displayItems)}/item" else "No orders yet",
                        icon = Icons.Rounded.ReceiptLong,
                        accentColor = SmashingBlue,
                        accentBg = SmashingBlueSoft,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Revenue vs. Expenses", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "Live Oct–Dec 2026 operating performance + app orders",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    RevenueVsExpenseBarChart(points = chartPoints)
                }
            }
        }

        // High-Contrast Labour-Cost Sensitivity Card (explicit dark ink on soft amber)
        item {
            val monthlyVol = if (displayItems > 0 && state.timeframe != DashboardTimeframe.TODAY) displayItems else 1083.0
            val labourPerItem = state.settings.monthlyLabourBudget / monthlyVol.coerceAtLeast(1.0)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SmashingAmberSoft,
                border = BorderStroke(1.5.dp, SmashingAmber),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        "Chef Labour Sensitivity (${formatInr(state.settings.monthlyLabourBudget)}/mo)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = SmashingAmberInk
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "At ${monthlyVol.toInt()} items/month, labour adds ${formatInr(labourPerItem, true)} per item. At 1,500 items/month it drops to ${formatInr(state.settings.monthlyLabourBudget / 1500.0, true)}.",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = SmashingAmberInk
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = SmashingRed, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (state.salesOrders.isNotEmpty()) "Live Best Sellers" else "Top Profit Champions",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        if (state.salesOrders.isNotEmpty()) "Ranked by orders placed in POS" else "Start taking orders in POS to rank live sales",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    state.bestSellers.forEachIndexed { idx, stat ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(if (idx == 0) SmashingAmber else MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (idx == 0) SmashingAmberInk else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stat.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    if (stat.qty > 0) "${stat.qty} sold • Rev ${formatInr(stat.revenue)}" else "Menu price ${formatInr(stat.revenue)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                text = "+${formatInr(stat.profit)} ${if (stat.qty > 0) "profit" else "/unit"}",
                                backgroundColor = SmashingGreenSoft,
                                contentColor = SmashingGreen
                            )
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (state.lowStockItems.isNotEmpty()) SmashingRed else MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = if (state.lowStockItems.isNotEmpty()) SmashingRed else SmashingGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Low Stock Alerts (${state.lowStockItems.size})", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (state.lowStockItems.isEmpty()) {
                        Text(
                            "All raw materials are above reorder levels.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SmashingGreen
                        )
                    } else {
                        state.lowStockItems.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onJumpToRestock(item.id) }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                                    Text(
                                        "${formatQty(item.currentStock)} ${item.unit} left (Min ${formatQty(item.reorderLevel)})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SmashingRed
                                    )
                                }
                                TextButton(onClick = { onJumpToRestock(item.id) }) {
                                    Text("Restock", color = SmashingRed, fontWeight = FontWeight.Bold)
                                    Icon(Icons.Rounded.ArrowForward, contentDescription = null, tint = SmashingRed, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Operating Spend Split", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "Cumulative Oct–Dec 2026 payments by partner",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OwnerSpendSplitBar(jatinTotal = jatinTotal, aakashTotal = aakashTotal)
                }
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}
