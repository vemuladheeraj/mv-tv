# MvTV architecture

One Gradle module (`app`), layered by package. Splitting into modules would add build configuration without isolating anything at this size.

```
com/mvtv/
  domain/    pure Kotlin: models, favourites, sorting, settings transitions, focus rules
  data/      AppRepository (app catalogue), SettingsRepository (DataStore)
  platform/  PackageManager, LauncherApps, intents, artwork, wallpapers, network, time
  ui/        Compose for TV: theme, components, home, apps, settings, screensaver
```

`domain` has no Android imports. `ui` reaches the platform through the ViewModel and the container.

## Data flow

```
LauncherApps.Callback ─► AppRepository.apps ─┐
                                             ├─► LauncherViewModel.state ─► Compose
DataStore ─► SettingsRepository.settings ────┘
user action ─► pure function on LauncherSettings ─► DataStore
```

## Application discovery

`AndroidPackageSource` asks `PackageManager` for activities in `CATEGORY_LEANBACK_LAUNCHER`, then `CATEGORY_LAUNCHER`, and keeps one entry per package, preferring the TV activity. Phone-only apps are marked "Mobile" and can be switched off.

Changes arrive through `LauncherApps.Callback`; only the affected package is re-queried. The callback is registered before the first scan so an install during the scan is not missed. Events for packages, not polling, and no manifest broadcast receiver or service.

## Package visibility (Android 11+)

The manifest `<queries>` element declares the two launcher intents, `market:` links and image picking. That makes every launchable app visible without `QUERY_ALL_PACKAGES`, which Google Play restricts.

## Favourites

A favourite is `shortcut:<id>` or `app:<package>`. A curated shortcut tries the user's linked package first, then its candidate list. Uninstalled favourites stay stored and return after reinstall. See `domain/Favourites.kt`.

## Focus

`ui/components/FocusMemory.kt` remembers the focused key per screen. A screen restores it when it appears, when a panel or screensaver closes, and when the focused card is removed (using the neighbour, `domain/FocusRestoration.kt`). Android can focus the first button on its own while a screen is composing, so the target is read before waiting for frames.

## Decisions

| Decision | Reason |
|---|---|
| Hand-wired `AppContainer`, no Hilt | A handful of objects with one lifetime |
| No navigation library | Three screens held as one saved enum |
| No image library | Artwork comes from `PackageManager`; one optional local wallpaper |
| Side panel in the same window, not a `Dialog` | One key dispatch path, so idle detection and focus behave the same |
| In-app screensaver, not a `DreamService` | Works without the TV exposing screensaver settings, holds no wake lock |
| Recents from our own launches only | System usage history needs special access the user would have to grant |
| Compose BOM 2026.09.00 | 2026.12.00 requires compile SDK 37.1, which was not installed |
| `minSdk` 24 | Current Compose and DataStore releases require it |

## Permissions

| Permission | Why |
|---|---|
| `ACCESS_NETWORK_STATE` | Show Wi-Fi / Ethernet / offline. Normal permission, granted at install |

The manifest merger also adds an app-private permission from AndroidX for internal broadcast receivers. There is no internet, storage, usage-access or package-deletion permission: uninstalling goes through the system's app page.

`platform/HomeRedirectService` is an accessibility service that stays off until the user enables it. It requests no uses-permission (the system binds it with `BIND_ACCESSIBILITY_SERVICE`), sets `canRetrieveWindowContent="false"`, receives events only from the stock TV launchers, and starts MvTV when their home screen appears. Google Play restricts accessibility services used for other than accessibility purposes, so check that policy before publishing with it.
