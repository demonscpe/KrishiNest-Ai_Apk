package com.krishinest_ai.notifications

import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Unified Deep Link, App Link, Push Tap & Launcher Shortcut router (Sections 1.4, 5.1, 5.2).
 *
 * Supported targets:
 * - https://<host>/nurseries/{publicId}   -> PublicNursery
 * - https://<host>/passport/{token}       -> PassportVerify
 * - https://<host>/verify?token={token}   -> PassportVerify
 * - krishinest://order/{orderId}          -> OrderDetail
 * - krishinest://request/{requestId}      -> PlantRequestDetail
 * - krishinest://seeds                    -> SeedsInventory
 * - krishinest://shortcut/scan_qr         -> ShortcutScanQr
 * - krishinest://shortcut/add_batch       -> ShortcutAddBatch
 * - krishinest://shortcut/orders          -> ShortcutOrders
 */
sealed class PendingDeepLink {
    data class OrderDetail(val orderId: String) : PendingDeepLink()
    data class PlantRequestDetail(val requestId: String) : PendingDeepLink()
    data class PublicNursery(val publicId: String) : PendingDeepLink()
    data class PassportVerify(val token: String) : PendingDeepLink()
    data object SeedsInventory : PendingDeepLink()
    data object ShortcutScanQr : PendingDeepLink()
    data object ShortcutAddBatch : PendingDeepLink()
    data object ShortcutOrders : PendingDeepLink()
}

object DeepLinkRouter {
    private val _pending = MutableStateFlow<PendingDeepLink?>(null)
    val pending: StateFlow<PendingDeepLink?> = _pending.asStateFlow()

    fun consume() {
        _pending.value = null
    }

    fun dispatchFromIntent(intent: Intent?) {
        if (intent == null) return
        val parsed = parseUri(intent.data) ?: parsePushExtras(intent)
        if (parsed != null) {
            _pending.value = parsed
        }
    }

    fun parseUri(uri: Uri?): PendingDeepLink? {
        if (uri == null) return null
        val scheme = uri.scheme?.lowercase().orEmpty()
        val host = uri.host?.lowercase().orEmpty()
        val segments = uri.pathSegments.orEmpty()

        if (scheme == "krishinest") {
            return when (host) {
                "order", "orders" -> segments.firstOrNull()?.takeIf { it.isNotBlank() }
                    ?.let { PendingDeepLink.OrderDetail(it) }
                    ?: PendingDeepLink.ShortcutOrders
                "request", "plant-request" -> segments.firstOrNull()?.takeIf { it.isNotBlank() }
                    ?.let { PendingDeepLink.PlantRequestDetail(it) }
                "nurseries", "nursery" -> segments.firstOrNull()?.takeIf { it.isNotBlank() }
                    ?.let { PendingDeepLink.PublicNursery(it) }
                "passport", "verify" -> (segments.firstOrNull() ?: uri.getQueryParameter("token")).orEmpty()
                    .let { PendingDeepLink.PassportVerify(it) }
                "seeds" -> PendingDeepLink.SeedsInventory
                "shortcut" -> when (segments.firstOrNull()) {
                    "scan_qr" -> PendingDeepLink.ShortcutScanQr
                    "add_batch" -> PendingDeepLink.ShortcutAddBatch
                    "orders" -> PendingDeepLink.ShortcutOrders
                    else -> null
                }
                else -> null
            }
        }

        if (scheme == "https" || scheme == "http") {
            val first = segments.firstOrNull()?.lowercase()
            val second = segments.getOrNull(1).orEmpty()
            return when (first) {
                "nurseries" -> second.takeIf { it.isNotBlank() }?.let { PendingDeepLink.PublicNursery(it) }
                "passport" -> PendingDeepLink.PassportVerify(second)
                "verify" -> PendingDeepLink.PassportVerify(uri.getQueryParameter("token").orEmpty())
                "orders" -> second.takeIf { it.isNotBlank() }?.let { PendingDeepLink.OrderDetail(it) }
                "plant-requests" -> second.takeIf { it.isNotBlank() }?.let { PendingDeepLink.PlantRequestDetail(it) }
                else -> null
            }
        }
        return null
    }

    private fun parsePushExtras(intent: Intent): PendingDeepLink? {
        val orderId = intent.getStringExtra("order_id")?.takeIf { it.isNotBlank() }
        if (orderId != null) return PendingDeepLink.OrderDetail(orderId)
        val reqId = intent.getStringExtra("request_id")?.takeIf { it.isNotBlank() }
        if (reqId != null) return PendingDeepLink.PlantRequestDetail(reqId)
        val route = intent.getStringExtra("route")?.takeIf { it.isNotBlank() } ?: return null
        return when {
            route.startsWith("/orders/") -> PendingDeepLink.OrderDetail(route.removePrefix("/orders/").trim('/'))
            route == "/orders" -> PendingDeepLink.ShortcutOrders
            route.startsWith("/plant-requests/") -> PendingDeepLink.PlantRequestDetail(route.removePrefix("/plant-requests/").trim('/'))
            route.startsWith("/nurseries/") -> PendingDeepLink.PublicNursery(route.removePrefix("/nurseries/").trim('/'))
            route.startsWith("/passport/") -> PendingDeepLink.PassportVerify(route.removePrefix("/passport/").trim('/'))
            route == "/seeds" -> PendingDeepLink.SeedsInventory
            else -> null
        }
    }
}
