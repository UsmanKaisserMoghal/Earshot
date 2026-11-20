# Roadmap

Rewritten 2026-11-20 after the plan review. The order below replaces the M0 to M6 order of
2026-09-02; the reasons are in ADR [0004](adr/0004-prove-capture-before-the-spine.md). Work
packages, acceptance and constants are in [`10-spec.md`](10-spec.md).

**The rule that sets the order:** build first whatever is least proven. Parsing is proven. A
ledger is a solved problem. Whether capture stays alive on the phone has never been measured,
so it is measured first.

---

## Phase 0 -- Skeleton and the delivery path

- [x] Decide the application id: `com.usmankaissermoghal.earshot`, 2026-11-20.
- [ ] S1: three modules, a proven version catalog, `THIRD-PARTY.md`, architecture tests.
- [ ] S2: a signed, empty APK saved to `dist/` and installed on the vivo.

**Done when** Usman reads a version number off the installed app.

## Phase 1 -- Engine and capture spike, in parallel

Engine (JVM):

- [ ] E1 to E4: primitives, rule engine, the five packs and the ported selftests, accounts and
      discovery.
- [ ] E5: the CLI, and the conformance diff against the Python reference over the real corpus.
- [ ] E6: merge ladder, enrich matching, transfer linking, balance corroboration, re-parse.

Capture (device):

- [ ] C1: encrypted store, raw key, proofs.
- [ ] C2: listener, SMS, sweeps, allowlist before storage.
- [ ] C3: debug list, health screen, lock, archive export.
- [ ] C4: seven days on the phone.

**Done when** the conformance diff shows zero unexplained differences, and the seven-day run
passes its gate: 98% of allowlisted SMS captured live, every listener outage reported, battery
and memory inside the budget.

## Phase 2 -- Ledger, review and the Wallet feed

- [ ] D1: the screens drawn at both depths and approved.
- [ ] L1, L2: the ledger store and the pipeline on the device.
- [ ] L3, L4: review, and the ledger interface with the Simple and Full depths.
- [ ] L5: export and import, including the encrypted archive.
- [ ] L6, L7: Wallet history import and the standing one-way feed.
- [ ] L8: gap notices and earned auto-approve.

**Done when** Usman has cleared the queue daily for two weeks, Wallet shows the same records,
an archive restores on a clean install, and the Python toolkit's write path is off.

## Phase 3 -- What he uses most

- [ ] Debts and loans.
- [ ] Planned payments: predicted, matched, closed.
- [ ] Charts.
- [ ] Pending-review widget.
- [ ] Learned proposals from his own history.
- [ ] Reconciliation import from the lab, and the retention job (ADR 0005).

**Done when** he opens Earshot first and Wallet second.

## Parked

Budgets and goals, multi-currency, the gazetteer and location, embeddings and any language
model, device sync, the Play Store, other importers, the teaching deck. Each has a stated
trigger in `10-spec.md` section 14. None is scheduled.

---

## Standing gates

Applied at every phase, not at the end.

1. **The budget is a number.** Under 0.5% battery per day, under 45 MB idle, under 15 MB
   installed, cold start under 400 ms. Measured, recorded in `docs/measurements.md`.
2. **No model decides a fact.**
3. **Export works**, from Phase 1's archive onward. If export breaks, the phase is not done.
4. **The completeness proof runs.** Liveness from the SMS provider in Phase 1; balance
   corroboration from Phase 2; statement reconciliation by import in Phase 3.
5. **Nothing destroys a user entry.** Enrich or conflict.
6. **A new bank is a JSON file**, never a release.
7. **Nothing real is committed.** Fixtures are synthetic.

## Deliberately deferred

- Trademark clearance, licence choice and the CLA. They matter at publication and cost nothing
  to delay; see `06-naming.md` and `LICENSING.md`.
- Play Store publication. Possible in principle: Play lists SMS-based money management as a
  permitted exception for the SMS permissions, reviewed case by case.
- Any second platform.
