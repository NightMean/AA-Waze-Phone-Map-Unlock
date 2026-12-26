<div align="center">
  <h1>AA-Waze-Phone-Map-Unlock</h1>
  <p>Minimal LSPosed module that keeps Waze's map active on your phone while connected to Android Auto.</p>
</div>

<p align="center">
  <img src="https://img.shields.io/badge/Android-12%2B-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 12+">
  <img src="https://img.shields.io/badge/LSPosed-API%2093%2B-blue?style=flat-square" alt="LSPosed API 93+">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-green?style=flat-square" alt="License: GPL-3.0"></a>
</p>

## Why This Exists

When Android Auto connects, Waze hides the map on your phone. This module keeps the map on your phone as well as on the car screen.

Full Android Auto mirroring modules hook `LoadedApk`, `Instrumentation`, and display/projection classes inside `gearhead` and `system_server`. When paired with another Zygisk/Pine projection engine (such as [KM Auto](https://koalamirror.com)), those overlapping hooks collide and crash `gearhead` with `SIGABRT`.

By default, this module isolates only the Waze connection-state check:
- Hooks only `com.google.android.apps.auto.components.projectionstate.ProjectionStateProvider.query(...)` inside `com.google.android.projection.gearhead`.
- Returns `CarConnectionState = 0` (`NOT_CONNECTED`) only when `callingPackage == "com.waze"`.
- Leaves `system_server`, `LoadedApk`, `Instrumentation`, and all display/layout classes untouched.

## Turn It Off Without a Reboot

Open the module's settings from LSPosed Manager and turn off **Waze map on this phone**. Waze is told to check the connection again, and gets Android Auto's real answer. If the Waze map does not change, restart Waze. Turning the module off in LSPosed Manager still needs a reboot.

## Keep Phone Focus (Experimental)

After you touch the car screen in KM Auto, the Waze map on your phone can stop following your car or jump around. Android has only one active screen, and the touch makes the car screen the active one. This option makes Waze on the phone active again after each touch. It is off by default. While it is off, the module only waits in `system_server` for a change of the setting, and only if you added System Framework to its scope.

- About 1 second after the last touch on the car screen, the focus returns to the phone.
- While a keyboard is open on the car screen, the focus stays there. After you close it, or tap a text field without typing, the focus returns after about 4 seconds.
- Nothing happens when Waze is not visible on the phone.

It is not confirmed that lost focus causes these map problems, and the option has not been tested in a car.

1. In **LSPosed Manager**, add **System Framework** to the scope of **AA Waze Phone Map**, then reboot. This is needed once, and again after each update of the module.
2. Open the module's settings from LSPosed Manager and turn on **Keep phone focus**. You can turn it on or off at any time without a reboot.

The LSPosed log shows `Phone focus ready` after the reboot, then `Car display ... connected` and `Returned focus to the phone` when you use KM Auto.

The option calls Android's own window manager and hooks no methods, so it does not overlap with KM Auto's hooks. It uses internal names that were checked on Android 16 and 17. If a name is missing on another version, the option stops, writes the reason to the LSPosed log, and changes nothing.

## Requirements

- Rooted Android 12+ device (any manufacturer)
- [LSPosed](https://github.com/JingMatrix/LSPosed) (API 93+)
- Android Auto (`com.google.android.projection.gearhead`)
- Waze (`com.waze`)

## Build & Install

1. Set your Android SDK path in `local.properties`:
   ```properties
   sdk.dir=YOUR_ANDROID_SDK_PATH
   ```
2. Build the debug APK:
   ```bash
   gradle --no-daemon assembleDebug
   ```
3. Install on your device:
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
4. Open **LSPosed Manager**, enable **AA Waze Phone Map** with scope set to **Android Auto** (`com.google.android.projection.gearhead`), and reboot.

## Privacy

The app collects no data and has no Internet permission. See the [privacy policy](docs/PRIVACY_POLICY.md).

## Credits

- [Stashboy/AAPwned](https://github.com/Stashboy/AAPwned) (GPL-3.0): the Waze hook in this module is a Java adaptation of [`AaWazeHook.kt`](https://github.com/Stashboy/AAPwned/blob/main/aa-display/src/main/java/io/github/stashboy/aa/pwned/xposed/hook/aa/AaWazeHook.kt).

## Donations

- [GitHub Sponsors](https://github.com/sponsors/NightMean)
- [Buy Me a Coffee](https://buymeacoffee.com/nightmean)
- [Ko-fi](https://ko-fi.com/nightmean)

## License

Licensed under the [GNU General Public License v3.0](LICENSE).
