# CLAUDE.md: instructions for Claude Code

You are continuing development of **Show**, an Android / Android TV app (Kotlin, Jetpack Compose, AndroidX Media3) at
version **2.0.0** (versionCode 15). Start every session by reading, in order:
`PROJECT_CONTEXT.md` → `TASKS.md` → `ARCHITECTURE.md` → `DECISIONS.md`. Use `API.md`, `DATABASE.md`, `FEATURES.md`,
`SETUP.md`, `CONTRIBUTING.md` and `ROADMAP.md` as references.

## Hard rules

1. **Legal sources only.** Never add unlicensed, scraped or pirated streams, provider lists, Cloudstream/Aniyomi-style
   extensions, cookie/session reuse, or code from GPL/unlicensed streaming repos. Archive items must keep the
   public-domain/CC `licenseurl` check. TMDB/TVmaze stay metadata-only. (`DECISIONS.md` #1–#5)
2. **Preserve working features.** Change behaviour only when the task asks; run the full suite before finishing.
3. **Never commit or print secrets** (TMDB key, Trakt client secret, Jellyfin/Trakt tokens, keystore passwords, `YT_API_KEY`).
   New secrets go in `SecretStore` and in the exclusion set of `Backup.FILES`.
4. **UI is black and white**: only `ShowPrimaryButton` / `ShowSecondaryButton`, colours from `ShowColors`, `Danger` for errors.
   Everything must be usable with a TV remote (D-pad).
5. **Keep** `WAKE_LOCK` in the manifest, players non-exported, `allowBackup=false`, https-only for playlists/guides/allowlist.
6. **Inside `AppGraph` (`ShowApp.kt`) never use `app.show.tv.…` fully-qualified names in expressions** (the `app` property
   shadows the package). Import instead.
7. **Test functions return `Unit`** (`fun t(): Unit = runBlocking<Unit> { }`); Robolectric suites use
   `@Config(sdk = [34])`, `@ConscryptMode(OFF)`, `@GraphicsMode(LEGACY)`.
8. Do not reintroduce Haze/backdrop blur in the pager/NavHost; hero pager pages need `clipToBounds`.
9. Update docs with every change: `FEATURES.md`, `TASKS.md`, `CHANGELOG.md`, plus `ARCHITECTURE.md`/`DATABASE.md`/`API.md`/
   `DECISIONS.md` when affected. Never claim device testing that did not happen.

## Map (where to change what)

| Want to change | Go to |
|---|---|
| Live channel list, sources, filters, search | `data/PlaylistSource.kt`, `PlaylistRepository.kt`, `CatalogEnricher.kt`, `ChannelCatalog.kt`, `ui/MainViewModel.kt` |
| Live player behaviour / recovery / buffering | `player/PlaybackController.kt`, `StreamEngine.kt`, `PlaybackIssue.kt`, `PlayerActivity.kt` |
| TV guide | `data/Epg.kt` (`XmltvParser`, `EpgIndex`, `GuideStore`, `EpgRepository`), `ui/components/ChannelComponents.kt` (`LocalGuide`), `DetailSheet.kt`, `SettingsSheet.kt` (`GuideSettings`) |
| Hidden channels / PIN / backup | `data/Parental.kt`, `data/Backup.kt`, `ui/components/ParentalSettings.kt`, `MainActivity.kt` |
| Screens and navigation | `MainActivity.kt` (`Tab`, `ShowRoot`), `ui/screens/Screens.kt` |
| Movies tab | `vod/` (`VodRepository.kt`, sources, `VodViewModel.kt`, `VodScreens.kt`, `VodPlayerActivity.kt`, `VodPlayback.kt`) |
| Dependency wiring | `ShowApp.kt` (`AppGraph`) |
| Permissions / network policy | `AndroidManifest.xml`, `res/xml/network_security_config.xml` |
| Build / versions / keys | `app/build.gradle.kts`, `build.gradle.kts`, `.github/workflows/android.yml` |

(All Kotlin paths are under `app/src/main/java/app/show/tv/`.)

## Commands

```bash
./gradlew :app:testDebugUnitTest                         # full suite (~160 tests)
./gradlew :app:testDebugUnitTest --tests '*Release200*'  # one suite
./gradlew :app:assembleRelease                           # R8 APK (debug-key signed without SHOW_KEYSTORE_*)
./gradlew --no-daemon -Dorg.gradle.jvmargs=-Xmx2560m ...  # low-RAM machines
```
If local builds are not possible, push a branch and dispatch `android.yml` (see `CONTRIBUTING.md`); CI is the source of truth.

## Release procedure

Bump `versionCode`/`versionName` in `app/build.gradle.kts` → CHANGELOG section at the top → `NOTICE.md` if a data source or
dependency was added → docs → commit as `Hemanth Kundrapu <183790673+Hem456anth@users.noreply.github.com>` → push `main`
→ `git tag vX.Y.Z && git push origin vX.Y.Z` → CI publishes the APK to GitHub Releases.

## Next tasks

Start with `TASKS.md` → "Next actionable tasks" (T1 real-device QA checklist, T2 CI dispatcher flake, T3 guide parse
performance, T4 guide refresh/last-updated UI, T5 programme-title search, T6 auto-PiP on Back, ...). Confirm scope with the
owner for anything that changes signing, adds a data source, or adds a permission.

## Debugging tips

* Playback errors: map through `PlaybackIssue` (live) or `VodErrors` (VOD); reproduce with `LiveStreamDiagnostic` or `tools/probe_streams.py`.
* Guide empty: check Settings status line (`EpgRepository.status`), the country file in `GuideStore.FILES`, and tvg-id
  matching via `EpgIndex.key`.
* "No Play button" in Movies: the title is info-only (TMDB/TVmaze) or the Archive item lost its MP4 (`docs/MOVIES_1.6.md`, CHANGELOG 1.8.1).
* CI red with Maven "Could not find …": transient repository outage; re-run.
