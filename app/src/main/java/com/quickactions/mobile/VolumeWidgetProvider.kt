package com.quickactions.mobile

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.widget.RemoteViews

class VolumeWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val errorMessage = when (intent.action) {
            ACTION_TOGGLE_VOLUME -> toggleMediaVolume(context)
            ACTION_DECREASE_VOLUME -> adjustVolume(context, -1)
            ACTION_INCREASE_VOLUME -> adjustVolume(context, 1)
            else -> return
        }

        val appWidgetManager = AppWidgetManager.getInstance(context)
        val componentName = ComponentName(context, VolumeWidgetProvider::class.java)
        updateWidgets(
            context,
            appWidgetManager,
            appWidgetManager.getAppWidgetIds(componentName),
            errorMessage,
        )
    }

    private fun updateWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
        errorMessage: String? = null,
    ) {
        val audioManager = context.getSystemService(AudioManager::class.java)
        val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val currentVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val isVolumeFixed = audioManager.isVolumeFixed

        appWidgetIds.forEach { appWidgetId ->
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                appWidgetId,
                Intent(context, VolumeWidgetProvider::class.java)
                    .setAction(ACTION_TOGGLE_VOLUME),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val decreasePendingIntent = adjustmentPendingIntent(
                context,
                appWidgetId,
                ACTION_DECREASE_VOLUME,
            )
            val increasePendingIntent = adjustmentPendingIntent(
                context,
                appWidgetId,
                ACTION_INCREASE_VOLUME,
            )
            val percentage = if (maxVolume > 0) currentVolume * 100 / maxVolume else 0
            val subtitle = when {
                errorMessage != null -> errorMessage
                isVolumeFixed -> "Volume is fixed by this device."
                currentVolume == 0 -> "Use + to raise volume, or tap to restore."
                else -> "Use − / + to adjust, or tap to mute."
            }
            val views = RemoteViews(context.packageName, R.layout.widget_volume).apply {
                setTextViewText(
                    R.id.widget_volume_status,
                    if (currentVolume == 0) "MUTED" else "$percentage%",
                )
                setTextViewText(R.id.widget_volume_subtitle, subtitle)
                setProgressBar(
                    R.id.widget_volume_progress,
                    100,
                    percentage.coerceIn(0, 100),
                    false,
                )
                setBoolean(
                    R.id.widget_volume_decrease,
                    "setEnabled",
                    !isVolumeFixed && currentVolume > 0,
                )
                setBoolean(
                    R.id.widget_volume_increase,
                    "setEnabled",
                    !isVolumeFixed && currentVolume < maxVolume,
                )
                setContentDescription(
                    R.id.widget_volume_card,
                    "Media volume $percentage percent. $subtitle",
                )
                setOnClickPendingIntent(R.id.widget_volume_card, pendingIntent)
                setOnClickPendingIntent(R.id.widget_volume_decrease, decreasePendingIntent)
                setOnClickPendingIntent(R.id.widget_volume_increase, increasePendingIntent)
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    private fun toggleMediaVolume(context: Context): String? {
        val audioManager = context.getSystemService(AudioManager::class.java)
        if (audioManager.isVolumeFixed) return null

        val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        if (maxVolume <= 0) return "Media volume is unavailable."

        val currentVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        val lastNonZeroVolume = if (currentVolume > 0) {
            currentVolume.also { preferences.edit().putInt(KEY_LAST_VOLUME, it).apply() }
        } else {
            preferences.getInt(KEY_LAST_VOLUME, (maxVolume / 2).coerceAtLeast(1))
        }
        val requestedVolume = nextMediaVolume(currentVolume, maxVolume, lastNonZeroVolume)
        return try {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, requestedVolume, 0)
            val actualVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            if (actualVolume == requestedVolume) {
                if (actualVolume > 0) preferences.edit().putInt(KEY_LAST_VOLUME, actualVolume).apply()
                null
            } else {
                "Android did not apply the requested media volume."
            }
        } catch (_: SecurityException) {
            "Android did not allow the media volume to change."
        }
    }

    private fun adjustVolume(context: Context, direction: Int): String? {
        val audioManager = context.getSystemService(AudioManager::class.java)
        if (audioManager.isVolumeFixed) return null

        val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        if (maxVolume <= 0) return "Media volume is unavailable."

        val currentVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        if (currentVolume > 0) {
            context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_LAST_VOLUME, currentVolume)
                .apply()
        }
        val requestedVolume = adjustMediaVolume(currentVolume, maxVolume, direction)
        return try {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, requestedVolume, 0)
            val actualVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            if (actualVolume == requestedVolume) {
                if (actualVolume > 0) {
                    context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
                        .edit()
                        .putInt(KEY_LAST_VOLUME, actualVolume)
                        .apply()
                }
                null
            } else {
                "Android did not apply the requested media volume."
            }
        } catch (_: SecurityException) {
            "Android did not allow the media volume to change."
        }
    }

    private fun adjustmentPendingIntent(
        context: Context,
        appWidgetId: Int,
        action: String,
    ): PendingIntent {
        val requestCode = appWidgetId * 2 + if (action == ACTION_INCREASE_VOLUME) 1 else 0
        val intent = Intent(context, VolumeWidgetProvider::class.java).setAction(action)
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private companion object {
        const val ACTION_TOGGLE_VOLUME = "com.quickactions.mobile.action.TOGGLE_WIDGET_VOLUME"
        const val ACTION_DECREASE_VOLUME = "com.quickactions.mobile.action.DECREASE_WIDGET_VOLUME"
        const val ACTION_INCREASE_VOLUME = "com.quickactions.mobile.action.INCREASE_WIDGET_VOLUME"
        const val PREFERENCES_NAME = "quick_actions_volume_widget"
        const val KEY_LAST_VOLUME = "last_non_zero_volume"
    }
}
