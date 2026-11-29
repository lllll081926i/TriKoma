# NClientV4

An unofficial NHentai Android client, rewritten on **Material Design 3** and **Jetpack Compose**.

> Forked from [maxwai/NClientV3](https://github.com/maxwai/NClientV3), which is itself a fork of the
> original project by [@Dar9586](https://github.com/Dar9586) —
> [NClientV2](https://github.com/Dar9586/NClientV2).

- **Releases:** <https://github.com/lllll081926i/NClientV4/releases>
- **Source:** <https://github.com/lllll081926i/NClientV4>

## What is different from NClientV3

This fork keeps the original API layer and replaces the whole presentation stack. It is a standalone
repository, not a GitHub fork: the upstream history is preserved, so `git fetch upstream` and
`git merge upstream/main` still apply upstream changes.

| Area | NClientV3 | NClientV4 |
| --- | --- | --- |
| UI toolkit | XML layouts, Java Activities/Fragments | Jetpack Compose, Material 3 |
| Navigation | `Intent` + `ViewPager2` | Type-safe Navigation 3 with a serializable route graph |
| State | `AsyncTask`/loaders per screen | `ViewModel` + `StateFlow` |
| Layout | Phone-first | Adaptive shell — phone, foldable, tablet, landscape |
| Favorites | Local database only | Cloud favorites with custom color-coded folders |
| Login | API key only | Native account/password login (API v2 + PoW + Turnstile) |
| Build output | Single universal APK | ABI split APKs + universal APK |

## Features

### Browsing

- Browse the front page, popular, and random feeds
- Search by query, by tag, or with the advanced filter sheet
- Include / exclude / blur tags; hide excluded tags in results
- Tag filter screen with dedicated Tags, Parodies, Characters, and other groups
- Gallery detail with synopsis, tag chips, page grid, and related galleries
- Built-in reader with pinch zoom, scroll types, and a draggable page slider
- Comment thread with posting and per-comment expansion

### Library

- Download galleries with per-gallery page range selection
- Download manager with live progress, pause, resume from the last finished page, and per-entry cancel
- Cloud favorites: mark favorites directly against the API, no local mirror needed
- Custom favorite folders with colors, rename, delete, and folder filtering
- Bookshelf sorting by title, date, page count, artist, group, folder size, and reading progress
- Local library, history, bookmarks, and reading records
- Export downloads to PDF or ZIP; export and restore the local database

### Privacy and account

- PIN lock, optional device-credential / biometric unlock
- Privacy shield overlay that covers the app when it leaves the foreground
- Hide-multitasking preview via `FLAG_SECURE` on Android 12 and below, native Recents blocking on Android 13+
- Disguise the launcher icon behind a calculator icon
- Native account login: password flow with proof-of-work and Turnstile challenge
- API key entry for direct v2 access
- Persistent cookie jar so sessions survive restarts

### Adaptive layout

- Window size class driven navigation rail / bottom bar switching
- Master–detail two-pane layout on tablets and foldables
- Portrait and landscape layouts tuned separately
- Edge-to-edge drawing with proper insets on all screen types

## Install

1. Download the APK that matches your device from the
   [releases page](https://github.com/lllll081926i/NClientV4/releases).
2. Allow installation from unknown sources for your browser or file manager.
3. Open the downloaded APK and install.

### Which APK do I need

| File suffix | Use it when |
| --- | --- |
| `arm64-v8a` | 64-bit ARM device — almost every phone and tablet made after 2017 |
| `armeabi-v7a` | 32-bit ARM device — older or low-end hardware |
| `universal` | You do not know the architecture, or you sideload on many devices |

`pre28` builds target Android 8.0 and 8.1 (API 26–27). Support for those builds is reduced
and they receive fixes later than the main `post28` builds.

## Build from source

### Requirements

- JDK 17
- Android SDK with `compileSdk 37` and platform tools
- Gradle is provided by the wrapper — do not install it separately

### Commands

```bash
# Debug build for the modern variant
./gradlew assemblePost28Debug

# Release build for all ABIs
./gradlew assemblePost28Release

# Legacy variant for Android 8.x
./gradlew assemblePre28Debug
```

Signed release builds read the keystore from `keystore.properties` in the repository root:

```properties
storePassword=...
keyPassword=...
keyAlias=...
storeFile=release.jks
```

This file is git-ignored and overrides the bundled key when present.

### Signing

The repository ships a fixed release key at `release.jks`, and `app/build.gradle.kts` reads it
automatically when `keystore.properties` is absent. Local builds, CI builds, and the APKs published
on the releases page therefore share one certificate:

```text
SHA-256  71eeaa5046966d90d64f82d2633762e70e97c46fa4fdefe6d690bf5b1c31f5ad
SHA-1    11fdebffdbaa896963a8180204611acb429011d8
Alias    nclientv4
```

Consequences:

- A locally built APK can be installed over the published one and vice versa.
- Anyone can rebuild a byte-identical-signature package; this project does not rely on the key for
  authenticity.
- Keep `keystore.properties` out of version control if you swap in your own key.

> Versions up to `v1.0.1` were signed with a throwaway debug key, so upgrading from those builds to
> `v1.0.2` or later requires one uninstall. Every release after `v1.0.2` upgrades in place.

Outputs land in `app/build/outputs/apk/` and are renamed to
`NClientV4_<version>_<abi>[_<variant>].apk`.

## Project layout

```text
app/src/main/java/com/maxwai/nclientv3/
├── api/            NHentai API models, inspectors, parsers
├── async/          downloader, database, exporters, workers
├── components/     application and activity base classes
├── files/          gallery and page file abstractions
├── loginapi/       account login request/response models
├── settings/       preferences, auth store, cloud favorites store
├── ui/
│   ├── browse/     front page and search-backed feeds
│   ├── comments/   comment thread screen
│   ├── components/ shared Compose widgets
│   ├── downloads/  download manager screen
│   ├── favorites/  cloud favorites and folder sheets
│   ├── gallery/    gallery detail screen
│   ├── navigation/ Navigation 3 route graph and transfer cache
│   ├── other/      explore hub, random, bookmarks, history
│   ├── reader/     zoomable reader
│   ├── search/     advanced search
│   ├── settings/   settings and API key screens
│   ├── tags/       tag filter screen
│   └── theme/      Material 3 color, type, and shape
└── utility/        logging and small helpers
```

## Translate

Translations are managed on Crowdin at
[crowdin.com/project/nclientv3](https://crowdin.com/project/nclientv3/invite?h=a094bdfd22d231bbcd92ddb94b5cc4392828343).

If your language is missing, open an issue and it will be added.

## Tech stack

- Kotlin, Jetpack Compose, Material 3
- Compose BOM, Material3 adaptive and window-size-class libraries
- Navigation 3 with `kotlinx.serialization` route keys
- Lifecycle `ViewModel` + `StateFlow`
- OkHttp, Glide, JSoup, PersistentCookieJar
- AndroidX WorkManager, Biometric, SplashScreen

## Contributing

- Run `./gradlew assemblePost28Debug` before opening a pull request and keep the build green.
- Follow the existing package layout; new screens belong in `ui/<feature>/`.
- Keep user-visible strings in `res/values/strings.xml` and `res/values-zh-rCN/strings.xml`.
- Commits follow Conventional Commits (`feat:`, `fix:`, `perf:`, `release:`).

## Credits

- [maxwai](https://github.com/maxwai) — NClientV3, the upstream this fork is based on
- [@Dar9586](https://github.com/Dar9586) — original NClientV2 implementation
- [Inori333](https://github.com/inori-3333) — initial implementation of the new API
- [chayleaf](https://github.com/chayleaf) — Cloudflare bypass
- Translation and bug-fix contributors of NClientV3 — see the upstream
  [contributor list](https://github.com/maxwai/NClientV3#contributors)

## Libraries

- [OkHttp](https://github.com/square/okhttp/blob/master/LICENSE.txt)
- [PersistentCookieJar](https://github.com/franmontiel/PersistentCookieJar/blob/master/LICENSE.txt)
- [JSoup](https://github.com/jhy/jsoup/blob/master/LICENSE)
- [Glide](https://github.com/bumptech/glide/blob/master/LICENSE)
- [AmbilWarna](https://github.com/yukuku/ambilwarna/blob/master/LICENSE)
- [AndroidFastScroll](https://github.com/zhanghai/AndroidFastScroll/blob/master/LICENSE)

## License

```text
Copyright 2024 maxwai

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```
