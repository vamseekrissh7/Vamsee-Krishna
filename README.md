# Quick Actions

A native Android quick-action dashboard built with Kotlin and Jetpack Compose. The app supports Android 8.0 (API 26) and newer.

## Open and run

1. Open this folder in Android Studio.
2. Install a JDK 17 runtime and Android SDK Platform 36 when prompted.
3. Let Gradle sync, then run the `app` configuration on an Android 8.0+ device or emulator.
4. Run the focused configuration tests with `gradlew.bat :app:testDebugUnitTest` on Windows.

## Controls and permissions

- **Volume** adjusts the media stream only.
- **Brightness** needs the Android “modify system settings” special access. Manual changes may turn off adaptive brightness.
- **Wi-Fi** opens the Android connectivity panel where available, or Wi-Fi settings. **Bluetooth** opens Android Bluetooth settings. Neither silently changes radio state.
- **Flashlight** uses Android's torch API and requests camera permission; the app does not open a camera preview or capture images. Devices without a reported flash cannot use this action.
- **Do Not Disturb** needs notification policy access. Turning DND off restores the system's “All interruptions” filter.
- **Your apps** lets you pin launchable installed apps; shortcuts that are no longer available are reported instead of silently ignored.

Use **Edit** to show or hide controls and choose app shortcuts. Android may show system permission screens, and some controls depend on device capabilities.
