# Setup

> **Amended 2026-11-20.** The module list, the dependency table and "What the first session
> does" below are superseded by [`docs/10-spec.md`](docs/10-spec.md) (three modules, versions
> proven by the first build, skeleton and delivery before anything else). The device
> preparation steps stand, with two corrections made in place.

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

**Package id: `com.usmankaissermoghal.earshot`**, decided 2026-11-20. It cannot be changed after
a build is installed.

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

## Signing

The release APK is signed from four Gradle properties, read by `app/build.gradle.kts`. They go in
the **user-level** `gradle.properties` (the Gradle user home, `.gradle/gradle.properties` under the
Windows user profile by default) and **never in the repo**. The build prints no path, alias or
password.

```
earshot.release.storeFile=<absolute path to the keystore file>
earshot.release.storePassword=<keystore password>
earshot.release.keyAlias=<key alias>
earshot.release.keyPassword=<key password>
```

- **All four set:** `:app:assembleRelease` signs the release APK (v2 and v3 schemes).
- **None set (or all blank):** the release APK is unsigned and the build logs one line saying so, so
  `build` and `check` work on a machine without the keystore. A property passed on the command
  line (`-P`) overrides the user-level one, and an empty value counts as unset.
- **Some but not all:** the build fails and names the missing properties. A named `storeFile` that
  does not exist also fails, naming the property.

**Back the keystore up somewhere that is not this machine.** The same certificate must sign every
build for ever. A build signed with a different certificate cannot be installed over the top, so it
needs an uninstall, and an uninstall destroys the database key and with it the data (ADR 0007).

## Device preparation, once

The vivo X200 Pro runs OriginOS 6 (Android 16). Several of these cannot be requested by any API
and have to be done by hand. All of them are why the Google Pay listener quietly died.

**Permissions**

1. **Both notification access and SMS are restricted settings for a sideloaded app.** First:
   App info -> three-dot menu -> **Allow restricted settings**. Until that is done both toggles
   are greyed out.
2. Then notification access: Settings -> Notifications -> Notification access -> enable Earshot;
   and SMS: App info -> Permissions -> SMS -> Allow.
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

Sideloaded, and in practice a signed release APK saved to `dist/` in the project folder
(`docs/11-build-protocol.md`). Play Store publication is out of scope for now. It is possible in
principle: Play lists "SMS-based money management" as a permitted exception for `READ_SMS` and
`RECEIVE_SMS`, granted case by case through the permissions declaration.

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

Two of the three decisions that were open here are closed, and one is deferred:

- **Package id and domain.** `com.usmankaissermoghal.earshot`, decided 2026-11-20.
- **Design direction.** Material 3 with a restrained theme and a Simple/Full depth setting
  (ADR 0010), which supersedes the three drawn directions.
- **Trademark clearance on Earshot**, in classes 9 and 36. Deferred to publication. Store search
  is not clearance.
