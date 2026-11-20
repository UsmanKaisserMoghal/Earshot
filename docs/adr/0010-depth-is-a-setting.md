# 0010 -- Depth is a setting: one app, a simple view and a full view

**Status:** accepted
**Date:** 2026-11-20

## Context

Usman's brief for the interface, 2026-11-20: a cleaner version of the Wallet app, with options
in the view -- not themes, but the ability to make it more complex or more simple; to be a power
user or keep it light; and **to switch between the two whenever he likes**.

That is a real requirement and an unusual one. Most finance apps pick a density and offer a dark
mode. The usual ways to fake this are worse than not doing it: a "pro" screen bolted on beside
the normal one, or dozens of independent toggles that nobody can reason about.

It also has to coexist with `03-design-system.md`, which says one primary action per screen and
that the certainty language is the most important system in the app.

## Decision

**The app has a single setting called Depth with two named levels, Simple and Full, switchable
at any time from any top-level screen, plus per-screen view options in Full.**

1. **Depth is presentation only.** It never changes what is captured, stored, computed or
   exported. Switching level loses nothing and migrates nothing. A record edited in Full looks
   correct in Simple.
2. **Simple** shows, per screen, the one answer that screen exists for. Fewer destinations in
   the bar, fewer fields per row, one chart per report, defaults chosen for you.
3. **Full** shows everything Simple does plus the secondary fields, the filters, the alternative
   views and the per-screen options (group by, sort, columns, which cards appear on Today).
4. **Every component declares its depth.** A field, card, action or destination is tagged
   `Simple` (always shown) or `Full` (shown only in Full). There is no third level and no
   per-item toggle outside the per-screen options. This is one mechanism, in one place
   (`ui/depth`), consulted by composables through a `CompositionLocal`.
5. **Certainty marks, evidence and the review queue are `Simple`.** Trust is not a power-user
   feature. What Full adds to them is detail (rule id, confidence figure, raw observation list),
   never their presence.
6. **The switch is one tap**, in the top bar's overflow on every destination and in Settings.
   It applies instantly, with no restart and no navigation reset where the current screen exists
   in both levels.
7. **Per-screen options persist per level**, in the encrypted store.
8. The visual substrate is Material 3 with a restrained project theme: calm neutral ground, one
   accent, typography carrying hierarchy. "A cleaner Wallet" is the reference for structure
   (accounts strip, record list, planned payments, debts, charts); the certainty language and
   the review flow are ours.

The concrete tagging of every screen is in `10-spec.md`, section "Screens and depth".

## Consequences

Good: one app serves the quick glance at a shop counter and the Sunday-evening audit. The rule
"declare a depth for everything" forces each new field to answer whether it is essential.

Costly: every screen is designed twice, in the sense that it must be coherent with and without
its `Full` parts. Layouts cannot depend on a `Full` element being present. Screenshot tests run
at both levels.

Costly: a third level will be asked for. The answer is no until two levels have demonstrably
failed; three levels is where this becomes the toggle forest it was meant to avoid.

Accepted: this settles the open design-direction item in M0. The three drawn directions
(Paper, Signal, Expressive) are superseded by: Material 3 substrate, restrained theme, light and
dark, and the depth mechanism above.
