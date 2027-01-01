<p align="center">
  <img src="docs/readme/banner.svg" width="800" alt="Hearth: A Material 3 Expressive launcher for Android TV" />
</p>

<div align="center">

[![Sponsor Hearth](https://emblem.xdan.cc/s/github/sponsors/XDanfr?palette=green&logo=github&label=Sponsor&font=outfit&theme=light&color=%232A6B52&textColor=%23FFFFFF&labelColor=%23C8F5E0&labelTextColor=%230D261A)](https://github.com/sponsors/XDanfr)
[![Hearth Discord](https://emblem.xdan.cc/s/discord/1525645205720662117?palette=green&logo=discord&label=Discord&font=outfit&theme=dark&color=%23A7F3BD&textColor=%230D2615&labelColor=%231E5B38&labelTextColor=%23D8F8E1)](https://discord.gg/fuxMAVBccK)
[![Download Hearth APK — total downloads](https://emblem.xdan.cc/s/github/downloads/XDanfr/Hearth/total?palette=green&logo=android&label=Downloads&font=outfit&theme=light&color=%232E7D4F&textColor=%23FFFFFF&labelColor=%23C8F3D4&labelTextColor=%230E1D14)](https://github.com/XDanfr/Hearth/releases/latest)
<br>
<a href="https://xdan.cc"><img src="docs/readme/badges/website.svg" alt="XDan website" /></a>
<a href="https://instagram.com/axis.eco"><img src="docs/readme/badges/instagram.svg" alt="Instagram: axis.eco" /></a>

</div>

<p align="center">
  <b>A clean, expressive Material 3 launcher for Android TV.</b><br />
</p>

<p align="center">
  <a href="https://github.com/XDanfr/Hearth/releases/latest"><picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/readme/buttons/download-apk-dark.svg" />
    <img src="docs/readme/buttons/download-apk-light.svg" height="56" alt="Download APK" />
  </picture></a>&nbsp;
</p>

<p align="center">
  <img src="docs/readme/screens/home.png" width="800" alt="Hearth home screen with expanding banner carousel, widgets, and Games shelf" />
</p>

<p align="center">
  <a href="#features">Features</a> ·
  <a href="#getting-started">Getting started</a> ·
  <a href="#screenshots">Screenshots</a> ·
  <a href="#build-from-source">Build from source</a>
</p>

<a id="features"></a>
## <img src="docs/readme/icons/h-features.svg" width="36" height="36" align="absmiddle" alt="" /> Features

### <img src="docs/readme/icons/s-interface.svg" width="28" height="28" align="absmiddle" alt="" /> Interface and themes

<img src="docs/readme/icons/b-palette.svg" width="24" height="24" align="absmiddle" alt="" /> **Material 3 Expressive throughout**, built around Google Sans Flex and tuned for low-end TV hardware

<img src="docs/readme/icons/b-themes.svg" width="24" height="24" align="absmiddle" alt="" /> **Theme customisation**: Dark, AMOLED, Light and System modes, 6 palette styles, 8 accent presets, and optional **Dynamic** colour from the focused app or show (with Aperture-style lightweight accent transitions)

<img src="docs/readme/icons/b-layout.svg" width="24" height="24" align="absmiddle" alt="" /> **Icon → Banner expansion**: focused square app icons smoothly expand into 16:9 TV banners, with options for always-banner or always-icon layouts and configurable card sizes

<img src="docs/readme/icons/b-spotlight.svg" width="24" height="24" align="absmiddle" alt="" /> **Zero clutter**: no button prompts, no top-left logo, and non-exiting Back navigation (closes overlays → focuses top bar → returns to Home Spotlight)

### <img src="docs/readme/icons/s-library.svg" width="28" height="28" align="absmiddle" alt="" /> Home, apps and categories

<img src="docs/readme/icons/b-continue.svg" width="24" height="24" align="absmiddle" alt="" /> **Continue Watching**: reads live Android TV `WatchNextPrograms` directly into the top Spotlight carousel (or moves it down to a shelf if you switch Spotlight to Apps or Off)

<img src="docs/readme/icons/b-shows.svg" width="24" height="24" align="absmiddle" alt="" /> **Separate Games & categories**: automatically separates games into their own shelf and optionally groups apps into Video, Music and Other

<img src="docs/readme/icons/b-menu.svg" width="24" height="24" align="absmiddle" alt="" /> **Direct launch + Hold options**: pressing OK launches immediately; holding OK opens Quick Actions to favourite, pin to Spotlight, reorder, rename, hide, or open App Info

<img src="docs/readme/icons/b-search.svg" width="24" height="24" align="absmiddle" alt="" /> **10-foot Search & shelf ordering**: reorder or hide any shelf, search apps and Watch Next items with an on-screen keyboard

### <img src="docs/readme/icons/s-tv.svg" width="28" height="28" align="absmiddle" alt="" /> Widgets and TV integration

<img src="docs/readme/icons/b-ambient.svg" width="24" height="24" align="absmiddle" alt="" /> **Equal-weight 3×2 Widgets**: live Clock, Open-Meteo Weather, Network, Storage, Memory, and Google TV Profile tiles, plus native Android `AppWidgetHost` support

<img src="docs/readme/icons/b-companion.svg" width="24" height="24" align="absmiddle" alt="" /> **Google TV profile switching**: quick Profile button in the top bar, Widgets tab, and System menu

<img src="docs/readme/icons/b-onboard.svg" width="24" height="24" align="absmiddle" alt="" /> **TV Setup & Home override**: auto-detects Google TV, Android TV / Shield, Fire TV, and Android version, guides Fire TV users to [**Home on Fire**](https://github.com/toolicious/home-on-fire), and includes an optional Accessibility Home override allowlist that preserves Gemini, voice search, profile picker, and the Home-hold quick settings panel

<img src="docs/readme/icons/b-privacy.svg" width="24" height="24" align="absmiddle" alt="" /> **Private and lightweight**: 3.3 MB R8-shrunk APK with zero ads, zero telemetry, and GPU-friendly rendering

<a id="getting-started"></a>
## <img src="docs/readme/icons/h-start.svg" width="36" height="36" align="absmiddle" alt="" /> Getting started

### <img src="docs/readme/icons/s-tv.svg" width="28" height="28" align="absmiddle" alt="" /> Install on Android TV

<p>
  <a href="https://github.com/XDanfr/Hearth/releases/latest"><picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/readme/buttons/download-apk-dark.svg" />
    <img src="docs/readme/buttons/download-apk-light.svg" height="56" alt="Download APK" />
  </picture></a>
</p>

1. Download the latest `.apk` from [**Releases**](https://github.com/XDanfr/Hearth/releases/latest) (or sideload via ADB / Downloader).
2. Open **Hearth** and walk through **TV Setup** to pick your device type and theme (including **Dynamic** colour as an option).
3. To keep **Gemini** and the **Home-hold quick settings panel** on Google TV, enable the **Accessibility Override** option (on Android 13+, allow **restricted settings** *first*). On **Amazon Fire TV**, install [**Home on Fire**](https://github.com/toolicious/home-on-fire) (see below).

> [!TIP]
> **Amazon Fire TV (Fire OS 7 & 8) — Recommended: Home on Fire**
>
> - Fire OS blocks changing the default Home app. Use [**Home on Fire**](https://github.com/toolicious/home-on-fire) — a free, open-source utility built specifically for Fire TV (**no root required**).
> - Uses **Home button redirection** (via Android Accessibility Service) and optional **launch on boot** to open **Hearth** instead of Amazon's stock home screen.
> - On **Fire OS 7**, it handles the system-enforced switch delay; on **Fire OS 8**, transitions are near-instant.
> - Sideload Home on Fire via **Downloader** or **ADB** from `https://github.com/toolicious/home-on-fire`.

> [!IMPORTANT]
> **Android 13+ & Google TV 14 (Restricted Settings)**
>
> - Sideloaded apps must be allowed **restricted settings** *before* enabling **Accessibility Override**, or the TV will immediately flip the toggle back off.
> - Installing an update through the in-app updater can also disable the Accessibility Service again on Android 14.
> - On **Chromecast with Google TV (Android 14)**, the TV **App Info** screen doesn't include an **Allow restricted settings** button (it ends at *Clear cache*). Enable it over ADB instead:
>
> ```bash
> adb shell appops set cc.xdan.materialtv ACCESS_RESTRICTED_SETTINGS allow
> adb shell settings put secure enabled_accessibility_services cc.xdan.materialtv/cc.xdan.materialtv.service.MaterialTvAccessibilityService
> adb shell settings put secure accessibility_enabled 1
> ```

> [!NOTE]
> Hearth runs on Android TV, Google TV, and Fire TV devices with Android 8.0 (API 26) or later.

<a id="screenshots"></a>
## <img src="docs/readme/icons/h-screens.svg" width="36" height="36" align="absmiddle" alt="" /> Screenshots

<table>
  <tr>
    <td width="50%"><img src="docs/readme/screens/home.png" alt="Home screen" /></td>
    <td width="50%"><img src="docs/readme/screens/widgets.png" alt="Widgets screen" /></td>
  </tr>
  <tr>
    <td align="center"><sub><b>Home</b> — Icon → Banner carousel, widgets &amp; Games</sub></td>
    <td align="center"><sub><b>Widgets</b> — Equal-weight 3×2 live grid</sub></td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/readme/screens/apps.png" alt="Apps screen" /></td>
    <td width="50%"><img src="docs/readme/screens/settings.png" alt="Settings screen" /></td>
  </tr>
  <tr>
    <td align="center"><sub><b>Apps</b> — Filterable categories</sub></td>
    <td align="center"><sub><b>Settings</b> — Clean customisation</sub></td>
  </tr>
</table>

<a id="build-from-source"></a>
## <img src="docs/readme/icons/s-code.svg" width="28" height="28" align="absmiddle" alt="" /> Build from source

1. Clone the repository:

   ```bash
   git clone https://github.com/XDanfr/Hearth.git
   ```

2. Open in Android Studio or build from the command line:

   ```bash
   ./gradlew :app:testDebugUnitTest :app:assembleRelease
   ```

3. For a signed release APK, export `HEARTH_KEYSTORE`, `HEARTH_STORE_PASSWORD`, and `HEARTH_KEY_ALIAS` before running `:app:assembleRelease`.
