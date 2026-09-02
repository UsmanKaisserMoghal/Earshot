# 0003 -- Own the ledger, keep other apps as peers, and make leaving easy

**Status:** accepted
**Date:** 2026-09-02

## Context

The predecessor was a companion: it captured transactions and wrote them into Wallet by
BudgetBakers through that app's REST API. That worked, and it hit a ceiling on four counts.

- **The write surface set the pace.** Batch caps of 50/10/10 per request, a shared 300-per-hour
  quota, and up to fifteen minutes of sync lag between the API and the app the user actually
  looks at.
- **The data model was not ours.** Categories could not be created freely, `Transfer` was a
  system category the API refused to assign, and standing orders were read-only, so a scheduled
  payment could never be closed programmatically at all.
- **Everything downstream was bolted on.** Review, learning, forecasts and the merchant gazetteer
  all needed a place to live, and none of them could live in someone else's ledger.
- **The mirror could not represent a delete**, which left ghost rows and inflated every number
  computed from it.

Meanwhile the capture engine -- the part with the actual value -- was fully general and cared
nothing about where records went.

## Decision

**The local encrypted database is the ledger. Other apps are integration targets, not owners.**

And, as the immediate corollary: **make leaving trivial, and say so.**

### Export is a stage-0 feature

Not a stage-4 nicety. Export ships in the first milestone, before capture, and a broken export
fails a milestone.

- **Everything, always**: records, accounts, categories, labels, budgets, schedules, debts,
  rule packs, the gazetteer, and the learned rules.
- **Formats**: CSV and JSON for portability, OFX for other finance apps, plus a **complete
  encrypted archive** that restores the app exactly.
- **No paywall, no account, no "contact us", no degraded free tier.** Ever.

The reasoning is not only ethical. An app that is easy to leave is easy to *try*, and trying is
the whole barrier for someone with years of history in something else. It also keeps the project
honest: the moment lock-in becomes a retention strategy, the incentives stop matching the user's.

### Import is how anyone arrives

CSV, OFX and QIF, plus adapters for the export formats of common apps. Import must handle the
messy reality -- thousands separators, locale dates, missing categories -- and must **show what it
will do before it does it**.

### Bridges, so switching is not a leap

An adapter can push records into an app the user already uses, one-way, so the app can be trialled
in parallel with whatever they trust today. Wallet by BudgetBakers is the first, because its API
is already understood and exercised against a real account.

A bridge is **one-way by default** (out to the other app). Two-way sync against a foreign ledger
with its own edit history is a genuinely hard problem, and it is not on the path.

### What this makes possible that a companion could not

Categories and labels the user actually controls. Transfers as real objects. Debts and schedules
that can be closed. A review queue that owns its own state. Learning that persists. Reconciliation
against statements without a round trip. And a record's full provenance -- which observation,
which rule, which confidence -- stored beside it forever.

## Consequences

Good: no external quota, no sync lag, no foreign data model, no ceiling. The app works with the
network off. Every feature downstream of capture becomes possible rather than awkward.

Costly: everything a finance app must do is now ours to build -- accounts, budgets, schedules,
debts, reports, multi-currency. That is the bulk of `02-scope.md` stage 2, and none of it is
novel, which is precisely why it must be done plainly and quickly rather than cleverly.

Costly: owning the ledger means owning the risk. The predecessor could always fall back on
Wallet's own backups. Here, an encryption key lost is data lost, which is why export and the
encrypted archive are stage-0 and why backup prompting is a real feature rather than a setting.

Accepted: users with existing history must import it, and import fidelity will be imperfect
across a long tail of apps. Bridges exist so they do not have to choose on day one.
