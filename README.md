<p align="center">
  <img src="art/appicon-smaller.png" alt="Soundnav icon" width="96">
</p>

# Soundnav

Soundnav is an open source Android client for self-hosted music and audiobooks. It connects to a **Navidrome or other Subsonic-compatible** server for music and to **Audiobookshelf** for audiobooks, in one app.

- No accounts, ads, analytics or in-app purchases
- Your media and credentials only go to the servers you configure
- Licensed under [GPL-3.0](LICENSE)

## Download

Get the latest signed APK from [Releases](https://github.com/invisibleshrimp/soundnav/releases) and install it on Android 8.0 (API 26) or newer. Each release also lists the APK's SHA-256 checksum.

## Features

- **Music (Navidrome / Subsonic API 1.16.0):** browse and search playlists, songs, albums, artists and genres; like songs; manage playlists; queue, shuffle and repeat; optional lyrics, crossfade and online cover fallback.
- **Audiobooks (Audiobookshelf):** browse, search and filter books, series, collections and authors; per-book speed, chapters, bookmarks with notes, sleep timer with fade-out, and protection against accidental timeline jumps (with Undo).
- **Progress sync:** Audiobookshelf progress is saved locally first and synced when connected. Listening sessions are reported so ABS stats work. Conflicting changes from other devices can be resolved by choosing the device or server position.
- **Offline:** queue songs, playlists and audiobooks for background download (Wi-Fi/charging constraints, storage limits, cleanup rules, optional next-in-series automation). Downloaded books resume offline after restart.
- **Home:** liked songs, favorites, recently added/played music and audiobook continue-listening, with encrypted previews that show instantly and refresh per section.
- **Stats:** local listening history plus Audiobookshelf and Navidrome statistics.
- **Android Auto and Chromecast.**
- **Backup:** export settings, local stats, bookmark notes and followed artists/authors to a JSON file and restore them on another install (no passwords included).
- **Appearance:** accent colors, light/dark/AMOLED themes, mini player and full player styles, bottom navigation icons/order/labels/opacity, library density, cover corners, motion intensity and stats chart themes.
- **Languages:** English, Swedish and the other Nordic and EU official languages, Simplified Chinese and Hindi.

## Getting started

1. Install the APK.
2. Add your Navidrome/Subsonic server (URL, username, password) on first launch.
3. Optionally add Audiobookshelf under Settings to enable the Audiobooks tab.

Cleartext HTTP is allowed so LAN servers such as `http://192.168.1.10:4533` work. Prefer HTTPS for anything reachable from the internet.

## Building from source

Requirements:

- JDK 17 (newer JDKs such as 25 break the Gradle Kotlin DSL used here)
- Android SDK Platform 35 and Build Tools 35.0.0
- Gradle 8.9 via the included wrapper

```bash
./gradlew assembleDebug          # debug APK, installs next to the release app (se.soundnav.app.debug)
./gradlew testDebugUnitTest      # unit tests
./gradlew assembleRelease        # minified release APK (unsigned unless a keystore is provided)
```

If Gradle cannot find your SDK, create `local.properties` in the repository root with `sdk.dir=/path/to/Android/Sdk`.

### Signed releases

The release workflow in [`.github/workflows/android.yml`](.github/workflows/android.yml) builds and signs the APK when a tag like `v1.1.0` is pushed. It needs these repository secrets:

| Secret | Purpose |
|---|---|
| `KEYSTORE_BASE64` | Base64-encoded signing keystore |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Key alias |
| `KEY_PASSWORD` | Key password |

The tag must match `VERSION_NAME` in [`app/version.properties`](app/version.properties).

## Releasing

1. Bump `VERSION_NAME` and `VERSION_CODE` in `app/version.properties` (`VERSION_CODE` must always increase).
2. Add `changelog_vNNNN_title` / `_body` strings (EN + SV) and prepend them to the changelog list in `SettingsScreen.kt`.
3. Commit, then tag and push: `git tag v1.1.0 && git push origin v1.1.0`.

## Contributing

Issues and pull requests are welcome. Please read [`AGENTS.md`](AGENTS.md) for project conventions (it is written for AI coding assistants but applies to humans too), keep diffs focused, and add strings to every locale (`tools/audit_locale_strings.py` checks coverage).

## Architecture (quick map)

| Area | Location |
|---|---|
| DI / app services | `AppContainer.kt` |
| Playback / Auto / Cast | `playback/SoundnavMusicService.kt` |
| Music API | `data/network/NavidromeRepository.kt` |
| Audiobookshelf API | `data/audiobookshelf/AudiobookshelfRepository.kt` |
| Local prefs / history | `data/local/*` |
| Main chrome / bottom nav | `ui/main/MainScreen.kt` |
| Stats UI | `ui/stats/` |
| Settings UI | `ui/settings/` |

## Privacy

See [`docs/privacy-policy.md`](docs/privacy-policy.md).

## License

Soundnav is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License version 3. See [`LICENSE`](LICENSE). Third-party components are listed in [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md).
