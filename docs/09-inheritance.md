# What comes from Wallet Sync, and what does not

This repo is deliberately **not** linked to `Wallet Sync`. That project is Usman's personal ledger
repair and automation toolkit; it holds real financial data, real statements, and a real API
token. Keeping the two apart is a privacy decision before it is a tidiness one, and it is what
makes open-sourcing this repo possible later.

But the predecessor did the expensive work, and most of it transfers.

## The findings that shaped this design

Each cost real time to learn and none of them should be relearned.

**On capture**

- Notifications alone reach ~37% of ledger activity. **Adding SMS takes it to 80%.** Neither
  route is complete and they are partly disjoint.
- **11.6% of bank messages carry an amount and are not transactions** -- declines, failed
  payments, 3-D Secure prompts, authorisation holds, payment requests. The 3-D Secure prompt is
  the nastiest: writing it double-counts the spend that follows.
- Promotional messages carry amounts too, about a third of all traffic. **The presence of money
  is not evidence of a transaction.**
- **Most notification shapes carry no date.** The record date then falls back to arrival, so a
  late alert lands on the wrong day and only a statement can correct it.
- Foreign-currency card spends never state the settlement amount. Always review.
- **A mail-client notification shows the subject, not the body.** Only 3% carried an amount, so
  email is a reconciliation route, not a capture route.
- Android hides some notification content entirely ("Sensitive notification content hidden"),
  recoverable only through `READ_SMS`.

**On identity**

- **A tail alone never identifies an account.** One four-digit tail belonged to four institutions
  at once, because wallets key the account on the mobile number. Every lookup is
  `(institution, tail)`.
- **Card tails and account tails are different namespaces.** Transfers print the account,
  purchases often print the card, and they are different numbers for the same account.
- Some sources print no tail at all, resolvable only when the institution has one account -- and
  that inference must be recorded as such, never mistaken for a match.
- **An account can be resolvable without being the user's.** Someone else's account signed into
  from the same phone must resolve, so its records land somewhere, and must never count as a
  transfer counterpart.
- **Unknown cards are routine.** Correlating a tail's transactions against existing records
  identifies the account with high accuracy, and calibration matters: thin evidence must land in
  the band that always asks.

**On method**

- **Analyse a message corpus without reading it**: mask every value, cluster by shape, align each
  cluster token by token. What is identical across the cluster is the bank's wording; what varies
  is data. The output is a template with every personal value provably removed. This is how five
  rule packs were written, and it is better than reading, not a compromise.
- **A silent zero means a shape mismatch until proven otherwise.** Five times: a "full" pull
  returning 66 of 3,494 rows; a doctor reporting 0 of 14 accounts; a balances view returning 0.00
  for everything; statement parsers dropping ~370,000; and a field read as `amount` when the key
  was `value`, which scored every comparison at zero while looking healthy.
- **Two parser bugs found by counting, not by reading**: a narrow no-break space (U+202F) before
  AM/PM, which makes a plain-space pattern match nothing at all; and "Sept", a four-letter month,
  which did not error but silently merged records into their neighbours.
- **A test that agrees with the code instead of with reality is worse than no test.**
- **Never delete a user's own record to reach a target.** The predecessor was once about to
  delete 25 of Usman's entries, including an iPhone purchase carrying his own note, because
  verified statements were silent about them. Reaching a balance by destroying his tracking would
  have inverted the project's purpose.

## Code and data that transfers

| From Wallet Sync | To here | How |
|---|---|---|
| `parsing.py` -- rule engine | `core-parsing` | port to Kotlin; the format is unchanged |
| `rules/*.json` -- five institutions | `assets/rules/` | **copied as-is**; they are data, not code |
| `accounts_map.py` | `core-pipeline` | port; the logic is small and the rules are hard-won |
| `discovery.py` -- card binding | `core-pipeline` | port |
| `notifications.py` -- reader, template induction | stays in Python | a corpus tool, not an app concern |
| `benchmark.py` | `core-intelligence` + a JVM harness | port when M6 starts |
| `classify.py` -- learned proposals | `core-intelligence` | port |
| statement parsers, reconciliation | stays in Python, for now | the completeness proof can run offline |
| selftest cases | JVM unit tests | **the acceptance criteria transfer verbatim** |

The five rule packs and their ~45 selftest cases are the single most valuable thing carried over.
They encode every trap above as an executable check.

## What does not transfer

- **Any real data.** No statements, no exports, no account map, no corpus, no token. The account
  map here is a user-populated file with a committed template only.
- **The Wallet API client and write path.** It becomes one integration adapter in `sync`, not the
  centre of the app.
- **The plan-file write model.** It existed because writes went to someone else's ledger and had
  to be reviewable and reversible. Here the ledger is ours and the review happens in the UI.
- **The private-ledger container setup.** Ours is an on-device database.

## The relationship going forward

`Wallet Sync` stays alive as the **laboratory**: corpus analysis, rule development, statement
reconciliation and model benchmarking are faster in Python on a laptop than in Kotlin on a phone,
and none of them need to ship. Rule packs are developed there and copied here.

That is the same division that already worked: **rules are data, so the runtime that develops
them and the runtime that runs them do not have to be the same.**
