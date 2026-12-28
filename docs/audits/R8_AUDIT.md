# R8 audit: public repository and documentation

Status: closed 2026-12-28 (D-R8-06), under the scope freeze (D-R8-04).

## 1. Acceptance gap found (R8-01)
Before the final release, the R0 acceptance criteria (`R0_ASSESSMENT.md` §6) were checked against the test matrix.
Criteria 4 and 5 were not met: no run had started the release jar together with the supported optional mods, and
no check looked at what JEI shows. The checks for this (V5, J-jei) were planned for R4 and never built. The R7
checklist line that claimed every criterion was met is withdrawn. So far the optional mods had run only in the
development client, on the GameTest server and in the manual checks of 2026-12-02 (`integration/17`).

R8 adds both checks to the verification script (D-R8-01):
- **V5-farmersdelight, V5-lso, V5-bettercombat, V5-jei, V5-all.** Each is a dedicated server with the release jar,
  the harness mod and the production jars players install: Farmer's Delight 1.20.1-1.3.4, Legendary Survival
  Overhaul 1.20.1-2.4.7, Better Combat 1.9.0 with playerAnimator and Cloth Config, and JEI 15.20.0.130 (the `dev_*`
  versions of `gradle.properties`). They are fetched by `gradlew fetchOptionalMods` and never bundled. The servers
  run one at a time on port 25616. Each must start without loading errors, exceptions or error lines about
  MineFantasy, and must list exactly the expected optional mods. It must also pass the harness's integration checks
  (`HarnessCompat`), which run on every server, including A and B without optional mods:
  - Farmer's Delight: MineFantasy's four knives are in `forge:tools/knives` and `farmersdelight:tools/knives`, the
    latter merged with Farmer's Delight's own. They answer its knife actions exactly when it is active. The
    progression replacements stay out of the recipe list while that option is off.
  - Legendary Survival Overhaul: every MineFantasy file in LSO's five data folders (block and item temperature,
    consumables, thirst, damage sources) is in what LSO's own loaders kept. Their maps are read by reflection;
    nothing is compiled against LSO.
  - Better Combat: Better Combat returns attributes for every MineFantasy `weapon_attributes` file (41 weapons).
  - Without the mod, MineFantasy reports the integration inactive and its knives answer no knife actions.
- **J-jei**, in the scripted client's singleplayer world (development client with JEI). All 15 MineFantasy
  categories are registered. Each shows as many recipes as the client's recipe manager holds for its type (heating
  and forge fuels: the smithing data), and each has its stations, except tool-on-block transformations, which have
  none. With the default settings JEI hides nothing, so a recipe that JEI rejected shows up as a difference.

No mod code changed in R8, so these checks run on the final build, which F-version proves equal to rc.1 apart from
the version (D-R8-05).

## 2. Public repository files (D-R8-03)
- `CONTRIBUTING.md`: how to report a problem; building and testing (JDK 17 in `JAVA_HOME`, the Gradle tasks,
  GameTests, the Python data checks, release files); code rules (attribution header, compat isolation, datapack
  formats with their documentation and example, 1.12.2 parity unless `PORTING.md` documents a difference); licence
  of contributions (GPL-3.0-only).
- `SECURITY.md`: supported versions, private reporting through GitHub's vulnerability form, scope. **The maintainer
  turns on private vulnerability reporting** in the repository settings (Settings → Code security), so that the
  form exists.
- `.github/ISSUE_TEMPLATE/`: a bug report form (version, Forge, side, other mods, steps, logs), a "difference from
  1.12.2" form, and links for security reports and for the original 1.12.2 mod. Blank issues are off.
- `.github/pull_request_template.md`: checks to run, documentation to update, the licence of the contribution.
- README: installation from the Releases page with the checksum files, links to known limitations, issues,
  contributing and security.

## 3. Continuous integration (D-R8-02)
A GitHub Actions build was drafted and withdrawn under the scope freeze (D-R8-04): it is optional infrastructure and
deferred to 1.21.1. Releases come only from the maintainer's verification run (D-R1-15).

## 4. Documentation review
Every public document was read for statements that are no longer true:
- `integration/00`, `16`, `19`: Ponder was still described as "not supported yet". It is now described as built in,
  with the client switch `[compat] ponder`. The audit table records the approved exception to "no bundled jars"
  (D-R2-07).
- `integration/18` (known limitations): the Ponder line is removed. Untested claims are labelled: connected framed
  glass with Athena or CTM, KubeJS/CraftTweaker (the JSON is tested through datapacks), LSO values in play
  (loading is checked by V5). The note that 1.12.2 worlds cannot be converted is added.
- `PORTING.md`: the build section named a machine-specific JDK path (removed in R1, D-R1-09) and an internal
  delivery workflow. It now points to `CONTRIBUTING.md`, and explains that a "Not yet" in an early milestone is
  often done later in the log.
- `docs/TEST_MATRIX.md`: statuses brought up to date (V2, V3, V4, V10, the claims). The RP and R7 runs were added to
  the results log. V11 (screenshots) is not automated and is accepted as Low (R8-02). P-perf is optional and not
  planned for 1.0.0.
- `docs/ISSUE_REGISTER.md`: R1-01 and R1-06 point to where their parts were resolved; R8-01 and R8-02 added.

The CHANGELOG's 1.0.0-beta.1 section is history and stays as written (it still says that Ponder is not supported,
which was true then). The rc.1 section is current.

## 5. Public audit
The maintainer's public audit script is adapted to this repository as a local copy (not part of the repository). It
checks:
- the committed tree;
- every commit reachable from HEAD, the remote-tracking refs and the tags;
- every tag;
- that local-only files stay untracked.

The offline workspace runs the same tree rules before every delivery (0 findings for R8). The maintainer runs the
script once after the push, and it must report no findings.

## 6. Scope freeze and the consolidated run (D-R8-04, D-R8-05)
From 2026-12-28 the release scope is frozen: only confirmed release-blocking defects are fixed, and documented
non-critical limitations are accepted. The remaining verification is one run. The version is already
`1.20.1-1.0.0`, so the run builds the final release files. It runs the whole suite on them, with V5 and J-jei, and
compares the jar with the validated rc.1 jar (F-version):
```
powershell -ExecutionPolicy Bypass -File tools\verify\verify-mfr.ps1 -AcceptMinecraftEula -CandidateJar verification\20261228-121008\minefantasyreforged-1.20.1-1.0.0-rc.1.jar
```
Everything must pass. Then the public audit, and R9 waits only for the maintainer's authorization.

## 7. Results
- Run 20261228-130715 (commit c91741afdd, version 1.20.1-1.0.0, `-CandidateJar` rc.1): every check passed except V2.
  - F-version: 5140 entries; only the version differs from rc.1.
  - V5: all five servers passed. Farmer's Delight: knives in both tags with its own, knife actions on all 4 knives,
    no replacement recipes (progression off). LSO: blocks 12/12, items 73/73, consumables 2/2, thirst 5/5, damage
    sources 6/6. Better Combat: attributes for 41/41 weapons. Without each mod, its integration stays off.
  - J-jei: 15 categories, 998 recipes, each count equal to the loaded recipes.
  - V2: 1 of 84 GameTests failed (RC-02). Forge's file watcher reloaded the common config while
    `blastFurnaceOutputWithoutCrucible` had switched hardcore ingots off. Test defect; fixed in the GameTest sources.
- RC-02 check (commit 6140aa0, clean clone): GameTests 84 of 84, with the watch removed and no reload of the config.
  The release files rebuilt from that commit are byte-identical to run 20261228-130715's (`fc`: no differences).

The release files of run 20261228-130715 are the 1.20.1-1.0.0 files. SHA-256 of the jar: `aafbcc2cbb7dc118db4674481b4c22c1c458ebe451530a339d3014d3c0878a5c`.
