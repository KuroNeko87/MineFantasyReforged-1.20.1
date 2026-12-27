# Test matrix

Rule: a check is **passed** only with a recorded execution (date, environment, evidence). Offline checks (compile
pre-check, Python data checks) are logged as such and never stand in for a Gradle build or a game run. Earlier manual
dev-client runs (2026-12-02, `integration/17_TESTING_RESULTS.md`) are history, **not** release verification
(D-R1-12).

Benchmarks: Pyrotech (technical: GameTests, lifecycle fixtures, preflight, inventories) and Athenaeum (release:
one verification script, release artifacts, clean-install checks, checksums). "Adapted" means the reference check
exists in a MineFantasy-specific form; "n/a" carries a reason.

## Checks

Status: ✅ passed (latest run in the log) · ⏳ planned (milestone) · ❌ failed · n/a.

### Offline (every delivery)
| ID | Check | Reference | Status |
|---|---|---|---|
| S-compile | `javac --release 17` of `src/main` (later `src/gametest`) against the cached Forge 47.3.0 / JEI jars | Pyrotech `check.sh` | ✅ |
| S-assets | `tools/check_assets.py`: every model, texture, blockstate, lang, research icon and advancement reference resolves | Pyrotech preflight (part) | ✅ |
| S-integration | `tools/audit_integration.py`: compat isolation, optional dependencies, no bundled mods, coverage of weapon/armour data, conditioned compat recipes | Athenaeum V13 (source level) | ✅ |
| S-privacy | public-tree audit: personal names, e-mail addresses, user paths, credentials, session links, AI-tool references other than the README line, local-only files | maintainer's `audit-public.ps1` | ✅ |
| S-preflight | `tools/preflight.py`: registry names vs lang, loot tables, tags, recipe schemas per serializer, research keys, vanilla ids | Pyrotech `preflight.py` | ⏳ R2 |
| S-inventory | machine-readable 1.12.2 inventories (registry, config, recipes, packets, events) and the parity overlay | Pyrotech/Athenaeum `audit/*.csv` | ⏳ R2/R3 |
| S-boundary | bytecode check: other mods' classes only in `compat.<mod>`; no client classes reachable from common code | Athenaeum V13, `IntegrationBoundaryHarness` | ⏳ R2 |

### Build and release (device, verification script)
| ID | Check | Reference | Status |
|---|---|---|---|
| V0-jdk | the script's JDK is a JDK 17; no `org.gradle.java.home` in committed files | Athenaeum V0-jdk | ✅ (R1 script); repeated in R4 |
| V1 | `gradlew clean build` from a **clean checkout** (fresh clone outside the working folder) | Athenaeum V1 | ✅ |
| R-jar | `verifyReleaseJar`: no dev or test classes, expanded `mods.toml`, LICENSE and NOTICE in `META-INF`, SRG names, no embedded third-party jars | Athenaeum/Pyrotech `verifyReleaseJar` | ⏳ R2 |
| R-release | `releaseArtifacts`: jar, sources jar, SHA256SUMS and SHA512SUMS; reproducible archives (built twice, byte-identical) | Athenaeum R-release | ⏳ R2 (task), R7 (run) |
| F-version | final jar differs from the last candidate only in version strings | Athenaeum F-version/F-diff | ⏳ R9 |
| F-publish | published jar downloaded again; checksum equals the validated artifact | D-R1-15 | ⏳ R9 |

### Runtime (device, verification script, R4 unless noted)
| ID | Check | Reference | Status |
|---|---|---|---|
| V2 | GameTests (`src/gametest`, never in the jar) | Pyrotech 279 GameTests | ⏳ R4 |
| V3 | dedicated server starts and stops cleanly with MineFantasy alone (world creation, structures, save) | Athenaeum V3 | ⏳ R4 |
| V4 | client starts to the title screen and into a world, no errors in the log | Athenaeum V4 | ⏳ R4 |
| V5 | each optional mod alone and all together, server and client (JEI, Farmer's Delight, LSO, Better Combat + libraries; Epic Fight installed: no crash) | Athenaeum CS-optional | ⏳ R4 |
| V10 | scripted client against a dedicated server (join, sync of player data, research and stamina, disconnect/reconnect) | Athenaeum V10 | ⏳ R4 (evaluate scope) |
| V11 | screenshots of every MineFantasy screen and the JEI categories | Athenaeum V11, Pyrotech J-jei | ⏳ R4 |
| J-jei | JEI categories registered with expected recipe counts; locked-research display | Pyrotech J-jei | ⏳ R4 |
| CS-install | production jar on a clean server from the official Forge installer, and in a clean client instance | Athenaeum CS-install / production client check | ⏳ R7 |
| P-perf | tick-time baseline on a test world (optional, informational) | Athenaeum P-perf | ⏳ R4 (optional) |

### GameTests by MineFantasy system (R4)
| Area | Planned coverage |
|---|---|
| Modular equipment and dynamic materials | material NBT on tools, weapons and armour survives save/load and item copy; material registry contents; disabled materials |
| Research and skills | unlock, prerequisites, persistence over save/load, death (clone) and dimension change (MFR-024); skill XP gain |
| Blacksmithing, heating, hammering | forge heat steps, heat gain and decay of hot items, anvil craft from plan to result with material and quality, quench |
| Manual crafting | carpenter, tanner, kitchen bench, quern: tool, tier and research checks; wrong tool refused |
| Multiblocks and furnaces | big furnace and blast furnace formation and break; bloomery and crucible processing; alloys |
| Combat and damage classes | cutting, blunt and piercing mitigation by armour construction; stamina costs; parry |
| Equipment persistence and duplication regressions | hot item in the off hand (MFR-001), taking from piles (MFR-002), tanning rack (MFR-012), persistent component flag |
| Custom serializers | network round trip (`toNetwork` → `fromNetwork`) equals the JSON result for every recipe serializer |
| Data and config | data maps load (fuels, heatables, carbon, blast fuels, armour weights, random drops); config defaults; loot modifiers; worldgen features registered; advancements parse |

### Datapacks (mandatory, D-R1-13; R6)
For every recipe type — alloy, anvil, big furnace, blast furnace, bloomery, carpenter, kitchen bench, quern, roast,
salvage, special, syringe, tanner, timber, transformation — and the data maps, with an external datapack:

| ID | Check |
|---|---|
| D-new | a new recipe is usable |
| D-override | a recipe with the same id replaces the built-in one |
| D-remove | removal (empty/condition-false recipe at the same id) |
| D-foreign | ingredients from another mod and Forge tags |
| D-req | research, skill, tier and tool requirements are honoured |
| D-dynamic | dynamic equipment outputs keep their material |
| D-reload | `/reload` applies changes on a running server |
| D-jei | JEI shows the change after joining and after `/reload` |
| D-server | the same on a dedicated server with a separate client |
| D-example | the shipped example datapack, against the **production jar** |

### Claims (each documented claim backed by a check or labelled untested)
| ID | Claim | Status |
|---|---|---|
| C-integrations | README and `integration/` statements for JEI, Farmer's Delight, LSO, Better Combat | ⏳ V5, J-jei |
| C-ctm | connected framed glass with Athena or CTM (R1-01) | ⏳ R4 or labelled untested |
| C-scripting | KubeJS/CraftTweaker through recipe JSON (R1-01) | ⏳ R6 or labelled untested |
| C-ponder | Ponder not supported, nothing advertises it | ✅ (R1, source and docs) |

## Results log
| Date | Milestone | Environment | Check | Result | Evidence |
|---|---|---|---|---|---|
| 2026-12-02 | I1–I5 | maintainer's dev client | manual integration starts (history; see integration/17) | passed as recorded there | integration/17 |
| 2026-12-27 | R1 | offline workspace, OpenJDK `--release 17`, Forge 47.3.0 and JEI 15.20.0.130 jars from the maintainer's Gradle cache | S-compile (355 files), S-assets, S-integration | **pass** (`FINAL: OK`) | R1_AUDIT §3 |
| 2026-12-27 | R1 | maintainer's machine, Windows PowerShell, Temurin 17.0.21.1 | backup verified; S-privacy (4,975 files, private terms applied); V0-jdk; V1 clean-checkout `gradlew clean build` (1 m 29 s); jar inspection | **pass**; jar `minefantasyreforged-1.20.1-1.0.0-beta.1.jar` sha256 `8effa389bc17a2f036ea6318f2b43293c766bf2d3456f2e0de8d4ec0daf79acc` | local run report |
| 2026-12-27 | R1 | offline workspace, fresh clone from GitHub after the push | published repository: 1 commit, KuroNeko87 noreply author and committer, no tags; S-privacy 0 findings; S-compile pass | **pass** | R1_AUDIT §6 |
| 2026-12-27 | R1 | offline workspace, fresh clone after the repository was recreated | 2 commits (KuroNeko87 noreply), no tags, S-privacy 0 findings; fetching the old head `0500b96` refused ("not our ref") | **pass** | R1_AUDIT §6 |
