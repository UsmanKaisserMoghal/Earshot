# Third-party software

Earshot is proprietary (see `LICENSING.md`) and may later be opened under a non-commercial licence
with commercial use sold separately. Both depend on every dependency allowing **commercial
redistribution**, so each one is recorded here with its licence **as declared in its published POM**
(read from Google Maven and Maven Central on 2026-11-20, not from memory).

**Rules** (CLAUDE.md, Licence; spec section 2)

- A dependency is added to `gradle/libs.versions.toml` and to this file in the same change.
- No GPL and no AGPL, anywhere, including transitively. No analytics, crash reporting, attribution
  or advertising library, and nothing that bundles one.
- `gradlew check` enforces both: `verifyDependencyPolicy` (in `core`, `cli` and `app`) resolves the
  real dependency graph, reads every component's POM licence, and fails the build on a violation.
  See `buildSrc/src/main/kotlin/DependencyPolicyTask.kt`. A component whose POM gives no usable
  licence must be recorded by hand in `gradle/licence-overrides.properties`, and only after its
  terms were actually read (the entry carries the URL and the date).
- The gate tells three failures apart. **GPL/AGPL or a denylisted library**: a licence or policy
  finding. **POM read, no licence declared** (or an unrecognised one): a question for a person. **POM
  could not be retrieved**: reported as `NOT CHECKED`, never as "no licence", and not overridable.
  A POM is fetched as its own artifact, so this needs the network even when the dependency graph
  resolved from the Gradle cache; the gate asks three times before it fails. Proven to fail on an
  AGPL-only dependency, a denylisted analytics dependency, and a forbidden one arriving transitively
  through a library that is not itself denylisted (S1 report round 2).
- "Commercial redistribution" is **yes** when the licence permits shipping the binary inside a
  commercial product with only notice obligations.

The version column is the catalog's. The **Where** column says which module compiles or runs it
today; "declared" means the catalog and the policy gate know it, no module ships it yet.

## Build tooling (never shipped)

| Name | Version | Licence | Commercial redistribution | Where |
|---|---|---|---|---|
| Gradle | 9.9.2 | Apache-2.0 | yes (not redistributed) | wrapper |
| Android Gradle Plugin (`com.android.application`) | 9.5.1 | Apache-2.0 | yes (not redistributed) | app |
| Kotlin Gradle plugin (`kotlin.jvm`) | 2.4.21 | Apache-2.0 | yes (not redistributed) | core, cli |
| Kotlin Compose compiler plugin | 2.4.21 | Apache-2.0 | yes (not redistributed) | app |
| Kotlin serialization plugin | 2.4.21 | Apache-2.0 | yes (not redistributed) | core |
| KSP (`com.google.devtools.ksp`) | 2.3.14 | Apache-2.0 | yes (not redistributed) | declared |
| Room Gradle plugin (`androidx.room`) | 2.8.5 | Apache-2.0 | yes (not redistributed) | declared |
| Roborazzi Gradle plugin | 1.79.0 | Apache-2.0 | yes (not redistributed) | app (see screenshot tool) |

## Shipped in the APK or the CLI

| Name | Version | Licence | Commercial redistribution | Where |
|---|---|---|---|---|
| Compose BOM (`androidx.compose:compose-bom`) | 2026.06.01 (not the newest, see below) | Apache-2.0 | yes | app (pins every Compose artifact) |
| Compose UI (`androidx.compose.ui:ui`) | from the BOM (1.11.4) | Apache-2.0 | yes | app |
| Compose Material 3 (`androidx.compose.material3:material3`) | from the BOM (1.4.0) | Apache-2.0 | yes | app |
| Activity Compose (`androidx.activity:activity-compose`) | 1.13.0 | Apache-2.0 | yes | app |
| kotlinx-serialization-json | 1.13.0 | Apache-2.0 | yes | core (so cli and app) |
| kotlinx-coroutines-core | 1.11.0 | Apache-2.0 | yes | core (so cli and app) |
| Kotlin standard library | transitive of the above | Apache-2.0 | yes | all |

## Declared in the catalog, proven to resolve, not yet applied

These are resolved (never packaged) by `:app:verifyCatalogResolves`, and their whole transitive
graph is read by the licence gate, so a bad licence arrives as a failure today and not in the work
package that needs them. None of their code is in the APK.

| Name | Version | Licence | Commercial redistribution | Needed by |
|---|---|---|---|---|
| Navigation Compose (`androidx.navigation:navigation-compose`) | 2.9.8 (not the newest, see below) | Apache-2.0 | yes | L4 |
| Room runtime (`androidx.room:room-runtime`) | 2.8.5 | Apache-2.0 | yes | C1 |
| Room compiler (`androidx.room:room-compiler`, via KSP) | 2.8.5 | Apache-2.0 | yes | C1 (build time only) |
| WorkManager (`androidx.work:work-runtime-ktx`) | 2.12.0 | Apache-2.0 | yes | C2 |
| AndroidX Biometric (`androidx.biometric:biometric`) | 1.1.0 | Apache-2.0 | yes | C3 |
| SQLCipher for Android (`net.zetetic:sqlcipher-android`) | 4.20.0 | BSD-style, Community Edition (see below) | yes, with attribution | C1 |
| OkHttp (`com.squareup.okhttp3:okhttp`) | 5.5.1 | Apache-2.0 | yes | L6 |
| kotlinx-coroutines-android | 1.11.0 | Apache-2.0 | yes | C2 |

Notes on versions:

- **Two lines are deliberately not the newest stable.** The spec fixes `compileSdk 36` and only
  platform `android-36` is installed, but the newest stable Compose (BOM `2026.08.00` onward,
  Compose UI 1.12+, and Material 3 1.5.0 in BOM `2026.11.01`) and Navigation Compose 2.10.x declare
  `minCompileSdk 37` in their AAR metadata, and AGP refuses to build against them (the first
  `:app:check` failed on exactly this, 11 dependencies). Read from each AAR's
  `aar-metadata.properties`: Compose UI 1.11.4 and Material 3 1.4.0 (BOM `2026.06.01`) need 35;
  Navigation 2.9.8 needs 35; Activity Compose 1.13.0 needs 36; Room 2.8.5 needs 34; WorkManager
  2.12.0 needs 35. Moving to BOM `2026.11.01` and Navigation 2.10.2 needs `compileSdk 37` and the
  `android-37` platform, which is an owner decision (`targetSdk` can stay 36).
- **Biometric 1.1.0** is the newest *stable* release. `1.4.0-rc01` and a long-lived `1.2.0-alpha`
  line exist. The rule for the catalog is "latest stable", so C3 must decide whether it wants a
  pre-release and record why.
- **Glance and Vico are Phase 3** (spec section 14) and are deliberately absent.

## Tests (never shipped)

| Name | Version | Licence | Commercial redistribution | Where |
|---|---|---|---|---|
| JUnit 4 | 4.13.2 | EPL-1.0 | yes (not redistributed) | core, cli, app |
| Robolectric | 4.18.1 | MIT | yes (not redistributed) | app |
| ArchUnit | 1.5.1 | Apache-2.0 (bundles ASM under BSD) | yes (not redistributed) | core |
| AndroidX Test core | 1.7.0 | Apache-2.0 | yes (not redistributed) | app |
| AndroidX Test ext-junit | 1.3.0 | Apache-2.0 | yes (not redistributed) | app |
| Compose UI test (junit4, manifest) | from the BOM | Apache-2.0 | yes (not redistributed) | app |
| Roborazzi (`roborazzi`, `-compose`, `-junit-rule`) | 1.79.0 | Apache-2.0 | yes (not redistributed) | app |

**Why JUnit 4 and not JUnit 5:** Robolectric runs on the JUnit 4 runner, and one framework across
`core`, `cli` and `app` is one thing for each agent to learn. Parameterised tests, needed for the
ported selftest cases, exist in JUnit 4.

**Robolectric runs the tests against Android 14 (SDK 34), not 36.** Robolectric refuses an SDK 35 or
36 sandbox on Java 17 ("Android SDK 36 requires Java 21"), and the project's verified JDK is 17.
`app/src/test/resources/robolectric.properties` pins `sdk=34`. Anything that depends on Android 16
behaviour is verified on the device.

**One test-only transitive component is dual-licensed with a GPL option:**
`javax.annotation:javax.annotation-api:1.3.2`, pulled in by Robolectric. Its POM names one licence,
"CDDL + GPLv2 with classpath exception", which is the CDDL-or-GPL dual licence on a single line.
The CDDL option is the one relied on, it is never shipped (test classpath only), and the gate
reports it as a warning on every run so it stays visible. A component whose licences are GPL or
AGPL only still fails the build.

## SQLCipher: licence terms and what they require

Read at <https://www.zetetic.net/sqlcipher/license/> and its linked
`SQLCIPHER_COMMUNITY_EDITION_LICENSE.txt` on 2026-11-20. `net.zetetic:sqlcipher-android` is the
**Community Edition**.

- **Licence:** a BSD-style licence (three clauses: retain the copyright notice in source, reproduce
  it in binary distributions, and no use of the Zetetic name to endorse). Copyright (c) 2008-2026,
  ZETETIC, LLC. **Commercial use and redistribution are permitted.** It is not GPL, so nothing in the
  rest of the app is infected by it.
- **The attribution requirement is stricter than plain BSD.** Zetetic's licence page says the
  Community Edition "requires attribution and reproduction of license grants in the application
  interface and/or materials. This can be in an about or licensing screen in the application, in the
  product documentation on a website linked from the application, but must be a user accessible
  location."
  **Consequence for the build:** before the first APK that contains SQLCipher is delivered (WP-C1),
  the app needs a reachable place (the Settings screen is the natural one) that reproduces the
  copyright notice, the three conditions and the disclaimer, and the third-party notices below.
  This is not done in S1 because SQLCipher is not shipped yet.
- **Bundled components Zetetic names on the same page, whose notices travel with it:** SQLite (public
  domain, "This product includes software developed by the SQLite Project"), and OpenSSL (Apache-2.0
  or the dual OpenSSL/SSLeay licence, "This product includes software developed by the OpenSSL
  Project for use in the OpenSSL Toolkit"). C1 must reproduce those lines too.
- **The POM declares only a URL**, no licence name, so the gate cannot classify it by itself. It is
  recorded by hand in `gradle/licence-overrides.properties` with this reading and date.
- **The Commercial and Trial editions are different licences** (the trial prohibits redistribution
  and production use). Never swap the artifact for one from a different repository without
  re-reading this section.
- Native-library size on arm64 and raw-key open cost are UNVERIFIED until C1 measures them
  (`docs/context.md`).

## Compose screenshot test tool

**Chosen: Roborazzi 1.79.0** (Apache-2.0). Recorded because the spec leaves the choice to WP-S1.

| Candidate | Verdict |
|---|---|
| Roborazzi | Runs on Robolectric, which the app already needs, so there is one JVM test runtime and the screenshot tests run inside the same `gradlew check`. Supports light and dark and font scale through Robolectric qualifiers, which ADR 0010 requires at both depths. Records and verifies against committed reference images. |
| Paparazzi | Own layoutlib runtime, a second rendering stack beside Robolectric. Its stable line is 1.3.x; the 2.0 line is alpha. Not chosen. |
| Google's Compose Preview Screenshot Testing | First-party, but experimental, a separate `screenshotTest` source set, and a second toolchain beside Robolectric. Revisit when it is stable. |

**State at S1:** applied to `app`. Two screenshot tests (the empty themed surface, light and dark)
compare against reference images in `app/src/test/snapshots/` on every test run and every
`gradlew check` (`roborazzi.test.verify=true` in `gradle.properties`), with Robolectric native
graphics on JDK 17 and SDK 34. Proven to fail: changing the light surface token made the build fail
with `Roborazzi: ...empty-surface-light.png is changed`. References are updated deliberately with
`gradlew :app:recordRoborazziDebug`.

## Resolved transitive set

The exact resolved module list for each module is written by `verifyDependencyPolicy` to
`<module>/build/reports/dependency-policy/<module>.txt` on every `gradlew check`, with the licence
read from each POM. It is the authority for transitive versions; this file records direct
dependencies and tooling only.
