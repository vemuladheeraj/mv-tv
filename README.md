# MvTV — My Vision TV

**MY VISION. MY ENTERTAINMENT.**
*Your TV. Your Way.*

A cleaner, smarter and more personal TV experience: a lightweight home-screen replacement for Android TV, built with Kotlin and Jetpack Compose for TV.

> The availability of the names "MvTV" and "My Vision TV" as trademarks or Google Play listing names has **not** been checked.

## Install it on your TV

You install MvTV from your computer over adb, using either a ready-made APK or one you build yourself. The computer and the TV need to be on the same network. So far it has been tried on one real TV (Xiaomi MiTV-MZTU0, Google TV, Android 14); other models may behave differently. It needs Android 7.0 or newer.

### 1. Get the APK

Pick one.

**Option A: download it (easiest).** Download `MvTV-1.0.0-release.apk` from the [latest release](https://github.com/vemuladheeraj/mv-tv/releases/latest). The only tool you need is `adb`, part of Google's [SDK Platform-Tools](https://developer.android.com/tools/releases/platform-tools): download and unzip it.

**Option B: build it from the source.** Install [Git](https://git-scm.com/downloads) and [Android Studio](https://developer.android.com/studio). In Android Studio's SDK Manager install **Android SDK Platform 37.0**, **Build-Tools 36.0.0** and **Platform-Tools** (which contains `adb`). Then get the code:

```powershell
git clone https://github.com/vemuladheeraj/mv-tv MvTV
```

```powershell
cd MvTV
```

Open the folder in Android Studio once so that it creates `local.properties` with your SDK location. Then build in Android Studio's terminal.

Windows:

```powershell
.\gradlew.bat :app:assembleRelease
```

macOS or Linux:

```sh
sh gradlew :app:assembleRelease
```

The APK is written to `app/build/outputs/apk/release/app-release.apk`. Building outside Android Studio needs `JAVA_HOME` pointing at JDK 17 or newer.

### 2. Turn on debugging on the TV

Menu names differ between brands. On most Google TV and Android TV sets:

1. **Settings → System → About**, then press OK on **Android TV OS build** seven times to unlock Developer options.
2. In **Settings → System → Developer options**, turn on **Wireless debugging** (or **Network debugging** / **USB debugging** on older sets).

### 3. Connect with adb

`adb` is in the `platform-tools` folder (the one you unzipped, or the one in your Android SDK); add that folder to your `PATH` or run it from there.

With **Wireless debugging**, choose **Pair device with pairing code** on the TV, then use the address and code it shows:

```powershell
adb pair <tv-ip>:<pairing-port>
```

Then connect using the address on the Wireless debugging screen (its port differs from the pairing port):

```powershell
adb connect <tv-ip>:<port>
```

With **Network debugging** on an older TV there is no pairing step:

```powershell
adb connect <tv-ip>:5555
```

Accept the prompt on the TV if one appears, and check that the TV is listed as `device`:

```powershell
adb devices
```

If more than one device is listed, add `-s <device-name>` after `adb` in the commands below.

### 4. Install and open MvTV

If you downloaded the APK, run this in the folder that holds it:

```powershell
adb install -r MvTV-1.0.0-release.apk
```

If you built it yourself:

```powershell
adb install -r app/build/outputs/apk/release/app-release.apk
```

```powershell
adb shell am start -n com.mvtv/.MainActivity
```

### 5. Make the Home button open MvTV

Many TVs, including Google TV sets, keep opening their own home screen. MvTV has an accessibility service for this, off until you switch it on. Open the TV's accessibility settings:

```powershell
adb shell am start -a android.settings.ACCESSIBILITY_SETTINGS
```

With the TV remote, scroll to **Services** at the bottom of the list, choose **MvTV as home screen**, switch **Enable** on and accept the warning. You can also get there from **Settings → Default launcher → Replace the TV's home screen** inside MvTV.

Press **Home**: MvTV should open. The TV's own home screen may flash briefly first.

The service is only told when the Google TV or Android TV home screen opens, and it cannot read what is on screen. No launcher has to be disabled.

### Update, switch back or remove

- **Update:** download the newer APK (or pull the new code and build), then run the install command again. Check that the accessibility switch is still on.
- **Back to the TV's home screen:** switch **MvTV as home screen** off.
- **Remove:**

```powershell
adb uninstall com.mvtv
```

A downloaded APK and one you build are signed with different keys. To switch between them, or to install a build from another computer, remove MvTV first.

### If something goes wrong

| Problem | Try |
|---|---|
| `adb devices` shows nothing or `offline` | Same network? Turn debugging off and on, then connect again (the port can change) |
| `unauthorized` | Accept the debugging prompt on the TV |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | An MvTV signed with another key is installed: uninstall it first |
| Build says SDK location not found | Open the project in Android Studio, or set `ANDROID_HOME` |
| Home still opens the TV's screen | Check the accessibility entry reads **On**. Some TVs may use a home screen MvTV does not watch for |

## Screenshots

Taken on a Xiaomi MiTV-MZTU0 (Google TV, Android 14). App names and logos belong to their owners and appear because those apps are installed on that TV.

![Home screen with favourites and installed apps](docs/images/home.jpg)

| | |
|---|---|
| ![App options panel](docs/images/options.jpg)<br>App options (hold OK) | ![All apps grid](docs/images/allapps.jpg)<br>All apps |
| ![Appearance settings](docs/images/appearance.jpg)<br>Appearance | ![Default launcher settings](docs/images/launcher.jpg)<br>Default launcher, with the home-screen replacement on |

![System dashboard](docs/images/system.jpg)

## What it does

- Cinematic home screen: clock, date, network status, greeting and original vector wallpapers.
- Favourites with five default shortcuts (Netflix, Prime Video, JioHotstar, YouTube, Play Store). They are shortcuts only; no third-party app is bundled. Missing apps show "Not installed" with a Play Store link or "use an installed app".
- Automatic app discovery. Installs, updates and removals appear without a restart.
- All-apps screen with category filters and four sort orders; hide apps; recently opened row.
- Three themes, five accent colours, built-in or your own wallpaper, three card sizes, motion levels.
- Optional in-launcher screensaver, system dashboard, reset to defaults.
- No ads, no analytics, no account, **no internet permission**.

## Other ways to set the home screen

Most people only need step 5 above. These are the alternatives that were tried.

1. In MvTV open **Settings → Default launcher → Use MvTV as home screen**. If the TV offers a chooser, accept it.
2. If nothing happens, the manufacturer does not expose a home-app setting. Try:

```powershell
adb shell cmd package set-home-activity com.mvtv/.MainActivity
```

On the Android TV emulator this command reports success **but the Home button still opens the stock launcher**. The only thing that worked there was disabling the stock launcher:

```powershell
adb shell pm disable-user --user 0 com.google.android.tvlauncher
```

**Do not do this on Google TV without reading this first.** On a Xiaomi MiTV-MZTU0 (Android 14), disabling `com.google.android.apps.tv.launcherx` did not hand Home to MvTV: the TV went to a Google recovery screen (`com.google.android.tungsten.setupwraith`) that kept relaunching. Re-enabling fixed it:

```powershell
adb shell pm enable com.google.android.apps.tv.launcherx
```

Before trying it on any real TV:

- Install MvTV first and confirm it opens.
- Keep adb access working, so you can undo it:

```powershell
adb shell pm enable com.google.android.tvlauncher
```

- The stock launcher's package name differs by device (Google TV is usually `com.google.android.apps.tv.launcherx`). Disabling it can affect the Home button, recommendations or voice features, and some manufacturers block it.

To go back, re-enable the stock launcher and uninstall MvTV.

## Remote control

| Key | Action |
|---|---|
| D-pad | Move |
| OK | Open |
| Hold OK, or Menu | Options: favourite, move, hide, app info / uninstall |
| Back | Close panel or screen; on home, return to the first favourite |
| Home | Return to MvTV; pressed again, go to the first favourite |

## Your own wallpaper

Use **Settings → Appearance → Choose a picture** where the TV has a picker, share an image to MvTV from a file manager, or copy one over:

```powershell
adb push picture.jpg /sdcard/Android/data/com.mvtv/files/wallpapers/
```

## Build details

| | |
|---|---|
| Android | 7.0 (API 24) or newer; targets API 36 |
| To build | JDK 17+ (built with 21), Android SDK platform 37.0, build-tools 36.0.0 |
| Toolchain | Gradle 9.9.4 (wrapper), Android Gradle Plugin 9.5.3, Kotlin 2.4.21 |

`:app:assembleDebug` builds an unminified debug APK. The release build is minified and **signed with the debug key**; add your own signing config before distributing an APK.

The application id is `com.mvtv`. Android treats a changed id as a different app, so keep it the same once others have installed it.

## Documentation

- [Architecture](docs/ARCHITECTURE.md)
- [Design system](docs/DESIGN_SYSTEM.md)
- [Android TV compatibility and limitations](docs/ANDROID_TV_COMPATIBILITY.md)
- [Performance](docs/PERFORMANCE.md)
- [Testing](docs/TESTING.md)

## License

[MIT](LICENSE). Third-party app names and logos shown in the screenshots belong to their owners and are not covered by this license.
