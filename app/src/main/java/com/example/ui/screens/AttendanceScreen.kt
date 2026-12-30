package com.example.ui.screens

import android.app.TimePickerDialog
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AttendanceEntity
import com.example.data.local.EmployeeEntity
import com.example.ui.components.EntityImageThumbnail
import com.example.ui.components.StatusPill
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassHighlight
import com.example.ui.theme.GlassInkPrimary
import com.example.ui.theme.GlassInkSecondary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SmashingAmber
import com.example.ui.theme.SmashingAmberInk
import com.example.ui.theme.SmashingAmberSoft
import com.example.ui.theme.SmashingBlue
import com.example.ui.theme.SmashingBlueSoft
import com.example.ui.theme.SmashingGreen
import com.example.ui.theme.SmashingGreenSoft
import com.example.ui.theme.SmashingOrange
import com.example.ui.theme.SmashingPurple
import com.example.ui.theme.SmashingRed
import com.example.ui.theme.SmashingRedSoft
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.MainViewModel
import com.example.util.AttendanceUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private const val DEFAULT_CHECK_IN = "14:00"
private const val DEFAULT_CHECK_OUT = "23:00"

private fun isoDateToUtcMillis(dateIso: String): Long? = runCatching {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    fmt.parse(dateIso)?.time
}.getOrNull()

private fun utcMillisToIsoDate(utcMillis: Long): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return fmt.format(Date(utcMillis))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceScreen(
    state: MainUiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val todayIso = remember { viewModel.todayIso() }
    val currentMonthKey = remember { viewModel.currentMonthKey() }

    var showMonthlyTab by remember { mutableStateOf(false) }
    var selectedDateIso by remember { mutableStateOf(todayIso) }
    var selectedMonthKey by remember { mutableStateOf(currentMonthKey) }
    var includePartners by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    val activeStaff = remember(state.employees, includePartners) {
        val active = state.employees.filter { it.status.equals("Active", ignoreCase = true) }
        val filtered = if (includePartners) active else active.filter { !it.role.equals("Partner", ignoreCase = true) }
        filtered.ifEmpty { active }
    }

    val recordsForDate = remember(state.attendanceRecords, selectedDateIso) {
        state.attendanceRecords
            .filter { it.dateIso == selectedDateIso }
            .associateBy { it.employeeId }
    }

    val dailyPresentCount = remember(recordsForDate) {
        recordsForDate.values.count { it.status.equals(AttendanceUtils.STATUS_PRESENT, ignoreCase = true) }
    }
    val dailyAbsentCount = remember(recordsForDate) {
        recordsForDate.values.count { it.status.equals(AttendanceUtils.STATUS_ABSENT, ignoreCase = true) }
    }
    val dailyTotalHours = remember(recordsForDate) {
        recordsForDate.values.sumOf { it.totalHours }
    }

    val monthRecords = remember(state.attendanceRecords, selectedMonthKey) {
        state.attendanceRecords
            .filter { it.monthKey == selectedMonthKey }
            .sortedWith(compareByDescending<AttendanceEntity> { it.dateIso }.thenBy { it.employeeName })
    }
    val monthlyPresentCount = remember(monthRecords) {
        monthRecords.count { it.status.equals(AttendanceUtils.STATUS_PRESENT, ignoreCase = true) }
    }
    val monthlyAbsentCount = remember(monthRecords) {
        monthRecords.count { it.status.equals(AttendanceUtils.STATUS_ABSENT, ignoreCase = true) }
    }
    val monthlyTotalHours = remember(monthRecords) {
        monthRecords.sumOf { it.totalHours }
    }

    val staffMonthSummary = remember(monthRecords) {
        monthRecords.groupBy { it.employeeId }.map { (empId, entries) ->
            val name = entries.firstOrNull()?.employeeName ?: empId
            val role = entries.firstOrNull()?.role.orEmpty()
            val presentDays = entries.count { it.status.equals(AttendanceUtils.STATUS_PRESENT, ignoreCase = true) }
            val absentDays = entries.count { it.status.equals(AttendanceUtils.STATUS_ABSENT, ignoreCase = true) }
            val totalHrs = entries.sumOf { it.totalHours }
            StaffMonthlySummary(empId, name, role, presentDays, absentDays, totalHrs)
        }.sortedByDescending { it.totalHours }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Spacer(modifier = Modifier.height(8.dp))

        // Frosted glass segmented toggle: Daily vs Monthly
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                false to "Daily Mark",
                true to "Monthly Report"
            ).forEach { (isMonthly, label) ->
                val active = showMonthlyTab == isMonthly
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) GlassHighlight else Color.Transparent,
                    shadowElevation = if (active) 2.dp else 0.dp,
                    border = if (active) BorderStroke(1.dp, SmashingAmber) else null,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showMonthlyTab = isMonthly }
                        .testTag(if (isMonthly) "attendance_tab_monthly" else "attendance_tab_daily")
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

        Spacer(modifier = Modifier.height(8.dp))

        if (!showMonthlyTab) {
            // Date picker strip
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, GlassBorder),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { selectedDateIso = AttendanceUtils.shiftDateIso(selectedDateIso, -1) },
                        modifier = Modifier.testTag("attendance_prev_day")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "Previous day",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SmashingAmberSoft,
                        border = BorderStroke(1.dp, SmashingAmber.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showDatePicker = true }
                            .testTag("attendance_date_picker_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = "Pick date",
                                tint = SmashingAmberInk,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = AttendanceUtils.formatDisplayDate(selectedDateIso),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = SmashingAmberInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = { selectedDateIso = AttendanceUtils.shiftDateIso(selectedDateIso, 1) },
                        modifier = Modifier.testTag("attendance_next_day")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Next day",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (selectedDateIso != todayIso) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = { selectedDateIso = todayIso },
                        modifier = Modifier.testTag("attendance_jump_today")
                    ) {
                        Text("Jump to Today", fontWeight = FontWeight.Bold, color = SmashingBlue)
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(6.dp))
            }

            // Daily summary strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AttendanceKpiChip(
                    label = "Present",
                    value = "$dailyPresentCount",
                    bg = SmashingGreenSoft,
                    fg = SmashingGreen,
                    modifier = Modifier.weight(1f)
                )
                AttendanceKpiChip(
                    label = "Absent",
                    value = "$dailyAbsentCount",
                    bg = SmashingRedSoft,
                    fg = SmashingRed,
                    modifier = Modifier.weight(1f)
                )
                AttendanceKpiChip(
                    label = "Total Hrs",
                    value = AttendanceUtils.formatDurationFromHours(dailyTotalHours),
                    bg = SmashingBlueSoft,
                    fg = SmashingBlue,
                    modifier = Modifier.weight(1.15f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Staff (${activeStaff.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                FilterChip(
                    selected = includePartners,
                    onClick = { includePartners = !includePartners },
                    label = { Text("Include Partners", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SmashingAmber,
                        selectedLabelColor = SmashingAmberInk
                    ),
                    modifier = Modifier.testTag("attendance_include_partners_chip")
                )
            }

            if (activeStaff.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.EventAvailable,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No active staff yet",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Add staff under Spend → Team to start marking attendance.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = activeStaff,
                        key = { "${it.id}_$selectedDateIso" },
                        contentType = { "attendance_card" }
                    ) { emp ->
                        AttendanceEmployeeCard(
                            employee = emp,
                            dateIso = selectedDateIso,
                            existing = recordsForDate[emp.id],
                            isSubmitting = state.isSubmitting,
                            onSave = { status, checkIn, checkOut, notes ->
                                viewModel.saveAttendance(
                                    employee = emp,
                                    dateIso = selectedDateIso,
                                    status = status,
                                    checkInTime = checkIn,
                                    checkOutTime = checkOut,
                                    notes = notes
                                )
                            },
                            onDelete = { record ->
                                viewModel.deleteAttendance(
                                    attendanceId = record.attendanceId,
                                    label = "${emp.name} (${AttendanceUtils.formatShortDate(selectedDateIso)})"
                                )
                            }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(20.dp)) }
                }
            }
        } else {
            // Monthly Report View
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, GlassBorder),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { selectedMonthKey = AttendanceUtils.shiftMonthKey(selectedMonthKey, -1) },
                        modifier = Modifier.testTag("attendance_prev_month")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "Previous month",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = AttendanceUtils.formatMonthLabel(selectedMonthKey),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = GlassInkPrimary
                    )
                    IconButton(
                        onClick = { selectedMonthKey = AttendanceUtils.shiftMonthKey(selectedMonthKey, 1) },
                        modifier = Modifier.testTag("attendance_next_month")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Next month",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AttendanceKpiChip(
                    label = "Present Days",
                    value = "$monthlyPresentCount",
                    bg = SmashingGreenSoft,
                    fg = SmashingGreen,
                    modifier = Modifier.weight(1f)
                )
                AttendanceKpiChip(
                    label = "Absent Days",
                    value = "$monthlyAbsentCount",
                    bg = SmashingRedSoft,
                    fg = SmashingRed,
                    modifier = Modifier.weight(1f)
                )
                AttendanceKpiChip(
                    label = "Total Hrs",
                    value = AttendanceUtils.formatDurationFromHours(monthlyTotalHours),
                    bg = SmashingBlueSoft,
                    fg = SmashingBlue,
                    modifier = Modifier.weight(1.15f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (monthRecords.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No attendance marked this month",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Switch to Daily Mark to record check-in, check-out, or absent days.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text(
                            text = "Staff Summary",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    items(
                        items = staffMonthSummary,
                        key = { "sum_${it.employeeId}_$selectedMonthKey" },
                        contentType = { "attendance_summary" }
                    ) { sum ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, GlassBorder),
                            shadowElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sum.employeeName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (sum.role.isNotBlank()) {
                                        Text(
                                            text = sum.role,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusPill("${sum.presentDays} Present", SmashingGreenSoft, SmashingGreen)
                                        StatusPill("${sum.absentDays} Absent", SmashingRedSoft, SmashingRed)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = AttendanceUtils.formatDurationFromHours(sum.totalHours),
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = SmashingBlue
                                    )
                                    Text(
                                        text = AttendanceUtils.formatHoursDecimal(sum.totalHours),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Date-Wise Log (${monthRecords.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    items(
                        items = monthRecords,
                        key = { it.attendanceId },
                        contentType = { "attendance_history" }
                    ) { rec ->
                        val isAbsent = rec.status.equals(AttendanceUtils.STATUS_ABSENT, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (isAbsent) SmashingRed.copy(alpha = 0.35f) else GlassBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedDateIso = rec.dateIso
                                    showMonthlyTab = false
                                }
                                .testTag("attendance_log_${rec.attendanceId}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        StatusPill(
                                            text = AttendanceUtils.formatShortDate(rec.dateIso),
                                            backgroundColor = SmashingAmberSoft,
                                            contentColor = SmashingAmberInk
                                        )
                                        StatusPill(
                                            text = if (isAbsent) "ABSENT" else "PRESENT",
                                            backgroundColor = if (isAbsent) SmashingRedSoft else SmashingGreenSoft,
                                            contentColor = if (isAbsent) SmashingRed else SmashingGreen
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = rec.employeeName,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (isAbsent) {
                                            rec.notes.ifBlank { "Marked Absent" }
                                        } else {
                                            val span = "${AttendanceUtils.formatTime12h(rec.checkInTime)} – ${AttendanceUtils.formatTime12h(rec.checkOutTime)}"
                                            if (rec.notes.isNotBlank()) "$span • ${rec.notes}" else span
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (isAbsent) "0h" else AttendanceUtils.formatDurationFromHours(rec.totalHours),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isAbsent) SmashingRed else SmashingGreen
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    SyncStatusIcon(syncStatus = rec.syncStatus)
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(20.dp)) }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = isoDateToUtcMillis(selectedDateIso)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            selectedDateIso = utcMillisToIsoDate(millis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Select", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

private data class StaffMonthlySummary(
    val employeeId: String,
    val employeeName: String,
    val role: String,
    val presentDays: Int,
    val absentDays: Int,
    val totalHours: Double
)

@Composable
private fun AttendanceKpiChip(
    label: String,
    value: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = fg.copy(alpha = 0.85f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AttendanceEmployeeCard(
    employee: EmployeeEntity,
    dateIso: String,
    existing: AttendanceEntity?,
    isSubmitting: Boolean,
    onSave: (status: String, checkIn: String, checkOut: String, notes: String) -> Unit,
    onDelete: (AttendanceEntity) -> Unit
) {
    val context = LocalContext.current

    var status by remember(employee.id, dateIso, existing?.updatedAtMs) {
        mutableStateOf(existing?.status ?: AttendanceUtils.STATUS_PRESENT)
    }
    var checkIn by remember(employee.id, dateIso, existing?.updatedAtMs) {
        mutableStateOf(existing?.checkInTime?.takeIf { it.isNotBlank() } ?: DEFAULT_CHECK_IN)
    }
    var checkOut by remember(employee.id, dateIso, existing?.updatedAtMs) {
        mutableStateOf(existing?.checkOutTime?.takeIf { it.isNotBlank() } ?: DEFAULT_CHECK_OUT)
    }
    var notes by remember(employee.id, dateIso, existing?.updatedAtMs) {
        mutableStateOf(existing?.notes.orEmpty())
    }

    val isAbsent = status.equals(AttendanceUtils.STATUS_ABSENT, ignoreCase = true)
    val workedHours = AttendanceUtils.calculateWorkedHours(status, checkIn, checkOut)
    val isOvernight = remember(isAbsent, checkIn, checkOut) {
        if (isAbsent) false else {
            val inM = AttendanceUtils.parseMinutes(checkIn)
            val outM = AttendanceUtils.parseMinutes(checkOut)
            inM != null && outM != null && outM < inM
        }
    }
    val hasUnsavedChanges = existing == null ||
        !existing.status.equals(status, ignoreCase = true) ||
        (!isAbsent && (existing.checkInTime != checkIn || existing.checkOutTime != checkOut)) ||
        existing.notes != notes.trim()

    fun openTimePicker(currentTime: String, onPicked: (String) -> Unit) {
        val mins = AttendanceUtils.parseMinutes(currentTime) ?: (14 * 60)
        TimePickerDialog(
            context,
            { _, hour, minute -> onPicked(AttendanceUtils.formatTime24h(hour, minute)) },
            mins / 60,
            mins % 60,
            false
        ).show()
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        border = BorderStroke(
            width = if (existing != null) 1.3.dp else 1.dp,
            color = when {
                existing != null && isAbsent -> SmashingRed.copy(alpha = 0.55f)
                existing != null -> SmashingGreen.copy(alpha = 0.55f)
                else -> GlassBorder
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("attendance_card_${employee.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    EntityImageThumbnail(
                        imagePath = employee.imageUri,
                        contentDescription = employee.name,
                        fallbackIcon = Icons.Rounded.Person,
                        fallbackBg = if (isAbsent) SmashingRedSoft else SmashingAmberSoft,
                        fallbackTint = if (isAbsent) SmashingRed else SmashingAmberInk,
                        size = 44.dp,
                        cornerRadius = 12.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = employee.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = employee.role,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (existing != null) {
                                StatusPill(
                                    text = if (existing.status == AttendanceUtils.STATUS_ABSENT) "SAVED ABSENT" else "SAVED",
                                    backgroundColor = if (existing.status == AttendanceUtils.STATUS_ABSENT) SmashingRedSoft else SmashingGreenSoft,
                                    contentColor = if (existing.status == AttendanceUtils.STATUS_ABSENT) SmashingRed else SmashingGreen
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (existing != null) {
                        SyncStatusIcon(syncStatus = existing.syncStatus)
                        IconButton(
                            onClick = { onDelete(existing) },
                            modifier = Modifier.testTag("attendance_clear_${employee.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Clear attendance for ${employee.name}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Present / Absent toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isAbsent) {
                    Button(
                        onClick = { status = AttendanceUtils.STATUS_PRESENT },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SmashingGreen,
                            contentColor = PureWhite
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("attendance_present_${employee.id}")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Present", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { status = AttendanceUtils.STATUS_ABSENT },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SmashingRed.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SmashingRed),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("attendance_absent_${employee.id}")
                    ) {
                        Icon(Icons.Rounded.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Absent", fontWeight = FontWeight.Bold)
                    }
                } else {
                    OutlinedButton(
                        onClick = { status = AttendanceUtils.STATUS_PRESENT },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SmashingGreen.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SmashingGreen),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("attendance_present_${employee.id}")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Present", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { status = AttendanceUtils.STATUS_ABSENT },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SmashingRed,
                            contentColor = PureWhite
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("attendance_absent_${employee.id}")
                    ) {
                        Icon(Icons.Rounded.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Absent", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (!isAbsent) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { openTimePicker(checkIn) { checkIn = it } },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("attendance_checkin_${employee.id}")
                    ) {
                        Icon(Icons.Rounded.Login, contentDescription = "Pick check-in time", tint = SmashingGreen, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(horizontalAlignment = Alignment.Start) {
                            Text("Check In", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = AttendanceUtils.formatTime12h(checkIn),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { openTimePicker(checkOut) { checkOut = it } },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("attendance_checkout_${employee.id}")
                    ) {
                        Icon(Icons.Rounded.Logout, contentDescription = "Pick check-out time", tint = SmashingBlue, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(horizontalAlignment = Alignment.Start) {
                            Text("Check Out", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = AttendanceUtils.formatTime12h(checkOut),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Live calculated hours badge
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SmashingBlueSoft,
                    border = BorderStroke(0.8.dp, SmashingBlue.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = SmashingBlue, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Worked: ${AttendanceUtils.formatDurationFromHours(workedHours)} (${AttendanceUtils.formatHoursDecimal(workedHours)})",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = SmashingBlue
                            )
                        }
                        if (isOvernight) {
                            StatusPill("Overnight", SmashingAmberSoft, SmashingAmberInk)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(if (isAbsent) "Reason / Note (optional)" else "Shift note (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("attendance_note_${employee.id}")
            )

            Button(
                onClick = { onSave(status, if (isAbsent) "" else checkIn, if (isAbsent) "" else checkOut, notes.trim()) },
                enabled = !isSubmitting && hasUnsavedChanges,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isAbsent) SmashingRed else SmashingAmber,
                    contentColor = if (isAbsent) PureWhite else SmashingAmberInk
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("attendance_save_${employee.id}")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when {
                        !hasUnsavedChanges -> "Saved & Up to Date"
                        existing != null && isAbsent -> "Update Absent"
                        existing != null -> "Update Attendance"
                        isAbsent -> "Save Absent"
                        else -> "Save Attendance"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun SyncStatusIcon(syncStatus: String) {
    Icon(
        imageVector = when (syncStatus) {
            "SYNCED" -> Icons.Rounded.CloudDone
            "SANDBOX" -> Icons.Rounded.Science
            else -> Icons.Rounded.CloudQueue
        },
        contentDescription = syncStatus,
        tint = when (syncStatus) {
            "SYNCED" -> SmashingGreen
            "SANDBOX" -> SmashingPurple
            else -> SmashingOrange
        },
        modifier = Modifier.size(16.dp)
    )
}
