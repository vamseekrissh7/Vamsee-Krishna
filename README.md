# Quick Actions

A native Android quick-action dashboard built with Kotlin and Jetpack Compose. The app supports Android 8.0 (API 26) and newer.

## Open and run

1. Open this folder in Android Studio.
2. Install a JDK 17 runtime and Android SDK Platform 36 when prompted.
3. Let Gradle sync, then run the `app` configuration on an Android 8.0+ device or emulator.
4. Run the focused configuration tests with `gradlew.bat :app:testDebugUnitTest` on Windows.

## Android home-screen widget

After installing the Android app, long-press an empty area of the home screen,
choose **Widgets**, and add **Quick Actions Volume**. The widget shows the
current media volume; use **−** / **+** to adjust it one step, or tap the card
to mute or restore the last nonzero level. The meter is a visual indicator;
volume changes are made with the widget's buttons. Hardware volume-button
changes appear when Android next refreshes the widget.

Add **Quick Actions Flashlight** to toggle the camera torch from the home
screen. Grant camera permission from the app first. Add **Quick Actions Call
Mode** to cycle calls between Ring, Vibrate, and Silent; tap the widget and
grant notification-policy access if Android requests it. Standard Android apps
cannot reboot the device directly, so a home-screen widget cannot safely
provide a one-tap phone restart.

## Browser version

The `web` folder contains a separate, dependency-free browser dashboard. Open
`web/index.html` directly, or run `python -m http.server 8000` from the
repository root and visit `http://localhost:8000/web/`. The web version can
customize its visible cards and save website shortcuts in browser storage.
Phone controls and installed-app shortcuts require the Android APK; browser
settings are separate and do not sync with the Android app.

## Controls and permissions

- **Volume** adjusts the media stream only.
- **Brightness** needs the Android “modify system settings” special access. Manual changes may turn off adaptive brightness.
- **Wi-Fi** opens the Android connectivity panel where available, or Wi-Fi settings. **Bluetooth** opens Android Bluetooth settings. Neither silently changes radio state.
- **Flashlight** uses Android's torch API and requests camera permission; the app does not open a camera preview or capture images. Devices without a reported flash cannot use this action.
- **Do Not Disturb** needs notification policy access. Turning DND off restores the system's “All interruptions” filter.
- **Your apps** lets you pin launchable installed apps; shortcuts that are no longer available are reported instead of silently ignored.

Use **Edit** to show or hide controls and choose app shortcuts. Android may show system permission screens, and some controls depend on device capabilities.
