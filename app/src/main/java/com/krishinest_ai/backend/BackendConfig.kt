package com.krishinest_ai.backend

import android.os.Build
import com.krishinest_ai.BuildConfig

/**
 * Mirrors Backend/app/core/config.py (client-safe fields only; zero server secrets).
 * Supports custom user-entered Wi-Fi URL (no USB cable needed), USB adb reverse loopback,
 * PC LAN IP, and Android Emulator routing.
 */
object BackendConfig {
    const val API_PREFIX = "/api/v1"
    const val PRODUCTION_BASE_URL = "https://krishinest-ai-api.onrender.com"

    val primaryBaseUrl: String
        get() = BuildConfig.API_BASE_URL.trimEnd('/').ifBlank { PRODUCTION_BASE_URL }

    val deviceFallbackUrl: String
        get() = BuildConfig.API_BASE_URL_DEVICE.trimEnd('/').ifBlank { PRODUCTION_BASE_URL }

    val firebaseProjectId: String
        get() = BuildConfig.FIREBASE_PROJECT_ID

    @Volatile
    var customBaseUrl: String = ""
        private set

    @Volatile
    private var lastWorkingBaseUrl: String? = null

    fun setCustomUrl(url: String) {
        if (!BuildConfig.DEBUG) return
        customBaseUrl = url.trim().trimEnd('/')
        lastWorkingBaseUrl = null
    }

    private fun isEmulator(): Boolean {
        val fp = Build.FINGERPRINT.lowercase()
        val model = Build.MODEL.lowercase()
        val hw = Build.HARDWARE.lowercase()
        return fp.startsWith("generic") ||
            fp.contains("emulator") ||
            model.contains("sdk_gphone") ||
            model.contains("emulator") ||
            hw.contains("goldfish") ||
            hw.contains("ranchu")
    }

    fun candidateBaseUrls(): List<String> {
        if (!BuildConfig.DEBUG) {
            // Release builds strictly communicate over the fixed HTTPS endpoint and reject plain HTTP (Section 1.2)
            val prod = primaryBaseUrl.takeIf { it.startsWith("https://", ignoreCase = true) } ?: PRODUCTION_BASE_URL
            return listOf(prod)
        }
        val list = mutableListOf<String>()
        if (customBaseUrl.isNotBlank()) list.add(customBaseUrl)
        lastWorkingBaseUrl?.let { list.add(it) }

        // Default to deployed Render HTTPS backend first so phones work anywhere with PC off
        list.add(primaryBaseUrl)
        list.add(deviceFallbackUrl)
        list.add(PRODUCTION_BASE_URL)

        // Debug-only local fallbacks only when explicitly targeting a local http:// server
        val wantsLocal = primaryBaseUrl.startsWith("http://", ignoreCase = true) ||
            customBaseUrl.startsWith("http://", ignoreCase = true)
        if (wantsLocal) {
            if (isEmulator()) {
                list.add("http://10.0.2.2:8001")
                list.add("http://127.0.0.1:8001")
            } else {
                list.add("http://127.0.0.1:8001")
            }
        }
        return list.filter { it.isNotBlank() }.distinct()
    }

    fun markWorking(baseUrl: String) {
        lastWorkingBaseUrl = baseUrl.trimEnd('/')
    }
}
