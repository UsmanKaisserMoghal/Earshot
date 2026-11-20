# 0011 -- Three Gradle modules to start, split when it hurts

**Status:** accepted
**Date:** 2026-11-20
**Amends:** the ten-module table in `01-architecture.md` and `SETUP.md`.

## Context

The architecture names ten Gradle modules. The property that matters is one: **the difficult
logic has no Android imports, so it is tested on the JVM in milliseconds.** That needs exactly
one boundary. The other nine cost configuration, build time and cross-module ceremony for a
single developer and a fleet of agents who each have to learn the layout, and they buy
boundaries nobody is yet in a position to violate.

## Decision

**Three modules.**

| Module | Type | Holds |
|---|---|---|
| `core` | pure Kotlin/JVM, no Android dependency | domain model, money, rule engine, account resolution, merge ladder, enrichment, reconciliation, proposals, import/export formats, the Wallet feed mapping. Packages mirror the old module names: `core.domain`, `core.parsing`, `core.pipeline`, `core.intelligence`, `core.io` |
| `cli` | JVM application | the `earshot-cli` jar over `core` (ADR 0008) |
| `app` | Android application | Room over SQLCipher, capture, workers, HTTP, UI, widgets, DI. Packages: `app.data`, `app.capture`, `app.sync`, `app.ui`, `app.widgets` |

- **`core` must not depend on `android.*`, `androidx.*` or Room.** Enforced by the module type
  (it applies only the Kotlin JVM plugin) and by a test that scans its classpath.
- `core` defines repository **interfaces**; `app` implements them. Time, randomness and I/O
  enter `core` only through injected interfaces, so every pipeline test is deterministic.
- Package boundaries inside `core` are kept honest by an architecture test
  (`core.parsing` may not import `core.pipeline`, and so on down the pipeline).
- A package is promoted to its own module when one of these is true: incremental build of `app`
  exceeds 60 seconds after a one-file change; or a second consumer appears (a widget process, a
  second app). Not before.

## Consequences

Good: one `build.gradle.kts` per concern that actually differs. An agent can be told "you are
in `core`, you may not touch `app`" and the compiler enforces the half that matters.

Costly: nothing stops `app.ui` reaching into `app.data` directly. Convention and review hold
that line until a module boundary is worth its price.

Accepted: KMP readiness (ADR 0001) is unchanged; `core` is the module KMP would need.
