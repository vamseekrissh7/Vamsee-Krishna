package com.quickactions.mobile

import android.Manifest
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.widget.RemoteViews

class FlashlightWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_TOGGLE_FLASHLIGHT -> Unit
            ACTION_REFRESH_FLASHLIGHT -> {
                refresh(context)
                return
            }
            else -> return
        }

        val errorMessage = toggleFlashlight(context)
        val manager = AppWidgetManager.getInstance(context)
        val component = ComponentName(context, FlashlightWidgetProvider::class.java)
        updateWidgets(context, manager, manager.getAppWidgetIds(component), errorMessage)
    }

    private fun updateWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
        errorMessage: String? = null,
    ) {
        val cameraManager = context.getSystemService(CameraManager::class.java)
        val hasFlash = hasFlash(cameraManager)
        val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        val enabled = preferences.getBoolean(KEY_FLASHLIGHT_ENABLED, false)
        val needsPermission =
            context.checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED

        appWidgetIds.forEach { appWidgetId ->
            val toggleIntent = PendingIntent.getBroadcast(
                context,
                appWidgetId,
                Intent(context, FlashlightWidgetProvider::class.java)
                    .setAction(ACTION_TOGGLE_FLASHLIGHT),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val views = RemoteViews(context.packageName, R.layout.widget_flashlight).apply {
                setTextViewText(
                    R.id.widget_flashlight_status,
                    when {
                        errorMessage != null -> "ERROR"
                        !hasFlash -> "UNAVAILABLE"
                        needsPermission -> "SETUP"
                        enabled -> "ON"
                        else -> "OFF"
                    },
                )
                setTextViewText(
                    R.id.widget_flashlight_subtitle,
                    when {
                        errorMessage != null -> errorMessage
                        !hasFlash -> context.getString(R.string.widget_flashlight_no_flash)
                        needsPermission -> context.getString(R.string.widget_flashlight_permission)
                        enabled -> context.getString(R.string.widget_flashlight_turn_off)
                        else -> context.getString(R.string.widget_flashlight_turn_on)
                    },
                )
                setBoolean(R.id.widget_flashlight_toggle, "setEnabled", hasFlash)
                setTextViewText(
                    R.id.widget_flashlight_toggle,
                    when {
                        !hasFlash -> context.getString(R.string.widget_unavailable)
                        needsPermission -> context.getString(R.string.widget_flashlight_setup)
                        enabled -> context.getString(R.string.widget_turn_off)
                        else -> context.getString(R.string.widget_turn_on)
                    },
                )
                setOnClickPendingIntent(R.id.widget_flashlight_toggle, toggleIntent)
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    private fun refresh(context: Context, errorMessage: String? = null) {
        val manager = AppWidgetManager.getInstance(context)
        val component = ComponentName(context, FlashlightWidgetProvider::class.java)
        updateWidgets(context, manager, manager.getAppWidgetIds(component), errorMessage)
    }

    private fun toggleFlashlight(context: Context): String? {
        if (
            context.checkSelfPermission(Manifest.permission.CAMERA) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            context.startActivity(
                context.packageManager.getLaunchIntentForPackage(context.packageName)
                    ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    ?: return context.getString(R.string.widget_flashlight_open_app),
            )
            return context.getString(R.string.widget_flashlight_open_app)
        }

        val cameraManager = context.getSystemService(CameraManager::class.java)
        val cameraId = findFlashCameraId(cameraManager)
            ?: return context.getString(R.string.widget_flashlight_no_flash)
        val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        val nextEnabled = !preferences.getBoolean(KEY_FLASHLIGHT_ENABLED, false)

        return try {
            cameraManager.setTorchMode(cameraId, nextEnabled)
            preferences.edit().putBoolean(KEY_FLASHLIGHT_ENABLED, nextEnabled).apply()
            null
        } catch (_: CameraAccessException) {
            context.getString(R.string.widget_flashlight_camera_busy)
        } catch (_: SecurityException) {
            context.getString(R.string.widget_flashlight_permission)
        }
    }

    private fun hasFlash(cameraManager: CameraManager): Boolean =
        findFlashCameraId(cameraManager) != null

    private fun findFlashCameraId(cameraManager: CameraManager): String? =
        try {
            cameraManager.cameraIdList.firstOrNull { cameraId ->
                cameraManager.getCameraCharacteristics(cameraId)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (_: CameraAccessException) {
            null
        }

    companion object {
        private const val ACTION_REFRESH_FLASHLIGHT =
            "com.quickactions.mobile.action.REFRESH_WIDGET_FLASHLIGHT"
        const val ACTION_TOGGLE_FLASHLIGHT =
            "com.quickactions.mobile.action.TOGGLE_WIDGET_FLASHLIGHT"
        private const val PREFERENCES_NAME = "quick_actions_flashlight_widget"
        private const val KEY_FLASHLIGHT_ENABLED = "flashlight_enabled"

        fun onTorchStateChanged(context: Context, enabled: Boolean) {
            context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_FLASHLIGHT_ENABLED, enabled)
                .apply()
            context.sendBroadcast(
                Intent(context, FlashlightWidgetProvider::class.java)
                    .setAction(ACTION_REFRESH_FLASHLIGHT),
            )
        }
    }
}
