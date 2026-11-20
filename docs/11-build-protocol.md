# Build protocol

How the build is run. The conductor (the orchestrating session) plans, briefs, reviews and
judges. **Sonnet workers write the code.** Usman verifies in the running app, and that is the
final acceptance surface.

Read [`10-spec.md`](10-spec.md) first. State lives in [`context.md`](context.md).

## Roles

| Who | Does | Does not |
|---|---|---|
| **Conductor** | picks the next work packages, writes briefs, spawns workers, reviews every diff, runs the gates, merges, builds and delivers the APK, keeps `context.md` current, writes ADRs and spec addenda | write application code. A fix found in review goes back to the worker or to a new one |
| **Worker** (Claude Sonnet, one per work package, own worktree and branch) | implements exactly one work package against its acceptance, with tests, and hands back a structured result | change scope, edit ADRs or the spec, touch another package's files, add a dependency without recording it |
| **Usman** | answers numbered questions, installs builds, verifies behaviour on the device, owns every product decision | need to read code |

Workers are spawned as durable fleet sessions: `agent: "claude"`, `model: "claude-sonnet-5-5"`,
effort `medium` for a bounded package and `high` for E6, C2, L2 and L7. Escalate effort, then
model, only on objective signals: tests failing after a retry, a non-zero gate, no result
handed back. Reads, searches and summaries inside the conductor's own reasoning use native
subagents, not fleet workers.

## The brief

Every spawn carries all of this; a brief that cannot be written means the package is not
understood yet.

```
OBJECTIVE   one sentence: the work package id and what exists when it is done
READ FIRST  CLAUDE.md, docs/10-spec.md sections <n>, ADRs <nnnn>, and the reference files
BUILD       the files and packages this worker owns
ACCEPTANCE  the acceptance cell from the spec, verbatim, plus the gates below
BOUNDARIES  what must not be touched; what must not be read
OUTPUT      fleet_result with: status, summary, files changed, the exact test command and its
            output tail, anything the spec got wrong or left open, anything UNVERIFIED met
```

Standing boundaries, repeated in every brief:

1. The hard rules in `CLAUDE.md` bind. Read them.
2. **Nothing real enters the repo.** Fixtures are synthetic with invented digits and names.
3. In the Wallet Sync repo a worker may read only source and rule files named in its brief.
   Never `data/`, `private/`, `Confidential/`, `exports/`, `plans/backfill/`,
   `docs/07-private-ledger/`, `.env`, or any token. **Comments and docstrings there contain real
   account details: port the logic, rewrite the words.**
4. No model, heuristic or learned rule decides an amount, a date, an account or a direction.
5. Every test names the failure it prevents. A test that agrees with the code and not with
   reality is rejected in review.
6. A new dependency is added to the version catalog and `THIRD-PARTY.md` in the same change. No
   GPL, no AGPL, no analytics.
7. No em-dash characters anywhere. Comments say why, never what.
8. If the spec is wrong or silent, stop and say so in the result. Do not improvise a decision.

## Review, per work package

The conductor does all of these before merging; a tool-reported success is not done.

1. Read the whole diff. Check it against the acceptance cell line by line.
2. Run `gradlew check` in the worker's worktree. Read the output; do not trust the summary.
3. **Count things.** A silent zero is a shape mismatch until proven otherwise: number of tests
   run, rules loaded, fixtures parsed, rows migrated. Zero or a suspiciously round number is
   investigated.
4. Scan the diff for anything that looks real: digit runs, names, tokens, file paths into the
   Wallet Sync data folders.
5. Check the standing gates that apply: export works; `core` has no Android import; no new
   network destination; budget measurements where the package touches startup, memory or
   background work.
6. For risky packages (E6, C1, C2, L5, L7) run an independent review with a fresh agent given
   the code and the spec section, not the worker's summary.
7. Merge to `main` with a conventional commit. Update `context.md`.

A package that fails review goes back with the specific failures. Two failed rounds on the same
point means the brief or the spec is wrong; fix that instead of asking a third time.

## Order and parallelism

```
S1 -> S2 -> [ E1 -> E2 -> E3 -> E5 ]        engine line
            [ E4 (after E1) -> E6 ]
            [ C1 -> C2 -> C3 -> C4 ]         capture line, in parallel with the engine
D1 (design, during C4's seven days)
L1 -> L2 -> L3, L4 (parallel) -> L5 -> L6 -> L7 -> L8
```

At most three workers at once. Two packages never own the same files; where they must touch a
shared file (the version catalog, the manifest, the DI container) the conductor serialises the
merges. C4 is seven days of wall-clock time on the phone: the engine line, E6 and D1 fill it.

## Delivering a build

1. One-time: a release keystore is created outside the repo (default
   `~/.earshot/earshot-release.jks`) and its path and passwords go in the **user-level**
   `~/.gradle/gradle.properties`. Usman backs the keystore up somewhere that is not this
   machine. Losing it means the next build cannot update the installed app, and installing a
   differently signed build means uninstalling, which destroys the database key and the data.
2. The conductor bumps `versionCode`, runs `gradlew :app:assembleRelease`, verifies the
   signature with `apksigner verify --print-certs` and checks the size against the 15 MB budget.
3. The APK is copied to `dist/earshot-<versionName>-<versionCode>.apk` in the project folder
   (gitignored). Usman collects it from there. **Do not push builds to his phone**; he said so
   on 2026-11-20.
4. The message announcing it gives the full path and lists: what changed; what to check, numbered; what is known
   not to work yet. He replies by number.
5. From Phase 2 on, the same message reminds him to export an archive before installing, until
   an update has been proven to preserve data twice.

## Keeping state

`docs/context.md` is the handover. After every merge and every delivery it records: packages
done, in progress and next; open owner decisions; measurements; anything UNVERIFIED that was
settled and how. A new session reads `CLAUDE.md`, then `context.md`, then this file, then the
spec sections for the next package, and nothing else until it needs it.
