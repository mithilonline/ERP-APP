package com.example.data.remote

import android.net.Uri
import com.example.BuildConfig

/**
 * Manages Frappe ERPNext connection settings combining the authenticated Frappe user session
 * (multi-user login via `POST /api/method/login`) with build-time defaults from AI Studio Secrets.
 * Validates strict HTTPS transport and blocks plaintext/loopback/private hosts.
 */
object ErpNextConfig {

    private const val PLACEHOLDER_URL = "https://your-site.erpnext.com"
    private const val PLACEHOLDER_KEY = "MY_ERPNEXT_API_KEY"
    private const val PLACEHOLDER_SECRET = "MY_ERPNEXT_API_SECRET"
    private const val PLACEHOLDER_COMPANY = "Your Company"
    private const val FALLBACK_COMPANY_LABEL = "Default Company"

    @Volatile
    private var activeSession: FrappeUserSession? = null

    @Volatile
    private var pendingLoginSiteUrl: String? = null

    @Volatile
    private var resolvedCompany: String? = null

    fun isPlaceholderCompany(value: String?): Boolean {
        val trimmed = value?.trim().orEmpty()
        return trimmed.isBlank() ||
            trimmed.equals(PLACEHOLDER_COMPANY, ignoreCase = true) ||
            trimmed.equals(FALLBACK_COMPANY_LABEL, ignoreCase = true) ||
            trimmed.equals("ERPNext Company", ignoreCase = true)
    }

    fun updateActiveSession(session: FrappeUserSession?) {
        activeSession = session
        resolvedCompany = session?.defaultCompany?.trim()?.takeIf { !isPlaceholderCompany(it) }
        if (session != null) {
            pendingLoginSiteUrl = null
        }
    }

    fun updateResolvedCompany(company: String?) {
        val clean = company?.trim()
        resolvedCompany = clean?.takeIf { !isPlaceholderCompany(it) }
    }

    fun setPendingLoginSiteUrl(siteUrl: String?) {
        val cleaned = siteUrl?.trim()?.trimEnd('/')
        pendingLoginSiteUrl = cleaned?.takeIf { isValidHttpsUrl(it) }
    }

    fun getActiveSession(): FrappeUserSession? = activeSession

    val hasActiveFrappeSession: Boolean
        get() {
            val s = activeSession ?: return false
            return isValidHttpsUrl(s.siteUrl) &&
                s.sessionId.isNotBlank() &&
                !s.sessionId.equals("Guest", ignoreCase = true)
        }

    val defaultSiteUrl: String
        get() {
            val buildUrl = BuildConfig.ERPNEXT_BASE_URL.trim().trimEnd('/')
            return if (isValidHttpsUrl(buildUrl) && buildUrl != PLACEHOLDER_URL) buildUrl else ""
        }

    val rawBaseUrl: String
        get() {
            val loginTarget = pendingLoginSiteUrl
            if (!loginTarget.isNullOrBlank() && isValidHttpsUrl(loginTarget)) {
                return loginTarget
            }
            val sessionUrl = activeSession?.siteUrl?.trim()?.trimEnd('/')
            if (!sessionUrl.isNullOrBlank() && isValidHttpsUrl(sessionUrl)) {
                return sessionUrl
            }
            return BuildConfig.ERPNEXT_BASE_URL.trim().trimEnd('/')
        }

    val apiKey: String
        get() = BuildConfig.ERPNEXT_API_KEY.trim()

    val apiSecret: String
        get() = BuildConfig.ERPNEXT_API_SECRET.trim()

    val hasStaticApiToken: Boolean
        get() = isValidHttpsUrl(BuildConfig.ERPNEXT_BASE_URL.trim().trimEnd('/')) &&
            BuildConfig.ERPNEXT_BASE_URL.trim().trimEnd('/') != PLACEHOLDER_URL &&
            apiKey.isNotBlank() &&
            apiKey != PLACEHOLDER_KEY &&
            apiSecret.isNotBlank() &&
            apiSecret != PLACEHOLDER_SECRET

    /**
     * Exact ERPNext Company name to send in API payloads, or null if not yet discovered
     * (never returns placeholder strings like "Your Company").
     */
    val apiCompany: String?
        get() {
            resolvedCompany?.takeIf { !isPlaceholderCompany(it) }?.let { return it }
            activeSession?.defaultCompany?.trim()?.takeIf { !isPlaceholderCompany(it) }?.let { return it }
            val buildCompany = BuildConfig.ERPNEXT_COMPANY.trim()
            return buildCompany.takeIf { !isPlaceholderCompany(it) }
        }

    val company: String
        get() = apiCompany ?: "Auto-detected from ERPNext"

    val isConfigured: Boolean
        get() = hasActiveFrappeSession || hasStaticApiToken

    val normalizedBaseUrl: String
        get() = if (isValidHttpsUrl(rawBaseUrl)) "$rawBaseUrl/" else "$PLACEHOLDER_URL/"

    val displayHost: String
        get() {
            val host = runCatching { Uri.parse(rawBaseUrl).host }.getOrNull()
            return if (isValidHttpsUrl(rawBaseUrl) && rawBaseUrl != PLACEHOLDER_URL && !host.isNullOrBlank()) {
                host
            } else {
                "Not configured"
            }
        }

    fun normalizeHttpsSiteUrl(input: String): String {
        val trimmed = input.trim().trimEnd('/')
        if (trimmed.isBlank()) return ""
        val withScheme = if (trimmed.startsWith("https://", ignoreCase = true) || trimmed.startsWith("http://", ignoreCase = true)) {
            trimmed
        } else {
            "https://$trimmed"
        }
        val parsed = runCatching { Uri.parse(withScheme) }.getOrNull() ?: return withScheme
        val scheme = parsed.scheme?.lowercase() ?: return withScheme
        val host = parsed.host?.trim()?.lowercase()?.takeIf { it.isNotBlank() } ?: return withScheme
        val portSuffix = if (parsed.port > 0 && !(scheme == "https" && parsed.port == 443) && !(scheme == "http" && parsed.port == 80)) {
            ":${parsed.port}"
        } else {
            ""
        }
        return "$scheme://$host$portSuffix"
    }

    fun isValidHttpsUrl(url: String): Boolean {
        if (url.isBlank()) return false
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase()?.trim() ?: return false
        if (host.isBlank() || !host.contains('.')) return false
        if (host == "localhost" || host == "127.0.0.1" || host == "::1" || host == "0.0.0.0") {
            return false
        }
        if (host.startsWith("10.") || host.startsWith("192.168.") || host.startsWith("169.254.")) {
            return false
        }
        if (host.startsWith("172.")) {
            val secondOctet = host.split('.').getOrNull(1)?.toIntOrNull()
            if (secondOctet != null && secondOctet in 16..31) return false
        }
        return true
    }

    /**
     * Resolves and validates a payment gateway URL returned by Frappe ERPNext.
     * Ensures only HTTPS URLs are opened in the system browser.
     */
    fun resolveSafeCheckoutUrl(rawPaymentUrl: String?): String? {
        if (rawPaymentUrl.isNullOrBlank()) return null
        val trimmed = rawPaymentUrl.trim()
        val candidate = when {
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("/") && isValidHttpsUrl(rawBaseUrl) -> "$rawBaseUrl$trimmed"
            else -> return null
        }
        return if (isValidHttpsUrl(candidate)) candidate else null
    }
}
