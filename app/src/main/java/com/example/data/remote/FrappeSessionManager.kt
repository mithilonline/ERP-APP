package com.example.data.remote

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Authenticated Frappe ERPNext user session backed by a server-issued `sid` session cookie.
 * Raw passwords are never stored.
 */
data class FrappeUserSession(
    val siteUrl: String,
    val userId: String,
    val fullName: String,
    val sessionId: String,
    val loggedInAt: Long,
    val defaultCompany: String? = null
) {
    val displayName: String
        get() = fullName.trim().ifBlank { userId }
}

/**
 * Persists the active Frappe user session (`sid` cookie) encrypted at rest with an
 * Android Keystore AES-256-GCM key and keeps an in-memory snapshot synchronized for
 * OkHttp's request interceptor.
 */
class FrappeSessionManager(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val _session = MutableStateFlow<FrappeUserSession?>(null)
    val session: StateFlow<FrappeUserSession?> = _session.asStateFlow()

    init {
        val restored = loadPersistedSession()
        _session.value = restored
        ErpNextConfig.updateActiveSession(restored)
    }

    fun getLastSiteUrl(): String {
        val saved = prefs.getString(KEY_LAST_SITE_URL, null)?.trim()?.trimEnd('/')
        if (!saved.isNullOrBlank() && ErpNextConfig.isValidHttpsUrl(saved)) {
            return saved
        }
        return ErpNextConfig.defaultSiteUrl
    }

    fun saveLastSiteUrl(siteUrl: String) {
        val clean = siteUrl.trim().trimEnd('/')
        if (ErpNextConfig.isValidHttpsUrl(clean)) {
            prefs.edit().putString(KEY_LAST_SITE_URL, clean).apply()
        }
    }

    fun saveSession(userSession: FrappeUserSession) {
        val encryptedSid = encryptSecret(userSession.sessionId)
        val cleanCompany = userSession.defaultCompany?.trim()?.takeIf { !ErpNextConfig.isPlaceholderCompany(it) }
        val normalizedSession = userSession.copy(defaultCompany = cleanCompany)
        val editor = prefs.edit()
            .putString(KEY_LAST_SITE_URL, normalizedSession.siteUrl.trim().trimEnd('/'))
        if (encryptedSid != null) {
            editor
                .putString(KEY_SITE_URL, normalizedSession.siteUrl.trim().trimEnd('/'))
                .putString(KEY_USER_ID, normalizedSession.userId.trim())
                .putString(KEY_FULL_NAME, normalizedSession.fullName.trim())
                .putString(KEY_SID_CIPHER, encryptedSid)
                .putLong(KEY_LOGGED_IN_AT, normalizedSession.loggedInAt)
            if (cleanCompany != null) {
                editor.putString(KEY_COMPANY, cleanCompany)
            } else {
                editor.remove(KEY_COMPANY)
            }
        }
        editor.apply()
        _session.value = normalizedSession
        ErpNextConfig.updateActiveSession(normalizedSession)
    }

    fun updateDefaultCompany(company: String?) {
        val cleanCompany = company?.trim()?.takeIf { !ErpNextConfig.isPlaceholderCompany(it) }
        if (cleanCompany != null) {
            prefs.edit().putString(KEY_COMPANY, cleanCompany).apply()
        } else {
            prefs.edit().remove(KEY_COMPANY).apply()
        }
        val current = _session.value
        if (current != null) {
            val updated = current.copy(defaultCompany = cleanCompany)
            _session.value = updated
            ErpNextConfig.updateActiveSession(updated)
        } else {
            ErpNextConfig.updateResolvedCompany(cleanCompany)
        }
    }

    fun clearSession() {
        prefs.edit()
            .remove(KEY_SITE_URL)
            .remove(KEY_USER_ID)
            .remove(KEY_FULL_NAME)
            .remove(KEY_SID_CIPHER)
            .remove(KEY_LOGGED_IN_AT)
            .remove(KEY_COMPANY)
            .apply()
        _session.value = null
        ErpNextConfig.updateActiveSession(null)
    }

    private fun loadPersistedSession(): FrappeUserSession? {
        val siteUrl = prefs.getString(KEY_SITE_URL, null)?.trim()?.trimEnd('/').orEmpty()
        val userId = prefs.getString(KEY_USER_ID, null)?.trim().orEmpty()
        val fullName = prefs.getString(KEY_FULL_NAME, null)?.trim().orEmpty()
        val cipherBlob = prefs.getString(KEY_SID_CIPHER, null)?.trim().orEmpty()
        val loggedInAt = prefs.getLong(KEY_LOGGED_IN_AT, 0L)

        if (siteUrl.isBlank() || userId.isBlank() || cipherBlob.isBlank()) {
            return null
        }
        if (!ErpNextConfig.isValidHttpsUrl(siteUrl)) {
            return null
        }
        val sid = decryptSecret(cipherBlob)?.trim().orEmpty()
        if (sid.isBlank() || sid.equals("Guest", ignoreCase = true)) {
            return null
        }
        val savedCompany = prefs.getString(KEY_COMPANY, null)?.trim()
            ?.takeIf { !ErpNextConfig.isPlaceholderCompany(it) }
        return FrappeUserSession(
            siteUrl = siteUrl,
            userId = userId,
            fullName = fullName.ifBlank { userId },
            sessionId = sid,
            loggedInAt = loggedInAt,
            defaultCompany = savedCompany
        )
    }

    private fun getOrCreateAesKey(): SecretKey? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return null
        return runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return@runCatching existing

            val keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                ANDROID_KEYSTORE
            )
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGenerator.init(spec)
            keyGenerator.generateKey()
        }.getOrNull()
    }

    private fun encryptSecret(plaintext: String): String? {
        val key = getOrCreateAesKey() ?: return null
        return runCatching {
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val ctB64 = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
            "$PREFIX_GCM:$ivB64:$ctB64"
        }.getOrNull()
    }

    private fun decryptSecret(stored: String): String? {
        if (!stored.startsWith("$PREFIX_GCM:")) return null
        val parts = stored.split(":")
        if (parts.size != 3) return null
        val key = getOrCreateAesKey() ?: return null
        return runCatching {
            val iv = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipherBytes = Base64.decode(parts[2], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        }.getOrNull()
    }

    companion object {
        private const val PREFS_NAME = "orderpulse_frappe_session"
        private const val KEY_SITE_URL = "session_site_url"
        private const val KEY_LAST_SITE_URL = "last_site_url"
        private const val KEY_USER_ID = "session_user_id"
        private const val KEY_FULL_NAME = "session_full_name"
        private const val KEY_SID_CIPHER = "session_sid_cipher"
        private const val KEY_LOGGED_IN_AT = "session_logged_in_at"
        private const val KEY_COMPANY = "session_default_company"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "orderpulse_frappe_sid_aes_key_v1"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
        private const val PREFIX_GCM = "gcm1"
    }
}
