# Decisions (ADRs)

Numbered, dated, immutable once accepted. To change a decision, write a new ADR that supersedes
the old one; do not edit history.

Filename: `NNNN-short-slug.md`.

## Template

```markdown
# NNNN -- <Title>

**Status:** proposed | accepted | superseded by NNNN
**Date:** YYYY-MM-DD

## Context
The forces at play. What makes this a real decision rather than an obvious one.

## Decision
What we are doing, stated in the active voice.

## Consequences
What this makes easy, what it makes hard, and what we are giving up.
```

## Index

| # | Title | Status |
|---|---|---|
| [0001](0001-android-only.md) | Android only, native Kotlin, no cross-platform layer | accepted |
| [0002](0002-capture-is-the-product.md) | Capture is the product, and it stores observations rather than records | accepted |
| [0003](0003-own-the-ledger-and-never-lock-in.md) | Own the ledger, keep other apps as peers, and make leaving easy | accepted |

## Carried forward from Wallet Sync

Nine ADRs from the predecessor still hold and are being restated here as they become relevant to
built code rather than copied wholesale. The decisions they encode:

- observations / events / records, and the merge ladder
- location sampled cheapest-first; offline OSM extract so no coordinate leaves the device
- no foreground service, and a battery budget stated as numbers
- one SQLCipher database with the key in the Keystore
- enrich a matching manual record, never duplicate it
- push on approval, pull on a schedule, treat any token as expiring
- statistics for numbers, a small model for language, neither for facts
- a layered memory whose learning is promoted into deterministic rules
- a teaching deck of reversible, non-factual questions

See [`../09-inheritance.md`](../09-inheritance.md).
