# 0006 -- Arrival time is a recorded fact, and an undated event uses it visibly

**Status:** accepted
**Date:** 2026-11-20
**Amends:** ADR 0002, the paragraph "The event date comes from the message content, never from
arrival. Where the content states no date, the event is low confidence and held." The rest of
0002 stands.

## Context

ADR 0002 holds any event whose message states no date. The predecessor's corpus shows that
**most notification shapes state no date**, and its own rule checker reports a missing date
group as a warning for exactly that reason. Under 0002 as written, most notification-derived
events would sit in review for ever and no notification rule could earn auto-approve. The
predecessor's Python in fact fell back to arrival time; the two documents disagreed.

Hard rule 1 says no model, heuristic or learned rule decides a date. Arrival time is none of
those. `StatusBarNotification.postTime` and the SMS provider's `date` and `date_sent` are
timestamps recorded by the operating system and the network. They are facts about the
observation. What they are not is a statement of when the money moved, and an alert can be a
day or two late.

## Decision

**Every event carries a date and the source of that date.**

| `dateSource` | Meaning | Certainty shown |
|---|---|---|
| `content` | parsed from the message by a rule | confirmed-grade |
| `sent` | SMS `date_sent` (network timestamp), no content date | unsure mark on the date field |
| `arrival` | notification `postTime` or SMS `date`, no content date | unsure mark on the date field |
| `statement` | corrected by a reconciled statement line | confirmed-grade |
| `user` | the user set it | confirmed-grade |

- Precedence when building an event: `content` > `sent` > `arrival`. Merging two observations of
  one movement keeps the strongest source.
- An event dated by `sent` or `arrival` is **not held for that reason alone**. It goes to review
  like any other, with the date field carrying the "unsure" treatment from the certainty
  language, and it may be auto-approved by a rule that has earned it.
- **The timestamp is always the system's, never the time Earshot happened to read it.** A
  provider sweep uses the row's own `date` and `date_sent`; a reconnect sweep of
  `getActiveNotifications()` uses each notification's own `postTime`. The time of capture is
  stored separately as `capturedAt` and is never a date source. An observation for which no
  system timestamp exists is held.
- A statement line that matches the event within the merge window overwrites the date, sets
  `dateSource = statement`, and records the previous value in the event's history.
- The date is local wall-clock in `Asia/Karachi` semantics: stored as a local date plus the
  original instant, never re-derived from the instant in another zone.

## Consequences

Good: the queue is not flooded by a property of the banks' wording. The uncertainty lands on the
one field it belongs to, which is what the design system already asks for.

Costly: a late alert lands on the wrong day until a statement corrects it. That is visible (the
date is marked) and correctable (reconciliation), which is the standard this project sets:
not "always right" but "never silently wrong".

Accepted: `arrival` dates make same-day ordering unreliable across midnight. Reports that bucket
by day carry the same caveat as the records they are made of.
