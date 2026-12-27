# R0: Release-readiness assessment (initial deliverable)

Date: 2026-12-27. Scope: Phase 0 and Phase 1 of the release brief (reference review, baseline, gap analysis, plan).
Nothing in the project was changed for this assessment. Pyrotech and Athenaeum were read only.

**Evidence levels used below:** *checked* = read in source, data or git history during this assessment;
*device* = run on the maintainer's machine (with the date); *claimed* = written in an earlier document but not
re-verified now. Nothing is marked passed that did not run.

## 1. MineFantasy baseline

| Item | Value | Evidence |
|---|---|---|
| Workspace | maintainer's development folder (moved since the port) | checked |
| Branch / commit | `main` at `0500b96` "Credit AI assistance", identical to `origin/main` | checked (`.git/logs/HEAD`, GitHub clone) |
| Working tree | the files compared (build.gradle, gradle.properties, README, .gitignore) match `origin/main`; full `git status` not available without a shell on the device | partial |
| Remote | `https://github.com/KuroNeko87/MineFantasyReforged-1.20.1` — **already public**, 18 commits, 4,967 tracked files, no tags, no releases | checked |
| Upstream | TeamMFR MineFantasyReforged 1.12.2, version 0.3.9, commit `5768781` (2025-11-02); not pinned inside the repository | checked |
| Minecraft / Forge | 1.20.1 / 47.3.0 (`forge_version_range=[47,)`), official mappings | checked |
| Toolchain | ForgeGradle `[6.0.24,6.2)`, Gradle 8.8 wrapper, JDK 17 via a hard-coded `org.gradle.java.home` pointing at a folder of the old workspace | checked |
| Optional deps | JEI 15.20.0.130 (compile-only API), Farmer's Delight 1.20.1-1.3.4, LSO 1.20.1-2.4.7, Better Combat 1.9.0 (+ Player Animator, Cloth Config) as dev runtime only | checked |
| Version | `1.0.0-beta.1`; the reference projects use `1.20.1-X.Y.Z` with `-rc.N` candidates | checked |
| Milestones | M1–M9c (port), I1–I8 (integrations; Epic Fight dropped, Ponder deferred), release details | claimed (PORTING.md) |
| Previous audits | POST_PORT_AUDIT.md (M8b snapshot, MFR-001…028; most fixed in M8c), integration/19_FINAL_INTEGRATION_AUDIT.md | checked |
| Automated tests | **none** (no `src/test`, no GameTests, no harnesses, no CI) | checked |
| Dedicated server | **never run** | checked (POST_PORT_AUDIT §11, integration/17) |
| Production jar | never tested outside the dev client | claimed by absence |
| Source TODOs | 0 TODO/FIXME markers in `src/main/java` | checked |

### Inventory (current port)
| Area | Count |
|---|---|
| Java files / lines / packages | 355 / 47,872 / 46 |
| Registered items / blocks (RegistryObject declarations) | 470 / 224 |
| Entities / block entity types / menus / sounds | 10 / 23 / 12 / 37 |
| Recipe registrations (types + serializers) | 28 (14 MineFantasy recipe types) |
| Recipes (JSON) | 1,154 |
| Config options (common + client, incl. `[compat]`) | ~136 |
| Network packets / capability sites | 8 / 15 files |
| Worldgen JSON (configured + placed features, biome modifiers) | 36 |
| Advancements | 28 |
| Textures / sounds | 1,334 PNG / 60 OGG |

A machine-readable 1.12.2 inventory (registry, config, recipe, packet, event handler) like Pyrotech's `audit/*.csv`
does not exist for MineFantasy; the comparison with 1.12.2 so far is the hand-written
`integration/02_MINEFANTASY_SYSTEM_INVENTORY.md` and PORTING.md.

## 2. Reference projects reviewed

| Project | State | Verification infrastructure found |
|---|---|---|
| Athenaeum | released 1.20.1-1.2.0 (2026-12-25) | `tools/verify/verify-a1.ps1` (one entry point, ~40 checks, logs and `summary.md` per run in `verification/<timestamp>`), `src/testmod` GameTests, `tools/harness` plain-Java checks, `tools/apicompat`, Gradle `verifyReleaseJar`, `verifyReleaseArtifacts`, `licenseHeaderCheck`, `apiDocCheck`, `apiCompatCheck`, `releaseArtifacts` (jar, sources, javadoc, POM, SHA256SUMS, SHA512SUMS), reproducible archives, RELEASING.md, RELEASE_CHECKLIST, PRODUCTION_CLIENT_CHECK, STORE_PAGE, release notes |
| Pyrotech | M3 closed, in development | `src/gametest` (279 GameTests), `src/lifecycle` CraftTweaker/KubeJS fixtures, automatic JEI client driver, `tools/harness`, `audit/tools/preflight.py` + offline `check.sh`, machine-readable 1.12 inventories (`audit/*.csv/json`), FEATURE_PARITY_MATRIX, DECISION_LOG, TEST_MATRIX, KNOWN_ISSUES, CONFIGURATION_MIGRATION, DATAPACK/CRAFTTWEAKER/KUBEJS references |
| Shared (outside the repos) | | `git-backups/audit-public.ps1` (read-only privacy and attribution audit of tree and history), `consolidate-history.ps1` (pre-publication history consolidation), `finalize-unpushed.ps1`, `Athenaeum/tools/git/commit-pending.ps1` (commit from `.commitmsg`) |
| GitHub Actions | **neither reference project has a workflow**; there is nothing to adapt, a workflow would be new |

## 3. Verification comparison matrix

Status column = MineFantasy today. "Adapt" = reuse the reference tool with MineFantasy specifics.

| Reference check | Purpose | Applies to MFR | MFR equivalent today | Required work | Status |
|---|---|---|---|---|---|
| V0-jdk | every game JVM runs the pinned JDK 17 | yes | none; hard-coded `java.home` to a moved path | drop the line, pin via `JAVA_HOME`/toolchain like RELEASING §1 | missing |
| V1 build + `verifyReleaseJar` | jar contains only shipped content, no optional-mod classes loaded, licence files, SRG names | yes | `gradlew build` (device, many times); jar packs LICENSE/NOTICE | add a `verifyReleaseJar` task | partial |
| `verifyReleaseArtifacts` / `releaseArtifacts` | sources jar, checksums, POM | yes (POM optional) | none | add release bundle + SHA256SUMS/SHA512SUMS | missing |
| `licenseHeaderCheck` | modification notice on every distributed source file (Apache in refs; GPL-3.0 §5a here) | yes | headers written by convention, unchecked | add a GPL-notice check | missing |
| `apiDocCheck` / `apiCompatCheck` | stable library API | no (MFR is not a library; datapack formats are covered elsewhere) | — | — | n/a |
| V1X | no test or example classes in the distributables | yes, once GameTests exist | — | add with the GameTest source set | missing |
| R-release | two clean builds byte-identical | yes | archives not configured for reproducibility | `preserveFileTimestamps=false`, `reproducibleFileOrder=true`, compare step | missing |
| V2 / V6 GameTests | behaviour in a real server world | yes | none | new `src/gametest` source set (never in the jar) | missing |
| V2R / V6R restart persistence | state survives a server restart | yes (anvil, forge heat, crucibles, research, skills) | none | GameTest pair across restart | missing |
| V3 / V7 dedicated server reaches Done | server-side class loading, no client classes | yes | **never run** | verify step | missing |
| V3A / V7A server with every optional mod | integration loading on a server | yes | never run | verify step | missing |
| V4 / V8 client to title | client starts with the mod | yes | dev client used daily | scripted verify step | partial (manual) |
| V10 scripted client vs server | client-observable interactions and sync | yes (anvil/carpenter work, heat display, research sync, stamina HUD) | none | adapt the scripted-client pattern | missing |
| V11 rendering screenshots | renderers do not error; images for review | yes (research book, anvil, racks, piles; two book rendering bugs were found by hand in M9b) | none | screenshot step | missing |
| V12 GameStages | adapter check | no (MFR has no GameStages support) | — | — | n/a |
| V13 integration boundaries (bytecode) | optional-mod types only in their packages | yes | source-level only (`tools/audit_integration.py` checks 1–2) | bytecode check on the built classes | partial |
| V14 consumer independence | library independence | no | — | — | n/a |
| L-* recipe lifecycle | datapack/script add, override, remove, reload round trip, JEI visibility | yes (datapack support is a release requirement) | none | lifecycle GameTests + example datapack; CT/KubeJS optional | missing |
| M-tool module switch | content survives a feature switch off/on | yes, as config switches (`weakVanillaItems`, `removeCraft*`, `[compat]`, stone age, hardcore) | none | on/off/on server runs on one world | missing |
| W-worldgen | bounded chunk scan, dimensions, on/off | yes (ores, trees, structures) | none (structures seen in game once) | worldgen scan step | missing |
| J-jei client check | JEI shows the expected recipes | yes (15 categories) | manual looks only | adapt the JEI driver, or a scripted JEI dump | missing |
| J-textures pinned hashes | assets identical to the upstream archive | yes (textures and sounds are upstream) | 1,334 PNGs checked now: no C2PA chunk (KI-16 did not hit MFR) | pin upstream hashes | partial |
| P-perf | TPS and traffic with many block entities | optional (forges, crucibles, piles tick) | none | light baseline | missing |
| C-* claim protection | claim mods respected | no (Athenaeum feature) | — | — | n/a |
| RC-* / CS-install / CS-mods | release candidate on a clean server from the official installer | yes | none | verify step | missing |
| F-version / F-diff | final differs from validated candidate only by version | yes | none | verify step | missing |
| preflight.py / check.sh | data and asset references, vanilla ids, registration names, compile offline | yes | `tools/check_assets.py` (references, research icons, advancements) and `tools/audit_integration.py` (9 checks); **no offline compile against the Minecraft classpath** | full compile pre-check needs the Forge/Minecraft jars from the device's Gradle cache | partial |
| `tools/harness` | deterministic formula checks without a game | yes (heat, cooling, material stats, stamina, armour weight) | none | small harness set | missing |
| `audit/*` 1.12 inventories | machine-readable parity baseline | yes | hand-written inventory | adapt `inv_registry/inv_config/inv_recipes` to MFR 1.12.2 | missing |
| `reference/` pinned upstream | reproducible behavioural reference | yes | upstream checkout only in the offline workspace | add pinned zip + commit id | missing |
| audit-public.ps1 | privacy and attribution of tree and history | yes | none; **fails today** (§4) | adapt for MFR | missing |
| consolidate-history / finalize-unpushed | clean public history | depends on decision D-2 | — | — | decision |
| commit-pending.ps1 + `.commitmsg` | consistent commits and identity | yes | manual `git commit` with the global identity | adopt | missing |
| RELEASING / RELEASE_CHECKLIST / PRODUCTION_CLIENT_CHECK / STORE_PAGE / release notes | release procedure | yes | CHANGELOG, NOTICE, README only | write | missing |
| PROJECT_STATUS / DECISION_LOG / TEST_MATRIX / KNOWN_ISSUES / ISSUE_REGISTER | recoverable project state | yes | PORTING.md (status + decisions), integration/17 and 18 | split into the standard files | partial |
| FEATURE_PARITY_MATRIX / CONFIGURATION_MIGRATION | parity with evidence per subsystem and per config key | yes | PORTING.md text; M9c config audit (all ~300 1.12.2 keys checked, unlisted per key) | per-subsystem and per-key tables | partial |
| DATAPACK / CRAFTTWEAKER / KUBEJS references | recipe schemas for modpack authors | yes | integration/16 (short) | full schema reference + example datapack | missing |
| GitHub Actions | CI | optional | none (none in the references either) | design new, manual release | missing |

## 4. Findings already visible (before the full audit)

| ID | Severity | Finding | Evidence |
|---|---|---|---|
| R0-01 | **High** (privacy) | The public repository's history carries the maintainer's personal name as author on all 18 commits and a personal e-mail address on 17; only the commit made in the GitHub web editor uses the noreply address. This contradicts the public-identity rule used for Athenaeum and Pyrotech. Fixing it needs a history rewrite or consolidation and a force push (decision D-2). | `git log` of the public repository |
| R0-02 | High (build) | `gradle.properties` hard-codes a JDK path in the old workspace; after the workspace moved the build fails unless that folder still exists. Also a machine-specific path in a public file (POST_PORT_AUDIT MFR-027, still open). | gradle.properties line 32 |
| R0-03 | Medium | No automated test of any kind; no dedicated server run; no production-jar run. Every "verified" item so far is manual play in the dev client. | §1 |
| R0-04 | Medium (privacy) | Machine-specific paths in four places of three published documents (INTEGRATION_ROADMAP, POST_PORT_AUDIT, integration/00). | privacy scan |
| R0-05 | Low | `tools/__pycache__/*.pyc` committed. | `git ls-files` |
| R0-06 | Low (consistency) | The AI-assistance acknowledgement differs from the reference projects' convention: it is worded differently and also appears in NOTICE.txt; the convention is one fixed line in the README only (decision D-3). | README:16, NOTICE.txt:19 |
| R0-07 | Low | Commits use the global git identity; no repository-local `KuroNeko87 <…@users.noreply.github.com>` identity. | `.git/config` has no `[user]` |
| R0-08 | Info | POST_PORT_AUDIT open items not fixed in M8c: MFR-024 (silent `PlayerData.get` fallback), MFR-025 (materials not synced to clients), MFR-026 (doc staleness), MFR-027 (= R0-02), MFR-028 (stale comment). | POST_PORT_AUDIT, PORTING M8c |
| R0-09 | Info | No local maintainer rules, `.git/info/exclude` entries or `.commitmsg` commit workflow yet; continuity relies on PORTING.md. | checked |
| R0-10 | Info | The brief lists Epic Fight and Ponder as required integrations; both were decided otherwise earlier (Epic Fight dropped 2026-12-02, Ponder deferred until Create is in the pack). Decision D-1. | integration/06, 08 |

## 5. Proposed milestones (R-series)

| Milestone | Content | Device runs | Gate |
|---|---|---|---|
| **R1 Baseline and hygiene** | local rules file (excluded from git), PROJECT_STATUS, DECISION_LOG, ISSUE_REGISTER, TEST_MATRIX, RELEASE_CHECKLIST; drop the hard-coded JDK; repository-local identity; remove `.pyc`; pin the upstream reference (zip + commit id); git checkpoint | 1 (build only) | build passes on the moved workspace |
| **R2 Static audit tooling** | offline compile pre-check against the device's cached jars; `preflight.py` adapted (references, vanilla ids, registration names, lang, loot, tags, recipe schemas, research keys); machine-readable 1.12.2 inventories (registry, config, recipe, packet, events); bytecode integration-boundary check; `verifyReleaseJar`; GPL notice check; reproducible archive settings | 0 (folded into R4) | `FINAL: OK` offline |
| **R3 Parity and code audit** | subsystem-by-subsystem parity matrix against 1.12.2 at implementation level (formulas, probabilities, conversions, progression gates); technical audit (persistence, duplication, sync, threading, capabilities, performance); datapack/recipe architecture audit; integration audit; all findings in ISSUE_REGISTER with severity and confidence | 0 | **findings and remediation roadmap presented for approval** |
| **R4 Automated tests** | `src/gametest` (never in the jar): crafting gates (research, tier, heat), anvil/carpenter work, heating/quenching, crucible/alloy, bloomery/blast furnace multiblocks, repair kits, armour/damage types, stamina, persistence across restart, config on/off/on, datapack add/override/remove/reload; `tools/verify/verify-mfr.ps1` adapted from verify-a1.ps1 (build, gametest, restart, server standalone, server all-optional, client, integration environments, worldgen, lifecycle); harnesses for formulas | 1–2 | all automated checks pass |
| **R5 Remediation** | approved fixes in controlled steps, each with tests, docs, audit report, checkpoint | 1 per step group | per step |
| **R6 Datapack and docs** | example datapack (one verified recipe per type), recipe schema reference, configuration guide, modpack guide, compatibility matrix, known issues | folded | example pack passes its GameTests |
| **R7 Release candidate** | `1.20.1-1.0.0-rc.1`: release bundle, two clean builds compared, clean production server from the official installer (standalone and each environment), production client checklist (one manual session), artifact inspection | 1 full + 1 manual | candidate validated |
| **R8 Public repository** | adapted `audit-public.ps1` for MFR; history decision applied; README/CONTRIBUTING/SECURITY/issue templates; optional CI (build + static checks, manual release only); audit repeated until clean | 1 | audit clean |
| **R9 Final and publication** | final build differing only by version; release report (§6); tag and GitHub release by the maintainer after approval; post-publication checksum comparison | 1 | maintainer approval |

### Test environments (Phase 8)
Applicable now: standalone · JEI · Farmer's Delight · LSO · Better Combat · all non-combat · all including Better
Combat · scripting (CraftTweaker/KubeJS, if supported) · a representative pack (Hearth & Kingdom, if available).
Epic Fight and standalone Ponder environments depend on D-1.

## 6. Proposed release acceptance criteria
1. Build from a clean checkout with the documented procedure; no machine-specific settings committed.
2. Every static check passes (preflight, integration boundaries, release jar contents, licence notices).
3. Every GameTest passes, including restart persistence; nothing marked passed without a run.
4. Dedicated server starts to Done standalone and with every supported optional mod, from the production jar on a
   clean Forge 1.20.1-47.3.0 server; client starts to the title screen with the production jar.
5. Each supported integration environment loads without errors from the mod and passes its checks; removing any optional
   mod changes nothing in standalone play.
6. The example datapack adds, overrides and removes recipes of every supported type and survives `/reload`.
7. No open Critical or High issue; Medium issues fixed or explicitly accepted by the maintainer.
8. Two clean builds are byte-identical (or every difference is classified); SHA-256 and SHA-512 recorded.
9. Public repository audit clean (tree and every published commit); licence, NOTICE and upstream attribution present;
   no implied endorsement by TeamMFR.
10. One production-client gameplay session (manual checklist) passed, or explicitly waived by the maintainer.
11. Release published only from the validated artifacts; post-publication checksums match.
Stable release only if 1–11 hold and no critical functionality remains unverified; otherwise prerelease.

## 7. Estimated scope
Largest parts: R2–R4 (infrastructure that does not exist yet) and R3 (parity across ~20 subsystems and 1,154 recipes).
Rough size: 10–15 working sessions in the offline workspace, 5–7 checkpoint runs of the verification script on the
device (each 20–60 minutes, mostly unattended), and 1–2 short manual gameplay sessions. R5 depends on what R3 finds.

## 8. Decisions needed
- **D-1 Epic Fight and Ponder.** Keep the earlier decisions (Epic Fight unsupported, Ponder deferred) and document them
  as limitations, or reopen either. Recommendation: keep both; re-check whether a standalone Ponder build exists for
  1.20.1 before closing the question.
- **D-2 Public history (R0-01).** (a) rewrite every commit to the KuroNeko87 noreply identity and force-push,
  (b) consolidate the history into one initial public commit like Athenaeum (private history kept as a git bundle), or
  (c) leave it. Recommendation: (b) or (a), before any release; also enable GitHub's "Block command line pushes that
  expose my email". A rewrite cannot remove copies already fetched by others.
- **D-3 AI acknowledgement.** Align with the reference projects (one README line in the standard wording, nothing in
  NOTICE)? Recommendation: yes.
- **D-4 Versioning.** Move from `1.0.0-beta.1` to `1.20.1-1.0.0-rc.1` → `1.20.1-1.0.0` (tag `v1.20.1-1.0.0`)?
  Recommendation: yes.
- **D-5 Commit workflow.** Adopt `.commitmsg` + `Athenaeum\tools\git\commit-pending.ps1` and the repository-local
  identity for MineFantasy? Recommendation: yes.
- **D-6 Internal documents.** Keep PORTING.md and integration/ public; move POST_PORT_AUDIT.md and
  INTEGRATION_ROADMAP.md under `docs/` with machine paths removed? Recommendation: yes.
- **D-7 Offline compile pre-check.** Allow read access to the Forge/Minecraft jars in the device's Gradle cache (as for
  Pyrotech) so the offline workspace can compile the whole mod before each delivery? Recommendation: yes.
