# Third-party notices

Soundnav is licensed under the GNU General Public License v3.0 (see [`LICENSE`](LICENSE)).
It bundles or depends on the following third-party material, which keeps its own license.

## Bundled assets

| Asset | Location | License |
|---|---|---|
| Plus Jakarta Sans (Tokotype) | `app/src/main/res/font/plus_jakarta_sans_*.ttf` | [SIL Open Font License 1.1](https://github.com/tokotype/PlusJakartaSans/blob/master/OFL.txt) |
| Inter (The Inter Project Authors) | `app/src/main/res/font/inter_variable.ttf` | [SIL Open Font License 1.1](https://github.com/google/fonts/blob/main/ofl/inter/OFL.txt) |
| Manrope (The Manrope Project Authors) | `app/src/main/res/font/manrope_variable.ttf` | [SIL Open Font License 1.1](https://github.com/google/fonts/blob/main/ofl/manrope/OFL.txt) |

## Libraries (Gradle dependencies)

| Library | License |
|---|---|
| AndroidX (Core, AppCompat, Activity, Lifecycle, Navigation, Compose, Media3, MediaRouter, Palette, Security Crypto, WorkManager) | Apache-2.0 |
| Retrofit | Apache-2.0 |
| kotlinx.serialization, kotlinx.coroutines | Apache-2.0 |
| Coil | Apache-2.0 |
| Google Play services Cast framework | [Android Software Development Kit License](https://developer.android.com/studio/terms) (proprietary, used for Chromecast support) |

Exact versions are listed in [`gradle/libs.versions.toml`](gradle/libs.versions.toml) and [`app/build.gradle.kts`](app/build.gradle.kts).

## Online services (optional, user-enabled)

Soundnav can query MusicBrainz / Cover Art Archive, Open Library, LRCLIB, Hardcover, Goodreads and Google Books when the matching optional features are enabled. See [`docs/privacy-policy.md`](docs/privacy-policy.md).
