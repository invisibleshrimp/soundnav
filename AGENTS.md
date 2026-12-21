# AGENTS.md — guidance for AI coding assistants

This file helps Cursor, GitHub Copilot, Codex, and similar tools continue work on Soundnav without rediscovering project conventions.

Human-oriented product/build docs live in [`README.md`](README.md). Prefer this file for implementation rules.

## What Soundnav is

Android music + audiobook client (`se.soundnav.app`) for:

- **Navidrome / Subsonic** (music)
- **Audiobookshelf** (audiobooks)

Jetpack Compose UI, Media3 playback service, SharedPreferences-backed local stores (no Room yet).

## Before changing code

1. Read `README.md` for build, versioning, and CI.
2. Match existing Kotlin/Compose style in the touched package.
3. Prefer small, focused diffs — no drive-by refactors or unrelated files.
4. Do **not** commit unless the user asks. Do **not** push unless asked.
5. Ignore local junk: `.gradle*`, `.jdk17/`, `tools/__pycache__/`, unsigned art dumps.
6. Commit with the repository's configured git identity. Do not add `Co-Authored-By` or other AI attribution lines to commit messages.
7. This repository is public: never commit internal hostnames, IP addresses, local paths, personal emails or secrets.

## Build

- JDK **17** required (system JDK 25+ breaks the Kotlin DSL used here).
- Useful tasks:
  - `./gradlew assembleDebug`
  - `./gradlew testDebugUnitTest`
  - `./gradlew :app:compileDebugKotlin` (fast compile check)
- There are no product flavors and no in-app purchases. All features are free; do not add billing, ads or analytics.
- Version: edit `app/version.properties` (`VERSION_NAME` + `VERSION_CODE`).

## Architecture map

| Concern | Start here |
|---|---|
| App wiring / stores | `app/src/main/java/se/soundnav/app/AppContainer.kt` |
| Playback, Auto, Cast, ABS session sync | `.../playback/SoundnavMusicService.kt` |
| Music networking | `.../data/network/NavidromeRepository.kt` |
| Audiobookshelf networking | `.../data/audiobookshelf/AudiobookshelfRepository.kt` |
| Local prefs / listening history | `.../data/local/` |
| Bottom nav + main host | `.../ui/main/MainScreen.kt` |
| Stats tab | `.../ui/stats/` |
| Settings | `.../ui/settings/` |
| List bottom inset | `LocalMiniPlayerOverlap` in `.../ui/player/MiniPlayerInsets.kt` |

`AppContainer` is the composition root. New stores belong there.

## Important product rules

### Bottom chrome padding

Screens with scrolling content under the bottom bar / mini-player must use:

```kotlin
val miniPlayerOverlap = LocalMiniPlayerOverlap.current
// contentPadding bottom = base + miniPlayerOverlap
```

Do not rely on Scaffold `innerPadding` alone — the bar is overlaid in `MainScreen`.

From 600 dp screen width the tabs move to `SoundnavSideBar` and `showBottomBar` is false. The full-screen player puts the cover beside the controls when the screen is wider than it is tall.

### Counts

Use the `songs_count`, `albums_count` and `books_count` plurals through `songsCountLabel`, `albumsCountLabel` and `booksCountLabel` (`ui/common/CountLabels.kt`), never a plain `%d songs` string.

### Queue undo

Removed queue tracks are restored with `PlaybackCommands.restoreQueueItemIntent`. Do not add tracks through the `MediaController`: that runs `onAddMediaItems`, which replaces the service's internal queue.

### Audiobookshelf listening stats

ABS `/api/me/listening-stats` **days/today** come from **playback sessions**, not from `PATCH /api/me/progress`.

When playing audiobooks, Soundnav must:

1. `POST /api/items/{id}/play` → open session
2. Periodically `POST /api/session/{id}/sync` with incremental `timeListened`
3. `POST /api/session/{id}/close` on pause/stop

Progress PATCH alone will not update the Stats day chart.

### Soundnav local stats

`LocalListeningStatsStore` records device-owned listening (music + audiobooks; ready for future local files). Stats settings can enable Soundnav, ABS, and/or Navidrome independently.

### Settings structure

The settings hub (in `MainScreen`) groups pages as **Accounts** (Servers), **Listening** (Music, Audiobooks, Sleep timer, Downloads), **Customization** (Theme & colors, Players, Layout & navigation), **General** (App, Notifications, Stats, Data & backup) and **About** (changelog, privacy policy, data safety). A search field at the top filters `settingsSearchEntries` in `ui/settings/SettingsSearch.kt`; add new settings there so they can be found.

- Server connections (Navidrome, Audiobookshelf, ABS library, Cast URL) live only on the Servers page.
- Layout & navigation is only a list of sub-pages (`parent` = Layout): Common (`LayoutCommon`: show-tab toggles, startup tab, soft colour backdrop, filter buttons, search field), Home layout (`HomeLayout`: default Home filter + sections; the only way to edit Home, there is no edit button in the Home top bar), Bottom menu (`BottomNavLayout`), Menus (`MenuLayout`: look of every `BottomMenuSheet`/`ItemActionRow`, driven by the `menu*` fields in `AppearanceOptions`, with a live preview), Library look (`LibraryLayout`: shared density, corners, artwork), Music layout and Audiobook layout. Put new layout settings on the matching sub-page.
- Settings that belong to one feature live on that feature's page, not under Layout: the Stats chart theme is on the Stats page. Music and Audiobooks pages are split into Playback (and Sound) and Library sections.
- The hub has no server status card; connection status is shown on the Servers page.
- The soft colour backdrop (`homeColorBackdrop` + `homeBackdropStyle`) is drawn behind every bottom-menu tab, not only Home.
- Settings pages hold settings. Content such as the download queue/downloaded items (`DownloadManager`) and saved alerts (`NotificationHistory`) are sub-pages opened from a row; `SettingsCategory.parent` controls where back goes.
- Each setting appears on exactly one page — do not duplicate controls across pages.
- Look: borderless 24 dp cards on the (warm, in light theme) background, faint inset dividers, sentence-case group labels, outlined icons, subtitles wrap to two lines instead of ellipsizing, external links show an open-in-new icon instead of a chevron.
- Design (see `ui/settings/SettingsDesign.kt`): hub rows start with a full-height coloured `SettingsColorStrip` (white icon) flush with the card's left edge and optional `SettingsBadge`s; sub-page rows have no icons and a 56 dp minimum height. A `SettingsDropdown` inside a `SettingsFieldBlock` automatically becomes a value-on-the-right row that opens a bottom sheet. Destructive actions are `SettingsClickRow(destructive = true)` with a confirmation dialog. Use `SettingsEmptyState` for empty pages.

## Localization

- Base: `app/src/main/res/values/strings.xml`
- Locales: `values-*/strings.xml`
- After adding UI strings:
  1. Add EN keys
  2. Add SV
  3. Fill other locales (same keys)
  4. Escape `'` as `\'` (French/Italian/etc. break aapt otherwise)
  5. Keep `%1$s` / `%1$d` placeholders
- Changelog strings (`changelog_*`) may stay EN (+ SV). Other locales can fall back to English for changelog only.
- Re-audit with a key-diff against `values/strings.xml` before release.

## Changelog / release checklist

When shipping a meaningful release:

1. Bump `app/version.properties` (`VERSION_NAME` + monotonically increasing `VERSION_CODE`)
2. Add `changelog_vNNNN_title` + `_body` in EN and SV (`NNNN` = version digits, e.g. 1.1.0 → `v1100`)
3. Prepend the pair to the changelog `entries` list in `SettingsScreen.kt`
4. Confirm non-changelog i18n completeness (`python3 tools/audit_locale_strings.py`)
5. Commit only when the user asks; push only when asked
6. Release by pushing a `vX.Y.Z` tag matching `VERSION_NAME`; GitHub Actions builds and publishes the signed APK
7. Maintainer agents: when a commit on `main` bumps `VERSION_NAME` and CI for that commit passes, create the annotated tag `vX.Y.Z` on that commit and push it without asking. Never tag a red build, never move or reuse an existing tag, and never tag without a version bump.

## Testing expectations

- Prefer compiling the touched surface (`compileDebugKotlin`) after non-trivial Kotlin/resource changes.
- Manual: Stats tab padding, ABS day chart after audiobook play/pause, Soundnav hour chart after local listening, settings tab toggles order.

## Do not

- Write exploits, malware, or attack tooling.
- Commit secrets (`.env`, keystores, tokens).
- Rewrite large unrelated areas “while here.”
- Add Room/DataStore unless explicitly requested — prefer existing SharedPreferences store patterns.
