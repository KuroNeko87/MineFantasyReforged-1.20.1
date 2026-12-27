# R2 audit: static tooling and release engineering

Date: 2026-12-27. Status: **offline checks pass; device checkpoint pending** (`tools/verify/verify-mfr.ps1`).
No gameplay change.

## 1. Scope
R0 milestone R2: preflight, inventories, bytecode boundary check, release-jar check, release artifacts,
reproducible archives; plus the start of the single verification script (D-R2-05) and the Ponder decision (D-R2-01).

## 2. Added
| File / task | Purpose |
|---|---|
| `tools/preflight.py` | Static data and asset checks not covered by `check_assets.py`: recipe types, grid patterns and keys, tool/skill/dynamic names, research names (unknown names count as unlocked at run time, so a typo silently removes a requirement), tag references; lang format specifiers, Java translation keys, advancement texts, death messages, entity names, subtitles; sound files and registrations; worldgen chain; global loot modifiers; Ponder schematics (active once `compat/ponder` exists). |
| `tools/audit_classes.py` + `tools/client_refs_allowlist.txt` | Bytecode boundary check: B1 other mods' classes only in their `compat/<mod>/`; B2 client classes in common code only in `@OnlyIn(CLIENT)` members or reviewed allowlist entries; B3 stale allowlist entries. Parses the class files (constant pool, members, bytecode), so lambdas and descriptors count. |
| `tools/inventory.py` | `audit/inventory/port.csv` (19 kinds, everything registered or shipped) and `audit/inventory/parity_registry.csv` (1.12.2 literal names through the rename table: 348 present, 8 renamed, 24 to review in R3). |
| `build.gradle` | reproducible archives; sources jar with LICENSE and NOTICE; `verifyReleaseJar` (in `build`); `licenseHeaderCheck` (in `check`); `releaseArtifacts` → `build/release` with SHA256SUMS and SHA512SUMS. |
| `tools/verify/verify-mfr.ps1` | the verification script: V0-jdk, offline checks, inventory drift, V1 clean build of the committed HEAD, R-release, R-repro (second clean build, identical sums), S-boundary on the built classes. |

## 3. Checks run (offline)
| Check | Result |
|---|---|
| S-compile (355 files, Forge 47.3.0 + JEI jars) | pass |
| S-assets, S-integration | pass |
| S-preflight: 1,180 recipes, 1,941 lang keys, 37 sound events, 15 serializers, 153 research entries | pass (0 errors after the false positives below were fixed in the tool) |
| S-preflight negative test: 5 faults injected into a copy (unkeyed pattern symbol, misspelt skill, misspelt research, `%d` in lang, missing sound file) | 5/5 reported |
| S-boundary: 504 classes; 7 common methods touch client classes | pass with 12 reviewed allowlist entries |
| S-boundary negative test: a common class using a JEI constant and `Screen.hasShiftDown()` | both reported (B1, B2) |
| S-license: 355/355 sources carry the attribution header | pass |

False positives met while building the preflight and fixed in the tool, not in the data: `"research": "tier"` (the
main metal's smelting research, `GridRecipe.TIER_RESEARCH`), the carpenter's `"dynamic": "timber"`, Minecraft's own
translation keys (`gui.*`, `attribute.*`, `block.minecraft.*`) and key prefixes completed at run time.

Allowlist review (B2): the 11 entries in `IClientItemExtensions` anonymous classes are created in
`Item#initializeClient`, which Forge calls only on the physical client; `MFRFoodItem#appendHoverText` calls
`Screen.hasShiftDown()`, resolved only when a tooltip is built. A dedicated-server start (V3, R4) confirms both.

## 4. Device checkpoint (pending)
`tools/verify/verify-mfr.ps1` after committing R2: runs the Gradle tasks for the first time (`verifyReleaseJar`,
`licenseHeaderCheck`, `releaseArtifacts`), the reproducibility comparison and the boundary check on the Gradle-built
classes. Risk noted: ForgeGradle's `reobfJar` rewrites the jar; if it does not keep the reproducible settings,
R-repro fails and the remedy goes into R2.

## 5. Ponder
Decision D-R2-01 (native optional integration, no bundling) recorded; milestone RP added before R7; Ponder added to
preflight (P), boundary check (B1: Ponder, Flywheel, Create packages), test matrix (PC-1…8) and release checklist.
Distribution check: no practical standalone Ponder for players (issue R2-01, `PONDER_FEASIBILITY.md` §6), reported
to the maintainer before RP.
