# 0002 -- Capture is the product, and it stores observations rather than records

**Status:** accepted
**Date:** 2026-09-02

## Context

Every feature in this app except one exists in a dozen others. Accounts, budgets, categories,
reports -- all solved, repeatedly, for years. The only thing that is not solved for most of the
world is **getting the transactions in without typing them.**

Aggregators solved it for North America and Europe. Nobody solved it for Pakistan, and the reason
is that there is nothing to aggregate: no open-banking regime a third party can read, no
consumer transaction API from any local bank. What exists instead is an alert stream -- an SMS or
a push notification per transaction -- that already arrives on the phone within seconds.

The predecessor project measured that stream against a real ledger: **80% of all activity is
recoverable from alerts alone.** That is the product.

The design question is what to do with an alert once it arrives, and the naive answer is wrong.
Alerts are late, sometimes by a day or two. They duplicate. They sometimes never arrive. The same
transaction appears on two routes with different wording. An internal transfer fires an alert on
both sides. And a large share of messages carry a real amount while describing something that is
not a transaction at all.

One message is not one record, and a pipeline built as though it were produces a ledger that is
confidently wrong.

## Decision

**Capture is the app's first-class concern, and it stores three things, not one.**

```
  observation   the raw arrival. Immutable, append-only, never deduplicated.
       |
       v        rule packs
     event      one real movement of money. Merged, deduped, confidence-bearing.
       |
       v        review, or a rule that earned auto-approve
     record     the ledger.
```

**Observations are immutable and kept.** A parser that is wrong today is re-run over stored
observations tomorrow. This is what makes parser bugs cheap instead of permanent, and the
predecessor found four of them.

**Events are the deduplication unit**, merged by a ladder, strongest first: a bank reference;
then account, amount and direction within a window; then a transfer pair (opposite directions,
equal amount, two of the user's own accounts). The window is wide on purpose -- a double record
is a worse failure than two same-amount payments merged, and the second is caught in review.

**The event date comes from the message content, never from arrival.** Where the content states
no date, the event is low confidence and held, rather than silently dated on arrival.

**Ignore rules come first and the first match wins.** 11.6% of real bank messages carry an amount
and are not transactions: declines, failed payments, 3-D Secure prompts, authorisation holds,
payment requests. The 3-D Secure prompt is the worst, because writing it double-counts the spend
that follows.

**Gaps are detected, not assumed away.** Most alerts state a balance. The app checks its own
arithmetic against that and names the amount it cannot account for.

**Both routes, always.** Notifications alone reach ~37% of activity; SMS takes it to 80%. They
are partly disjoint, so completeness needs both. SMS is also the only route with history: the
provider holds every alert ever received.

**Filter before storing.** The allowlist is applied before a row is written, so non-allowlisted
messages never enter the database. This is a privacy control, not an optimisation, and it is what
makes the notification permission defensible.

## Consequences

Good: duplicates, late arrivals, missing alerts and internal transfers each have a named
mechanism rather than being hoped away. Re-parsing a year of alerts after fixing a rule is a
local pass. The pipeline can state its own error rate.

Costly: three tables and a merge engine where one staging table would do, and merge windows are
tuning constants that will be wrong at first. They are configuration with a recorded rationale,
and every merge is stored on the event so a wrong one is visible and reversible.

Accepted: capture will never be complete. Alerts are best-effort and the app says so. The claim
is not "we caught everything", it is "here is what we caught and here is what is missing".

Accepted: the notification and SMS permissions are the most invasive an Android app can request.
They are justified only by the allowlist, by everything staying on-device, and by the app never
having a network destination the user did not configure. If that ever stops being true, the
permission stops being defensible.
