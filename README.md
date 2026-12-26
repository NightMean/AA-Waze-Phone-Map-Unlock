<div align="center">
  <img src="docs/images/icon.svg" width="112" height="112" alt="AA Waze Phone Map icon">
  <h1>AA-Waze-Phone-Map-Unlock</h1>
  <p>Minimal LSPosed module that keeps Waze's map active on your phone while connected to Android Auto.</p>
</div>

<p align="center">
  <a href="https://github.com/NightMean/AA-Waze-Phone-Map-Unlock/releases/latest"><img src="https://img.shields.io/github/v/release/NightMean/AA-Waze-Phone-Map-Unlock?style=flat-square&label=Release" alt="Latest release"></a>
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

## Requirements

- Rooted Android 12+ device (any manufacturer); **Keep phone focus** needs Android 16+
- LSPosed (API 93+), for example [Vector](https://github.com/JingMatrix/Vector)
- Android Auto (`com.google.android.projection.gearhead`)
- Waze (`com.waze`)

## Install

1. Download the APK from the [latest release](https://github.com/NightMean/AA-Waze-Phone-Map-Unlock/releases/latest) and install it.
2. Open **LSPosed Manager**, enable **AA Waze Phone Map** with scope set to **Android Auto** (`com.google.android.projection.gearhead`), and reboot.

## Turn It Off Without a Reboot

Open the module's settings from LSPosed Manager and turn off **Waze map on this phone**. Waze is told to check the connection again, and gets Android Auto's real answer. If the Waze map does not change, restart Waze. Turning the module off in LSPosed Manager still needs a reboot.

## Keep Phone Focus (Experimental)

After you touch the car screen in KM Auto, the Waze map on your phone can stop following your car or jump around. Android has only one active screen, and the touch makes the car screen the active one. This option makes Waze on the phone active again after each touch. It is off by default. While it is off, the module only waits in `system_server` for a change of the setting and for the car screen to connect, and only if you added System Framework to its scope.

- About 1 second after the last touch on the car screen, the focus returns to the phone.
- While a keyboard is open on the car screen, the focus stays there. After you close it, or tap a text field without typing, the focus returns after about 4 seconds.
- Nothing happens when Waze is not visible on the phone.

It is not confirmed that lost focus causes these map problems, and the option has not been tested in a car.

1. In **LSPosed Manager**, add **System Framework** to the scope of **AA Waze Phone Map**, then reboot. This is needed once, and again after each update of the module.
2. Open the module's settings from LSPosed Manager and turn on **Keep phone focus**. You can turn it on or off at any time without a reboot.

The LSPosed log shows `Phone focus ready` after the reboot, then `Car display ... connected` and `Returned focus to the phone` when you use KM Auto.

The option calls Android's own window manager and hooks no methods, so it does not overlap with KM Auto's hooks. It needs Android 16 or newer, because older versions do not have all the internal names it uses. They were checked on Android 16 and 17. If a name is missing, the option stops, the settings screen shows a notice, and the LSPosed log shows the reason. The Waze map option still works.

## Build From Source

You need JDK 17 to 22 and Android SDK Platform 36. The included Gradle wrapper downloads the right Gradle version.

1. Set your Android SDK path in `local.properties`:
   ```properties
   sdk.dir=YOUR_ANDROID_SDK_PATH
   ```
2. Build the debug APK (on Windows, use `gradlew.bat`):
   ```bash
   ./gradlew assembleDebug
   ```
3. Install it on your device:
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

Android does not install your own build over a downloaded release, because the signatures differ. Uninstall the other one first. To sign your own release build, see [`keystore.properties.example`](keystore.properties.example).

## Privacy

The app collects no data and has no Internet permission. See the [privacy policy](docs/PRIVACY_POLICY.md).

## Support this project

<p align="center">
  <a href="https://github.com/sponsors/NightMean"><img src="https://raw.githubusercontent.com/NightMean/NightMean/main/assets/sponsors/sponsor-github.png" width="184" height="37" alt="Sponsor NightMean on GitHub"></a>
  <a href="https://www.buymeacoffee.com/nightmean"><img src="https://raw.githubusercontent.com/NightMean/NightMean/main/assets/sponsors/sponsor-buy-me-a-coffee.png" width="132" height="37" alt="Buy me a coffee"></a>
  <a href="https://ko-fi.com/nightmean"><img src="https://raw.githubusercontent.com/NightMean/NightMean/main/assets/sponsors/sponsor-ko-fi.png" width="184" height="37" alt="Support me on Ko-fi"></a>
</p>

## Credits

- [Stashboy/AAPwned](https://github.com/Stashboy/AAPwned) (GPL-3.0): the Waze hook in this module is a Java adaptation of [`AaWazeHook.kt`](https://github.com/Stashboy/AAPwned/blob/main/aa-display/src/main/java/io/github/stashboy/aa/pwned/xposed/hook/aa/AaWazeHook.kt).

## License

Licensed under the [GNU General Public License v3.0](LICENSE).
