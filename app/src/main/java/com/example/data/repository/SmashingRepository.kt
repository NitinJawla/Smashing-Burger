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
        paymentMode: String,
        customerName: String,
        note: String
    ): SalesOrderEntity {
        val cfg = settingsStore.settingsFlow.first()
        val now = System.currentTimeMillis()
        val dateIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(now))
        val monthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(now))
        val prefix = if (isTestingMode) "TEST" else "SB"
        val orderId = "$prefix-${SimpleDateFormat("yyMMdd-HHmmss", Locale.US).format(Date(now))}-${UUID.randomUUID().toString().take(3).uppercase()}"

        val totals = computeOrderTotals(cartLines, cfg.gstInclusive, cfg.gstRatePercent)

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
            paymentMode = paymentMode,
            customerName = customerName.trim(),
            note = note.trim(),
            orderStatus = "PENDING",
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

        return sheetsClient.fetchSnapshot(cfg.appsScriptUrl).fold(
            onSuccess = { snap ->
                if (snap.menuItems.isNotEmpty()) {
                    val existingImages = dao.getAllMenuItems().associate { it.id to it.imageUri }
                    dao.upsertMenuItems(
                        snap.menuItems.map { item ->
                            item.copy(imageUri = existingImages[item.id].orEmpty())
                        }
                    )
                }
                if (snap.employees.isNotEmpty()) {
                    val existingImages = dao.getAllEmployees().associate { it.id to it.imageUri }
                    dao.upsertEmployees(
                        snap.employees.map { emp ->
                            emp.copy(imageUri = existingImages[emp.id].orEmpty())
                        }
                    )
                }
                val msg = "Synced! Pushed ${flush.syncedCount} updates • Menu ${snap.menuItems.size}, Staff ${snap.employees.size}"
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
    }

    suspend fun saveGstSettings(inclusive: Boolean, rate: Double) = settingsStore.saveGstSettings(inclusive, rate)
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
    suspend fun saveInstalledReleaseTag(tag: String) = settingsStore.saveInstalledReleaseTag(tag)
    suspend fun saveSelectedIconId(iconId: String) = settingsStore.saveSelectedIconId(iconId)
}
