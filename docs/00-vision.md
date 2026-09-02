# What this is

**A personal finance app that fills itself in.**

**Earshot.** Chosen 2026-09-02. Not yet trademark-cleared -- see [`06-naming.md`](06-naming.md).

## The one-sentence version

Most finance apps are a data-entry chore wearing a dashboard. This one reads the alerts your
bank already sends you, works out what happened, and asks you only about the parts it cannot
settle on its own.

## Where it comes from

This is a re-scope, not a fresh idea. It grew out of `Wallet Sync`, a toolkit built to repair and
then automate one person's ledger in Wallet by BudgetBakers. That project proved the hard part
works, against real data:

- **8,316 real bank alerts parsed** -- push notifications and SMS -- across five Pakistani
  institutions, without a human reading the corpus.
- **80% of all ledger activity** recoverable from alerts alone.
- **100% account resolution**, including the case where one tail belongs to four institutions.
- Parsers that **reconcile against bank statements**, not merely produce output.

What it also proved is that the capture engine was the whole value, and that being a companion to
someone else's app was the ceiling. Everything downstream -- categories, budgets, forecasts,
review, the learning loop -- was being bolted onto a ledger we did not own.

So: own the ledger. Keep Wallet as one integration among several.

Full inheritance: [`09-inheritance.md`](09-inheritance.md).

## Who it is for

**Person 1 is Usman**, and that stays true until it works for him. Everything below is a
consequence of building for a real person with real money rather than for a market.

Beyond that, the natural audience is anyone whose banks do not connect to aggregators. Plaid,
TrueLayer and Salt Edge cover North America and Europe. They do not cover Pakistan, and they
thinly cover most of South Asia, the Middle East, Africa and Latin America. **In those markets
the bank alert is the only real-time transaction feed that exists**, and it arrives on hundreds of
millions of phones already.

That is the wedge. Not "another budgeting app" but the one that works where aggregators do not.

And it is an Android wedge specifically: those are overwhelmingly Android markets, and Android is
the only platform that will let an app read the alerts. See [`adr/0001-android-only.md`](adr/0001-android-only.md).

## What makes it different

0. **It is an Android app, and only an Android app.** Not a compromise -- a consequence. The
   capture mechanism does not exist on iOS and never will (ADR 0001).
1. **It fills itself in.** Notification and SMS capture is the product, not a feature.
2. **It works with no bank login.** No aggregator, no credentials, no OAuth to a bank. The data
   is already on the phone.
3. **It is private by construction.** Everything lives in an encrypted database on the device.
   Nothing needs a server to work.
4. **It knows what it missed.** Bank alerts state a balance; the app checks its own arithmetic
   against it and reports gaps rather than hiding them. A feed that cannot tell you what it
   missed is worse than useless, because you trust it.
5. **It learns from corrections**, and the learning ends in plain rules you can read, not in
   model weights you cannot.
6. **It does not lock you in.** Import, export, and two-way bridges to apps you already use.

## What it is not

- **Not an aggregator.** No bank credentials, ever.
- **Not a cloud service.** Sync is optional, end-to-end encrypted, and off by default.
- **Not an advice engine.** It reports what your money did. It does not sell you products.
- **Not free of your judgement.** It proposes; you decide. Nothing reaches your ledger unreviewed
  until a specific rule has earned it.

## The core loop

```
   bank alert  ──▶  observation  ──▶  event  ──▶  record  ──▶  your ledger
   (push/SMS)       raw, kept        merged,      reviewed
                                     deduped      or auto-approved
                                        │
                                        ▼
                                  reconciliation
                          against statements and stated balances
                                        │
                                        ▼
                                  "here is what I missed"
```

Every arrow is reversible and every step keeps its evidence.

## Principles, in priority order

1. **Never invent a fact.** Amounts, dates, accounts and directions come from rules that fail
   loudly. No model decides them, ever.
2. **Never destroy the user's own entry.** Enrich it, or raise a conflict. Never delete to make a
   number come out right.
3. **Prove completeness, do not assume it.** Reconciliation is not optional.
4. **The device is the source of truth.** Servers are optional and hold only ciphertext.
5. **Earn automation.** Review is the default; auto-approve is granted per rule, on evidence.
6. **Make the machine cheaper over time.** What is learned should become a readable rule.
7. **Measure, do not adjectivise.** "Optimised" is not a criterion; 0.5% battery per day is.

## The name

**Earshot.** Your money, within earshot.

It names the mechanism, which nothing else in this category does: the app hears what your bank
already tells you. And it does so from the user's side -- *overheard* is something done to you,
*earshot* is a range you are inside. For an app that reads your notifications, that difference is
the whole difference.

It is also in the right semantic field. Storage words (ledger, khata, tally, vault) describe a
container, and a container does not learn. Perception words describe an agent. That is how the
intelligence gets signalled, without a buzzword and without an `AI` suffix that would misrepresent
a product whose first principle is that no model decides a fact.

Full reasoning, the rejected candidates, and the trademark caveat: [`06-naming.md`](06-naming.md).
