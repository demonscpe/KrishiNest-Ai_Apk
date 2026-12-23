package com.krishinest_ai.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import com.krishinest_ai.MainActivity
import com.krishinest_ai.R

/**
 * Home-screen Glance-style RemoteViews AppWidget (Section 5.2):
 * Shows Today's Orders count, Low Stock seeds count, and Open-Meteo weather tip at a glance.
 */
class KrishiNestWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        appWidgetIds.forEach { id ->
            updateSingleWidget(context, appWidgetManager, id)
        }
    }

    companion object {
        private const val PREFS_WIDGET = "krishinest_widget_snapshot"

        fun saveSnapshotAndRefresh(
            context: Context,
            title: String,
            ordersCount: Int,
            lowStockCount: Int,
            weatherLine: String,
        ) {
            val appCtx = context.applicationContext
            appCtx.getSharedPreferences(PREFS_WIDGET, Context.MODE_PRIVATE).edit()
                .putString("title", title.ifBlank { "KrishiNest AI" })
                .putInt("orders", ordersCount)
                .putInt("low_stock", lowStockCount)
                .putString("weather", weatherLine.ifBlank { "Tap to view live farm & nursery status" })
                .apply()

            runCatching {
                val mgr = AppWidgetManager.getInstance(appCtx)
                val ids = mgr.getAppWidgetIds(ComponentName(appCtx, KrishiNestWidgetProvider::class.java))
                ids.forEach { id -> updateSingleWidget(appCtx, mgr, id) }
            }
        }

        private fun updateSingleWidget(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int,
        ) {
            val prefs = context.getSharedPreferences(PREFS_WIDGET, Context.MODE_PRIVATE)
            val title = prefs.getString("title", "KrishiNest AI") ?: "KrishiNest AI"
            val orders = prefs.getInt("orders", 0)
            val lowStock = prefs.getInt("low_stock", 0)
            val weather = prefs.getString("weather", "Grow smarter. Trace every plant.") ?: ""

            val views = RemoteViews(context.packageName, R.layout.widget_krishinest).apply {
                setTextViewText(R.id.widget_title, title)
                setTextViewText(R.id.widget_orders_val, "$orders Orders")
                setTextViewText(R.id.widget_stock_val, "$lowStock Low Stock")
                setTextViewText(R.id.widget_weather, weather)

                val openHome = Intent(context, MainActivity::class.java)
                val homePi = PendingIntent.getActivity(
                    context,
                    100,
                    openHome,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                setOnClickPendingIntent(R.id.widget_root, homePi)

                val openOrders = Intent(context, MainActivity::class.java).apply {
                    action = Intent.ACTION_VIEW
                    data = Uri.parse("krishinest://shortcut/orders")
                }
                val ordersPi = PendingIntent.getActivity(
                    context,
                    101,
                    openOrders,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                setOnClickPendingIntent(R.id.widget_orders_val, ordersPi)
            }
            manager.updateAppWidget(widgetId, views)
        }
    }
}
