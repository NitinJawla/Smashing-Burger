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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ExpenseEntryEntity
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.theme.SmashingAmber
import com.example.ui.theme.SmashingAmberInk
import com.example.ui.theme.SmashingAmberSoft
import com.example.ui.theme.SmashingBlue
import com.example.ui.theme.SmashingBlueSoft
import com.example.ui.theme.SmashingCharcoal
import com.example.ui.theme.SmashingGoldOnDark
import com.example.ui.theme.SmashingGreen
import com.example.ui.theme.SmashingGreenSoft
import com.example.ui.theme.SmashingOrange
import com.example.ui.theme.SmashingOrangeSoft
import com.example.ui.theme.SmashingPurple
import com.example.ui.theme.SmashingRed
import com.example.ui.theme.SmashingRedSoft
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.MainViewModel

@Composable
fun ExpensesScreen(
    state: MainUiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val categories = listOf("Kitchen", "Chef", "Business", "Rent", "Utilities", "Marketing", "Supplies")
    val staffPresets = remember(state.employees) {
        val activeNonPartners = state.employees.filter { it.status == "Active" && it.role != "Partner" }
        if (activeNonPartners.isNotEmpty()) {
            activeNonPartners.flatMap { listOf("${it.name} Salary", "${it.name} Advance") }
        } else {
            listOf("Vijay Salary", "Manoj Salary", "Rohit Salary")
        }
    }
    val payers = listOf("Aakash", "Jatin", "Cart Cash")

    var showTeamTab by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("Kitchen") }
    var description by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var paidBy by remember { mutableStateOf(state.settings.defaultPaidBy) }
    var filterCat by remember { mutableStateOf("All") }

    val filteredExpenses = remember(state.expenses, filterCat) {
        state.expenses.filter { filterCat == "All" || it.category.equals(filterCat, true) }
    }

    val totalShown = remember(filteredExpenses) { filteredExpenses.sumOf { it.amount } }

    Column(modifier = modifier.fillMaxSize()) {
        Spacer(modifier = Modifier.height(8.dp))
        // Segmented toggle: Expenses vs Team / Employees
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
                color = if (!showTeamTab) SmashingCharcoal else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .clickable { showTeamTab = false }
                    .testTag("spend_tab_expenses")
            ) {
                Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Expenses",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (!showTeamTab) SmashingGoldOnDark else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (showTeamTab) SmashingCharcoal else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .clickable { showTeamTab = true }
                    .testTag("spend_tab_team")
            ) {
                Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Team (${state.employees.size})",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (showTeamTab) SmashingGoldOnDark else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        if (showTeamTab) {
            TeamSectionView(
                state = state,
                viewModel = viewModel,
                onPaySalary = { emp ->
                    selectedCategory = "Chef"
                    description = "${emp.name} Salary"
                    amountText = if (emp.monthlySalary > 0) emp.monthlySalary.toInt().toString() else ""
                    showTeamTab = false
                },
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Log Expense / Salary", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                            }
                            Spacer(modifier = Modifier.height(10.dp))

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(categories) { cat ->
                                    FilterChip(
                                        selected = selectedCategory == cat,
                                        onClick = { selectedCategory = cat },
                                        label = { Text(cat, fontWeight = FontWeight.SemiBold) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = SmashingAmber,
                                            selectedLabelColor = SmashingAmberInk
                                        )
                                    )
                                }
                            }

                            if (selectedCategory == "Chef") {
                                Spacer(modifier = Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(staffPresets) { preset ->
                                        FilterChip(
                                            selected = description == preset,
                                            onClick = { description = preset },
                                            label = { Text(preset, style = MaterialTheme.typography.labelSmall) },
                                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = SmashingBlueSoft,
                                                selectedLabelColor = SmashingBlue
                                            )
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = description,
                                onValueChange = { description = it },
                                label = { Text("Description (Zepto veggies, Rent, Chef salary…)") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("expense_desc_input")
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = amountText,
                                onValueChange = { amountText = it },
                                label = { Text("Amount (₹)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("expense_amount_input")
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(payers) { p ->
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
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    val amt = amountText.toDoubleOrNull() ?: 0.0
                                    viewModel.addExpense(selectedCategory, description, paidBy, amt) {
                                        description = ""
                                        amountText = ""
                                    }
                                },
                                enabled = !state.isSubmitting,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SmashingAmber,
                                    contentColor = SmashingAmberInk
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("save_expense_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (state.isTestingMode) "Save Expense (Sandbox)" else "Add & Sync Expense",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Recent Ledger", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                        Text(
                            text = "Shown: ${formatInr(totalShown)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = SmashingRed
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("All", "Chef", "Kitchen", "Business", "Rent", "Utilities", "Marketing", "Supplies")) { f ->
                            FilterChip(
                                selected = filterCat == f,
                                onClick = { filterCat = f },
                                label = { Text(f, fontWeight = FontWeight.SemiBold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SmashingAmber,
                                    selectedLabelColor = SmashingAmberInk
                                )
                            )
                        }
                    }
                }

                if (filteredExpenses.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No expenses recorded yet. Start fresh by logging kitchen spend, rent, utilities, or staff salaries above.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(filteredExpenses, key = { it.expenseId }) { entry ->
                        ExpenseLedgerCard(entry)
                    }
                }

                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }
}

@Composable
private fun ExpenseLedgerCard(entry: ExpenseEntryEntity) {
    val (bg, fg) = when (entry.category) {
        "Chef" -> SmashingBlueSoft to SmashingBlue
        "Supplies" -> SmashingGreenSoft to SmashingGreen
        "Rent", "Utilities" -> SmashingRedSoft to SmashingRed
        "Business", "Marketing" -> SmashingAmberSoft to SmashingAmberInk
        else -> SmashingOrangeSoft to SmashingOrange
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(entry.category.uppercase(), bg, fg)
                    Text(
                        text = "${entry.dateIso} • ${entry.paidBy}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = entry.description,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatInr(entry.amount),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = SmashingRed
                )
                Icon(
                    imageVector = when (entry.syncStatus) {
                        "SYNCED" -> Icons.Rounded.CloudDone
                        "SANDBOX" -> Icons.Rounded.Science
                        else -> Icons.Rounded.CloudQueue
                    },
                    contentDescription = entry.syncStatus,
                    tint = when (entry.syncStatus) {
                        "SYNCED" -> SmashingGreen
                        "SANDBOX" -> SmashingPurple
                        else -> SmashingOrange
                    },
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
