# Contributing to Show

Read `CLAUDE.md` (rules), `ARCHITECTURE.md` (where things are) and `DECISIONS.md` (what not to undo) first.

## Workflow

1. Branch from `main` (`feature/<name>` or `release-X.Y`).
2. Make the change with tests (see "Tests").
3. Run `./gradlew :app:testDebugUnitTest :app:assembleRelease`, or push the branch and run CI:
   `POST https://api.github.com/repos/Hem456anth/Show/actions/workflows/android.yml/dispatches` with `{"ref":"<branch>"}`
   (or open a pull request). Read failing job logs from `.../actions/jobs/<job id>/logs`.
4. When green: fast-forward `main`.
5. Release: bump `versionCode` and `versionName` in `app/build.gradle.kts`, turn `## Unreleased` into the new version's CHANGELOG section (the first
   section becomes the release notes), update `NOTICE.md` for new data sources or dependencies, update the docs below, then
   `git tag vX.Y.Z && git push origin vX.Y.Z`. CI publishes `Show-X.Y.Z.apk` + `SHA256SUMS.txt`.
6. Commit as `Hemanth Kundrapu <183790673+Hem456anth@users.noreply.github.com>` (other emails are rejected by GitHub's email privacy setting).

Docs to keep in sync on every change: `FEATURES.md`, `TASKS.md`, `CHANGELOG.md`, and `ARCHITECTURE.md` / `DATABASE.md` /
`API.md` / `DECISIONS.md` when the change touches them. A release-specific design note goes in `docs/`.

## Coding standards

* Kotlin official style (`kotlin.code.style=official`), 4-space indent, long lines tolerated (~140) as in existing code.
* KDoc on every public class explaining *why*, with the release that introduced it, e.g. `(2.0.0)`.
* Pure logic in small objects/classes with injected `clock`, `SharedPreferences`, `OkHttpClient` so it is testable
  (`ParentalStore(prefs, clock)`, `EpgRepository(client, dir, config, clock)`).
* State: `MutableStateFlow` inside a store/ViewModel, exposed as `StateFlow`; UI collects with `collectAsStateWithLifecycle()`.
* Never block the main thread: network/parsing on `Dispatchers.IO` / `Default`; repositories never throw to the UI (return a status).
* Wire new services in `AppGraph` (`ShowApp.kt`). Inside `AppGraph` **do not write `app.show.tv.…` fully-qualified names in
  expressions**: the `app` property shadows the package (broke 1.9.0 and 2.0.0 CI). Use imports.
* Network: https for anything that is not media; validate user URLs (`SettingsStore.validate`, `GuideStore.setCustomUrl`);
  cap download sizes; write files via `.part` then rename.
* Secrets: Keystore (`SecretStore`) for tokens; never log them; add any new secret key to the exclusion set in `Backup.FILES`.
* New persisted keys: default on read; add to `Backup.FILES` coverage; document in `DATABASE.md`.

## UI rules

* Only `ShowPrimaryButton` and `ShowSecondaryButton` (`ui/components/Buttons.kt`); colours from `ShowColors`; black and white
  only, `Danger` for errors.
* Every interactive element must work with a D-pad (use `Modifier.lift` / focusable components) and have a content
  description or text; add a `testTag` for anything a test touches.
* No Haze or backdrop blur inside the pager/NavHost; clip hero pager pages (`clipToBounds`).
* Keep `WAKE_LOCK` in the manifest; players stay non-exported.

## Tests

* Location: `app/src/test/java/app/show/tv/`. One suite per release for new behaviour (`Release200Test.kt` etc.).
* Robolectric suites: `@RunWith(AndroidJUnit4::class)`, `@Config(sdk = [34])`, `@ConscryptMode(ConscryptMode.Mode.OFF)`,
  `@GraphicsMode(GraphicsMode.Mode.LEGACY)`.
* Test functions must return `Unit`; with `runBlocking` write `fun x(): Unit = runBlocking<Unit> { ... }` (otherwise JUnit
  reports `InvalidTestClassError`).
* JSON parsing tests go in Robolectric suites (Android's `org.json` is stubbed in plain JVM tests).
* Compose UI tests: popups/bottom sheets need `performSemanticsAction(SemanticsActions.OnClick)`; screens with auto-advance
  use a manual `mainClock`.
* Network: `MockWebServer` (+ `okhttp-tls` for https). Real-data fixtures live in `app/src/test/resources/` (gzipped snapshots).
* Never call the live internet from default tests; opt-in diagnostics read env vars (`LiveStreamDiagnostic`).

## Content rule (non-negotiable)

Do not add unlicensed, scraped or pirated streams, piracy provider lists, or code copied from GPL/unlicensed streaming
projects. See `DECISIONS.md` #1–#5 and `NOTICE.md`.
