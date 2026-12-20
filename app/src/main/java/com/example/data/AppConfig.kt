package com.example.data

/**
 * Central hardcoded configuration for Smashing Burger.
 * Once you deploy your Google Apps Script Web App and set up your GitHub repo,
 * fill these values here so staff cannot edit or break connections in the app.
 */
object AppConfig {
    // Locked Google Apps Script Web App URL (Production / Live Mode only — Testing Mode never calls this)
    const val HARDCODED_APPS_SCRIPT_URL: String = "https://script.google.com/macros/s/AKfycbz_z-gB96LXgPwonG68xg_h-7bwX79nKdyhHJw901dslRF8wzj0YBCM1SAGRwf5ZvZNqw/exec"

    // Paste your GitHub repository as "owner/repo" (e.g., "nitinjawla/smashing-ops")
    const val HARDCODED_GITHUB_REPO: String = ""

    // Keep empty for public repos. For private repos, prefer injecting via BuildConfig / Secrets.
    const val HARDCODED_GITHUB_TOKEN: String = ""

    // Feature flag: keep false so staff cannot view/change Apps Script URL, GitHub repo, or Code.gs in-app
    const val ALLOW_IN_APP_ADMIN_CONFIG: Boolean = false
}
