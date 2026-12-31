package com.example.data.remote

import com.example.data.local.AddonOption
import com.example.data.local.AttendanceEntity
import com.example.data.local.EmployeeEntity
import com.example.data.local.ExpenseEntryEntity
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
    val message: String,
    val version: String = ""
)

data class PasswordVerifyResult(
    val valid: Boolean,
    val lockedOut: Boolean = false,
    val remainingAttempts: Int = 8,
    val message: String = "",
    val serverTimeMs: Long = 0L
)

data class SheetSnapshot(
    val menuItems: List<MenuItemEntity>,
    val addons: List<AddonOption> = emptyList(),
    val employees: List<EmployeeEntity>,
    val salesOrders: List<SalesOrderEntity> = emptyList(),
    val expenses: List<ExpenseEntryEntity> = emptyList(),
    val attendance: List<AttendanceEntity> = emptyList(),
    val hasMenuPayload: Boolean = false,
    val hasAddonsPayload: Boolean = false,
    val hasSalesPayload: Boolean = false,
    val hasExpensesPayload: Boolean = false,
    val hasAttendancePayload: Boolean = false,
    val menuComplete: Boolean = false,
    val addonsComplete: Boolean = false,
    val salesComplete: Boolean = false,
    val expensesComplete: Boolean = false,
    val attendanceComplete: Boolean = false,
    val serverTimeMs: Long = 0L,
    val passwordConfigured: Boolean = false,
    val serverVersion: String = ""
)

class GoogleSheetsClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val plainJsonType = "text/plain; charset=utf-8".toMediaType()

    private fun isValidAppsScriptUrl(url: String): Boolean {
        val clean = url.trim()
        return clean.startsWith("https://script.google.com/") || clean.startsWith("https://script.googleusercontent.com/")
    }

    private fun detectHtmlError(body: String): String? {
        val head = body.trimStart().take(300).lowercase()
        return when {
            head.contains("accounts.google.com") || head.contains("signin") ->
                "Google Sheet Web App requires login. Redeploy Apps Script with Execute as: Me & Who has access: Anyone."
            head.startsWith("<!doctype html") || head.startsWith("<html") ->
                "Apps Script returned an HTML page instead of JSON. Check Web App deployment ('Who has access: Anyone')."
            else -> null
        }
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
                detectHtmlError(body)?.let { return@withContext SheetPingResult(false, it) }
                val json = JSONObject(body)
                if (json.optBoolean("ok", false)) {
                    SheetPingResult(
                        ok = true,
                        message = json.optString("message", "Connected to Google Sheet"),
                        version = json.optString("version", "")
                    )
                } else {
                    SheetPingResult(false, json.optString("error", "Apps Script returned an error"))
                }
            }
        } catch (e: Exception) {
            SheetPingResult(false, e.localizedMessage ?: "Network error connecting to Sheets")
        }
    }

    suspend fun fetchSnapshot(
        webAppUrl: String,
        action: String = "pull"
    ): Result<SheetSnapshot> = withContext(Dispatchers.IO) {
        if (!isValidAppsScriptUrl(webAppUrl)) {
            return@withContext Result.failure(IllegalArgumentException("Invalid Apps Script URL"))
        }
        runCatching {
            val cleanUrl = webAppUrl.trim()
            val sep = if (cleanUrl.contains("?")) "&" else "?"
            val req = Request.Builder().url("${cleanUrl}${sep}action=$action").get().build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("HTTP ${resp.code} from Google Sheets")
                detectHtmlError(body)?.let { error(it) }
                val json = JSONObject(body)
                if (!json.optBoolean("ok", false)) error(json.optString("error", "Sheet read error"))

                val hasMenu = json.has("menu") && !json.isNull("menu")
                val menuList = mutableListOf<MenuItemEntity>()
                val menuArray = json.optJSONArray("menu")
                if (menuArray != null) {
                    for (i in 0 until menuArray.length()) {
                        val o = menuArray.getJSONObject(i)
                        val id = o.optString("id", "").trim()
                        if (id.isNotBlank()) {
                            menuList.add(
                                MenuItemEntity(
                                    id = id,
                                    name = o.optString("name", id),
                                    category = o.optString("category", "Burgers"),
                                    description = o.optString("description", ""),
                                    sellingPrice = o.optDouble("sellingPrice", 0.0),
                                    cogs = o.optDouble("cogs", 0.0),
                                    isBestSeller = o.optBoolean("isBestSeller", false),
                                    isNew = o.optBoolean("isNew", false),
                                    costStatus = o.optString("costStatus", "Estimated"),
                                    note = o.optString("note", ""),
                                    active = o.optBoolean("active", true)
                                )
                            )
                        }
                    }
                }

                val hasAddons = json.has("addons") && !json.isNull("addons")
                val addonList = mutableListOf<AddonOption>()
                val addonArray = json.optJSONArray("addons")
                if (addonArray != null) {
                    for (i in 0 until addonArray.length()) {
                        val o = addonArray.optJSONObject(i) ?: continue
                        val id = o.optString("id", "").trim()
                        val name = o.optString("name", "").trim()
                        if (id.isNotBlank() && name.isNotBlank()) {
                            addonList.add(
                                AddonOption(
                                    id = id,
                                    name = name,
                                    price = o.optDouble("price", 0.0).coerceAtLeast(0.0),
                                    cogs = o.optDouble("cogs", 0.0).coerceAtLeast(0.0)
                                )
                            )
                        }
                    }
                }

                val empList = mutableListOf<EmployeeEntity>()
                val empArray = json.optJSONArray("employees")
                if (empArray != null) {
                    for (i in 0 until empArray.length()) {
                        val o = empArray.getJSONObject(i)
                        val id = o.optString("id", "").trim()
                        if (id.isNotBlank()) {
                            empList.add(
                                EmployeeEntity(
                                    id = id,
                                    name = o.optString("name", id),
                                    role = o.optString("role", "Chef"),
                                    phone = o.optString("phone", ""),
                                    monthlySalary = o.optDouble("monthlySalary", 0.0),
                                    joiningDate = o.optString("joiningDate", ""),
                                    status = o.optString("status", "Active"),
                                    notes = o.optString("notes", "")
                                )
                            )
                        }
                    }
                }

                val hasSales = json.has("sales") && !json.isNull("sales")
                val salesList = mutableListOf<SalesOrderEntity>()
                val salesArray = json.optJSONArray("sales")
                if (salesArray != null) {
                    for (i in 0 until salesArray.length()) {
                        val o = salesArray.getJSONObject(i)
                        val orderId = o.optString("orderId", "").trim()
                        if (orderId.isBlank()) continue
                        val dateIso = o.optString("dateIso", "").trim().take(10)
                        val monthKey = o.optString("monthKey", "").trim().ifBlank { dateIso.take(7) }
                        val rawTs = o.optDouble("timestampMs", 0.0).toLong()
                        val itemsJson = o.optString("itemsJson", "[]").trim().ifBlank { "[]" }
                        salesList.add(
                            SalesOrderEntity(
                                orderId = orderId,
                                timestampMs = rawTs,
                                dateIso = dateIso,
                                monthKey = monthKey,
                                itemsJson = itemsJson,
                                summaryText = o.optString("summaryText", ""),
                                totalQty = o.optInt("totalQty", 0),
                                grossAmount = o.optDouble("grossAmount", 0.0),
                                gstAmount = o.optDouble("gstAmount", 0.0),
                                netRevenue = o.optDouble("netRevenue", 0.0),
                                totalCogs = o.optDouble("totalCogs", 0.0),
                                netProfit = o.optDouble("netProfit", 0.0),
                                paymentMode = o.optString("paymentMode", "UPI"),
                                customerName = o.optString("customerName", ""),
                                note = o.optString("note", ""),
                                orderStatus = o.optString("orderStatus", "SERVED").trim().uppercase().ifBlank { "SERVED" },
                                syncStatus = "SYNCED"
                            )
                        )
                    }
                }

                val hasExpenses = json.has("expenses") && !json.isNull("expenses")
                val expenseList = mutableListOf<ExpenseEntryEntity>()
                val expenseArray = json.optJSONArray("expenses")
                if (expenseArray != null) {
                    for (i in 0 until expenseArray.length()) {
                        val o = expenseArray.getJSONObject(i)
                        val expenseId = o.optString("expenseId", "").trim()
                        if (expenseId.isBlank()) continue
                        val dateIso = o.optString("dateIso", "").trim().take(10)
                        val monthKey = o.optString("monthKey", "").trim().ifBlank { dateIso.take(7) }
                        val rawTs = o.optDouble("timestampMs", 0.0).toLong()
                        expenseList.add(
                            ExpenseEntryEntity(
                                expenseId = expenseId,
                                timestampMs = rawTs,
                                dateIso = dateIso,
                                monthKey = monthKey,
                                category = o.optString("category", "Kitchen"),
                                description = o.optString("description", ""),
                                paidBy = o.optString("paidBy", "Aakash"),
                                amount = o.optDouble("amount", 0.0),
                                syncStatus = "SYNCED"
                            )
                        )
                    }
                }

                val hasAttendance = json.has("attendance") && !json.isNull("attendance")
                val attendanceList = mutableListOf<AttendanceEntity>()
                val attendanceArray = json.optJSONArray("attendance")
                if (attendanceArray != null) {
                    for (i in 0 until attendanceArray.length()) {
                        val o = attendanceArray.getJSONObject(i)
                        val attId = o.optString("attendanceId", "").trim()
                        if (attId.isBlank()) continue
                        val dateIso = o.optString("dateIso", "").trim().take(10)
                        val monthKey = o.optString("monthKey", "").trim().ifBlank { dateIso.take(7) }
                        attendanceList.add(
                            AttendanceEntity(
                                attendanceId = attId,
                                dateIso = dateIso,
                                monthKey = monthKey,
                                employeeId = o.optString("employeeId", "").trim(),
                                employeeName = o.optString("employeeName", ""),
                                role = o.optString("role", "Chef"),
                                status = o.optString("status", "PRESENT").trim().uppercase().let {
                                    if (it == "ABSENT") "ABSENT" else "PRESENT"
                                },
                                checkInTime = o.optString("checkInTime", "").trim(),
                                checkOutTime = o.optString("checkOutTime", "").trim(),
                                totalHours = o.optDouble("totalHours", 0.0),
                                notes = o.optString("notes", ""),
                                updatedAtMs = o.optDouble("updatedAtMs", 0.0).toLong(),
                                syncStatus = "SYNCED"
                            )
                        )
                    }
                }

                SheetSnapshot(
                    menuItems = menuList,
                    addons = addonList,
                    employees = empList,
                    salesOrders = salesList,
                    expenses = expenseList,
                    attendance = attendanceList,
                    hasMenuPayload = hasMenu,
                    hasAddonsPayload = hasAddons,
                    hasSalesPayload = hasSales,
                    hasExpensesPayload = hasExpenses,
                    hasAttendancePayload = hasAttendance,
                    menuComplete = json.optBoolean("menuComplete", false),
                    addonsComplete = json.optBoolean("addonsComplete", false),
                    salesComplete = json.optBoolean("salesComplete", false),
                    expensesComplete = json.optBoolean("expensesComplete", false),
                    attendanceComplete = json.optBoolean("attendanceComplete", false),
                    serverTimeMs = json.optDouble("serverTimeMs", 0.0).toLong(),
                    passwordConfigured = json.optBoolean("passwordConfigured", false),
                    serverVersion = json.optString("version", "")
                )
            }
        }
    }

    suspend fun verifyEditPassword(
        webAppUrl: String,
        password: String
    ): Result<PasswordVerifyResult> = withContext(Dispatchers.IO) {
        if (!isValidAppsScriptUrl(webAppUrl)) {
            return@withContext Result.failure(IllegalArgumentException("Apps Script URL not configured"))
        }
        runCatching {
            val payload = JSONObject().apply {
                put("action", "verify_edit_password")
                put("password", password)
            }.toString()
            val req = Request.Builder()
                .url(webAppUrl.trim())
                .post(payload.toRequestBody(plainJsonType))
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                detectHtmlError(body)?.let { error(it) }
                val json = JSONObject(body)
                if (!json.optBoolean("ok", false)) {
                    error(json.optString("error", "Update Apps Script to v6.0 for server password verification."))
                }
                PasswordVerifyResult(
                    valid = json.optBoolean("valid", false),
                    lockedOut = json.optBoolean("lockedOut", false),
                    remainingAttempts = json.optInt("remainingAttempts", 0),
                    message = json.optString("message", ""),
                    serverTimeMs = json.optDouble("serverTimeMs", 0.0).toLong()
                )
            }
        }
    }

    suspend fun pushSale(
        webAppUrl: String,
        order: SalesOrderEntity,
        overridePassword: String? = null
    ): Result<Unit> = postJson(webAppUrl) {
        put("action", "record_sale")
        put("order", orderToJson(order))
        if (!overridePassword.isNullOrEmpty()) put("overridePassword", overridePassword)
    }

    suspend fun updateOrder(
        webAppUrl: String,
        order: SalesOrderEntity,
        overridePassword: String? = null
    ): Result<Unit> = postJson(webAppUrl) {
        put("action", "update_order")
        put("order", orderToJson(order))
        if (!overridePassword.isNullOrEmpty()) put("overridePassword", overridePassword)
    }

    suspend fun updateOrderStatus(
        webAppUrl: String,
        orderId: String,
        monthKey: String,
        orderStatus: String,
        overridePassword: String? = null
    ): Result<Unit> = postJson(webAppUrl) {
        put("action", "update_order_status")
        put("orderId", orderId)
        put("monthKey", monthKey)
        put("orderStatus", orderStatus)
        if (!overridePassword.isNullOrEmpty()) put("overridePassword", overridePassword)
    }

    suspend fun deleteOrder(
        webAppUrl: String,
        orderId: String,
        monthKey: String,
        overridePassword: String? = null
    ): Result<Unit> = postJson(webAppUrl) {
        put("action", "delete_order")
        put("orderId", orderId)
        put("monthKey", monthKey)
        if (!overridePassword.isNullOrEmpty()) put("overridePassword", overridePassword)
    }

    suspend fun pushExpense(
        webAppUrl: String,
        expense: ExpenseEntryEntity,
        overridePassword: String? = null
    ): Result<Unit> = postJson(webAppUrl) {
        put("action", "record_expense")
        if (!overridePassword.isNullOrEmpty()) put("overridePassword", overridePassword)
        put("expense", JSONObject().apply {
            put("expenseId", expense.expenseId)
            put("timestampMs", expense.timestampMs)
            put("dateIso", expense.dateIso)
            put("monthKey", expense.monthKey)
            put("category", expense.category)
            put("description", expense.description)
            put("paidBy", expense.paidBy)
            put("amount", expense.amount)
        })
    }

    suspend fun deleteExpense(
        webAppUrl: String,
        expenseId: String,
        monthKey: String,
        overridePassword: String? = null
    ): Result<Unit> = postJson(webAppUrl) {
        put("action", "delete_expense")
        put("expenseId", expenseId)
        put("monthKey", monthKey)
        if (!overridePassword.isNullOrEmpty()) put("overridePassword", overridePassword)
    }

    suspend fun pushAttendance(
        webAppUrl: String,
        record: AttendanceEntity
    ): Result<Unit> = postJson(webAppUrl) {
        put("action", "upsert_attendance")
        put("attendance", JSONObject().apply {
            put("attendanceId", record.attendanceId)
            put("dateIso", record.dateIso)
            put("monthKey", record.monthKey)
            put("employeeId", record.employeeId)
            put("employeeName", record.employeeName)
            put("role", record.role)
            put("status", record.status)
            put("checkInTime", record.checkInTime)
            put("checkOutTime", record.checkOutTime)
            put("totalHours", record.totalHours)
            put("notes", record.notes)
            put("updatedAtMs", record.updatedAtMs)
        })
    }

    suspend fun deleteAttendance(
        webAppUrl: String,
        attendanceId: String
    ): Result<Unit> = postJson(webAppUrl) {
        put("action", "delete_attendance")
        put("attendanceId", attendanceId)
    }

    suspend fun pushMenuItem(webAppUrl: String, item: MenuItemEntity): Result<Unit> = postJson(webAppUrl) {
        put("action", "upsert_menu_item")
        put("item", JSONObject().apply {
            put("id", item.id)
            put("name", item.name)
            put("category", item.category)
            put("description", item.description)
            put("sellingPrice", item.sellingPrice)
            put("cogs", item.cogs)
            put("costStatus", item.costStatus)
            put("isBestSeller", item.isBestSeller)
            put("isNew", item.isNew)
            put("note", item.note)
            put("active", item.active)
        })
    }

    suspend fun deleteMenuItem(webAppUrl: String, id: String): Result<Unit> = postJson(webAppUrl) {
        put("action", "delete_menu_item")
        put("id", id)
    }

    suspend fun pushAddon(webAppUrl: String, addon: AddonOption): Result<Unit> = postJson(webAppUrl) {
        put("action", "upsert_addon")
        put("addon", JSONObject().apply {
            put("id", addon.id)
            put("name", addon.name)
            put("price", addon.price)
            put("cogs", addon.cogs)
            put("active", true)
        })
    }

    suspend fun deleteAddon(webAppUrl: String, id: String): Result<Unit> = postJson(webAppUrl) {
        put("action", "delete_addon")
        put("id", id)
    }

    suspend fun pushEmployee(webAppUrl: String, employee: EmployeeEntity): Result<Unit> = postJson(webAppUrl) {
        put("action", "upsert_employee")
        put("employee", JSONObject().apply {
            put("id", employee.id)
            put("name", employee.name)
            put("role", employee.role)
            put("phone", employee.phone)
            put("monthlySalary", employee.monthlySalary)
            put("joiningDate", employee.joiningDate)
            put("status", employee.status)
            put("notes", employee.notes)
        })
    }

    suspend fun deleteEmployee(webAppUrl: String, id: String): Result<Unit> = postJson(webAppUrl) {
        put("action", "delete_employee")
        put("id", id)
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
                detectHtmlError(body)?.let { error(it) }
                val json = JSONObject(body)
                if (!json.optBoolean("ok", false)) {
                    error(json.optString("error", "Sheets sync failed"))
                }
            }
        }
    }
}
