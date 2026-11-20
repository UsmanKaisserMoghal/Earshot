# 0008 -- One parsing engine, hosted twice

**Status:** accepted
**Date:** 2026-11-20

## Context

Rules are data (hard rule 4) and are developed in the Python laboratory, then run on the phone.
The predecessor already anticipated the split: packs use Java named groups, and the Python
reference converts them on load.

Sharing the rule files does not make two engines agree. The same pattern is executed by two
regex implementations and the fields are post-processed by two standard libraries:

- `\d`, `\w`, `\s` and `\b` are Unicode-aware in Python 3 and ASCII-only in `java.util.regex`
  unless a flag is set. U+202F before AM/PM has already cost this project a bug.
- `(?i)` case folding differs outside ASCII.
- Dates: Python `strptime("%b")` and Java `DateTimeFormatter("MMM")` disagree about case, about
  locale, and about "Sept". The predecessor found the four-letter month by counting.
- Amounts: Python `Decimal` and Kotlin `BigDecimal` agree only if the cleaning step is identical.

Two engines mean every one of those is a place a rule can pass in the lab and fail on the phone,
silently.

## Decision

**The Kotlin engine in `core` is the only engine. The laboratory calls it.**

1. `core` is pure Kotlin/JVM. A small `cli` Gradle module wraps it as a runnable jar:
   `earshot-cli check <rulesDir>`, `earshot-cli parse <rulesDir>` (JSON Lines in, JSON Lines
   out), `earshot-cli selftest`.
2. The Python laboratory shells out to that jar for parsing. Its own `parsing.py` is retired
   once the conformance gate below is passed, and kept until then as the reference.
3. **Conformance gate, run once, outside this repo:** the full real corpus is parsed by both
   engines and the outputs are diffed field by field. Zero unexplained differences. Every
   explained difference is a decision recorded in the spec (for example, which engine was right
   about a Unicode space). The corpus never enters this repository; the diff is run from the
   Wallet Sync working tree against a jar built here.
4. **The regex dialect is pinned** and `check` enforces it: Java named groups; no lookbehind; no
   possessive quantifiers; no backreferences to named groups; no `\Z`, `\A`, `\G`; no inline
   flags other than a leading `(?i)`. Character classes are ASCII by definition. A pattern that
   needs a non-ASCII space says so explicitly, and the engine **normalises input before
   matching** (NFKC, then every Unicode space separator to U+0020), so rule authors never have
   to think about U+202F or U+00A0 again.
5. Dates are parsed by the engine's own small parser over a pinned token set, in `Locale.ROOT`,
   case-insensitively, with an explicit month table that includes `Sept`. No reliance on the
   JVM's locale data.
6. Committed test fixtures are **synthetic**: generated from the masked templates the lab
   already produces, with invented digits and names. Hard rule 9 applies to tests too.

## Consequences

Good: a rule that passes in the lab passes on the phone, because it is the same bytecode. The
lab keeps what Python is good at (corpus analysis, statements, benchmarks).

Costly: the lab needs a JVM and pays process start-up per batch. Batches are thousands of
lines, so this is seconds.

Costly: the dialect is narrower than either engine. That is the point; a pattern outside it is
rejected at `check`, not discovered at 2 a.m. on a wrong record.

Accepted: until the gate passes there are two engines. The gate is therefore the first
acceptance milestone of the engine work, not a later nicety.
