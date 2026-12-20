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
import com.example.data.AppConfig
import com.example.data.remote.UpdateChannel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "smashing_settings")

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
    val installedReleaseTag: String = "v1.0.0",
    val lastUpdateCheckMs: Long = 0L,
    val selectedIconId: String = "classic"
)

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
        val LAST_UPDATE_CHECK_MS = longPreferencesKey("last_update_check_ms")
        val SELECTED_ICON_ID = stringPreferencesKey("selected_icon_id")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val rawChannel = prefs[Keys.UPDATE_CHANNEL] ?: UpdateChannel.LIVE.id
        val channel = if (rawChannel == UpdateChannel.TESTING.id) UpdateChannel.TESTING else UpdateChannel.LIVE

        // Hardcoded AppConfig values always win so connections stay locked in production
        val effectiveUrl = AppConfig.HARDCODED_APPS_SCRIPT_URL.ifBlank { prefs[Keys.APPS_SCRIPT_URL] ?: "" }
        val effectiveRepo = AppConfig.HARDCODED_GITHUB_REPO.ifBlank { prefs[Keys.GITHUB_REPO] ?: "" }
        val effectiveToken = AppConfig.HARDCODED_GITHUB_TOKEN.ifBlank { prefs[Keys.GITHUB_TOKEN] ?: "" }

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
            installedReleaseTag = prefs[Keys.INSTALLED_RELEASE_TAG] ?: "v1.0.0",
            lastUpdateCheckMs = prefs[Keys.LAST_UPDATE_CHECK_MS] ?: 0L,
            selectedIconId = prefs[Keys.SELECTED_ICON_ID] ?: "classic"
        )
    }

    suspend fun saveAppsScriptUrl(url: String) {
        context.dataStore.edit { it[Keys.APPS_SCRIPT_URL] = url.trim() }
    }

    suspend fun saveGstSettings(inclusive: Boolean, ratePercent: Double) {
        context.dataStore.edit {
            it[Keys.GST_INCLUSIVE] = inclusive
            it[Keys.GST_RATE] = ratePercent.coerceIn(0.0, 28.0)
        }
    }

    suspend fun saveLabourBudget(amount: Double) {
        context.dataStore.edit { it[Keys.LABOUR_BUDGET] = amount.coerceAtLeast(0.0) }
    }

    suspend fun saveDefaultPaidBy(name: String) {
        context.dataStore.edit { it[Keys.DEFAULT_PAID_BY] = name }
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

    suspend fun saveInstalledReleaseTag(tag: String) {
        context.dataStore.edit { it[Keys.INSTALLED_RELEASE_TAG] = tag }
    }

    suspend fun saveSelectedIconId(iconId: String) {
        context.dataStore.edit { it[Keys.SELECTED_ICON_ID] = iconId }
    }
}
