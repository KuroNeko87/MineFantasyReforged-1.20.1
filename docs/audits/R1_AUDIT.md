# R1 audit: baseline and hygiene

Date: 2026-12-27. Status: **complete.** No gameplay change.

## 1. Scope
The R1 items of `R0_ASSESSMENT.md` §5 and the decisions D-R1-01…17: project records, JDK fix, document cleanup,
commit workflow, upstream pin, Ponder study, revalidation of the open post-port findings, and the local preparation
of the consolidated public history.

## 2. Changes
| Area | Change |
|---|---|
| Build | `org.gradle.java.home` removed; toolchain pinned to `JAVA_HOME` (auto-detect and auto-download off). createmod maven removed (it served only Ponder). |
| Ponder | client `[compat] ponder` switch, `Compat.Mod.PONDER` and the optional `mods.toml` entry removed (nothing used them); docs say "not supported"; study in `PONDER_FEASIBILITY.md`. |
| Repository | `tools/__pycache__` removed and ignored; `.commitmsg`, `/verification/`, installer logs and JVM crash files ignored. |
| Commit workflow | `tools/git/commit-pending.ps1` (repository-local identity required, trailers refused, local-only files refused) and `tools/git/set-identity.ps1` (repository config only). |
| Documents | `POST_PORT_AUDIT.md` → `docs/audits/`, `INTEGRATION_ROADMAP.md` → `docs/` (references updated in code comments, `mods.toml`, `build.gradle` and docs); machine paths removed; stale "needs a build" statuses corrected in `PORTING.md` and `integration/03–05, 07`; a non-existent `epicFight` switch removed from the integration overview; Ponder statements corrected in `integration/00, 01, 08, 15, 16, 18, 19`. |
| README / NOTICE | README: installation, integration support table (Epic Fight and Ponder listed as not supported), building with `JAVA_HOME`, the acknowledgement line in the standard wording. NOTICE: upstream commit and "Modified by KuroNeko87, 2026"; acknowledgement removed. |
| Records | new `docs/PROJECT_STATUS.md`, `DECISION_LOG.md`, `ISSUE_REGISTER.md`, `TEST_MATRIX.md`, `release/RELEASE_CHECKLIST.md`; `R0_ASSESSMENT.md` published without machine paths. |

## 3. Checks run (offline)
| Check | Result |
|---|---|
| S-compile: `javac --release 17` of all 355 main sources against Forge 47.3.0 (official mappings) and JEI 15.20.0.130 | pass |
| S-assets: `tools/check_assets.py` | pass: all references resolve |
| S-integration: `tools/audit_integration.py` (9 checks) | pass |
| Public-tree scan with the audit's patterns (without the maintainer's private-term list, which only the device run applies) | 0 findings |
| Upstream licence: LICENSE byte-identical to upstream; 355/355 sources carry the attribution header; upstream sources carry no individual copyright notices | consistent (D-R1-11) |

None of these replaces the device build; V1 (clean-checkout build) runs in the preparation script below.

## 4. Revalidated post-port findings
MFR-024 open (defensive, R3) · MFR-025 open (limitation or login sync, decided in R3) · MFR-026 fixed · MFR-027 fixed ·
MFR-028 comment fixed, tests in R4. Details: `../ISSUE_REGISTER.md`.

## 5. History preparation (local, nothing pushed)
A local-only script performs, in this order: preconditions (branch `main` = `origin/main` = GitHub `main` =
`0500b96`), a **complete private backup before anything changes** (git bundle of every ref, verified and mirror-cloned
back with every ref and commit compared; a zip of the whole `.git` folder; a record of the public HEAD, all refs and
both SHA-256 sums, outside the repository), the repository-local identity, the local exclusions, removal of the files
moved in R1, the privacy audit of the proposed public tree (private terms, e-mail addresses, user and machine paths,
credentials, session links, AI-tool references except the README line, local-only files, large files), one
parentless commit on the new local branch `public-main` (main untouched, D-R1-17), the audit of that commit (identity,
message, tags) and a clean-checkout `gradlew clean build` with JDK 17 and a jar inspection.

The force push happens only after the maintainer has reviewed the audit (`release/RELEASE_CHECKLIST.md`).

## 6. Checkpoint results (2026-12-27)
- Preparation script, full run on the maintainer's machine: every step passed. Backup verified (bundle mirror-cloned
  back with all 3 refs and 18 commits; `.git` zip 5,333 files). Privacy audit of 4,975 files with the private-term list:
  0 findings. `public-main` = `9134903` (one parentless commit, KuroNeko87 noreply). Clean-checkout build with
  Temurin 17.0.21.1: pass; jar SHA-256 `8effa389bc17a2f036ea6318f2b43293c766bf2d3456f2e0de8d4ec0daf79acc`.
- The maintainer approved and pushed (`--force-with-lease` against `0500b96`). A fresh clone from GitHub has exactly
  that commit, no tags, 0 audit findings, and compiles.

- GitHub still served the old commits by hash after the push. The repository had no forks, stars, issues or releases,
  so the maintainer deleted and recreated it and pushed the consolidated history again: a fresh clone has only
  `9134903` and `afaccba` (both KuroNeko87 noreply, 0 audit findings), and fetching the old head `0500b96` is refused
  (R1-08 fixed).

## 7. Open after R1
Ponder architecture decision (D-R1-08). Next milestone: R2 static tooling.
