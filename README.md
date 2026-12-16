# AA-Waze-Phone-Map-Unlock

Minimal standalone LSPosed module that keeps Waze's map active on your phone while connected to Android Auto, without hooking Android Auto's display, layout, or projection lifecycle.

## Why This Exists

Full Android Auto mirroring modules (such as AAPwned) hook `LoadedApk`, `Instrumentation`, and display/projection classes inside `gearhead` and `system_server`. When used alongside another Zygisk/Pine projection engine (such as KM Auto / `mirrorengine`), those overlapping hooks collide and crash `gearhead` with `SIGABRT`.

This module extracts only the Waze connection-state hook (inspired by [`AaWazeHook.kt`](https://github.com/Stashboy/AAPwned/blob/main/aa-display/src/main/java/io/github/stashboy/aa/pwned/xposed/hook/aa/AaWazeHook.kt) in Stashboy/AAPwned):
- Hooks **only** `com.google.android.apps.auto.components.projectionstate.ProjectionStateProvider.query(...)` inside `com.google.android.projection.gearhead`.
- Returns `CarConnectionState = 0` (`NOT_CONNECTED`) **only** when `callingPackage == "com.waze"`.
- Does not hook `system_server`, `LoadedApk`, `Instrumentation`, or any display/layout classes.

## Compatibility

- **Works globally across rooted Android 12+ phones** (nothing device-specific).
- Requires **LSPosed** (API 93+), **Android Auto** (`com.google.android.projection.gearhead`), and **Waze** (`com.waze`).
- Safe to run alongside **KM Auto** (`mirrorengine`) and other `gearhead` modules.

## Build & Install

1. Point `local.properties` to your Android SDK (`sdk.dir=...`).
2. Build the debug APK:
   ```shell
   gradle --no-daemon assembleDebug
   ```
3. Install onto your phone:
   ```shell
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
4. In **LSPosed Manager**, enable **AA Waze Phone Map** with scope set to **Android Auto** (`com.google.android.projection.gearhead`), then reboot.
