package com.quickactions.mobile

import android.app.NotificationManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.provider.Settings
import android.widget.RemoteViews

class RingerWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == AudioManager.RINGER_MODE_CHANGED_ACTION) {
            refresh(context)
            return
        }
        if (intent.action != ACTION_CYCLE_RINGER_MODE) return

        val notificationManager = context.getSystemService(NotificationManager::class.java)
        if (!notificationManager.isNotificationPolicyAccessGranted) {
            context.startActivity(
                Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            return
        }

        val audioManager = context.getSystemService(AudioManager::class.java)
        val nextMode = nextCallRingerMode(audioManager.ringerMode.toCallRingerMode())
        val errorMessage = try {
            audioManager.ringerMode = nextMode.toPlatformRingerMode()
            null
        } catch (_: SecurityException) {
            context.getString(R.string.widget_ringer_access_denied)
        }

        val appWidgetManager = AppWidgetManager.getInstance(context)
        refresh(context, errorMessage)
    }

    private fun refresh(context: Context, errorMessage: String? = null) {
        val manager = AppWidgetManager.getInstance(context)
        val component = ComponentName(context, RingerWidgetProvider::class.java)
        updateWidgets(context, manager, manager.getAppWidgetIds(component), errorMessage)
    }

    private fun updateWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
        errorMessage: String? = null,
    ) {
        val audioManager = context.getSystemService(AudioManager::class.java)
        val hasAccess =
            context.getSystemService(NotificationManager::class.java)
                .isNotificationPolicyAccessGranted
        val currentMode = audioManager.ringerMode.toCallRingerMode()
        val nextMode = nextCallRingerMode(currentMode)

        appWidgetIds.forEach { appWidgetId ->
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                appWidgetId,
                Intent(context, RingerWidgetProvider::class.java)
                    .setAction(ACTION_CYCLE_RINGER_MODE),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val views = RemoteViews(context.packageName, R.layout.widget_ringer).apply {
                setTextViewText(
                    R.id.widget_ringer_status,
                    if (errorMessage != null) "ERROR" else currentMode.displayName(),
                )
                setTextViewText(
                    R.id.widget_ringer_subtitle,
                    when {
                        errorMessage != null -> errorMessage
                        !hasAccess -> context.getString(R.string.widget_ringer_grant_access)
                        else -> context.getString(
                            R.string.widget_ringer_switch_to,
                            nextMode.displayName(),
                        )
                    },
                )
                setTextViewText(
                    R.id.widget_ringer_toggle,
                    if (hasAccess) {
                        context.getString(R.string.widget_ringer_switch_to, nextMode.displayName())
                    } else {
                        context.getString(R.string.widget_grant_access)
                    },
                )
                setContentDescription(
                    R.id.widget_ringer_card,
                    context.getString(
                        R.string.widget_ringer_description,
                        currentMode.displayName(),
                    ),
                )
                setOnClickPendingIntent(R.id.widget_ringer_toggle, pendingIntent)
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    private fun Int.toCallRingerMode(): CallRingerMode =
        when (this) {
            AudioManager.RINGER_MODE_VIBRATE -> CallRingerMode.VIBRATE
            AudioManager.RINGER_MODE_SILENT -> CallRingerMode.SILENT
            else -> CallRingerMode.NORMAL
        }

    private fun CallRingerMode.toPlatformRingerMode(): Int =
        when (this) {
            CallRingerMode.NORMAL -> AudioManager.RINGER_MODE_NORMAL
            CallRingerMode.VIBRATE -> AudioManager.RINGER_MODE_VIBRATE
            CallRingerMode.SILENT -> AudioManager.RINGER_MODE_SILENT
        }

    private fun CallRingerMode.displayName(): String =
        when (this) {
            CallRingerMode.NORMAL -> "RING"
            CallRingerMode.VIBRATE -> "VIBRATE"
            CallRingerMode.SILENT -> "SILENT"
        }

    private companion object {
        const val ACTION_CYCLE_RINGER_MODE =
            "com.quickactions.mobile.action.CYCLE_WIDGET_RINGER_MODE"
    }
}
