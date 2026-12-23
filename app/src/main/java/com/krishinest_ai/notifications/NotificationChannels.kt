package com.krishinest_ai.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.krishinest_ai.MainActivity
import com.krishinest_ai.R

/**
 * Android 8+ Notification Channels & deep-linked notification poster (Section 1.4 & 5.4).
 * Channels: Orders, Messages, Stock alerts, Verification.
 */
object NotificationChannels {
    const val CHANNEL_ORDERS = "krishinest_orders"
    const val CHANNEL_MESSAGES = "krishinest_messages"
    const val CHANNEL_STOCK = "krishinest_stock_alerts"
    const val CHANNEL_VERIFICATION = "krishinest_verification"

    fun ensureCreated(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channels = listOf(
            NotificationChannel(
                CHANNEL_ORDERS,
                "Orders & Plant Requests",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "New seedling orders, handovers, payment updates, and custom plant requests."
            },
            NotificationChannel(
                CHANNEL_MESSAGES,
                "Messages & Enquiries",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Direct farmer and nursery chat messages on orders and pre-requests."
            },
            NotificationChannel(
                CHANNEL_STOCK,
                "Stock, Seed Expiry & Reminders",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Low seed stock, expiring seed lots, and daily nursery watering/scouting reminders."
            },
            NotificationChannel(
                CHANNEL_VERIFICATION,
                "Verification & Account",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Nursery document verification approvals and account security notices."
            },
        )
        nm.createNotificationChannels(channels)
    }

    fun channelForCategory(category: String?): String = when (category?.lowercase()?.trim()) {
        "orders", "order", "plant_requests", "request" -> CHANNEL_ORDERS
        "messages", "message", "chat" -> CHANNEL_MESSAGES
        "seeds", "stock", "low_stock", "reminder" -> CHANNEL_STOCK
        "verification", "account" -> CHANNEL_VERIFICATION
        else -> CHANNEL_ORDERS
    }

    fun postDeepLinkNotification(
        context: Context,
        channelId: String,
        title: String,
        body: String,
        deepLinkUri: String?,
        notificationId: Int = (System.currentTimeMillis() and 0x7FFFFFFF).toInt(),
    ) {
        ensureCreated(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (!deepLinkUri.isNullOrBlank()) {
                action = Intent.ACTION_VIEW
                data = Uri.parse(deepLinkUri)
            }
        }
        val pending = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setPriority(
                if (channelId == CHANNEL_ORDERS || channelId == CHANNEL_MESSAGES) {
                    NotificationCompat.PRIORITY_HIGH
                } else {
                    NotificationCompat.PRIORITY_DEFAULT
                },
            )
            .setContentIntent(pending)

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        }
    }
}
