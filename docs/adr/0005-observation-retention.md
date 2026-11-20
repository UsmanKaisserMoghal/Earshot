# 0005 -- Raw observations are kept until reconciled, plus 90 days

**Status:** accepted
**Date:** 2026-11-20
**Amends:** `01-architecture.md` "Retention" (raw body dropped after the event is written plus a
grace period). ADR 0002 stands and this makes it true.

## Context

Two accepted statements contradicted each other.

- ADR 0002 and hard rule 5: observations are immutable and re-parsable, which is what makes a
  parser bug cheap.
- The architecture document: the raw body is dropped once its event is written, leaving parsed
  fields and a hash.

Once the body is gone the observation cannot be re-parsed. For SMS the provider still holds the
message, so a re-sweep recovers it. **A notification is unrecoverable**: Android offers no
history API, and notifications are 37% of activity and partly disjoint from SMS.

The predecessor found four parser bugs after the fact, two of them only by counting. Each would
have been permanent data loss under the dropping policy.

## Decision

**The raw body of an observation is kept, encrypted, until the period it falls in has been
reconciled against a bank statement, and then for a further 90 days.** After that the body is
dropped and the parsed fields, the content hash and the provenance remain.

- "Reconciled" is a property of an `(account, period)` pair, set when a statement import for that
  account covers the period and the user accepts the result.
- **An observation in a period that is never reconciled is kept indefinitely.** Statements are
  the only proof that a parse was right; without one, the evidence is still needed.
- The user can purge raw bodies manually, per account or before a date, from Settings. The purge
  shows a count before it runs and is the only destructive path.
- Ignored observations (OTP, promo, decline) keep their body for 90 days from arrival and no
  longer. They can never reconcile, and an OTP archive is a liability.
- 90 days is the default and is a setting. It was chosen by Usman on 2026-11-20 as "some time
  more, like three months": long enough that a late statement correction or a rule fix found the
  following quarter can still replay.

The retention job runs in the periodic worker and reports what it dropped in the health log.

## Consequences

Good: every parser fix remains a local re-parse for as long as the fix could matter. The two
documents now agree.

Costly: the encrypted database holds more message text for longer. At a few thousand alerts a
year and under 300 bytes each this is single-digit megabytes; the cost is exposure, not space.
It is bounded by the allowlist (non-bank content never enters) and by the single key.

Accepted: a user who never imports statements accumulates raw alerts forever unless they purge.
The health screen says how many raw bodies are held and how far back, so it is visible.
