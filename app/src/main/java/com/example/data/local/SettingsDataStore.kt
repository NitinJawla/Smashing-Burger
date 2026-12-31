package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import com.example.data.AppConfig
import com.example.data.remote.ReleaseVersionHelper
import com.example.data.remote.UpdateChannel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "smashing_settings")

data class AddonOption(
    val id: String,
    val name: String,
    val price: Double,
    val cogs: Double
) {
    companion object {
        const val ID_EXTRA_CHEESE = "ADD_CHEESE"
        const val ID_MAKE_SPICIER = "ADD_SPICIER"

        val DEFAULTS: List<AddonOption> = listOf(
            AddonOption(id = ID_EXTRA_CHEESE, name = "Extra Cheese", price = 20.0, cogs = 8.0),
            AddonOption(id = ID_MAKE_SPICIER, name = "Make Spicier", price = 20.0, cogs = 2.5)
        )

        fun decodeList(raw: String?): List<AddonOption> {
            if (raw == null) return DEFAULTS
            val result = mutableListOf<AddonOption>()
            val parsed = runCatching {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").trim()
                    val name = o.optString("name", "").trim()
                    if (id.isBlank() || name.isBlank()) continue
                    result.add(
                        AddonOption(
                            id = id,
                            name = name,
                            price = o.optDouble("price", 0.0).coerceAtLeast(0.0),
                            cogs = o.optDouble("cogs", 0.0).coerceAtLeast(0.0)
                        )
                    )
                }
            }
            return if (parsed.isSuccess) result else DEFAULTS
        }

        fun encodeList(addons: List<AddonOption>): String {
            val arr = JSONArray()
            for (a in addons) {
                arr.put(JSONObject().apply {
                    put("id", a.id)
                    put("name", a.name.trim())
                    put("price", a.price.coerceAtLeast(0.0))
                    put("cogs", a.cogs.coerceAtLeast(0.0))
                })
            }
            return arr.toString()
        }
    }
}

data class AppSettings(
    val appsScriptUrl: String = AppConfig.HARDCODED_APPS_SCRIPT_URL,
    val gstInclusive: Boolean = true,
    val gstRatePercent: Double = 5.0,
    val monthlyLabourBudget: Double = 40000.0,
    val defaultPaidBy: String = "Aakash",
    val lastSyncEpochMs: Long = 0L,
    val lastSyncStatus: String = "Not connected yet",
    val githubRepo: String = AppConfig.HARDCODED_GITHUB_REPO,
    val githubToken: String = AppConfig.HARDCODED_GITHUB_TOKEN,
    val updateChannel: UpdateChannel = UpdateChannel.LIVE,
    val installedLiveTag: String = ReleaseVersionHelper.normalizeLiveTag(BuildConfig.VERSION_NAME),
    val installedTestingTag: String = "",
    val lastUpdateCheckMs: Long = 0L,
    val selectedIconId: String = "classic",
    val printerName: String = "",
    val printerMac: String = "",
    val paperWidthChars: Int = 48,
    val autoCutEnabled: Boolean = true,
    val printBillOnSubmit: Boolean = false,
    val printKotOnSubmit: Boolean = false,
    val printerEnabled: Boolean = true,
    val showPaymentOptions: Boolean = true,
    val showMarkServedStep: Boolean = true,
    val serverClockOffsetMs: Long = 0L,
    val addons: List<AddonOption> = AddonOption.DEFAULTS,
    val hasSeededMenuOnce: Boolean = false
) {
    val hasPrinter: Boolean get() = printerMac.isNotBlank()
    val isPrinterActive: Boolean get() = hasPrinter && printerEnabled
}

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val APPS_SCRIPT_URL = stringPreferencesKey("apps_script_url")
        val GST_INCLUSIVE = booleanPreferencesKey("gst_inclusive")
        val GST_RATE = doublePreferencesKey("gst_rate")
        val LABOUR_BUDGET = doublePreferencesKey("labour_budget")
        val DEFAULT_PAID_BY = stringPreferencesKey("default_paid_by")
        val LAST_SYNC_MS = longPreferencesKey("last_sync_ms")
        val LAST_SYNC_STATUS = stringPreferencesKey("last_sync_status")
        val GITHUB_REPO = stringPreferencesKey("github_repo")
        val GITHUB_TOKEN = stringPreferencesKey("github_token")
        val UPDATE_CHANNEL = stringPreferencesKey("update_channel")
        val INSTALLED_RELEASE_TAG = stringPreferencesKey("installed_release_tag")
        val INSTALLED_LIVE_TAG = stringPreferencesKey("installed_live_tag")
        val INSTALLED_TESTING_TAG = stringPreferencesKey("installed_testing_tag")
        val LAST_UPDATE_CHECK_MS = longPreferencesKey("last_update_check_ms")
        val SELECTED_ICON_ID = stringPreferencesKey("selected_icon_id")
        val PRINTER_NAME = stringPreferencesKey("printer_name")
        val PRINTER_MAC = stringPreferencesKey("printer_mac")
        val PAPER_WIDTH_CHARS = stringPreferencesKey("paper_width_chars")
        val AUTO_CUT_ENABLED = booleanPreferencesKey("auto_cut_enabled")
        val PRINT_BILL_ON_SUBMIT = booleanPreferencesKey("print_bill_on_submit")
        val PRINT_KOT_ON_SUBMIT = booleanPreferencesKey("print_kot_on_submit")
        val PRINTER_ENABLED = booleanPreferencesKey("printer_enabled")
        val SHOW_PAYMENT_OPTIONS = booleanPreferencesKey("show_payment_options")
        val SHOW_MARK_SERVED_STEP = booleanPreferencesKey("show_mark_served_step")
        val SERVER_CLOCK_OFFSET_MS = longPreferencesKey("server_clock_offset_ms")
        val CUSTOM_ADDONS_JSON = stringPreferencesKey("custom_addons_json")
        val MENU_SEEDED_ONCE = booleanPreferencesKey("menu_seeded_once")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val rawChannel = prefs[Keys.UPDATE_CHANNEL] ?: UpdateChannel.LIVE.id
        val channel = if (rawChannel == UpdateChannel.TESTING.id) UpdateChannel.TESTING else UpdateChannel.LIVE

        // Hardcoded AppConfig values always win so connections stay locked in production
        val effectiveUrl = AppConfig.HARDCODED_APPS_SCRIPT_URL.ifBlank { prefs[Keys.APPS_SCRIPT_URL] ?: "" }
        val effectiveRepo = AppConfig.HARDCODED_GITHUB_REPO.ifBlank { prefs[Keys.GITHUB_REPO] ?: "" }
        val effectiveToken = AppConfig.HARDCODED_GITHUB_TOKEN.ifBlank { prefs[Keys.GITHUB_TOKEN] ?: "" }

        val legacyTag = prefs[Keys.INSTALLED_RELEASE_TAG].orEmpty()
        val storedLiveTag = prefs[Keys.INSTALLED_LIVE_TAG]
            ?.takeIf { it.isNotBlank() && !ReleaseVersionHelper.isTestingTag(it) }
            ?: legacyTag.takeIf { it.isNotBlank() && !ReleaseVersionHelper.isTestingTag(it) }
            ?: ""
        val builtVersionTag = ReleaseVersionHelper.normalizeLiveTag(BuildConfig.VERSION_NAME)
        val effectiveLiveTag = ReleaseVersionHelper.pickHigherLiveTag(storedLiveTag, builtVersionTag)
        val effectiveTestingTag = prefs[Keys.INSTALLED_TESTING_TAG].orEmpty()
            .ifBlank { legacyTag.takeIf { ReleaseVersionHelper.isTestingTag(it) }.orEmpty() }

        AppSettings(
            appsScriptUrl = effectiveUrl,
            gstInclusive = prefs[Keys.GST_INCLUSIVE] ?: true,
            gstRatePercent = prefs[Keys.GST_RATE] ?: 5.0,
            monthlyLabourBudget = prefs[Keys.LABOUR_BUDGET] ?: 40000.0,
            defaultPaidBy = prefs[Keys.DEFAULT_PAID_BY] ?: "Aakash",
            lastSyncEpochMs = prefs[Keys.LAST_SYNC_MS] ?: 0L,
            lastSyncStatus = prefs[Keys.LAST_SYNC_STATUS] ?: if (effectiveUrl.isBlank()) "Pending database setup" else "Ready to sync",
            githubRepo = effectiveRepo,
            githubToken = effectiveToken,
            updateChannel = channel,
            installedLiveTag = effectiveLiveTag,
            installedTestingTag = effectiveTestingTag,
            lastUpdateCheckMs = prefs[Keys.LAST_UPDATE_CHECK_MS] ?: 0L,
            selectedIconId = prefs[Keys.SELECTED_ICON_ID] ?: "classic",
            printerName = prefs[Keys.PRINTER_NAME] ?: "",
            printerMac = prefs[Keys.PRINTER_MAC] ?: "",
            paperWidthChars = prefs[Keys.PAPER_WIDTH_CHARS]?.toIntOrNull()?.takeIf { it == 32 || it == 48 } ?: 48,
            autoCutEnabled = prefs[Keys.AUTO_CUT_ENABLED] ?: true,
            printBillOnSubmit = prefs[Keys.PRINT_BILL_ON_SUBMIT] ?: false,
            printKotOnSubmit = prefs[Keys.PRINT_KOT_ON_SUBMIT] ?: false,
            printerEnabled = prefs[Keys.PRINTER_ENABLED] ?: true,
            showPaymentOptions = prefs[Keys.SHOW_PAYMENT_OPTIONS] ?: true,
            showMarkServedStep = prefs[Keys.SHOW_MARK_SERVED_STEP] ?: true,
            serverClockOffsetMs = prefs[Keys.SERVER_CLOCK_OFFSET_MS] ?: 0L,
            addons = AddonOption.decodeList(prefs[Keys.CUSTOM_ADDONS_JSON]),
            hasSeededMenuOnce = prefs[Keys.MENU_SEEDED_ONCE] ?: false
        )
    }

    suspend fun saveGstSettings(inclusive: Boolean, ratePercent: Double) {
        context.dataStore.edit {
            it[Keys.GST_INCLUSIVE] = inclusive
            it[Keys.GST_RATE] = ratePercent.coerceIn(0.0, 28.0)
        }
    }

    suspend fun saveGstInclusive(inclusive: Boolean) {
        context.dataStore.edit { it[Keys.GST_INCLUSIVE] = inclusive }
    }

    suspend fun saveShowPaymentOptions(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_PAYMENT_OPTIONS] = enabled }
    }

    suspend fun saveShowMarkServedStep(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_MARK_SERVED_STEP] = enabled }
    }

    suspend fun saveAutoCutEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_CUT_ENABLED] = enabled }
    }

    suspend fun savePrintBillOnSubmit(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PRINT_BILL_ON_SUBMIT] = enabled }
    }

    suspend fun savePrintKotOnSubmit(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PRINT_KOT_ON_SUBMIT] = enabled }
    }

    suspend fun savePrinterEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PRINTER_ENABLED] = enabled }
    }

    suspend fun saveLabourBudget(amount: Double) {
        context.dataStore.edit { it[Keys.LABOUR_BUDGET] = amount.coerceAtLeast(0.0) }
    }

    suspend fun savePrinterSettings(
        name: String,
        mac: String,
        paperWidthChars: Int,
        autoCut: Boolean,
        autoPrintBill: Boolean,
        autoPrintKot: Boolean
    ) {
        context.dataStore.edit {
            it[Keys.PRINTER_NAME] = name.trim()
            it[Keys.PRINTER_MAC] = mac.trim()
            it[Keys.PAPER_WIDTH_CHARS] = (if (paperWidthChars == 32) 32 else 48).toString()
            it[Keys.AUTO_CUT_ENABLED] = autoCut
            it[Keys.PRINT_BILL_ON_SUBMIT] = autoPrintBill
            it[Keys.PRINT_KOT_ON_SUBMIT] = autoPrintKot
        }
    }

    suspend fun saveSyncResult(epochMs: Long, status: String) {
        context.dataStore.edit {
            it[Keys.LAST_SYNC_MS] = epochMs
            it[Keys.LAST_SYNC_STATUS] = status
        }
    }

    suspend fun saveGitHubConfig(repo: String, token: String, channel: UpdateChannel) {
        context.dataStore.edit {
            it[Keys.GITHUB_REPO] = repo.trim()
            it[Keys.GITHUB_TOKEN] = token.trim()
            it[Keys.UPDATE_CHANNEL] = channel.id
        }
    }

    suspend fun saveUpdateChannel(channel: UpdateChannel) {
        context.dataStore.edit { it[Keys.UPDATE_CHANNEL] = channel.id }
    }

    suspend fun saveLastUpdateCheck(epochMs: Long) {
        context.dataStore.edit { it[Keys.LAST_UPDATE_CHECK_MS] = epochMs }
    }

    suspend fun saveInstalledLiveTag(tag: String) {
        val normalized = ReleaseVersionHelper.normalizeLiveTag(tag)
        if (normalized.isNotBlank() && !ReleaseVersionHelper.isTestingTag(normalized)) {
            context.dataStore.edit {
                it[Keys.INSTALLED_LIVE_TAG] = normalized
                it.remove(Keys.INSTALLED_TESTING_TAG)
            }
        }
    }

    suspend fun saveInstalledTestingTag(tag: String) {
        val trimmed = tag.trim()
        if (trimmed.isNotBlank()) {
            context.dataStore.edit { it[Keys.INSTALLED_TESTING_TAG] = trimmed }
        }
    }

    suspend fun saveSelectedIconId(iconId: String) {
        context.dataStore.edit { it[Keys.SELECTED_ICON_ID] = iconId }
    }

    suspend fun saveServerClockOffset(offsetMs: Long) {
        context.dataStore.edit { it[Keys.SERVER_CLOCK_OFFSET_MS] = offsetMs }
    }

    suspend fun saveAddons(addons: List<AddonOption>) {
        context.dataStore.edit { it[Keys.CUSTOM_ADDONS_JSON] = AddonOption.encodeList(addons) }
    }

    suspend fun markMenuSeeded() {
        context.dataStore.edit { it[Keys.MENU_SEEDED_ONCE] = true }
    }
}
