# MvTV design system

**MY VISION. MY ENTERTAINMENT.** — *Your TV. Your Way.*

Calm, cinematic and quiet: content first, one focus treatment, no decoration that does not help you choose.

## Brand

| Item | Value |
|---|---|
| Product name | MvTV |
| Full name | My Vision TV |
| Brand statement | My vision. My entertainment. |
| Tagline | Your TV. Your Way. |
| Description | A cleaner, smarter and more personal TV experience. |
| Wordmark | "MvTV" in ivory `#F2EBDD` on `#0B0E17`, round-capped strokes (`drawable/banner.xml`) |
| Icon | "Mv" monogram (`drawable/ic_mark.xml`) |

Strings live in `res/values/strings.xml`. The statement appears on the screensaver; name and tagline on the System page.

## Colour (`ui/theme/Theme.kt`)

| Token | Midnight (default) | Onyx | Linen (light) |
|---|---|---|---|
| background | `#07090F` | `#000000` | `#F1EDE5` |
| surface | `#141925` | `#151515` | `#FFFDF8` |
| surfaceHigh | `#212839` | `#242424` | `#E4DED2` |
| text | `#F4F5F8` | `#F5F5F5` | `#17150F` |
| textMuted | `#A7AEBE` | `#A8A8A8` | `#565145` |

Accents: Ivory, Sky, Amber, Rose, Mint, each with a darker variant for Linen. A unit test checks contrast for every theme and accent pair. The screensaver is always dark.

## Type (system sans)

| Style | Size / line | Use |
|---|---|---|
| displayLarge | 54 / 62 light | Hero title, screensaver clock |
| headlineMedium | 28 / 36 | Screen and panel titles |
| titleLarge | 20 / 28 | Clock |
| titleMedium | 16 / 22 | Rows |
| bodyLarge, bodyMedium | 16 / 24, 14 / 20 | Messages, hints |
| labelLarge, labelMedium | 14 / 20, 12 / 16 | Section names, card captions |

## Layout

Authored on a 960 × 540 dp canvas (1080p at xhdpi; 4K scales the same dp values). Safe margins 48 dp horizontal, 27 dp vertical. Spacing: 4, 8, 16, 24, 32. Radius: 10 dp cards, full pill buttons.

Cards are 16:9: compact 132 × 74, standard 156 × 88, large 196 × 110 dp.

## Components

| Component | File |
|---|---|
| `FocusCard`, `AppCard`, `MissingCard` | `ui/components/AppCard.kt` |
| `PillButton`, `ListRow` | `ui/components/Controls.kt` |
| `SidePanel` | `ui/components/Overlay.kt` |
| `WallpaperLayer` | `ui/components/Wallpaper.kt` |

## Focus states

| Element | Focused |
|---|---|
| Card | scale 1.08, 2 dp accent ring, soft glow, brighter caption |
| Button | accent fill, scale 1.08 |
| Row | accent fill, 1 dp ring, no scale |

## Motion

| Level | Focus scale | Background cross-fade |
|---|---|---|
| Full | 1.08 | 700 ms |
| Reduced | 1.03 | 350 ms |
| Off | 1.0 | none |

Easing `cubic-bezier(0.2, 0, 0, 1)`.

## Wallpapers

Horizon, Aurora, Ember, Tide and Plain are drawn as vectors, so they use no bitmap memory. A scrim keeps text readable over any image. A focused app tints the background with its artwork's average colour.
