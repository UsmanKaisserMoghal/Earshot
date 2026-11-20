# rules/

Rule packs: one JSON file per institution, plus `_bank-codes.json`. Format in
[`docs/10-spec.md`](../docs/10-spec.md) section 4.1.

- **Rules are data** (hard rule 4). A new bank is a new JSON file here, never a code change or a
  release.
- Packaged into the app as `assets/rules/*.json` by `PackageRulesTask` (`buildSrc`). Only `*.json`
  at this level is copied, so this README and any notes never ship.
- Read by `earshot-cli check|parse|coverage <rulesDir>` (spec section 4.7), which is the same
  engine the phone runs (ADR 0008).
- Empty until WP-E3 copies the five packs in with their comments rewritten. **No real account
  tail, name or amount belongs in a rule pack, a comment, or an example.**
