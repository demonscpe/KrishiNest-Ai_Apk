package com.krishinest_ai.data

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class StoredSession(
    val uid: String,
    val email: String,
    val role: String,
    val idToken: String,
    val refreshToken: String,
    val expiresAtMillis: Long,
    val displayName: String? = null,
) {
    val isExpiredOrNearExpiry: Boolean
        get() = System.currentTimeMillis() + 60_000L >= expiresAtMillis
}

/**
 * Hardware-backed encrypted token store using Android Keystore AES/GCM + SharedPreferences.
 * Avoids the deprecated Jetpack security-crypto wrapper while keeping tokens encrypted at rest.
 */
class SessionStore(context: Context) {
    private val appContext: Context = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveSession(session: StoredSession) {
        val previousUid = prefs.getString(KEY_UID, null)?.let(::decrypt)
        if (!previousUid.isNullOrBlank() && previousUid != session.uid) {
            // Wipe cached data when switching accounts (Section 7.1)
            NurseryCacheStore(appContext).clearAll()
        }
        prefs.edit()
            .putString(KEY_UID, encrypt(session.uid))
            .putString(KEY_EMAIL, encrypt(session.email))
            .putString(KEY_ROLE, encrypt(session.role))
            .putString(KEY_ID_TOKEN, encrypt(session.idToken))
            .putString(KEY_REFRESH_TOKEN, encrypt(session.refreshToken))
            .putLong(KEY_EXPIRES_AT, session.expiresAtMillis)
            .apply {
                if (!session.displayName.isNullOrBlank()) {
                    putString(KEY_DISPLAY_NAME, encrypt(session.displayName))
                } else {
                    remove(KEY_DISPLAY_NAME)
                }
            }
            .apply()
    }

    fun getSession(): StoredSession? {
        val idToken = prefs.getString(KEY_ID_TOKEN, null)?.let(::decrypt) ?: return null
        val refreshToken = prefs.getString(KEY_REFRESH_TOKEN, null)?.let(::decrypt) ?: return null
        val uid = prefs.getString(KEY_UID, null)?.let(::decrypt) ?: return null
        val email = prefs.getString(KEY_EMAIL, null)?.let(::decrypt) ?: ""
        val role = prefs.getString(KEY_ROLE, null)?.let(::decrypt) ?: ""
        val expiresAt = prefs.getLong(KEY_EXPIRES_AT, 0L)
        val displayName = prefs.getString(KEY_DISPLAY_NAME, null)?.let(::decrypt)
        if (idToken.isBlank() || refreshToken.isBlank()) return null
        return StoredSession(uid, email, role, idToken, refreshToken, expiresAt, displayName)
    }

    fun clearSession() {
        prefs.edit()
            .remove(KEY_UID)
            .remove(KEY_EMAIL)
            .remove(KEY_ROLE)
            .remove(KEY_ID_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_EXPIRES_AT)
            .remove(KEY_DISPLAY_NAME)
            .apply()
    }

    var onboardingCompleted: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING_DONE, false)
        set(value) {
            prefs.edit().putBoolean(KEY_ONBOARDING_DONE, value).apply()
        }

    var preferredLanguage: String
        get() = prefs.getString(KEY_LANGUAGE, "en") ?: "en"
        set(value) {
            prefs.edit().putString(KEY_LANGUAGE, value).apply()
        }

    var biometricEnabled: Boolean
        get() = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, value).apply()
        }

    var nurseryPendingReview: Boolean
        get() = prefs.getBoolean(KEY_NURSERY_PENDING_REVIEW, false)
        set(value) {
            prefs.edit().putBoolean(KEY_NURSERY_PENDING_REVIEW, value).apply()
        }

    /** "system", "light", or "dark" */
    var themeMode: String
        get() = prefs.getString(KEY_THEME_MODE, "system") ?: "system"
        set(value) {
            prefs.edit().putString(KEY_THEME_MODE, value).apply()
        }

    var lowDataMode: Boolean
        get() = prefs.getBoolean(KEY_LOW_DATA_MODE, false)
        set(value) {
            prefs.edit().putBoolean(KEY_LOW_DATA_MODE, value).apply()
        }

    var notifMaster: Boolean
        get() = prefs.getBoolean(KEY_NOTIF_MASTER, true)
        set(value) {
            prefs.edit().putBoolean(KEY_NOTIF_MASTER, value).apply()
        }

    var notifOrders: Boolean
        get() = prefs.getBoolean(KEY_NOTIF_ORDERS, true)
        set(value) {
            prefs.edit().putBoolean(KEY_NOTIF_ORDERS, value).apply()
        }

    var notifMessages: Boolean
        get() = prefs.getBoolean(KEY_NOTIF_MESSAGES, true)
        set(value) {
            prefs.edit().putBoolean(KEY_NOTIF_MESSAGES, value).apply()
        }

    var notifLowStock: Boolean
        get() = prefs.getBoolean(KEY_NOTIF_LOW_STOCK, true)
        set(value) {
            prefs.edit().putBoolean(KEY_NOTIF_LOW_STOCK, value).apply()
        }

    var notifAlerts: Boolean
        get() = prefs.getBoolean(KEY_NOTIF_ALERTS, true)
        set(value) {
            prefs.edit().putBoolean(KEY_NOTIF_ALERTS, value).apply()
        }

    var customBackendUrl: String
        get() = prefs.getString(KEY_CUSTOM_BACKEND_URL, "") ?: ""
        set(value) {
            prefs.edit().putString(KEY_CUSTOM_BACKEND_URL, value.trim().trimEnd('/')).apply()
        }

    var fcmDeviceToken: String
        get() = prefs.getString(KEY_FCM_TOKEN, null)?.let(::decrypt) ?: ""
        set(value) {
            if (value.isBlank()) {
                prefs.edit().remove(KEY_FCM_TOKEN).apply()
            } else {
                prefs.edit().putString(KEY_FCM_TOKEN, encrypt(value.trim())).apply()
            }
        }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val dataB64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
        return "$ivB64:$dataB64"
    }

    private fun decrypt(encoded: String): String? = runCatching {
        val parts = encoded.split(":", limit = 2)
        if (parts.size != 2) return null
        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val data = Base64.decode(parts[1], Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        String(cipher.doFinal(data), Charsets.UTF_8)
    }.getOrNull()

    companion object {
        private const val PREFS_NAME = "krishinest_session_prefs"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "krishinest_session_aes_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"

        private const val KEY_UID = "enc_uid"
        private const val KEY_EMAIL = "enc_email"
        private const val KEY_ROLE = "enc_role"
        private const val KEY_ID_TOKEN = "enc_id_token"
        private const val KEY_REFRESH_TOKEN = "enc_refresh_token"
        private const val KEY_EXPIRES_AT = "token_expires_at"
        private const val KEY_DISPLAY_NAME = "enc_display_name"

        private const val KEY_ONBOARDING_DONE = "onboarding_completed"
        private const val KEY_LANGUAGE = "preferred_language"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        private const val KEY_NURSERY_PENDING_REVIEW = "nursery_pending_review"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_LOW_DATA_MODE = "low_data_mode"
        private const val KEY_NOTIF_MASTER = "notif_master"
        private const val KEY_NOTIF_ORDERS = "notif_orders"
        private const val KEY_NOTIF_MESSAGES = "notif_messages"
        private const val KEY_NOTIF_LOW_STOCK = "notif_low_stock"
        private const val KEY_NOTIF_ALERTS = "notif_alerts"
        private const val KEY_CUSTOM_BACKEND_URL = "custom_backend_url"
        private const val KEY_FCM_TOKEN = "enc_fcm_device_token"
    }
}
