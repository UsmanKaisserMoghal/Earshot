# Build specification

Written 2026-11-20. This is what gets built, in what order, and how each piece is judged done.
It is written for agents who build from it and for the conductor who reviews them
([`11-build-protocol.md`](11-build-protocol.md)).

**Precedence when documents disagree:** an accepted ADR beats this spec; this spec beats
`01-architecture.md`, `02-scope.md` and `SETUP.md`, which predate ADRs 0004 to 0011 and are kept
for their reasoning. `CLAUDE.md` hard rules beat everything.

Every number marked **(default)** is a starting constant with a recorded reason, stored as
configuration, not a law. Every item marked **UNVERIFIED** must be proven by the work package
that first touches it; do not build on it as fact.

---

## 1. What is being built, in one page

An Android app that captures bank alerts (notifications and SMS), turns them into reviewed
ledger records in its own encrypted database, and feeds the approved records to Wallet by
BudgetBakers.

Owner decisions this spec rests on (Usman, 2026-11-19 and 2026-11-20):

1. Engine and capture spike come before the manual-tracker spine (ADR 0004).
2. Earshot keeps its own ledger and feeds Wallet one-way until further notice (ADR 0009).
3. Raw observations are kept until statement-reconciled plus 90 days (ADR 0005).
4. The features he uses most, and so the first to build after the ledger: transactions, debts,
   planned payments, visualisations.
5. The interface is a cleaner Wallet with a Simple and a Full depth, switchable at will
   (ADR 0010).
6. APKs are built on the development machine and saved to `dist/` in the project folder; he
   collects them from there and installs by hand (section 13).
7. Application id `com.usmankaissermoghal.earshot` (he owns `usmankaissermoghal.com`).

What the predecessor did and did not prove, stated exactly, because the old roadmap blurred it:

| Piece | Status in Wallet Sync | Here it is |
|---|---|---|
| Rule format, five rule packs, parser | built, reconciles 928/928 on verified accounts | a **port** with a diff as acceptance |
| Account resolution, card discovery | built and calibrated | a **port** |
| Learned category/label proposals | built (token voting) | a **port**, later |
| Alert merge ladder, enrich-not-duplicate, balance corroboration | **designed in ADRs, never implemented** | **new work**, tested from scratch |
| Live capture on the device | **never run** | **new work**, the main risk |
| Statement parsing and reconciliation | built in Python | stays in Python; the app imports its result |

---

## 2. Toolchain

Verified on the development machine 2026-11-20: Android SDK at
`%LOCALAPPDATA%/Android/Sdk` with platform `android-36` and build-tools `36.0.0`; Microsoft
OpenJDK 17; `adb` in `platform-tools` (not on `PATH`).

- `compileSdk 36`, `targetSdk 36`, `minSdk 29`, `arm64-v8a` only, JVM target 17.
- **Library versions are not pinned in this document.** A research pass returned candidate
  versions but also returned at least one API name that does not exist, so none of it is trusted.
  WP-S1 resolves the latest stable of each library against Google Maven and Maven Central,
  proves the set with a clean `gradlew build`, and records it in `gradle/libs.versions.toml` and
  `THIRD-PARTY.md` (name, version, licence, commercial redistribution yes/no). From then on the
  catalog is the truth.
- Libraries: Compose (BOM) with Material 3; Navigation Compose with type-safe routes; Room with
  KSP; `net.zetetic:sqlcipher-android`; WorkManager; `androidx.biometric`; OkHttp;
  `kotlinx-serialization-json`; coroutines; Glance (Phase 3); Vico (Phase 3). Tests: JUnit,
  Robolectric, a Compose screenshot tool chosen in WP-S1.
- **Dependency injection is manual** (one `AppContainer` built in `Application`). Three modules
  and one process do not pay for Hilt's build cost.
- No analytics, crash reporting, attribution or ads, and no dependency that bundles them. No GPL
  or AGPL. WP-S1 fails if a transitive dependency violates either.
- **Application id: `com.usmankaissermoghal.earshot`**, decided 2026-11-20. Kotlin package root
  `com.usmankaissermoghal.earshot`. It does not change once a build is installed.

---

## 3. Modules (ADR 0011)

```
earshot/
  core/      pure Kotlin JVM   core.domain  core.parsing  core.pipeline  core.intelligence  core.io
  cli/       JVM application   earshot-cli over core (ADR 0008)
  app/       Android app       app.data  app.capture  app.sync  app.ui  app.widgets
  rules/     rule packs (JSON), packaged into app assets and read by cli
  fixtures/  synthetic test corpora only
```

`core` may not import `android.*`, `androidx.*`, Room or OkHttp. Dependency direction inside
`core`: `domain` <- `parsing` <- `pipeline` <- `intelligence`; `io` depends on `domain` only.
Both are enforced by tests written in WP-S1.

---

## 4. The engine (`core.parsing`)

The reference is `wallet_sync/parsing.py` and `rules/README.md` in the Wallet Sync repo. Read
them before porting. **Do not copy their comments or docstrings**: several contain real account
tails and personal details. Rewrite every comment, with invented digits.

### 4.1 Rule pack format, version 1

One JSON file per institution.

```json
{
  "formatVersion": 1,
  "institution": "examplebank",
  "displayName": "Example Bank",
  "senders": ["EXBANK", "8123"],
  "packages": ["com.example.bank"],
  "rules": [
    { "id": "otp", "kind": "ignore", "pattern": "(?i)one[ -]time password|\\bOTP\\b" },
    { "id": "card-paid", "kind": "transaction", "direction": "expense", "confidence": "high",
      "dateFormat": "yyyy-MM-dd",
      "pattern": "(?i)paid\\s+Rs\\.?\\s*(?<amount>[\\d,]+(?:\\.\\d{1,2})?)\\s+at\\s+(?<counterParty>.+?)\\s+on\\s+(?<date>\\d{4}-\\d{2}-\\d{2})" }
  ]
}
```

| Field | Rule |
|---|---|
| `formatVersion` | integer. Absent means 1. A pack with a higher version than the engine supports is **refused whole**, never partly applied |
| `institution` | required, lower-case key. Part of every account lookup |
| `senders`, `packages` | at least one must be non-empty. Matching is loose: lower-case, strip everything but `a-z0-9`, then either string contains the other. `packages` holds real package names and, for the lab, app labels |
| `rules` | ordered, **first match wins**, matched with *search* semantics (unanchored) |
| rule `id` | unique within the pack; stored on every observation it matches |
| rule `kind` | `transaction`, `ignore`, `balance`, `aggregate` |
| rule `direction` | `expense` or `income`. If absent: `income` when the body matches `\b(credited|received|deposit|refund)\b` case-insensitively, else `expense` |
| rule `confidence` | `high`, `medium`, `low`; default `medium`. Only `high` rules can ever earn auto-approve |
| rule `dateFormat` | optional token pattern, tried first |
| rule `category`, `labels` | optional defaults |
| keys starting `_` | comments, ignored by the engine |

Named groups, all optional except `amount` on a transaction rule: `amount`, `currency`, `date`,
`time`, `counterParty`, `accountTail`, `cardTail`, `reference`, `balance`, `fee`. Unknown group
names are kept in `fields` and otherwise ignored.

### 4.2 Regex dialect (ADR 0008)

`java.util.regex`, compiled without `UNICODE_CHARACTER_CLASS`. Allowed: Java named groups, a
leading `(?i)`, non-capturing groups, lookahead, lazy quantifiers, ASCII classes. Refused by
`check`: lookbehind, possessive quantifiers, atomic groups, backreferences, `\A \Z \z \G`, inline
flags other than a leading `(?i)`, Python `(?P<` syntax.

### 4.3 Input normalisation, before any matching

1. Unicode NFKC.
2. Every code point in category `Zs`, plus U+00A0, U+202F, U+2007, U+200B and tab, becomes
   U+0020. Line breaks are kept.
3. The original text is what is stored; the normalised text is what is matched and is
   recomputed, never stored.

*Failure prevented: a narrow no-break space before AM/PM made a plain-space pattern match
nothing at all.*

### 4.4 Composed subject, for notifications

`body = bigText` if `bigText` and `text` are both present and `text` with trailing `". "`
stripped is contained in `bigText`; else `text`. Subject is `title`, `body`, `subText`, each
trimmed, empties and exact repeats dropped, joined by `\n`. Patterns for notifications therefore
never use `^`. `check` warns on a `^` in a pack that declares `packages`.

### 4.5 Parse result

```
Parsed(
  status: TRANSACTION | BALANCE | AGGREGATE | IGNORED | UNMATCHED | NO_PACK,
  institution, ruleId, confidence,
  amountMinor: Long?, currency: String?, direction,
  contentDate: LocalDate?, contentTime: LocalTime?,
  counterParty, accountTail, cardTail, reference,
  balanceAfterMinor: Long?, feeMinor: Long?,
  fields: Map<String,String>
)
```

- First matching rule decides. `ignore` gives `IGNORED`; `aggregate` gives `AGGREGATE` (never a
  record, never dropped: it is evidence something happened that was not seen).
- A `transaction` rule that matches but yields no usable amount gives `UNMATCHED` with the rule
  id, never a zero. *Failure prevented: a silent zero.*
- No rule matches: `UNMATCHED`. No pack routes: `NO_PACK`.
- **Amount:** strip commas, keep digits, `.` and a leading `-`; parse as `BigDecimal`; convert to
  minor units by the currency's exponent (PKR 2). More fractional digits than the exponent is a
  parse failure, not a rounding. Money is `Long` minor units plus a currency code everywhere in
  `core`; no `Double` touches an amount.
- **Currency:** the `currency` group upper-cased, with `RS`, `RS.`, `PKR` all mapping to `PKR`;
  absent means the pack's default (`PKR` unless the pack sets `defaultCurrency`).
- **Date:** the engine's own parser, `Locale`-free and case-insensitive. Tokens: `yyyy yy MMMM
  MMM MM M dd d HH H hh h mm ss a`. Month names from an explicit table that accepts `Sep` and
  `Sept`. Order tried: the rule's `dateFormat`, then `dd-MMM-yyyy`, `dd-MMM-yy`, `dd/MM/yyyy`,
  `dd/MM/yy`, `yyyy-MM-dd`, `dd-MM-yyyy`, `dd MMM yyyy`, `MMM dd, yyyy`. A `date` group that is
  present but unparseable makes the result `UNMATCHED`; it does not fall through to arrival
  time. *Failure prevented: "Sept" silently merging records into their neighbours.*
- **Fee:** a `fee` group is parsed like an amount and carried as `feeMinor`. It is never the
  amount.

### 4.6 `check`

Errors (block loading): invalid JSON; unknown `kind`, `direction`, `confidence`; pattern outside
the dialect or failing to compile; a sender or package claimed by two packs after loosening;
duplicate rule id; a `transaction` rule with no `amount` group; an `ignore` rule after a
`transaction` rule; unsupported `formatVersion`. Warnings: a `transaction` rule with no `date`
group; `^` in a notification pack.

### 4.7 CLI

`earshot-cli check <rulesDir>` exits non-zero on any error.
`earshot-cli parse <rulesDir>` reads JSON Lines on stdin
(`{"route":"sms","sender":..,"body":..}` or
`{"route":"notification","package":..,"title":..,"text":..,"bigText":..,"subText":..}`) and
writes one `Parsed` per line as JSON, same order. `earshot-cli coverage` prints counts by status
and the handled percentage (`transaction + ignored + balance + aggregate` over total).

---

## 5. Accounts and resolution (`core.pipeline`)

Reference: `wallet_sync/accounts_map.py`, `wallet_sync/discovery.py`. Same warning about
comments.

- An account has `institution`, `accountTails[]`, `cardTails[]`, `own: Boolean`, `archived`,
  `excludeFromStats`. Tails are normalised to their **last four digits**.
- **Invariant, checked on every save:** within one institution a tail may belong to one account
  only, separately for account tails and card tails. Across institutions repeats are normal.
- `resolve(institution, accountTail?, cardTail?)`, in this order, returning the account or a
  named failure:
  1. no account at that institution: `NO_INSTITUTION`
  2. card tail given: one hit `CARD_TAIL`; several `AMBIGUOUS_CARD`; none **`UNKNOWN_CARD`
     and stop** (do not fall through to a weaker match)
  3. account tail given: `ACCOUNT_TAIL`, `AMBIGUOUS_ACCOUNT` or `UNKNOWN_ACCOUNT`
  4. no tail and the institution has exactly one account: `SOLE_ACCOUNT_FOR_INSTITUTION`,
     recorded as an inference, shown as one
  5. otherwise `NO_TAIL`
- **An unresolved event is held, never guessed.**
- `isOwnAccount(institution, tail?)` is the transfer-pair test and requires the institution.
  A bank code alone never proves an own account. Bank-code table (`FBL`, `MBL`, `NPAY`, `SPAY`,
  `TMFB`, ...) is data in `rules/_bank-codes.json`.
- **Discovery** proposes a binding for an unknown tail from ledger correlation (same amount,
  date within 3 days, confined to accounts at the tail's institution). Confidence: `high` at 10
  or more matches with 90% share; `medium` at 5 or more with 75%, or when the institution has a
  single account; else `low`. A proposal is never applied without the user's confirmation, and
  an unconfirmed binding never places a record.

*Failures prevented: one tail shared by four wallets keyed on a phone number; a card tail
matched against account tails; a tracked-but-not-owned account turning real payments into
internal transfers.*

---

## 6. The pipeline (`core.pipeline`) -- new work

### 6.1 Stores

| Table | Key columns | Notes |
|---|---|---|
| `observation` | id, route (`SMS`/`NOTIFICATION`), source (sender or package), title, text, bigText, subText, systemTime, sentTime?, capturedAt, captureMode (`LIVE`/`SWEEP`), simSlot?, contentHash, rawDroppedAt? | append-only. Body columns are nulled by retention; nothing else ever changes |
| `parse` | observationId, engineVersion, packVersion, ruleId, status, parsed fields | **derived**, one current row per observation, replaced by re-parse. This is what keeps observations immutable while parsers improve |
| `event` | id, accountId?, resolutionHow, amountMinor, currency, direction, date, dateSource, counterParty, reference, feeMinor?, balanceAfterMinor?, state, heldReason? | state: `HELD`, `PROPOSED`, `APPROVED`, `REJECTED`, `SUPERSEDED` |
| `event_observation` | eventId, observationId, mergeRung, mergedAt | every merge is stored and reversible |
| `record` | id, accountId, amountMinor, currency, direction, date, dateSource, payee, categoryId?, note, labels, transferId?, origin (`MANUAL`/`CAPTURE`/`IMPORT`), eventId?, walletRecordId?, fieldCertainty (per field), createdAt, updatedAt, deletedAt? | the ledger. Soft delete only |
| `record_history` | recordId, at, actor, before, after | every change, including what was proposed and what the user changed |
| `gap` | accountId, fromEventId, toEventId, amountMinor, state | section 6.5 |
| `health` | at, kind, detail | section 7.5 |
| `outbox` | section 9 | |

`contentHash` is SHA-256 over route, loosened source and normalised body. It identifies a
re-swept SMS as already captured. It is not a dedup of distinct arrivals: two identical alerts
at different system times are two observations.

### 6.2 From observation to event

For each newly parsed `TRANSACTION`:

1. Resolve the account (section 5). Failure sets `HELD` with the reason.
2. Choose the date and `dateSource` per ADR 0006.
3. **Merge ladder**, first rung that matches wins. Candidates are events that are not `REJECTED`
   and are on the same resolved account (rungs 1 and 2).

| Rung | Match | Window (default) | Reason for the number |
|---|---|---|---|
| 1 `REFERENCE` | same institution and same non-empty `reference`, same amount | none | a bank reference is the bank's own identity for the movement |
| 2 `TAIL_AMOUNT` | same account, amount and direction | 36 hours between system times | a late duplicate, usually the same alert on the other route. ADR 0002: a double record is the worse failure |
| 3 `TRANSFER_PAIR` | opposite directions, equal amount and currency, both accounts `own`, different accounts | 48 hours | both sides of an internal move alert separately, sometimes a day apart |

   Rung 2 merges silently only when the two observations are on **different routes** or share a
   `contentHash`. When they are on the **same route with different content** (which is what two
   genuine same-amount payments look like) the merge is still made, per ADR 0002, but the event
   is flagged `POSSIBLE_SECOND_PAYMENT`, is never auto-approved, and its review card shows both
   messages with a one-tap "these are two payments" that splits it.

   Rung 3 does not merge the two events into one; it links them as one **transfer** and they
   become a single transfer record on approval.
4. On a merge, fill fields the existing event lacks; a stronger `dateSource` replaces a weaker
   one; **disagreeing facts (amount, direction, account) never merge**, they produce a conflict.
5. No rung matches: a new event, `PROPOSED`.

`BALANCE` parses update the account's last stated balance and feed 6.5. `AGGREGATE` parses
create a health entry and a gentle prompt, never an event. `IGNORED` and `UNMATCHED` create no
event; `UNMATCHED` and `NO_PACK`-but-allowlisted counts are surfaced in health, because an
unmatched bank message is a transaction that would be missed.

*Failure prevented by "ignore first": a 3-D Secure prompt carries the amount of the spend that
follows it; writing both double-counts.*

### 6.3 Enrich, never duplicate

Before an event becomes a new record it is matched against existing records on the same account
with the same amount and direction, dated within 3 days (default), that have no `eventId`. One
match: the review card is an **enrich**, showing a field-by-field diff. Blanks are filled;
`amount`, `account`, `date` and anything the user already entered are never overwritten. More
than one match: the card asks which. Nothing is ever deleted to make a balance agree (hard
rule 2).

### 6.4 Review and auto-approve

Every `PROPOSED` event appears in the queue with its observations attached. Approve writes or
enriches the record and enqueues the Wallet feed in one transaction. Reject keeps the event as
`REJECTED` with its evidence.

**Auto-approve is earned per rule (default thresholds):** a `high`-confidence rule earns it
after 20 consecutive approvals in which the user changed none of amount, account, direction or
date, and loses it on the first such change or on any re-parse that changes its output for an
approved event. Auto-approve applies only when the account resolved by `CARD_TAIL` or
`ACCOUNT_TAIL`, the date source is `content` or `sent`, no enrich candidate exists, and the
event is not half of an unconfirmed transfer. An auto-approved record carries the rule mark and
is undoable. The user can switch auto-approve off globally or per rule.

### 6.5 Balance corroboration

For one account, take two consecutive observations that state a balance, `B1` then `B2`. Let `S`
be the signed sum of all non-rejected events on that account between them (the later event
included), fees included. If `B1 + S != B2`, raise a `gap` for exactly `B2 - (B1 + S)` between
those two events. Tolerance is zero. A gap is shown as a stated amount, an account and a time
range. It is closed by the user adding or approving the missing movement, or dismissed with a
reason; it is never closed by an adjustment record created automatically.

### 6.6 Re-parse

Changing a rule pack or the engine re-runs parsing over stored observations and rewrites `parse`
rows. Events built from changed parses are re-derived: `PROPOSED` ones are simply replaced;
for `APPROVED` ones the record is **not** changed, and a conflict is raised showing the old and
new reading.

---

## 7. Capture (`app.capture`)

### 7.1 Allowlist, before storage (hard rule 6)

The allowlist is the union of `senders` and `packages` across loaded packs, plus user additions.
A notification or SMS whose source does not match is dropped in memory: no row, no hash, no
counter that identifies it. The only thing recorded about non-allowlisted traffic is nothing.

Consequence to handle: the SMS app posts a notification for every SMS. Its package is never on
the allowlist; SMS content arrives by the SMS route only.

### 7.2 Notification listener

- `NotificationListenerService`, no foreground service (hard rule 11). Callbacks arrive on the
  main thread: `onNotificationPosted` reads the extras, checks the allowlist, and hands off to a
  single-threaded dispatcher that writes the row. No parsing and no I/O on the callback thread.
- Fields: `EXTRA_TITLE`, `EXTRA_TEXT`, `EXTRA_BIG_TEXT`, `EXTRA_SUB_TEXT`; when
  `EXTRA_TEXT_LINES` or `MessagingStyle` messages are present, each line is stored as its own
  observation with the notification's `postTime`. `systemTime = sbn.postTime`.
- Skip group summaries and ongoing notifications. A re-post of the same key with the same
  content inside 10 seconds is the same observation.
- `onListenerConnected`: sweep `getActiveNotifications()` through the same path
  (`captureMode = SWEEP`). `onListenerDisconnected`: `requestRebind`, and a health entry.
- Android 15 and later redact notifications in which an OTP is detected. A redacted body is not
  stored as content; it is counted in health as `REDACTED`. Bank transaction alerts without an
  OTP are not redacted.

### 7.3 SMS

- Manifest receiver for `SMS_RECEIVED`; multipart assembled with `getMessagesFromIntent`;
  `goAsync` with the same dispatcher; `systemTime` from the provider row when available, else
  receipt time; `sentTime` from the PDU timestamp.
- **Provider sweep** over `Telephony.Sms` inbox for allowlisted addresses: at first grant (full
  history, with a progress count and a date bound the user chooses), at every app launch and on
  `USER_UNLOCKED` (since the last swept `_id`). Deduplicated by `contentHash` plus the row's
  `date`. This is also the recovery path for anything missed live.
- Dual SIM: store `sub_id`.

### 7.4 After the row is written

Parsing and the pipeline run **in-process, immediately**, on a background dispatcher, while the
process is alive. A unique WorkManager job is the catch-up: it processes any observation without
a current parse row, and runs at launch, after a sweep, and on the periodic schedule (6 hours,
charging preferred). Whether expedited work may be started from these callbacks on Android 16 is
**UNVERIFIED**; the design does not depend on it.

### 7.5 Health

A `health` row for: listener connected, disconnected, rebind requested; notification access or
SMS permission found revoked; sweep run with counts found and counts new; redacted count;
unmatched and aggregate counts; retention run. The **liveness figure** is computed from sweeps:
of the allowlisted SMS found in the provider, the share already captured live. A daily check
raises a user-visible notification when access is revoked or the listener has been disconnected
for over an hour. The app can detect the symptoms of vivo's background management; it cannot
fix them, and says which settings to check (`SETUP.md`).

---

## 8. Storage and security (`app.data`)

- Room over SQLCipher, one database, opened with the raw key (ADR 0007). WAL on. One open
  connection pool per process; never open per operation.
- Schema is exported and every version change ships a tested migration. No destructive
  migration, ever.
- `allowBackup=false`; `dataExtractionRules` excluding everything from cloud backup and device
  transfer; `usesCleartextTraffic=false`; `FLAG_SECURE` on all windows; no plaintext
  preferences. App settings live in a `setting` table.
- Proofs required in WP-C1, by opening the files, not by trusting the API: the database file
  has no SQLite header and no readable string from a known row; uninstall and reinstall yields
  an empty app; the open path performs no key derivation.
- Logs never contain message bodies, amounts, tails or payees. Log ids and counts.

---

## 9. Wallet (`app.sync`, mapping in `core.io`) -- ADR 0009

Reference: `wallet_sync/client.py`, `docs/02-api/` and `reference/openapi/` in the Wallet Sync
repo. The OpenAPI file is the contract; where it and this section differ, it wins and this
section is corrected.

- Base `https://rest.budgetbakers.com/wallet`, bearer token. Limits: 300 requests per hour
  shared; POST 50 items; PATCH and DELETE 10 items; list `limit` up to 200 with `offset`.
- **History import (one-time, re-runnable):** accounts, categories, labels, then records with
  `recordDate=gte.2000-01-01` and `withTotal=true`. **The import refuses to finish unless the
  number of records stored equals `total`** (*failure prevented: a "full" pull that returned 66
  of 3,494 rows*). The amount lives under `amount.value`; reading any other key is a parse
  failure, not a zero. Imported records get `origin = IMPORT` and their `walletRecordId`. Before
  writing, the import shows counts per account and the date range.
- **Account linking:** each Earshot account is linked to zero or one Wallet account id. Unlinked
  accounts are never fed.
- **Feed mapping:** amount sign carries direction (`+` income, `-` expense), `value` built from
  minor units by `BigDecimal`, never by float arithmetic; `recordDate` is the record's local
  date; payee to `counterParty`; labels patched with add/remove form; internal transfers as one
  debit-side record with `transfer.pairingMode = "unpaired"`.
- **Outbox row:** id, recordId, op (`CREATE`/`PATCH`/`DELETE`), payload snapshot, state
  (`PENDING`/`SENT`/`AMBIGUOUS`/`FAILED`/`BLOCKED`), attempts, lastError, nextAttemptAt.
  Coalescing: a pending create followed by an edit is one create with the newer payload.
- **Ambiguous create** (timeout or connection loss after send): look up by account, date and
  amount before any retry; adopt on a match.
- **Stops:** 401/403 sets every pending row `BLOCKED`, raises a persistent notification and
  leaves capture running. 429 honours `Retry-After`. A floor of 25 requests is kept in reserve.
- The Wallet app lags the API by up to 15 minutes; the feed screen shows the last push time and
  queue depth so a missing record is explicable.

---

## 10. Screens and depth -- ADR 0010

Before any screen is built in Compose, it is drawn as static HTML at phone width in
`docs/design/`, **at both depths**, and approved. Six components are custom: review card,
certainty marks, evidence panel, enrich diff, gap notice, depth switch. Everything else is
Material 3, themed.

Certainty states (confirmed, auto, proposed, unsure, conflict, gap) follow
`03-design-system.md` and attach to the **field**, not the row. Direction is carried by sign,
alignment and weight, not by red and green. Money is right-aligned, tabular figures, never
truncated.

| Screen | Simple | Full adds |
|---|---|---|
| **Today** | total of own accounts with age; items needing a decision (count, opens Review); today's records | per-account strip; choose and reorder cards; gap notices inline; feed status; week-to-date against last week |
| **Review** | one card at a time: payee, amount, account, date, proposal; approve, reject, edit; "why" opens the evidence | list mode with multi-select; filter by account, rule or held reason; rule id, confidence and merge rung on the card; raw observation list |
| **Ledger** | records by day, search, account filter | group by (day, payee, category, account); sort; column choice; label and category filters; bulk edit; show deleted |
| **Record detail** | fields, certainty marks, one-tap evidence | full provenance: observations, rule, merges, history of changes, Wallet id and feed state |
| **Accounts** | list with balance and age | tails, own flag, institution, Wallet link, stated-balance history, discovery proposals |
| **Debts** (Phase 3) | who owes whom, how much | schedule, per-person history, linked records |
| **Planned** (Phase 3) | what is due and when | match history, forecast line, edit recurrence |
| **Charts** (Phase 3) | one chart: where it went this month | period compare, cash flow, net worth, by label, by payee |
| **Settings** | depth, lock, capture status, Wallet token, export | rule packs, allowlist, auto-approve per rule, retention, health log, re-parse |

Bottom bar: Simple shows Today, Review, Ledger. Full shows Today, Review, Ledger, Plan (debts
and planned payments), Insight (charts). Until Phase 3 exists, Full shows three as well.

Rules for every screen: one primary action; every number states its age when it is not live;
nothing destructive without a visible undo; light and dark; large text and long strings (a
merchant name from a POS terminal is not a designed string).

---

## 11. Export and import (`core.io`)

Export is a gate at every milestone from Phase 2 on (hard rule 8).

- **Encrypted archive:** the complete database content as JSON, compressed, encrypted with a key
  derived from a user passphrase (a memory-hard KDF; this is the one place key stretching
  belongs). Restores the app exactly on a fresh install. Verified by a round trip in tests and
  once on the device.
- **CSV and JSON:** records with accounts, categories, labels; one row per record; ISO dates;
  amounts as decimal strings with a separate currency column.
- **Observations export** (Phase 1 already): inside the encrypted archive only. Raw alerts never
  leave the device in plaintext.
- **Import:** CSV with a column-mapping step and a preview of what will be created; the archive;
  the Wallet history import (section 9). OFX and QIF are parked.
- **Reconciliation import (Phase 3):** a file produced by the Python lab from a parsed
  statement, listing for one account and period the matched lines with their true dates. The
  app applies date corrections with `dateSource = STATEMENT`, marks the period reconciled, and
  starts the 90-day retention clock (ADR 0005). Statement parsing itself stays in Python.

---

## 12. The budget (hard rule 10)

Under 0.5% battery per day; under 45 MB idle; under 15 MB installed; cold start under 400 ms.
Measured on the vivo with `batterystats`, `dumpsys meminfo` and `am start -W`, recorded in
`docs/measurements.md` at WP-C4 and at the end of each phase. A regression is a bug.

---

## 13. Building and delivering the APK

- Release builds are signed with **one keystore that lives outside the repo** and is backed up
  by Usman. The same certificate signs every build for ever: an update signed with it installs
  over the top and keeps the database key; a different certificate forces an uninstall, which
  destroys the key and the data (ADR 0007).
- `versionCode` increases on every delivered build. `versionName` is `phase.build`.
- The conductor builds `:app:assembleRelease` on the development machine, checks the APK's
  signature and size, and copies it to `dist/earshot-<versionName>-<versionCode>.apk` in the
  project folder. `dist/` is gitignored. Usman collects the file himself; nothing is pushed to
  his phone.
- On the phone: open the file, allow the app he opened it from to install unknown apps (first
  time only), install. First install only: App info -> menu -> **Allow restricted settings**, then grant
  notification access and SMS; then the vivo steps in `SETUP.md`. Both notification access and
  SMS are restricted settings for a sideloaded app.
- Every delivery states: what changed, what to check in the running app, and what is known not
  to work yet.

---

## 14. Work packages

Each package is one agent, one branch, one review. "Done" means the acceptance below is met,
the tests state the failure they prevent, `gradlew check` is green, and the conductor has
reviewed the diff. For anything with a screen, done also needs Usman's check in the running app.

### Phase 0 -- Skeleton and the delivery path

| WP | Builds | Acceptance |
|---|---|---|
| **S1** Skeleton | three modules, version catalog resolved and proven, `THIRD-PARTY.md`, architecture tests (section 3), R8 and resource shrinking on, manifest hardening (section 8), manual DI container, empty themed activity | clean `gradlew build` and `check`; no forbidden dependency or licence; `core` has no Android on its classpath |
| **S2** Delivery | signing config reading the keystore path and passwords from the user-level Gradle properties (never the repo); `assembleRelease`; a version line on the empty screen | the APK is in `dist/`; Usman installs it on the vivo and reads the version back. **This proves the delivery path before anything depends on it** |

### Phase 1 -- Engine and capture spike (in parallel after S1)

| WP | Builds | Acceptance |
|---|---|---|
| **E1** Primitives | `Money`, currency exponents, normaliser (4.3), date parser (4.5), composed subject (4.4) | unit tests including U+202F, U+00A0, `Sept`, two-digit years, excess decimals refused |
| **E2** Rule engine | pack loader, dialect check, `check`, parser, `Parsed` (4.1 to 4.6) | every `check` error and warning has a test that triggers it; first-match-wins and ignore-first proven |
| **E3** Packs and selftests | the five packs copied into `rules/` with comments sanitised; the predecessor's parsing, account-map and discovery selftest cases ported as JVM tests over **synthetic** fixtures | all ported cases pass; a scan finds no digit run of 4 or more in any comment or fixture that was not invented for this repo (conductor verifies against the source) |
| **E4** Accounts | account model, invariants, `resolve`, `isOwnAccount`, bank codes, discovery (section 5) | every resolution outcome has a case; the shared-tail, card-versus-account and not-own cases are present and named |
| **E5** CLI and conformance | `cli` module (4.7); a lab script, kept in Wallet Sync, that runs both engines over the real corpus and diffs | `check` passes on the five packs; **the conformance diff is run by the conductor in the Wallet Sync tree and shows zero unexplained differences**; explained ones are listed in this spec |
| **E6** Pipeline | stores as interfaces, merge ladder, enrich matching, transfer linking, balance corroboration, re-parse (section 6), over an in-memory store | a scenario test per rung and per failure named in section 6, including: duplicate on two routes becomes one event; two same-amount payments on one route merge, are flagged, and split cleanly on request; 3-D Secure prompt then spend is one event; transfer alerts on both sides become one transfer; a missing movement produces a gap of the exact amount; a re-parse never mutates an approved record |
| **C1** Store | key generation and wrapping, raw-key open, Room schema for `observation`, `parse`, `health`, `setting` (ADR 0007, section 8) | the three proofs in section 8, shown with command output |
| **C2** Capture | allowlist, listener, SMS receiver, provider sweep, reconnect sweep, dispatcher, in-process parse, catch-up worker (section 7) | Robolectric tests for allowlist-before-storage, multipart, re-sweep idempotence; on device, a test SMS from an allowlisted sender appears within seconds with the phone locked |
| **C3** Spike UI | lock screen (biometric UI gate), observation list with parse status, health screen with the liveness figure, rule-pack status, encrypted archive export, permission and vivo-settings checklist | Usman can see alerts arrive and export the archive |
| **C4** The seven-day run | no code. Usman uses the phone normally for seven days | **Gate:** liveness of 98% or more of allowlisted SMS captured live; no listener disconnection longer than an hour that the app failed to report; battery under 0.5% per day; idle memory under 45 MB; handled share within two points of the lab's figure for the same period. A miss is diagnosed and answered with an ADR, not a workaround |

### Phase 2 -- Ledger, review and the Wallet feed

Design first: **D1** draws Today, Review, Ledger, Record detail, Accounts and Settings as HTML at
both depths, plus the six custom components. Usman approves before L3 and L4 start.

| WP | Builds | Acceptance |
|---|---|---|
| **L1** Ledger store | accounts, records, history, categories, labels, transfers, events, gaps; migrations; repository implementations of the `core` interfaces | migration tests; soft delete; history written on every change |
| **L2** Pipeline on device | E6 wired to Room; account map editing; discovery proposals | the E6 scenarios pass against the real database (instrumented or Robolectric) |
| **L3** Review | review card, evidence panel, enrich diff, approve, reject, edit, undo; held reasons | screenshot tests at both depths, light and dark; Usman clears a real queue |
| **L4** Ledger UI | theme, depth mechanism, Today, Ledger, Record detail, Accounts, manual entry, search, Settings | depth switch is instant and loses nothing; screenshot tests at both depths |
| **L5** Export and import | archive round trip, CSV, JSON, CSV import with preview (section 11) | round-trip test proves equality of every table; device restore verified once |
| **L6** Wallet import | history import with the count check, account linking (section 9) | refuses on a count mismatch (tested against a fake server); on the device the imported count equals Wallet's total |
| **L7** Wallet feed | outbox, worker, mapping, ambiguous-create lookup, stops, feed status screen | fake-server tests for batching, 429, 401, lost response; on the device an approved record appears in Wallet once and only once |
| **L8** Gaps and auto-approve | gap notices, earning and revoking auto-approve, per-rule switches | scenario tests for earning at 20 and revoking on one change |

**Phase 2 is done when** Usman has cleared the queue daily for two weeks, Wallet shows the same
records, export restores on a clean install, and the Python write path has been switched off.

### Phase 3 -- What he uses most

Debts (per person, running balance, schedule); planned payments (predict, match to the real
movement, close); charts (Vico: where it went, period compare, cash flow, net worth);
pending-count widget; learned proposals (token voting: weight `1 / distinct categories for the
token`, propose at a score of 2.0 or more; labels at 2 or more votes); reconciliation import
and the retention job. Each is specified in a short addendum to this document before it is
built, after Phase 2 has been lived in.

### Parked, with the trigger that revives each

| Item | Revived when |
|---|---|
| Period and envelope budgets, goals | Usman asks; he did not list them among what he uses most |
| Multi-currency beyond storing the currency | the first foreign-currency alert that review cannot handle by hand |
| Place and merchant gazetteer, location | Phase 3 is lived in and payee clean-up is the top annoyance |
| Embeddings, the critic, a small language model | a measured task where lookup tables lose on real history. Candidates on record: EmbeddingGemma for retrieval, Gemma 4 E2B on LiteRT-LM for language. Model licences are read before anything ships |
| Device-to-device sync | a second device exists |
| Play Store | the app is worth publishing. Play lists "SMS-based money management" as a permitted exception for `READ_SMS` and `RECEIVE_SMS`, case by case, so publication is possible |
| OFX, QIF, other apps' importers | a second user |
| Teaching deck | the review queue is stable and its length is the complaint |
