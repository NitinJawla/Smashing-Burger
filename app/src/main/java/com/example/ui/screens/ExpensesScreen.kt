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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ExpenseEntryEntity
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
import com.example.ui.theme.SmashingOrange
import com.example.ui.theme.SmashingOrangeSoft
import com.example.ui.theme.SmashingPurple
import com.example.ui.theme.SmashingRed
import com.example.ui.theme.SmashingRedSoft
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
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
    var expenseToEdit by remember { mutableStateOf<ExpenseEntryEntity?>(null) }
    var expenseToDelete by remember { mutableStateOf<ExpenseEntryEntity?>(null) }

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
                        ExpenseLedgerCard(
                            entry = entry,
                            onEdit = { expenseToEdit = entry }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }

    if (expenseToEdit != null) {
        val target = expenseToEdit!!
        ModalBottomSheet(
            onDismissRequest = { expenseToEdit = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            EditExpenseSheetContent(
                original = target,
                categories = categories,
                payers = payers,
                staffPresets = staffPresets,
                isSubmitting = state.isSubmitting,
                isTestingMode = state.isTestingMode,
                onSave = { cat, desc, payer, amt, dateIso ->
                    viewModel.updateExpense(
                        original = target,
                        category = cat,
                        description = desc,
                        paidBy = payer,
                        amount = amt,
                        dateIso = dateIso
                    ) {
                        expenseToEdit = null
                    }
                },
                onDeleteClick = {
                    expenseToDelete = target
                },
                onCancel = { expenseToEdit = null }
            )
        }
    }

    if (expenseToDelete != null) {
        val target = expenseToDelete!!
        AlertDialog(
            onDismissRequest = { expenseToDelete = null },
            title = { Text("Delete Expense?") },
            text = {
                Text(
                    "Remove \"${target.description}\" (${formatInr(target.amount)}) dated ${target.dateIso}?\n\n" +
                        if (state.isTestingMode) {
                            "Removes from Testing Sandbox only."
                        } else {
                            "This removes the row from the app and from Google Sheets."
                        },
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = SmashingRed, contentColor = PureWhite),
                    onClick = {
                        viewModel.deleteExpense(target)
                        expenseToDelete = null
                        expenseToEdit = null
                    },
                    modifier = Modifier.testTag("confirm_delete_expense_button")
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { expenseToDelete = null }) { Text("Keep") }
            }
        )
    }
}

@Composable
private fun ExpenseLedgerCard(
    entry: ExpenseEntryEntity,
    onEdit: () -> Unit
) {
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
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEdit() }
            .testTag("expense_card_${entry.expenseId}")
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
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Tap to edit expense",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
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
}

@Composable
private fun EditExpenseSheetContent(
    original: ExpenseEntryEntity,
    categories: List<String>,
    payers: List<String>,
    staffPresets: List<String>,
    isSubmitting: Boolean,
    isTestingMode: Boolean,
    onSave: (String, String, String, Double, String) -> Unit,
    onDeleteClick: () -> Unit,
    onCancel: () -> Unit
) {
    val allCategories = remember(original.category, categories) {
        if (categories.any { it.equals(original.category, true) }) categories
        else listOf(original.category) + categories
    }
    val allPayers = remember(original.paidBy, payers) {
        if (payers.any { it.equals(original.paidBy, true) }) payers
        else listOf(original.paidBy) + payers
    }

    var category by remember(original.expenseId) { mutableStateOf(original.category) }
    var description by remember(original.expenseId) { mutableStateOf(original.description) }
    var amountText by remember(original.expenseId) {
        val formatted = if (original.amount % 1.0 == 0.0) original.amount.toLong().toString() else original.amount.toString()
        mutableStateOf(formatted)
    }
    var dateIso by remember(original.expenseId) { mutableStateOf(original.dateIso) }
    var paidBy by remember(original.expenseId) { mutableStateOf(original.paidBy) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Edit Expense", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    text = original.expenseId,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(
                onClick = onDeleteClick,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = SmashingRed),
                border = BorderStroke(1.dp, SmashingRed.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("edit_expense_delete_button")
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete expense", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Delete", fontWeight = FontWeight.Bold)
            }
        }

        Text("Category", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(allCategories) { cat ->
                FilterChip(
                    selected = category.equals(cat, true),
                    onClick = { category = cat },
                    label = { Text(cat, fontWeight = FontWeight.SemiBold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SmashingAmber,
                        selectedLabelColor = SmashingAmberInk
                    )
                )
            }
        }

        if (category.equals("Chef", true)) {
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

        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Description") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("edit_expense_desc_input")
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Amount (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("edit_expense_amount_input")
            )
            OutlinedTextField(
                value = dateIso,
                onValueChange = { dateIso = it },
                label = { Text("Date (YYYY-MM-DD)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("edit_expense_date_input")
            )
        }

        Text("Paid By", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(allPayers) { p ->
                FilterChip(
                    selected = paidBy.equals(p, true),
                    onClick = { paidBy = p },
                    label = { Text(p, fontWeight = FontWeight.SemiBold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SmashingAmber,
                        selectedLabelColor = SmashingAmberInk
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = onCancel,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Text("Cancel", fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    onSave(category, description, paidBy, amt, dateIso)
                },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SmashingAmber,
                    contentColor = SmashingAmberInk
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1.4f)
                    .height(50.dp)
                    .testTag("edit_expense_save_button")
            ) {
                Text(
                    text = if (isTestingMode) "Save Changes" else "Update & Sync",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
