# 0009 -- Wallet is a standing one-way feed, built with the ledger and not after it

**Status:** accepted
**Date:** 2026-11-20
**Amends:** ADR 0003 on timing only (the bridge was scheduled for M5). The rest of 0003 stands.

## Context

ADR 0003 made the local database the ledger and deferred the Wallet bridge to a late milestone,
as a courtesy to people trialling the app.

Usman's position, 2026-11-20: he does not plan to leave Wallet by BudgetBakers any time soon.
Earshot should have its own ledger and management, and **keep feeding the same details to Wallet
until further notice.** He uses most of Wallet; most often transactions, debts, planned payments
and visualisations.

So for Person 1 the feed is not a trial aid. It is the condition under which Earshot can be used
daily at all: without it he keeps two ledgers by hand or keeps running the Python toolkit, and
either way the app is not what he opens.

The Wallet REST API has known properties, learned against a real account: 300 requests per hour
shared across REST and MCP; create batches of 50, patch and delete batches of 10; up to 15
minutes of lag between the API and the Wallet app; no idempotency key; a `GET /records` without
a `recordDate` bound silently returns a rolling three-month window; the Transfer category cannot
be assigned; standing orders and goals are read-only; a paired transfer creates a mirror record
that double-counts when the counterpart alert arrives.

## Decision

**The Wallet feed ships in the ledger milestone and is treated as a first-class integration.**

1. **Direction: Earshot to Wallet only.** Earshot never applies a Wallet edit to its own ledger.
   The one inbound path is the **one-time history import** and an optional, read-only **drift
   check** that reports differences and changes nothing.
2. **Outbox.** Every approved create, edit or delete of a record on a Wallet-linked account
   writes an outbox row in the same database transaction as the ledger change. A worker drains
   it. The ledger never waits for Wallet and works with the network off.
3. **Identity.** Each Earshot record holds `walletRecordId` once pushed. Imported records arrive
   with theirs. A record with a `walletRecordId` is patched, never re-created.
4. **No blind retry of a create.** Wallet has no idempotency key, so a create whose response was
   lost is ambiguous. Before retrying, the worker looks the record up in Wallet by account, date
   and amount; a match is adopted (its id stored), and only a miss is retried.
5. **Transfers are pushed as one record on the debit side with `pairingMode: "unpaired"`**, never
   as a paired transfer.
6. **Budget.** The worker keeps a floor of 25 requests in reserve, batches to the caps, honours
   `Retry-After`, and backs off on 429. A 401 or 403 marks the credential invalid, stops the
   feed, raises a persistent notification and **never stops capture**. Queue depth and the time
   of the last successful push are shown in the app.
7. **Scope of what is fed:** records (with category, labels, payee, note). Debts and planned
   payments are Earshot's own objects; whether and how they map to Wallet is decided when those
   features are built, because Wallet's standing orders are read-only.
8. **The token** is stored in the encrypted database, validated with a read before it is saved,
   and treated as expiring.
9. **Cut-over is explicit.** The Python toolkit's write path to Wallet is switched off on the day
   the feed is switched on. Two writers to one ledger is the duplicate bug with extra steps.

## Consequences

Good: Earshot becomes the thing Usman uses from the first ledger build, while Wallet keeps
looking the way he expects. Leaving Wallet later is a setting, not a migration.

Costly: Earshot's ledger and Wallet can drift, because edits made directly in Wallet do not flow
back. The drift check makes that visible. Making it two-way is the hard problem ADR 0003 already
declined, and it stays declined.

Costly: features Earshot has and Wallet cannot represent through its API (closing a scheduled
payment, free category creation) will look different in the two apps. Earshot is the source of
truth; Wallet is a best-effort mirror, and the app says so.

Accepted: a network destination now exists. It is one the user explicitly configured, which is
the exception hard rule 12 allows, and it remains the only one.
