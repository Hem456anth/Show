# Show: roadmap

Priorities come from the 2.0 competitor and user-feedback research (`docs/research/COMPETITORS_2.0.md`, cited) and the
audit (`docs/AUDIT_2.0.md`). Effort: S = a day or two, M = about a week, L = more. Every item must keep to legal sources
(`DECISIONS.md` #1–#3). Concrete, ready-to-start tickets are in `TASKS.md`.

## Now: 2.0.x (quality of what shipped)

1. **Real-device QA of 1.9 + 2.0** (phone + Android TV/Fire TV): guide on cards/details/player, hide channel, PIN, backup
   on a TV box (SAF may be missing), Movies buffering/retry/errors. S.
2. **Guide robustness**: measure parse time of the largest guides (US2 ≈ 6.5 MB gzip) on a low-end stick; move parsing to a
   lower-priority dispatcher or cap the channel set to the current catalog if slow; show "last updated" time. S.
3. **Release signing**: configure `SHOW_KEYSTORE_*` secrets so updates install over each other and a store release is possible. S.
4. **Fix the CI flake** (`MainViewModelTest` / `NavigationUiTest`, `TestMainDispatcher` leak). S.

## Next: 2.1 (cheap, high-value, from user requests)

5. **Search programme titles** in the guide ("what's on with 'cricket'") and keep search context on Back. S–M.
6. **Auto-PiP on Back** (setting; `setAutoEnterEnabled` on Android 12+, existing `onUserLeaveHint` path below). S.
7. **In-player subtitle styling** (size, background) for VOD via Media3 `CaptionStyleCompat`. S.
8. **Reorder My List**, optional custom groups (channel management, request #5). S–M.
9. **Guide grid** (channels × time) for Android TV, built on the existing `EpgIndex`. M.

## Later: 2.2+

10. **Timeshift** where an HLS stream exposes a DVR window (Media3 can seek it); no local recording. M.
11. **Catch-up** only for custom M3Us that carry `catchup` / `catchup-source` tags (iptv-org streams have no archives). M.
12. **Chromecast** (Media3 `CastPlayer`) for https streams without custom headers; mark non-castable channels. M.
13. **Downloads** of Internet Archive public-domain films (Media3 `DownloadManager`, resumable). M.
14. **Profiles** (separate lists/history), building on the PIN. M.
15. **Dependency upgrades**: Media3 1.5.1, OkHttp 4.12, Coil 2.7, Compose BOM 2024.12 are behind; upgrade Media3 with a full
    player regression pass. M.
16. **Multiview (2-up)**: expensive on TV sticks and weak demand evidence; tablets first if at all. L.

## Not planned

Accounts/cloud sync servers, ads, analytics, any unlicensed or scraped content, piracy add-on systems.
