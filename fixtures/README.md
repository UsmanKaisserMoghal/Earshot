# fixtures/

Test corpora for the engine and the pipeline. **Synthetic only.**

- Every sender, merchant, name, account tail, card tail and amount here is invented for this
  repository. Digit runs of four or more must be invented too (WP-E3 acceptance).
- Nothing real is ever committed: not a statement, an export, an account map, a message corpus or a
  token. Git history is forever (CLAUDE.md, Licence), and deleting a file later does not remove it.
- A fixture states the failure it prevents (CLAUDE.md, Testing), for example a decline that carries
  an amount, or a narrow no-break space before AM/PM.
- Real corpora stay in the Wallet Sync lab, outside this repo. The conformance diff (WP-E5) runs
  there, not here.

Empty until WP-E3.
