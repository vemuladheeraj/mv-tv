# MvTV: Android TV compatibility

## What was actually tested

| Target | Result |
|---|---|
| Android TV emulator, API 36, x86_64, 1920 × 1080, software rendering | Tested |
| Physical TVs, Google TV devices, Fire TV, 4K output, API 24–35 | **Not tested** |

## Manifest integration

- `MAIN` + `HOME` + `DEFAULT`: can act as the home app.
- `MAIN` + `LEANBACK_LAUNCHER` with a banner: appears in the TV app row.
- `android.software.leanback` and `android.hardware.touchscreen` both `required="false"`.
- `singleTask`, landscape, `stateNotNeeded`; configuration changes handled by Compose.

## Becoming the default home

MvTV offers the system role request (Android 10+) and opens home settings where they exist. Manufacturers are free to hide both. On the tested emulator, `cmd package set-home-activity` reported success but did not change the Home button; disabling `com.google.android.tvlauncher` did. See the README for the commands and how to undo them.

On a Xiaomi MiTV-MZTU0 (Google TV, Android 14) MvTV could hold the Home role, yet the Home button still opened Google TV. Disabling `com.google.android.apps.tv.launcherx` sent Home to a looping recovery screen instead of MvTV, so the Google launcher was re-enabled. The system setting alone does not make MvTV the Home screen there. The opt-in accessibility service (`HomeRedirectService`) does: with it on, the Home key opened MvTV. It still did after a restart of the TV.

Expect these differences on real hardware:

- Google TV (Chromecast and many 2021+ sets) protects its launcher more strongly.
- Some brands reset the home app after a system update.
- Dedicated remote buttons (Netflix, YouTube) are handled by the firmware, not the launcher.
- Fire TV does not permit replacing its home screen through supported means.

## Curated shortcut packages

| Shortcut | Candidates, in order |
|---|---|
| Netflix | `com.netflix.ninja`, `com.netflix.mediaclient` |
| Prime Video | `com.amazon.amazonvideo.livingroom`, `com.amazon.avod.thirdpartyclient` |
| JioHotstar | `in.startv.hotstar`, `in.startv.hotstar.dplus`, `com.disney.disneyplus` |
| YouTube | `com.google.android.youtube.tv`, `com.google.android.youtube` |
| Play Store | `com.android.vending` |

Only the Play Store was present on the test image, so **the other identifiers are unverified**. If a shortcut says "Not installed" although the app is there, choose it, then **Use an installed app**.

## Known limitations

- Apps with no launcher activity (plug-ins, some sideloaded tools) are not listed.
- Recently opened shows only apps opened from MvTV.
- Grouping is by the category an app declares; there are no custom folders.
- The screensaver runs only while MvTV is on screen.
- No Android TV channels or "watch next" recommendations.
- Only the current user profile's apps are listed.
- English only; most interface text is in code, brand text is in resources.
- Many TVs have no picture picker; use share or `adb push` for wallpapers.
