package com.example.data.remote

import com.example.data.local.ExpenseEntryEntity
import com.example.data.local.InventoryItemEntity
import com.example.data.local.MenuItemEntity
import com.example.data.local.SalesOrderEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class SheetPingResult(
    val ok: Boolean,
    val message: String
)

data class SheetSnapshot(
    val inventory: List<InventoryItemEntity>,
    val menuUpdates: List<Pair<String, Pair<Double, Double>>>
)

class GoogleSheetsClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val plainJsonType = "text/plain; charset=utf-8".toMediaType()

    private fun isValidAppsScriptUrl(url: String): Boolean {
        val clean = url.trim()
        return clean.startsWith("https://script.google.com/") || clean.startsWith("https://script.googleusercontent.com/")
    }

    suspend fun ping(webAppUrl: String): SheetPingResult = withContext(Dispatchers.IO) {
        if (!isValidAppsScriptUrl(webAppUrl)) {
            return@withContext SheetPingResult(false, "URL must start with https://script.google.com/")
        }
        try {
            val sep = if (webAppUrl.contains("?")) "&" else "?"
            val req = Request.Builder()
                .url("${webAppUrl.trim()}${sep}action=ping")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext SheetPingResult(false, "HTTP ${resp.code}: Check deployment access ('Anyone')")
                }
                val json = JSONObject(body)
                if (json.optBoolean("ok", false)) {
                    SheetPingResult(true, json.optString("message", "Connected to Google Sheet"))
                } else {
                    SheetPingResult(false, json.optString("error", "Apps Script returned an error"))
                }
            }
        } catch (e: Exception) {
            SheetPingResult(false, e.localizedMessage ?: "Network error connecting to Sheets")
        }
    }

    suspend fun fetchSnapshot(webAppUrl: String): Result<SheetSnapshot> = withContext(Dispatchers.IO) {
        if (!isValidAppsScriptUrl(webAppUrl)) {
            return@withContext Result.failure(IllegalArgumentException("Invalid Apps Script URL"))
        }
        runCatching {
            val req = Request.Builder().url(webAppUrl.trim()).get().build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("HTTP ${resp.code} from Google Sheets")
                val json = JSONObject(body)
                if (!json.optBoolean("ok", false)) error(json.optString("error", "Sheet read error"))

                val invList = mutableListOf<InventoryItemEntity>()
                val invArray = json.optJSONArray("inventory")
                if (invArray != null) {
                    for (i in 0 until invArray.length()) {
                        val o = invArray.getJSONObject(i)
                        invList.add(
                            InventoryItemEntity(
                                id = o.getString("id"),
                                name = o.getString("name"),
                                category = o.optString("category", "Core"),
                                unit = o.optString("unit", "pcs"),
                                currentStock = o.optDouble("currentStock", 0.0),
                                reorderLevel = o.optDouble("reorderLevel", 0.0),
                                unitCost = o.optDouble("unitCost", 0.0),
                                pricingSource = o.optString("pricingSource", "Confirmed")
                            )
                        )
                    }
                }

                val menuUpdates = mutableListOf<Pair<String, Pair<Double, Double>>>()
                val menuArray = json.optJSONArray("menu")
                if (menuArray != null) {
                    for (i in 0 until menuArray.length()) {
                        val o = menuArray.getJSONObject(i)
                        menuUpdates.add(
                            o.getString("id") to (o.optDouble("sellingPrice", 0.0) to o.optDouble("cogs", 0.0))
                        )
                    }
                }
                SheetSnapshot(invList, menuUpdates)
            }
        }
    }

    suspend fun pushSale(
        webAppUrl: String,
        order: SalesOrderEntity,
        deductions: Map<String, Double>
    ): Result<Unit> = postJson(webAppUrl) {
        put("action", "record_sale")
        put("order", orderToJson(order))
        put("deductions", JSONObject().apply { deductions.forEach { (k, v) -> put(k, v) } })
    }

    suspend fun updateOrder(
        webAppUrl: String,
        order: SalesOrderEntity,
        oldDeductions: Map<String, Double>,
        newDeductions: Map<String, Double>
    ): Result<Unit> = postJson(webAppUrl) {
        put("action", "update_order")
        put("order", orderToJson(order))
        put("oldDeductions", JSONObject().apply { oldDeductions.forEach { (k, v) -> put(k, v) } })
        put("newDeductions", JSONObject().apply { newDeductions.forEach { (k, v) -> put(k, v) } })
    }

    suspend fun updateOrderStatus(
        webAppUrl: String,
        orderId: String,
        orderStatus: String
    ): Result<Unit> = postJson(webAppUrl) {
        put("action", "update_order_status")
        put("orderId", orderId)
        put("orderStatus", orderStatus)
    }

    suspend fun deleteOrder(
        webAppUrl: String,
        orderId: String,
        restoreDeductions: Map<String, Double>
    ): Result<Unit> = postJson(webAppUrl) {
        put("action", "delete_order")
        put("orderId", orderId)
        put("restoreDeductions", JSONObject().apply { restoreDeductions.forEach { (k, v) -> put(k, v) } })
    }

    suspend fun pushExpense(
        webAppUrl: String,
        expense: ExpenseEntryEntity,
        isRestock: Boolean
    ): Result<Unit> = postJson(webAppUrl) {
        put("action", if (isRestock) "record_restock" else "record_expense")
        put("expense", JSONObject().apply {
            put("expenseId", expense.expenseId)
            put("timestampMs", expense.timestampMs)
            put("dateIso", expense.dateIso)
            put("monthKey", expense.monthKey)
            put("category", expense.category)
            put("description", expense.description)
            put("paidBy", expense.paidBy)
            put("amount", expense.amount)
            put("linkedInventoryId", expense.linkedInventoryId ?: "")
            put("restockQty", expense.restockQty ?: 0.0)
        })
    }

    suspend fun pushMenuItem(webAppUrl: String, item: MenuItemEntity): Result<Unit> = postJson(webAppUrl) {
        put("action", "upsert_menu_item")
        put("item", JSONObject().apply {
            put("id", item.id)
            put("name", item.name)
            put("category", item.category)
            put("sellingPrice", item.sellingPrice)
            put("cogs", item.cogs)
            put("costStatus", item.costStatus)
            put("isBestSeller", item.isBestSeller)
        })
    }

    suspend fun pushInventoryItem(webAppUrl: String, item: InventoryItemEntity): Result<Unit> = postJson(webAppUrl) {
        put("action", "upsert_inventory")
        put("item", JSONObject().apply {
            put("id", item.id)
            put("name", item.name)
            put("category", item.category)
            put("unit", item.unit)
            put("currentStock", item.currentStock)
            put("reorderLevel", item.reorderLevel)
            put("unitCost", item.unitCost)
            put("pricingSource", item.pricingSource)
        })
    }

    private fun orderToJson(order: SalesOrderEntity): JSONObject = JSONObject().apply {
        put("orderId", order.orderId)
        put("timestampMs", order.timestampMs)
        put("dateIso", order.dateIso)
        put("monthKey", order.monthKey)
        put("summaryText", order.summaryText)
        put("itemsJson", order.itemsJson)
        put("totalQty", order.totalQty)
        put("grossAmount", order.grossAmount)
        put("gstAmount", order.gstAmount)
        put("netRevenue", order.netRevenue)
        put("totalCogs", order.totalCogs)
        put("netProfit", order.netProfit)
        put("paymentMode", order.paymentMode)
        put("customerName", order.customerName)
        put("note", order.note)
        put("orderStatus", order.orderStatus)
    }

    private suspend fun postJson(
        webAppUrl: String,
        build: JSONObject.() -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isValidAppsScriptUrl(webAppUrl)) {
            return@withContext Result.failure(IllegalArgumentException("Apps Script URL not configured"))
        }
        runCatching {
            val payload = JSONObject().apply(build).toString()
            val req = Request.Builder()
                .url(webAppUrl.trim())
                .post(payload.toRequestBody(plainJsonType))
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val json = JSONObject(body)
                if (!json.optBoolean("ok", false)) {
                    error(json.optString("error", "Sheets sync failed"))
                }
            }
        }
    }
}
