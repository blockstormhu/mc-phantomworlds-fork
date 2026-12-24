# AGENTS.md

BlockStorm's public fork of the PhantomWorlds world manager.

- **Upstream:** [TheNewEconomy/PhantomWorlds](https://github.com/TheNewEconomy/PhantomWorlds).
- **Default branch:** `master`.
- **Build:** `mvn -B -ntp verify` (CI uses JDK 21, as in `.github/workflows/`).
- **Syncing from upstream:** a sync must keep this fork's `README.md` and this file; upstream's `README.md` must not
  replace ours.
- **README:** `README.md` is always kept up to date: a change that affects what it says (features, platforms,
  requirements, status, links) updates it in the same commit. It stays short and in the shared BlockStorm design.
  Tutorials, setup guides and references go to the GitHub wiki, not into the README.
- **License:** AGPL-3.0-or-later. Keep `changelog.md` and the change dates in the README up to date.
