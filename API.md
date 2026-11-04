# Show: APIs and integrations

Show has **no backend and exposes no API of its own**. This file lists every external endpoint the app calls, where in
the code, and how it authenticates. All calls are made with OkHttp from the device. Keys and tokens are never logged or
committed; see "Credentials" at the end.

## HTTP clients (`ShowApp.kt`)

| Client | Used for | Notes |
|---|---|---|
| `AppGraph.httpClient` | playlists, allowlist, TV guides | 10 s connect, 20 s read, 60 s call; follows redirects but **not** https→http |
| `AppGraph.mediaClient` | ExoPlayer data source, Coil, `VodHttp` | same, plus follows http→https upgrades |
| `vod/Http.kt` `VodHttp` | Movies providers | 15 s read timeout; throws `VodHttp.HttpError(code)` on non-2xx |

## Live TV sources

| Endpoint | Code | Auth | Notes |
|---|---|---|---|
| `https://iptv-org.github.io/iptv/index.category.m3u` (default), `index.m3u`, `index.country.m3u`, `index.language.m3u`, `countries/in.m3u` | `data/PlaylistSource.kt`, `data/PlaylistRepository.kt` | none | ETag conditional GET, 32 MB cap, https only |
| viewer's custom M3U (https) | `SettingsStore.setPlaylistUrl` → `PlaylistRepository` | none | validated by `SettingsStore.validate` |
| `https://raw.githubusercontent.com/Free-TV/IPTV/master/playlist.m3u8` | `data/ExtraSources.kt` | none | only entries whose URL is in the allowlist are merged |
| `https://raw.githubusercontent.com/Hem456anth/Show/main/app/src/main/assets/verified_extra.json` | `data/AllowlistStore.kt` | none | daily, 2 MB cap; produced by `tools/verify_extra_sources.py` + `tools/verify_embeds.py` |
| stream URLs from playlists (HLS, DASH, SS, RTSP, RTMP, progressive) | `player/StreamEngine.kt` | per-channel `User-Agent` / `Referer` / `Origin` from `#EXTVLCOPT` (sanitised) | cleartext allowed for media only |
| YouTube IFrame player `https://www.youtube.com/embed/...`, `iframe_api`; Dailymotion `https://geo.dailymotion.com/player.html?video=` | `player/EmbedPlayerActivity.kt`, `data/Embeds.kt` | none | official players in a WebView; Show never extracts media |

## TV guide (2.0)

| Endpoint | Code | Auth | Notes |
|---|---|---|---|
| `https://epgshare01.online/epgshare01/epg_ripper_<ID>.xml.gz` (e.g. `IN1`, `UK1`, `US2`) | `data/Epg.kt` `GuideStore.countryUrl`, `EpgRepository` | none | ISO code → file id map `GuideStore.FILES` (checked 2026-11-03); every 12 h; 80 MB cap |
| viewer's own XMLTV URL (https, `.xml` or `.xml.gz`) | `GuideStore.setCustomUrl` | none | matched to channels by `tvg-id` |

XMLTV fields read: `<programme start stop channel>`, `<title>`, `<desc>`. Times `yyyyMMddHHmmss [+zzzz]` (no offset = UTC).

## Movies & Series providers (`vod/`)

### Internet Archive (`ArchiveSource.kt`, base `https://archive.org`)
* `GET /advancedsearch.php?q=(<query>) AND mediatype:movies AND licenseurl:(*publicdomain* OR *creativecommons*) ...` (1.8.1 also requires an MP4 format)
* `GET /metadata/<identifier>`: rights re-checked per item (`isRightsClear`), `is_dark` refused
* `GET /download/<identifier>/<file>` (MP4 renditions), `GET /services/img/<identifier>` (artwork), `/details/<identifier>` (web link)
* Auth: none.

### Jellyfin (`JellyfinSource.kt`, base = viewer's server)
* `POST /Users/AuthenticateByName` (username + password, password is not stored; only the returned token)
* `GET /Users/{userId}/Items/Resume`, `/Users/{userId}/Items?IncludeItemTypes=Movie|Series...`, `?Filters=IsFavorite`, `?SearchTerm=`
* `GET /Users/{userId}/Items/{id}?Fields=...MediaSources`, `/Shows/{id}/Seasons`, `/Shows/{id}/Episodes?seasonId=`
* `GET /Items/{id}/Images/Primary|Backdrop`
* Streams: `/Videos/{id}/stream?static=true&MediaSourceId=` and HLS `/Videos/{id}/master.m3u8?...VideoCodec=h264&AudioCodec=aac`
* Subtitles: `/Videos/{id}/{sourceId}/Subtitles/{index}/...`; segments: `GET /MediaSegments/{id}` (skip intro/recap/credits)
* Progress: `POST /Sessions/Playing`, `/Sessions/Playing/Progress`, `/Sessions/Playing/Stopped`; watched: `/UserPlayedItems/{id}` with fallback `/Users/{userId}/PlayedItems/{id}`
* Auth: header `Authorization: MediaBrowser ..., Token="..."` (token from `KeystoreSecretStore`). Tested against `demo.jellyfin.org/stable`.

### TMDB (`TmdbSource.kt`, base `https://api.themoviedb.org/3`, images `https://image.tmdb.org/t/p`)
* `/trending/all/week`, `/movie/now_playing|popular|top_rated`, `/tv/popular|top_rated|on_the_air`, `/search/multi`
* `/movie/{id}` and `/tv/{id}` with `append_to_response=credits,videos,recommendations`, `/tv/{id}/season/{n}`
* `/collection/{id}`, `/discover/movie?with_companies=`, `/discover/tv?with_networks=`, `/person/{id}/combined_credits`
* Auth: v4 read token as `Authorization: Bearer` or v3 key as `api_key` query (`TmdbSource` picks by key shape).
* Metadata and trailers only; never streams. **No key has been configured, so TMDB has not been verified live.**

### TVmaze (`TvMazeSource.kt`, base `https://api.tvmaze.com`), fallback when there is no TMDB key
* `/schedule/web`, `/search/shows?q=`, `/shows/{id}?embed[]=cast&embed[]=seasons&embed[]=crew`, `/seasons/{id}/episodes`. Auth: none.

### Trakt (`Trakt.kt`, base `https://api.trakt.tv`)
* Device flow: `POST /oauth/device/code`, poll `POST /oauth/device/token` (viewer enters the code at `https://trakt.tv/activate`)
* `POST /oauth/token` (refresh, 24 h before expiry), `POST /oauth/revoke`
* `GET /users/settings`, `/sync/watchlist/movies`, `/sync/watchlist/shows`, `/sync/history?limit=`
* `POST /sync/watchlist`, `/sync/watchlist/remove`, `/sync/history`, `/scrobble/{start|pause|stop}`
* Headers: `trakt-api-version: 2`, `trakt-api-key: <client id>`, `Authorization: Bearer <access>`. On 401: one refresh then retry.
* Hidden in the UI unless a client id is built in or entered in Movies settings.

## Tooling-only endpoints (not in the app)

* `tools/verify_extra_sources.py`: fetches Free-TV and tests each stream (real media bytes, DRM rejected, 3 attempts).
* `tools/verify_embeds.py`: Dailymotion public API; YouTube Data API v3 when `YT_API_KEY` is set (none set yet → 0 YouTube).
* `tools/verify_sources.py`, `tools/probe_streams.py`: reachability checks for iptv-org.
* GitHub REST API: used by CI workflows (releases, screenshots, audits).

## Credentials and configuration

| Name | Where it is read | Purpose | Required |
|---|---|---|---|
| `TMDB_API_KEY` | Gradle property `-PTMDB_API_KEY` or env → `BuildConfig.TMDB_API_KEY`; or entered in Movies settings | TMDB | no (TVmaze fallback) |
| `TRAKT_CLIENT_ID`, `TRAKT_CLIENT_SECRET` | Gradle property or env → `BuildConfig` (hex only); or Movies settings | Trakt | no (Trakt hidden) |
| `SHOW_KEYSTORE_FILE`, `SHOW_KEYSTORE_PASSWORD`, `SHOW_KEY_ALIAS`, `SHOW_KEY_PASSWORD` | env, `app/build.gradle.kts` | release signing | no (debug-key fallback) |
| CI secrets `SHOW_KEYSTORE_BASE64`, `SHOW_KEYSTORE_PASSWORD`, `SHOW_KEY_ALIAS`, `SHOW_KEY_PASSWORD`, `TMDB_API_KEY`, `TRAKT_CLIENT_ID`, `TRAKT_CLIENT_SECRET`, `YT_API_KEY` | `.github/workflows/*.yml` | as above | no |
| `SHOW_LIVE_PLAYLIST`, `SHOW_LIVE_FILTER`, `SHOW_LIVE_OUT` | `app/src/test/java/app/show/tv/live/LiveStreamDiagnostic.kt` | opt-in live stream probe in tests | no |

A baked-in TMDB key ends up in the APK and can be extracted; only use a free, rate-limited key. Never commit any of these values.
