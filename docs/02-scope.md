# Scope

> **Amended 2026-11-20.** The stages below describe the whole territory and still hold as a map.
> The build order is now [`04-roadmap.md`](04-roadmap.md): capture before the spine, the Wallet
> feed with the ledger, then debts, planned payments and charts. Budgets, goals, multi-currency,
> the gazetteer and sync are parked with stated triggers in [`10-spec.md`](10-spec.md).

What the app does, staged by when it earns its place. **Person 1 is Usman**, so the order is what
he needs first, not what demos best.

A feature is in a stage when the stage below it would be incomplete without it. Nothing here is a
promise about dates.

---

## Stage 0 -- The spine

Nothing works without these, and they are worth nothing on their own.

- Encrypted store, Keystore-backed, biometric gate.
- Accounts: create, edit, archive, opening balance, currency, type. Including cash.
- Records: create, edit, delete, search. Amount, date, account, payee, category, labels, note,
  place, attachment.
- Categories and labels, with the user's own taxonomy rather than an imposed one.
- Transfers as first-class movements, not two records that happen to cancel.
- Import and **export**, from day one. Export is a stage-0 feature because an app you cannot leave
  is a trap.

## Stage 1 -- Capture, which is the product

- **Notification listener** with a per-app allowlist applied *before* anything is stored.
- **SMS** live and by sweeping the provider, which is also the only route to history.
- **Rule packs** as hot-swappable JSON: senders, packages, patterns, ignore rules first.
- **Observation -> event -> record** with the merge ladder: bank reference, then
  account+amount+direction inside a window, then transfer pairing.
- **Account resolution** keyed on `(institution, tail)`, with card tails and account tails as
  separate namespaces, and an `own` flag for accounts tracked but not owned.
- **Review queue** with the evidence attached, a create/enrich diff, and per-rule auto-approve
  that has to be earned.
- **Enrich, never duplicate**: an alert matching a record the user already entered fills its
  blanks rather than creating a second one.
- **Gap detection**: alerts state a balance, so the app checks its own arithmetic and reports what
  it missed.

## Stage 2 -- A finance app, not a capture tool

The point at which someone with no other app installed is properly served.

- **Budgets, both models, user's choice per budget.** They are different mental models and each
  suits different money:
  - **Period** -- a ceiling per category per month, with rollover optional. Suits variable
    spending you want to observe: groceries, fuel, dining.
  - **Envelope** -- money assigned into named envelopes until income is fully allocated, and
    spending draws an envelope down. Suits committed money: rent, school fees, a repayment.
  Both read from the same records; only the allocation model differs. Burn-down is shown against
  elapsed time, never as a bare percentage -- a bar without the date mark is not information.
- **Scheduled and recurring**: standing orders, subscriptions, salary. Predicted, then matched to
  the real transaction when it arrives, then closed.
- **Debts and loans**: money lent and borrowed, per person, with repayment schedules and running
  balances. This is a first-class object in Pakistan, not an edge case.
- **Goals**: a target, a deadline, and what it implies per month.
- **Multi-currency**: rates, held per record, with the historical rate preserved rather than
  recomputed.
- **Attachments**: receipts on a record.
- **Reports**: where it went, how that changed, cash flow, net worth over time.

## Stage 3 -- The part that reduces effort

- **Widgets**: pending review count, a personally styled sheet of recent records and balances, a
  sync action, quick-add tiles, forecasts.
- **Quick add**: two taps, because most thin records exist only because proper entry was slow.
- **Learned proposals**: category, payee, labels and notes from the user's own history.
- **Place and merchant resolution**: an offline OSM POI extract plus a gazetteer that fills as it
  is confirmed. No coordinate leaves the device.
- **Forecasts and anomalies**: month-end projection, recurring-payment discovery, "this is unlike
  your usual spending here".
- **The teaching deck**: a swipe queue of single, reversible, non-factual questions, ordered by
  what the system is least sure about. Every answer is a label. Its purpose is to make itself
  shorter.

## Stage 4 -- Meeting people where they are

- **Bridges**: push records into an app the user already uses, so trying this one is not a leap.
  Wallet by BudgetBakers first; its REST API is already understood and exercised.
- **Importers** for the export formats of common apps.
- **Statement import**: PDF and CSV, parsed, and used as the completeness proof rather than as a
  data source.
- **Optional encrypted sync** between the user's own devices. Off by default, ciphertext only,
  and never required for the app to work.

## Deliberately out of scope

Naming these is as useful as naming what is in.

- **Bank credentials and aggregators.** Never. It is the entire privacy claim.
- **Investment tracking and portfolio performance.** A different app with a different data source.
- **Tax preparation.** Jurisdiction-specific, high-liability, low overlap.
- **Shared or household ledgers**, for now. Multi-user identity and permissions is a different
  product, and stage 4 sync is between *one person's* devices.
- **Advice, product recommendations, referrals.** The moment the app has an opinion about where
  to put money, its incentives stop matching the user's.
- **A server that holds plaintext.** Sync carries ciphertext or it does not exist.
- **iOS.** ADR 0001.

## Open, and worth deciding early

- **Where cash fits.** Cash spending is invisible to capture and is a large share of real
  behaviour in Pakistan. Withdrawals are visible, so the balance is knowable even when the
  breakdown is not. Prompting after a withdrawal is promising and easy to get wrong.
- **How much of the taxonomy to ship.** A default category tree is a strong opinion. Starting
  empty is honest and feels broken.
- ~~Whether budgets are periods or envelopes.~~ **Decided: both, chosen per budget.** The open
  part is narrower and still real -- what the app does when the two models disagree about the
  same money, and which one a new user is offered first.
- **What "account" means for a wallet keyed on a phone number.** The predecessor found one tail
  shared by four institutions, which broke a natural assumption.
