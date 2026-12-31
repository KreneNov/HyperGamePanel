# HyperGamePanel

An LSPosed module that puts your own wallpaper and a cleaner dashboard on the Game Turbo performance panel of Xiaomi HyperOS.

## Features

- **Custom wallpaper:** image, GIF/animated WebP (up to 20 MB) or MP4 video. Videos are cut to the first 15 seconds and their audio track is removed.
- **Crop and zoom** to fit the panel, with up to 5 saved wallpapers.
- **Blur:** 5 levels, from 0 (none) to 4.
- **Three-column dashboard** at the top, center or bottom. The third column shows CPU or memory.
- **Live settings:** changes show the next time you open Game Turbo, with no force-stop.

## Requirements

- Android 12 or newer (API 31+), rooted, with LSPosed
- Module scope: `com.miui.securitycenter`

Verified on Xiaomi 14, HyperOS 4, SecurityCenter `13.8.0-261020.0.1`. The hooks use obfuscated names from that build, so other SecurityCenter versions may not work. If the hooks can't be installed, the original panel stays and the reason is written to the LSPosed log (tag `GTPanel`).

## Install

1. Install the APK from [Releases](https://github.com/KreneNov/HyperGamePanel/releases).
2. Enable the module in LSPosed and keep the suggested scope.
3. Restart SecurityCenter once, or reboot, so that LSPosed loads the module.
4. Open HyperGamePanel, pick a wallpaper, then open Game Turbo.

If the panel doesn't change, allow autostart for HyperGamePanel: SecurityCenter reads the settings from the app.

## Build

Needs JDK 21 and the Android SDK (API 36).

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

For a release build, create `keystore.properties` in the project root. Git ignores this file.

```properties
storeFile=path/to/release.jks
storePassword=...
keyAlias=...
keyPassword=...
```

```sh
./gradlew :app:assembleRelease
```

## Credits

Developed by **Krene (Nguyễn Đăng Khánh)**.

© 2026 Krene. Not affiliated with Xiaomi.
