# CLAUDE.md -- Earshot

Project rules. These override the global config where they conflict.

## What this is

A native **Android** personal finance app whose defining feature is that it captures transactions
from bank notifications and SMS. Read [`docs/00-vision.md`](docs/00-vision.md) and
[`docs/01-architecture.md`](docs/01-architecture.md) before proposing anything structural.

It is a re-scope of `Wallet Sync` (a sibling repo, not a dependency). That project holds real
financial data and a real API token. **Nothing real is copied here.**
[`docs/09-inheritance.md`](docs/09-inheritance.md) lists what transfers.

## Licence

**Proprietary, all rights reserved.** Nobody may use this. The intent is to open the source later
under a non-commercial licence with commercial use sold separately -- see `LICENSING.md`. Two
consequences that bind work starting today:

- **No outside contribution is merged without a CLA.** Dual licensing needs single-party
  copyright, and that cannot be retrofitted.
- **Record every dependency's licence in `THIRD-PARTY.md` as it is added.** Avoid GPL and AGPL
  entirely; read SQLCipher's and any model's terms before shipping.
- **Git history is forever.** Nothing real -- statements, exports, account maps, tokens -- ever
  enters a commit, because deleting it later does not remove it.

## Read first

1. `docs/context.md` -- current state, the next action, open owner decisions.
2. `docs/11-build-protocol.md` -- how the build is run: the conductor reviews, workers build.
3. `docs/10-spec.md` -- what is built and how each piece is judged done.
4. `docs/00-vision.md` -- what this is and what it refuses to be.
5. `docs/01-architecture.md` -- the shape. Where it disagrees with ADRs 0004 to 0011 or the
   spec, they win.
6. `docs/04-roadmap.md` -- what is next.
7. `docs/adr/` -- decisions, numbered, immutable once accepted. Supersede, never edit.

## Hard rules

1. **No model, no heuristic and no learned rule ever decides an amount, a date, an account or a
   direction.** Those come from parsers that fail loudly. A regex that breaks produces nothing,
   which is detectable; a model that misreads produces a plausible number, which is not.
2. **Never destroy a record the user created.** Enrich it or raise a conflict. Never delete to
   make a balance come out right.
3. **A silent zero means a shape mismatch until proven otherwise.** It has happened five times in
   the predecessor. Verify a count before trusting it; refuse a partial parse rather than
   returning one.
4. **Rules are data.** A new bank is a JSON file in `assets/rules/`, never a code change or a
   release. Keep the format small and declarative.
5. **Observations are immutable and re-parsable.** Never mutate a captured message. Fixing a
   parser must be a re-parse of local data, not a lost transaction.
6. **Filter at the source.** The notification and SMS allowlist is applied *before* a row is
   written. Non-allowlisted content never enters the database, not even hashed.
7. **One encrypted store, one key.** Room over SQLCipher, key in the Keystore. No plaintext
   preferences, no second database, no secret outside it.
8. **Export always works.** If export is broken, the milestone is not done.
9. **Never commit real financial data.** No statements, no exports, no account maps, no message
   corpora, no tokens. Templates with invented digits only.
10. **The budget is a number.** Under 0.5% battery/day, under 45 MB idle, under 15 MB installed
    before models, cold start under 400 ms. Measured, not estimated. A regression is a bug.
11. **No foreground service.** The notification listener is system-bound; `dataSync` foreground
    services are capped at 6h/24h on API 35+.
12. **No analytics, no crash reporting, no attribution, no ads.** Nothing that sees user data
    leaves the device except an integration the user explicitly configured.

## Style

- **Kotlin**, Compose, Material 3 as substrate with a project theme on top.
- Domain logic lives in the `core-*` modules with **no Android imports**, so it is unit-testable
  on the JVM in milliseconds.
- Comments explain **why**, never what. A comment that restates the code is noise; a comment that
  records why a threshold is 3 days is the most valuable line in the file.
- **No em-dash characters** in code, scripts or docs. Use `--`.
- Forward slashes in paths.
- Conventional commits, compact but descriptive.
- Shell work via Git Bash; PowerShell only through `.ps1` files run with `pwsh -NoProfile -File`.

## Testing

- Every parser rule, merge window and resolution rule gets a case, and the case states **the
  failure it prevents**, not just the behaviour.
- The predecessor's ~45 selftest cases transfer verbatim as acceptance criteria. They encode
  traps that were expensive to find: declines carrying amounts, 3-D Secure prompts, a tail shared
  by four institutions, U+202F before AM/PM, a four-letter month.
- A test that agrees with the code instead of with reality is worse than no test.

## Design

UI/UX is not a finishing pass. See [`docs/03-design-system.md`](docs/03-design-system.md).
The HTML canvas in `docs/design/` is the vocabulary; the Compose theme mirrors its tokens.
Draw a screen before building it.

## Working with Usman

- Lead with the answer. No filler.
- Ask one clarifying question rather than guessing wrong.
- He verifies in the running app, and the app is the final acceptance surface. **Never treat a
  tool-reported success as done.**
- Numbered items when confirming several things; he answers by number.
- Ask in the message as plain text. He is often on his phone, where a question dialog cannot be
  answered.
- Builds are saved as an APK in `dist/`; he collects them himself. See
  `docs/11-build-protocol.md`.
