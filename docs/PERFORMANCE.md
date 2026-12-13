# MvTV performance

## Measurements

Release build (R8) on the Android TV emulator, API 36 x86_64, software GPU, 1080p, on a Windows 11 PC, December 2026. Measured just before the MvTV rename, which changed names and vector art only. **These are not real-TV numbers.**

| Measure | Result | How |
|---|---|---|
| Release APK size | about 1.2 MB | file size |
| Cold start, 8 runs | 293, 305, 321, 334, 518, 665, 987, 1200 ms; median about 430 ms | `am start -W` after `am force-stop` |
| Memory, home screen after some navigation | 29 MB total PSS (156 MB RSS) | `dumpsys meminfo` |
| CPU while idle on home | 0.0% in a single `top` sample | `top -n 1` |

The spread in start times reflects the emulator. No baseline profile is included.

**Frame timing is not measured.** `gfxinfo` reported most frames as janky, but with a software renderer that says nothing about a TV's GPU. Check scrolling and focus animation on real hardware:

```powershell
adb shell dumpsys gfxinfo com.mvtv
```

## How the app stays light

- No service, scheduled job, polling loop, image library or network code.
- Time comes from the system's minute broadcast; network and package changes from callbacks. The clock and network listeners exist only while their UI is on screen.
- Artwork is decoded off the main thread, at most three at once, at most 384 × 216, into a 16 MB cache emptied when the launcher is hidden.
- Built-in wallpapers are vector drawings. A custom image is downscaled and decoded as RGB 565.
- The catalogue is scanned once, then updated per package.
- The idle timer is a single pending delay, restarted by key presses, active only while resumed.
