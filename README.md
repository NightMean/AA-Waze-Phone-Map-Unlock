<div align="center">
  <h1>AA-Waze-Phone-Map-Unlock</h1>
  <p>Minimal LSPosed module that keeps Waze's map active on your phone while connected to Android Auto.</p>
</div>

<p align="center">
  <img src="https://img.shields.io/badge/Android-12%2B-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 12+">
  <img src="https://img.shields.io/badge/LSPosed-API%2093%2B-blue?style=flat-square" alt="LSPosed API 93+">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-green?style=flat-square" alt="License: MIT"></a>
</p>

## Why This Exists

Full Android Auto mirroring modules hook `LoadedApk`, `Instrumentation`, and display/projection classes inside `gearhead` and `system_server`. When paired with another Zygisk/Pine projection engine (such as KM Auto), those overlapping hooks collide and crash `gearhead` with `SIGABRT`.

By default, this module isolates only the Waze connection-state check:
- Hooks only `com.google.android.apps.auto.components.projectionstate.ProjectionStateProvider.query(...)` inside `com.google.android.projection.gearhead`.
- Returns `CarConnectionState = 0` (`NOT_CONNECTED`) only when `callingPackage == "com.waze"`.
- Leaves `system_server`, `LoadedApk`, `Instrumentation`, and all display/layout classes untouched.

## Keep Phone Focus (Experimental)

With KM Auto, a touch on the car screen takes focus away from the phone. This option gives the focus back to Waze, for cases where the Waze map stops following after such a touch. It is off by default, and nothing runs in `system_server` while it is off.

- About 1 second after the last touch on the car screen, the focus returns to the phone.
- While a keyboard is open on the car screen, the focus stays there. After you close it, or tap a text field without typing, the focus returns after about 4 seconds.
- Nothing happens when Waze is not visible on the phone.

It is not confirmed that lost focus is what stops the map, and the option has not been tested in a car.

1. In **LSPosed Manager**, add **System Framework** to the scope of **AA Waze Phone Map**.
2. Open the module's settings from LSPosed Manager and turn on **Keep phone focus**.
3. Reboot. The LSPosed log shows `Phone focus ready`, then `Car display ... connected` and `Returned focus to the phone` when you use KM Auto.

To undo the change, turn the option off or remove **System Framework** from the scope, then reboot.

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

## Credits

- [Stashboy/AAPwned](https://github.com/Stashboy/AAPwned) — for documenting the `ProjectionStateProvider.query()` interception pattern in [`AaWazeHook.kt`](https://github.com/Stashboy/AAPwned/blob/main/aa-display/src/main/java/io/github/stashboy/aa/pwned/xposed/hook/aa/AaWazeHook.kt).

## Donations

- [GitHub Sponsors](https://github.com/sponsors/NightMean)
- [Buy Me a Coffee](https://buymeacoffee.com/nightmean)
- [Ko-fi](https://ko-fi.com/nightmean)

## License

Licensed under the [MIT License](LICENSE).
