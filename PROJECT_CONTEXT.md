# Show: project context and current status

_Last updated 2026-11-04, at version 2.0.0._

## What Show is

An original Android / Android TV app (package `app.show.tv`, public repo https://github.com/Hem456anth/Show) with two
independent experiences:

* **Live TV**: free channels from the public iptv-org index (plus verified Free-TV links and official YouTube/Dailymotion
  live embeds), with a cinematic Apple TV-inspired black-and-white UI, robust playback recovery, and (since 2.0) a TV guide.
* **Movies & Series**: public-domain / Creative Commons films and TV from the Internet Archive, the viewer's own Jellyfin
  library, TMDB/TVmaze for discovery, and optional Trakt sync.

No accounts, ads or analytics; data stays on the device. Distribution today: APKs on GitHub Releases (sideload).

## Owner and working style

* Owner: Hemanth Kundrapu (GitHub `Hem456anth`). The project is built with AI assistance. Target devices: Android phones
  and Android TV / Fire TV sticks, so D-pad navigation and low-end hardware matter. Default guide country for most testing: India.
* He asks for big, end-to-end upgrades and expects them implemented, tested in CI and shipped as an APK, with honest
  reporting of what was not verified.
* Builds and releases go through GitHub Actions; the AI sandbox has little RAM and is ARM64.

## History in one paragraph

Started 2026-10-16 as "Lumora TV" (1.0.0), renamed **Show** in 1.1.0 (fixed a Play crash: missing `WAKE_LOCK`). 1.2 set the
black-and-white identity, 1.3 the official iptv-org sources and enrichment, 1.4 the Apple TV-style redesign and retro-TV
logomark, 1.5.x fixed rotated Zee links, added audio tracks, smoother 1080p, Free-TV, then fixed a hero overlay and did a
battery/lag audit, 1.5.4 tightened source verification and added official embeds. 1.6 added the Movies tab, 1.8 collections,
studios, track menus and Trakt (no 1.7), 1.8.1 hid unplayable Archive items, 1.9 made VOD playback steadier after reviewing
(and rejecting) three third-party streaming repos. **2.0.0 (2026-11-03)**, after a 12-competitor study, added the TV guide,
hidden channels, a parental PIN, backup/restore and a Trakt crash fix. Full detail: `CHANGELOG.md`, `docs/`.

## Current status (2.0.0)

| Area | State |
|---|---|
| Build | Green on CI (run 41676059717, tag `v2.0.0`): tests, release APK, emulator install/launch, release published |
| Tests | 17 suites, ~160 `@Test` methods + 1 opt-in live diagnostic (`app/src/test/java/app/show/tv/`) |
| Release | https://github.com/Hem456anth/Show/releases/tag/v2.0.0 (`Show-2.0.0.apk`, debug-key signed) |
| Device testing | **None for 1.9.0 or 2.0.0**; the owner has been asked to test on his phone/TV |
| Open bugs | see `TASKS.md` (CI flake, debug signing, minor guide items) |
| Not configured | TMDB key, Trakt client, YouTube API key, release keystore |

### Completed modules
Live TV catalog/sources/search/My List, live player and recovery, Free-TV + allowlist automation, embeds, TV guide
(now/next), hidden channels, parental PIN, backup/restore, Movies tab (Archive, Jellyfin, TMDB/TVmaze, Trakt), VOD player
with tracks/segments/retry/health, CI/release pipeline, device audit and screenshot workflows.

### Incomplete / not started
Guide grid and programme search, auto-PiP on Back, subtitle styling, timeshift, catch-up, Chromecast, downloads, profiles,
multiview, dependency upgrades, release signing. See `ROADMAP.md` and `TASKS.md`.

## Key documents

| File | Purpose |
|---|---|
| `CLAUDE.md` | rules and quick start for an AI coding agent |
| `README.md` | public overview, download, build |
| `ARCHITECTURE.md` | components, data flow, security model |
| `FEATURES.md` | what exists, where, and its verification state |
| `API.md` / `DATABASE.md` | external endpoints / on-device storage |
| `SETUP.md` / `CONTRIBUTING.md` | environment, CI, workflow, standards, testing |
| `ROADMAP.md` / `TASKS.md` | priorities / concrete next tasks, bugs, limitations |
| `DECISIONS.md` | decisions not to undo |
| `CHANGELOG.md`, `NOTICE.md` | history; data-source attribution |
| `docs/` | per-release design notes and audits (`STREAMING_1.5.md`, `SOURCES_1.5.4.md`, `MOVIES_1.6.md`, `MOVIES_1.8.md`, `AUDIT_*.md`, `RESEARCH_1.9.md`, `research/COMPETITORS_2.0.md`, `VLC_ANALYSIS.md`) |
