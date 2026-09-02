# Roadmap

Ordered so that something is usable early and nothing is built on an unproven assumption.
Stages match [`02-scope.md`](02-scope.md).

**The rule that sets the order:** capture is the product, but a capture pipeline with nowhere to
put records is untestable. So the spine comes first, thinly, and capture arrives on top of it.

---

## M0 -- Design before code

The only stage with no Kotlin, and the one most likely to be skipped and regretted.

- [x] **Three visual directions** drawn as phone artboards, so the choice is looked at rather
      than argued. See [`05-design-research.md`](05-design-research.md).
- [ ] **Pick a direction**, then rebuild the canvas in it: tokens, component sheet, the five
      destinations, the three critical screens, the capture flow, the trust map.
- [x] **Decide the name. Earshot**, 2026-09-02.
- [ ] **Decide the package id and register the matching domain.** It cannot be changed after
      publishing.
- [ ] Decide the remaining open questions in `02-scope.md`: cash, default taxonomy, and what
      "account" means for a phone-number wallet. (Budgets are settled: both models, per budget.)
- [ ] **Trademark clearance on the chosen name.** App-store and web search is not clearance;
      see `06-naming.md`.

**Done when** the review card and the certainty states can be pointed at, not described.

## M1 -- The spine

- [ ] Project skeleton, modules per [`01-architecture.md`](01-architecture.md), minSdk 29.
- [ ] Room over SQLCipher, Keystore key, biometric gate. Prove a reinstall loses the data.
- [ ] Accounts, records, categories, labels, transfers. Manual entry only.
- [ ] Import and **export**. Export ships in M1, not M4.
- [ ] The design system as real components.

**Done when** it is a usable, private, manual expense tracker. Unexciting and load-bearing.

## M2 -- Capture

The port of everything the predecessor proved. Bounded work with a known answer.

- [ ] Rule pack engine and format, ported from Python. Five packs already exist and their
      selftest cases are the acceptance criteria.
- [ ] Notification listener and SMS receiver plus provider sweep. Allowlist before storage.
- [ ] Observation -> event: the merge ladder.
- [ ] Account resolution and the `own` flag; card discovery from correlation.
- [ ] Review queue, evidence panel, create/enrich diff.
- [ ] Gap detection from stated balances.
- [ ] Per-rule auto-approve, earned.

**Done when** a week of live capture matches what the Python replay predicts for the same period,
and the numbers hold: ~92% of bank messages handled, account resolution at 100%.

## M3 -- A finance app

- [ ] Budgets, scheduled and recurring, debts and loans, goals.
- [ ] Multi-currency with the historical rate held on the record.
- [ ] Reports: where it went, what changed, cash flow, net worth.
- [ ] Attachments.

**Done when** someone with no other finance app installed is properly served.

## M4 -- Effort reduction

- [ ] Widgets: pending count first, then the sheet, quick add, forecast.
- [ ] Learned proposals from the user's own history.
- [ ] Offline OSM POI extract and the merchant gazetteer.
- [ ] Forecasts, recurrence discovery, anomaly detection.
- [ ] The teaching deck.

**Done when** the review queue is measurably shorter week on week without accuracy falling.

## M5 -- Meeting people where they are

- [ ] Wallet by BudgetBakers bridge.
- [ ] Importers for common apps' exports.
- [ ] Statement import as the completeness proof.
- [ ] Optional encrypted device-to-device sync.

## M6 -- Intelligence, if it earns it

- [ ] The benchmark harness, ported. It exists and has scored baselines.
- [ ] Embedding retrieval over the encrypted store.
- [ ] The critic: "would the user correct this?"
- [ ] A small language model, downloaded not shipped, for language tasks only.

**Nothing here ships without beating the deterministic baseline on real history.**

---

## Standing gates

Applied at every milestone, not at the end.

1. **The budget is a number.** Under 0.5% battery per day, under 45 MB idle, under 15 MB
   installed before models, cold start under 400 ms. Measured with `batterystats`, not estimated.
2. **No model decides a fact.**
3. **Export works.** If export breaks, the milestone is not done.
4. **The completeness proof runs.** Balance corroboration on-device; statement reconciliation on
   demand.
5. **Nothing destroys a user entry.** Enrich or conflict.
6. **A new bank is a JSON file**, never a release.

## What is deliberately deferred

- Play Store, signing, privacy policy, data-safety declarations. **Sideloaded until the app is
  worth publishing.** Note early that Play forbids these SMS permissions unless the app is the
  default SMS handler, so publication is a real question with a real answer, just not now.
- Regulatory and compliance review.
- Open-sourcing. Worth doing eventually; the licence and the secret-hygiene audit are the
  prerequisites, and both are cheaper if the repo is clean from commit one.
- Any second platform.
