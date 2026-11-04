# Show: data storage

**There is no SQL database, no Room and no server.** Everything is on the device in Android `SharedPreferences` files
(private, `MODE_PRIVATE`) plus a few cache files. All are created in `AppGraph` (`app/src/main/java/app/show/tv/ShowApp.kt`).
Cloud backup and device transfer are disabled (`android:allowBackup="false"`, `res/xml/data_extraction_rules.xml` excludes
`root`). The only way data leaves the device is the user-triggered file backup (`data/Backup.kt`).

## Preference files

| File | Owner class | Keys (constant in source) | Format / limits |
|---|---|---|---|
| `settings` | `data/SettingsStore.kt` | `playlist_url`, `hide_geo`, `hide_dead`, `audio_language`, `extra_sources`, `embeds` | strings/booleans; playlist URL must pass `SettingsStore.validate` (https, ≤2048, no userinfo) |
| `library` | `data/LibraryStore.kt` | `favorites` (ids, comma-separated), `history` (`id:timestamp`, comma-separated, max 40), `snapshots` (channel records), `unavailable` (id → last failure time, max 3,000, 24 h window) | snapshots: fields joined by U+001F, records by U+001D, lists by U+001E (`LibraryStore.encode/decode`) |
| `guide` (2.0) | `data/Epg.kt` `GuideStore` | `guide_countries` (comma-separated ISO codes, max 4), `guide_url` (https) | absent `guide_countries` ⇒ device country if a guide exists for it |
| `parental` (2.0) | `data/Parental.kt` `ParentalStore` | `hidden_ids` (string set of `Channel.identity`, max 2,000), `locked_categories` (string set), `pin_salt`, `pin_hash` (hex) | unlocked state is in memory only; a new process starts locked |
| `vod_settings` | `vod/VodSettings.kt` | `tmdb_key`, `jf_server`, `jf_user`, `jf_name`, `jf_token` (legacy, migrated out), `archive`, `pref_height`, `device_id`, `pref_audio_lang`, `pref_sub_lang`, `pref_resize`, `pref_buffer`, `trakt_client_id`, `trakt_client_secret` | |
| `vod_secrets` | `vod/SecureStore.kt` `KeystoreSecretStore` (alias `show_vod_secrets`) | `jf_token`, `trakt_tokens` (JSON), `trakt_user` | values AES-256-GCM encrypted with an Android Keystore key |
| `vod_library` | `vod/VodLibrary.kt` | `vod_list`, `vod_shortcuts`, `vod_progress` | JSON (`VodTitle.toJson`, `VodProgress.toJson`: `t`, `pos`, `dur`, ...) |
| `vod_health` (1.9) | `vod/VodPlayback.kt` `RenditionHealth` | `h_<hex hash of URL>` = `"<failures>:<lastFailureMs>"` | suspect after 2 failures in 14 days; pruned past 300 entries |

## Files

| Path | Owner | Contents |
|---|---|---|
| `filesDir/playlist/` | `PlaylistRepository` | `<base>.m3u` cached playlist per source + `<base>.etag`; written via `.part` then rename; 32 MB cap |
| `filesDir/allowlist/verified_extra.json` | `AllowlistStore` | newer copy of the Free-TV allowlist (bundled copy: `app/src/main/assets/verified_extra.json`); daily, 2 MB cap |
| `filesDir/epg/g_<hash>.xml` | `EpgRepository` (2.0) | downloaded XMLTV (often still gzip), one per configured guide; 12 h max age, 80 MB cap; others deleted |
| `cacheDir/artwork/` | Coil | image disk cache, 64 MB |

## In-memory models (not persisted as tables)

* `Channel` (`data/Channel.kt`): `id`, `name`, `streamUrl`, `logoUrl`, `categories`, `tvgId`, `language`, `country`,
  `resolution`, `flags`, `userAgent`, `referrer`, `countries`, `languages`, `alternates`. `identity` = tvg-id feed or
  normalised name; used to survive iptv-org link rotation (favourites reconcile, hidden channels).
* `EpgIndex`: map of normalised channel key → `Programme(start, stop, title, description)` sorted by start, window now−2 h…now+26 h.
* `VodTitle` / `VodDetail` / `VodSeason` / `VodEpisode` (`vod/VodModels.kt`): Movies catalog, cached 30 min in `VodRepository`.

## Relationships

```
library.favorites/history ──(channel id)──▶ current catalog Channel  (fallback: library.snapshots, then reconcile by identity)
parental.hidden_ids ──(Channel.identity)──▶ excluded in MainViewModel.publish + favourites/history
EpgIndex key ◀──(EpgIndex.key(tvgId))── Channel.tvgId
vod_library entries ──(Provider + providerId)──▶ VodTitle;  Jellyfin twin matched by TMDB id
```

## Backup format (2.0, `data/Backup.kt`)

```json
{ "format": "show-backup", "version": 1, "exportedAt": 1793718000000,
  "prefs": { "<file>": { "<key>": { "t": "s|b|i|l|f|set", "v": <value> } } } }
```
Files: `settings`, `library`, `guide`, `parental`, `vod_library`, `vod_settings`. Never exported or imported:
`pin_salt`, `pin_hash`, `tmdb_key`, `jf_token`, `trakt_client_secret`, `device_id`, and nothing from `vod_secrets`.
Import replaces the non-secret keys of each listed file, caps input at 5 MB, rejects other formats and newer versions,
then the app restarts (`restartApp` in `MainActivity.kt`) so every store re-reads.

## Migrations

There is no schema versioning beyond the backup `version`. Changes so far were additive (new keys / new files) with
defaults on read. One migration exists: `VodSettings` moves a plaintext `jf_token` into `vod_secrets` on first read (1.8.0).
When adding keys: give a default on read, add the file/key to `Backup.FILES` (or its exclusion set if secret) and update this file.
