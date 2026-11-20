# Architecture

> **Amended 2026-11-20.** Four things below are superseded and kept only for their reasoning:
> the ten-module table (now three modules, ADR [0011](adr/0011-three-modules-to-start.md));
> the retention paragraph (ADR [0005](adr/0005-observation-retention.md)); "biometric gate on
> open" (a UI gate, ADR [0007](adr/0007-key-binding-and-the-lock.md)); and the expedited worker
> as the parse path (parsing runs in-process, [`10-spec.md`](10-spec.md) section 7.4). The
> three-layer core and the invariants stand.

Android only, native Kotlin (ADR [0001](adr/0001-android-only.md)). Everything below follows from
that and from one rule: **the device is the source of truth, and nothing needs a server.**

## The shape

```
  ┌─ capture ────────────────┐   write a row and return. Never parse here.
  │  NotificationListener    │
  │  SMS receiver + provider │
  │  share sheet / OCR       │
  │  manual + widgets        │
  └───────────┬──────────────┘
              ▼
        OBSERVATION            immutable, raw, re-parsable forever
              │
              ▼  rule packs (JSON, hot-swappable)
         candidate
              │
              ▼  merge ladder: reference > tail+amount+window > transfer pair
           EVENT               one real movement of money
              │
              ▼  enrich: account map, payee, category, place, proposals
          enriched
              │
              ▼  review, or per-rule auto-approve
          RECORD               the ledger. Ours.
              │
       ┌──────┴───────┬──────────────┬──────────────┐
       ▼              ▼              ▼              ▼
   budgets/       reconcile      integrations    export
   debts/         (statements,   (Wallet, CSV,   (everything,
   schedules      balances)       OFX, others)    always)
```

**The three-layer core is the whole design.** Observations are what arrived. Events are what
happened. Records are what you decided. Conflating any two of them is how every naive
transaction-capture app becomes wrong: duplicated alerts become duplicated records, a late alert
lands on the wrong day, and a missing alert is indistinguishable from a thing that never happened.

| | Lifetime | Deduplicated | Mutable | Owner |
|---|---|---|---|---|
| **observation** | raw body until its event is written + grace, then fields + hash | never | no | the capture layer |
| **event** | until written or rejected, then a stub | yes, by the merge ladder | yes | the pipeline |
| **record** | forever | n/a | yes, by the user | the user |

## Modules

Gradle modules, chosen so the interesting code is testable on the JVM with no emulator.

| Module | Holds | Android? |
|---|---|---|
| `core-domain` | money, accounts, records, budgets, schedules, debts. Pure Kotlin | no |
| `core-parsing` | rule packs, the parser engine, template induction | no |
| `core-pipeline` | merge ladder, account resolution, enrichment, reconciliation | no |
| `core-intelligence` | classifiers, forecasts, anomaly detection, the critic | no |
| `data` | Room over SQLCipher, DAOs, migrations, the vector column | yes |
| `capture` | notification listener, SMS receiver, share targets | yes |
| `sync` | integration adapters, import/export | yes |
| `ui` | Compose screens, navigation, the design system | yes |
| `widgets` | Glance | yes |
| `app` | wiring, DI, the manifest | yes |

The four `core-*` modules are the ones with the difficult logic and the ones with no Android
dependency. That is deliberate: **they are unit-testable in milliseconds**, and every hard-won
rule from the parsing work lives there.

## Storage

**One encrypted SQLite database.** Room over `net.zetetic:sqlcipher-android`, a 256-bit key
generated on-device and wrapped by the Android Keystore, StrongBox where available.

Everything lives in it: observations, events, records, accounts, budgets, rule packs, the
merchant gazetteer, learned rules, embeddings as a BLOB column, and any integration credential.
There is no second store and no plaintext preferences file.

`allowBackup=false`, `dataExtractionRules` denying cloud and device-to-device transfer,
`usesCleartextTraffic=false`, `FLAG_SECURE` on money-bearing screens, biometric gate on open.

**Retention is a feature, not housekeeping.** A raw message body is kept until its event is
written plus a grace period, then dropped, leaving parsed fields and a content hash. The database
does not accumulate a permanent archive of someone's banking.

## Background execution

**No foreground service.** The notification listener is bound by the system, which is a stronger
liveness guarantee than a foreground service and costs no persistent notification. Meanwhile a
`dataSync` foreground service is capped at six hours in twenty-four on API 35+, so the obvious
design is now actively penalised.

| Trigger | Does | Budget |
|---|---|---|
| `onNotificationPosted` | allowlist check, write one row, return | microseconds |
| `SMS_RECEIVED` | same | hard 10s limit |
| expedited worker | parse, merge, resolve, enrich | seconds per burst |
| periodic worker (6h + charging) | integrations, widgets, distillation, retention | seconds |

Reliability comes from recovery, not from resisting the OS: `requestRebind` on disconnect, a
daily health check that asserts access is still granted, and an SMS provider re-sweep on launch.

## Intelligence

Three tiers, and one rule that overrides all of them: **no model ever decides an amount, a date,
an account or a direction.** Those come from rules that fail loudly. A regex that breaks produces
nothing, which is detectable; a model that misreads produces a plausible number, which is not.

| Tier | What | Cost |
|---|---|---|
| 1 | learned lookup tables over the user's own history | microseconds |
| 2 | classical statistics: forecasts, recurrence, anomalies, similarity | milliseconds |
| 3 | a small language model, downloaded not shipped, for language only | ~1s, rare |

Retrieval is an embedding model plus a brute-force scan inside the same encrypted database. At a
few thousand vectors that is exact and sub-millisecond; a vector database would be a second store
solving a scaling problem this app does not have.

The learning loop **promotes knowledge downward**: corrections become episodic memory, repeated
corrections distil into written rules, and stable rules are promoted into deterministic code with
the user's confirmation. The goal is to need the model less over time.

## Integrations

The ledger is ours; other apps are peers.

- **Export always works**, in full, unprompted: CSV, JSON, OFX, and a complete encrypted archive.
  An app you cannot leave is a trap, and being easy to leave is a feature worth advertising.
- **Import** from CSV/OFX/QIF, and from the export formats of the common apps.
- **Bridges** push records into an app you already use, so the switch does not have to be a leap.
  Wallet by BudgetBakers is the first, because its REST API is already understood and exercised
  against a real account.

## What the user sees

Detailed in [`03-design-system.md`](03-design-system.md). The shape:

- **Today** -- what happened, what needs a decision, what the app is unsure about.
- **Review** -- the queue, with evidence and a diff.
- **Ledger** -- accounts, records, search.
- **Plan** -- budgets, schedules, debts, forecasts.
- **Insight** -- where the money went, and what changed.
- **Settings** -- capture, integrations, security, rules, the gazetteer.

Plus widgets, which for a capture app are not decoration: a pending-review count is what stops
the queue quietly growing.

## The invariants

Each was paid for in the predecessor project.

1. **Rules are data**, hot-swappable, not code. A new bank is a JSON file, not a release.
2. **Observations are immutable and re-parsable.** Every parser bug is cheap to fix because the
   evidence is still there.
3. **Completeness is proven, not assumed.** Balance corroboration on-device, statement
   reconciliation on demand.
4. **No model decides a fact.**
5. **The user's own entries are never destroyed** to make a number come out right.
6. **One encrypted store, one key, no residue.**
7. **The budget is a number.** Battery, memory, size and latency are measured, and a regression
   is a bug.
