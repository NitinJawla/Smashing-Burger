package com.example.data.repository

import com.example.data.local.AppDao
import com.example.data.local.AppSettings
import com.example.data.local.EmployeeEntity
import com.example.data.local.ExpenseEntryEntity
import com.example.data.local.InventoryItemEntity
import com.example.data.local.MenuItemEntity
import com.example.data.local.MonthlyHistoryEntity
import com.example.data.local.SalesOrderEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.SmashingSeedData
import com.example.data.remote.GoogleSheetsClient
import com.example.data.remote.SheetPingResult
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

class SmashingRepository(
    private val dao: AppDao,
    private val settingsStore: SettingsDataStore,
    private val sheetsClient: GoogleSheetsClient,
    val isTestingMode: Boolean = false
) {
    val menuItems: Flow<List<MenuItemEntity>> = dao.observeMenuItems()
    val inventory: Flow<List<InventoryItemEntity>> = dao.observeInventory()
    val employees: Flow<List<EmployeeEntity>> = dao.observeEmployees()
    val salesOrders: Flow<List<SalesOrderEntity>> = dao.observeSalesOrders()
    val expenses: Flow<List<ExpenseEntryEntity>> = dao.observeExpenses()
    val monthlyHistory: Flow<List<MonthlyHistoryEntity>> = dao.observeMonthlyHistory()
    val settings: Flow<AppSettings> = settingsStore.settingsFlow

    suspend fun ensureSeeded() {
        if (dao.countMenuItems() == 0) {
            dao.upsertMenuItems(SmashingSeedData.menuItems)
            dao.upsertInventoryItems(SmashingSeedData.inventoryItems)
            dao.upsertRecipes(SmashingSeedData.recipeLines)
            dao.upsertMonthlyHistory(SmashingSeedData.monthlyHistory)
            dao.insertExpenses(SmashingSeedData.seededExpenses)
        }
        if (dao.countEmployees() == 0) {
            dao.upsertEmployees(SmashingSeedData.employees)
        }
    }

    private suspend fun computeDeductionsFromLines(lines: List<CartLine>): Map<String, Double> {
        val deductions = mutableMapOf<String, Double>()
        for (line in lines) {
            val recipes = dao.getRecipesForMenuItem(line.menuItem.id)
            for (r in recipes) {
                deductions[r.inventoryItemId] = (deductions[r.inventoryItemId] ?: 0.0) + (r.qtyPerUnit * line.qty)
            }
            if (line.extraCheese) {
                deductions["INV_LIQ_CHEESE"] = (deductions["INV_LIQ_CHEESE"] ?: 0.0) + (0.025 * line.qty)
            }
        }
        return deductions
    }

    suspend fun computeDeductionsFromItemsJson(itemsJson: String): Map<String, Double> {
        val deductions = mutableMapOf<String, Double>()
        runCatching {
            val arr = JSONArray(itemsJson)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val menuId = o.optString("id", "")
                val qty = o.optInt("qty", 1)
                val extraCheese = o.optBoolean("extraCheese", false)
                val recipes = dao.getRecipesForMenuItem(menuId)
                for (r in recipes) {
                    deductions[r.inventoryItemId] = (deductions[r.inventoryItemId] ?: 0.0) + (r.qtyPerUnit * qty)
                }
                if (extraCheese) {
                    deductions["INV_LIQ_CHEESE"] = (deductions["INV_LIQ_CHEESE"] ?: 0.0) + (0.025 * qty)
                }
            }
        }
        return deductions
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
        val orderId = "$prefix-${SimpleDateFormat("MMdd-HHmmss", Locale.US).format(Date(now))}-${UUID.randomUUID().toString().take(3).uppercase()}"

        val gross = cartLines.sumOf { it.lineTotal }
        val gstRate = if (cfg.gstInclusive) cfg.gstRatePercent else 0.0
        val netRev = if (gstRate > 0.0) gross / (1.0 + gstRate / 100.0) else gross
        val gstAmt = gross - netRev
        val cogs = cartLines.sumOf { it.lineCogs }
        val netProfit = netRev - cogs
        val totalQty = cartLines.sumOf { it.qty }
        val deductions = computeDeductionsFromLines(cartLines)

        val order = SalesOrderEntity(
            orderId = orderId,
            timestampMs = now,
            dateIso = dateIso,
            monthKey = monthKey,
            itemsJson = serializeCartLines(cartLines),
            summaryText = cartLines.joinToString(", ") { "${it.qty}× ${it.menuItem.name}" },
            totalQty = totalQty,
            grossAmount = gross,
            gstAmount = gstAmt,
            netRevenue = netRev,
            totalCogs = cogs,
            netProfit = netProfit,
            paymentMode = paymentMode,
            customerName = customerName.trim(),
            note = note.trim(),
            orderStatus = "PENDING",
            syncStatus = if (isTestingMode) "SANDBOX" else "PENDING"
        )

        dao.recordSaleAndDeductInventory(order, deductions)

        if (isTestingMode) return order to false

        var synced = false
        if (cfg.appsScriptUrl.isNotBlank()) {
            val res = sheetsClient.pushSale(cfg.appsScriptUrl, order, deductions)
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
            val res = sheetsClient.updateOrderStatus(cfg.appsScriptUrl, order.orderId, nextStatus)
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
        val oldDeductions = computeDeductionsFromItemsJson(original.itemsJson)
        val newDeductions = computeDeductionsFromLines(newLines)

        val gross = newLines.sumOf { it.lineTotal }
        val gstRate = if (cfg.gstInclusive) cfg.gstRatePercent else 0.0
        val netRev = if (gstRate > 0.0) gross / (1.0 + gstRate / 100.0) else gross
        val gstAmt = gross - netRev
        val cogs = newLines.sumOf { it.lineCogs }
        val netProfit = netRev - cogs

        val updated = original.copy(
            itemsJson = serializeCartLines(newLines),
            summaryText = newLines.joinToString(", ") { "${it.qty}× ${it.menuItem.name}" },
            totalQty = newLines.sumOf { it.qty },
            grossAmount = gross,
            gstAmount = gstAmt,
            netRevenue = netRev,
            totalCogs = cogs,
            netProfit = netProfit,
            paymentMode = paymentMode,
            customerName = customerName.trim(),
            note = note.trim(),
            orderStatus = orderStatus,
            syncStatus = if (isTestingMode) "SANDBOX" else "PENDING"
        )

        dao.updateOrderAndAdjustInventory(updated, oldDeductions, newDeductions)

        if (isTestingMode) return false

        if (cfg.appsScriptUrl.isNotBlank()) {
            val res = sheetsClient.updateOrder(cfg.appsScriptUrl, updated, oldDeductions, newDeductions)
            if (res.isSuccess) {
                dao.updateSalesSyncStatus(updated.orderId, "SYNCED")
                settingsStore.saveSyncResult(System.currentTimeMillis(), "Updated order ${updated.orderId}")
                return true
            }
        }
        return false
    }

    suspend fun deleteCancelledOrder(order: SalesOrderEntity): Boolean {
        val restoreDeductions = computeDeductionsFromItemsJson(order.itemsJson)
        dao.deleteOrderAndRestoreInventory(order.orderId, restoreDeductions)

        if (isTestingMode) return false

        val cfg = settingsStore.settingsFlow.first()
        if (cfg.appsScriptUrl.isNotBlank()) {
            val res = sheetsClient.deleteOrder(cfg.appsScriptUrl, order.orderId, restoreDeductions)
            if (res.isSuccess) {
                settingsStore.saveSyncResult(System.currentTimeMillis(), "Deleted cancelled order ${order.orderId}")
                return true
            }
        }
        return false
    }

    suspend fun recordRestock(
        inventoryItem: InventoryItemEntity,
        qtyAdded: Double,
        totalCost: Double,
        paidBy: String,
        supplierNote: String
    ): Boolean {
        val cfg = settingsStore.settingsFlow.first()
        val now = System.currentTimeMillis()
        val dateIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(now))
        val monthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(now))
        val prefix = if (isTestingMode) "TRST" else "RST"
        val expenseId = "$prefix-${SimpleDateFormat("MMdd-HHmmss", Locale.US).format(Date(now))}"

        val desc = "Restock ${qtyAdded} ${inventoryItem.unit} ${inventoryItem.name}" +
            if (supplierNote.isNotBlank()) " (${supplierNote.trim()})" else ""

        val expense = ExpenseEntryEntity(
            expenseId = expenseId,
            timestampMs = now,
            dateIso = dateIso,
            monthKey = monthKey,
            category = "Restock",
            description = desc,
            paidBy = paidBy,
            amount = totalCost,
            linkedInventoryId = inventoryItem.id,
            restockQty = qtyAdded,
            isHistoricalSeed = false,
            syncStatus = if (isTestingMode) "SANDBOX" else "PENDING"
        )

        dao.recordRestockAndExpense(inventoryItem.id, qtyAdded, totalCost, expense)

        if (isTestingMode) return false

        if (cfg.appsScriptUrl.isNotBlank()) {
            val res = sheetsClient.pushExpense(cfg.appsScriptUrl, expense, isRestock = true)
            if (res.isSuccess) {
                dao.updateExpenseSyncStatus(expenseId, "SYNCED")
                settingsStore.saveSyncResult(System.currentTimeMillis(), "Restock synced to Sheets")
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
        val expenseId = "$prefix-${SimpleDateFormat("MMdd-HHmmss", Locale.US).format(Date(now))}-${UUID.randomUUID().toString().take(2).uppercase()}"

        val entry = ExpenseEntryEntity(
            expenseId = expenseId,
            timestampMs = now,
            dateIso = dateIso,
            monthKey = monthKey,
            category = category,
            description = description.trim(),
            paidBy = paidBy,
            amount = amount,
            isHistoricalSeed = false,
            syncStatus = if (isTestingMode) "SANDBOX" else "PENDING"
        )
        dao.insertExpense(entry)

        if (isTestingMode) return false

        if (cfg.appsScriptUrl.isNotBlank()) {
            val res = sheetsClient.pushExpense(cfg.appsScriptUrl, entry, isRestock = false)
            if (res.isSuccess) {
                dao.updateExpenseSyncStatus(expenseId, "SYNCED")
                settingsStore.saveSyncResult(System.currentTimeMillis(), "Expense synced to Sheets")
                return true
            }
        }
        return false
    }

    suspend fun saveInventoryItem(item: InventoryItemEntity): Boolean {
        dao.upsertInventoryItem(item)
        if (isTestingMode) return false
        val cfg = settingsStore.settingsFlow.first()
        if (cfg.appsScriptUrl.isNotBlank()) {
            return sheetsClient.pushInventoryItem(cfg.appsScriptUrl, item).isSuccess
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

    suspend fun saveEmployee(employee: EmployeeEntity) {
        dao.upsertEmployee(employee)
    }

    suspend fun deleteEmployee(id: String) {
        dao.deleteEmployee(id)
    }

    suspend fun testConnection(url: String): SheetPingResult {
        if (isTestingMode) {
            return SheetPingResult(false, "Testing Mode is isolated — Google Sheets sync is blocked.")
        }
        settingsStore.saveAppsScriptUrl(url)
        val result = sheetsClient.ping(url)
        if (result.ok) {
            settingsStore.saveSyncResult(System.currentTimeMillis(), result.message)
        } else {
            settingsStore.saveSyncResult(0L, result.message)
        }
        return result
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
            val res = sheetsClient.updateOrder(cfg.appsScriptUrl, o, emptyMap(), emptyMap())
            if (res.isSuccess) {
                dao.updateSalesSyncStatus(o.orderId, "SYNCED")
                pushedOrders++
            }
        }

        val pendingExpenses = dao.getPendingExpenses()
        for (e in pendingExpenses) {
            val isRestock = !e.linkedInventoryId.isNullOrBlank() && (e.restockQty ?: 0.0) > 0.0
            val res = sheetsClient.pushExpense(cfg.appsScriptUrl, e, isRestock)
            if (res.isSuccess) {
                dao.updateExpenseSyncStatus(e.expenseId, "SYNCED")
                pushedExpenses++
            }
        }

        return sheetsClient.fetchSnapshot(cfg.appsScriptUrl).fold(
            onSuccess = { snap ->
                if (snap.inventory.isNotEmpty()) {
                    val existingImages = dao.getAllInventory().associate { it.id to it.imageUri }
                    dao.upsertInventoryItems(
                        snap.inventory.map { item ->
                            item.copy(imageUri = existingImages[item.id].orEmpty())
                        }
                    )
                }
                if (snap.menuUpdates.isNotEmpty()) {
                    val current = dao.getAllMenuItems().associateBy { it.id }
                    for ((id, pair) in snap.menuUpdates) {
                        val existing = current[id]
                        if (existing != null && pair.first > 0.0) {
                            dao.upsertMenuItem(existing.copy(sellingPrice = pair.first, cogs = if (pair.second > 0.0) pair.second else existing.cogs))
                        }
                    }
                }
                val msg = "Synced! Updated $pushedOrders orders, $pushedExpenses expenses • Pulled ${snap.inventory.size} stock items"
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
    suspend fun saveDefaultPaidBy(name: String) = settingsStore.saveDefaultPaidBy(name)
    suspend fun saveGitHubConfig(repo: String, token: String, channel: UpdateChannel) =
        settingsStore.saveGitHubConfig(repo, token, channel)
    suspend fun saveUpdateChannel(channel: UpdateChannel) =
        settingsStore.saveUpdateChannel(channel)
    suspend fun saveLastUpdateCheck(epochMs: Long) = settingsStore.saveLastUpdateCheck(epochMs)
    suspend fun saveInstalledReleaseTag(tag: String) = settingsStore.saveInstalledReleaseTag(tag)
    suspend fun saveSelectedIconId(iconId: String) = settingsStore.saveSelectedIconId(iconId)
}
