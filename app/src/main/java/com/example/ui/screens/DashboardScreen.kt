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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MoneyOff
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.MonthlyBarPoint
import com.example.ui.components.OwnerSpendSplitBar
import com.example.ui.components.RevenueVsExpenseBarChart
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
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

private val MONTH_NAMES = listOf(
    "01" to "Jan", "02" to "Feb", "03" to "Mar", "04" to "Apr",
    "05" to "May", "06" to "Jun", "07" to "Jul", "08" to "Aug",
    "09" to "Sep", "10" to "Oct", "11" to "Nov", "12" to "Dec"
)

@Composable
fun DashboardScreen(
    state: MainUiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val today = remember { viewModel.todayIso() }
    val currentMonth = remember { viewModel.currentMonthKey() }
    val currentYear = remember { viewModel.currentYearKey() }

    val availableYears = remember(state.salesOrders, state.expenses, currentYear) {
        (state.salesOrders.map { it.yearKey } +
            state.expenses.map { it.yearKey } +
            listOf(currentYear))
            .filter { it.length == 4 }
            .distinct()
            .sortedDescending()
    }
    var selectedYear by remember(currentYear) { mutableStateOf(currentYear) }
    if (selectedYear !in availableYears && availableYears.isNotEmpty()) {
        selectedYear = availableYears.first()
    }

    val filteredOrders = remember(state.timeframe, state.salesOrders, today, currentMonth, selectedYear) {
        when (state.timeframe) {
            DashboardTimeframe.TODAY -> state.salesOrders.filter { it.dateIso == today }
            DashboardTimeframe.THIS_MONTH -> state.salesOrders.filter { it.monthKey == currentMonth }
            DashboardTimeframe.THIS_YEAR -> state.salesOrders.filter { it.yearKey == selectedYear }
            DashboardTimeframe.ALL_TIME -> state.salesOrders
        }
    }

    val filteredExpenses = remember(state.timeframe, state.expenses, today, currentMonth, selectedYear) {
        when (state.timeframe) {
            DashboardTimeframe.TODAY -> state.expenses.filter { it.dateIso == today }
            DashboardTimeframe.THIS_MONTH -> state.expenses.filter { it.monthKey == currentMonth }
            DashboardTimeframe.THIS_YEAR -> state.expenses.filter { it.yearKey == selectedYear }
            DashboardTimeframe.ALL_TIME -> state.expenses
        }
    }

    val (displaySales, displayContribution, displayGrossProfit, displayItemsRaw) = remember(filteredOrders) {
        var sales = 0.0
        var contrib = 0.0
        var grossProfit = 0.0
        var items = 0
        for (o in filteredOrders) {
            sales += o.grossAmount
            contrib += o.netProfit
            grossProfit += (o.netRevenue - o.totalCogs)
            items += o.totalQty
        }
        listOf(sales, contrib, grossProfit, items.toDouble())
    }
    val displayItems = displayItemsRaw.toInt()

    val (displayExp, jatinTotal, aakashTotal, cartCashTotal) = remember(filteredExpenses) {
        var total = 0.0
        var jatin = 0.0
        var aakash = 0.0
        var cart = 0.0
        for (e in filteredExpenses) {
            total += e.amount
            when (e.paidBy) {
                "Jatin" -> jatin += e.amount
                "Aakash" -> aakash += e.amount
                "Cart Cash" -> cart += e.amount
            }
        }
        listOf(total, jatin, aakash, cart)
    }
    val displayOperatingProfit = displayGrossProfit - displayExp

    // Monthly chart points for the selected year (shows months with activity, or current month if empty)
    val chartPoints = remember(state.salesOrders, state.expenses, selectedYear) {
        val salesByMonth = mutableMapOf<String, Double>()
        for (o in state.salesOrders) {
            if (o.yearKey == selectedYear) {
                salesByMonth[o.monthKey] = (salesByMonth[o.monthKey] ?: 0.0) + o.grossAmount
            }
        }
        val expByMonth = mutableMapOf<String, Double>()
        for (e in state.expenses) {
            if (e.yearKey == selectedYear) {
                expByMonth[e.monthKey] = (expByMonth[e.monthKey] ?: 0.0) + e.amount
            }
        }

        val activeMonths = (salesByMonth.keys + expByMonth.keys).distinct().sorted()
        activeMonths.map { mk ->
            val mm = mk.takeLast(2)
            val label = MONTH_NAMES.find { it.first == mm }?.second ?: mm
            MonthlyBarPoint(
                label = label,
                revenue = salesByMonth[mk] ?: 0.0,
                expenses = expByMonth[mk] ?: 0.0
            )
        }
    }

    val bestSellers = remember(filteredOrders, state.settings.gstInclusive, state.settings.gstRatePercent) {
        state.computeBestSellers(filteredOrders)
    }

    val activePayroll = if (state.monthlyPayrollTotal > 0.0) state.monthlyPayrollTotal else state.settings.monthlyLabourBudget

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Timeframe chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DashboardTimeframe.entries) { tf ->
                    val label = if (tf == DashboardTimeframe.THIS_YEAR) "Year $selectedYear" else tf.label
                    FilterChip(
                        selected = state.timeframe == tf,
                        onClick = { viewModel.setTimeframe(tf) },
                        label = { Text(label, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SmashingAmber,
                            selectedLabelColor = SmashingAmberInk
                        )
                    )
                }
            }
        }

        // Year switcher (for multi-year decade-long operation)
        if (availableYears.size > 1 || state.timeframe == DashboardTimeframe.THIS_YEAR) {
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        Icon(
                            Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    items(availableYears) { yr ->
                        FilterChip(
                            selected = selectedYear == yr,
                            onClick = {
                                selectedYear = yr
                                viewModel.setTimeframe(DashboardTimeframe.THIS_YEAR)
                            },
                            label = { Text(yr, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SmashingBlueSoft,
                                selectedLabelColor = SmashingBlue
                            )
                        )
                    }
                }
            }
        }

        // 4 KPI Cards (100% live — starts fresh at ₹0)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        label = "Revenue",
                        value = formatInr(displaySales),
                        caption = "${filteredOrders.size} order${if (filteredOrders.size == 1) "" else "s"}",
                        icon = Icons.Rounded.TrendingUp,
                        accentColor = SmashingGreen,
                        accentBg = SmashingGreenSoft,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        label = "Expenses",
                        value = formatInr(displayExp),
                        caption = "${filteredExpenses.size} entr${if (filteredExpenses.size == 1) "y" else "ies"}",
                        icon = Icons.Rounded.MoneyOff,
                        accentColor = SmashingRed,
                        accentBg = SmashingRedSoft,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val netVal = if (state.timeframe == DashboardTimeframe.TODAY && displayExp == 0.0) {
                        displayContribution
                    } else {
                        displayOperatingProfit
                    }
                    val isPositive = netVal >= 0
                    KpiMetricCard(
                        label = if (state.timeframe == DashboardTimeframe.TODAY && displayExp == 0.0) "Order Margin" else "Net Profit",
                        value = formatInr(netVal),
                        caption = if (displaySales == 0.0 && displayExp == 0.0) "Fresh start" else if (isPositive) "Profitable period" else "Expenses > Margin",
                        icon = Icons.Rounded.AccountBalance,
                        accentColor = if (isPositive) SmashingGreen else SmashingOrange,
                        accentBg = if (isPositive) SmashingGreenSoft else SmashingOrangeSoft,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        label = "Items Sold",
                        value = displayItems.toString(),
                        caption = if (displayItems > 0) "Avg ${formatInr(displaySales / displayItems)}/item" else "No orders yet",
                        icon = Icons.Rounded.ReceiptLong,
                        accentColor = SmashingBlue,
                        accentBg = SmashingBlueSoft,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Dynamic Monthly Revenue vs Expenses Chart
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Revenue vs. Expenses ($selectedYear)",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "Live monthly performance partitioned by year",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (chartPoints.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Rounded.BarChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Fresh Ledger Ready for $selectedYear",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Log your first order in POS or expense in Spend to populate monthly charts automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    } else {
                        RevenueVsExpenseBarChart(points = chartPoints)
                    }
                }
            }
        }

        // Labour Sensitivity Card (computed live from active staff payroll)
        item {
            val monthlyVol = if (displayItems > 0 && state.timeframe == DashboardTimeframe.THIS_MONTH) displayItems else 1000
            val labourPerItem = activePayroll / monthlyVol.coerceAtLeast(1)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SmashingAmberSoft,
                border = BorderStroke(1.5.dp, SmashingAmber),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        "Staff Payroll Sensitivity (${formatInr(activePayroll)}/mo)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = SmashingAmberInk
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "At $monthlyVol items/month, payroll adds ${formatInr(labourPerItem, true)} per item. At 1,500 items/month it drops to ${formatInr(activePayroll / 1500.0, true)}.",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = SmashingAmberInk
                    )
                }
            }
        }

        // Live Best Sellers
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
                            "Live Best Sellers",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        if (bestSellers.isNotEmpty()) "Ranked by units sold in selected period" else "No sales logged yet in this period",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (bestSellers.isEmpty()) {
                        Text(
                            "Start placing orders in POS — your top-selling burgers, frankies, and meals will automatically rank here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        bestSellers.forEachIndexed { idx, stat ->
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
                                    Text(
                                        stat.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        "${stat.qty} sold • Rev ${formatInr(stat.revenue)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    text = "+${formatInr(stat.profit)}",
                                    backgroundColor = SmashingGreenSoft,
                                    contentColor = SmashingGreen
                                )
                            }
                        }
                    }
                }
            }
        }

        // Live Owner Spend Split
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Owner Spend Split", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "Live breakdown of logged expenses for the selected period",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OwnerSpendSplitBar(jatinTotal = jatinTotal, aakashTotal = aakashTotal)
                    if (cartCashTotal > 0.0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Cart Cash spent: ${formatInr(cartCashTotal)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}
