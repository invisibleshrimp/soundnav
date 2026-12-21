# Soundnav Privacy Policy

**Last updated:** 21 December 2026
**App:** Soundnav (`se.soundnav.app`)
**Contact:** open an issue at <https://github.com/invisibleshrimp/soundnav/issues>

This policy describes how Soundnav handles information when you use the Android app.

## Summary

Soundnav is an open source client for **self-hosted** music (Navidrome / Subsonic-compatible) and audiobooks (Audiobookshelf). Your media stays on **your** servers. Soundnav has no account system, no backend of its own, no ads, no analytics and no in-app purchases.

## Information stored on your device

| Data | Purpose | Storage |
|---|---|---|
| Server URL, username, and password (music / audiobooks) | Sign in to your servers | Encrypted SharedPreferences when Android cryptography is available; otherwise app-private preferences |
| Audiobookshelf session token | Stay signed in to Audiobookshelf | Same as above |
| Playback progress, downloads, local listening stats, search history, UI preferences | App features | App-private storage on the device |

Credentials are **excluded from Android Auto Backup / cloud backup** where the app controls backup rules.

You can clear local search history and related local data from **Settings → Data**.

**Settings → Data → Backup** can export settings, appearance, local listening stats, bookmark notes, followed artists/authors and saved notifications to a JSON file at a location you choose, and restore them later. The file never contains server passwords or tokens, and Soundnav does not upload it anywhere.

## Network traffic

### Your servers

When you add a Navidrome/Subsonic or Audiobookshelf server, Soundnav connects to the URLs **you** configure. That may include:

- HTTPS on the public internet, or
- **Cleartext HTTP** on a local / trusted network (for example `http://192.168.x.x`), which the app allows so self-hosted LAN servers work.

Credentials and media requests go to **your** infrastructure. Music playback may report plays (scrobble) to your Navidrome / Subsonic server. Lyrics may be requested from your music server when that source is selected.

To let you continue on another device, Soundnav saves your music play queue (track IDs, current track and position) on your Navidrome / Subsonic server, labelled with this device's name and a random per-install ID. It also reads the latest queue and the latest Audiobookshelf listening session. Audiobookshelf sessions include the same random ID and the device manufacturer and model. Other apps signed in to the same server account can see the saved queue. Turn off queue saving under **Settings → Music** and the audiobook offer under **Settings → Audiobooks**.

### External playlist imports

Spotify JSON is read on your device. For YouTube and YouTube Music links, SoundNav sends the playlist ID and the API key you provide to YouTube Data API over HTTPS. SoundNav reads playlist metadata for matching and displays unmatched YouTube titles while that data is available. The saved playlist contains references to your server tracks and, for missing YouTube tracks, references used to look them up again. YouTube metadata is fetched again when needed. The API key is stored in encrypted app preferences where available and is excluded from SoundNav exports and Android backups. You can erase the saved key by clearing it in the import dialog and choosing Save with the link field empty. Deleting the imported playlist clears the saved references in SoundNav.

[YouTube Terms of Service](https://www.youtube.com/t/terms) and the [Google Privacy Policy](https://policies.google.com/privacy) apply when you use YouTube imports.

### Optional missing-series lookups

If you enable **missing books in a series** and choose catalog sources, Soundnav may contact the third-party catalog services you select (for example Hardcover, Goodreads, Open Library, or Google Books) to look up known titles in a series. These lookups are optional and controlled in Audiobooks settings.

### Chromecast and Android Auto

Casting and Android Auto use Google / device platform components. Media URLs are served from **your** configured server (subject to Cast/network reachability). Platform privacy policies apply to Cast and Auto.

### Cover fallback (optional)

If you enable fetching missing music covers online, Soundnav may request artwork from MusicBrainz / Cover Art Archive for titles that have **no** server artwork. Existing server artwork is not replaced.

### Followed-artist new releases (optional)

If you follow artists and leave notifications enabled, Soundnav may periodically query MusicBrainz for recent release groups by those artists (artist name / MusicBrainz ID only — not your server credentials).

### Followed-author new releases (optional)

If you follow audiobook authors and leave notifications enabled, Soundnav may periodically query Open Library for recent works by those authors (author name / Open Library ID only — not your Audiobookshelf credentials).

### Update check (optional, on by default)

At most once a day, and when you tap **Check for updates now**, Soundnav requests the latest release information from the public GitHub API (`api.github.com/repos/invisibleshrimp/soundnav/releases/latest`). The request contains only a User-Agent with the app version; no account, library or device data is sent. GitHub's privacy policy applies to that request. Turn it off in **Settings → App Settings → Updates**. Downloading an update opens the APK link in your browser.

### Online lyrics (optional)

If you enable lyrics and choose the **Online** source, Soundnav may request plain lyrics from [LRCLIB](https://lrclib.net/). Requests include artist name, track title, and optionally duration — not your server credentials. Choosing the **Server** source uses only your music server.

## What Soundnav does not do

- No advertising
- No analytics or crash-reporting SDKs
- No sale or sharing of personal data
- No in-app purchases

## Changes

This policy may be updated when the app's data practices change. The "Last updated" date at the top will change accordingly, and the history is visible in the repository.
