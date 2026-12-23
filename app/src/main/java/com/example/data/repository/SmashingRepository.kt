package com.example.data.repository

import com.example.data.local.AppDao
import com.example.data.local.AppSettings
import com.example.data.local.EmployeeEntity
import com.example.data.local.ExpenseEntryEntity
import com.example.data.local.MenuItemEntity
import com.example.data.local.PendingSyncOpEntity
import com.example.data.local.SalesOrderEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.SmashingSeedData
import com.example.data.remote.GoogleSheetsClient
import com.example.data.remote.UpdateChannel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class SyncFlushResult(
    val syncedCount: Int,
    val remainingCount: Int,
    val lastError: String? = null
)

data class PullSyncResult(
    val ordersTotal: Int = 0,
    val ordersAdded: Int = 0,
    val ordersUpdated: Int = 0,
    val ordersRemoved: Int = 0,
    val expensesTotal: Int = 0,
    val expensesAdded: Int = 0,
    val expensesRemoved: Int = 0,
    val menuCount: Int = 0,
    val employeeCount: Int = 0,
    val salesSupported: Boolean = false,
    val serverVersion: String = ""
) {
    val hasChanges: Boolean
        get() = ordersAdded > 0 || ordersUpdated > 0 || ordersRemoved > 0 || expensesAdded > 0 || expensesRemoved > 0
}

data class CartLine(
    val menuItem: MenuItemEntity,
    val qty: Int,
    val extraCheese: Boolean = false,
    val makeSpicier: Boolean = false
) {
    val addOnUnitPrice: Double
        get() = (if (extraCheese) 20.0 else 0.0) + (if (makeSpicier) 20.0 else 0.0)

    val addOnUnitCogs: Double
        get() = (if (extraCheese) 8.0 else 0.0) + (if (makeSpicier) 2.5 else 0.0)

    val unitPrice: Double get() = menuItem.sellingPrice + addOnUnitPrice
    val unitCogs: Double get() = menuItem.cogs + addOnUnitCogs
    val lineTotal: Double get() = unitPrice * qty
    val lineCogs: Double get() = unitCogs * qty
}

data class OrderTotals(
    val totalQty: Int,
    val gross: Double,
    val gstAmount: Double,
    val netRevenue: Double,
    val totalCogs: Double,
    val netProfit: Double
)

fun computeOrderTotals(lines: List<CartLine>, gstInclusive: Boolean, gstRatePercent: Double): OrderTotals {
    val gross = lines.sumOf { it.lineTotal }
    val rate = if (gstInclusive) gstRatePercent else 0.0
    val netRev = if (rate > 0.0) gross / (1.0 + rate / 100.0) else gross
    val cogs = lines.sumOf { it.lineCogs }
    return OrderTotals(
        totalQty = lines.sumOf { it.qty },
        gross = gross,
        gstAmount = gross - netRev,
        netRevenue = netRev,
        totalCogs = cogs,
        netProfit = netRev - cogs
    )
}

class SmashingRepository(
    private val dao: AppDao,
    private val settingsStore: SettingsDataStore,
    private val sheetsClient: GoogleSheetsClient,
    val isTestingMode: Boolean = false
) {
    private val syncMutex = Mutex()

    val menuItems: Flow<List<MenuItemEntity>> = dao.observeMenuItems()
    val employees: Flow<List<EmployeeEntity>> = dao.observeEmployees()
    val salesOrders: Flow<List<SalesOrderEntity>> = dao.observeSalesOrders()
    val expenses: Flow<List<ExpenseEntryEntity>> = dao.observeExpenses()
    val pendingSyncOpsCount: Flow<Int> = dao.observePendingSyncOpsCount()
    val settings: Flow<AppSettings> = settingsStore.settingsFlow

    suspend fun ensureSeeded() {
        if (dao.countMenuItems() == 0) {
            dao.upsertMenuItems(SmashingSeedData.menuItems)
        }
        if (dao.countEmployees() == 0) {
            dao.upsertEmployees(SmashingSeedData.employees)
        }
    }

    fun parseCartLinesFromOrder(order: SalesOrderEntity, menuItems: List<MenuItemEntity>): List<CartLine> {
        val menuMap = menuItems.associateBy { it.id }
        val result = mutableListOf<CartLine>()
        runCatching {
            val arr = JSONArray(order.itemsJson)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = o.optString("id", "")
                val menuItem = menuMap[id] ?: MenuItemEntity(
                    id = id.ifBlank { "CUSTOM_$i" },
                    name = o.optString("name", "Item"),
                    category = "Custom",
                    description = "",
                    sellingPrice = o.optDouble("unitPrice", 0.0),
                    cogs = o.optDouble("unitCogs", 0.0)
                )
                result.add(
                    CartLine(
                        menuItem = menuItem,
                        qty = o.optInt("qty", 1),
                        extraCheese = o.optBoolean("extraCheese", false),
                        makeSpicier = o.optBoolean("makeSpicier", false)
                    )
                )
            }
        }
        return result
    }

    private fun serializeCartLines(cartLines: List<CartLine>): String {
        val itemsArray = JSONArray()
        for (line in cartLines) {
            itemsArray.put(JSONObject().apply {
                put("id", line.menuItem.id)
                put("name", line.menuItem.name)
                put("qty", line.qty)
                put("unitPrice", line.unitPrice)
                put("unitCogs", line.unitCogs)
                put("extraCheese", line.extraCheese)
                put("makeSpicier", line.makeSpicier)
            })
        }
        return itemsArray.toString()
    }

    private suspend fun queueOp(
        opType: String,
        entityId: String,
        monthKey: String = "",
        payload: String = "",
        replaceTypes: List<String> = listOf(opType)
    ) {
        if (isTestingMode) return
        if (replaceTypes.isNotEmpty()) {
            dao.deleteSyncOpsByEntityAndTypes(entityId, replaceTypes)
        }
        dao.enqueueSyncOp(
            PendingSyncOpEntity(
                opType = opType,
                entityId = entityId,
                monthKey = monthKey,
                payload = payload
            )
        )
    }

    suspend fun submitOrder(
        cartLines: List<CartLine>,
        paymentMode: String = "",
        customerName: String,
        note: String,
        orderStatus: String? = null
    ): SalesOrderEntity {
        val cfg = settingsStore.settingsFlow.first()
        val now = System.currentTimeMillis()
        val dateIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(now))
        val monthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(now))
        val prefix = if (isTestingMode) "TEST" else "SB"
        val orderId = "$prefix-${SimpleDateFormat("yyMMdd-HHmmss", Locale.US).format(Date(now))}-${UUID.randomUUID().toString().take(3).uppercase()}"

        val totals = computeOrderTotals(cartLines, cfg.gstInclusive, cfg.gstRatePercent)
        val effectivePaymentMode = paymentMode.trim().ifBlank {
            if (cfg.showPaymentOptions) PAYMENT_MODE_UNPAID else PAYMENT_MODE_CASH
        }
        val effectiveStatus = if (orderStatus != null) {
            if (orderStatus.equals("SERVED", ignoreCase = true)) "SERVED" else "PENDING"
        } else {
            if (cfg.showMarkServedStep) "PENDING" else "SERVED"
        }

        val order = SalesOrderEntity(
            orderId = orderId,
            timestampMs = now,
            dateIso = dateIso,
            monthKey = monthKey,
            itemsJson = serializeCartLines(cartLines),
            summaryText = cartLines.joinToString(", ") { "${it.qty}× ${it.menuItem.name}" },
            totalQty = totals.totalQty,
            grossAmount = totals.gross,
            gstAmount = totals.gstAmount,
            netRevenue = totals.netRevenue,
            totalCogs = totals.totalCogs,
            netProfit = totals.netProfit,
            paymentMode = effectivePaymentMode,
            customerName = customerName.trim(),
            note = note.trim(),
            orderStatus = effectiveStatus,
            syncStatus = if (isTestingMode) "SANDBOX" else "PENDING"
        )

        dao.insertSalesOrder(order)
        queueOp(
            opType = OP_ORDER_UPSERT,
            entityId = orderId,
            monthKey = monthKey,
            replaceTypes = listOf(OP_ORDER_UPSERT, OP_ORDER_STATUS, OP_ORDER_DELETE)
        )
        return order
    }

    suspend fun toggleOrderStatus(order: SalesOrderEntity): String {
        val nextStatus = if (order.orderStatus == "SERVED") "PENDING" else "SERVED"
        dao.updateOrderStatus(order.orderId, nextStatus)

        if (isTestingMode) {
            dao.updateSalesSyncStatus(order.orderId, "SANDBOX")
            return nextStatus
        }

        // If the full order upsert is already queued, it will read the latest status from Room on flush.
        val hasQueuedUpsert = dao.countPendingOpsForEntity(order.orderId, listOf(OP_ORDER_UPSERT)) > 0
        if (!hasQueuedUpsert) {
            queueOp(
                opType = OP_ORDER_STATUS,
                entityId = order.orderId,
                monthKey = order.monthKey,
                payload = nextStatus,
                replaceTypes = listOf(OP_ORDER_STATUS)
            )
        }
        return nextStatus
    }

    suspend fun updateOrderState(
        order: SalesOrderEntity,
        orderStatus: String,
        paymentMode: String
    ): Pair<String, String> {
        val cleanStatus = if (orderStatus.equals("SERVED", ignoreCase = true)) "SERVED" else "PENDING"
        val cleanPaymentMode = paymentMode.trim().ifBlank { PAYMENT_MODE_UNPAID }
        dao.updateOrderServedWithPayment(order.orderId, cleanStatus, cleanPaymentMode)

        if (isTestingMode) {
            dao.updateSalesSyncStatus(order.orderId, "SANDBOX")
            return cleanStatus to cleanPaymentMode
        }

        // Queue full order upsert so existing Apps Script update_order updates BOTH
        // OrderStatus (Col H) and PaymentMode (Col J) with zero script changes.
        queueOp(
            opType = OP_ORDER_UPSERT,
            entityId = order.orderId,
            monthKey = order.monthKey,
            replaceTypes = listOf(OP_ORDER_UPSERT, OP_ORDER_STATUS)
        )
        return cleanStatus to cleanPaymentMode
    }

    suspend fun markOrderServed(order: SalesOrderEntity, paymentMode: String): String {
        val fallback = paymentMode.trim().ifBlank { PAYMENT_MODE_UPI }
        return updateOrderState(order, "SERVED", fallback).second
    }

    suspend fun updateExistingOrder(
        original: SalesOrderEntity,
        newLines: List<CartLine>,
        paymentMode: String,
        customerName: String,
        note: String,
        orderStatus: String
    ) {
        val cfg = settingsStore.settingsFlow.first()
        val totals = computeOrderTotals(newLines, cfg.gstInclusive, cfg.gstRatePercent)

        val updated = original.copy(
            itemsJson = serializeCartLines(newLines),
            summaryText = newLines.joinToString(", ") { "${it.qty}× ${it.menuItem.name}" },
            totalQty = totals.totalQty,
            grossAmount = totals.gross,
            gstAmount = totals.gstAmount,
            netRevenue = totals.netRevenue,
            totalCogs = totals.totalCogs,
            netProfit = totals.netProfit,
            paymentMode = paymentMode,
            customerName = customerName.trim(),
            note = note.trim(),
            orderStatus = orderStatus,
            syncStatus = if (isTestingMode) "SANDBOX" else "PENDING"
        )

        dao.insertSalesOrder(updated)
        queueOp(
            opType = OP_ORDER_UPSERT,
            entityId = updated.orderId,
            monthKey = updated.monthKey,
            replaceTypes = listOf(OP_ORDER_UPSERT, OP_ORDER_STATUS, OP_ORDER_DELETE)
        )
    }

    suspend fun deleteCancelledOrder(order: SalesOrderEntity) {
        dao.deleteSalesOrder(order.orderId)
        queueOp(
            opType = OP_ORDER_DELETE,
            entityId = order.orderId,
            monthKey = order.monthKey,
            replaceTypes = listOf(OP_ORDER_UPSERT, OP_ORDER_STATUS, OP_ORDER_DELETE)
        )
    }

    suspend fun addExpense(
        category: String,
        description: String,
        paidBy: String,
        amount: Double,
        dateIsoOverride: String? = null
    ) {
        val now = System.currentTimeMillis()
        val dateIso = dateIsoOverride ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(now))
        val monthKey = dateIso.take(7)
        val prefix = if (isTestingMode) "TEXP" else "EXP"
        val expenseId = "$prefix-${SimpleDateFormat("yyMMdd-HHmmss", Locale.US).format(Date(now))}-${UUID.randomUUID().toString().take(3).uppercase()}"

        val entry = ExpenseEntryEntity(
            expenseId = expenseId,
            timestampMs = now,
            dateIso = dateIso,
            monthKey = monthKey,
            category = category,
            description = description.trim(),
            paidBy = paidBy,
            amount = amount,
            syncStatus = if (isTestingMode) "SANDBOX" else "PENDING"
        )
        dao.insertExpense(entry)
        queueOp(
            opType = OP_EXPENSE_UPSERT,
            entityId = expenseId,
            monthKey = monthKey,
            replaceTypes = listOf(OP_EXPENSE_UPSERT, OP_EXPENSE_DELETE)
        )
    }

    suspend fun updateExpense(
        original: ExpenseEntryEntity,
        category: String,
        description: String,
        paidBy: String,
        amount: Double,
        dateIso: String
    ) {
        val cleanDate = dateIso.trim().takeIf { Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(it) } ?: original.dateIso
        val monthKey = cleanDate.take(7)
        val updatedTs = if (cleanDate == original.dateIso) {
            original.timestampMs
        } else {
            runCatching {
                SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).parse("$cleanDate 12:00")?.time
            }.getOrNull() ?: original.timestampMs
        }

        val updated = original.copy(
            timestampMs = updatedTs,
            dateIso = cleanDate,
            monthKey = monthKey,
            category = category.trim().ifBlank { original.category },
            description = description.trim(),
            paidBy = paidBy.trim().ifBlank { original.paidBy },
            amount = amount,
            syncStatus = if (isTestingMode) "SANDBOX" else "PENDING"
        )
        dao.insertExpense(updated)
        queueOp(
            opType = OP_EXPENSE_UPSERT,
            entityId = updated.expenseId,
            monthKey = updated.monthKey,
            replaceTypes = listOf(OP_EXPENSE_UPSERT, OP_EXPENSE_DELETE)
        )
    }

    suspend fun deleteExpense(expense: ExpenseEntryEntity) {
        dao.deleteExpense(expense.expenseId)
        queueOp(
            opType = OP_EXPENSE_DELETE,
            entityId = expense.expenseId,
            monthKey = expense.monthKey,
            replaceTypes = listOf(OP_EXPENSE_UPSERT, OP_EXPENSE_DELETE)
        )
    }

    suspend fun updateMenuItem(item: MenuItemEntity) {
        dao.upsertMenuItem(item)
        queueOp(opType = OP_MENU_UPSERT, entityId = item.id)
    }

    suspend fun saveEmployee(employee: EmployeeEntity) {
        dao.upsertEmployee(employee)
        queueOp(
            opType = OP_EMP_UPSERT,
            entityId = employee.id,
            replaceTypes = listOf(OP_EMP_UPSERT, OP_EMP_DELETE)
        )
    }

    suspend fun deleteEmployee(id: String) {
        dao.deleteEmployee(id)
        queueOp(
            opType = OP_EMP_DELETE,
            entityId = id,
            replaceTypes = listOf(OP_EMP_UPSERT, OP_EMP_DELETE)
        )
    }

    suspend fun flushPendingSyncQueue(): SyncFlushResult {
        if (isTestingMode) return SyncFlushResult(0, 0)
        val cfg = settingsStore.settingsFlow.first()
        if (cfg.appsScriptUrl.isBlank()) {
            val remaining = dao.getPendingSyncOps().size
            return SyncFlushResult(0, remaining, "Database URL not configured")
        }

        return syncMutex.withLock {
            // Backfill any legacy PENDING sales/expenses that don't have a queued op yet.
            for (o in dao.getPendingSalesOrders()) {
                val hasOp = dao.countPendingOpsForEntity(o.orderId, listOf(OP_ORDER_UPSERT, OP_ORDER_STATUS, OP_ORDER_DELETE)) > 0
                if (!hasOp) {
                    dao.enqueueSyncOp(PendingSyncOpEntity(opType = OP_ORDER_UPSERT, entityId = o.orderId, monthKey = o.monthKey))
                }
            }
            for (e in dao.getPendingExpenses()) {
                val hasOp = dao.countPendingOpsForEntity(e.expenseId, listOf(OP_EXPENSE_UPSERT, OP_EXPENSE_DELETE)) > 0
                if (!hasOp) {
                    dao.enqueueSyncOp(PendingSyncOpEntity(opType = OP_EXPENSE_UPSERT, entityId = e.expenseId, monthKey = e.monthKey))
                }
            }

            val ops = dao.getPendingSyncOps()
            if (ops.isEmpty()) return@withLock SyncFlushResult(0, 0)

            var synced = 0
            var lastError: String? = null

            for (op in ops) {
                val res = executeSyncOp(cfg.appsScriptUrl, op)
                if (res.isSuccess) {
                    dao.deleteSyncOp(op.id)
                    when (op.opType) {
                        OP_ORDER_UPSERT, OP_ORDER_STATUS -> dao.updateSalesSyncStatus(op.entityId, "SYNCED")
                        OP_EXPENSE_UPSERT -> dao.updateExpenseSyncStatus(op.entityId, "SYNCED")
                    }
                    synced++
                } else {
                    val errMsg = res.exceptionOrNull()?.localizedMessage ?: "Network error"
                    dao.updateSyncOpFailure(op.id, op.attempts + 1, errMsg)
                    lastError = errMsg
                    // Stop early so slow/offline networks don't spin through every queued item.
                    break
                }
            }

            val remaining = dao.getPendingSyncOps().size
            if (synced > 0) {
                val msg = if (remaining == 0) "Background sync complete ($synced updates)" else "Synced $synced • $remaining queued"
                settingsStore.saveSyncResult(System.currentTimeMillis(), msg)
            } else if (lastError != null) {
                settingsStore.saveSyncResult(cfg.lastSyncEpochMs, "Pending sync ($remaining) — retrying automatically")
            }
            SyncFlushResult(syncedCount = synced, remainingCount = remaining, lastError = lastError)
        }
    }

    private suspend fun executeSyncOp(webAppUrl: String, op: PendingSyncOpEntity): Result<Unit> {
        return when (op.opType) {
            OP_ORDER_UPSERT -> {
                val order = dao.getOrderById(op.entityId) ?: return Result.success(Unit)
                sheetsClient.updateOrder(webAppUrl, order)
            }
            OP_ORDER_STATUS -> {
                val status = op.payload.ifBlank { dao.getOrderById(op.entityId)?.orderStatus ?: "SERVED" }
                sheetsClient.updateOrderStatus(webAppUrl, op.entityId, op.monthKey, status)
            }
            OP_ORDER_DELETE -> sheetsClient.deleteOrder(webAppUrl, op.entityId, op.monthKey)
            OP_EXPENSE_UPSERT -> {
                val expense = dao.getExpenseById(op.entityId) ?: return Result.success(Unit)
                sheetsClient.pushExpense(webAppUrl, expense)
            }
            OP_EXPENSE_DELETE -> sheetsClient.deleteExpense(webAppUrl, op.entityId, op.monthKey)
            OP_MENU_UPSERT -> {
                val item = dao.getMenuItemById(op.entityId) ?: return Result.success(Unit)
                sheetsClient.pushMenuItem(webAppUrl, item)
            }
            OP_EMP_UPSERT -> {
                val emp = dao.getEmployeeById(op.entityId) ?: return Result.success(Unit)
                sheetsClient.pushEmployee(webAppUrl, emp)
            }
            OP_EMP_DELETE -> sheetsClient.deleteEmployee(webAppUrl, op.entityId)
            else -> Result.success(Unit)
        }
    }

    suspend fun pullRemoteUpdates(updateSyncStatus: Boolean = true): Result<PullSyncResult> {
        if (isTestingMode) return Result.success(PullSyncResult())
        val cfg = settingsStore.settingsFlow.first()
        if (cfg.appsScriptUrl.isBlank()) {
            return Result.failure(IllegalStateException("Google Sheets database URL is not configured yet."))
        }

        return syncMutex.withLock {
            sheetsClient.fetchSnapshot(cfg.appsScriptUrl, action = "pull").map { snap ->
                val pendingOrderIds = dao.getPendingSyncEntityIds(
                    listOf(OP_ORDER_UPSERT, OP_ORDER_STATUS, OP_ORDER_DELETE)
                ).toSet()
                val pendingExpenseIds = dao.getPendingSyncEntityIds(
                    listOf(OP_EXPENSE_UPSERT, OP_EXPENSE_DELETE)
                ).toSet()
                val pendingMenuIds = dao.getPendingSyncEntityIds(listOf(OP_MENU_UPSERT)).toSet()
                val pendingEmpIds = dao.getPendingSyncEntityIds(listOf(OP_EMP_UPSERT, OP_EMP_DELETE)).toSet()

                var ordersAdded = 0
                var ordersUpdated = 0
                var ordersRemoved = 0
                if (snap.hasSalesPayload) {
                    val localOrders = dao.getAllSalesOrders().associateBy { it.orderId }
                    val localPendingIds = localOrders.values
                        .filter { it.syncStatus != "SYNCED" }
                        .map { it.orderId }
                        .toSet()
                    val protectedOrderIds = pendingOrderIds + localPendingIds
                    val remoteOrderIds = snap.salesOrders.map { it.orderId }.toSet()

                    val toUpsert = mutableListOf<SalesOrderEntity>()
                    for (remote in snap.salesOrders) {
                        if (remote.orderId in protectedOrderIds) continue
                        val existing = localOrders[remote.orderId]
                        if (existing == null) {
                            toUpsert.add(remote)
                            ordersAdded++
                        } else if (existing != remote) {
                            toUpsert.add(remote)
                            ordersUpdated++
                        }
                    }
                    if (toUpsert.isNotEmpty()) {
                        // Room batch insert keeps updates atomic & fast
                        toUpsert.chunked(200).forEach { dao.insertSalesOrders(it) }
                    }

                    if (snap.salesComplete) {
                        val staleIds = localOrders.values
                            .filter { it.syncStatus == "SYNCED" && it.orderId !in remoteOrderIds && it.orderId !in protectedOrderIds }
                            .map { it.orderId }
                        if (staleIds.isNotEmpty()) {
                            staleIds.chunked(200).forEach { dao.deleteSalesOrdersByIds(it) }
                            ordersRemoved = staleIds.size
                        }
                    }
                }

                var expensesAdded = 0
                var expensesRemoved = 0
                if (snap.hasExpensesPayload) {
                    val localExpenses = dao.getAllExpenses().associateBy { it.expenseId }
                    val localPendingIds = localExpenses.values
                        .filter { it.syncStatus != "SYNCED" }
                        .map { it.expenseId }
                        .toSet()
                    val protectedExpIds = pendingExpenseIds + localPendingIds
                    val remoteExpIds = snap.expenses.map { it.expenseId }.toSet()

                    val toUpsert = mutableListOf<ExpenseEntryEntity>()
                    for (remote in snap.expenses) {
                        if (remote.expenseId in protectedExpIds) continue
                        val existing = localExpenses[remote.expenseId]
                        if (existing == null) {
                            toUpsert.add(remote)
                            expensesAdded++
                        } else if (existing != remote) {
                            toUpsert.add(remote)
                        }
                    }
                    if (toUpsert.isNotEmpty()) {
                        toUpsert.chunked(200).forEach { dao.insertExpenses(it) }
                    }

                    if (snap.expensesComplete) {
                        val staleIds = localExpenses.values
                            .filter { it.syncStatus == "SYNCED" && it.expenseId !in remoteExpIds && it.expenseId !in protectedExpIds }
                            .map { it.expenseId }
                        if (staleIds.isNotEmpty()) {
                            staleIds.chunked(200).forEach { dao.deleteExpensesByIds(it) }
                            expensesRemoved = staleIds.size
                        }
                    }
                }

                if (snap.menuItems.isNotEmpty()) {
                    val existingMenu = dao.getAllMenuItems().associateBy { it.id }
                    val changedMenu = snap.menuItems
                        .filter { it.id !in pendingMenuIds }
                        .map { item -> item.copy(imageUri = existingMenu[item.id]?.imageUri.orEmpty()) }
                        .filter { existingMenu[it.id] != it }
                    if (changedMenu.isNotEmpty()) {
                        dao.upsertMenuItems(changedMenu)
                    }
                }

                if (snap.employees.isNotEmpty()) {
                    val existingEmps = dao.getAllEmployees().associateBy { it.id }
                    val changedEmps = snap.employees
                        .filter { it.id !in pendingEmpIds }
                        .map { emp -> emp.copy(imageUri = existingEmps[emp.id]?.imageUri.orEmpty()) }
                        .filter { existingEmps[it.id] != it }
                    if (changedEmps.isNotEmpty()) {
                        dao.upsertEmployees(changedEmps)
                    }
                }

                val result = PullSyncResult(
                    ordersTotal = snap.salesOrders.size,
                    ordersAdded = ordersAdded,
                    ordersUpdated = ordersUpdated,
                    ordersRemoved = ordersRemoved,
                    expensesTotal = snap.expenses.size,
                    expensesAdded = expensesAdded,
                    expensesRemoved = expensesRemoved,
                    menuCount = snap.menuItems.size,
                    employeeCount = snap.employees.size,
                    salesSupported = snap.hasSalesPayload,
                    serverVersion = snap.serverVersion
                )

                if (updateSyncStatus) {
                    val pendingCount = dao.getPendingSyncOps().size
                    val statusMsg = when {
                        !result.salesSupported -> "Connected (Apps Script v${result.serverVersion.ifBlank { "5.0" }} — update to v5.1 for multi-device orders)"
                        pendingCount > 0 -> "Live synced • $pendingCount queued"
                        else -> "Live synced • ${result.ordersTotal} orders, ${result.expensesTotal} expenses"
                    }
                    settingsStore.saveSyncResult(System.currentTimeMillis(), statusMsg)
                }

                result
            }
        }
    }

    suspend fun syncAllWithSheets(): Result<String> {
        if (isTestingMode) {
            return Result.failure(IllegalStateException("Testing Mode is isolated. Zero changes are sent to Google Sheets."))
        }
        val cfg = settingsStore.settingsFlow.first()
        if (cfg.appsScriptUrl.isBlank()) {
            return Result.failure(IllegalStateException("Google Sheets database URL is not configured yet."))
        }

        val flush = flushPendingSyncQueue()
        if (flush.lastError != null && flush.remainingCount > 0) {
            return Result.failure(IllegalStateException("Saved locally (${flush.remainingCount} queued): ${flush.lastError}"))
        }

        return pullRemoteUpdates(updateSyncStatus = true).fold(
            onSuccess = { pull ->
                val msg = if (!pull.salesSupported) {
                    "Update Google Apps Script to v5.1 & deploy New Version to pull old and other-phone orders."
                } else {
                    "Synced! Pushed ${flush.syncedCount} • ${pull.ordersTotal} orders (+${pull.ordersAdded} new), ${pull.expensesTotal} expenses"
                }
                settingsStore.saveSyncResult(System.currentTimeMillis(), msg)
                Result.success(msg)
            },
            onFailure = { err ->
                settingsStore.saveSyncResult(cfg.lastSyncEpochMs, "Sync error: ${err.message}")
                Result.failure(err)
            }
        )
    }

    companion object {
        const val OP_ORDER_UPSERT = "ORDER_UPSERT"
        const val OP_ORDER_STATUS = "ORDER_STATUS"
        const val OP_ORDER_DELETE = "ORDER_DELETE"
        const val OP_EXPENSE_UPSERT = "EXPENSE_UPSERT"
        const val OP_EXPENSE_DELETE = "EXPENSE_DELETE"
        const val OP_MENU_UPSERT = "MENU_UPSERT"
        const val OP_EMP_UPSERT = "EMP_UPSERT"
        const val OP_EMP_DELETE = "EMP_DELETE"

        const val PAYMENT_MODE_UNPAID = "Unpaid"
        const val PAYMENT_MODE_UPI = "UPI"
        const val PAYMENT_MODE_CASH = "Cash"
    }

    suspend fun saveGstSettings(inclusive: Boolean, rate: Double) = settingsStore.saveGstSettings(inclusive, rate)
    suspend fun saveGstInclusive(inclusive: Boolean) = settingsStore.saveGstInclusive(inclusive)
    suspend fun saveShowPaymentOptions(enabled: Boolean) = settingsStore.saveShowPaymentOptions(enabled)
    suspend fun saveShowMarkServedStep(enabled: Boolean) = settingsStore.saveShowMarkServedStep(enabled)
    suspend fun saveAutoCutEnabled(enabled: Boolean) = settingsStore.saveAutoCutEnabled(enabled)
    suspend fun savePrintBillOnSubmit(enabled: Boolean) = settingsStore.savePrintBillOnSubmit(enabled)
    suspend fun savePrintKotOnSubmit(enabled: Boolean) = settingsStore.savePrintKotOnSubmit(enabled)
    suspend fun savePrinterEnabled(enabled: Boolean) = settingsStore.savePrinterEnabled(enabled)
    suspend fun saveLabourBudget(amount: Double) = settingsStore.saveLabourBudget(amount)
    suspend fun savePrinterSettings(
        name: String,
        mac: String,
        paperWidthChars: Int,
        autoCut: Boolean,
        autoPrintBill: Boolean,
        autoPrintKot: Boolean
    ) = settingsStore.savePrinterSettings(name, mac, paperWidthChars, autoCut, autoPrintBill, autoPrintKot)
    suspend fun saveGitHubConfig(repo: String, token: String, channel: UpdateChannel) =
        settingsStore.saveGitHubConfig(repo, token, channel)
    suspend fun saveUpdateChannel(channel: UpdateChannel) =
        settingsStore.saveUpdateChannel(channel)
    suspend fun saveLastUpdateCheck(epochMs: Long) = settingsStore.saveLastUpdateCheck(epochMs)
    suspend fun saveInstalledLiveTag(tag: String) = settingsStore.saveInstalledLiveTag(tag)
    suspend fun saveInstalledTestingTag(tag: String) = settingsStore.saveInstalledTestingTag(tag)
    suspend fun saveSelectedIconId(iconId: String) = settingsStore.saveSelectedIconId(iconId)
}
