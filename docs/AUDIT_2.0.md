# Show 2.0: competitor-led upgrade and audit

Date: 2026-11-03. Competitor research and cited user feedback: [`docs/research/COMPETITORS_2.0.md`](research/COMPETITORS_2.0.md).
Earlier audits: `AUDIT_1.4.md`, `AUDIT_1.5.3.md`, `AUDIT_1.8.md`, `RESEARCH_1.9.md`.

## 1. Gap analysis (from the research)

| Gap vs competitors | Evidence | 2.0 action |
|---|---|---|
| No TV guide (every IPTV player has one) | Research §2a; pain #1 "EPG silently fails" | **Built**: XMLTV now/next, guide in channel details, player overlay, status line in Settings |
| No way to hide channels | Televizo review "ability to hide channels" (request #5) | **Built**: Hide this channel (by identity, survives link rotation) + Show all hidden |
| No parental lock | Tubi PIN, Pluto removed Kids Mode (request #7) | **Built**: PIN (salted PBKDF2) locks Settings and hides chosen categories |
| No backup / sync | TROYPOINT wish list "login or sync" + Plex users want sync optional (request #2) | **Built**: backup/restore to a file the viewer owns; no account, secrets excluded |
| Skip button disappears (Jellyfin ATV #4177) | Request #8 | **Already in Show**: the skip button stays for the whole segment |
| Auto-PiP on Home | Request #6 | **Already in Show** on Home (`onUserLeaveHint`). On Back: roadmap |
| Dead iptv-org links (≈33.5%) | iptv-org #29860, pain #2 | **Already in Show**: backup links, dead-link memory, "Working channels only", next/prev skip dead |
| Buffering | Pain #3 | **Already in Show**: 1.5 live tuning, 1.9 VOD retry/backoff + buffer presets |
| Catch-up, timeshift, recording, multiview, cast, downloads, profiles | Research §2 | Not built (see §6 roadmap, with reasons) |

## 2. Technical audit

Scope: all 60 Kotlin sources (~9k lines), manifest, network security config, Gradle, CI workflows, tests.

| Area | Finding | Status |
|---|---|---|
| Architecture | Hand-rolled `AppGraph` service locator; Live TV (`data/`, `player/`, `ui/`) and Movies (`vod/`) independent; StateFlow-driven Compose. Sound for the app's size. | No change |
| Storage ("database") | SharedPreferences only (library, settings, VOD library, health, guide config, parental). Data volumes are small (≤ a few thousand entries). The guide is cached as files and parsed into memory, windowed to 28 h. | OK. Room not needed yet |
| Authentication | Jellyfin and Trakt tokens in a Keystore-encrypted store (1.8). New: PIN stored only as salted PBKDF2 (20k iterations), constant-time compare, 5 tries then a 30 s block. | OK |
| Bug | `TraktClient.authed`: `tokens()!!` after a refresh could crash if the viewer signed out mid-request. | **Fixed** (rethrows the original error) |
| Network security | Cleartext allowed for media (≈20% of iptv-org streams are http) but refused for GitHub/iptv-org hosts; user CAs not trusted; playlists and guides https-only; no cross-scheme downgrade on redirect. | OK; guide URLs https-only |
| Exported components | Only `MainActivity` (launcher). Players are not exported. `allowBackup=false`. | OK |
| Backups | New export excludes PIN hash, TMDB key, Jellyfin token, Trakt secret and device id; import refuses those keys and caps the file at 5 MB. | New |
| Guide download | 80 MB cap, `.part` file then rename, gzip detected by magic bytes, streaming XmlPullParser (no whole-file DOM), malformed entries skipped. | New |
| Dependencies | Media3 1.5.1, OkHttp 4.12.0, Coil 2.7.0, Compose BOM, Kotlin 2.0.21, AGP 8.7.3. Behind the latest, with no known exploitable issue in how Show uses them. Upgrading Media3 touches every player path. | Left as is (risk vs benefit); roadmap |
| CI / infrastructure | Tests + release APK + apksigner + SHA256, emulator install/launch, release on tags; weekly Free-TV re-verify (ran Oct 26 and Nov 2). Known flake: `MainViewModelTest` / `NavigationUiTest` dispatcher leak; re-run passes. | Flake still open |
| Release signing | Debug-key fallback when `SHOW_KEYSTORE_*` secrets are absent. Fine for sideloading; **not** fine for a store release. | Open risk |

## 3. Implemented in 2.0.0

1. **TV guide** (`data/Epg.kt`): `XmltvParser` (gzip or plain, windowed, placeholder titles like "No Data" dropped), `EpgIndex` (now/next, progress), `GuideStore` (country guides from epgshare01, max 4, default = device country, optional own https XMLTV), `EpgRepository` (12 h cache, size cap, status line). IDs are matched on letters+digits before '@', so `AajTak.in@SD` (iptv-org) matches `Aaj.Tak.in` (guide). Measured on 2026-11-03: the India guide matches **283 of 804** iptv-org India channel ids.
   UI: "Now · title" on channel cards, a TV guide section (now with progress, until, next entries) in channel details, a now/next line in the live player.
2. **Hidden channels** and **parental PIN** (`data/Parental.kt`, `ui/components/ParentalSettings.kt`): applied in `MainViewModel.publish` and to My List / history.
3. **Backup & restore** (`data/Backup.kt`): Storage Access Framework file; restore restarts the app so every store re-reads. Devices without a file picker get a clear message instead of a crash.
4. **Fix**: Trakt token race.

Rejected sources: IPTV-EPG.org was evaluated first, but on 2026-11-03 its India file held only "No Data" for all 419 channels, so it was dropped for epgshare01.

## 4. Tests

New: `Release200Test` (XMLTV times and offsets, real gzipped guide sample from epgshare01, placeholder filtering, id normalisation, now/next edge cases, guide settings validation, repository from cache with cleanup, PIN lock/brute-force block/session behaviour, hidden-by-identity, backup round-trip without secrets, invalid backups) and `Release200ViewModelTest` (hiding removes a channel from the catalog and My List, unhide restores it). The full suite and the release build run in CI, plus an emulator install and launch.

Not verified here: real-device rendering of the guide UI, SAF on specific TV boxes, guide parse time for large files (US2 = 6.5 MB gzip) on low-end sticks.

## 5. Before → after

| | 1.9.0 | 2.0.0 |
|---|---|---|
| TV guide | none | now/next on cards, details schedule, player overlay; 70 country guides + own XMLTV |
| Channel management | favourites only | + hide channels, show all hidden |
| Parental controls | none | PIN-locked Settings and categories |
| Backup | none | file export/import, secrets excluded |
| Known crash risk | Trakt `!!` after refresh | fixed |

## 6. Remaining gaps and roadmap

1. **Full grid EPG** and **search by programme title** (now/next data is there; needs a grid UI).
2. **Auto-PiP on Back**, in-player **subtitle styling**.
3. **Timeshift** where a stream exposes a DVR window; **catch-up** only for custom M3Us with `catchup` tags (iptv-org streams have no archives).
4. **Chromecast** (Media3 CastPlayer; http-only and header-dependent streams can't cast).
5. **Downloads** of public-domain Archive films (Media3 DownloadManager).
6. **Profiles** (after the PIN), **multiview** (expensive on TV sticks; weak demand evidence).
7. Media3/OkHttp/Coil upgrades, release keystore, fix the CI dispatcher flake.
