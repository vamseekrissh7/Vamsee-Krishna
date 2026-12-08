package com.quickactions.mobile

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.core.net.toUri
import kotlinx.coroutines.launch

private val ScreenColor = Color(0xFF0B1020)
private val CardColor = Color(0xFF141C30)
private val AccentColor = Color(0xFF8BF0C2)
private val MutedColor = Color(0xFF9BAAC3)

@Composable
fun QuickActionsDashboard(
    activity: Activity,
    resumeVersion: Int,
) {
    val configStore = remember(activity) { DashboardConfigStore(activity) }
    var config by remember { mutableStateOf(configStore.load()) }
    var availableApps by remember {
        mutableStateOf(queryLaunchableApps(activity.packageManager))
    }
    var showCustomize by remember { mutableStateOf(false) }

    val audioManager = remember(activity) {
        activity.getSystemService(AudioManager::class.java)
    }
    val volumeFixedByDevice = remember(audioManager) { audioManager.isVolumeFixed }
    val notificationManager = remember(activity) {
        activity.getSystemService(NotificationManager::class.java)
    }
    val cameraManager = remember(activity) {
        activity.getSystemService(CameraManager::class.java)
    }
    val torchCameraId = remember(cameraManager) { findTorchCameraId(cameraManager) }

    var volume by remember {
        mutableFloatStateOf(readMusicVolume(audioManager))
    }
    var brightness by remember {
        mutableFloatStateOf(readScreenBrightness(activity))
    }
    var hasBrightnessAccess by remember {
        mutableStateOf(Settings.System.canWrite(activity))
    }
    var hasDndAccess by remember {
        mutableStateOf(notificationManager.isNotificationPolicyAccessGranted)
    }
    var dndEnabled by remember {
        mutableStateOf(readDndEnabled(notificationManager))
    }
    var torchEnabled by remember { mutableStateOf(false) }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(activity, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var requestTorchAfterPermission by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    fun notify(message: String) {
        coroutineScope.launch { snackbarHostState.showSnackbar(message) }
    }

    val setTorch: (Boolean) -> Unit = { enabled ->
        val cameraId = torchCameraId
        if (cameraId == null) {
            notify("This device does not report a flashlight.")
        } else {
            try {
                cameraManager.setTorchMode(cameraId, enabled)
            } catch (_: CameraAccessException) {
                notify("Android could not access the flashlight. Close other camera users and try again.")
            } catch (_: SecurityException) {
                notify("Flashlight access was denied. Allow camera permission to use the torch.")
            }
        }
    }

    val cameraPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            hasCameraPermission = granted
            if (granted && requestTorchAfterPermission) {
                setTorch(!torchEnabled)
            } else if (!granted) {
                notify("Camera permission is needed to control the flashlight.")
            }
            requestTorchAfterPermission = false
        }

    LaunchedEffect(resumeVersion) {
        volume = readMusicVolume(audioManager)
        brightness = readScreenBrightness(activity)
        hasBrightnessAccess = Settings.System.canWrite(activity)
        hasDndAccess = notificationManager.isNotificationPolicyAccessGranted
        dndEnabled = readDndEnabled(notificationManager)
        hasCameraPermission =
            ContextCompat.checkSelfPermission(activity, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        availableApps = queryLaunchableApps(activity.packageManager)
    }

    androidx.compose.runtime.DisposableEffect(cameraManager) {
        val callback = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                if (cameraId == torchCameraId) {
                    torchEnabled = enabled
                    FlashlightWidgetProvider.onTorchStateChanged(activity, enabled)
                }
            }

            override fun onTorchModeUnavailable(cameraId: String) {
                if (cameraId == torchCameraId) {
                    torchEnabled = false
                    FlashlightWidgetProvider.onTorchStateChanged(activity, false)
                }
            }
        }
        cameraManager.registerTorchCallback(callback, Handler(Looper.getMainLooper()))
        onDispose { cameraManager.unregisterTorchCallback(callback) }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = AccentColor,
            onPrimary = ScreenColor,
            background = ScreenColor,
            surface = CardColor,
            onSurface = Color(0xFFF2F5FC),
            secondary = Color(0xFF9CB8FF),
        ),
    ) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = ScreenColor,
            snackbarHost = { SnackbarHost(snackbarHostState) },
        ) { contentPadding ->
            val visibleActions = DashboardAction.entries.filter {
                it in config.visibleActions
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 20.dp,
                    top = 18.dp,
                    end = 20.dp,
                    bottom = 28.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    DashboardHeader(
                        pinnedCount = config.pinnedApps.size,
                        onCustomize = { showCustomize = true },
                    )
                }
                if (visibleActions.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyDashboardCard(onCustomize = { showCustomize = true })
                    }
                }
                items(visibleActions, key = { it.name }) { action ->
                    when (action) {
                        DashboardAction.VOLUME -> VolumeCard(
                            volume = volume,
                            enabled = !volumeFixedByDevice &&
                                audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC) > 0,
                            fixedByDevice = volumeFixedByDevice,
                            onVolumeChange = { volume = it },
                            onVolumeChangeFinished = {
                                val maxVolume =
                                    audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                if (maxVolume > 0) {
                                    try {
                                        val requestedVolume =
                                            (volume * maxVolume).toInt().coerceIn(0, maxVolume)
                                        audioManager.setStreamVolume(
                                            AudioManager.STREAM_MUSIC,
                                            requestedVolume,
                                            0,
                                        )
                                        val actualVolume =
                                            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                        volume = actualVolume.toFloat() / maxVolume
                                        if (actualVolume != requestedVolume) {
                                            notify("The device did not apply the requested media volume.")
                                        }
                                    } catch (_: SecurityException) {
                                        volume = readMusicVolume(audioManager)
                                        notify("Android did not allow the media volume to change.")
                                    }
                                }
                            },
                        )

                        DashboardAction.BRIGHTNESS -> BrightnessCard(
                            brightness = brightness,
                            hasAccess = hasBrightnessAccess,
                            onRequestAccess = {
                                launchSettings(
                                    activity,
                                    Intent(
                                        Settings.ACTION_MANAGE_WRITE_SETTINGS,
                                        "package:${activity.packageName}".toUri(),
                                    ),
                                    "Brightness access settings",
                                    ::notify,
                                )
                            },
                            onBrightnessChange = { brightness = it },
                            onBrightnessChangeFinished = {
                                if (!hasBrightnessAccess) {
                                    notify("Allow modify system settings to change brightness.")
                                } else {
                                    try {
                                        val modeSaved = Settings.System.putInt(
                                            activity.contentResolver,
                                            Settings.System.SCREEN_BRIGHTNESS_MODE,
                                            Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
                                        )
                                        val valueSaved = Settings.System.putInt(
                                            activity.contentResolver,
                                            Settings.System.SCREEN_BRIGHTNESS,
                                            (brightness * 255).toInt().coerceIn(1, 255),
                                        )
                                        brightness = readScreenBrightness(activity)
                                        if (modeSaved && valueSaved) {
                                            notify("Brightness updated. Adaptive brightness may be disabled.")
                                        } else {
                                            notify("Android could not save the requested brightness.")
                                        }
                                    } catch (_: SecurityException) {
                                        hasBrightnessAccess = Settings.System.canWrite(activity)
                                        brightness = readScreenBrightness(activity)
                                        notify("Android denied brightness access. Check modify system settings in Settings.")
                                    }
                                }
                            },
                        )

                        DashboardAction.WIFI -> SystemActionCard(
                            title = "Wi-Fi",
                            subtitle = "Open Android connectivity controls.",
                            icon = Icons.Filled.Wifi,
                            buttonLabel = "Open controls",
                            onClick = {
                                val panelAction = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    Settings.Panel.ACTION_INTERNET_CONNECTIVITY
                                } else {
                                    null
                                }
                                openPanelOrSettings(
                                    activity,
                                    panelAction,
                                    Settings.ACTION_WIFI_SETTINGS,
                                    "Wi-Fi controls",
                                    ::notify,
                                )
                            },
                        )

                        DashboardAction.BLUETOOTH -> SystemActionCard(
                            title = "Bluetooth",
                            subtitle = "Open Android Bluetooth settings.",
                            icon = Icons.Filled.Bluetooth,
                            buttonLabel = "Open settings",
                            onClick = {
                                launchSettings(
                                    activity,
                                    Intent(Settings.ACTION_BLUETOOTH_SETTINGS),
                                    "Bluetooth settings",
                                    ::notify,
                                )
                            },
                        )

                        DashboardAction.FLASHLIGHT -> SystemActionCard(
                            title = "Flashlight",
                            subtitle = when {
                                torchCameraId == null -> "No flashlight is reported on this device."
                                hasCameraPermission -> "Controls the torch; no camera preview is used."
                                else -> "Camera permission is needed to control the torch."
                            },
                            icon = Icons.Filled.FlashOn,
                            buttonLabel = if (torchEnabled) "Turn off" else "Turn on",
                            statusLabel = if (torchEnabled) "ON" else "OFF",
                            buttonEnabled = torchCameraId != null,
                            onClick = {
                                if (!hasCameraPermission) {
                                    requestTorchAfterPermission = true
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                } else {
                                    setTorch(!torchEnabled)
                                }
                            },
                        )

                        DashboardAction.DO_NOT_DISTURB -> SystemActionCard(
                            title = "Do Not Disturb",
                            subtitle = if (hasDndAccess) {
                                "Turning it off restores the All interruptions filter."
                            } else {
                                "Android requires notification policy access."
                            },
                            icon = Icons.Filled.DoNotDisturbOn,
                            buttonLabel = if (hasDndAccess) {
                                if (dndEnabled) "Turn off" else "Turn on"
                            } else {
                                "Grant access"
                            },
                            statusLabel = if (hasDndAccess) {
                                if (dndEnabled) "ON" else "OFF"
                            } else {
                                "ACCESS"
                            },
                            onClick = {
                                if (!notificationManager.isNotificationPolicyAccessGranted) {
                                    launchSettings(
                                        activity,
                                        Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS),
                                        "Do Not Disturb access settings",
                                        ::notify,
                                    )
                                } else {
                                    try {
                                        val newFilter =
                                            if (notificationManager.currentInterruptionFilter ==
                                                NotificationManager.INTERRUPTION_FILTER_ALL
                                            ) {
                                                NotificationManager.INTERRUPTION_FILTER_NONE
                                            } else {
                                                NotificationManager.INTERRUPTION_FILTER_ALL
                                            }
                                        notificationManager.setInterruptionFilter(newFilter)
                                        dndEnabled =
                                            newFilter != NotificationManager.INTERRUPTION_FILTER_ALL
                                    } catch (_: SecurityException) {
                                        hasDndAccess = false
                                        notify("Android denied Do Not Disturb access. Check policy access in Settings.")
                                    }
                                }
                            },
                        )

                        DashboardAction.APPS -> AppsCard(
                            apps = availableApps.filter { it.packageName in config.pinnedApps },
                            onManage = { showCustomize = true },
                            onLaunch = { app ->
                                val launchIntent =
                                    activity.packageManager.getLaunchIntentForPackage(app.packageName)
                                if (launchIntent == null) {
                                    notify("${app.label} is no longer available to launch.")
                                } else {
                                    try {
                                        activity.startActivity(launchIntent)
                                    } catch (_: ActivityNotFoundException) {
                                        notify("${app.label} could not be opened.")
                                    } catch (_: SecurityException) {
                                        notify("Android blocked opening ${app.label}.")
                                    }
                                }
                            },
                        )
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = "Some controls open Android settings or require special access. Availability depends on your device.",
                        color = MutedColor,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
                    )
                }
            }
        }
    }

    if (showCustomize) {
        CustomizeDialog(
            config = config,
            apps = availableApps,
            onDismiss = { showCustomize = false },
            onSave = { updatedConfig ->
                config = updatedConfig
                configStore.save(updatedConfig)
                showCustomize = false
            },
        )
    }
}

@Composable
private fun DashboardHeader(
    pinnedCount: Int,
    onCustomize: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "QUICK ACTIONS",
                    color = AccentColor,
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 2.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Your phone,\none tap away.",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 38.sp,
                )
            }
            OutlinedButton(
                onClick = onCustomize,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.padding(top = 12.dp),
            ) {
                Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Edit")
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = if (pinnedCount == 0) {
                "Choose the controls and apps you use most."
            } else {
                "$pinnedCount pinned app${if (pinnedCount == 1) "" else "s"} · Choose what appears here."
            },
            color = MutedColor,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun VolumeCard(
    volume: Float,
    enabled: Boolean,
    fixedByDevice: Boolean,
    onVolumeChange: (Float) -> Unit,
    onVolumeChangeFinished: () -> Unit,
) {
    ActionCard(
        title = "Volume",
        subtitle = if (fixedByDevice) "Volume is fixed by this device." else "Media level",
        icon = Icons.AutoMirrored.Filled.VolumeUp,
        statusLabel = "${(volume * 100).toInt()}%",
    ) {
        Slider(
            value = volume,
            enabled = enabled,
            onValueChange = onVolumeChange,
            onValueChangeFinished = onVolumeChangeFinished,
        )
        Text(
            text = if (fixedByDevice) {
                "Android does not allow app control."
            } else {
                "Adjusts media volume only."
            },
            color = MutedColor,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
private fun BrightnessCard(
    brightness: Float,
    hasAccess: Boolean,
    onRequestAccess: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onBrightnessChangeFinished: () -> Unit,
) {
    ActionCard(
        title = "Brightness",
        subtitle = if (hasAccess) "Display level" else "Special system access required.",
        icon = Icons.Filled.Brightness6,
        statusLabel = if (hasAccess) "${(brightness * 100).toInt()}%" else "ACCESS",
    ) {
        Slider(
            value = brightness,
            enabled = hasAccess,
            onValueChange = onBrightnessChange,
            onValueChangeFinished = onBrightnessChangeFinished,
        )
        if (hasAccess) {
            Text(
                text = "Manual changes may disable adaptive brightness.",
                color = MutedColor,
                style = MaterialTheme.typography.labelSmall,
            )
        } else {
            TextButton(onClick = onRequestAccess) {
                Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text("Grant access")
            }
        }
    }
}

@Composable
private fun SystemActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    buttonLabel: String,
    statusLabel: String? = null,
    buttonEnabled: Boolean = true,
    onClick: () -> Unit,
) {
    ActionCard(
        title = title,
        subtitle = subtitle,
        icon = icon,
        statusLabel = statusLabel,
    ) {
        Spacer(Modifier.weight(1f))
        Button(
            onClick = onClick,
            enabled = buttonEnabled,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF273653),
                contentColor = Color(0xFFEAF1FF),
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(buttonLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun AppsCard(
    apps: List<LaunchableApp>,
    onManage: () -> Unit,
    onLaunch: (LaunchableApp) -> Unit,
) {
    ActionCard(
        title = "Your apps",
        subtitle = if (apps.isEmpty()) "Pin apps for one-tap launch." else "${apps.size} ready to launch",
        icon = Icons.Filled.Apps,
    ) {
        if (apps.isEmpty()) {
            Spacer(Modifier.weight(1f))
            Button(
                onClick = onManage,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Add apps")
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f),
            ) {
                apps.take(3).forEach { app ->
                    TextButton(
                        onClick = { onLaunch(app) },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 2.dp,
                            vertical = 2.dp,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        AppIcon(app, Modifier.size(24.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = app.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            TextButton(onClick = onManage, modifier = Modifier.align(Alignment.End)) {
                Text("Manage")
            }
        }
    }
}

@Composable
private fun ActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    statusLabel: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = CardColor),
        modifier = Modifier.fillMaxWidth().heightIn(min = 192.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(15.dp),
            verticalArrangement = Arrangement.Top,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF25334B),
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = AccentColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                if (statusLabel != null) {
                    Text(
                        text = statusLabel,
                        color = AccentColor,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = subtitle,
                color = MutedColor,
                style = MaterialTheme.typography.bodySmall,
                minLines = 2,
            )
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun EmptyDashboardCard(onCustomize: () -> Unit) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = CardColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().padding(24.dp),
        ) {
            Text("No actions shown", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                "Add the controls you want on your dashboard.",
                color = MutedColor,
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = onCustomize) { Text("Choose actions") }
        }
    }
}

@Composable
private fun CustomizeDialog(
    config: DashboardConfig,
    apps: List<LaunchableApp>,
    onDismiss: () -> Unit,
    onSave: (DashboardConfig) -> Unit,
) {
    var draft by remember(config, apps) { mutableStateOf(config) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Customize dashboard", fontWeight = FontWeight.Bold)
                Text(
                    "Choose controls and app shortcuts.",
                    color = MutedColor,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    "CONTROLS",
                    color = AccentColor,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
                DashboardAction.entries.forEach { action ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { draft = draft.toggleAction(action) }
                            .padding(vertical = 3.dp),
                    ) {
                        Text(action.label, modifier = Modifier.weight(1f))
                        Checkbox(
                            checked = action in draft.visibleActions,
                            onCheckedChange = null,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "APP SHORTCUTS",
                    color = AccentColor,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
                if (apps.isEmpty()) {
                    Text(
                        "No launchable apps were found.",
                        color = MutedColor,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    apps.forEach { app ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { draft = draft.toggleApp(app.packageName) }
                                .padding(vertical = 3.dp),
                        ) {
                            AppIcon(app, Modifier.size(28.dp))
                            Spacer(Modifier.size(10.dp))
                            Text(
                                app.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Checkbox(
                                checked = app.packageName in draft.pinnedApps,
                                onCheckedChange = null,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(draft) }) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(5.dp))
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        containerColor = CardColor,
    )
}

@Composable
private fun AppIcon(
    app: LaunchableApp,
    modifier: Modifier = Modifier,
) {
    val bitmap = remember(app.packageName) {
        app.icon.toBitmap(
            width = app.icon.intrinsicWidth.coerceAtLeast(1),
            height = app.icon.intrinsicHeight.coerceAtLeast(1),
        )
    }
    Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = null,
        modifier = modifier.clip(RoundedCornerShape(7.dp)),
    )
}

private fun openPanelOrSettings(
    activity: Activity,
    panelAction: String?,
    settingsAction: String,
    label: String,
    notify: (String) -> Unit,
) {
    val panelIntent = panelAction?.let { Intent(it) }
    val settingsIntent = Intent(settingsAction)
    val intent = when {
        panelIntent != null && panelIntent.resolveActivity(activity.packageManager) != null ->
            panelIntent
        settingsIntent.resolveActivity(activity.packageManager) != null -> settingsIntent
        else -> null
    }
    if (intent == null) {
        notify("Android does not provide $label on this device.")
        return
    }
    launchSettings(activity, intent, label, notify)
}

private fun launchSettings(
    activity: Activity,
    intent: Intent,
    label: String,
    notify: (String) -> Unit,
) {
    try {
        activity.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        notify("Android does not provide $label on this device.")
    } catch (_: SecurityException) {
        notify("Android denied access to $label.")
    }
}

private fun findTorchCameraId(cameraManager: CameraManager): String? =
    try {
        cameraManager.cameraIdList.firstOrNull { cameraId ->
            cameraManager.getCameraCharacteristics(cameraId)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    } catch (_: CameraAccessException) {
        null
    }

private fun readMusicVolume(audioManager: AudioManager): Float {
    val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
    return if (maxVolume == 0) {
        0f
    } else {
        audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume
    }
}

private fun readScreenBrightness(activity: Activity): Float =
    Settings.System.getInt(
        activity.contentResolver,
        Settings.System.SCREEN_BRIGHTNESS,
        153,
    ).coerceIn(1, 255) / 255f

private fun readDndEnabled(notificationManager: NotificationManager): Boolean =
    notificationManager.isNotificationPolicyAccessGranted &&
        notificationManager.currentInterruptionFilter !=
        NotificationManager.INTERRUPTION_FILTER_ALL
