package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.AppSettings
import com.example.data.local.EmployeeEntity
import com.example.data.local.ExpenseEntryEntity
import com.example.data.local.MenuItemEntity
import com.example.data.local.SalesOrderEntity
import com.example.data.local.SettingsDataStore
import com.example.data.remote.DownloadProgressState
import com.example.data.remote.GitHubReleaseInfo
import com.example.data.remote.GitHubUpdateManager
import com.example.data.remote.GoogleSheetsClient
import com.example.data.remote.UpdateChannel
import com.example.data.remote.UpdateCheckState
import com.example.data.repository.CartLine
import com.example.data.repository.SmashingRepository
import com.example.util.AppIconManager
import com.example.util.AppIconOption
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
    val settings: AppSettings = AppSettings(),
    val cart: List<CartLine> = emptyList(),
    val isSyncing: Boolean = false,
    val isSubmitting: Boolean = false,
    val isPrinting: Boolean = false,
    val timeframe: DashboardTimeframe = DashboardTimeframe.THIS_MONTH,
    val updateCheckState: UpdateCheckState = UpdateCheckState.Idle,
    val downloadState: DownloadProgressState = DownloadProgressState.Idle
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
            salesOrders.count { it.syncStatus != "SYNCED" } +
                expenses.count { it.syncStatus != "SYNCED" }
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

    // Starts null on launch so user explicitly chooses Live vs Testing every time they open the app
    private val _selectedMode = MutableStateFlow<AppMode?>(null)
    val selectedMode: StateFlow<AppMode?> = _selectedMode.asStateFlow()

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

    val uiState: StateFlow<MainUiState> = _activeMode.flatMapLatest { mode ->
        val repo = if (mode == AppMode.TESTING) testingRepository else liveRepository
        combine(
            combine(
                repo.menuItems,
                repo.employees,
                repo.salesOrders,
                repo.expenses
            ) { menu, emp, sales, exp ->
                MainUiState(
                    appMode = mode,
                    menuItems = menu,
                    employees = emp,
                    salesOrders = sales,
                    expenses = exp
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
                _updateCheckState,
                _downloadState,
                _isPrinting
            ) { updateState, dlState, printing ->
                Triple(updateState, dlState, printing)
            }
        ) { base, meta, upd ->
            base.copy(
                settings = meta.first.first,
                cart = meta.first.second,
                isSyncing = meta.first.third,
                isSubmitting = meta.second,
                isPrinting = upd.third,
                timeframe = meta.third,
                updateCheckState = upd.first,
                downloadState = upd.second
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
        }
    }

    fun enterEnvironment(mode: AppMode) {
        _cart.value = emptyList()
        _activeMode.value = mode
        _selectedMode.value = mode
        viewModelScope.launch {
            activeRepo.ensureSeeded()
            if (mode == AppMode.TESTING) {
                _toasts.tryEmit("Testing Sandbox active — Google Sheets & Live DB are fully protected.")
            }
        }
    }

    fun openEnvironmentSelector() {
        _selectedMode.value = null
    }

    fun addToCart(item: MenuItemEntity, extraCheese: Boolean = false, makeSpicier: Boolean = false) {
        val current = _cart.value.toMutableList()
        val idx = current.indexOfFirst {
            it.menuItem.id == item.id &&
                it.extraCheese == extraCheese &&
                it.makeSpicier == makeSpicier
        }
        if (idx >= 0) {
            current[idx] = current[idx].copy(qty = current[idx].qty + 1)
        } else {
            current.add(CartLine(item, 1, extraCheese, makeSpicier))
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
            it.menuItem.id == line.menuItem.id &&
                it.extraCheese == line.extraCheese &&
                it.makeSpicier == line.makeSpicier
        }
        if (idx >= 0) {
            val next = current[idx].qty + delta
            if (next <= 0) current.removeAt(idx)
            else current[idx] = current[idx].copy(qty = next)
            _cart.value = current
        }
    }

    fun toggleLineAddon(line: CartLine, cheese: Boolean? = null, spicy: Boolean? = null) {
        val current = _cart.value.toMutableList()
        val idx = current.indexOfFirst {
            it.menuItem.id == line.menuItem.id &&
                it.extraCheese == line.extraCheese &&
                it.makeSpicier == line.makeSpicier
        }
        if (idx >= 0) {
            current[idx] = current[idx].copy(
                extraCheese = cheese ?: current[idx].extraCheese,
                makeSpicier = spicy ?: current[idx].makeSpicier
            )
            _cart.value = current
        }
    }

    fun clearCart() {
        _cart.value = emptyList()
    }

    fun submitOrder(
        paymentMode: String,
        customerName: String,
        note: String,
        printBill: Boolean = uiState.value.settings.printBillOnSubmit,
        printKot: Boolean = uiState.value.settings.printKotOnSubmit,
        onComplete: () -> Unit
    ) {
        val lines = _cart.value
        if (lines.isEmpty() || _isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                val repo = activeRepo
                val (order, synced) = repo.submitOrder(lines, paymentMode, customerName, note)
                _cart.value = emptyList()
                val syncNote = when {
                    repo.isTestingMode -> "Testing Sandbox only (no Sheet sync)"
                    synced -> "Synced to Google Sheets"
                    else -> "Saved locally — pending sync"
                }
                _toasts.tryEmit("Order ₹${order.grossAmount.toInt()} logged (Profit ₹${order.netProfit.toInt()}) • $syncNote")
                onComplete()
                if (uiState.value.settings.hasPrinter && (printKot || printBill)) {
                    val cfg = uiState.value.settings
                    _isPrinting.value = true
                    try {
                        if (printKot) {
                            EscPosPrinterManager.printKot(appContext, cfg.printerMac, order, cfg.paperWidthChars, cfg.autoCutEnabled)
                                .onFailure { _toasts.tryEmit("KOT print failed: ${it.message}") }
                        }
                        if (printBill) {
                            EscPosPrinterManager.printCustomerBill(
                                appContext, cfg.printerMac, order,
                                cfg.gstInclusive, cfg.gstRatePercent,
                                cfg.paperWidthChars, cfg.autoCutEnabled
                            ).onFailure { _toasts.tryEmit("Bill print failed: ${it.message}") }
                        }
                    } finally {
                        _isPrinting.value = false
                    }
                }
            } catch (e: Exception) {
                _toasts.tryEmit("Could not submit order: ${e.message}")
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun parseOrderLines(order: SalesOrderEntity, menuItems: List<MenuItemEntity>): List<CartLine> {
        return activeRepo.parseCartLinesFromOrder(order, menuItems)
    }

    fun toggleOrderStatus(order: SalesOrderEntity) {
        viewModelScope.launch {
            val repo = activeRepo
            val (next, synced) = repo.toggleOrderStatus(order)
            val tail = when {
                repo.isTestingMode -> " (Testing Sandbox)"
                synced -> " & synced to Sheets"
                else -> " (saved locally)"
            }
            _toasts.tryEmit("Order ${order.orderId} marked $next$tail")
        }
    }

    fun saveEditedOrder(
        original: SalesOrderEntity,
        newLines: List<CartLine>,
        paymentMode: String,
        customerName: String,
        note: String,
        orderStatus: String,
        onComplete: () -> Unit
    ) {
        if (newLines.isEmpty() || _isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                val repo = activeRepo
                val synced = repo.updateExistingOrder(original, newLines, paymentMode, customerName, note, orderStatus)
                _toasts.tryEmit(
                    when {
                        repo.isTestingMode -> "Updated in Testing Sandbox only"
                        synced -> "Order updated & synced to Sheets"
                        else -> "Order updated locally — pending sync"
                    }
                )
                onComplete()
            } catch (e: Exception) {
                _toasts.tryEmit("Update failed: ${e.message}")
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun deleteCancelledOrder(order: SalesOrderEntity, onComplete: () -> Unit) {
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                val repo = activeRepo
                val synced = repo.deleteCancelledOrder(order)
                _toasts.tryEmit(
                    when {
                        repo.isTestingMode -> "Deleted in Testing Sandbox only"
                        synced -> "Cancelled ${order.orderId} & removed from Sheets"
                        else -> "Deleted ${order.orderId} locally"
                    }
                )
                onComplete()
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
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                val repo = activeRepo
                val synced = repo.addExpense(category, description, paidBy, amount)
                val msg = when {
                    repo.isTestingMode -> "Expense saved in Testing Sandbox only"
                    synced -> "Expense synced to Google Sheets"
                    else -> "Expense saved locally"
                }
                _toasts.tryEmit(msg)
                onComplete()
            } catch (e: Exception) {
                _toasts.tryEmit("Failed to log expense: ${e.message}")
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun deleteExpense(expense: ExpenseEntryEntity) {
        viewModelScope.launch {
            val repo = activeRepo
            val synced = repo.deleteExpense(expense)
            val msg = when {
                repo.isTestingMode -> "Removed expense from Testing Sandbox"
                synced -> "Removed expense & synced to Sheets"
                else -> "Removed expense locally"
            }
            _toasts.tryEmit(msg)
        }
    }

    fun updateMenuItem(item: MenuItemEntity, onComplete: () -> Unit) {
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                val repo = activeRepo
                val synced = repo.updateMenuItem(item)
                val msg = when {
                    repo.isTestingMode -> "Updated ${item.name} in Testing Sandbox"
                    synced -> "Updated ${item.name} on Sheets"
                    else -> "Updated ${item.name} locally"
                }
                _toasts.tryEmit(msg)
                onComplete()
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun saveEmployee(employee: EmployeeEntity, onComplete: () -> Unit) {
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                val repo = activeRepo
                val synced = repo.saveEmployee(employee)
                val tail = when {
                    repo.isTestingMode -> " (Testing Sandbox)"
                    synced -> " & synced to Sheets"
                    else -> " (saved locally)"
                }
                _toasts.tryEmit("Saved ${employee.name}$tail")
                onComplete()
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun deleteEmployee(employee: EmployeeEntity, onComplete: () -> Unit) {
        viewModelScope.launch {
            val repo = activeRepo
            val synced = repo.deleteEmployee(employee.id)
            val tail = when {
                repo.isTestingMode -> " (Testing Sandbox)"
                synced -> " & removed from Sheets"
                else -> ""
            }
            _toasts.tryEmit("Removed ${employee.name}$tail")
            onComplete()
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
        viewModelScope.launch {
            activeRepo.saveUpdateChannel(channel)
            _updateCheckState.value = UpdateCheckState.Idle
            _downloadState.value = DownloadProgressState.Idle
            _toasts.tryEmit("Switched update channel to ${channel.label}")
        }
    }

    fun saveAndCheckGitHubUpdate(repoSlug: String, token: String, channel: UpdateChannel) {
        viewModelScope.launch {
            activeRepo.saveGitHubConfig(repoSlug, token, channel)
            _updateCheckState.value = UpdateCheckState.Checking
            _downloadState.value = DownloadProgressState.Idle
            val res = updateManager.checkLatestRelease(repoSlug, channel, token)
            activeRepo.saveLastUpdateCheck(System.currentTimeMillis())
            res.fold(
                onSuccess = { release ->
                    if (release == null) {
                        _updateCheckState.value = UpdateCheckState.Error(
                            "No ${channel.label} APK release found yet. Push to '${channel.branchHint}' branch to trigger GitHub Actions."
                        )
                    } else {
                        val currentTag = uiState.value.settings.installedReleaseTag
                        val isNewer = release.tagName != currentTag
                        _updateCheckState.value = if (isNewer) {
                            UpdateCheckState.UpdateAvailable(release, isNewerThanCurrent = true)
                        } else {
                            UpdateCheckState.UpToDate(currentTag, channel)
                        }
                        _toasts.tryEmit(
                            if (isNewer) "Update found: ${release.tagName}" else "You're on latest ${channel.label} (${release.tagName})"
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
                    _downloadState.value = DownloadProgressState.ReadyToInstall(apkFile, release.tagName)
                    val launched = updateManager.launchApkInstaller(appContext, apkFile)
                    if (launched) {
                        activeRepo.saveInstalledReleaseTag(release.tagName)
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

    fun launchDownloadedApk(apkFile: File, tagName: String) {
        viewModelScope.launch {
            val launched = updateManager.launchApkInstaller(appContext, apkFile)
            if (launched) {
                activeRepo.saveInstalledReleaseTag(tagName)
            } else {
                _toasts.tryEmit("Please enable 'Install unknown apps', then return and tap Install.")
            }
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

    fun printTestSlip() {
        val cfg = uiState.value.settings
        if (!cfg.hasPrinter) {
            _toasts.tryEmit("Select your paired Posiflow printer first.")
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
        if (!cfg.hasPrinter) {
            _toasts.tryEmit("No printer paired. Open Setup → Thermal Printer.")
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
        if (!cfg.hasPrinter) {
            _toasts.tryEmit("No printer paired. Open Setup → Thermal Printer.")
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

    fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    fun currentMonthKey(): String = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
    fun currentYearKey(): String = SimpleDateFormat("yyyy", Locale.US).format(Date())
}
