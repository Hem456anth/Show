# Show: architecture

Single-module Android app (`:app`, package `app.show.tv`), Kotlin + Jetpack Compose + AndroidX Media3. No backend:
every network call goes from the device to a public source or to the viewer's own server.
Current version: 2.0.0 (versionCode 15). Storage details: [`DATABASE.md`](DATABASE.md). External calls: [`API.md`](API.md).

## Source tree

```
app/src/main/java/app/show/tv
├── ShowApp.kt            Application + AppGraph (hand-rolled service locator: OkHttp clients, stores, repositories, Coil)
├── MainActivity.kt       Compose root (ShowRoot): NavHost + tabs, detail sheet, settings sheet, PIN dialog, backup launchers
├── data/                 Live TV domain
│   ├── Channel.kt            Channel / StreamLink / Playlist models; Channel.identity (tvg-id or normalised name)
│   ├── M3uParser.kt          streaming Extended-M3U parser (VLC m3u.c semantics + iptv-org tags), urlKey, isAcceptableUrl
│   ├── PlaylistSource.kt     official iptv-org playlists and what group-title means in each (category / country / language)
│   ├── PlaylistRepository.kt HTTPS-only download, ETag, 32 MB cap, atomic per-source cache, offline fallback
│   ├── CatalogEnricher.kt    joins the other iptv-org indexes by urlKey; dedupe into Channel.alternates
│   ├── ChannelCatalog.kt     indexes: categories, countries, languages, rows, featured, ranked search, related
│   ├── ExtraSources.kt       Free-TV merge, only URLs present in the verified allowlist
│   ├── AllowlistStore.kt     bundled assets/verified_extra.json, refreshed daily from the repo
│   ├── Embeds.kt             YouTube / Dailymotion live entries (official players only)
│   ├── Countries.kt          iptv-org country names
│   ├── StreamProtocol.kt     URL -> transport; in-app vs external vs EMBED
│   ├── LibraryStore.kt       My List, history, channel snapshots, dead-link memory, reconcile on link rotation
│   ├── SettingsStore.kt      playlist URL/source, hide geo, working only, audio language, Free-TV, embeds
│   ├── Epg.kt                (2.0) XmltvParser, EpgIndex (now/next), GuideStore, EpgRepository
│   ├── Parental.kt           (2.0) hidden channels, PIN (PBKDF2), locked categories
│   └── Backup.kt             (2.0) export/import whitelisted preferences as JSON (secrets excluded)
├── player/               Live playback
│   ├── StreamEngine.kt       ExoPlayer factory: LoadControl, live config, per-channel sanitised headers, adaptive factory
│   ├── PlaybackController.kt recovery state machine, backup-link failover, sleep timer, quality/audio, auto step-down
│   ├── PlaybackIssue.kt      error -> viewer message + retry decision; RetryPolicy
│   ├── PlaybackQueue.kt      in-memory zapping queue with Intent fallback
│   ├── AudioLabels.kt        audio track naming
│   ├── PlayerActivity.kt     fullscreen live player, PiP, D-pad channel keys, menus, guide line (2.0)
│   └── EmbedPlayerActivity.kt WebView with the platform's official player; unloaded in onStop
├── ui/
│   ├── MainViewModel.kt      catalog / search / favourites / history / settings flows; cancellable multi-pass loads
│   ├── screens/Screens.kt    HomeScreen, LiveTvScreen, SearchScreen, MyListScreen, ChannelActions, Metrics
│   ├── components/           Buttons, Hero, ChannelComponents (cards, rows, LocalGuide), DetailSheet, SettingsSheet,
│   │                         ParentalSettings (PinDialog, BackupSettings), Glass, Motion, BackdropBlur
│   └── theme/Theme.kt        ShowColors (black/white + Danger), typography
└── vod/                  Movies & Series tab (independent of Live TV)
    ├── VodModels.kt          VodTitle, VodDetail, VodSeason/Episode, VodSource interface, Provider enum
    ├── ArchiveSource.kt      Internet Archive (public-domain / CC only, MP4 renditions)
    ├── JellyfinSource.kt     viewer's Jellyfin server: auth, rows, detail, streams, subtitles, segments, progress
    ├── TmdbSource.kt         metadata, trailers, collections, discover (no streams)
    ├── TvMazeSource.kt       metadata fallback without a TMDB key
    ├── Trakt.kt              device-code OAuth, refresh, watchlist/history sync, scrobble
    ├── VodRepository.kt      combines sources, 30-min cache, dedupe prefers playable, Jellyfin TMDB-id "twins"
    ├── VodLibrary.kt         Movies My List, shortcuts, progress
    ├── VodSettings.kt        TMDB key, Jellyfin account, Archive toggle, player prefs, Trakt app
    ├── SecureStore.kt        Keystore AES-256-GCM secret store (Jellyfin token, Trakt tokens)
    ├── VodPlayback.kt        (1.9) BufferPreset, VodRetry, RenditionHealth, VodErrors
    ├── VodTracks.kt          audio/subtitle menus, ResizeMode, speeds
    ├── VodStudios.kt         studio / network lists for TMDB discover
    ├── VodViewModel.kt       catalog, detail, search, shortcuts, Trakt UI state
    ├── VodScreens.kt         VodTab (Browse, Studios, Search, My List), detail page, Movies settings
    └── VodPlayerActivity.kt  resume, quality fallback, retry/health, episodic prev/next/auto-advance, skip segments
```

Other important paths: `app/src/main/AndroidManifest.xml`, `app/src/main/res/xml/network_security_config.xml`,
`app/src/main/assets/verified_extra.json`, `app/build.gradle.kts`, `.github/workflows/`, `tools/`.

## Dependency graph (AppGraph, `ShowApp.kt`)

```
AppGraph(context, playlistUrl?, enrichFromIndexes = playlistUrl == null)
 ├─ settings: SettingsStore("settings")
 ├─ httpClient (playlists; no https->http redirects)   mediaClient (= httpClient + follows http->https upgrades)
 ├─ playlistRepository, indexRepository?, extraRepository?, allowlistStore
 ├─ guideStore("guide"), epg: EpgRepository(httpClient, filesDir/epg)   ← refreshed on config change and on resume if > 12 h
 ├─ parentalStore("parental"), libraryStore("library"), streamEngine(mediaClient)
 ├─ vodSecrets(KeystoreSecretStore "vod_secrets"), vodSettings("vod_settings"), vodHealth("vod_health"), vodLibrary("vod_library")
 ├─ vodRepository (lazy, VodHttp on mediaClient), trakt (lazy)
 └─ imageLoader (lazy Coil: 15% memory, 64 MB disk at cacheDir/artwork)
```
Tests construct `AppGraph(context, playlistUrl = <local>)`; `enrichFromIndexes` is then false, which also disables the
Free-TV merge and guide downloads, so tests never hit the network through the graph.
Access from UI code: `context.appGraph`.

## Live TV data flow

```
SettingsStore.playlistUrl ─▶ PlaylistRepository (cache per source, ETag) ─▶ M3uParser ─▶ raw channels
      pass 2: other iptv-org indexes (CatalogEnricher)   pass 3: Free-TV allowlisted (ExtraSources)
raw ─▶ MainViewModel.publish: filter (hide geo, ParentalState.hides) ─▶ ChannelCatalog ─▶ CatalogState ─▶ screens
LibraryStore (favourites/history resolve against *unfiltered* raw, then hidden ones removed)
play(channel, queue) ─▶ PlaybackQueue ─▶ PlayerActivity ─▶ PlaybackController ─▶ StreamEngine/ExoPlayer
      READY → markAvailable · dead link → markUnavailable (24 h) · alternates tried first
```
* Cold start renders the cached playlist first; a new load cancels the one in flight.
* `refreshIfStale` (6 h) on resume; secondary indexes and Free-TV at most every 6 h.
* Saved channels follow rotated links via `Channel.identity` + `LibraryStore.reconcile`.

## TV guide (2.0)

`GuideStore.config` (countries → `https://epgshare01.online/epgshare01/epg_ripper_<ID>.xml.gz`, plus optional own https URL)
→ `EpgRepository.refresh()` downloads at most every 12 h into `filesDir/epg/g_<hash>.xml` (gzip kept as is, 80 MB cap),
parses with `XmltvParser` (pull parser, keeps programmes from now−2 h to now+26 h, drops "No Data"-style placeholders) and
publishes an `EpgIndex`. Keys are `EpgIndex.key(id)`: the part before `@`, lowercased, letters and digits only, so iptv-org
`AajTak.in@SD` matches a guide's `Aaj.Tak.in`. `ShowRoot` provides `LocalGuide` (`GuideSnapshot(index, now)`, ticked every
minute) to channel cards; the detail sheet gets a schedule list; `PlayerActivity.TopBar` reads `appGraph.epg.index`.

## Live playback recovery (`PlaybackController`, `PlaybackIssue`)

| Signal | Action |
|---|---|
| `BEHIND_LIVE_WINDOW` | seek to live edge + prepare |
| container sniff failure, extension-less URL | retry once as HLS |
| network / timeout / 5xx / 408 / 429 / stall | backoff 1, 2, 4 s, immediate retry when the network returns |
| 401/403/451 | region message + Next channel; marked unavailable |
| 404/410, format | offline message + Try again / Next; marked unavailable |
| 2 stalls in 60 s | automatic quality step-down (`UiState.autoQuality`) |
| MMS / SRT / UDP | never handed to the engine; "Open externally" chooser |

Buffering (`StreamEngine`): live min 20 s, max 50 s, start 1.5 s, rebuffer 5 s, 48 MB target, live speed 0.97–1.0.
Background: `onBackground/onForeground` stop and cancel retries off-screen; `prepare()` never plays in background.
`WAKE_LOCK` is required by `WAKE_MODE_NETWORK` (1.1.0 crash fix).

## Movies & Series flow

`VodRepository.SourceFactory.Default` builds: Jellyfin (if configured) + TMDB (if key) else TVmaze + Archive (if enabled).
A title shows Play only when its provider streams it (Archive, Jellyfin) or the viewer's Jellyfin holds the same TMDB id.
`VodPlayerActivity`: renditions ordered by `RenditionHealth`; transient errors retry the same rendition after 1/2/4 s
(`VodRetry`, max 3); other errors fall through to the next rendition; plain-language `VodErrors`; decoder fallback on;
buffer from `BufferPreset` (Data saver / Balanced / Smooth). Jellyfin progress via `/Sessions/Playing*`; Trakt scrobble.

## Navigation and screens

`Tab` enum in `MainActivity.kt`: Home (`home`), Live TV (`live`), Movies (`vod`), Search (`search`), My List (`mylist`).
Under 600 dp a floating glass tab bar, above it a navigation rail (`Metrics.forWidth`). Settings is a modal sheet; while the
parental lock is on, `PinDialog` replaces it. Players are separate, non-exported activities.

## Security model

* Manifest: only `MainActivity` exported; `allowBackup=false`; data extraction rules exclude everything.
* Network security config: system CAs only; cleartext allowed for media (many iptv-org streams are http) but off for
  `iptv-org.github.io`, `github.io`, `githubusercontent.com`. Playlists, guides and allowlist are fetched over https only;
  the playlist client never follows https→http redirects.
* Playlist headers sanitised (CR/LF/NUL stripped, 1 KB cap); logos must be http(s); `isAcceptableUrl` allows network schemes only.
* Secrets: Jellyfin token and Trakt tokens in `KeystoreSecretStore` (AES-256-GCM, Android Keystore). TMDB key / Trakt client
  in `vod_settings` or BuildConfig (a baked-in key is extractable from the APK; it is a free, rate-limited API key).
* PIN: salted PBKDF2-HMAC-SHA1, 20,000 iterations, constant-time compare, 30 s block after 5 wrong tries.
* Backups exclude PIN hash/salt, `tmdb_key`, `jf_token`, `trakt_client_secret`, `device_id` and the whole `vod_secrets` file.

## Visual system

True black canvas (`ShowColors.Ink`), white accent, greys; the only hue is `Danger` for errors. Every button is
`ShowPrimaryButton` (white, black text) or `ShowSecondaryButton` (black, white text, white border) from
`ui/components/Buttons.kt`. Glass (`liquidGlass`, no backdrop blur) only on the tab bar, logomark and Play buttons.
Hero pager pages must `clipToBounds` (1.5.2 overlay bug). Logomark: retro TV in `res/drawable/ic_show_mark.xml`.

## Performance notes

Line-by-line parsing (never the whole playlist as one string); indexes built off the main thread; Coil lazy with small
caches; stable keys in lazy lists; hero has no infinite animation and pauses when not resumed or in Battery Saver.
Detail: `docs/AUDIT_1.5.3.md`.
