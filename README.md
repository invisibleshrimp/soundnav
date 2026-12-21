<p align="center">
  <img src="art/appicon-smaller.png" alt="Soundnav icon" width="96">
</p>

# Soundnav

Soundnav is a free, open-source Android player for self-hosted music and audiobooks with **28 interface languages** and [extensive customization](#appearance). Connect **Navidrome or another Subsonic-compatible server** for music and **Audiobookshelf** for audiobooks. Then make the app your own, from colors and fonts to the players, Home layout and bottom navigation.

- No accounts, ads, analytics or in-app purchases
- Your media and credentials only go to the servers you configure
- Licensed under [GPL-3.0](LICENSE)

## Screenshots

<p align="center">
  <img src="docs/screenshots/01-home-music.png" alt="Home with liked songs and recently added music" width="200">
  <img src="docs/screenshots/10-player.png" alt="Now playing: full-screen player with artwork, seek bar, skip, speed, sleep timer, shuffle, queue and cast" width="200">
  <img src="docs/screenshots/02-home-audiobooks.png" alt="Home with continue listening for audiobooks" width="200">
  <img src="docs/screenshots/03-search.png" alt="Search with library and genre exploration" width="200">
</p>
<p align="center">
  <img src="docs/screenshots/11-music.png" alt="Music library with filters for playlists, songs, albums and artists" width="200">
  <img src="docs/screenshots/04-audiobooks.png" alt="Audiobooks library grouped by series with progress" width="200">
  <img src="docs/screenshots/05-stats.png" alt="Listening statistics for the last seven days" width="200">
  <img src="docs/screenshots/06-settings.png" alt="Settings overview with search" width="200">
</p>
<p align="center">
  <img src="docs/screenshots/09-appearance-navigation.png" alt="Layout and navigation settings: Home, bottom menu, menus and libraries" width="200">
  <img src="docs/screenshots/07-appearance-theme.png" alt="Appearance: accent color and accent contrast" width="200">
  <img src="docs/screenshots/08-appearance-players.png" alt="Appearance: mini player styles" width="200">
</p>

The screenshots show one possible look. Almost every part of the interface can be customized (see [Appearance](#appearance) below), so your Soundnav can look quite different.

*Albums, songs, artists and books in the screenshots are only there for illustration. Soundnav ships no media: everything you see comes from your own servers.*

## Download

Get the latest signed APK from [Releases](https://github.com/invisibleshrimp/soundnav/releases) and install it on Android 8.0 (API 26) or newer. Each release also lists the APK's SHA-256 checksum.

## Features

- **Music (Navidrome / Subsonic API 1.16.0):** browse and search playlists, songs, albums, artists and genres; like and rate songs (1–5 stars); manage playlists; a queue you can reorder by dragging, with undo; shuffle and repeat; instant mixes of similar songs from a song or artist; optional lyrics that follow the song when timestamps are available, crossfade and online cover fallback. Choose whether tapping a song plays from it, plays it alone or adds it to the end of the queue.
- **Autoplay and radio:** enable Continue with similar music in Settings → Music to extend a finished music queue using your server library. In Music, open the Create menu to start a radio mix from up to five artists.
- **Music exclusions:** Settings → Music → Music exclusions hides selected genres, albums, songs and artists in your Navidrome/Subsonic library. Soundnav skips them in queues, mixes and playlists, including playlists you import. Play an excluded song by selecting it directly in Search. Exclusions are saved on this device for each music server and account.
- **Personal Home mixes:** Forgotten favorites and Discover your favorite genres refresh on Home and can be reordered or hidden under Home layout. The mixes use starred tracks, listening history on this device, and server play counts when available.
- **On-device music:** open On-device music in the Music toolbar (or on Home when Music is hidden). Choose an Android folder to browse and play audio files in it and its subfolders. The app remembers read access to that folder. Use **Unlink folder** to remove the selection and release that access while keeping the files on your device. Playback works with no music server.
- **Sound:** ReplayGain (track, album or automatic, with pre-amp) and a five-band equalizer with presets.
- **Audio recovery:** use More → Restart audio output in the full-screen player to reopen the local audio session while keeping your queue and position.
- **Home-screen widget** with cover, title and playback controls.
- **Audiobooks (Audiobookshelf):** browse, search and filter books, series, collections and authors. Includes per-book speed from 0.5x to 3x, chapters, bookmarks with notes, and Undo after accidental timeline jumps. Set the skip-back and skip-forward intervals separately. Choose a timed sleep timer with fade-out or stop at the current chapter boundary when chapter information is available.
- **Continue on another device:** Soundnav saves your music queue on your Navidrome server (Subsonic play queue). When you open the app on another device, a banner offers to continue the song where you left off. Audiobooks last played on another device are offered the same way, based on Audiobookshelf listening sessions. Turn it off in Settings → Music and Settings → Audiobooks. No Soundnav account is involved: everything stays on your own servers.
- **Progress sync:** Audiobookshelf progress is saved locally first and synced when connected. Listening sessions are reported so ABS stats work. Conflicting changes from other devices can be resolved by choosing the device or server position.
- **Offline:** queue songs, playlists and audiobooks for background download (Wi-Fi/charging constraints, storage limits, cleanup rules, optional next-in-series automation). Downloaded books resume offline after restart. Automatically open the Downloaded library when the device goes offline, separately for music and audiobooks.
- **Home:** liked songs, favorites, recently added/played music and audiobook continue-listening, with encrypted previews that show instantly and refresh per section. Open Home layout from the Home toolbar to reorder sections, choose carousel, grid, or compact list and how many items to show per section, and pin a playlist or audiobook series. Tap Show all for more of a section, or long-press a card for its menu. The optional soft colour backdrop extends behind the Android status bar.
- **Landscape and tablets:** the tabs move to the side, and the full-screen player shows the cover next to the controls.
- **Notifications:** the bell on Home marks new releases from followed artists and authors with an accent dot. Open it to see the same saved alerts as Settings → Notifications. Opening the inbox clears the dot for those alerts.
- **Search history:** Settings → Data & backup controls whether searches are saved and shown.
- **Stats:** local listening history plus Audiobookshelf and Navidrome statistics.
- **Android Auto and Chromecast.**
- **Update check:** optionally looks for a new GitHub release once a day and offers to download it.
- **Playlist import:** in Music, open Create → Import playlist. Choose a SoundNav export or the Spotify playlist JSON from [Download your data](https://support.spotify.com/article/understanding-your-data/). To import a public or unlisted YouTube or YouTube Music playlist, paste its link and provide your own [YouTube Data API v3 key](https://developers.google.com/youtube/data/getting-started). Missing tracks stay in their original positions in SoundNav. The app searches your connected music library when you open the playlist or choose Match missing tracks again.
- **Backup:** export settings, local stats, bookmark notes and followed artists/authors to a JSON file and restore them on another install (no passwords included).
## Appearance

Every customization option is free. Open **Settings → Customization** and use the live previews to tune the app, or try **Randomize appearance** under **Theme & colors** for a fresh combination in one tap.

- **Theme and accent:** light, dark and AMOLED themes; 16 accent colors with selectable contrast color for text and icons on accent backgrounds. The accent can come from the Soundnav palette, current cover, Android system colors (Android 12 or later), or a custom RGB hex color.
- **Mini player:** floating card, attached full-width bar, accent pill, or a joined bar that shares the bottom navigation background. Other styles have their own color mode. Swipe a floating, attached, or pill mini player aside to minimize it into a play button.
- **Full player:** independently choose the cover style and background. Music can use a large-cover layout, and audiobooks can emphasize chapters, remaining time and seek buttons. Choose and reorder shortcuts independently for music and audiobooks in the live preview settings. Other shortcuts are available under More. Set the time display separately for music and audiobooks, with chapter or book time remaining available for audiobooks.
- **Bottom navigation:** pick an icon for each tab, drag tabs into any order, show icons with labels or icons only, choose how the selected tab is highlighted, and choose the bar colour and transparency. Enable Background blur under Layout & navigation → Bottom menu on Android 12 or later. Music, Audiobooks and Stats tabs can be hidden. Choose a startup tab and the default Home filter under Layout & navigation.
- **Home and menus:** reorder or pin Home sections, choose carousels, grids, or compact lists, and control how many items appear. Customize the bottom sheets, search field and filter buttons to match the rest of the app.
- **Library and covers:** optionally remember the view and sort order per content type. Choose separate cover sizes for music and audiobook grids, with a shared library density as the fallback. The genre grid, cover corners and artwork treatment can also be adjusted.
- **Typography, readability and motion:** choose Plus Jakarta Sans, Inter, or Manrope. Adjust text size, high contrast, app animations, the stats chart theme and the now-playing indicator.
- **Appearance profiles:** save your appearance, layouts and behavior settings under a name. Applying a newly saved profile restarts Soundnav to load those settings. Under Theme & colors, pick a profile and a daily start and end time to switch appearance automatically. The JSON backup includes saved profiles and the schedule.

## 28 languages

Choose a language in Settings or follow your Android system language. The interface supports Bulgarian, Croatian, Czech, Danish, Dutch, English, Estonian, Finnish, French, German, Greek, Hindi, Hungarian, Icelandic, Irish, Italian, Latvian, Lithuanian, Maltese, Norwegian Bokmål, Polish, Portuguese, Romanian, Simplified Chinese, Slovak, Slovenian, Spanish and Swedish.

## Getting started

1. Install the APK.
2. Add your Navidrome/Subsonic server (URL, username, password) on first launch.
3. Optionally add Audiobookshelf under Settings → Servers to enable the Audiobooks tab.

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
