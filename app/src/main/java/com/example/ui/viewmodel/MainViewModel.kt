package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import com.example.data.local.AddonOption
import com.example.data.local.AppDatabase
import com.example.data.local.AppSettings
import com.example.data.local.AttendanceEntity
import com.example.data.local.EmployeeEntity
import com.example.data.local.ExpenseEntryEntity
import com.example.data.local.MenuItemEntity
import com.example.data.local.SalesOrderEntity
import com.example.data.local.SettingsDataStore
import com.example.data.remote.DownloadProgressState
import com.example.data.remote.GitHubReleaseInfo
import com.example.data.remote.GitHubUpdateManager
import com.example.data.remote.GoogleSheetsClient
import com.example.data.remote.ReleaseVersionHelper
import com.example.data.remote.UpdateChannel
import com.example.data.remote.UpdateCheckState
import com.example.data.repository.CartLine
import com.example.data.repository.SmashingRepository
import com.example.data.repository.toggleCartLineUnitAddon
import com.example.data.repository.toggleCartLineUnitCustomAddon
import com.example.util.AppIconManager
import com.example.util.AppIconOption
import com.example.util.AttendanceUtils
import com.example.util.BestSellerCalculator
import com.example.util.EditLockPolicy
import com.example.util.EntryLockedException
import com.example.util.EscPosPrinterManager
import com.example.util.ImageStorageHelper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AppMode(val label: String) {
    LIVE("Live"),
    TESTING("Testing")
}

data class OrderStateSnapshot(
    val orderStatus: String,
    val paymentMode: String
)

data class UndoableOrderToast(
    val message: String,
    val order: SalesOrderEntity,
    val previousStatus: String,
    val previousPaymentMode: String
)

data class BestSellerStat(
    val name: String,
    val qty: Int,
    val revenue: Double,
    val profit: Double
)

enum class DashboardTimeframe(val label: String) {
    TODAY("Today"),
    THIS_MONTH("This Month"),
    THIS_YEAR("This Year"),
    ALL_TIME("All Time")
}

data class MainUiState(
    val appMode: AppMode = AppMode.LIVE,
    val menuItems: List<MenuItemEntity> = emptyList(),
    val employees: List<EmployeeEntity> = emptyList(),
    val salesOrders: List<SalesOrderEntity> = emptyList(),
    val expenses: List<ExpenseEntryEntity> = emptyList(),
    val attendanceRecords: List<AttendanceEntity> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val cart: List<CartLine> = emptyList(),
    val isSyncing: Boolean = false,
    val isSubmitting: Boolean = false,
    val isPrinting: Boolean = false,
    val pendingSyncOpsCount: Int = 0,
    val timeframe: DashboardTimeframe = DashboardTimeframe.THIS_MONTH,
    val updateCheckState: UpdateCheckState = UpdateCheckState.Idle,
    val downloadState: DownloadProgressState = DownloadProgressState.Idle,
    val bestSellerIds: Set<String> = emptySet(),
    val soldQtyByItemId: Map<String, Int> = emptyMap()
) {
    val isTestingMode: Boolean get() = appMode == AppMode.TESTING

    val cartTotalQty: Int get() = cart.sumOf { it.qty }
    val cartGross: Double get() = cart.sumOf { it.lineTotal }
    val cartGst: Double
        get() {
            val rate = if (settings.gstInclusive) settings.gstRatePercent else 0.0
            return if (rate > 0.0) cartGross - (cartGross / (1.0 + rate / 100.0)) else 0.0
        }
    val cartNetRevenue: Double get() = cartGross - cartGst
    val cartCogs: Double get() = cart.sumOf { it.lineCogs }
    val cartNetProfit: Double get() = cartNetRevenue - cartCogs

    val pendingOrdersCount: Int get() = salesOrders.count { it.orderStatus != "SERVED" }
    val pendingSyncCount: Int
        get() = if (isTestingMode) 0 else {
            val rowPending = salesOrders.count { it.syncStatus != "SYNCED" } +
                expenses.count { it.syncStatus != "SYNCED" } +
                attendanceRecords.count { it.syncStatus != "SYNCED" }
            maxOf(pendingSyncOpsCount, rowPending)
        }

    val availableUpdateRelease: GitHubReleaseInfo?
        get() = (updateCheckState as? UpdateCheckState.UpdateAvailable)?.takeIf { it.isNewerThanCurrent }?.release

    val monthlyPayrollTotal: Double
        get() = employees.filter { it.status == "Active" }.sumOf { it.monthlySalary }

    val bestSellers: List<BestSellerStat>
        get() = computeBestSellers(salesOrders)

    fun computeBestSellers(orders: List<SalesOrderEntity>): List<BestSellerStat> {
        val map = mutableMapOf<String, Triple<Int, Double, Double>>()
        for (order in orders) {
            runCatching {
                val arr = JSONArray(order.itemsJson)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val name = o.optString("name", "Item")
                    val qty = o.optInt("qty", 1)
                    val rev = o.optDouble("unitPrice", 0.0) * qty
                    val cogs = o.optDouble("unitCogs", 0.0) * qty
                    val net = if (settings.gstInclusive && settings.gstRatePercent > 0.0) {
                        rev / (1.0 + settings.gstRatePercent / 100.0)
                    } else {
                        rev
                    }
                    val prev = map[name] ?: Triple(0, 0.0, 0.0)
                    map[name] = Triple(prev.first + qty, prev.second + rev, prev.third + (net - cogs))
                }
            }
        }
        return map.entries
            .map { BestSellerStat(it.key, it.value.first, it.value.second, it.value.third) }
            .sortedByDescending { it.qty }
            .take(8)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val settingsStore = SettingsDataStore(application)
    private val sheetsClient = GoogleSheetsClient()
    private val updateManager = GitHubUpdateManager()

    private val liveRepository = SmashingRepository(
        dao = AppDatabase.getLiveInstance(application).appDao(),
        settingsStore = settingsStore,
        sheetsClient = sheetsClient,
        isTestingMode = false
    )
    private val testingRepository = SmashingRepository(
        dao = AppDatabase.getTestingInstance(application).appDao(),
        settingsStore = settingsStore,
        sheetsClient = sheetsClient,
        isTestingMode = true
    )

    // Launch directly into Live mode; users can switch to Testing anytime from Setup.
    private val _selectedMode = MutableStateFlow(AppMode.LIVE)
    val selectedMode: StateFlow<AppMode> = _selectedMode.asStateFlow()

    private val _activeMode = MutableStateFlow(AppMode.LIVE)
    private val activeRepo: SmashingRepository
        get() = if (_activeMode.value == AppMode.TESTING) testingRepository else liveRepository

    private val _cart = MutableStateFlow<List<CartLine>>(emptyList())
    private val _isSyncing = MutableStateFlow(false)
    private val _isSubmitting = MutableStateFlow(false)
    private val _isPrinting = MutableStateFlow(false)
    private val _timeframe = MutableStateFlow(DashboardTimeframe.THIS_MONTH)
    private val _updateCheckState = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    private val _downloadState = MutableStateFlow<DownloadProgressState>(DownloadProgressState.Idle)

    private val _toasts = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val toasts: SharedFlow<String> = _toasts.asSharedFlow()

    private val _undoableOrderToasts = MutableSharedFlow<UndoableOrderToast>(extraBufferCapacity = 10)
    val undoableOrderToasts: SharedFlow<UndoableOrderToast> = _undoableOrderToasts.asSharedFlow()

    private val _orderUndoHistory = MutableStateFlow<Map<String, OrderStateSnapshot>>(emptyMap())
    val orderUndoHistory: StateFlow<Map<String, OrderStateSnapshot>> = _orderUndoHistory.asStateFlow()

    private var backgroundSyncJob: Job? = null
    private var multiDevicePollJob: Job? = null
    private var isAppForeground: Boolean = true
    private var hasShownBackendUpgradeHint: Boolean = false
    private var syncRetryAttempt: Int = 0
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private var networkCallbackRegistered = false
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            if (_activeMode.value == AppMode.LIVE) {
                syncRetryAttempt = 0
                scheduleBackgroundSync(immediate = true)
                startMultiDevicePollingIfEligible()
            }
        }
    }

    val uiState: StateFlow<MainUiState> = _activeMode.flatMapLatest { mode ->
        val repo = if (mode == AppMode.TESTING) testingRepository else liveRepository
        combine(
            combine(
                repo.menuItems,
                repo.employees,
                repo.salesOrders,
                repo.expenses,
                repo.pendingSyncOpsCount
            ) { menu, emp, sales, exp, pendingOps ->
                val bestSellerResult = BestSellerCalculator.compute(menu, sales)
                MainUiState(
                    appMode = mode,
                    menuItems = menu,
                    employees = emp,
                    salesOrders = sales,
                    expenses = exp,
                    pendingSyncOpsCount = pendingOps,
                    bestSellerIds = bestSellerResult.bestSellerIds,
                    soldQtyByItemId = bestSellerResult.soldQtyByItemId
                )
            },
            combine(
                repo.settings,
                _cart,
                _isSyncing,
                _isSubmitting,
                _timeframe
            ) { settings, cart, syncing, submitting, tf ->
                Triple(Triple(settings, cart, syncing), submitting, tf)
            },
            combine(
                repo.attendanceRecords,
                _updateCheckState,
                _downloadState,
                _isPrinting
            ) { attendance, updateState, dlState, printing ->
                Pair(attendance, Triple(updateState, dlState, printing))
            }
        ) { base, meta, upd ->
            base.copy(
                attendanceRecords = upd.first,
                settings = meta.first.first,
                cart = meta.first.second,
                isSyncing = meta.first.third,
                isSubmitting = meta.second,
                isPrinting = upd.second.third,
                timeframe = meta.third,
                updateCheckState = upd.second.first,
                downloadState = upd.second.second
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState()
    )

    init {
        viewModelScope.launch {
            liveRepository.ensureSeeded()
            testingRepository.ensureSeeded()
            // Always launch in Live mode checking Live releases only, so shop phones never stay stuck on Testing.
            liveRepository.saveUpdateChannel(UpdateChannel.LIVE)
            registerNetworkWatcher()
            scheduleBackgroundSync(immediate = true)
            startMultiDevicePollingIfEligible()
        }
    }

    override fun onCleared() {
        if (networkCallbackRegistered) {
            runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
            networkCallbackRegistered = false
        }
        backgroundSyncJob?.cancel()
        multiDevicePollJob?.cancel()
        super.onCleared()
    }

    fun setAppForeground(foreground: Boolean) {
        isAppForeground = foreground
        if (foreground && _activeMode.value == AppMode.LIVE) {
            scheduleBackgroundSync(immediate = true)
            startMultiDevicePollingIfEligible()
        } else {
            multiDevicePollJob?.cancel()
            multiDevicePollJob = null
        }
    }

    private fun startMultiDevicePollingIfEligible() {
        if (_activeMode.value != AppMode.LIVE || !isAppForeground) {
            multiDevicePollJob?.cancel()
            multiDevicePollJob = null
            return
        }
        if (multiDevicePollJob?.isActive == true) return
        multiDevicePollJob = viewModelScope.launch {
            while (isActive && _activeMode.value == AppMode.LIVE && isAppForeground) {
                if (isNetworkAvailable() && !_isSyncing.value) {
                    val flush = liveRepository.flushPendingSyncQueue()
                    if (flush.remainingCount == 0) {
                        val pullRes = liveRepository.pullRemoteUpdates(updateSyncStatus = true)
                        pullRes.onSuccess { pull ->
                            when {
                                (!pull.salesSupported || !pull.attendanceSupported || !pull.addonsSupported) && !hasShownBackendUpgradeHint -> {
                                    hasShownBackendUpgradeHint = true
                                    _toasts.tryEmit("Update Google Apps Script to v6.2 for Menu Delete & Add-Ons Sheet sync.")
                                }
                                pull.ordersAdded > 5 -> {
                                    _toasts.tryEmit("Loaded ${pull.ordersAdded} orders from Google Sheets")
                                }
                                pull.ordersAdded > 0 -> {
                                    _toasts.tryEmit("New order synced from another device (+${pull.ordersAdded})")
                                }
                            }
                        }
                    }
                }
                delay(MULTI_DEVICE_POLL_INTERVAL_MS)
            }
        }
    }

    private fun registerNetworkWatcher() {
        val cm = connectivityManager ?: return
        if (networkCallbackRegistered) return
        runCatching {
            val req = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(req, networkCallback)
            networkCallbackRegistered = true
        }
    }

    private fun isNetworkAvailable(): Boolean {
        val cm = connectivityManager ?: return true
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun scheduleBackgroundSync(immediate: Boolean = true) {
        if (_activeMode.value == AppMode.TESTING) return
        if (immediate && _isSyncing.value) {
            // Active flush will check remainingCount and loop again automatically.
            return
        }
        val delayMs = if (immediate) {
            syncRetryAttempt = 0
            0L
        } else {
            val backoffSteps = longArrayOf(5_000L, 15_000L, 30_000L, 60_000L)
            backoffSteps[syncRetryAttempt.coerceAtMost(backoffSteps.lastIndex)]
        }
        backgroundSyncJob?.cancel()
        backgroundSyncJob = viewModelScope.launch {
            if (delayMs > 0L) delay(delayMs)
            if (_activeMode.value == AppMode.TESTING) return@launch
            if (!isNetworkAvailable()) return@launch
            _isSyncing.value = true
            val result = try {
                liveRepository.flushPendingSyncQueue()
            } finally {
                _isSyncing.value = false
            }
            if (result.remainingCount > 0 && result.lastError != null) {
                syncRetryAttempt = (syncRetryAttempt + 1).coerceAtMost(4)
                scheduleBackgroundSync(immediate = false)
            } else if (result.remainingCount > 0) {
                // Newly added ops arrived while flushing; run another quick pass.
                syncRetryAttempt = 0
                scheduleBackgroundSync(immediate = true)
            } else {
                syncRetryAttempt = 0
            }
        }
    }

    fun enterEnvironment(mode: AppMode) {
        _cart.value = emptyList()
        _activeMode.value = mode
        _selectedMode.value = mode
        _updateCheckState.value = UpdateCheckState.Idle
        _downloadState.value = DownloadProgressState.Idle
        val modeChannel = if (mode == AppMode.TESTING) UpdateChannel.TESTING else UpdateChannel.LIVE
        viewModelScope.launch {
            activeRepo.ensureSeeded()
            activeRepo.saveUpdateChannel(modeChannel)
            if (mode == AppMode.TESTING) {
                backgroundSyncJob?.cancel()
                multiDevicePollJob?.cancel()
                multiDevicePollJob = null
                _toasts.tryEmit("Testing Sandbox active — Google Sheets protected & Testing updates enabled.")
            } else {
                scheduleBackgroundSync(immediate = true)
                startMultiDevicePollingIfEligible()
            }
        }
    }

    fun toggleEnvironmentMode() {
        val next = if (_activeMode.value == AppMode.TESTING) AppMode.LIVE else AppMode.TESTING
        enterEnvironment(next)
    }

    fun addToCart(item: MenuItemEntity, extraCheese: Boolean = false, makeSpicier: Boolean = false) {
        val current = _cart.value.toMutableList()
        val initialAddons = buildList {
            if (extraCheese) add(AddonOption.DEFAULTS[0])
            if (makeSpicier) add(AddonOption.DEFAULTS[1])
        }
        val sig = initialAddons.map { it.id }.sorted().joinToString("|")
        val idx = current.indexOfFirst {
            it.menuItem.id == item.id && it.addonSignature == sig
        }
        if (idx >= 0) {
            current[idx] = current[idx].copy(qty = current[idx].qty + 1)
        } else {
            current.add(CartLine(item, 1, extraCheese, makeSpicier, selectedAddons = initialAddons))
        }
        _cart.value = current
    }

    fun decrementCartItem(itemId: String) {
        val current = _cart.value.toMutableList()
        val idx = current.indexOfLast { it.menuItem.id == itemId }
        if (idx >= 0) {
            val line = current[idx]
            if (line.qty <= 1) current.removeAt(idx)
            else current[idx] = line.copy(qty = line.qty - 1)
            _cart.value = current
        }
    }

    fun updateCartLineQty(line: CartLine, delta: Int) {
        val current = _cart.value.toMutableList()
        val idx = current.indexOfFirst {
            it.menuItem.id == line.menuItem.id && it.addonSignature == line.addonSignature
        }
        if (idx >= 0) {
            val next = current[idx].qty + delta
            if (next <= 0) current.removeAt(idx)
            else current[idx] = current[idx].copy(qty = next)
            _cart.value = current
        }
    }

    fun toggleLineAddon(line: CartLine, cheese: Boolean? = null, spicy: Boolean? = null) {
        toggleLineUnitAddon(line, unitIndex = 0, cheese = cheese, spicy = spicy)
    }

    fun toggleLineUnitAddon(
        line: CartLine,
        unitIndex: Int,
        cheese: Boolean? = null,
        spicy: Boolean? = null
    ) {
        val current = _cart.value
        val idx = current.indexOfFirst {
            it.menuItem.id == line.menuItem.id && it.addonSignature == line.addonSignature
        }
        if (idx >= 0) {
            _cart.value = toggleCartLineUnitAddon(
                lines = current,
                lineIndex = idx,
                unitIndex = unitIndex,
                cheese = cheese,
                spicy = spicy
            )
        }
    }

    fun toggleLineUnitCustomAddon(
        line: CartLine,
        unitIndex: Int,
        addon: AddonOption
    ) {
        val current = _cart.value
        val idx = current.indexOfFirst {
            it.menuItem.id == line.menuItem.id && it.addonSignature == line.addonSignature
        }
        if (idx >= 0) {
            _cart.value = toggleCartLineUnitCustomAddon(
                lines = current,
                lineIndex = idx,
                unitIndex = unitIndex,
                addon = addon
            )
        }
    }

    fun saveAddon(addon: AddonOption, onComplete: () -> Unit = {}) {
        val repo = activeRepo
        viewModelScope.launch {
            val isExisting = uiState.value.settings.addons.any { it.id == addon.id }
            val clean = addon.copy(
                name = addon.name.trim(),
                price = addon.price.coerceAtLeast(0.0),
                cogs = addon.cogs.coerceAtLeast(0.0)
            )
            repo.upsertAddon(clean)
            val tail = if (repo.isTestingMode) " (Testing Sandbox)" else " • Syncing"
            _toasts.tryEmit(if (isExisting) "Updated add-on: ${clean.name}$tail" else "Added add-on: ${clean.name}$tail")
            onComplete()
            if (!repo.isTestingMode) scheduleBackgroundSync(immediate = true)
        }
    }

    fun deleteAddon(addonId: String) {
        val repo = activeRepo
        viewModelScope.launch {
            val removed = uiState.value.settings.addons.firstOrNull { it.id == addonId }
            repo.deleteAddon(addonId)
            if (removed != null) {
                val tail = if (repo.isTestingMode) " (Testing Sandbox)" else " • Syncing"
                _toasts.tryEmit("Deleted add-on: ${removed.name}$tail")
            }
            if (!repo.isTestingMode) scheduleBackgroundSync(immediate = true)
        }
    }

    fun clearCart() {
        _cart.value = emptyList()
    }

    fun submitOrder(
        paymentMode: String = SmashingRepository.PAYMENT_MODE_UNPAID,
        customerName: String,
        note: String,
        printBill: Boolean = uiState.value.settings.printBillOnSubmit,
        printKot: Boolean = uiState.value.settings.printKotOnSubmit,
        onComplete: () -> Unit
    ) {
        val lines = _cart.value
        if (lines.isEmpty() || _isSubmitting.value) return
        val repo = activeRepo
        val cfg = uiState.value.settings
        val resolvedPaymentMode = if (cfg.showPaymentOptions) {
            paymentMode.trim().ifBlank { SmashingRepository.PAYMENT_MODE_UNPAID }
        } else {
            SmashingRepository.PAYMENT_MODE_CASH
        }
        val resolvedStatus = if (cfg.showMarkServedStep) "PENDING" else "SERVED"
        viewModelScope.launch {
            _isSubmitting.value = true
            val savedOrder = try {
                val order = repo.submitOrder(lines, resolvedPaymentMode, customerName, note, resolvedStatus)
                _cart.value = emptyList()
                val noteTail = if (repo.isTestingMode) "Testing Sandbox" else "Syncing in background"
                val statusLabel = if (resolvedStatus == "SERVED") "served • $resolvedPaymentMode" else "saved • $resolvedPaymentMode"
                _toasts.tryEmit("Order ₹${order.grossAmount.toInt()} $statusLabel • $noteTail")
                onComplete()
                if (!repo.isTestingMode) scheduleBackgroundSync(immediate = true)
                order
            } catch (e: Exception) {
                _toasts.tryEmit("Could not submit order: ${e.message}")
                null
            } finally {
                _isSubmitting.value = false
            }

            if (savedOrder != null && cfg.isPrinterActive && (printKot || printBill)) {
                _isPrinting.value = true
                try {
                    if (printKot) {
                        EscPosPrinterManager.printKot(appContext, cfg.printerMac, savedOrder, cfg.paperWidthChars, cfg.autoCutEnabled)
                            .onFailure { _toasts.tryEmit("KOT print failed: ${it.message}") }
                    }
                    if (printBill) {
                        EscPosPrinterManager.printCustomerBill(
                            appContext, cfg.printerMac, savedOrder,
                            cfg.gstInclusive, cfg.gstRatePercent,
                            cfg.paperWidthChars, cfg.autoCutEnabled
                        ).onFailure { _toasts.tryEmit("Bill print failed: ${it.message}") }
                    }
                } finally {
                    _isPrinting.value = false
                }
            }
        }
    }

    fun parseOrderLines(order: SalesOrderEntity, menuItems: List<MenuItemEntity>): List<CartLine> {
        return activeRepo.parseCartLinesFromOrder(order, menuItems)
    }

    private fun recordOrderUndo(orderId: String, status: String, paymentMode: String) {
        _orderUndoHistory.value = _orderUndoHistory.value + (
            orderId to OrderStateSnapshot(
                orderStatus = status,
                paymentMode = paymentMode.ifBlank { SmashingRepository.PAYMENT_MODE_UNPAID }
            )
        )
    }

    private fun clearOrderUndo(orderId: String) {
        if (_orderUndoHistory.value.containsKey(orderId)) {
            _orderUndoHistory.value = _orderUndoHistory.value - orderId
        }
    }

    private fun isServedAndPaid(status: String, paymentMode: String): Boolean {
        val cleanPay = paymentMode.trim().ifBlank { SmashingRepository.PAYMENT_MODE_UNPAID }
        return status.equals("SERVED", ignoreCase = true) &&
            !cleanPay.equals(SmashingRepository.PAYMENT_MODE_UNPAID, ignoreCase = true)
    }

    private fun emitOrderChangeToast(
        message: String,
        order: SalesOrderEntity,
        nextStatus: String,
        nextPaymentMode: String,
        prevStatus: String,
        prevPaymentMode: String
    ) {
        if (isServedAndPaid(nextStatus, nextPaymentMode)) {
            clearOrderUndo(order.orderId)
            _toasts.tryEmit(message)
        } else {
            recordOrderUndo(order.orderId, prevStatus, prevPaymentMode)
            _undoableOrderToasts.tryEmit(
                UndoableOrderToast(
                    message = message,
                    order = order,
                    previousStatus = prevStatus,
                    previousPaymentMode = prevPaymentMode
                )
            )
        }
    }

    fun verifyAdminPasswordOnServer(password: String, onResult: (Boolean, String?) -> Unit) {
        if (password.isBlank()) {
            onResult(false, "Please enter the admin password.")
            return
        }
        val repo = activeRepo
        if (repo.isTestingMode) {
            onResult(false, "Switch to Live mode to verify the password against the Google Sheet server.")
            return
        }
        viewModelScope.launch {
            repo.verifyEditPasswordOnServer(password).fold(
                onSuccess = { res ->
                    if (res.valid) {
                        onResult(true, null)
                    } else {
                        val msg = res.message.ifBlank {
                            if (res.lockedOut) {
                                "Too many wrong attempts. Please wait a few minutes and try again."
                            } else {
                                "Incorrect password (${res.remainingAttempts} attempts left)."
                            }
                        }
                        onResult(false, msg)
                    }
                },
                onFailure = { err ->
                    val fallback = "Cannot verify password right now. Check internet & ensure Apps Script v6.0 is deployed."
                    onResult(false, err.message?.takeIf { it.isNotBlank() } ?: fallback)
                }
            )
        }
    }

    fun toggleOrderStatus(order: SalesOrderEntity) {
        val repo = activeRepo
        val prevStatus = order.orderStatus
        val prevPayment = order.paymentMode.ifBlank { SmashingRepository.PAYMENT_MODE_UNPAID }
        viewModelScope.launch {
            try {
                val next = repo.toggleOrderStatus(order)
                val tail = if (repo.isTestingMode) " (Testing Sandbox)" else " • Syncing"
                emitOrderChangeToast(
                    message = "Order ${order.orderId} marked $next$tail",
                    order = order,
                    nextStatus = next,
                    nextPaymentMode = prevPayment,
                    prevStatus = prevStatus,
                    prevPaymentMode = prevPayment
                )
                if (!repo.isTestingMode) scheduleBackgroundSync(immediate = true)
            } catch (e: EntryLockedException) {
                _toasts.tryEmit(e.message ?: "Entry locked after 12 hours.")
            }
        }
    }

    fun markOrderServedImmediately(order: SalesOrderEntity) {
        val repo = activeRepo
        val prevStatus = order.orderStatus
        val prevPayment = order.paymentMode.ifBlank { SmashingRepository.PAYMENT_MODE_UNPAID }
        viewModelScope.launch {
            try {
                repo.updateOrderState(order, "SERVED", prevPayment)
                val tail = if (repo.isTestingMode) " (Testing Sandbox)" else " • Syncing"
                val paySuffix = if (prevPayment.equals(SmashingRepository.PAYMENT_MODE_UNPAID, ignoreCase = true)) {
                    " • Select UPI or Cash"
                } else {
                    " • $prevPayment"
                }
                emitOrderChangeToast(
                    message = "Order ${order.orderId} marked SERVED$paySuffix$tail",
                    order = order,
                    nextStatus = "SERVED",
                    nextPaymentMode = prevPayment,
                    prevStatus = prevStatus,
                    prevPaymentMode = prevPayment
                )
                if (!repo.isTestingMode) scheduleBackgroundSync(immediate = true)
            } catch (e: EntryLockedException) {
                _toasts.tryEmit(e.message ?: "Entry locked after 12 hours.")
            }
        }
    }

    fun setOrderPaymentMode(order: SalesOrderEntity, paymentMode: String) {
        val repo = activeRepo
        val prevStatus = order.orderStatus
        val prevPayment = order.paymentMode.ifBlank { SmashingRepository.PAYMENT_MODE_UNPAID }
        viewModelScope.launch {
            try {
                val (_, savedMode) = repo.updateOrderState(order, prevStatus, paymentMode)
                val tail = if (repo.isTestingMode) " (Testing Sandbox)" else " • Syncing"
                emitOrderChangeToast(
                    message = "Order ${order.orderId} paid via $savedMode$tail",
                    order = order,
                    nextStatus = prevStatus,
                    nextPaymentMode = savedMode,
                    prevStatus = prevStatus,
                    prevPaymentMode = prevPayment
                )
                if (!repo.isTestingMode) scheduleBackgroundSync(immediate = true)
            } catch (e: EntryLockedException) {
                _toasts.tryEmit(e.message ?: "Entry locked after 12 hours.")
            }
        }
    }

    fun markOrderServed(order: SalesOrderEntity, paymentMode: String) {
        val repo = activeRepo
        val prevStatus = order.orderStatus
        val prevPayment = order.paymentMode.ifBlank { SmashingRepository.PAYMENT_MODE_UNPAID }
        viewModelScope.launch {
            try {
                val mode = repo.markOrderServed(order, paymentMode)
                val tail = if (repo.isTestingMode) " (Testing Sandbox)" else " • Syncing"
                emitOrderChangeToast(
                    message = "Order ${order.orderId} served • Paid via $mode$tail",
                    order = order,
                    nextStatus = "SERVED",
                    nextPaymentMode = mode,
                    prevStatus = prevStatus,
                    prevPaymentMode = prevPayment
                )
                if (!repo.isTestingMode) scheduleBackgroundSync(immediate = true)
            } catch (e: EntryLockedException) {
                _toasts.tryEmit(e.message ?: "Entry locked after 12 hours.")
            }
        }
    }

    fun undoOrderChange(order: SalesOrderEntity) {
        val snapshot = _orderUndoHistory.value[order.orderId]
        if (snapshot != null) {
            restoreOrderState(order, snapshot.orderStatus, snapshot.paymentMode)
        } else {
            val targetStatus = if (order.orderStatus == "SERVED") "PENDING" else "SERVED"
            val currentPay = order.paymentMode.ifBlank { SmashingRepository.PAYMENT_MODE_UNPAID }
            restoreOrderState(order, targetStatus, currentPay)
        }
    }

    fun restoreOrderState(order: SalesOrderEntity, status: String, paymentMode: String) {
        val repo = activeRepo
        viewModelScope.launch {
            try {
                val (restoredStatus, restoredPay) = repo.updateOrderState(order, status, paymentMode)
                clearOrderUndo(order.orderId)
                val tail = if (repo.isTestingMode) " (Testing Sandbox)" else " • Syncing"
                _toasts.tryEmit("Restored ${order.orderId} to $restoredStatus • $restoredPay$tail")
                if (!repo.isTestingMode) scheduleBackgroundSync(immediate = true)
            } catch (e: EntryLockedException) {
                _toasts.tryEmit(e.message ?: "Entry locked after 12 hours.")
            }
        }
    }

    fun saveEditedOrder(
        original: SalesOrderEntity,
        newLines: List<CartLine>,
        paymentMode: String,
        customerName: String,
        note: String,
        orderStatus: String,
        overridePassword: String? = null,
        onComplete: () -> Unit
    ) {
        if (newLines.isEmpty() || _isSubmitting.value) return
        val repo = activeRepo
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                repo.updateExistingOrder(
                    original = original,
                    newLines = newLines,
                    paymentMode = paymentMode,
                    customerName = customerName,
                    note = note,
                    orderStatus = orderStatus,
                    overridePassword = overridePassword
                )
                _toasts.tryEmit(
                    if (repo.isTestingMode) "Updated in Testing Sandbox only"
                    else "Order updated • Syncing in background"
                )
                onComplete()
                if (!repo.isTestingMode) scheduleBackgroundSync(immediate = true)
            } catch (e: EntryLockedException) {
                _toasts.tryEmit(e.message ?: "Order is locked after 12 hours.")
            } catch (e: Exception) {
                _toasts.tryEmit("Update failed: ${e.message}")
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun deleteCancelledOrder(
        order: SalesOrderEntity,
        overridePassword: String? = null,
        onComplete: () -> Unit
    ) {
        val repo = activeRepo
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                repo.deleteCancelledOrder(order, overridePassword = overridePassword)
                _toasts.tryEmit(
                    if (repo.isTestingMode) "Deleted in Testing Sandbox only"
                    else "Cancelled ${order.orderId} • Syncing in background"
                )
                onComplete()
                if (!repo.isTestingMode) scheduleBackgroundSync(immediate = true)
            } catch (e: EntryLockedException) {
                _toasts.tryEmit(e.message ?: "Order is locked after 12 hours.")
            } catch (e: Exception) {
                _toasts.tryEmit("Delete failed: ${e.message}")
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun addExpense(category: String, description: String, paidBy: String, amount: Double, onComplete: () -> Unit) {
        if (description.isBlank() || amount <= 0.0) {
            _toasts.tryEmit("Enter description and valid amount")
            return
        }
        val repo = activeRepo
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                repo.addExpense(category, description, paidBy, amount)
                _toasts.tryEmit(
                    if (repo.isTestingMode) "Expense saved in Testing Sandbox only"
                    else "Expense saved • Syncing in background"
                )
                onComplete()
                if (!repo.isTestingMode) scheduleBackgroundSync(immediate = true)
            } catch (e: Exception) {
                _toasts.tryEmit("Failed to log expense: ${e.message}")
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun updateExpense(
        original: ExpenseEntryEntity,
        category: String,
        description: String,
        paidBy: String,
        amount: Double,
        dateIso: String,
        overridePassword: String? = null,
        onComplete: () -> Unit
    ) {
        if (description.isBlank() || amount <= 0.0) {
            _toasts.tryEmit("Enter description and valid amount")
            return
        }
        val cleanDate = dateIso.trim()
        if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(cleanDate)) {
            _toasts.tryEmit("Use date format YYYY-MM-DD (e.g. ${todayIso()})")
            return
        }
        val repo = activeRepo
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                repo.updateExpense(
                    original = original,
                    category = category,
                    description = description,
                    paidBy = paidBy,
                    amount = amount,
                    dateIso = cleanDate,
                    overridePassword = overridePassword
                )
                _toasts.tryEmit(
                    if (repo.isTestingMode) "Expense updated in Testing Sandbox only"
                    else "Expense updated • Syncing in background"
                )
                onComplete()
                if (!repo.isTestingMode) scheduleBackgroundSync(immediate = true)
            } catch (e: EntryLockedException) {
                _toasts.tryEmit(e.message ?: "Expense is locked after 12 hours.")
            } catch (e: Exception) {
                _toasts.tryEmit("Failed to update expense: ${e.message}")
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun deleteExpense(
        expense: ExpenseEntryEntity,
        overridePassword: String? = null,
        onComplete: () -> Unit = {}
    ) {
        val repo = activeRepo
        viewModelScope.launch {
            try {
                repo.deleteExpense(expense, overridePassword = overridePassword)
                _toasts.tryEmit(
                    if (repo.isTestingMode) "Removed expense from Testing Sandbox"
                    else "Removed expense • Syncing in background"
                )
                onComplete()
                if (!repo.isTestingMode) scheduleBackgroundSync(immediate = true)
            } catch (e: EntryLockedException) {
                _toasts.tryEmit(e.message ?: "Expense is locked after 12 hours.")
            } catch (e: Exception) {
                _toasts.tryEmit("Delete failed: ${e.message}")
            }
        }
    }

    fun updateMenuItem(item: MenuItemEntity, onComplete: () -> Unit) {
        val repo = activeRepo
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                repo.updateMenuItem(item)
                _toasts.tryEmit(
                    if (repo.isTestingMode) "Updated ${item.name} in Testing Sandbox"
                    else "Updated ${item.name} • Syncing in background"
                )
                onComplete()
                if (!repo.isTestingMode) scheduleBackgroundSync(immediate = true)
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun deleteMenuItem(item: MenuItemEntity, onComplete: () -> Unit = {}) {
        val repo = activeRepo
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                repo.deleteMenuItem(item.id)
                _cart.value = _cart.value.filterNot { it.menuItem.id == item.id }
                _toasts.tryEmit(
                    if (repo.isTestingMode) "Deleted ${item.name} from Testing Sandbox"
                    else "Deleted ${item.name} • Syncing in background"
                )
                onComplete()
                if (!repo.isTestingMode) scheduleBackgroundSync(immediate = true)
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun saveEmployee(employee: EmployeeEntity, onComplete: () -> Unit) {
        val repo = activeRepo
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                repo.saveEmployee(employee)
                val tail = if (repo.isTestingMode) " (Testing Sandbox)" else " • Syncing"
                _toasts.tryEmit("Saved ${employee.name}$tail")
                onComplete()
                if (!repo.isTestingMode) scheduleBackgroundSync(immediate = true)
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun deleteEmployee(employee: EmployeeEntity, onComplete: () -> Unit) {
        val repo = activeRepo
        viewModelScope.launch {
            repo.deleteEmployee(employee.id)
            val tail = if (repo.isTestingMode) " (Testing Sandbox)" else " • Syncing"
            _toasts.tryEmit("Removed ${employee.name}$tail")
            onComplete()
            if (!repo.isTestingMode) scheduleBackgroundSync(immediate = true)
        }
    }

    fun saveAttendance(
        employee: EmployeeEntity,
        dateIso: String,
        status: String,
        checkInTime: String,
        checkOutTime: String,
        notes: String,
        onComplete: () -> Unit = {}
    ) {
        val repo = activeRepo
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                val saved = repo.saveAttendance(
                    employee = employee,
                    dateIso = dateIso,
                    status = status,
                    checkInTime = checkInTime,
                    checkOutTime = checkOutTime,
                    notes = notes
                )
                val tail = if (repo.isTestingMode) " (Testing Sandbox)" else " • Syncing"
                val detail = if (saved.status == AttendanceUtils.STATUS_ABSENT) {
                    "Absent"
                } else {
                    "Present • ${AttendanceUtils.formatDurationFromHours(saved.totalHours)}"
                }
                _toasts.tryEmit("${employee.name} ($detail)$tail")
                onComplete()
                if (!repo.isTestingMode) scheduleBackgroundSync(immediate = true)
            } catch (e: Exception) {
                _toasts.tryEmit("Failed to save attendance: ${e.message}")
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun deleteAttendance(attendanceId: String, label: String = "attendance") {
        val repo = activeRepo
        viewModelScope.launch {
            try {
                repo.deleteAttendance(attendanceId)
                val tail = if (repo.isTestingMode) " (Testing Sandbox)" else " • Syncing"
                _toasts.tryEmit("Cleared $label$tail")
                if (!repo.isTestingMode) scheduleBackgroundSync(immediate = true)
            } catch (e: Exception) {
                _toasts.tryEmit("Could not clear attendance: ${e.message}")
            }
        }
    }

    fun persistPickedImage(
        uri: Uri,
        bucket: String,
        entityId: String,
        onSaved: (String) -> Unit
    ) {
        viewModelScope.launch {
            ImageStorageHelper.persistPickedImage(appContext, uri, bucket, entityId).fold(
                onSuccess = { path -> onSaved(path) },
                onFailure = { err -> _toasts.tryEmit("Image error: ${err.message}") }
            )
        }
    }

    fun switchAppIcon(option: AppIconOption) {
        viewModelScope.launch {
            runCatching {
                AppIconManager.switchIcon(appContext, option)
                activeRepo.saveSelectedIconId(option.id)
                _toasts.tryEmit("App icon changed to ${option.label}. Launcher updates shortly.")
            }.onFailure { err ->
                _toasts.tryEmit("Could not switch icon: ${err.message}")
            }
        }
    }

    fun syncAllNow() {
        viewModelScope.launch {
            val repo = activeRepo
            if (repo.isTestingMode) {
                _toasts.tryEmit("Testing Sandbox is isolated — live Google Sheets are protected.")
                return@launch
            }
            _isSyncing.value = true
            val res = repo.syncAllWithSheets()
            _isSyncing.value = false
            res.fold(
                onSuccess = { _toasts.tryEmit(it) },
                onFailure = { _toasts.tryEmit(it.message ?: "Sync failed") }
            )
        }
    }

    // --- GitHub In-App Updates (Testing & Live) ---

    fun setUpdateChannel(channel: UpdateChannel) {
        val modeChannel = if (_activeMode.value == AppMode.TESTING) UpdateChannel.TESTING else UpdateChannel.LIVE
        viewModelScope.launch {
            activeRepo.saveUpdateChannel(modeChannel)
            _updateCheckState.value = UpdateCheckState.Idle
            _downloadState.value = DownloadProgressState.Idle
            if (channel != modeChannel) {
                _toasts.tryEmit(
                    if (modeChannel == UpdateChannel.LIVE) {
                        "Switch to Testing Mode first to check Testing builds."
                    } else {
                        "Switch to Live Mode to check promoted Live releases."
                    }
                )
            }
        }
    }

    fun saveAndCheckGitHubUpdate(repoSlug: String, token: String, channel: UpdateChannel) {
        val lockedChannel = if (_activeMode.value == AppMode.TESTING) UpdateChannel.TESTING else UpdateChannel.LIVE
        viewModelScope.launch {
            activeRepo.saveGitHubConfig(repoSlug, token, lockedChannel)
            _updateCheckState.value = UpdateCheckState.Checking
            _downloadState.value = DownloadProgressState.Idle
            val res = updateManager.checkLatestRelease(repoSlug, lockedChannel, token)
            activeRepo.saveLastUpdateCheck(System.currentTimeMillis())
            res.fold(
                onSuccess = { release ->
                    if (release == null) {
                        _updateCheckState.value = UpdateCheckState.Error(
                            if (lockedChannel == UpdateChannel.LIVE) {
                                "No promoted Live APK release found yet. Testing builds stay hidden until promoted on GitHub."
                            } else {
                                "No Testing pre-release APK found yet. Push to '${lockedChannel.branchHint}' to trigger a build."
                            }
                        )
                    } else {
                        val settings = uiState.value.settings
                        val currentTag = if (lockedChannel == UpdateChannel.LIVE) {
                            settings.installedLiveTag
                        } else {
                            settings.installedTestingTag.ifBlank { "none" }
                        }
                        val isNewer = if (lockedChannel == UpdateChannel.LIVE) {
                            ReleaseVersionHelper.isRemoteLiveNewer(release.tagName, currentTag)
                        } else {
                            release.tagName != settings.installedTestingTag
                        }
                        _updateCheckState.value = if (isNewer) {
                            UpdateCheckState.UpdateAvailable(release, isNewerThanCurrent = true)
                        } else {
                            UpdateCheckState.UpToDate(currentTag, lockedChannel)
                        }
                        _toasts.tryEmit(
                            if (isNewer) "Update found: ${release.tagName}" else "You're on latest ${lockedChannel.label} (${release.tagName})"
                        )
                    }
                },
                onFailure = { err ->
                    _updateCheckState.value = UpdateCheckState.Error(err.message ?: "Update check failed")
                }
            )
        }
    }

    fun downloadAndInstallRelease(release: GitHubReleaseInfo) {
        val token = uiState.value.settings.githubToken
        viewModelScope.launch {
            _downloadState.value = DownloadProgressState.Downloading(0f, 0f, release.apkSizeBytes / 1_048_576f)
            val result = updateManager.downloadApk(appContext, release, token) { frac, dlMb, totalMb ->
                _downloadState.value = DownloadProgressState.Downloading(frac, dlMb, totalMb)
            }
            result.fold(
                onSuccess = { apkFile ->
                    _downloadState.value = DownloadProgressState.ReadyToInstall(
                        apkFile = apkFile,
                        tagName = release.tagName,
                        isPrerelease = release.isPrerelease
                    )
                    val launched = updateManager.launchApkInstaller(appContext, apkFile)
                    if (launched) {
                        recordInstalledReleaseTag(release.tagName, release.isPrerelease)
                        _toasts.tryEmit("Opening installer for ${release.tagName}")
                    } else {
                        _toasts.tryEmit("Allow 'Install unknown apps' for Smashing Burger, then tap Install APK again.")
                    }
                },
                onFailure = { err ->
                    _downloadState.value = DownloadProgressState.Error(err.message ?: "Download failed")
                    _toasts.tryEmit("Download failed: ${err.message}")
                }
            )
        }
    }

    fun launchDownloadedApk(apkFile: File, tagName: String, isPrerelease: Boolean = false) {
        viewModelScope.launch {
            val launched = updateManager.launchApkInstaller(appContext, apkFile)
            if (launched) {
                recordInstalledReleaseTag(tagName, isPrerelease)
            } else {
                _toasts.tryEmit("Please enable 'Install unknown apps', then return and tap Install.")
            }
        }
    }

    private suspend fun recordInstalledReleaseTag(tagName: String, isPrerelease: Boolean) {
        if (isPrerelease || ReleaseVersionHelper.isTestingTag(tagName)) {
            activeRepo.saveInstalledTestingTag(tagName)
        } else {
            activeRepo.saveInstalledLiveTag(tagName)
        }
    }

    fun setTimeframe(tf: DashboardTimeframe) {
        _timeframe.value = tf
    }

    fun saveGstSettings(inclusive: Boolean, rate: Double) {
        viewModelScope.launch {
            activeRepo.saveGstSettings(inclusive, rate)
            _toasts.tryEmit("GST settings updated")
        }
    }

    fun saveGstInclusive(inclusive: Boolean) {
        viewModelScope.launch {
            activeRepo.saveGstInclusive(inclusive)
        }
    }

    fun saveShowPaymentOptions(enabled: Boolean) {
        viewModelScope.launch {
            activeRepo.saveShowPaymentOptions(enabled)
            _toasts.tryEmit(
                if (enabled) "Payment type options enabled"
                else "Payment type hidden • Defaulting new orders to Cash"
            )
        }
    }

    fun saveShowMarkServedStep(enabled: Boolean) {
        viewModelScope.launch {
            activeRepo.saveShowMarkServedStep(enabled)
            _toasts.tryEmit(
                if (enabled) "Mark Served step enabled"
                else "New orders will be marked Served automatically"
            )
        }
    }

    fun saveLabourBudget(amount: Double) {
        viewModelScope.launch {
            activeRepo.saveLabourBudget(amount)
            _toasts.tryEmit("Monthly labour benchmark saved")
        }
    }

    // --- Bluetooth Thermal Printer (Posiflow KP307-UEWB 80mm ESC/POS) ---

    fun savePrinterSettings(
        name: String,
        mac: String,
        paperWidthChars: Int,
        autoCut: Boolean,
        autoPrintBill: Boolean,
        autoPrintKot: Boolean
    ) {
        viewModelScope.launch {
            activeRepo.savePrinterSettings(name, mac, paperWidthChars, autoCut, autoPrintBill, autoPrintKot)
        }
    }

    fun saveAutoCutEnabled(enabled: Boolean) {
        viewModelScope.launch { activeRepo.saveAutoCutEnabled(enabled) }
    }

    fun savePrintBillOnSubmit(enabled: Boolean) {
        viewModelScope.launch { activeRepo.savePrintBillOnSubmit(enabled) }
    }

    fun savePrintKotOnSubmit(enabled: Boolean) {
        viewModelScope.launch { activeRepo.savePrintKotOnSubmit(enabled) }
    }

    fun savePrinterEnabled(enabled: Boolean) {
        viewModelScope.launch {
            activeRepo.savePrinterEnabled(enabled)
            _toasts.tryEmit(
                if (enabled) "Printer enabled • Print buttons shown"
                else "Printer turned off • Print buttons hidden"
            )
        }
    }

    fun printTestSlip() {
        val cfg = uiState.value.settings
        if (!cfg.isPrinterActive) {
            _toasts.tryEmit(
                if (!cfg.hasPrinter) "Select your paired Posiflow printer first."
                else "Printer is turned off. Enable 'Use printer' above to print."
            )
            return
        }
        viewModelScope.launch {
            _isPrinting.value = true
            val res = EscPosPrinterManager.printTestSlip(
                context = appContext,
                printerMac = cfg.printerMac,
                printerName = cfg.printerName,
                paperWidthChars = cfg.paperWidthChars,
                autoCut = cfg.autoCutEnabled
            )
            _isPrinting.value = false
            res.fold(
                onSuccess = { _toasts.tryEmit("Test slip sent to ${cfg.printerName}") },
                onFailure = { _toasts.tryEmit("Print failed: ${it.message}") }
            )
        }
    }

    fun printOrderBill(order: SalesOrderEntity) {
        val cfg = uiState.value.settings
        if (!cfg.isPrinterActive) {
            _toasts.tryEmit(
                if (!cfg.hasPrinter) "No printer paired. Open Setup → Thermal Printer."
                else "Printer is turned off. Enable it in Setup → Thermal Printer."
            )
            return
        }
        viewModelScope.launch {
            _isPrinting.value = true
            val res = EscPosPrinterManager.printCustomerBill(
                context = appContext,
                printerMac = cfg.printerMac,
                order = order,
                gstInclusive = cfg.gstInclusive,
                gstRatePercent = cfg.gstRatePercent,
                paperWidthChars = cfg.paperWidthChars,
                autoCut = cfg.autoCutEnabled
            )
            _isPrinting.value = false
            res.fold(
                onSuccess = { _toasts.tryEmit("Bill printed for ${order.orderId}") },
                onFailure = { _toasts.tryEmit("Bill print failed: ${it.message}") }
            )
        }
    }

    fun printOrderKot(order: SalesOrderEntity) {
        val cfg = uiState.value.settings
        if (!cfg.isPrinterActive) {
            _toasts.tryEmit(
                if (!cfg.hasPrinter) "No printer paired. Open Setup → Thermal Printer."
                else "Printer is turned off. Enable it in Setup → Thermal Printer."
            )
            return
        }
        viewModelScope.launch {
            _isPrinting.value = true
            val res = EscPosPrinterManager.printKot(
                context = appContext,
                printerMac = cfg.printerMac,
                order = order,
                paperWidthChars = cfg.paperWidthChars,
                autoCut = cfg.autoCutEnabled
            )
            _isPrinting.value = false
            res.fold(
                onSuccess = { _toasts.tryEmit("KOT printed for ${order.orderId}") },
                onFailure = { _toasts.tryEmit("KOT print failed: ${it.message}") }
            )
        }
    }

    fun todayIso(): String = isoDateFmt.get()?.format(Date()).orEmpty()
    fun currentMonthKey(): String = monthKeyFmt.get()?.format(Date()).orEmpty()
    fun currentYearKey(): String = yearKeyFmt.get()?.format(Date()).orEmpty()

    companion object {
        private const val MULTI_DEVICE_POLL_INTERVAL_MS = 12_000L

        private val isoDateFmt: ThreadLocal<SimpleDateFormat> = object : ThreadLocal<SimpleDateFormat>() {
            override fun initialValue(): SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        }
        private val monthKeyFmt: ThreadLocal<SimpleDateFormat> = object : ThreadLocal<SimpleDateFormat>() {
            override fun initialValue(): SimpleDateFormat = SimpleDateFormat("yyyy-MM", Locale.US)
        }
        private val yearKeyFmt: ThreadLocal<SimpleDateFormat> = object : ThreadLocal<SimpleDateFormat>() {
            override fun initialValue(): SimpleDateFormat = SimpleDateFormat("yyyy", Locale.US)
        }
    }
}
