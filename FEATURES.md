# Show: features

Status of every feature as of **2.0.0** (versionCode 15, tag `v2.0.0`). "Verified" here means covered by the automated
suite and CI (build + API 34 emulator install/launch). **No release from 1.9.0 onward has been tested on a real device**
(see `TASKS.md`). Planned work lives in `ROADMAP.md`.

## Live TV

| Feature | Status | Where |
|---|---|---|
| iptv-org sources: Category (default), Global, India, By country, By language; switch from Home chips or Settings | Done (1.3) | `data/PlaylistSource.kt`, `ui/MainViewModel.kt` |
| Enrichment: every channel gets categories, countries, languages from the other indexes; duplicates merged as backup links | Done (1.3) | `data/CatalogEnricher.kt` |
| Custom https M3U playlist | Done | `SettingsStore.setPlaylistUrl`, `ui/components/SettingsSheet.kt` |
| Verified Free-TV channels (allowlist re-verified weekly, fetched daily) | Done (1.5/1.5.4) | `data/ExtraSources.kt`, `data/AllowlistStore.kt`, `.github/workflows/verify-free-tv.yml` |
| YouTube / Dailymotion live in their official players (toggle) | Done (1.5.4); YouTube entries are **0** until `YT_API_KEY` is set in CI | `data/Embeds.kt`, `player/EmbedPlayerActivity.kt` |
| Home: hero top shelf, Up Next (history), My List, carousels with "See all" | Done (1.4) | `ui/screens/Screens.kt` `HomeScreen`, `ui/components/Hero.kt` |
| Live TV grid with category chips, country and language filters, "Working only" | Done | `LiveTvScreen` |
| Search (ranked, accent-insensitive, by name/country/language/genre, category filter) | Done | `SearchScreen`, `ChannelCatalog.search` |
| My List + watch history (clearable); long-press a card to add/remove | Done | `MyListScreen`, `data/LibraryStore.kt` |
| Saved channels follow rotated iptv-org links | Done (1.5) | `Channel.identity`, `LibraryStore.reconcile` |
| Dead-link memory (24 h), OFFLINE badge, zapping skips dead channels, backup links tried first | Done | `LibraryStore`, `PlaybackController` |
| Player: live seek, audio track picker (remembered language), quality picker + auto step-down, subtitles, speed, fit/zoom/stretch, sleep timer, PiP (button and on Home), channel up/down/last on remotes, "Open in another app" for unsupported protocols | Done | `player/PlayerActivity.kt`, `PlaybackController.kt` |
| **TV guide**: now/next on cards, schedule in channel details, now/next line in the player; up to 4 country guides (epgshare01) + own XMLTV; status line in Settings | **Done (2.0)** | `data/Epg.kt`, `ChannelComponents.kt`, `DetailSheet.kt`, `PlayerActivity.TopBar` |
| **Hide channels** (from details; removed from rows, search, My List; "Show all hidden") | **Done (2.0)** | `data/Parental.kt`, `MainViewModel.publish` |
| **Parental PIN**: locks Settings, hides chosen categories while locked | **Done (2.0)** | `data/Parental.kt`, `ui/components/ParentalSettings.kt` |
| **Backup & restore** to a file (no secrets) | **Done (2.0)** | `data/Backup.kt`, `MainActivity.kt` launchers |
| Android TV: leanback launcher + banner, D-pad focus lift, works without touchscreen | Done (1.4) | `AndroidManifest.xml`, `ui/components/Motion.kt` |
| Phones/tablets: floating tab bar < 600 dp, navigation rail above | Done | `MainActivity.kt`, `Metrics` |

Guide coverage measured on 2026-11-03: India guide matches 283 of 804 iptv-org India channel ids. Channels without a
matching guide entry simply show no guide.

## Movies & Series (tab "Movies")

| Feature | Status | Where |
|---|---|---|
| Internet Archive public-domain / CC films and classic TV (only items with an MP4 rendition) | Done (1.6, 1.8.1) | `vod/ArchiveSource.kt` |
| Viewer's own Jellyfin: sign in, rows, search, detail, seasons/episodes, progress sync, mark watched | Done (1.6/1.8) | `vod/JellyfinSource.kt` |
| TMDB metadata, trailers, collections, studios (22) and networks (21) discover grids | Done (1.6/1.8); **not live-verified (no key configured)** | `vod/TmdbSource.kt`, `vod/VodStudios.kt` |
| TVmaze metadata fallback without a TMDB key | Done | `vod/TvMazeSource.kt` |
| Info-only titles labelled "Info"; Play only when a streaming provider (or Jellyfin twin by TMDB id) has it | Done (1.8.1) | `vod/VodRepository.kt` |
| Continue Watching, Movies My List, shortcuts (studio/network/person/collection) | Done | `vod/VodLibrary.kt` |
| VOD player: resume / start over, quality menu with fallback, audio & subtitle menus (remembered), Fit/Fill/Zoom, speed 0.5–2×, skip intro/recap/credits (Jellyfin segments; button stays for the whole segment), episodic prev/next/auto-advance | Done (1.6/1.8) | `vod/VodPlayerActivity.kt`, `vod/VodTracks.kt` |
| Trakt: device-code sign-in, watchlist ↔ My List, history, scrobble (hidden without a client id) | Done (1.8) | `vod/Trakt.kt` |
| Buffer presets, same-rendition retry with backoff, rendition health ranking, decoder fallback, plain errors | Done (1.9) | `vod/VodPlayback.kt` |
| Keystore-encrypted Jellyfin/Trakt tokens | Done (1.8) | `vod/SecureStore.kt` |

## Engineering

| Item | Status |
|---|---|
| CI: tests + R8 release APK + apksigner + SHA256SUMS, emulator install/launch smoke test, GitHub Release on `v*` tags | Done (`.github/workflows/android.yml`) |
| Device performance/leak audit across API 26–35 (manual dispatch) | Done (`audit.yml`, `audit-report.yml`, `tools/device_audit.sh`) |
| Screenshot workflow for visual QA (manual dispatch) | Done (`screenshot.yml`) |
| Release signing with own keystore | Supported but **not configured**: releases are debug-key signed |

## Planned / not built

TV guide grid and programme-title search, auto-PiP on Back, subtitle styling, timeshift, catch-up (custom M3U `catchup`
tags only), Chromecast, downloads of public-domain films, profiles, multiview. Priorities and reasons: `ROADMAP.md`.

## Explicitly out of scope (project decisions, see `DECISIONS.md`)

Unlicensed or scraped streams, piracy "providers"/extensions, code from GPL or unlicensed third-party streaming repos,
accounts/analytics/ads, and the "Live TV feature list" (XMLTV EPG + Firebase + Schedule/My Channels + scrapers) that came
from another app. (Show's own 2.0 guide is a separate, legal-source implementation.)
