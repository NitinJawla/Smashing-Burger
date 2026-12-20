package com.example.data.repository

import com.example.data.local.AppDao
import com.example.data.local.AppSettings
import com.example.data.local.EmployeeEntity
import com.example.data.local.ExpenseEntryEntity
import com.example.data.local.MenuItemEntity
import com.example.data.local.SalesOrderEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.SmashingSeedData
import com.example.data.remote.GoogleSheetsClient
import com.example.data.remote.UpdateChannel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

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
    val menuItems: Flow<List<MenuItemEntity>> = dao.observeMenuItems()
    val employees: Flow<List<EmployeeEntity>> = dao.observeEmployees()
    val salesOrders: Flow<List<SalesOrderEntity>> = dao.observeSalesOrders()
    val expenses: Flow<List<ExpenseEntryEntity>> = dao.observeExpenses()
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

    suspend fun submitOrder(
        cartLines: List<CartLine>,
        paymentMode: String,
        customerName: String,
        note: String
    ): Pair<SalesOrderEntity, Boolean> {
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

        if (isTestingMode) return order to false

        var synced = false
        if (cfg.appsScriptUrl.isNotBlank()) {
            val res = sheetsClient.pushSale(cfg.appsScriptUrl, order)
            if (res.isSuccess) {
                dao.updateSalesSyncStatus(orderId, "SYNCED")
                settingsStore.saveSyncResult(System.currentTimeMillis(), "Synced order $orderId")
                synced = true
            } else {
                settingsStore.saveSyncResult(cfg.lastSyncEpochMs, "Saved locally — pending sync")
            }
        }
        return order to synced
    }

    suspend fun toggleOrderStatus(order: SalesOrderEntity): Pair<String, Boolean> {
        val nextStatus = if (order.orderStatus == "SERVED") "PENDING" else "SERVED"
        dao.updateOrderStatus(order.orderId, nextStatus)

        if (isTestingMode) {
            dao.updateSalesSyncStatus(order.orderId, "SANDBOX")
            return nextStatus to false
        }

        val cfg = settingsStore.settingsFlow.first()
        var synced = false
        if (cfg.appsScriptUrl.isNotBlank()) {
            val res = sheetsClient.updateOrderStatus(cfg.appsScriptUrl, order.orderId, order.monthKey, nextStatus)
            if (res.isSuccess) {
                dao.updateSalesSyncStatus(order.orderId, "SYNCED")
                settingsStore.saveSyncResult(System.currentTimeMillis(), "Order ${order.orderId} marked $nextStatus")
                synced = true
            }
        }
        return nextStatus to synced
    }

    suspend fun updateExistingOrder(
        original: SalesOrderEntity,
        newLines: List<CartLine>,
        paymentMode: String,
        customerName: String,
        note: String,
        orderStatus: String
    ): Boolean {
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

        if (isTestingMode) return false

        if (cfg.appsScriptUrl.isNotBlank()) {
            val res = sheetsClient.updateOrder(cfg.appsScriptUrl, updated)
            if (res.isSuccess) {
                dao.updateSalesSyncStatus(updated.orderId, "SYNCED")
                settingsStore.saveSyncResult(System.currentTimeMillis(), "Updated order ${updated.orderId}")
                return true
            }
        }
        return false
    }

    suspend fun deleteCancelledOrder(order: SalesOrderEntity): Boolean {
        dao.deleteSalesOrder(order.orderId)

        if (isTestingMode) return false

        val cfg = settingsStore.settingsFlow.first()
        if (cfg.appsScriptUrl.isNotBlank()) {
            val res = sheetsClient.deleteOrder(cfg.appsScriptUrl, order.orderId, order.monthKey)
            if (res.isSuccess) {
                settingsStore.saveSyncResult(System.currentTimeMillis(), "Deleted cancelled order ${order.orderId}")
                return true
            }
        }
        return false
    }

    suspend fun addExpense(
        category: String,
        description: String,
        paidBy: String,
        amount: Double,
        dateIsoOverride: String? = null
    ): Boolean {
        val cfg = settingsStore.settingsFlow.first()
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

        if (isTestingMode) return false

        if (cfg.appsScriptUrl.isNotBlank()) {
            val res = sheetsClient.pushExpense(cfg.appsScriptUrl, entry)
            if (res.isSuccess) {
                dao.updateExpenseSyncStatus(expenseId, "SYNCED")
                settingsStore.saveSyncResult(System.currentTimeMillis(), "Expense synced to Sheets")
                return true
            }
        }
        return false
    }

    suspend fun deleteExpense(expense: ExpenseEntryEntity): Boolean {
        dao.deleteExpense(expense.expenseId)
        if (isTestingMode) return false
        val cfg = settingsStore.settingsFlow.first()
        if (cfg.appsScriptUrl.isNotBlank()) {
            val res = sheetsClient.deleteExpense(cfg.appsScriptUrl, expense.expenseId, expense.monthKey)
            if (res.isSuccess) {
                settingsStore.saveSyncResult(System.currentTimeMillis(), "Deleted expense ${expense.expenseId}")
                return true
            }
        }
        return false
    }

    suspend fun updateMenuItem(item: MenuItemEntity): Boolean {
        dao.upsertMenuItem(item)
        if (isTestingMode) return false
        val cfg = settingsStore.settingsFlow.first()
        if (cfg.appsScriptUrl.isNotBlank()) {
            return sheetsClient.pushMenuItem(cfg.appsScriptUrl, item).isSuccess
        }
        return false
    }

    suspend fun saveEmployee(employee: EmployeeEntity): Boolean {
        dao.upsertEmployee(employee)
        if (isTestingMode) return false
        val cfg = settingsStore.settingsFlow.first()
        if (cfg.appsScriptUrl.isNotBlank()) {
            return sheetsClient.pushEmployee(cfg.appsScriptUrl, employee).isSuccess
        }
        return false
    }

    suspend fun deleteEmployee(id: String): Boolean {
        dao.deleteEmployee(id)
        if (isTestingMode) return false
        val cfg = settingsStore.settingsFlow.first()
        if (cfg.appsScriptUrl.isNotBlank()) {
            return sheetsClient.deleteEmployee(cfg.appsScriptUrl, id).isSuccess
        }
        return false
    }

    suspend fun syncAllWithSheets(): Result<String> {
        if (isTestingMode) {
            return Result.failure(IllegalStateException("Testing Mode is isolated. Zero changes are sent to Google Sheets."))
        }
        val cfg = settingsStore.settingsFlow.first()
        if (cfg.appsScriptUrl.isBlank()) {
            return Result.failure(IllegalStateException("Google Sheets database URL is not configured yet."))
        }
        var pushedOrders = 0
        var pushedExpenses = 0

        val pendingOrders = dao.getPendingSalesOrders()
        for (o in pendingOrders) {
            val res = sheetsClient.updateOrder(cfg.appsScriptUrl, o)
            if (res.isSuccess) {
                dao.updateSalesSyncStatus(o.orderId, "SYNCED")
                pushedOrders++
            }
        }

        val pendingExpenses = dao.getPendingExpenses()
        for (e in pendingExpenses) {
            val res = sheetsClient.pushExpense(cfg.appsScriptUrl, e)
            if (res.isSuccess) {
                dao.updateExpenseSyncStatus(e.expenseId, "SYNCED")
                pushedExpenses++
            }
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
                val msg = "Synced! Pushed $pushedOrders orders, $pushedExpenses expenses • Menu ${snap.menuItems.size}, Staff ${snap.employees.size}"
                settingsStore.saveSyncResult(System.currentTimeMillis(), msg)
                Result.success(msg)
            },
            onFailure = { err ->
                settingsStore.saveSyncResult(cfg.lastSyncEpochMs, "Sync error: ${err.message}")
                Result.failure(err)
            }
        )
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
