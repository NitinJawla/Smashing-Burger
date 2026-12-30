package com.example.data

/**
 * Central locked configuration for Smashing Burger.
 * Database URL and GitHub repo are locked here so staff cannot change them in-app.
 */
object AppConfig {
    // Locked Google Apps Script Web App URL (Production / Live Mode only — Testing Mode never calls this)
    const val HARDCODED_APPS_SCRIPT_URL: String = "https://script.google.com/macros/s/AKfycbxuqSxqP4aoNIQ5AtKJ4N2tRlkby7CWPzyTP4UknluBpvbB-lJOJBgVYJJhwb40caXXpw/exec"

    // Locked public GitHub repository ("owner/repo") for in-app Live & Testing APK updates
    const val HARDCODED_GITHUB_REPO: String = "NitinJawla/Smashing-Burger"

    // Public repository — no GitHub token required
    const val HARDCODED_GITHUB_TOKEN: String = ""

    // Feature flag: keep false so staff cannot view/change Apps Script URL, GitHub repo, or Code.gs in-app
    const val ALLOW_IN_APP_ADMIN_CONFIG: Boolean = false
}
