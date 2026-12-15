# Context -- current state

Updated 2026-11-20. This is the handover file. Read it second, after `CLAUDE.md`.

## Where things stand

**WP-S1 and WP-S2 merged 2026-11-20. Build 0.1 (1) is installed on the vivo and read back
(2026-12-15). S2 is closed.**

- S2 gave release signing from four user-level Gradle properties (`earshot.release.*`, see
  `SETUP.md`) and a version line read from the installed package. 31 tests (core 12, cli 1,
  app 18). `dist/earshot-0.1-1.apk` is 1,261,553 bytes, v3-verified, certificate SHA-256
  `437e5e35...1033b8`, `CN=Earshot`.

- S1 gave the three-module build, the version catalog, `THIRD-PARTY.md`, the licence gate, the
  architecture tests, the hardened manifest, manual DI and an empty themed activity. The
  conductor's own run of `gradlew clean build check :app:assembleRelease` exits 0: 29 tests
  (core 12, cli 1, app 16); the gate examined 14, 12 and 254 modules with 0 violations; the
  unsigned release APK is 1,149,861 bytes.
- **WP-E1 merged 2026-11-20.** `Money`, currency exponents, amount parser, normaliser, date and
  time parser, composed subject. `gradlew :core:check` green, 126 core tests. It was built from
  the spec alone, **without the Python reference** (Wallet Sync was not readable that session),
  so its choices below are unconfirmed until someone compares them with `parsing.py`.
- The plan was reviewed and reordered on 2026-11-19/20. ADRs 0004 to 0011 record the changes.
- The build spec is [`10-spec.md`](10-spec.md). How the build is run is
  [`11-build-protocol.md`](11-build-protocol.md). The roadmap is [`04-roadmap.md`](04-roadmap.md).
- The conductor plans and reviews; Sonnet workers build; Usman verifies on the phone.

## Next action

**Usman's check of build 0.1 (1) closes S2. Next are E2 and E4 (both ports) and C1.** All
three are blocked on the desktop: E2 and E4 need the session started with `../Wallet Sync`
added (`--add-dir`), and C1's proofs need the phone connected. Before briefing E2, the
conductor compares the E1 choices listed under "E1 choices to confirm" with `parsing.py`. The release keystore is at `C:/Users/UsmanKaisser/.earshot/earshot-release.jks`; its
password is only in `C:/Users/UsmanKaisser/.gradle/gradle.properties`. **Not yet backed up**:
he copies both to the second laptop before installing. The next delivered build is
versionCode 2.

## Open owner decisions

Ask as plain numbered text in the message; Usman is often on mobile and cannot answer dialogs.

1. *(closed 2026-11-20)* The release keystore is backed up by Usman to a second laptop, and
   to an external HDD later. At S2, remind him to make the laptop copy before installing.
2. *(closed)*
3. **History depth for the first SMS sweep** on the phone (all of it, or from a date). Needed by
   C2/C3. Default if unanswered: the user chooses in the app at first grant.
4. **Design approval** of the HTML screens at both depths (WP-D1). Needed before L3/L4.
5. **Cut-over day** for switching the Python toolkit's Wallet writes off (ADR 0009). Needed at
   L7.
6. **compileSdk 37.** The newest stable Compose (BOM 2026.11.01) and Navigation 2.10.x need
   compileSdk 37; S1 pinned the newest that build on 36 (BOM 2026.06.01, Navigation 2.9.8).
   Moving needs the android-37 platform installed. Not urgent; default is to stay on 36.
7. **LGPL.** The spec forbids GPL and AGPL only, so the gate warns on LGPL and does not fail.
   None is present today. Default if unanswered: keep warning.
8. **Theme seed.** The S1 theme is generated from `#4C56A8` (canvas direction A). Settled with
   decision 4 at WP-D1.

## Decisions already made (do not reopen)

- Capture and engine before the spine (ADR 0004).
- Raw observations kept until statement-reconciled plus 90 days (ADR 0005).
- Arrival time is a recorded fact; undated events are not held for that alone (ADR 0006).
- Device-bound key, raw-key SQLCipher, biometric lock is a UI gate (ADR 0007).
- One Kotlin engine; the Python lab calls it; conformance diff is the gate (ADR 0008).
- Wallet stays; Earshot feeds it one-way from Phase 2 (ADR 0009).
- Depth setting, Simple and Full, switchable any time; Material 3, restrained theme (ADR 0010).
- Three modules: `core`, `cli`, `app` (ADR 0011).
- First features after the ledger: debts, planned payments, charts.
- Application id `com.usmankaissermoghal.earshot`.
- APKs are built on the dev machine and saved to `dist/`; he collects them. No pushing to the
  phone.
- The release keystore may be created at `~/.earshot/` on the dev machine.

## Facts worth not rediscovering

- Dev machine: Android SDK at `%LOCALAPPDATA%/Android/Sdk` (platform 36, build-tools 36.0.0),
  Microsoft OpenJDK 17, `adb` under `platform-tools` and not on `PATH`.
- Device: vivo X200 Pro, OriginOS 6, Android 16. Setup steps in `SETUP.md`.
- The predecessor lives at `../Wallet Sync`. Usman allowed reading its code and details on
  2026-11-20. Its source comments contain real account details; its `data/`, `private/`,
  `Confidential/` and `exports/` hold real financial data. Port logic, never words or data.
- In the predecessor, the parser, account map and discovery are built and proven. The alert
  merge ladder, enrich-not-duplicate and balance corroboration were designed and **never
  implemented**; here they are new work (spec section 6).
- Library versions are pinned in `gradle/libs.versions.toml` as of S1 (Gradle 9.9.2, AGP 9.5.1,
  Kotlin 2.4.21). The catalog is the truth.
- In agent shells `~`, `HOME` and `USERPROFILE` point at the Claude profile folder, not at
  Usman's home. Gradle's user home is `C:/Users/UsmanKaisser/.gradle`; write absolute paths.
- Robolectric refuses SDK 35 and 36 on JDK 17, so unit tests run at `sdk=34`. Android 16
  behaviour is proven on the phone only.
- The licence gate fetches each POM over the network even when the graph is cached, and this
  machine drops DNS now and then. A `NOT CHECKED` failure means re-run, not a licence finding.
- Gradle's Metaspace cap (768m) was hit once in a clean build without failing it. Raise it if
  it recurs. Memory is tight: one Gradle invocation at a time, then `gradlew --stop`.
- Fleet workers could not start on 2026-11-20 (workspace trust not accepted for the profile
  Conduit launches them under). Usman approved native subagents in their own worktrees instead;
  the brief, boundaries and review in `11-build-protocol.md` are unchanged. Run `claude` once in
  this folder at the desktop and accept the dialog to restore fleet workers.
- With the keystore configured, every `assembleRelease` on this machine signs with the real
  key. To build unsigned, pass the four `earshot.release.*` properties empty with `-P`.
- SQLCipher's licence needs its notice reproduced in a user-visible place in the app. Due with
  the first APK that contains it (C1).
- Context7 was not connected when the spec was written; official documentation was checked by
  web search instead. The AI Continuum was consulted for the parked on-device model choices.

## E1 choices to confirm against the Python reference

The spec was silent on each; E1 took the strict reading, so a wrong choice shows up as
`UNMATCHED`, never as a wrong number. Each is pinned by a named test.

1. Two-digit years are 2000 + yy (`expandTwoDigitYear`).
2. Token widths: `dd MM HH hh mm ss yy` take exactly two digits, so the default `dd-MMM-yyyy`
   refuses `5-Nov-2025`. `d M H h` take one or two.
3. `MMM` takes three-letter names plus `Sept`; full names need `MMMM`.
4. Amount text with any character other than digits, comma, dot and one leading minus is
   refused, not stripped. `.5`, `500.` and a comma after the dot are refused. `1,23` strips
   to 123 as the spec says.
5. Default time formats are E1's own: `H:mm:ss`, `H:mm`, `h:mm:ss a`, `h:mm a`, `h:mm:ssa`,
   `h:mma`. The spec lists none.
6. The currency table has 14 codes; any other code fails the amount parse until a line is
   added. E3 must check what the five packs need.
7. A `bigText` with no `text` is dropped from the composed subject, as spec 4.4 reads.
8. Shape-matching text with impossible values stops the format search instead of falling
   through to later formats.
9. `"0.00"` parses as zero; whether zero is a usable amount is E2's call.

## Unverified, and which package settles each

| Claim | Settled by |
|---|---|
| A bound notification listener survives OriginOS without a foreground service | C4 |
| Expedited WorkManager jobs can start from listener or SMS callbacks on Android 16 | C2 (the design does not depend on it) |
| Listener and SMS behaviour before first unlock after reboot | C2, C4 |
| A hand-installed APK triggers restricted settings as documented in `SETUP.md` | S2 |
| SQLCipher raw-key open cost and native library size on arm64 | C1, measured |
| Play's "SMS-based money management" exception as it stands on the day of publication | re-read when publication is considered |

## Log

- 2026-11-20 -- Review, ADRs 0004-0011, spec, protocol, roadmap rewrite. No code.
- 2026-11-20 -- WP-S1 merged after two review rounds. Round 1 failed: the licence gate
  reported 16 unretrieved POMs as "no licence". Round 2 fixed the gate to say NOT CHECKED,
  proved the gate and the architecture tests can fail, and made screenshots compare in `check`.
- 2026-11-20 -- WP-S2 merged in one round. Keystore created. Build 0.1 (1) delivered to
  `dist/`; device check pending.
- 2026-11-20 -- WP-E1 merged in one round, built from the spec without the reference.
- 2026-12-15 -- Build 0.1 (1) installed on the vivo over USB (adb, at Usman's request; this
  replaces "no pushing to the phone"). Launch 234 ms, no crash. The phone now runs Android 17
  (SDK 37). Dev machine is now Linux: SDK `~/Android/Sdk`, JDK `~/.local/opt/jdk17`. The release
  keystore is not on it yet. Usman read "Earshot 0.1 (1)" off the phone: **S2 closed**.
