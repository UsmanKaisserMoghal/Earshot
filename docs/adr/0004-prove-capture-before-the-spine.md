# 0004 -- Prove live capture before building the spine

**Status:** accepted
**Date:** 2026-11-20
**Supersedes:** the milestone order in `04-roadmap.md` as written on 2026-09-02 (M1 spine, then M2 capture)

## Context

The first roadmap put a manual expense tracker (M1) ahead of capture (M2), on the reasoning that
a capture pipeline with nowhere to put records is untestable.

That reasoning tested the wrong risk. Parsing is already proven: 8,316 real alerts, five rule
packs, about 45 selftest cases. A ledger with accounts and records is solved in a dozen apps and
carries no risk at all. The one thing nobody has measured is whether a system-bound
`NotificationListenerService` and an SMS receiver **stay alive on a vivo X200 Pro under
OriginOS 6**, with no foreground service, for a week, inside the battery budget. The predecessor
corpus was an export, not a live capture, and the only live listener in its history (Google Pay)
quietly died.

If liveness fails, the product changes shape. Finding that out after building accounts, records,
categories, import and a design system would be the expensive order.

## Decision

**The first Kotlin written is the engine and a capture spike, in parallel. The spine follows.**

1. **Engine (JVM only).** The rule engine, account resolution and merge ladder, ported to pure
   Kotlin, with the selftest cases as acceptance and a byte-for-byte diff against the Python
   reference over the real corpus, run outside this repo.
2. **Capture spike (device).** A bare app: listener, SMS receiver, provider sweep, one encrypted
   table of observations, a debug list, a health log, export. It runs on the phone for seven
   days. The SMS provider is the oracle: every allowlisted SMS in the provider must also be in
   the observation table.
3. **Only then** the thin ledger, review queue and Wallet feed, on top of both.

The spike is not throwaway. Its capture module, its store and its health log are the production
ones; what it lacks is everything downstream.

## Consequences

Good: the unproven assumption is tested in week one, on the real device, with a pass/fail number.
The engine's acceptance is a diff, available in days rather than after "a week of live capture".

Costly: the first build Usman installs shows a debug list, not a finance app. That is accepted;
its purpose is a measurement.

Accepted: if the spike fails its gate (see `10-spec.md`, WP-C4), the response is an ADR, not a
workaround. The known candidates are an SMS-only route with a launch sweep, or revisiting the
no-foreground-service rule with the 6h/24h cap in view.
