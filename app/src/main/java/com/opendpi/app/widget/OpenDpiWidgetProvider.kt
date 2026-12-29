package com.opendpi.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.widget.RemoteViews
import com.opendpi.app.MainActivity
import com.opendpi.app.R
import com.opendpi.app.model.ConnectionStatus
import com.opendpi.app.vpn.OpenDpiVpnService
import com.opendpi.app.vpn.VpnStateManager

class OpenDpiWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (widgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, widgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TOGGLE_FROM_WIDGET) {
            val status = VpnStateManager.state.value.status
            if (status == ConnectionStatus.CONNECTED || status == ConnectionStatus.CONNECTING) {
                OpenDpiVpnService.stop(context.applicationContext)
            } else {
                val prepareIntent = VpnService.prepare(context.applicationContext)
                if (prepareIntent == null) {
                    OpenDpiVpnService.start(context.applicationContext)
                } else {
                    val launch = Intent(context.applicationContext, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        putExtra(MainActivity.EXTRA_AUTO_START, true)
                    }
                    context.startActivity(launch)
                }
            }
            refreshAllWidgets(context.applicationContext)
        }
    }

    companion object {
        const val ACTION_TOGGLE_FROM_WIDGET = "com.opendpi.app.widget.ACTION_TOGGLE"

        fun refreshAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, OpenDpiWidgetProvider::class.java))
            if (ids.isEmpty()) return
            for (id in ids) {
                updateWidget(context, manager, id)
            }
        }

        private fun updateWidget(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int
        ) {
            val state = VpnStateManager.state.value
            val isOn = state.status == ConnectionStatus.CONNECTED
            val isBusy = state.status == ConnectionStatus.CONNECTING || state.status == ConnectionStatus.STOPPING

            val views = RemoteViews(context.packageName, R.layout.widget_opendpi)
            val pingSuffix = state.livePingMs?.let { " • $it ms" } ?: ""
            views.setTextViewText(
                R.id.widget_status_text,
                when {
                    isOn -> "AKTİF$pingSuffix"
                    isBusy -> "BAĞLANIYOR..."
                    else -> "KAPALI"
                }
            )
            views.setTextColor(
                R.id.widget_status_text,
                if (isOn) 0xFF30D158.toInt() else 0xFFF5F5F7.toInt()
            )
            val shortProfile = state.activeProfileName.substringBefore(" (")
            views.setTextViewText(
                R.id.widget_profile_text,
                if (isOn && shortProfile.isNotBlank()) "$shortProfile • ${state.networkKind.label}"
                else "OpenDPI • Dokun ve Başlat"
            )
            views.setTextViewText(
                R.id.widget_toggle_button,
                if (isOn) "KAPAT" else "AÇ"
            )
            views.setTextColor(
                R.id.widget_toggle_button,
                if (isOn) 0xFF000000.toInt() else 0xFFF5F5F7.toInt()
            )
            views.setInt(
                R.id.widget_toggle_button,
                "setBackgroundResource",
                if (isOn) R.drawable.widget_btn_active else R.drawable.widget_btn_inactive
            )

            val toggleIntent = Intent(context, OpenDpiWidgetProvider::class.java).apply {
                action = ACTION_TOGGLE_FROM_WIDGET
            }
            val togglePi = PendingIntent.getBroadcast(
                context,
                widgetId,
                toggleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_toggle_button, togglePi)

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val openPi = PendingIntent.getActivity(
                context,
                widgetId + 1000,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPi)

            manager.updateAppWidget(widgetId, views)
        }
    }
}
