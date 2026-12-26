<div align="center">
  <img src="docs/images/icon.svg" width="112" height="112" alt="AA Waze Phone Map icon">
  <h1>AA-Waze-Phone-Map-Unlock</h1>
  <p>Keeps the Waze map on your phone while Android Auto is connected. A module for Vector and LSPosed.</p>
</div>

<p align="center">
  <a href="https://github.com/NightMean/AA-Waze-Phone-Map-Unlock/releases/latest"><img src="https://img.shields.io/github/v/release/NightMean/AA-Waze-Phone-Map-Unlock?style=flat-square&label=Release" alt="Latest release"></a>
  <img src="https://img.shields.io/badge/Android-12%2B-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 12+">
  <img src="https://img.shields.io/badge/Vector%20%7C%20LSPosed-API%2093%2B-blue?style=flat-square" alt="Vector or LSPosed, API 93+">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-green?style=flat-square" alt="License: GPL-3.0"></a>
</p>

## What It Does

When Android Auto connects, Waze moves its map to the car screen and hides it on your phone. With this module, you see the map on both.

- **Waze map on this phone:** tells Waze that no car is connected. Other apps still get the real answer.
- **Keep phone focus** (experimental, off by default): keeps the map on your phone centered on your car after you touch the car screen in [KM Auto](https://koalamirror.com).

[How it works](docs/HOW_IT_WORKS.md) explains both options in detail.

## Requirements

- Rooted Android 12+ device (any manufacturer); **Keep phone focus** needs Android 16+
- [Vector](https://github.com/JingMatrix/Vector) or [LSPosed](https://github.com/LSPosed/LSPosed) (API 93+); tested with Vector 2.2
- Android Auto (`com.google.android.projection.gearhead`)
- Waze (`com.waze`)

## Install

1. Download the APK from the [latest release](https://github.com/NightMean/AA-Waze-Phone-Map-Unlock/releases/latest) and install it.
2. In Vector or LSPosed, turn on **AA Waze Phone Map** and select **Android Auto** in its scope.
3. Optional: to use **Keep phone focus**, also select **System Framework**, and turn the option on in the app.
4. Restart the phone.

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
