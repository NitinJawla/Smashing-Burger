package com.example.data.repository

import com.example.data.local.AddonOption
import com.example.data.local.AppDao
import com.example.data.local.AppSettings
import com.example.data.local.AttendanceEntity
import com.example.data.local.EmployeeEntity
import com.example.data.local.ExpenseEntryEntity
import com.example.data.local.MenuItemEntity
import com.example.data.local.PendingSyncOpEntity
import com.example.data.local.SalesOrderEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.SmashingSeedData
import com.example.data.remote.GoogleSheetsClient
import com.example.data.remote.PasswordVerifyResult
import com.example.data.remote.UpdateChannel
import com.example.util.AttendanceUtils
import com.example.util.EditLockPolicy
import com.example.util.EntryLockedException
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
    val attendanceTotal: Int = 0,
    val attendanceAdded: Int = 0,
    val attendanceRemoved: Int = 0,
    val menuCount: Int = 0,
    val employeeCount: Int = 0,
    val salesSupported: Boolean = false,
    val attendanceSupported: Boolean = false,
    val addonsSupported: Boolean = false,
    val serverVersion: String = ""
) {
    val hasChanges: Boolean
        get() = ordersAdded > 0 || ordersUpdated > 0 || ordersRemoved > 0 ||
            expensesAdded > 0 || expensesRemoved > 0 ||
            attendanceAdded > 0 || attendanceRemoved > 0
}

/**
 * Merges remote add-ons from Google Sheets with local add-ons while preserving
 * any local items that have pending offline upsert or delete sync operations.
 */
fun mergeSyncedAddons(
    local: List<AddonOption>,
    remote: List<AddonOption>,
    addonsComplete: Boolean,
    pendingUpsertIds: Set<String>,
    pendingDeleteIds: Set<String>
): List<AddonOption> {
    val result = linkedMapOf<String, AddonOption>()
    for (item in remote) {
        if (item.id in pendingDeleteIds) continue
        result[item.id] = item
    }
    if (!addonsComplete) {
        for (item in local) {
            if (item.id !in pendingDeleteIds && item.id !in result) {
                result[item.id] = item
            }
        }
    }
    // Local unsynced edits/additions always win until pushed to Google Sheets.
    for (item in local) {
        if (item.id in pendingUpsertIds) {
            result[item.id] = item
        }
    }
    return result.values.toList()
}

data class CartLine(
    val menuItem: MenuItemEntity,
    val qty: Int,
    val extraCheese: Boolean = false,
    val makeSpicier: Boolean = false,
    val selectedAddons: List<AddonOption> = emptyList()
) {
    /**
     * Unified add-on list: uses [selectedAddons] when explicitly set (or when legacy
     * booleans are false); falls back seamlessly to default Cheese/Spicier for old orders.
     */
    val effectiveAddons: List<AddonOption>
        get() {
            if (selectedAddons.isNotEmpty()) return selectedAddons
            return buildList {
                if (extraCheese) add(AddonOption.DEFAULTS[0])
                if (makeSpicier) add(AddonOption.DEFAULTS[1])
            }
        }

    val addonSignature: String
        get() = effectiveAddons.map { it.id }.sorted().joinToString("|")

    val addOnUnitPrice: Double
        get() = effectiveAddons.sumOf { it.price }

    val addOnUnitCogs: Double
        get() = effectiveAddons.sumOf { it.cogs }

    val unitPrice: Double get() = menuItem.sellingPrice + addOnUnitPrice
    val unitCogs: Double get() = menuItem.cogs + addOnUnitCogs
    val lineTotal: Double get() = unitPrice * qty
    val lineCogs: Double get() = unitCogs * qty

    fun hasAddon(addonId: String): Boolean = effectiveAddons.any { it.id == addonId }

    fun addonTags(): String = effectiveAddons.joinToString(", ") { addon ->
        when {
            addon.id == AddonOption.ID_EXTRA_CHEESE && addon.name.equals("Extra Cheese", ignoreCase = true) -> "+Cheese"
            addon.id == AddonOption.ID_MAKE_SPICIER && addon.name.equals("Make Spicier", ignoreCase = true) -> "Spicier"
            else -> "+${addon.name}"
        }
    }
}

fun formatOrderSummary(lines: List<CartLine>): String =
    lines.joinToString(", ") { line ->
        val tags = line.addonTags()
        if (tags.isNotEmpty()) "${line.qty}× ${line.menuItem.name} ($tags)"
        else "${line.qty}× ${line.menuItem.name}"
    }

/**
 * Toggles a legacy Cheese/Spicier add-on for a single unit inside a grouped [CartLine].
 */
fun toggleCartLineUnitAddon(
    lines: List<CartLine>,
    lineIndex: Int,
    unitIndex: Int = 0,
    cheese: Boolean? = null,
    spicy: Boolean? = null
): List<CartLine> {
    if (lineIndex !in lines.indices) return lines
    val target = lines[lineIndex]
    val nextCheese = cheese ?: target.extraCheese
    val nextSpicy = spicy ?: target.makeSpicier
    if (nextCheese == target.extraCheese && nextSpicy == target.makeSpicier) return lines

    val updatedAddons = target.effectiveAddons.toMutableList().apply {
        removeAll { it.id == AddonOption.ID_EXTRA_CHEESE || it.id == AddonOption.ID_MAKE_SPICIER }
        if (nextCheese) add(AddonOption.DEFAULTS[0])
        if (nextSpicy) add(AddonOption.DEFAULTS[1])
    }
    return applyUpdatedUnitAddons(
        lines = lines,
        lineIndex = lineIndex,
        unitIndex = unitIndex,
        nextAddons = updatedAddons,
        nextCheese = nextCheese,
        nextSpicy = nextSpicy
    )
}

/**
 * Toggles any configurable [AddonOption] for a single unit inside a grouped [CartLine].
 * When [CartLine.qty] > 1, splits 1 unit out and merges into any matching line.
 */
fun toggleCartLineUnitCustomAddon(
    lines: List<CartLine>,
    lineIndex: Int,
    unitIndex: Int = 0,
    addon: AddonOption
): List<CartLine> {
    if (lineIndex !in lines.indices) return lines
    val target = lines[lineIndex]
    val current = target.effectiveAddons.toMutableList()
    val existingIdx = current.indexOfFirst { it.id == addon.id }
    if (existingIdx >= 0) current.removeAt(existingIdx) else current.add(addon)

    val nextCheese = current.any { it.id == AddonOption.ID_EXTRA_CHEESE }
    val nextSpicy = current.any { it.id == AddonOption.ID_MAKE_SPICIER }
    return applyUpdatedUnitAddons(
        lines = lines,
        lineIndex = lineIndex,
        unitIndex = unitIndex,
        nextAddons = current,
        nextCheese = nextCheese,
        nextSpicy = nextSpicy
    )
}

private fun applyUpdatedUnitAddons(
    lines: List<CartLine>,
    lineIndex: Int,
    unitIndex: Int,
    nextAddons: List<AddonOption>,
    nextCheese: Boolean,
    nextSpicy: Boolean
): List<CartLine> {
    val target = lines[lineIndex]
    val result = lines.toMutableList()
    val updatedUnit = target.copy(
        qty = 1,
        extraCheese = nextCheese,
        makeSpicier = nextSpicy,
        selectedAddons = nextAddons.sortedBy { it.id }
    )
    val updatedSig = updatedUnit.addonSignature

    if (target.qty <= 1) {
        result.removeAt(lineIndex)
        val mergeIdx = result.indexOfFirst {
            it.menuItem.id == updatedUnit.menuItem.id && it.addonSignature == updatedSig
        }
        if (mergeIdx >= 0) {
            result[mergeIdx] = result[mergeIdx].copy(qty = result[mergeIdx].qty + 1)
        } else {
            result.add(lineIndex.coerceAtMost(result.size), updatedUnit)
        }
    } else {
        result[lineIndex] = target.copy(qty = target.qty - 1)
        val mergeIdx = result.indexOfFirst {
            it.menuItem.id == updatedUnit.menuItem.id && it.addonSignature == updatedSig
        }
        if (mergeIdx >= 0) {
            result[mergeIdx] = result[mergeIdx].copy(qty = result[mergeIdx].qty + 1)
        } else {
            val insertIdx = if (unitIndex <= 0) lineIndex else (lineIndex + 1).coerceAtMost(result.size)
            result.add(insertIdx, updatedUnit)
        }
    }
    return result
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
    val attendanceRecords: Flow<List<AttendanceEntity>> = dao.observeAllAttendance()
    val pendingSyncOpsCount: Flow<Int> = dao.observePendingSyncOpsCount()
    val settings: Flow<AppSettings> = settingsStore.settingsFlow

    suspend fun ensureSeeded() {
        val currentSettings = settingsStore.settingsFlow.first()
        if (dao.countMenuItems() == 0 && !currentSettings.hasSeededMenuOnce) {
            dao.upsertMenuItems(SmashingSeedData.menuItems)
            settingsStore.markMenuSeeded()
        } else if (dao.countMenuItems() > 0 && !currentSettings.hasSeededMenuOnce) {
            settingsStore.markMenuSeeded()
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
                val parsedAddons = mutableListOf<AddonOption>()
                val addonsArr = o.optJSONArray("addons")
                if (addonsArr != null) {
                    for (j in 0 until addonsArr.length()) {
                        val ao = addonsArr.optJSONObject(j) ?: continue
                        val aid = ao.optString("id", "").trim()
                        val aname = ao.optString("name", "").trim()
                        if (aid.isNotBlank() && aname.isNotBlank()) {
                            parsedAddons.add(
                                AddonOption(
                                    id = aid,
                                    name = aname,
                                    price = ao.optDouble("price", 0.0).coerceAtLeast(0.0),
                                    cogs = ao.optDouble("cogs", 0.0).coerceAtLeast(0.0)
                                )
                            )
                        }
                    }
                }
                val legacyCheese = o.optBoolean("extraCheese", false)
                val legacySpicy = o.optBoolean("makeSpicier", false)
                val finalAddons = if (parsedAddons.isNotEmpty()) {
                    parsedAddons
                } else {
                    buildList {
                        if (legacyCheese) add(AddonOption.DEFAULTS[0])
                        if (legacySpicy) add(AddonOption.DEFAULTS[1])
                    }
                }
                result.add(
                    CartLine(
                        menuItem = menuItem,
                        qty = o.optInt("qty", 1),
                        extraCheese = finalAddons.any { it.id == AddonOption.ID_EXTRA_CHEESE },
                        makeSpicier = finalAddons.any { it.id == AddonOption.ID_MAKE_SPICIER },
                        selectedAddons = finalAddons
                    )
                )
            }
        }
        return result
    }

    private fun serializeCartLines(cartLines: List<CartLine>): String {
        val itemsArray = JSONArray()
        for (line in cartLines) {
            val effective = line.effectiveAddons
            itemsArray.put(JSONObject().apply {
                put("id", line.menuItem.id)
                put("name", line.menuItem.name)
                put("qty", line.qty)
                put("unitPrice", line.unitPrice)
                put("unitCogs", line.unitCogs)
                put("extraCheese", effective.any { it.id == AddonOption.ID_EXTRA_CHEESE })
                put("makeSpicier", effective.any { it.id == AddonOption.ID_MAKE_SPICIER })
                put("addons", JSONArray().apply {
                    for (a in effective) {
                        put(JSONObject().apply {
                            put("id", a.id)
                            put("name", a.name)
                            put("price", a.price)
                            put("cogs", a.cogs)
                        })
                    }
                })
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
        val nowDate = Date(now)
        val dateIso = dateFmt.get()?.format(nowDate) ?: ""
        val monthKey = monthFmt.get()?.format(nowDate) ?: ""
        val prefix = if (isTestingMode) "TEST" else "SB"
        val orderId = "$prefix-${idStampFmt.get()?.format(nowDate)}-${UUID.randomUUID().toString().take(3).uppercase()}"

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
            summaryText = formatOrderSummary(cartLines),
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

    suspend fun verifyEditPasswordOnServer(password: String): Result<PasswordVerifyResult> {
        val cfg = settingsStore.settingsFlow.first()
        if (cfg.appsScriptUrl.isBlank()) {
            return Result.failure(IllegalStateException("Google Sheet Web App URL is not connected."))
        }
        return sheetsClient.verifyEditPassword(cfg.appsScriptUrl, password).onSuccess { res ->
            if (res.serverTimeMs > 0L) {
                settingsStore.saveServerClockOffset(res.serverTimeMs - System.currentTimeMillis())
            }
        }
    }

    private suspend fun effectiveNowMs(explicitNowMs: Long? = null): Long {
        if (explicitNowMs != null) return explicitNowMs
        val offset = settingsStore.settingsFlow.first().serverClockOffsetMs
        return EditLockPolicy.effectiveNowMs(offset)
    }

    private suspend fun isOrderCurrentlyLocked(order: SalesOrderEntity, nowMs: Long): Boolean {
        val current = dao.getOrderById(order.orderId) ?: order
        return EditLockPolicy.isOrderLocked(current, nowMs)
    }

    private suspend fun isExpenseCurrentlyLocked(expense: ExpenseEntryEntity, nowMs: Long): Boolean {
        val current = dao.getExpenseById(expense.expenseId) ?: expense
        return EditLockPolicy.isExpenseLocked(current, nowMs)
    }

    private suspend fun requireServerUnlockForOrder(overridePassword: String?): String {
        if (isTestingMode) {
            throw EntryLockedException("Locked entries can only be unlocked in Live mode via the Google Sheet server.")
        }
        val pw = overridePassword.orEmpty()
        if (pw.isEmpty()) {
            throw EntryLockedException("Completed orders older than 12 hours require the admin password to modify.")
        }
        return settingsStore.settingsFlow.first().appsScriptUrl.takeIf { it.isNotBlank() }
            ?: throw EntryLockedException("Connect Google Sheets Web App URL to verify admin password.")
    }

    private suspend fun requireServerUnlockForExpense(overridePassword: String?): String {
        if (isTestingMode) {
            throw EntryLockedException("Locked entries can only be unlocked in Live mode via the Google Sheet server.")
        }
        val pw = overridePassword.orEmpty()
        if (pw.isEmpty()) {
            throw EntryLockedException("Expenses older than 12 hours require the admin password to modify.")
        }
        return settingsStore.settingsFlow.first().appsScriptUrl.takeIf { it.isNotBlank() }
            ?: throw EntryLockedException("Connect Google Sheets Web App URL to verify admin password.")
    }

    suspend fun toggleOrderStatus(
        order: SalesOrderEntity,
        overridePassword: String? = null,
        nowMs: Long? = null
    ): String {
        val checkNow = effectiveNowMs(nowMs)
        val locked = isOrderCurrentlyLocked(order, checkNow)
        val nextStatus = if (order.orderStatus == "SERVED") "PENDING" else "SERVED"

        if (locked) {
            val url = requireServerUnlockForOrder(overridePassword)
            sheetsClient.updateOrderStatus(url, order.orderId, order.monthKey, nextStatus, overridePassword)
                .getOrElse { err -> throw EntryLockedException(err.message ?: "Server rejected locked order update.") }
            dao.updateOrderStatus(order.orderId, nextStatus)
            dao.updateSalesSyncStatus(order.orderId, "SYNCED")
            return nextStatus
        }

        dao.updateOrderStatus(order.orderId, nextStatus)

        if (isTestingMode) {
            dao.updateSalesSyncStatus(order.orderId, "SANDBOX")
            return nextStatus
        }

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
        paymentMode: String,
        overridePassword: String? = null,
        nowMs: Long? = null
    ): Pair<String, String> {
        val checkNow = effectiveNowMs(nowMs)
        val locked = isOrderCurrentlyLocked(order, checkNow)
        val cleanStatus = if (orderStatus.equals("SERVED", ignoreCase = true)) "SERVED" else "PENDING"
        val cleanPaymentMode = paymentMode.trim().ifBlank { PAYMENT_MODE_UNPAID }

        if (locked) {
            val url = requireServerUnlockForOrder(overridePassword)
            val updated = order.copy(orderStatus = cleanStatus, paymentMode = cleanPaymentMode, syncStatus = "SYNCED")
            sheetsClient.updateOrder(url, updated, overridePassword)
                .getOrElse { err -> throw EntryLockedException(err.message ?: "Server rejected locked order update.") }
            dao.insertSalesOrder(updated)
            return cleanStatus to cleanPaymentMode
        }

        dao.updateOrderServedWithPayment(order.orderId, cleanStatus, cleanPaymentMode)

        if (isTestingMode) {
            dao.updateSalesSyncStatus(order.orderId, "SANDBOX")
            return cleanStatus to cleanPaymentMode
        }

        queueOp(
            opType = OP_ORDER_UPSERT,
            entityId = order.orderId,
            monthKey = order.monthKey,
            replaceTypes = listOf(OP_ORDER_UPSERT, OP_ORDER_STATUS)
        )
        return cleanStatus to cleanPaymentMode
    }

    suspend fun markOrderServed(
        order: SalesOrderEntity,
        paymentMode: String,
        overridePassword: String? = null,
        nowMs: Long? = null
    ): String {
        val fallback = paymentMode.trim().ifBlank { PAYMENT_MODE_UPI }
        return updateOrderState(order, "SERVED", fallback, overridePassword, nowMs).second
    }

    suspend fun updateExistingOrder(
        original: SalesOrderEntity,
        newLines: List<CartLine>,
        paymentMode: String,
        customerName: String,
        note: String,
        orderStatus: String,
        overridePassword: String? = null,
        nowMs: Long? = null
    ) {
        val checkNow = effectiveNowMs(nowMs)
        val locked = isOrderCurrentlyLocked(original, checkNow)
        val cfg = settingsStore.settingsFlow.first()
        val totals = computeOrderTotals(newLines, cfg.gstInclusive, cfg.gstRatePercent)

        val updated = original.copy(
            itemsJson = serializeCartLines(newLines),
            summaryText = formatOrderSummary(newLines),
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

        if (locked) {
            val url = requireServerUnlockForOrder(overridePassword)
            val synced = updated.copy(syncStatus = "SYNCED")
            sheetsClient.updateOrder(url, synced, overridePassword)
                .getOrElse { err -> throw EntryLockedException(err.message ?: "Server rejected locked order update.") }
            dao.insertSalesOrder(synced)
            dao.deleteSyncOpsByEntityAndTypes(synced.orderId, listOf(OP_ORDER_UPSERT, OP_ORDER_STATUS, OP_ORDER_DELETE))
            return
        }

        dao.insertSalesOrder(updated)
        queueOp(
            opType = OP_ORDER_UPSERT,
            entityId = updated.orderId,
            monthKey = updated.monthKey,
            replaceTypes = listOf(OP_ORDER_UPSERT, OP_ORDER_STATUS, OP_ORDER_DELETE)
        )
    }

    suspend fun deleteCancelledOrder(
        order: SalesOrderEntity,
        overridePassword: String? = null,
        nowMs: Long? = null
    ) {
        val checkNow = effectiveNowMs(nowMs)
        val locked = isOrderCurrentlyLocked(order, checkNow)
        if (locked) {
            val url = requireServerUnlockForOrder(overridePassword)
            sheetsClient.deleteOrder(url, order.orderId, order.monthKey, overridePassword)
                .getOrElse { err -> throw EntryLockedException(err.message ?: "Server rejected locked order delete.") }
            dao.deleteSalesOrder(order.orderId)
            dao.deleteSyncOpsByEntityAndTypes(order.orderId, listOf(OP_ORDER_UPSERT, OP_ORDER_STATUS, OP_ORDER_DELETE))
            return
        }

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
        val nowDate = Date(now)
        val dateIso = dateIsoOverride ?: dateFmt.get()?.format(nowDate).orEmpty()
        val monthKey = dateIso.take(7)
        val prefix = if (isTestingMode) "TEXP" else "EXP"
        val expenseId = "$prefix-${idStampFmt.get()?.format(nowDate)}-${UUID.randomUUID().toString().take(3).uppercase()}"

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
        dateIso: String,
        overridePassword: String? = null,
        nowMs: Long? = null
    ) {
        val checkNow = effectiveNowMs(nowMs)
        val locked = isExpenseCurrentlyLocked(original, checkNow)
        val cleanDate = dateIso.trim().takeIf { ISO_DATE_REGEX.matches(it) } ?: original.dateIso
        val monthKey = cleanDate.take(7)
        val updatedTs = if (locked) {
            original.timestampMs // Server always preserves original timestamp on locked entries
        } else if (cleanDate == original.dateIso) {
            original.timestampMs
        } else {
            runCatching {
                dateNoonFmt.get()?.parse("$cleanDate 12:00")?.time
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

        if (locked) {
            val url = requireServerUnlockForExpense(overridePassword)
            val synced = updated.copy(syncStatus = "SYNCED")
            sheetsClient.pushExpense(url, synced, overridePassword)
                .getOrElse { err -> throw EntryLockedException(err.message ?: "Server rejected locked expense update.") }
            dao.insertExpense(synced)
            dao.deleteSyncOpsByEntityAndTypes(synced.expenseId, listOf(OP_EXPENSE_UPSERT, OP_EXPENSE_DELETE))
            return
        }

        dao.insertExpense(updated)
        queueOp(
            opType = OP_EXPENSE_UPSERT,
            entityId = updated.expenseId,
            monthKey = updated.monthKey,
            replaceTypes = listOf(OP_EXPENSE_UPSERT, OP_EXPENSE_DELETE)
        )
    }

    suspend fun deleteExpense(
        expense: ExpenseEntryEntity,
        overridePassword: String? = null,
        nowMs: Long? = null
    ) {
        val checkNow = effectiveNowMs(nowMs)
        val locked = isExpenseCurrentlyLocked(expense, checkNow)
        if (locked) {
            val url = requireServerUnlockForExpense(overridePassword)
            sheetsClient.deleteExpense(url, expense.expenseId, expense.monthKey, overridePassword)
                .getOrElse { err -> throw EntryLockedException(err.message ?: "Server rejected locked expense delete.") }
            dao.deleteExpense(expense.expenseId)
            dao.deleteSyncOpsByEntityAndTypes(expense.expenseId, listOf(OP_EXPENSE_UPSERT, OP_EXPENSE_DELETE))
            return
        }

        dao.deleteExpense(expense.expenseId)
        queueOp(
            opType = OP_EXPENSE_DELETE,
            entityId = expense.expenseId,
            monthKey = expense.monthKey,
            replaceTypes = listOf(OP_EXPENSE_UPSERT, OP_EXPENSE_DELETE)
        )
    }

    suspend fun saveAttendance(
        employee: EmployeeEntity,
        dateIso: String,
        status: String,
        checkInTime: String,
        checkOutTime: String,
        notes: String
    ): AttendanceEntity {
        val cleanStatus = if (status.equals(AttendanceUtils.STATUS_ABSENT, ignoreCase = true)) {
            AttendanceUtils.STATUS_ABSENT
        } else {
            AttendanceUtils.STATUS_PRESENT
        }
        val cleanIn = if (cleanStatus == AttendanceUtils.STATUS_PRESENT) checkInTime.trim() else ""
        val cleanOut = if (cleanStatus == AttendanceUtils.STATUS_PRESENT) checkOutTime.trim() else ""
        val totalHours = AttendanceUtils.calculateWorkedHours(cleanStatus, cleanIn, cleanOut)
        val attId = AttendanceUtils.buildAttendanceId(employee.id, dateIso)
        val record = AttendanceEntity(
            attendanceId = attId,
            dateIso = dateIso,
            monthKey = dateIso.take(7),
            employeeId = employee.id,
            employeeName = employee.name,
            role = employee.role,
            status = cleanStatus,
            checkInTime = cleanIn,
            checkOutTime = cleanOut,
            totalHours = totalHours,
            notes = notes.trim(),
            updatedAtMs = System.currentTimeMillis(),
            syncStatus = if (isTestingMode) "SANDBOX" else "PENDING"
        )
        dao.upsertAttendance(record)
        queueOp(
            opType = OP_ATT_UPSERT,
            entityId = attId,
            monthKey = record.monthKey,
            replaceTypes = listOf(OP_ATT_UPSERT, OP_ATT_DELETE)
        )
        return record
    }

    suspend fun deleteAttendance(attendanceId: String) {
        dao.deleteAttendance(attendanceId)
        queueOp(
            opType = OP_ATT_DELETE,
            entityId = attendanceId,
            replaceTypes = listOf(OP_ATT_UPSERT, OP_ATT_DELETE)
        )
    }

    suspend fun updateMenuItem(item: MenuItemEntity) {
        dao.upsertMenuItem(item)
        settingsStore.markMenuSeeded()
        queueOp(
            opType = OP_MENU_UPSERT,
            entityId = item.id,
            replaceTypes = listOf(OP_MENU_UPSERT, OP_MENU_DELETE)
        )
    }

    suspend fun deleteMenuItem(id: String) {
        dao.deleteMenuItem(id)
        settingsStore.markMenuSeeded()
        queueOp(
            opType = OP_MENU_DELETE,
            entityId = id,
            replaceTypes = listOf(OP_MENU_UPSERT, OP_MENU_DELETE)
        )
    }

    suspend fun upsertAddon(addon: AddonOption) {
        val current = settingsStore.settingsFlow.first().addons.toMutableList()
        val idx = current.indexOfFirst { it.id == addon.id }
        if (idx >= 0) current[idx] = addon else current.add(addon)
        settingsStore.saveAddons(current)
        queueOp(
            opType = OP_ADDON_UPSERT,
            entityId = addon.id,
            replaceTypes = listOf(OP_ADDON_UPSERT, OP_ADDON_DELETE)
        )
    }

    suspend fun deleteAddon(addonId: String) {
        val current = settingsStore.settingsFlow.first().addons
        settingsStore.saveAddons(current.filterNot { it.id == addonId })
        queueOp(
            opType = OP_ADDON_DELETE,
            entityId = addonId,
            replaceTypes = listOf(OP_ADDON_UPSERT, OP_ADDON_DELETE)
        )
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
            for (a in dao.getPendingAttendance()) {
                val hasOp = dao.countPendingOpsForEntity(a.attendanceId, listOf(OP_ATT_UPSERT, OP_ATT_DELETE)) > 0
                if (!hasOp) {
                    dao.enqueueSyncOp(PendingSyncOpEntity(opType = OP_ATT_UPSERT, entityId = a.attendanceId, monthKey = a.monthKey))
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
                        OP_ATT_UPSERT -> dao.updateAttendanceSyncStatus(op.entityId, "SYNCED")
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
            OP_ATT_UPSERT -> {
                val att = dao.getAttendanceById(op.entityId) ?: return Result.success(Unit)
                sheetsClient.pushAttendance(webAppUrl, att)
            }
            OP_ATT_DELETE -> sheetsClient.deleteAttendance(webAppUrl, op.entityId)
            OP_MENU_UPSERT -> {
                val item = dao.getMenuItemById(op.entityId) ?: return Result.success(Unit)
                sheetsClient.pushMenuItem(webAppUrl, item)
            }
            OP_MENU_DELETE -> sheetsClient.deleteMenuItem(webAppUrl, op.entityId)
            OP_ADDON_UPSERT -> {
                val addon = settingsStore.settingsFlow.first().addons.firstOrNull { it.id == op.entityId }
                    ?: return Result.success(Unit)
                sheetsClient.pushAddon(webAppUrl, addon)
            }
            OP_ADDON_DELETE -> sheetsClient.deleteAddon(webAppUrl, op.entityId)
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
                if (snap.serverTimeMs > 0L) {
                    settingsStore.saveServerClockOffset(snap.serverTimeMs - System.currentTimeMillis())
                }

                val pendingOrderIds = dao.getPendingSyncEntityIds(
                    listOf(OP_ORDER_UPSERT, OP_ORDER_STATUS, OP_ORDER_DELETE)
                ).toSet()
                val pendingExpenseIds = dao.getPendingSyncEntityIds(
                    listOf(OP_EXPENSE_UPSERT, OP_EXPENSE_DELETE)
                ).toSet()
                val pendingAttendanceIds = dao.getPendingSyncEntityIds(
                    listOf(OP_ATT_UPSERT, OP_ATT_DELETE)
                ).toSet()
                val pendingMenuIds = dao.getPendingSyncEntityIds(
                    listOf(OP_MENU_UPSERT, OP_MENU_DELETE)
                ).toSet()
                val pendingAddonUpsertIds = dao.getPendingSyncEntityIds(listOf(OP_ADDON_UPSERT)).toSet()
                val pendingAddonDeleteIds = dao.getPendingSyncEntityIds(listOf(OP_ADDON_DELETE)).toSet()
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

                var attendanceAdded = 0
                var attendanceRemoved = 0
                if (snap.hasAttendancePayload) {
                    val localAtt = dao.getAllAttendance().associateBy { it.attendanceId }
                    val localPendingAttIds = localAtt.values
                        .filter { it.syncStatus != "SYNCED" }
                        .map { it.attendanceId }
                        .toSet()
                    val protectedAttIds = pendingAttendanceIds + localPendingAttIds
                    val remoteAttIds = snap.attendance.map { it.attendanceId }.toSet()

                    val toUpsert = mutableListOf<AttendanceEntity>()
                    for (remote in snap.attendance) {
                        if (remote.attendanceId in protectedAttIds) continue
                        val existing = localAtt[remote.attendanceId]
                        if (existing == null) {
                            toUpsert.add(remote)
                            attendanceAdded++
                        } else if (existing != remote) {
                            toUpsert.add(remote)
                        }
                    }
                    if (toUpsert.isNotEmpty()) {
                        toUpsert.chunked(200).forEach { dao.upsertAttendances(it) }
                    }

                    if (snap.attendanceComplete) {
                        val staleIds = localAtt.values
                            .filter { it.syncStatus == "SYNCED" && it.attendanceId !in remoteAttIds && it.attendanceId !in protectedAttIds }
                            .map { it.attendanceId }
                        if (staleIds.isNotEmpty()) {
                            staleIds.chunked(200).forEach { dao.deleteAttendancesByIds(it) }
                            attendanceRemoved = staleIds.size
                        }
                    }
                }

                if (snap.hasMenuPayload) {
                    val existingMenu = dao.getAllMenuItems().associateBy { it.id }
                    val remoteMenuIds = snap.menuItems.map { it.id }.toSet()
                    val changedMenu = snap.menuItems
                        .filter { it.id !in pendingMenuIds }
                        .map { item -> item.copy(imageUri = existingMenu[item.id]?.imageUri.orEmpty()) }
                        .filter { existingMenu[it.id] != it }
                    if (changedMenu.isNotEmpty()) {
                        dao.upsertMenuItems(changedMenu)
                    }
                    if (snap.menuComplete) {
                        val staleMenuIds = existingMenu.keys
                            .filter { it !in remoteMenuIds && it !in pendingMenuIds }
                        if (staleMenuIds.isNotEmpty()) {
                            staleMenuIds.chunked(200).forEach { dao.deleteMenuItemsByIds(it) }
                        }
                        settingsStore.markMenuSeeded()
                    }
                } else if (snap.menuItems.isNotEmpty()) {
                    val existingMenu = dao.getAllMenuItems().associateBy { it.id }
                    val changedMenu = snap.menuItems
                        .filter { it.id !in pendingMenuIds }
                        .map { item -> item.copy(imageUri = existingMenu[item.id]?.imageUri.orEmpty()) }
                        .filter { existingMenu[it.id] != it }
                    if (changedMenu.isNotEmpty()) {
                        dao.upsertMenuItems(changedMenu)
                    }
                }

                if (snap.hasAddonsPayload) {
                    val localAddons = settingsStore.settingsFlow.first().addons
                    val mergedAddons = mergeSyncedAddons(
                        local = localAddons,
                        remote = snap.addons,
                        addonsComplete = snap.addonsComplete,
                        pendingUpsertIds = pendingAddonUpsertIds,
                        pendingDeleteIds = pendingAddonDeleteIds
                    )
                    if (mergedAddons != localAddons) {
                        settingsStore.saveAddons(mergedAddons)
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
                    attendanceTotal = snap.attendance.size,
                    attendanceAdded = attendanceAdded,
                    attendanceRemoved = attendanceRemoved,
                    menuCount = snap.menuItems.size,
                    employeeCount = snap.employees.size,
                    salesSupported = snap.hasSalesPayload,
                    attendanceSupported = snap.hasAttendancePayload,
                    addonsSupported = snap.hasAddonsPayload,
                    serverVersion = snap.serverVersion
                )

                if (updateSyncStatus) {
                    val pendingCount = dao.getPendingSyncOps().size
                    val statusMsg = when {
                        !result.salesSupported || !result.attendanceSupported ->
                            "Connected (Apps Script v${result.serverVersion.ifBlank { "5.x" }} — update to v6.2 for Menu Delete & Add-Ons sync)"
                        !result.addonsSupported ->
                            "Connected (Apps Script v${result.serverVersion.ifBlank { "6.1" }} — update to v6.2 for Add-Ons & Menu Delete sync)"
                        pendingCount > 0 -> "Live synced • $pendingCount queued"
                        else -> "Live synced • ${result.ordersTotal} orders, ${result.expensesTotal} exp, ${result.attendanceTotal} att"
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
                val msg = if (!pull.salesSupported || !pull.attendanceSupported || !pull.addonsSupported) {
                    "Update Google Apps Script to v6.2 & deploy New Version for Menu Delete & Add-Ons Sheet sync."
                } else {
                    "Synced! Pushed ${flush.syncedCount} • ${pull.ordersTotal} orders, ${pull.expensesTotal} exp, ${pull.attendanceTotal} attendance"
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
        const val OP_ATT_UPSERT = "ATT_UPSERT"
        const val OP_ATT_DELETE = "ATT_DELETE"
        const val OP_MENU_UPSERT = "MENU_UPSERT"
        const val OP_MENU_DELETE = "MENU_DELETE"
        const val OP_ADDON_UPSERT = "ADDON_UPSERT"
        const val OP_ADDON_DELETE = "ADDON_DELETE"
        const val OP_EMP_UPSERT = "EMP_UPSERT"
        const val OP_EMP_DELETE = "EMP_DELETE"

        const val PAYMENT_MODE_UNPAID = "Unpaid"
        const val PAYMENT_MODE_UPI = "UPI"
        const val PAYMENT_MODE_CASH = "Cash"

        private val ISO_DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")

        private val dateFmt: ThreadLocal<SimpleDateFormat> = object : ThreadLocal<SimpleDateFormat>() {
            override fun initialValue(): SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        }
        private val monthFmt: ThreadLocal<SimpleDateFormat> = object : ThreadLocal<SimpleDateFormat>() {
            override fun initialValue(): SimpleDateFormat = SimpleDateFormat("yyyy-MM", Locale.US)
        }
        private val idStampFmt: ThreadLocal<SimpleDateFormat> = object : ThreadLocal<SimpleDateFormat>() {
            override fun initialValue(): SimpleDateFormat = SimpleDateFormat("yyMMdd-HHmmss", Locale.US)
        }
        private val dateNoonFmt: ThreadLocal<SimpleDateFormat> = object : ThreadLocal<SimpleDateFormat>() {
            override fun initialValue(): SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        }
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
    suspend fun saveAddons(addons: List<AddonOption>) = settingsStore.saveAddons(addons)
}
