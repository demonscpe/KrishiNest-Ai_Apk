package com.krishinest_ai.notifications

import android.os.Build
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.krishinest_ai.backend.NurseryBackendService
import com.krishinest_ai.data.SessionStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Firebase Cloud Messaging service (Section 1.4):
 * - Registers rotated FCM tokens with POST /api/v1/notifications/devices when signed in
 * - Unregisters device token on logout via DELETE /api/v1/notifications/devices/{device_id}
 * - Displays categorized notifications with exact deep-link URIs for Orders, Requests, Seeds & Verification
 */
class KrishiNestMessagingService : FirebaseMessagingService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val sessionStore = SessionStore(applicationContext)
        sessionStore.fcmDeviceToken = token
        val authToken = sessionStore.getSession()?.idToken
        if (!authToken.isNullOrBlank()) {
            serviceScope.launch {
                val deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
                NurseryBackendService().registerPushDevice(authToken, token, deviceName)
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val store = SessionStore(applicationContext)
        if (!store.notifMaster) return

        val data = message.data
        val category = data["category"] ?: data["type"] ?: "orders"
        val channel = NotificationChannels.channelForCategory(category)

        val allowedByToggle = when (channel) {
            NotificationChannels.CHANNEL_ORDERS -> store.notifOrders
            NotificationChannels.CHANNEL_MESSAGES -> store.notifMessages
            NotificationChannels.CHANNEL_STOCK -> store.notifLowStock
            NotificationChannels.CHANNEL_VERIFICATION -> store.notifAlerts
            else -> true
        }
        if (!allowedByToggle) return

        val title = message.notification?.title
            ?: data["title"]
            ?: "KrishiNest AI Update"
        val body = message.notification?.body
            ?: data["body"]
            ?: "Tap to view details in KrishiNest AI."

        val deepLink = buildDeepLinkFromData(data)
        NotificationChannels.postDeepLinkNotification(
            context = applicationContext,
            channelId = channel,
            title = title,
            body = body,
            deepLinkUri = deepLink,
        )
    }

    private fun buildDeepLinkFromData(data: Map<String, String>): String? {
        data["order_id"]?.takeIf { it.isNotBlank() }?.let { return "krishinest://order/$it" }
        data["request_id"]?.takeIf { it.isNotBlank() }?.let { return "krishinest://request/$it" }
        data["passport_token"]?.takeIf { it.isNotBlank() }?.let { return "krishinest://passport/$it" }
        data["nursery_id"]?.takeIf { it.isNotBlank() }?.let { return "krishinest://nurseries/$it" }
        val route = data["route"]?.trim().orEmpty()
        return when {
            route.startsWith("/orders/") -> "krishinest://order/${route.removePrefix("/orders/").trim('/')}"
            route == "/orders" -> "krishinest://shortcut/orders"
            route.startsWith("/plant-requests/") -> "krishinest://request/${route.removePrefix("/plant-requests/").trim('/')}"
            route == "/seeds" -> "krishinest://seeds"
            route.startsWith("/nurseries/") -> "krishinest://nurseries/${route.removePrefix("/nurseries/").trim('/')}"
            route.startsWith("/passport/") -> "krishinest://passport/${route.removePrefix("/passport/").trim('/')}"
            else -> null
        }
    }

    companion object {
        fun syncTokenOnLogin(context: android.content.Context, authToken: String) {
            val store = SessionStore(context.applicationContext)
            val deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
            val cachedFcm = store.fcmDeviceToken
            if (cachedFcm.isNotBlank()) {
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    NurseryBackendService().registerPushDevice(authToken, cachedFcm, deviceName)
                }
            }
            runCatching {
                FirebaseMessaging.getInstance().token.addOnSuccessListener { freshToken ->
                    if (!freshToken.isNullOrBlank()) {
                        store.fcmDeviceToken = freshToken
                        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                            NurseryBackendService().registerPushDevice(authToken, freshToken, deviceName)
                        }
                    }
                }
            }
        }

        suspend fun unregisterOnLogout(context: android.content.Context, authToken: String?) {
            val store = SessionStore(context.applicationContext)
            val fcm = store.fcmDeviceToken
            if (!authToken.isNullOrBlank() && fcm.isNotBlank()) {
                runCatching {
                    NurseryBackendService().unregisterPushDevice(authToken, fcm)
                }
            }
        }
    }
}
