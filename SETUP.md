# Show: environment setup

## Requirements

| Tool | Version | Source of truth |
|---|---|---|
| JDK | 17 (CI) — 21 also works | `.github/workflows/android.yml` (`java-version: '17'`), `compileOptions` = 17 |
| Gradle | 8.11.1 via wrapper (`./gradlew`) | `gradle/wrapper/gradle-wrapper.properties` |
| Android Gradle Plugin | 8.7.3 | `build.gradle.kts` |
| Kotlin + Compose compiler plugin | 2.0.21 | `build.gradle.kts` |
| Android SDK | Platform 35, Build-Tools 35.0.0 | `app/build.gradle.kts` (`compileSdk = 35`, `buildToolsVersion = "35.0.0"`) |
| Device / emulator | Android 8.0+ (minSdk 26), target 35 | `app/build.gradle.kts` |

No API keys or accounts are needed to build, test or run. Optional keys are listed in `API.md` → "Credentials".

## First build

```bash
git clone https://github.com/Hem456anth/Show.git && cd Show
echo "sdk.dir=/path/to/Android/Sdk" > local.properties    # or export ANDROID_HOME; local.properties is git-ignored
./gradlew :app:testDebugUnitTest       # JVM + Robolectric suite (Robolectric uses sdk=34, app/src/test/resources/robolectric.properties)
./gradlew :app:assembleDebug           # app/build/outputs/apk/debug/
./gradlew :app:assembleRelease         # R8-minified; debug-key signed unless SHOW_KEYSTORE_* is set
adb install -r app/build/outputs/apk/release/app-release.apk
```
Android Studio (Ladybug or newer): open the folder, let it sync, run the `app` configuration.

Build variants: `debug`, `release` (minify + shrink resources, `proguard-rules.pro`), `leak` (debug + LeakCanary,
applicationId suffix `.leak`, used by `audit.yml`).

## Optional build properties / environment

```bash
./gradlew :app:assembleRelease -PTMDB_API_KEY=<key> -PTRAKT_CLIENT_ID=<hex> -PTRAKT_CLIENT_SECRET=<hex>
# or the same names as environment variables
export SHOW_KEYSTORE_FILE=/abs/path/show-release.jks SHOW_KEYSTORE_PASSWORD=... SHOW_KEY_ALIAS=show SHOW_KEY_PASSWORD=...
```
Never commit keys or keystores (`.gitignore` already blocks `*.jks`, `*.keystore`, `keystore.properties`, `.env`, `local.properties`).

## Memory and ARM64 hosts

* `gradle.properties` sets `org.gradle.jvmargs=-Xmx3g`; unit tests run with `maxHeapSize = "2g"`.
* On a small machine use `./gradlew --no-daemon -Dorg.gradle.jvmargs=-Xmx2560m ...` (the daemon can be OOM-killed).
* **ARM64 Linux**: Google ships x86-64 `aapt2` only. Install `qemu-user` + amd64 libc, create a wrapper script named `aapt2`
  that runs Build-Tools' aapt2 under `qemu-x86_64`, and put `android.aapt2FromMavenOverride=/abs/path/aapt2` in
  `~/.gradle/gradle.properties` (or a dedicated `GRADLE_USER_HOME`).
* Robolectric tests on ARM64 need `@ConscryptMode(OFF)` and `@GraphicsMode(LEGACY)` (no aarch64 natives); existing suites already do this.

The owner's AI sandbox (`/workspace/work/...`, `env-setup.sh`) is ARM64 with little RAM; there, prefer CI (see `CONTRIBUTING.md`).

## Continuous integration (`.github/workflows/`)

| Workflow | Trigger | What it does |
|---|---|---|
| `android.yml` | push to `main`, tags `v*`, pull requests, manual | **build**: tests, release APK, `apksigner verify`, `SHA256SUMS.txt` → **install-smoke**: API 34 x86_64 emulator, install, launch `MainActivity`, crash check, screenshot → **release** (tags only): GitHub Release with APK, sums, first CHANGELOG section |
| `verify-free-tv.yml` | Mondays 02:30 UTC + manual | re-verifies Free-TV + embeds, commits `app/src/main/assets/verified_extra.json` if ≥300 pass |
| `audit.yml` / `audit-report.yml` | manual | device audit API 26–35, baseline vs candidate, LeakCanary; commits `docs/audit/<sha>/SUMMARY.md` |
| `screenshot.yml` | manual | installs latest release on a Pixel 6 API 34 emulator and commits `docs/screenshots/home*.png` |

Concurrency cancels an older run on the same ref. Job status: `https://api.github.com/repos/Hem456anth/Show/actions/runs/<id>/jobs`.

## Running and debugging

* Live reachability probe (no decoding): `python3 tools/probe_streams.py --sample 80`.
* In-app live diagnostic (real parser + Media3, needs network):
  `SHOW_LIVE_PLAYLIST=/path/index.m3u SHOW_LIVE_FILTER='^zee' SHOW_LIVE_OUT=/tmp/live.txt ./gradlew :app:testDebugUnitTest --tests '*LiveStreamDiagnostic'`.
* Free-TV verification: `python3 tools/verify_extra_sources.py` and `YT_API_KEY=... python3 tools/verify_embeds.py`.
* Jellyfin test server: `https://demo.jellyfin.org/stable`, user `demo`, empty password.
* Logs: `adb logcat | grep -i -E "show|ExoPlayer|Media3"`. Leak build: `./gradlew :app:assembleLeak`.
* Visual QA without a device: dispatch `screenshot.yml`, then `git pull` and open `docs/screenshots/`.
