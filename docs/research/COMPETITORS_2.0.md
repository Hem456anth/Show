# Show 2.0: Competitor & User-Feedback Research

_Researched 3 Nov 2026 (IST). Sources were opened with web_fetch unless marked ◐. Nothing here is invented. Where a feature could not be confirmed, it is marked `?`._

**Scope:** TiviMate, IPTV Smarters Pro, OTT Navigator, Televizo, Kodi + PVR IPTV Simple Client, VLC for Android, Jellyfin for Android TV (official), Findroid, Plex, Tubi, Pluto TV, Stremio. The comparison point is **Show**: Android / Android TV, Kotlin + Media3 + Compose. Its sources are iptv-org M3U, custom HTTPS M3U, Internet Archive public-domain films and the user's own Jellyfin server.

---

## 0. Legend & caveats

| Mark | Meaning |
|---|---|
| ✅ | Confirmed on a primary page I opened (official site, store listing, official docs or repo) |
| 💲 | Confirmed, but only in the paid tier |
| ◐ | Seen only in a search excerpt or on a third-party/SEO page. Treat it as likely, not confirmed |
| ❌ | Confirmed absent (official source says no, or the vendor removed it) |
| — | Not applicable to this product |
| ? | Not established either way |

**Important caveats**
- The IPTV-player space is full of SEO and reseller sites (e.g. "tivimate.me", "tvimate.co", "iptvsmarters" lookalikes) that sell IPTV subscriptions. I treated these as **third-party**. They are only cited for prices and marked ◐.
- **IPTV Smarters:** the feature list comes from `getiptvsmarters.com/features`. I could **not** confirm that this domain belongs to the original developer (iptvsmarters.com is the long-standing site). Treat that column as moderately reliable.
- **OTT Navigator:** the original app (SIA Scillarium) left Google Play in 2023 (AppBrain). A **different developer (AERONOXA)** now publishes an app with the same name on Play. All OTT Navigator features below come from the original developer's docs at `ottnav.github.io`, not from the AERONOXA listing.
- Prices change by region. Only Plex's Remote Watch Pass and Stremio prices were read on official pages.

---

## 1. Competitor profiles (short)

| App | Platform | Model / price | Notable UX patterns |
|---|---|---|---|
| **TiviMate** | Android TV / Google TV / Fire TV. Site says "not optimized for phones and tablets" | Free (1 playlist) + Premium. Reported at ~$9.99/yr or ~$33.99 lifetime for 5 devices ◐ (third-party, e.g. store.grapevine.is, genovatv.net) | Cable-style grid EPG, remote-first. Users praise the UI and complain about EPG regressions and long gaps between updates |
| **IPTV Smarters Pro** | Cross-platform (Android, Android TV, iOS, smart TVs) ◐ | ? (not verified) | Section-based home (Live / Movies / Series), multi-screen, external-player hand-off |
| **OTT Navigator** (orig.) | Android TV, Google TV, Fire TV, phones, tablets, Chromebooks. Remote, touch or mouse | Free core + Premium (per-device slots via OttNav Companion). Play TV build IAP $1.49–$9.99 ◐ | Highly customisable: several guide layouts, folds duplicate channels, drops SD duplicates, "Studio mode" multi-screen |
| **Televizo** | Android phone, tablet, TV | Free with ads + one-time Premium (5 devices, 1-hour free trial) | Simple, fast. Recent update says guide and "Full search" got much faster on low-end devices |
| **Kodi + PVR IPTV Simple** | Kodi everywhere (incl. Android / Android TV) | Free, GPL-2.0 | M3U + XMLTV with heavy configuration. Catch-up and timeshift through `inputstream.ffmpegdirect` |
| **VLC for Android** | Android, Android TV, ChromeOS | Free, no ads, no IAP, collects no data | General player: network streams (HLS/DASH), shares, media library |
| **Jellyfin for Android TV** | Android TV / Fire TV | Free, OSS | Media segments (Skip / Ask to skip / Nothing), trickplay (experimental), revamped subtitles |
| **Findroid** | Android phone/tablet. **Android TV is still "planned"** | Free, GPL-3.0 | Native Material UI. ExoPlayer + mpv, downloads, media-segment skip button + auto-skip |
| **Plex** | Everywhere | Free local playback. Remote Watch Pass $2.99/mo or $29.99/yr (regular price). Plex Pass (price didn't load on plans page). Free ad-supported Live TV | 2026 TV-app redesign drew heavy backlash, then partial rollback (left sidebar returned) |
| **Tubi** | Everywhere | Free, ad-supported (FAST/AVOD) | Up to 8 accounts per device, Kids Accounts with age rating + 4-digit PIN, guest Kids Mode |
| **Pluto TV** | Everywhere | Free, ad-supported | Live-channel guide + on-demand, favourite channels, watchlist, resume across devices. **Kids Mode removed in the 2026 redesign** |
| **Stremio** | Windows/Mac/Linux, Android, Android TV, web | Free. Optional "Supporter" $39.99/yr or $199.99 lifetime | Add-on catalogue model, cross-device progress sync, Trakt scrobbling. Supporter perks: profiles, child-safe profiles, download manager |

---

## 2. Competitor matrix

### 2a. IPTV players (vs Show's Live TV tab)

| Feature | **Show** (1.9 → 2.0) | TiviMate | IPTV Smarters | OTT Navigator | Televizo | Kodi + IPTV Simple | VLC |
|---|---|---|---|---|---|---|---|
| EPG / guide | ❌ → ✅ now/next (2.0) | ◐ (grid guide per every review; homepage lists "search… shows") | ✅ | ✅ | ✅ | ✅ (XMLTV, gz/xz) | ❌ |
| Multiple EPG sources | ❌ → ✅ up to 4 countries + own XMLTV (2.0) | ◐ | ? | 💲 | ✅ (users add XMLTV URLs; review) | ✅ (multiple M3U/XML pairs, Kodi 20+) | — |
| Catch-up / archive | ❌ | ✅ (💲 ◐) | ✅ | ✅ (free) | ✅ | ✅ (many catch-up modes) | ❌ |
| Timeshift (pause/rewind live) | ? | ❌ per users ("timeshift… the one glaring feature missing") | ? | ? | ? | ✅ (ffmpegdirect) | ? |
| Recording / DVR | ❌ | ✅ (💲 ◐) | ? | 💲 | ? | ? (not in addon docs) | ❌ (VLC Android "only does media playback") |
| Multiview | ❌ | ✅ (💲 ◐) | ✅ ("Multi-Screen / Multi-View") | 💲 ("Studio mode") | ◐ | ? | ❌ |
| Parental PIN / lock | ❌ → ✅ (2.0) | ✅ (💲 ◐) | ✅ | 💲 (settings lock, per-channel codes) | 💲 (official) | ? | ? |
| Profiles | ❌ | ? | ✅ ("Multiple Users / Profiles") | 💲 | ? | ? | ? |
| Cast (Chromecast) | ❌ | ? | ◐ | 💲 ("Play on TV": Chromecast/DLNA) | ✅ (dev: "support is limited") | ? | ◐ (docs) |
| Downloads (offline) | — | — | ? | — | — | — | — (local files) |
| Subtitle selection | ✅ (VOD) | ? | ✅ | ✅ (+ OpenSubtitles, 💲) | ✅ | ✅ (Kodi) | ✅ |
| Audio track picker | ✅ | ? | ✅ | ? | ✅ | ✅ (Kodi) | ✅ |
| Resume / continue watching | ✅ (VOD) | ? | ✅ | 💲 (media library) | ? | ? | ◐ |
| Skip intro | ✅ (Jellyfin) | — | ? | — | — | — | — |
| External player | ✅ "Open in another app" hand-off (verified in code) | ◐ (users switch to VLC inside TiviMate) | ✅ | ? | ? | — | — |
| Search | ✅ (Search tab, category filter; verified in code) | ✅ | ✅ (global) | ✅ (title, actor, description ◐) | ✅ ("Full search") | ✅ (Kodi) | ✅ (library) |
| Favourites | ✅ | ✅ | ✅ | ✅ (live) / 💲 (media library) | ✅ | ✅ (Kodi) | ◐ |
| Hide / rename / reorder channels | ❌ → ✅ hide (2.0); no rename/reorder | 💲 ◐ | ? | 💲 | ❌ (user: "want the ability to hide channels… not there yet") | ✅ (custom groups file) | — |
| Backup / restore | ❌ → ✅ file export/import (2.0) | 💲 ◐ | ? | ◐ (FAQ mentions backup/restore) | 💲 | ? | — |
| Sleep timer | ✅ | ? | ? | 💲 (media library player) | ? | ? | ? |
| PiP | ✅ | ? | ✅ | 💲 | ? | — | ✅ |
| Auto frame-rate | ? | 💲 ◐ (5.2.0 notes, user-reported) | ? | 💲 | ? | ? (Kodi has it, not verified here) | ? |
| Android TV support | ✅ | ✅ (TV-only) | ✅ ◐ | ✅ | ✅ | ✅ | ✅ |
| Ads | none (verified in code: no ads or analytics) | ? (sources conflict) | ? | free tier: ads in UI ◐ | free tier ✅ ads; Premium removes them | none | none (official) |
| Price | Free / OSS | Free + Premium (~$9.99/yr, ~$33.99 lifetime ◐) | ? | Free + Premium (device slots) | Free + one-time Premium (~€10 ◐) | Free | Free |

### 2b. Media-server clients, FAST services and Stremio (vs Show's Movies & Series tab)

| Feature | **Show** (today) | Jellyfin ATV | Findroid | Plex | Tubi | Pluto TV | Stremio |
|---|---|---|---|---|---|---|---|
| EPG / guide | ❌ | ◐ (Live TV guide prefs + Live TV programme info in 0.19 notes) | ? | ✅ (free live TV; OTA guide with Plex Pass + tuner) | ◐ (Live TV section exists) | ◐ ("next 12 hours of Live content on the guide", Play notes excerpt) | — |
| Catch-up | ❌ | ? | — | ❌ for free Live TV ("no pausing, rewinding… licensing") | ? | ? | — |
| Recording | ❌ | ◐ (server DVR; Wholphin lists "Live TV & DVR") | — | 💲 (OTA only, tuner + antenna). ❌ for free channels | — | — | — |
| Multiview | ❌ | ? | ? | ? | ? | ? | ? |
| Parental PIN | ❌ | ? | ? | 💲 ("parental controls", Plex Home / managed accounts) | ✅ (Kids Accounts, 4-digit PIN, age rating) | ❌ (Kids Mode removed 2026) | 💲 ("Child-safe profiles") |
| Profiles | ❌ | ? (server users) | ? | ✅ (Plex Home / managed accounts) | ✅ (up to 8 per device) | ? | 💲 (up to 6) |
| Cast | ❌ | ? | ❌ (planned) | ◐ (Live TV Chromecast on iOS/Android) | ? | ? | ✅ (desktop + Android) ◐ |
| Downloads | ❌ | ? | ✅ | 💲 (personal media only) | ◐ ❌ (PCMag excerpt: no downloads) | ? | 💲 (download manager) |
| Subtitles | ✅ | ✅ (revamped; PGS, SRT positioning) | ✅ (SRT/VTT/ASS/PGS; mpv styled ASS) | ✅ (forum: in-player styling removed in new app) | ? | ◐ (users report inconsistency) | ✅ |
| Audio tracks | ✅ | ✅ | ✅ | ✅ | ? | ? | ✅ ◐ |
| Resume | ✅ | ✅ | ✅ | ✅ ("rewind on resume", 💲) | ? | ✅ (when registered) | ✅ (cross-device) |
| Skip intro | ✅ (Jellyfin segments) | ✅ (Skip / Ask / Nothing) | ✅ (button + auto) | 💲 (personal media only) | — | — | ? |
| External player | ? | ? | — (built-in mpv option) | ? | — | — | ◐ ("Always start video in external player", Android TV) |
| Search | ✅? | ◐ (users: "hit-or-miss") | ✅ ◐ | ✅ | ✅ ◐ | ✅ (some devices) | ✅ |
| Favourites / watchlist | ✅ | ✅ | ✅ | ✅ | ✅ ◐ (watchlist) | ✅ (channels + watchlist) | ✅ (library) |
| Trakt | ✅ | ? | ? | ? | — | — | ✅ (scrobbling) ◐ |
| Android TV | ✅ | ✅ | ❌ (planned) | ✅ | ✅ | ✅ | ✅ |
| Ads | none? | none | none | Free Live TV / on-demand: ads (Plex Pass doesn't remove them) | ✅ ads | ✅ ads | none (app) |
| Price | Free / OSS | Free | Free | Free + Remote Watch Pass ($2.99/mo or $29.99/yr) / Plex Pass | Free | Free | Free + Supporter ($39.99/yr or $199.99 lifetime) |

### 2c. Where Show already stands out
- **Only one of these that combines a legal, zero-setup live source (iptv-org) with a Jellyfin client and public-domain VOD** in a single Android TV app. The IPTV players ship no content and need a provider. Jellyfin and Plex clients need a server.
- Show already has **skip intro (Jellyfin segments), Trakt sync, sleep timer, quality picker, audio picker, PiP, backup links and buffer presets**. That parity with Findroid / Jellyfin ATV took paid tiers to reach in TiviMate and OTT Navigator.
- Biggest gaps against IPTV players: **EPG, catch-up/timeshift, parental PIN, profiles, cast, multiview**.

---

## 3. Top 10 recurring user pain points (with evidence)

1. **EPG silently fails ("No information", "updated for 0 channels"), often after an app update.**
   - "the epg update status shows updated for 0 channels… Normally Tivimate will download, extract and apply but its not getting past the download stage." (r/TiviMate) https://www.reddit.com/r/TiviMate/comments/1ckm6f8/epg_information_missing
   - "it says successfully updated with current date and time, but still no information.." (same thread)
   - Televizo: "EPG is almost impossible to update and can't be seen for anything but the watched channel" (Play review) https://play.google.com/store/apps/details?id=net.televizo.companion&hl=en
2. **Free public playlists rot: many channels go dead or get geo-blocked. This matters directly to Show because it uses iptv-org.**
   - "I loaded the Czech playlist [iptv-org]… It worked fine for a few days, but now most of the channels have gone dead." (r/TiviMate) https://www.reddit.com/r/TiviMate/comments/1ft1rag/iptvorg_playlist_not_working_on_most_channels
   - A contributor scanned 10,769 iptv-org index links: "66.5%… work fine and the other 33.5%… don't work." (Dec 2025) https://github.com/iptv-org/iptv/issues/29860
3. **Buffering / periodic freezes that users blame on the player, not the source.**
   - "Every 5 minutes… Tivimate is buffering for about 10-15 seconds… same provider… with MyOnlineTV2 and this is not occuring!" https://www.reddit.com/r/TiviMate/comments/15a3qiy/tivimate_buffering_recently_buffering_but_not
   - "I got tired of the freezing that all the free IPTV players had." (Televizo Play review) https://play.google.com/store/apps/details?id=com.ottplay.ottplay&hl=en_US
4. **Sluggish TV UI / input lag with a remote.**
   - "App feels laggy as hell… switching between episodes it takes 1-2s. I have Nvidia Shield Pro" (Plex forum) https://forums.plex.tv/t/new-tv-app-feedback/941835
   - "The remote control navigation is sluggish, with noticeable lag when scrolling through menus." (Jellyfin ATV) https://github.com/jellyfin/jellyfin-androidtv/discussions/4647
5. **D-pad focus and Back-button bugs.**
   - "back button closes app… you have to spam left nav multiple times and then right nav multiple times just to close the menu." / "the UI is done loading and focusses back on the default button." (Plex forum, link above)
   - "Finding a way back to anything from a streamed channel is hard work." (Televizo review, link in #1)
6. **Updates that remove features or regress, pushing users to downgrade or switch apps.**
   - "Updates can't be 1 step forward and 2 steps back. You can't just remove useful features and call it progress." (Plex forum)
   - "Loads of people are complaining… shouldnt be forced back to 4.7" (TiviMate EPG thread, #1)
   - Plex rolled back part of the redesign after backlash ◐ https://www.xda-developers.com/after-months-backlash-plex-rolling-back-controversial-big-screen-app-redesign/
7. **Ads on free/FAST services: frequency and repetition.**
   - Plex FAQ admits users see "the same ad so many times" and that Plex Pass will *not* remove ads https://support.plex.tv/articles/faq-live-tv-on-plex/
   - Pluto review: "Way too much ads… The ad breaks are long and frequent." ◐ (Play listing search excerpt, 9 Apr 2026)
8. **Subtitle/playback settings hard to reach or inconsistent.**
   - "Subtitle settings within player… burying them to app wide global setting is crazy." (Plex forum)
   - "on the firetv app the subtitles seem a bit inconsistent… sometimes it is there sometimes it isn't." (Pluto Play review) https://play.google.com/store/apps/details?gl=GB&hl=en-GB&id=tv.pluto.android
9. **Search that loses context or searches too broadly.**
   - "once I click on an item in the search results, then go back… it brings me to the channel category instead of back to my search… if the show is not currently live, it doesn't let me select the channel" (Televizo review, link in #3)
   - "when searching for EPG info I would like to see any results be for channels… I've chosen… instead of search through thousands upon thousands of channels." https://troypointinsider.com/t/tivimate-feature-wish-list/153806
10. **Clutter: oversized UI, promoted content and lost parental tools.**
    - "everything is just too big… I can now see just one of those [rows]" / "Promoted Content: I bought and use Plex for my own content" (Plex forum)
    - Pluto removed Kids Mode, "a feature that many families relied on" https://cordcuttersnews.com/pluto-tv-has-removed-a-popular-feature-from-its-free-streaming-service

_Also seen, outside the top 10:_ unreliable recording on some chipsets (TROYPOINT thread), 5-device licence caps (TROYPOINT), forced transcoding of EAC3 on Shield (Plex forum), fragile downloads (Findroid #1190).

---

## 4. Top 10 feature requests / unmet needs (with evidence)

1. **Timeshift: pause/rewind live TV.** "Rewind live TV (time-shift)" / "Without a doubt timeshift! It's the one glaring feature missing from tivimate." https://troypointinsider.com/t/tivimate-feature-wish-list/153806
2. **Sign in once and have everything sync (favourites, playlists, settings).** "Ability to login or sync quickly and everything is there, just like Stremio" (same thread). Counterpoint: Plex users want sync to be *optional* ("Favorites… syncing across devices should be optional") https://forums.plex.tv/t/new-tv-app-feedback/941835
3. **A working, scoped EPG** that refreshes reliably and lets users jump to a channel from a guide/search result (Televizo review; TiviMate EPG threads, §3 #1 and #9).
4. **Better search:** returns to results, limited to the user's own groups, searches EPG titles (Televizo review; TROYPOINT "Miki").
5. **Channel management:** hide, reorder, custom groups. "I want the ability to hide channels and it's not there yet." https://play.google.com/store/apps/details?id=net.televizo.companion&hl=en
6. **Auto-PiP on Back.** "add option to auto-pip when I back out" (Televizo review) https://play.google.com/store/apps/details?id=com.ottplay.ottplay&hl=en_US
7. **Parental controls / kids mode that actually lock.** Tubi offers PIN + age rating. Pluto's removal is described as leaving "parents with fewer built-in safeguards" (Cord Cutters News, link above).
8. **A skip button that stays usable (not an 8-second popup), plus configurable skip.** 12+ 👍: "The new 'Skip' button… is automatically hidden after 8 seconds. There is no way to skip after that." https://github.com/jellyfin/jellyfin-androidtv/issues/4177
9. **In-player subtitle styling and UI density controls** (poster size, rows visible, reduce animations, hide promoted rows) (Plex forum).
10. **Robust offline downloads (resumable, per season).** "The download process appears to be very fragile… could kill a download at 70%" (8 👍) https://github.com/jarnedemeulemeester/findroid/issues/1190

_Multiview_ is a headline paid feature (TiviMate, OTT Navigator, Smarters), but I found weak first-hand demand evidence in this pass. A third-party "ranked by real use" post puts it 8th of 10, "great on… big sports days" ◐ https://store.grapevine.is/blogs/news/tivimate-premium-features-ranked

---

## 5. What Show should add: prioritised for a small, legal-only OSS app

Constraints: legal sources only (iptv-org, custom HTTPS M3U, Internet Archive, user's Jellyfin), limited dev time, Kotlin/Media3/Compose. **Cheap** means roughly days, not weeks, using what already exists in Media3/Compose.

| # | Feature | Why (evidence) | Effort | Notes for Show |
|---|---|---|---|---|
| 1 | **Stream health: auto-skip dead channels, "last worked" badge, hide-broken toggle, auto-failover to backup links** | Pain #2 (≈1/3 of iptv-org links dead), #3 | **Cheap** | Show already has backup links. Add a lightweight HEAD/first-segment probe with a short timeout and cache results. Biggest perceived-quality win for an iptv-org app |
| 2 | **EPG (XMLTV) with iptv-org guide data: now/next first, grid later** | Gap vs every IPTV player; pain #1; request #3 | Medium (now/next **cheap**; full grid medium) | Match on `tvg-id`, which iptv-org playlists carry. Parse gz XMLTV off the main thread into Room. Make "updated N channels" visible and **fail loudly** (pain #1 is silent failure) |
| 3 | **TV-first navigation polish: predictable D-pad focus, Back always goes up one level, focus restore after load, no focus stealing** | Pains #4, #5 | **Cheap**–Medium | Compose for TV focus restorers + a back-stack audit. Add a "reduce animations" toggle (Plex complaint) |
| 4 | **Search that remembers context** (return to results, search within favourites/selected countries, search EPG titles once #2 lands) | Pain #9, request #4 | **Cheap** | Keep search state in the ViewModel; scope chips |
| 5 | **Channel management: hide, reorder favourites, custom groups** | Request #5 | **Cheap** | Local Room flags. Also counters the "thousands of channels" noise |
| 6 | **Parental PIN + optional kids profile** (lock settings, hide groups/categories such as iptv-org NSFW-flagged channels, PIN to exit) | Request #7; Tubi has it, Pluto dropped it | **Cheap** (PIN lock); profiles medium | iptv-org metadata includes an `is_nsfw` flag in its channels database ◐ (not re-verified this pass). Store the PIN hashed |
| 7 | **Persistent skip-intro button + per-segment action (Skip / Ask / Nothing)** | Request #8 (Jellyfin #4177) | **Cheap** | Show already reads Jellyfin segments. Keep the button in the controls overlay for the whole segment |
| 8 | **Timeshift for live (pause/rewind within a buffer window)** | Request #1 | Medium | Media3 can seek within an HLS live window when the stream exposes a DVR window. Local ring-buffer recording is more work. Start with "pause live = keep buffering" where the source allows it |
| 9 | **Backup/restore + optional sync of favourites/settings via a user-owned file (export/import JSON, optionally to Jellyfin or Drive)** | Request #2 (with "optional" nuance) | **Cheap** (file export) / Medium (cloud) | Avoids running a server. Respects the users who want sync to be optional |
| 10 | **Auto-PiP on Back / Home** | Request #6 | **Cheap** | Show has PiP. Add `setAutoEnterEnabled` (Android 12+) plus a setting |
| 11 | **In-player subtitle styling (size, colour, background, position)** | Pain #8, request #9 | **Cheap** | Media3 `CaptionStyleCompat` on SubtitleView |
| 12 | **Chromecast (phone build)** | Gap (Televizo, OTT Nav 💲, Stremio have it) | Medium | Media3 `CastPlayer`. Works for plain HTTPS HLS. Some iptv-org streams need headers or are HTTP-only and won't cast. Show cast eligibility per channel |
| 13 | **Catch-up** | Gap | Not worth it now | iptv-org streams generally lack provider archives; only custom M3Us with `catchup` tags would benefit. Could support the `catchup`/`catchup-source` M3U tags later (spec in the Kodi IPTV Simple README) |
| 14 | **Downloads (Internet Archive public-domain films; Jellyfin items)** | Request #10 | Medium | Legal for public-domain IA items. Use Media3 `DownloadManager`, which is resumable by design and directly addresses Findroid #1190 |
| 15 | **Multiview (2×2)** | Paid-tier marquee elsewhere; weak demand evidence | Expensive | Several decoders strain low-end TV sticks. Defer; maybe 2-up on phones/tablets first |
| 16 | **Profiles** | Tubi/Plex/Stremio have them | Medium | Do after the PIN (#6). Separate favourites/history per profile |

**Suggested 2.0 cut (cheap and high-impact first):** 1 → 3 → 4 → 5 → 7 → 10 → 11 → 6 (PIN) → 2 (now/next) → 9. Then 2.x: full EPG grid, timeshift, Cast, downloads.

---

## 6. Source list (opened unless marked ◐)

**Official / primary**
- TiviMate: https://tivimate.com/
- IPTV Smarters features (ownership unconfirmed): https://getiptvsmarters.com/features
- OTT Navigator: https://ottnav.github.io/faq/basics/what-is-ott-navigator.html · https://ottnav.github.io/faq/premium/what-premium-unlocks.html · ◐ https://ottnav.github.io/faq.html · ◐ https://www.appbrain.com/app/ott-navigator-iptv/studio.scillarium.ottnavigator
- Televizo: https://play.google.com/store/apps/details?id=com.ottplay.ottplay&hl=en_US · https://www.televizo.net/premium-version.html · https://play.google.com/store/apps/details?id=net.televizo.companion&hl=en
- Kodi IPTV Simple: https://github.com/kodi-pvr/pvr.iptvsimple
- VLC: https://play.google.com/store/apps/details?id=org.videolan.vlc&hl=en_US · ◐ https://wiki.videolan.org/Android_Checklist · ◐ https://docs.videolan.me/vlc-android-user/video/video_explorer.html
- Jellyfin ATV: https://jellyfin.org/posts/androidtv-v0.18.0 · ◐ https://github.com/jellyfin/jellyfin-androidtv/releases/tag/v0.19.0 · https://github.com/jellyfin/jellyfin-androidtv/issues/4177 · https://github.com/jellyfin/jellyfin-androidtv/discussions/4647
- Findroid: https://github.com/jarnedemeulemeester/findroid/ · https://github.com/jarnedemeulemeester/findroid/issues/1190
- Plex: https://www.plex.tv/plans/ · https://support.plex.tv/articles/faq-live-tv-on-plex/ · https://forums.plex.tv/t/new-tv-app-feedback/941835 · ◐ https://www.plex.tv/tv/
- Tubi: https://tubitv.com/help-center/App-Features-and-Settings/articles/42331260335643
- Pluto TV: https://play.google.com/store/apps/details?gl=GB&hl=en-GB&id=tv.pluto.android · https://cordcuttersnews.com/pluto-tv-has-removed-a-popular-feature-from-its-free-streaming-service
- Stremio: https://www.stremio.com/plans · ◐ https://www.stremio.com/ · ◐ https://blog.stremio.com/stremio-tech-update-79-stremio-android-tv-android-mobile-updated/ · ◐ https://blog.stremio.com/stremio-for-android-tv-now-in-google-play-store/
- iptv-org: https://github.com/iptv-org/iptv/issues/29860

**User feedback**
- https://www.reddit.com/r/TiviMate/comments/1ckm6f8/epg_information_missing
- https://www.reddit.com/r/TiviMate/comments/15a3qiy/tivimate_buffering_recently_buffering_but_not
- https://www.reddit.com/r/TiviMate/comments/1ft1rag/iptvorg_playlist_not_working_on_most_channels
- https://troypointinsider.com/t/tivimate-feature-wish-list/153806
- ◐ https://www.reddit.com/r/PleX/comments/1wzs1kf/new_android_tv_app_design_is_terrible_give_us_an/
- ◐ https://www.xda-developers.com/after-months-backlash-plex-rolling-back-controversial-big-screen-app-redesign/

**Third-party (prices / context only, ◐)**
- https://store.grapevine.is/blogs/news/tivimate-premium-buy-safely · https://www.genovatv.net/en/iptv-apps/tivimate · https://www.genovatv.net/en/iptv-apps/televizo · https://streamvega.com/guides/best-iptv-player-for-firestick/ · https://store.grapevine.is/blogs/news/tivimate-premium-features-ranked

## 7. Gaps / not established
- IPTV Smarters price and official domain; TiviMate's official price (no developer page lists it); Plex Pass price (the plans page didn't render it).
- Whether TiviMate's free tier shows ads (sources conflict).
- Tubi offline downloads (only a PCMag excerpt; the page redirected on fetch).
- r/cordcutters, r/AndroidTV and r/IPTV threads were not individually opened this pass. Evidence leans on r/TiviMate, Plex forum, GitHub issues, TROYPOINT and Play reviews.
- Show's own "Ads", "Search" and "External player" cells are marked from the brief only; verify against the repo.
