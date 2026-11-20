# Context -- current state

Updated 2026-11-20. This is the handover file. Read it second, after `CLAUDE.md`.

## Where things stand

**Specified, not started. No Kotlin exists.**

- The plan was reviewed and reordered on 2026-11-19/20. ADRs 0004 to 0011 record the changes.
- The build spec is [`10-spec.md`](10-spec.md). How the build is run is
  [`11-build-protocol.md`](11-build-protocol.md). The roadmap is [`04-roadmap.md`](04-roadmap.md).
- The conductor plans and reviews; Sonnet workers build; Usman verifies on the phone.

## Next action

**WP-S1 (skeleton), then WP-S2 (an empty signed APK in `dist/`).** Nothing is blocked. At S2
the conductor creates the release keystore at `~/.earshot/earshot-release.jks` (approved
2026-11-20) and reminds Usman to back it up off this machine.

## Open owner decisions

Ask as plain numbered text in the message; Usman is often on mobile and cannot answer dialogs.

1. **Where the release keystore is backed up.** Creating it is approved; the backup location
   is his to choose. Ask at S2.
2. *(closed)*
3. **History depth for the first SMS sweep** on the phone (all of it, or from a date). Needed by
   C2/C3. Default if unanswered: the user chooses in the app at first grant.
4. **Design approval** of the HTML screens at both depths (WP-D1). Needed before L3/L4.
5. **Cut-over day** for switching the Python toolkit's Wallet writes off (ADR 0009). Needed at
   L7.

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
- Library versions are deliberately unpinned until S1 proves them with a real build. An earlier
  research pass returned unreliable version and API claims.
- Context7 was not connected when the spec was written; official documentation was checked by
  web search instead. The AI Continuum was consulted for the parked on-device model choices.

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
