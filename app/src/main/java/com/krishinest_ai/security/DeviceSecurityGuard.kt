package com.krishinest_ai.security

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.os.PersistableBundle
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import java.io.File

/**
 * Screen safety, sensitive clipboard hygiene, and non-blocking root/tamper signals (Sections 7.6 & 7.7).
 */
object DeviceSecurityGuard {

    /**
     * Soft tamper/root check — warns the user so sensitive tokens are handled carefully without
     * hard-blocking legitimate custom-ROM farmers; server RBAC + Firebase Auth remain authoritative.
     */
    fun detectRootOrTamperSignal(): String? {
        val tags = Build.TAGS.orEmpty()
        if (tags.contains("test-keys", ignoreCase = true) && !isEmulator()) {
            return "Custom/test-keys OS build detected. Keep App Lock enabled for extra protection."
        }
        val paths = listOf(
            "/system/app/Superuser.apk",
            "/sbin/su",
            "/system/bin/su",
            "/system/xbin/su",
            "/data/local/xbin/su",
            "/data/local/bin/su",
            "/su/bin/su",
        )
        if (paths.any { runCatching { File(it).exists() }.getOrDefault(false) }) {
            return "Rooted device signal detected. Sensitive screens enable hardware capture protection."
        }
        return null
    }

    private fun isEmulator(): Boolean {
        val fp = Build.FINGERPRINT.lowercase()
        val model = Build.MODEL.lowercase()
        return fp.startsWith("generic") || fp.contains("emulator") || model.contains("sdk_gphone")
    }

    /** Copies short-lived codes/links with Android 13+ sensitive flag and clears token-like strings safely. */
    fun copySensitiveToClipboard(context: Context, label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val clip = ClipData.newPlainText(label, text)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clip.description.extras = PersistableBundle().apply {
                putBoolean("android.content.extra.IS_SENSITIVE", true)
            }
        }
        cm.setPrimaryClip(clip)
    }

    fun clearClipboardIfTokenPresent(context: Context) {
        runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val sample = cm.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                if (sample.startsWith("eyJ") && sample.count { it == '.' } == 2) {
                    cm.clearPrimaryClip()
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Applies WindowManager.LayoutParams.FLAG_SECURE while a payment or biometric lock screen is active,
 * preventing screenshots, screen recording, and Recent-Apps thumbnails (Section 7.6).
 */
@Composable
fun SecureScreenEffect(enabled: Boolean = true) {
    val context = LocalContext.current
    DisposableEffect(context, enabled) {
        val window = context.findActivity()?.window
        val hadSecure = window?.attributes?.flags?.and(WindowManager.LayoutParams.FLAG_SECURE) != 0
        if (enabled && window != null && !hadSecure) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {
            if (enabled && window != null && !hadSecure) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }
}
