# Show: technical decisions

Each entry: the decision, why, and where it shows in code. Newer first within each group. Do not reverse one without the
owner's agreement; record the change here if you do.

## Content and legality

1. **Only legal sources.** Live: iptv-org (Unlicense index of public links), Free-TV entries that pass Show's own verification,
   YouTube/Dailymotion live in their official players. Movies: Internet Archive items whose `licenseurl` is public-domain or
   Creative Commons (re-checked per item, `is_dark` refused) and the viewer's own Jellyfin. TMDB/TVmaze are metadata only.
   Why: the owner wants a publishable, legal app. (`docs/MOVIES_1.6.md`, `docs/SOURCES_1.5.4.md`, `NOTICE.md`)
2. **No code or sources from third-party pirate / GPL streaming projects** (1.9 review of Anshu78780/json, Spyou/Zangetsu,
   truelockmc/streambert; also the owner's reference app KiduyuTv_final). Ideas may be re-implemented clean-room only.
   The json repo publishes live third-party session cookies: never copy or use them. (`docs/RESEARCH_1.9.md`)
3. **Do not build the "Live TV feature list"** (XMLTV EPG + Firebase + Schedule/My Channels + scrapers) the owner said came
   from another app. The 2.0 now/next guide is Show's own design on public guide data, chosen from competitor research.
4. **Never include VLC code or assets.** VLC was studied (REA) only to model behaviour (`docs/VLC_ANALYSIS.md`).
5. **Embeds never become backup links** and are filtered from the Media3 queue (1.5.4).

## Architecture

6. **Hand-rolled `AppGraph` service locator, no DI framework.** Small graph, no reflection, trivially swapped in tests. (`ShowApp.kt`)
7. **SharedPreferences, not Room.** Data is small (lists of ids, settings, JSON blobs). Revisit if a full EPG grid needs
   indexed queries. (`DATABASE.md`)
8. **Movies tab is independent of Live TV** (own package `vod/`, prefs, ViewModel, player). Shares only design system, HTTP and Coil. (1.6)
9. **Favourites resolve against the unfiltered catalog**, so hiding geo-blocked/hidden channels never deletes saved items. (`MainViewModel`)
10. **`Channel.identity`** (tvg-id feed or normalised name) instead of URL-hash ids, because iptv-org rotates links. (1.5)
11. **Guide matching key = letters+digits before '@'**, because guides spell ids differently (`Aaj.Tak.in` vs `AajTak.in@SD`). (2.0, `EpgIndex.key`)
12. **Guide source: epgshare01 country files**, not IPTV-EPG.org (its India file was all "No Data" on 2026-11-03) and not
    iptv-org/epg (stopped hosting ready-made guides in 2023). Viewer can add any https XMLTV. (2.0)
13. **Guide window now−2 h…now+26 h, streaming pull parser, 12 h cache**: bounded memory on TV sticks. (2.0)
14. **Backup to a user-owned file, no account/cloud sync**: research showed users want sync but optional; no server to run. (2.0)
15. **Hidden channels are stored by identity**, so they stay hidden across link rotation. (2.0)

## Playback

16. **Media3 ExoPlayer** with OkHttp data source; live tuning: min 20 s, max 50 s, start 1.5 s, rebuffer 5 s, live speed ≤1.0,
    auto step-down after 2 stalls in 60 s. (`StreamEngine.kt`, `docs/STREAMING_1.5.md`)
17. **`WAKE_LOCK` permission is mandatory** for `WAKE_MODE_NETWORK` (the 1.1.0 Play crash).
18. **Stop playback in the background** (except real PiP) and cancel retries; keep the screen on only while playing. (1.5.3)
19. **VOD: retry the same rendition on transient errors, skip immediately on 4xx/codec/container errors; remember bad renditions 14 days.** (1.9)

## UI

20. **Strictly black and white**; only `ShowPrimaryButton`/`ShowSecondaryButton`; `Danger` is the only hue. Owner's choice (1.2).
21. **Retro-TV logomark** (owner's drawing) replaced the clapperboard in 1.4. (`res/drawable/ic_show_mark.xml`)
22. **No Haze / backdrop blur in pager or NavHost** (1.5.1 grey panel); `liquidGlass` draws without a backdrop.
23. **Hero pager pages must `clipToBounds`** (real cause of the 1.5.2 overlay).
24. **Glass only on tab bar, logomark and Play buttons**; brand bar solid black on scroll.

## Security

25. Playlists, guides and the allowlist are **https only**; playlist client never follows https→http; cleartext only for media.
26. **User CAs not trusted** (system only). `allowBackup=false`, data extraction excluded.
27. **Tokens in Android Keystore** (AES-GCM); Jellyfin password never stored. PIN as salted PBKDF2.
28. **Backups never contain secrets** (`Backup.FILES` exclusion sets).

## Process

29. **Every release**: bump `versionCode`/`versionName`, CHANGELOG entry (first section = release notes), push tag `vX.Y.Z`;
    CI publishes the APK. Skip numbers freely (there is no 1.7.0).
30. **CI is the source of truth for builds**; the owner's sandbox is ARM64 with tight RAM (local Gradle often OOMs).
31. **Commit identity** `Hemanth Kundrapu <183790673+Hem456anth@users.noreply.github.com>` (GitHub email privacy blocks others).
