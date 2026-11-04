# Show: tasks, known bugs and limitations

Keep this file current: move finished items to `CHANGELOG.md`, add new findings here. IDs are stable; reference them in commits.

## Known bugs / risks (open)

| ID | Issue | Where | Notes |
|---|---|---|---|
| B1 | CI flake: `MainViewModelTest` / `NavigationUiTest` sometimes fail with a `TestMainDispatcher` leak | `app/src/test/java/app/show/tv/LibraryAndViewModelTest.kt`, `NavigationUiTest.kt` | "Re-run failed jobs" passes. Likely `Dispatchers.setMain` not reset when a test times out, or ViewModel scopes outliving tests |
| B2 | Releases signed with the debug key | `app/build.gradle.kts` signingConfigs | Installing a build signed with another key requires uninstalling first. Configure CI secrets `SHOW_KEYSTORE_*` |
| B3 | Compiler warning: `File(path)` with a nullable `String?` | `app/src/test/java/app/show/tv/live/LiveStreamDiagnostic.kt:42` | test-only, opt-in diagnostic; harmless but noisy |
| B4 | Guide time format is built once per process (`clockFormat` in `ChannelComponents.kt`) | `ui/components/ChannelComponents.kt` | a locale/24-hour change shows until the app restarts |
| B5 | `GuideSnapshot` ticks every minute, recomposing every visible channel card | `MainActivity.kt` (`guideNow`), `ChannelCard` | fine in tests; check jank on low-end TV boxes |
| B6 | `EpgRepository.refresh()` parses large guides on `Dispatchers.IO` in one pass | `data/Epg.kt` | not measured on low-end hardware (US2 ≈ 6.5 MB gzip) |
| B7 | Backup/restore needs a system file picker (SAF); many TV boxes lack DocumentsUI | `MainActivity.kt` launchers | shows "This device has no file picker for backups." instead of crashing |
| B8 | Restore restarts the process with `Runtime.exit(0)` | `MainActivity.kt` `restartApp` | intentional so every store re-reads; any in-flight work is dropped |

## Limitations (by design or external)

* **No real-device verification** of 1.9.0 or 2.0.0 (only unit/Robolectric tests and an emulator install/launch).
* **TMDB never live-verified**: no key configured (`TMDB_API_KEY` unset). TVmaze is used instead.
* **YouTube live embeds: 0** until CI secret `YT_API_KEY` is set (`tools/verify_embeds.py`).
* **Guide coverage is partial**: India 283 / 804 iptv-org ids (2026-11-03); epgshare01 has no file for some countries.
* **~1/3 of iptv-org links are dead at any time** (iptv-org issue #29860); mitigated by backup links, dead-link memory and "Working only".
* **Geo-blocked channels** depend on the viewer's location; cannot be fixed in-app.
* **Parental lock** is a convenience lock, not a security boundary (app data can be cleared from Android settings).
* **TMDB key baked into BuildConfig is extractable** from the APK.
* Embedded YouTube/Dailymotion players may show the platform's own ads.

## Next actionable tasks (in order)

| ID | Task | Acceptance | Files |
|---|---|---|---|
| T1 | Real-device QA checklist for 2.0 (owner runs it; record results in `docs/QA_2.0.md`) | each Feature row in `FEATURES.md` marked pass/fail on phone + TV | new doc |
| T2 | Fix B1 (dispatcher leak) | 5 consecutive green CI runs without re-run | the two test files |
| T3 | Measure + optimise guide parse (B6): time `XmltvParser.parse` for US2/IN1; if > 3 s on low-end, parse only keys present in the current catalog (`wanted` parameter already exists) | parse time logged in a test; no ANR | `data/Epg.kt`, `ShowApp.kt` |
| T4 | Show "Guide updated <time>" and a manual "Refresh guide" button in Settings | status line includes time; button calls `epg.refresh(force = true)` off main | `SettingsSheet.kt` `GuideSettings`, `Epg.kt` |
| T5 | Programme-title search: extend `SearchScreen` to also match `EpgIndex` titles (now/next) | searching a show name lists its channel | `MainViewModel.kt`, `Screens.kt`, `Epg.kt` |
| T6 | Auto-PiP on Back (setting) | Back while playing enters PiP when enabled | `PlayerActivity.kt`, a new key in `settings` prefs + `Backup.FILES` already covers `settings` |
| T7 | VOD subtitle size/background setting | applied via `SubtitleView.setStyle` | `VodPlayerActivity.kt`, `VodSettings.kt` |
| T8 | Release keystore (B2) with the owner's consent | release job logs "signed with release key" | GitHub secrets only |
| T9 | Fix B4 (re-create the formatter on configuration change) | time format follows system 12/24 h | `ChannelComponents.kt` |

## Done recently

See `CHANGELOG.md` 2.0.0 (guide, hidden channels, PIN, backup, Trakt crash fix) and 1.9.0.
