package com.example.data.remote

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

enum class UpdateChannel(val id: String, val label: String, val branchHint: String) {
    LIVE("LIVE", "Live (Production)", "promoted from Testing"),
    TESTING("TESTING", "Testing (Staging)", "main / staging")
}

data class GitHubReleaseInfo(
    val tagName: String,
    val name: String,
    val body: String,
    val publishedAt: String,
    val isPrerelease: Boolean,
    val apkAssetName: String,
    val apkDownloadUrl: String,
    val apkApiAssetUrl: String,
    val apkSizeBytes: Long,
    val htmlUrl: String
)

sealed class UpdateCheckState {
    data object Idle : UpdateCheckState()
    data object Checking : UpdateCheckState()
    data class UpdateAvailable(val release: GitHubReleaseInfo, val isNewerThanCurrent: Boolean) : UpdateCheckState()
    data class UpToDate(val currentTag: String, val channel: UpdateChannel) : UpdateCheckState()
    data class Error(val message: String) : UpdateCheckState()
}

sealed class DownloadProgressState {
    data object Idle : DownloadProgressState()
    data class Downloading(val progress: Float, val downloadedMb: Float, val totalMb: Float) : DownloadProgressState()
    data class ReadyToInstall(
        val apkFile: File,
        val tagName: String,
        val isPrerelease: Boolean = false
    ) : DownloadProgressState()
    data class Error(val message: String) : DownloadProgressState()
}

object ReleaseVersionHelper {
    fun isTestingTag(tag: String): Boolean {
        val lower = tag.trim().lowercase()
        return lower.contains("testing") ||
            lower.contains("-test") ||
            lower.contains("beta") ||
            lower.contains("alpha") ||
            lower.contains("pre") ||
            lower.contains("staging")
    }

    fun matchesChannel(isPrerelease: Boolean, tagName: String, channel: UpdateChannel): Boolean {
        val testing = isPrerelease || isTestingTag(tagName)
        return when (channel) {
            UpdateChannel.TESTING -> testing
            UpdateChannel.LIVE -> !testing
        }
    }

    fun normalizeLiveTag(tag: String): String {
        val trimmed = tag.trim()
        if (trimmed.isBlank()) return ""
        return if (trimmed.startsWith("v", ignoreCase = true)) {
            "v${trimmed.substring(1)}"
        } else {
            "v$trimmed"
        }
    }

    private fun parseSegments(tag: String): List<Int>? {
        val clean = tag.trim().removePrefix("v").removePrefix("V").substringBefore("-").substringBefore("+")
        if (clean.isBlank()) return null
        val parts = clean.split(".")
        if (parts.isEmpty()) return null
        val nums = parts.map { it.toIntOrNull() ?: return null }
        return nums
    }

    /**
     * Compares two semantic version tags (e.g. "v1.0.2" vs "1.0.1").
     * Returns > 0 if [a] > [b], < 0 if [a] < [b], 0 if equal, or null if non-numeric.
     */
    fun compareSemver(a: String, b: String): Int? {
        val segA = parseSegments(a) ?: return null
        val segB = parseSegments(b) ?: return null
        val maxLen = maxOf(segA.size, segB.size)
        for (i in 0 until maxLen) {
            val va = segA.getOrElse(i) { 0 }
            val vb = segB.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }

    fun isRemoteLiveNewer(remoteTag: String, currentLiveTag: String): Boolean {
        val cmp = compareSemver(remoteTag, currentLiveTag)
        return if (cmp != null) cmp > 0 else normalizeLiveTag(remoteTag) != normalizeLiveTag(currentLiveTag)
    }

    fun pickHigherLiveTag(tagA: String, tagB: String): String {
        val a = normalizeLiveTag(tagA)
        val b = normalizeLiveTag(tagB)
        if (a.isBlank()) return b
        if (b.isBlank()) return a
        val cmp = compareSemver(a, b) ?: return a
        return if (cmp >= 0) a else b
    }
}

class GitHubUpdateManager {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private fun normalizeRepo(input: String): String {
        return input.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removeSuffix(".git")
            .trim('/')
    }

    suspend fun checkLatestRelease(
        repoInput: String,
        channel: UpdateChannel,
        githubToken: String
    ): Result<GitHubReleaseInfo?> = withContext(Dispatchers.IO) {
        val repo = normalizeRepo(repoInput)
        if (!repo.matches(Regex("^[A-Za-z0-9._-]+/[A-Za-z0-9._-]+$"))) {
            return@withContext Result.failure(
                IllegalArgumentException("Enter repo as owner/repository (e.g., nitinjawla/smashing-ops)")
            )
        }
        runCatching {
            val reqBuilder = Request.Builder()
                .url("https://api.github.com/repos/$repo/releases?per_page=20")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "SmashingBurger-Android-Updater")
            if (githubToken.isNotBlank()) {
                reqBuilder.header("Authorization", "Bearer ${githubToken.trim()}")
            }
            client.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val hint = when (resp.code) {
                        404 -> "Repo not found or private (add a GitHub token if private)."
                        401, 403 -> "GitHub auth failed or rate-limited. Check your token."
                        else -> "GitHub API HTTP ${resp.code}"
                    }
                    error(hint)
                }
                val jsonArray = JSONArray(resp.body?.string().orEmpty())
                val matches = mutableListOf<GitHubReleaseInfo>()

                for (i in 0 until jsonArray.length()) {
                    val rel = jsonArray.getJSONObject(i)
                    if (rel.optBoolean("draft", false)) continue
                    val isPre = rel.optBoolean("prerelease", false)
                    val tag = rel.optString("tag_name", "")
                    if (!ReleaseVersionHelper.matchesChannel(isPre, tag, channel)) continue

                    val assets = rel.optJSONArray("assets") ?: continue
                    var apkName = ""
                    var apkBrowserUrl = ""
                    var apkApiUrl = ""
                    var apkSize = 0L
                    for (j in 0 until assets.length()) {
                        val a = assets.getJSONObject(j)
                        val name = a.optString("name", "")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkName = name
                            apkBrowserUrl = a.optString("browser_download_url", "")
                            apkApiUrl = a.optString("url", "")
                            apkSize = a.optLong("size", 0L)
                            break
                        }
                    }
                    if (apkBrowserUrl.isBlank()) continue

                    matches.add(
                        GitHubReleaseInfo(
                            tagName = tag,
                            name = rel.optString("name", tag).ifBlank { tag },
                            body = rel.optString("body", "No release notes provided."),
                            publishedAt = rel.optString("published_at", "").take(10),
                            isPrerelease = isPre,
                            apkAssetName = apkName,
                            apkDownloadUrl = apkBrowserUrl,
                            apkApiAssetUrl = apkApiUrl,
                            apkSizeBytes = apkSize,
                            htmlUrl = rel.optString("html_url", "")
                        )
                    )
                }
                matches.firstOrNull()
            }
        }
    }

    suspend fun downloadApk(
        context: Context,
        release: GitHubReleaseInfo,
        githubToken: String,
        onProgress: (Float, Float, Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val useApiUrl = githubToken.isNotBlank() && release.apkApiAssetUrl.isNotBlank()
            val targetUrl = if (useApiUrl) release.apkApiAssetUrl else release.apkDownloadUrl

            val reqBuilder = Request.Builder()
                .url(targetUrl)
                .header("User-Agent", "SmashingBurger-Android-Updater")
            if (useApiUrl) {
                reqBuilder.header("Authorization", "Bearer ${githubToken.trim()}")
                reqBuilder.header("Accept", "application/octet-stream")
            }

            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?: File(context.cacheDir, "updates").apply { mkdirs() }
            val safeName = release.apkAssetName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val tempFile = File(dir, "$safeName.part")
            val destFile = File(dir, safeName)

            client.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) error("Download failed (HTTP ${resp.code})")
                val body = resp.body ?: error("Empty APK response")
                val totalBytes = body.contentLength().takeIf { it > 0 } ?: release.apkSizeBytes
                var downloaded = 0L

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var read: Int
                        var lastReport = 0L
                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastReport > 120L || downloaded == totalBytes) {
                                lastReport = now
                                val frac = if (totalBytes > 0) (downloaded.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
                                onProgress(frac, downloaded / 1_048_576f, totalBytes / 1_048_576f)
                            }
                        }
                    }
                }
                if (totalBytes > 0 && downloaded < totalBytes) {
                    tempFile.delete()
                    error("Download incomplete ($downloaded of $totalBytes bytes). Please retry.")
                }
            }

            if (!isValidApkHeader(tempFile)) {
                tempFile.delete()
                error("Downloaded file is not a valid APK. Please check connection and retry.")
            }

            if (destFile.exists()) destFile.delete()
            if (!tempFile.renameTo(destFile)) {
                tempFile.copyTo(destFile, overwrite = true)
                tempFile.delete()
            }

            validateApkCompatibility(context, destFile)?.let { reason ->
                error(reason)
            }

            destFile
        }
    }

    private fun isValidApkHeader(file: File): Boolean {
        if (!file.exists() || file.length() < 100_000L) return false
        return runCatching {
            file.inputStream().use { ins ->
                val sig = ByteArray(2)
                ins.read(sig) == 2 && sig[0] == 'P'.code.toByte() && sig[1] == 'K'.code.toByte()
            }
        }.getOrDefault(false)
    }

    /**
     * Checks package name, version, and signing certificate against the installed app
     * so users get a clear reason instead of Android's generic "App not installed".
     */
    @Suppress("DEPRECATION")
    private fun validateApkCompatibility(context: Context, apkFile: File): String? {
        return runCatching {
            val pm = context.packageManager
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                android.content.pm.PackageManager.GET_SIGNATURES
            }
            val archiveInfo = pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
                ?: return "Downloaded APK is corrupted or incomplete. Please tap Download again."

            if (archiveInfo.packageName != context.packageName) {
                return "APK package mismatch (${archiveInfo.packageName})."
            }

            val installedInfo = pm.getPackageInfo(context.packageName, flags)
            val installedSigs = extractCertHashes(installedInfo)
            val archiveSigs = extractCertHashes(archiveInfo)
            if (installedSigs.isNotEmpty() && archiveSigs.isNotEmpty() && installedSigs.intersect(archiveSigs).isEmpty()) {
                return "Signing key mismatch: this APK was signed with a different key than the installed app. Uninstall the app once and install this APK from Releases/Downloads — future updates will install smoothly."
            }
            null
        }.getOrNull()
    }

    @Suppress("DEPRECATION")
    private fun extractCertHashes(info: android.content.pm.PackageInfo): Set<String> {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        val sigs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.let { si ->
                if (si.hasMultipleSigners()) si.apkContentsSigners else si.signingCertificateHistory
            }
        } else {
            info.signatures
        } ?: return emptySet()

        return sigs.map { sig ->
            digest.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
        }.toSet()
    }

    /**
     * Launches Android Package Installer for the downloaded APK, or prompts user
     * to grant "Install unknown apps" permission first on Android 8+.
     */
    fun launchApkInstaller(context: Context, apkFile: File): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(permIntent)
            return false
        }

        val apkUri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        context.startActivity(installIntent)
        return true
    }
}
