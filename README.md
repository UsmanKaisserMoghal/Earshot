# Earshot

**A personal finance app for Android that fills itself in.**

*Your money, within earshot.*

It reads the bank alerts already arriving on your phone -- push notifications and SMS -- works out
what happened, and asks you only about the parts it cannot settle on its own. No bank login, no
aggregator, no server. Everything lives encrypted on the device.

## Status

**Specified, not started. No code yet, deliberately.** See [`docs/context.md`](docs/context.md).

The hard part is already proven. A predecessor project parsed **8,316 real bank alerts** across
five Pakistani institutions and recovered **80% of all ledger activity**, with 100% account
resolution and parsers that reconcile against bank statements rather than merely producing
output. What that project could not do was own the ledger it was writing into.

This repo is that engine, rebuilt as its own app.

## Why it exists

Aggregators -- Plaid, TrueLayer, Salt Edge -- cover North America and Europe. They do not cover
Pakistan, and they thinly cover most of South Asia, the Middle East, Africa and Latin America.
In those markets **the bank alert is the only real-time transaction feed that exists**, and it is
already on the phone.

## Android only

Not a compromise, a consequence. `NotificationListenerService` and `READ_SMS` have no iOS
equivalent and will not get one: the sole 2026 exception is EU-only notification forwarding to
wearable accessories, whose terms forbid using the data for profiling or model training. The
capture mechanism cannot exist on iOS. See [`docs/adr/0001-android-only.md`](docs/adr/0001-android-only.md).

## Licence

**Proprietary. All rights reserved.** Copyright (c) 2026 Usman Kaisser Moghal.

No permission is granted to use, copy, modify or distribute this software. See
[`LICENSE`](LICENSE).

The intent is to open the source later under a **non-commercial** licence -- free for personal
use and for people who want to develop on it, with commercial use requiring a separate paid
licence. That model, what it requires, and why "source-available non-commercial" is not the same
thing as open source: [`LICENSING.md`](LICENSING.md).

## Getting started

There is no build yet. [`SETUP.md`](SETUP.md) covers the toolchain, the device preparation and
the first milestone.

## Documentation

| Document | Answers |
|---|---|
| [`docs/00-vision.md`](docs/00-vision.md) | What this is, who for, and what it refuses to be |
| [`docs/01-architecture.md`](docs/01-architecture.md) | The technical shape, and why |
| [`docs/02-scope.md`](docs/02-scope.md) | Every feature, staged, plus what is out of scope |
| [`docs/03-design-system.md`](docs/03-design-system.md) | UI/UX, and the visual language of certainty |
| [`docs/04-roadmap.md`](docs/04-roadmap.md) | Order of work and the standing gates |
| [`docs/05-design-research.md`](docs/05-design-research.md) | What good looks like in 2026, and what to reuse rather than build |
| [`docs/06-naming.md`](docs/06-naming.md) | How the name was chosen, and what it still needs |
| [`docs/09-inheritance.md`](docs/09-inheritance.md) | What carries over from the predecessor, and what does not |
| [`docs/10-spec.md`](docs/10-spec.md) | The build specification: contracts, constants, work packages, acceptance |
| [`docs/11-build-protocol.md`](docs/11-build-protocol.md) | How the build is run, reviewed and delivered to the phone |
| [`docs/context.md`](docs/context.md) | Current state and the next action |
| [`docs/adr/`](docs/adr/) | Decisions, numbered and immutable once accepted |
| [`docs/design/`](docs/design/) | The design canvas: components, screens, flows |

## The principles, in short

1. **Never invent a fact.** Amounts, dates, accounts and directions come from rules that fail
   loudly. No model decides them.
2. **Never destroy the user's own entry.** Enrich, or raise a conflict.
3. **Prove completeness.** A feed that cannot say what it missed is worse than none.
4. **The device is the source of truth.** Servers, if any, hold ciphertext.
5. **Earn automation.** Review is the default.
6. **Learning ends in readable rules**, not weights.
7. **Export always works.** An app you cannot leave is a trap.
