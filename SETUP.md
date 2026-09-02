# Setup

Everything needed to go from this repo to an app running on the phone. Nothing here is built
yet -- this is the checklist the first session follows.

## Machine

Windows, which is what Usman runs.

| Need | Get | Note |
|---|---|---|
| **Android Studio** | latest stable | Bundles the SDK, the emulator and the Gradle integration |
| **JDK 21** | bundled with Android Studio | Do not install a second JDK and confuse the toolchain |
| **Android SDK** | API 36 (compile/target), API 29 (min) | ADR 0001 sets minSdk 29 |
| **Git** | already present | |
| **adb** | in the SDK's `platform-tools` | Add it to `PATH`; every measurement in the budget uses it |

No Python is needed for the app. The predecessor toolkit stays a separate repo and remains the
laboratory for rule development (see [`docs/09-inheritance.md`](docs/09-inheritance.md)).

## Project shape

Modules per [`docs/01-architecture.md`](docs/01-architecture.md). The four `core-*` modules carry
no Android dependency, which is what makes them testable in milliseconds on the JVM.

```
earshot/
  app/                 wiring, DI, manifest
  core-domain/         money, accounts, records, budgets    (pure Kotlin)
  core-parsing/        rule packs and the parser engine     (pure Kotlin)
  core-pipeline/       merge ladder, account resolution     (pure Kotlin)
  core-intelligence/   classifiers, forecasts, the critic   (pure Kotlin)
  data/                Room over SQLCipher
  capture/             notification listener, SMS
  sync/                integrations, import, export
  ui/                  Compose screens and the design system
  widgets/             Glance
```

**Package id: to be decided before the first commit of Kotlin.** It cannot be changed after
publishing. It should be a reverse domain Usman controls; if no domain is registered yet, that is
the moment to register one rather than pick something unowned.

## Dependencies, and why each

Everything below is chosen in [`docs/05-design-research.md`](docs/05-design-research.md). The rule
is: if Material 3 has it, use it and theme it.

| Purpose | Library |
|---|---|
| UI | `androidx.compose.material3` with the expressive APIs |
| Navigation | `androidx.navigation:navigation-compose`, type-safe routes |
| Storage | `androidx.room` + `net.zetetic:sqlcipher-android` |
| Background | `androidx.work:work-runtime-ktx` |
| HTTP | `com.squareup.okhttp3` + `kotlinx-serialization-json` |
| Widgets | `androidx.glance:glance-appwidget` |
| Charts | `com.patrykandpatrick.vico` |
| Biometrics | `androidx.biometric` |
| Tests | JUnit, Robolectric for the parser and merge suites |

**Deliberately absent:** analytics, crash reporting, attribution, ads. Nothing that sees user data
leaves the device except an integration the user configured. That is a hard rule, not a default.

**Record every dependency's licence in `THIRD-PARTY.md` as it is added.** See
[`LICENSING.md`](LICENSING.md) -- reconstructing that later is unpleasant, and SQLCipher in
particular needs its terms read before any commercial release.

## Build configuration

- `arm64-v8a` only via `abiFilters`. One known device; it halves the native payload.
- R8 full mode with resource shrinking.
- A Baseline Profile once there is a startup path worth profiling.
- `allowBackup=false`, `usesCleartextTraffic=false`, `dataExtractionRules` denying cloud and
  device-to-device transfer.

## Device preparation, once

The vivo X200 Pro runs OriginOS 6 (Android 16). Several of these cannot be requested by any API
and have to be done by hand. All of them are why the Google Pay listener quietly died.

**Permissions**

1. Notification access: Settings -> Notifications -> Notification access -> enable Earshot.
2. SMS is **hard-restricted** for sideloaded apps. The toggle is greyed out until:
   App info -> three-dot menu -> **Allow restricted settings** -> Permissions -> SMS -> Allow.
3. Location, if enrichment is on: "Allow all the time" is a **separate** trip to settings on
   Android 11+ and cannot be requested in the same dialog as foreground location.

**vivo background management** -- none of this is requestable:

4. Settings -> More settings -> Applications -> **Autostart**: enable.
5. Settings -> Battery -> **High background power consumption**: allow.
6. App info -> Battery -> Battery optimisation: **Not optimised**.
7. Recents -> lock the app so a clear-all does not kill it.
8. App info -> **Pause app activity if unused**: off, or Android revokes the permissions.

The app's daily health check detects the *symptoms* of these lapsing. It cannot fix them.

## Installing

```
gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Sideloaded. Play Store publication is out of scope for now and is a real question later: Play
forbids these SMS permissions unless the app is the default SMS handler.

## Measuring the budget

The budget in [`docs/04-roadmap.md`](docs/04-roadmap.md) is a set of numbers, and a number that
is not measured is a wish.

```
adb shell dumpsys batterystats --reset
# use the phone normally for a day
adb shell dumpsys batterystats > stats.txt      # then Battery Historian
adb shell dumpsys meminfo <package>             # resident memory
adb shell am start -W <package>/.MainActivity   # cold start
```

Targets: under 0.5% battery per day, under 45 MB idle, under 15 MB installed before any model,
cold start under 400 ms. A regression against these is a bug, not a tradeoff.

## What the first session does

M1 from the roadmap, in order. Nothing captures anything yet.

1. Create the Gradle project and the module structure above.
2. Room over SQLCipher with the key in the Keystore. **Verify the database is genuinely encrypted
   and that a reinstall loses it** -- do not assume, open the file.
3. The design system as real Compose components, from the chosen direction.
4. Accounts, records, categories, labels, transfers. Manual entry only.
5. Import and export. **Export ships in M1**; a milestone with broken export is not done.

That produces a usable, private, manual expense tracker. Unexciting, and everything else stands
on it.

## Before any of it

Three decisions are still open and two of them are cheap now and expensive later:

- **Package id and domain.** Cannot be changed after publishing.
- **Design direction** -- Expressive, Paper or Signal. The canvas exists to settle it.
- **Trademark clearance on Earshot**, in classes 9 and 36. Store search is not clearance.
