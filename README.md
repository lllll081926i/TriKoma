<div align="center">

<img src="docs/branding/png/trikoma_256x256.png" width="104" height="104" alt="TriKoma Logo" />

# TriKoma

**Native 3-in-1 Android manga reader for nHentai, E-Hentai / ExHentai, and JMComic**

**English** | [简体中文](README_zh-CN.md)

[![Release](https://img.shields.io/github/v/release/lllll081926i/TriKoma?style=for-the-badge&color=2563EB)](https://github.com/lllll081926i/TriKoma/releases/latest)
[![Android CI](https://img.shields.io/github/actions/workflow/status/lllll081926i/TriKoma/android.yml?branch=main&style=for-the-badge&label=CI)](https://github.com/lllll081926i/TriKoma/actions/workflows/android.yml)
[![Android](https://img.shields.io/badge/Android-9.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/lllll081926i/TriKoma/releases/latest)
[![Compose](https://img.shields.io/badge/Jetpack_Compose-M3_Expressive-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)

[Download](https://github.com/lllll081926i/TriKoma/releases/latest) · [Preview](#preview) · [Features](#features) · [Build](#build)

</div>

---

## Preview

<div align="center">
<table>
  <tr>
    <td align="center" width="20%">
      <img src="docs/screenshots/drawer.png" alt="Source Drawer" /><br />
      <sub><b>Source Switcher</b></sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/detail.png" alt="Gallery Detail" /><br />
      <sub><b>Gallery &amp; Chapters</b></sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/downloads.png" alt="Downloads" /><br />
      <sub><b>Unified Downloads</b></sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/accounts.png" alt="Account Hub" /><br />
      <sub><b>Account Hub</b></sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/settings.png" alt="Settings" /><br />
      <sub><b>Settings</b></sub>
    </td>
  </tr>
</table>
</div>

---

## Features

- **Material 3 Expressive × Liquid Glass**: Real-time frosted top bars, full-height drawer, draggable bottom navigation island, adaptive Material You theming, and 4 synced grid densities across all sources.
- **Tablets and foldables** — Navigation adapts to the window size. Wide layouts show lists and details side by side. Half-folded readers separate pages and controls. Android manages the refresh rate.
- **Unified Reader**: Shared Webtoon / LTR / RTL modes, auto-next chapter in JMComic webtoon mode, pinch-to-zoom (Telephoto), animated GIF playback, up to 7-page preload, volume-key paging, and immersive auto-hiding glass HUD.
- **Offline & Privacy**: Unified downloads (`All / NH / EH / JM`), chapter batch download, image save & share, PIN + Biometric lock, background privacy screen, calculator icon disguise, and in-app updater with HTTPS mirror fallback & APK signature pre-check.
- **Languages**: English, 简体中文, 繁體中文 (in-app switching).

### Sources

| Source | Auth | Highlights |
| :--- | :--- | :--- |
| **nHentai** | Native login (API v2 + PoW/Turnstile), API Key | Cloud favorites & folders, tag include/exclude filters, random gallery, unified comments |
| **E-Hentai / ExHentai** | Web login / Cookie import | One-tap **E-H ↔ ExH** switch, 10-slot cloud favorites (rename/notes/batch ops/search), toplists, popular, watched, image search, torrents & quota |
| **JMComic** | Native login | Multi-host API/CDN switching, **ID jump**, monthly check-in calendar with history, weekly/rankings/categories, adaptive chapter grid, native image descrambling, cloud library & comments |

---

## Installation

Download from [Releases](https://github.com/lllll081926i/TriKoma/releases/latest):

| APK | Target |
| :--- | :--- |
| `TriKoma_<ver>_arm64-v8a.apk` | 64-bit ARM devices **(Recommended)** |
| `TriKoma_<ver>_armeabi-v7a.apk` | 32-bit ARM devices |
| `TriKoma_<ver>_universal.apk` | All ABIs / emulators |

> Package ID is `com.trikoma.app` (since `v1.2.0`). All official releases share the same signing key (`SHA-256: 71eeaa50...1c31f5ad`) and support direct in-app updates.

---

## Build

Requires **JDK 17** and Android SDK (`compileSdk 37`).

```bash
# Debug APK
./gradlew assemblePost28Debug

# Release APKs (signed via local keystore.properties or CI secrets; falls back to debug key)
./gradlew assemblePost28Release

# Unit tests
./gradlew testPost28DebugUnitTest
```

Release copies for post28 go to `app/build/outputs/apk/release/`. Each variant also has its own `app/build/outputs/apk/<flavor>/<buildType>/` directory. The local-only pre28 build requires manual updates signed with the same key.

Selecting a download folder creates an additional export copy. Removing a local download keeps that copy. Clearing app data or uninstalling the app removes the link to the copy.

---

## Credits

- [maxwai/NClientV3](https://github.com/maxwai/NClientV3) & [Dar9586/NClientV2](https://github.com/Dar9586/NClientV2) — Original nHentai client foundation
- [erosTeam/eros_fe](https://github.com/erosTeam/eros_fe) — E-Hentai / ExHentai protocol & feature reference
- [Dedicatus546/jm-mobile](https://github.com/Dedicatus546/jm-mobile) — JMComic API & descrambling reference
- [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) — Real-time Liquid Glass rendering
- [saket/telephoto](https://github.com/saket/telephoto) — Gesture-zoomable Compose image viewer
