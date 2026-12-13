# Testing MvTV

## Before running device tests

`connectedDebugAndroidTest` runs on **every connected device**, resets MvTV's settings and
uninstalls the app when it finishes. If a real TV is connected over adb, pick the emulator first:

```powershell
$env:ANDROID_SERIAL = "emulator-5554"
```

## Commands

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat connectedDebugAndroidTest
.\gradlew.bat lintDebug
```

The remote-navigation tests assume a TV emulator image without Netflix installed, and refer to
the first two installed apps by name. Expect failures on a real TV.

## Latest automated results

Run on the Android TV API 36 x86_64 emulator, after the MvTV rename:

| Suite | Result |
|---|---|
| Unit tests (domain, data, platform) | 32 passed |
| Remote-navigation UI tests | 8 passed |
| Lint | 0 errors, 12 warnings, 2 hints |

The tests were not re-run for the final rebuild that was installed on the TV.

## Checked by hand on the emulator

- D-pad movement, row ends, Back and Home focus restoration
- Missing-app panel and the Play Store hand-off
- App options (long-press OK and Menu), reordering, persistence across reinstall
- All apps, all Settings sections, theme switching, recent apps
- Install and uninstall of another app picked up without restarting MvTV
- Screensaver after the idle timeout; the key that wakes it is swallowed
- A wallpaper copied with adb is listed, selectable and drawn on Home

## Checked on a physical TV

Xiaomi MiTV-MZTU0, Google TV, Android 14 (API 34), 3840 x 2160 panel, release APK:

- Installs and opens
- Netflix, Prime Video, JioHotstar, YouTube and Play Store shortcuts all found their installed apps
- D-pad from Home to Settings, and down to the System page
- MvTV name, version and tagline on the System page
- MvTV holds the Home role, but the Home button still opens Google TV
- Disabling Google TV's launcher sends Home to a looping recovery screen; re-enabling it restores Google TV

The "MvTV as home screen" accessibility service was added after these checks and has no automated tests. With it switched on (Settings → Accessibility, listed under Services at the bottom), the Home key sent over adb opened MvTV from TV Settings, from YouTube and from MvTV itself, within 3 seconds. After a TV restart, pressing Home still opened MvTV (checked by hand on the TV).

The package id was changed to `com.mvtv` after the checks above. The `com.mvtv` release APK was installed on the same TV without running the automated tests; with the accessibility service on, the Home key sent over adb opened it from TV Settings and from YouTube.

## Not tested

- MvTV as the default launcher on any physical TV other than the one above
- The MvTV banner in the Google TV app list, and the screensaver brand text
- Android 7 to 13 (API 24 to 33) and Android 15
- Importing a wallpaper through the system picker or "Share to MvTV"
- The Home role request dialog
- Frame timing (the emulator renders in software)
