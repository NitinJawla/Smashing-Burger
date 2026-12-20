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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.EmployeeEntity
import com.example.ui.components.EntityImageThumbnail
import com.example.ui.components.ImagePickerField
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.theme.SmashingAmber
import com.example.ui.theme.SmashingAmberInk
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
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamSectionView(
    state: MainUiState,
    viewModel: MainViewModel,
    onPaySalary: (EmployeeEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var editingEmployee by remember { mutableStateOf<EmployeeEntity?>(null) }
    var isAddingNew by remember { mutableStateOf(false) }
    var deletingEmployee by remember { mutableStateOf<EmployeeEntity?>(null) }

    val activePayroll = remember(state.employees) {
        state.employees.filter { it.status == "Active" }.sumOf { it.monthlySalary }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ACTIVE PAYROLL",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${formatInr(activePayroll)} / mo",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${state.employees.count { it.status == "Active" }} active • Tap any card to edit photo & details",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { isAddingNew = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SmashingAmber,
                            contentColor = SmashingAmberInk
                        ),
                        modifier = Modifier.testTag("add_employee_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add employee", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        items(state.employees, key = { it.id }) { emp ->
            EmployeeCard(
                employee = emp,
                onEdit = { editingEmployee = emp },
                onPay = { onPaySalary(emp) },
                onDelete = { deletingEmployee = emp }
            )
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (isAddingNew || editingEmployee != null) {
        val target = editingEmployee ?: EmployeeEntity(
            id = "EMP_${UUID.randomUUID().toString().take(6).uppercase()}",
            name = "",
            role = "Chef",
            joiningDate = viewModel.todayIso()
        )
        ModalBottomSheet(
            onDismissRequest = {
                isAddingNew = false
                editingEmployee = null
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            EmployeeEditorSheetContent(
                initial = target,
                isNew = isAddingNew,
                viewModel = viewModel,
                onSave = { updated ->
                    viewModel.saveEmployee(updated) {
                        isAddingNew = false
                        editingEmployee = null
                    }
                },
                onCancel = {
                    isAddingNew = false
                    editingEmployee = null
                }
            )
        }
    }

    if (deletingEmployee != null) {
        val target = deletingEmployee!!
        AlertDialog(
            onDismissRequest = { deletingEmployee = null },
            title = { Text("Remove ${target.name}?") },
            text = { Text("This removes ${target.name} from the team directory. Past salary entries in the expense ledger remain safe.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = SmashingRed),
                    onClick = {
                        viewModel.deleteEmployee(target) {
                            deletingEmployee = null
                        }
                    }
                ) { Text("Remove", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deletingEmployee = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun EmployeeCard(
    employee: EmployeeEntity,
    onEdit: () -> Unit,
    onPay: () -> Unit,
    onDelete: () -> Unit
) {
    val (roleBg, roleFg) = when (employee.role) {
        "Chef" -> SmashingBlueSoft to SmashingBlue
        "Partner" -> SmashingGreenSoft to SmashingGreen
        else -> SmashingOrangeSoft to SmashingOrange
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("employee_card_${employee.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EntityImageThumbnail(
                    imagePath = employee.imageUri,
                    contentDescription = "${employee.name} photo",
                    fallbackIcon = Icons.Rounded.Person,
                    fallbackBg = roleBg,
                    fallbackTint = roleFg,
                    size = 56.dp,
                    cornerRadius = 14.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = employee.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        StatusPill(employee.role.uppercase(), roleBg, roleFg)
                        if (employee.status != "Active") {
                            StatusPill("INACTIVE", SmashingRedSoft, SmashingRed)
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = if (employee.monthlySalary > 0) "${formatInr(employee.monthlySalary)} / month" else "Partner / Equity",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (employee.phone.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(employee.phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (employee.notes.isNotBlank()) {
                        Text(employee.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (employee.monthlySalary > 0) {
                    OutlinedButton(
                        onClick = onPay,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pay Salary", fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedButton(
                    onClick = onEdit,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit ${employee.name}", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Edit", fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete ${employee.name}", tint = SmashingRed)
                }
            }
        }
    }
}

@Composable
private fun EmployeeEditorSheetContent(
    initial: EmployeeEntity,
    isNew: Boolean,
    viewModel: MainViewModel,
    onSave: (EmployeeEntity) -> Unit,
    onCancel: () -> Unit
) {
    val roles = listOf("Chef", "Helper", "Cashier", "Manager", "Partner")
    val statuses = listOf("Active", "Inactive")

    var name by remember(initial.id) { mutableStateOf(initial.name) }
    var role by remember(initial.id) { mutableStateOf(initial.role) }
    var phone by remember(initial.id) { mutableStateOf(initial.phone) }
    var salaryText by remember(initial.id) { mutableStateOf(if (initial.monthlySalary > 0) initial.monthlySalary.toInt().toString() else "") }
    var joiningDate by remember(initial.id) { mutableStateOf(initial.joiningDate) }
    var status by remember(initial.id) { mutableStateOf(initial.status) }
    var notes by remember(initial.id) { mutableStateOf(initial.notes) }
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
            text = if (isNew) "Add Team Member" else "Edit ${initial.name}",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        ImagePickerField(
            imagePath = imageUri,
            label = "Employee Photo",
            fallbackIcon = Icons.Rounded.Person,
            onPickUri = { uri ->
                viewModel.persistPickedImage(uri, "employees", initial.id) { savedPath ->
                    imageUri = savedPath
                }
            },
            onRemove = { imageUri = "" },
            testTagPrefix = "employee_image"
        )

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Full Name") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Text("Role", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(roles) { r ->
                FilterChip(
                    selected = role == r,
                    onClick = { role = r },
                    label = { Text(r, fontWeight = FontWeight.SemiBold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SmashingAmber,
                        selectedLabelColor = SmashingAmberInk
                    )
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = salaryText,
                onValueChange = { salaryText = it },
                label = { Text("Monthly Salary (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Phone (opt)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = joiningDate,
                onValueChange = { joiningDate = it },
                label = { Text("Joined (YYYY-MM-DD)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
            statuses.forEach { st ->
                FilterChip(
                    selected = status == st,
                    onClick = { status = st },
                    label = { Text(st, fontWeight = FontWeight.SemiBold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (st == "Active") SmashingGreen else SmashingRed,
                        selectedLabelColor = com.example.ui.theme.PureWhite
                    )
                )
            }
        }

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Notes (shift, advances, bank/UPI…)") },
            singleLine = false,
            maxLines = 2,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = onCancel,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(50.dp)
            ) {
                Text("Cancel", fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            initial.copy(
                                name = name.trim(),
                                role = role,
                                phone = phone.trim(),
                                monthlySalary = salaryText.toDoubleOrNull() ?: 0.0,
                                joiningDate = joiningDate.trim(),
                                status = status,
                                notes = notes.trim(),
                                imageUri = imageUri
                            )
                        )
                    }
                },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SmashingAmber,
                    contentColor = SmashingAmberInk
                ),
                modifier = Modifier.weight(1f).height(50.dp).testTag("save_employee_button")
            ) {
                Text("Save Employee", fontWeight = FontWeight.Bold)
            }
        }
    }
}
