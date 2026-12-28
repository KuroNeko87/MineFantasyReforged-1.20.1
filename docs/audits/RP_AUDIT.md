# RP audit: Ponder, bundled through Jar-in-Jar

Date: 2026-12-27. Status: **RP.1 complete** (§4), **RP.2 and RP.3 written** (§6, §7), **RP.4 automated checks passed** (run 20261228-010800, §9); **visual review all OK** (`RP_VISUAL_REVIEW.md`). **RP closed** (D-RP-03). Architecture and requirements: D-R2-07, D-R2-09,
`PONDER_FEASIBILITY.md` §5 and §7; open finding R2-04 (coexistence ranges).

## 1. RP.1 step 1: libraries
The current builds are not reachable from the offline workspace, so a development-only Gradle task,
`fetchPonderLibs`, downloads them on the maintainer's machine into `build/ponder-libs` (git-ignored, never released):
Ponder-Forge-1.20.1 and flywheel-forge(-api)-1.20.1 (latest 1.0.x from maven.createmod.net), Create 6.0.8 and
Mekanism: Ponders 1.0.4 (Modrinth maven) for their embedded metadata. Overgeared: Ponder is published on CurseForge
only; its ranges are read only if a copy is supplied.

From these jars: the runtime dependency set (their `mods.toml`, nested jars), the jar-in-jar ranges of the embedding
mods (R2-04), the licence files, and the API used by the scenes. Results follow below.

### Results so far
Sources: the maintainer's copy of Overgeared: Ponder 1.0.0 (its nested Ponder and Flywheel jars), the published
`maven-metadata.xml` of both libraries on maven.createmod.net, and the public build scripts and source of Ponder,
Create (`mc1.20.1/dev`) and Mekanism: Ponders (`1.20.1`).

| Library | Builds on the maven (1.20.1) | `mods.toml` of the library | Licence |
|---|---|---|---|
| Ponder-Forge-1.20.1 | latest 1.0.92 (versions 0.6.1 … 1.0.92) | `ponder`; forge `[47,)`, minecraft `[1.20.1,1.21)`, flywheel `[1.0.0,2.0)` client-only; no `displayTest`, no network channel of its own; mixins `ponder.mixins.json`, `ponder-common.mixins.json` | MIT, "Copyright (c) 2022 The Create Team" (repository `LICENSE`; the jar carries none) |
| flywheel-forge-1.20.1 | latest release 1.0.6 (newest build 1.0.6-285) | `flywheel`; client-only dependencies, `displayTest = "IGNORE_ALL_VERSION"` | MIT, "Copyright (c) 2021-2024 Jozufozu" (`META-INF/LICENSE.md` in the jar) |

Ranges of the mods that embed them (R2-04):

| Mod | Ponder it bundles, range | Flywheel it bundles, range | Source |
|---|---|---|---|
| Overgeared: Ponder 1.0.0 | 1.0.92, `[1.0.92,)` | 1.0.6-beta-265, `[1.0,2.0)` | its jar's `META-INF/jarjar/metadata.json` (read) |
| Create 6.0.8 | 1.0.91, `[1.0.91,)` | 1.0.5, `[1.0,2.0)` | its jar's `metadata.json` (read, `fetchPonderLibs`); `mods.toml`: ponder `[0.8,)` both sides, flywheel `[1.0.0,2.0)` client, forge `[47.1.3,)` |
| Mekanism: Ponders 1.0.4 | 1.0.92, `[1.0.65,)` | 1.0.6-285, `[1.0.0,2.0)` | its jar's `metadata.json` (read, `fetchPonderLibs`) |

Every range intersects with MineFantasy's (§2), so Forge can always load one Ponder and one Flywheel that every mod
accepts. Which copy it picks is Forge's choice, not necessarily the newest. In the RP checkpoint run with Create 6.0.8 it
loaded MineFantasy's Ponder 1.0.92 but Create's Flywheel 1.0.5 (§9, RP-01). R2-04 is answered from the jars and verified
at run time (`P-coexist`).

## 2. Ranges and bundled versions (D-RP-01)
- **Bundled:** Ponder 1.0.92 and Flywheel 1.0.6 (the newest Ponder, the newest Flywheel release).
- **Ponder `[1.0.65,2.0)`.** The lower bound is where the API MineFantasy calls has been stable: in the Ponder source
  history, every interface and class the scenes use (`PonderPlugin`, `PonderSceneRegistrationHelper`,
  `MultiSceneBuilder`, `SceneBuilder`, `WorldInstructions`, `OverlayInstructions`, `TextElementBuilder`,
  `InputElementBuilder`, the `Vector`/`Selection`/`Position` utilities, `PonderIndex.addPlugin`, `PonderPalette`,
  `catnip.math.Pointing`) last changed incompatibly in January 2025 (the move to `catnip.math`). Create 6.0 used
  1.0.64 in May 2025, so 1.0.65 has this API. Later changes only added overloads (`text(String, Object...)`,
  June 2025), and calls compiled against 1.0.92 do not use them. The upper bound excludes the next major version.
  The build checks this rather than relying on the history: `checkPonderApiFloor` compiles `compat.ponder` against 1.0.65 as part of `check`.
- **Flywheel `[1.0.0,2.0)`**: what Ponder itself declares; MineFantasy never calls Flywheel.
- Pinned in `gradle.properties` (`ponder_version`, `flywheel_version`, the two ranges, `ponder_floor_version`).
  `mods.toml` takes the ranges from there, so the nested-jar metadata and `mods.toml` cannot disagree, and
  `verifyReleaseJar` compares them.

## 3. RP.1 infrastructure (implemented)
- **Build** (`build.gradle`): `jarJar.enable()`. Ponder is compile-only and, in the dev client, on the runtime
  classpath with Flywheel (`dev_ponder=false` turns that off). Two `jarJar` entries carry range and pin. With
  bundling, jarJar's output (reobfuscated by `reobfJarJar`) is the release jar and the plain jar becomes `-slim`, an
  intermediate that is never released. `-Pbundle_ponder=false` builds the plain jar without nested jars and with
  Ponder/Flywheel optional; `releaseArtifacts` refuses that build. The licence texts go into
  `META-INF/licenses/` (source: `licenses/`).
- **`verifyReleaseJar`** checks the following:
  - the nested jars are exactly Ponder and Flywheel at their pinned versions, and nothing else (no dev jars);
  - `metadata.json` has two entries, with group, artifact, version, range and path matching the pins, and not obfuscated;
  - each nested jar declares its expected mod id;
  - no Jar-in-Jar files and no third-party licences appear in an unbundled jar;
  - both licence files are present and `NOTICE.txt` names both libraries;
  - in `mods.toml`, ponder is mandatory on both sides and flywheel on the client, with the declared ranges (both optional when unbundled);
  - no class outside `minefantasy/mfr/` (no shading); the existing checks are unchanged.
- **`mods.toml`**: ponder (BOTH) and flywheel (CLIENT), `mandatory=${ponder_mandatory}`, ranges from
  `gradle.properties`.
- **Code** (`compat.ponder`, client only):
  - `MFRPonder.register()` adds the plugin from client setup when `Compat.Mod.PONDER` is active, meaning Ponder is installed and the client switch `[compat] ponder` (default on) is set.
  - `MFRPonderPlugin` and `MFRPonderScenes` (registrations, `SCENE_COUNT`).
  - `scenes/HeatingScenes.forgeHeating` is the pilot.
  - Nothing outside the package names a Ponder class: `audit_classes` B1 checks the bytecode and `audit_integration` checks the imports. Servers never load the package, since it is client code for `audit_classes`.
- **Schematics:** `tools/ponder_schematics.py` writes `assets/minefantasyreforged/ponder/<scene>.nbt` from block
  lists. Vanilla structure NBT, gzip with a fixed timestamp, so the output is reproducible. No in-game building.
- **Texts:** written once in the scene code. `tools/ponder_lang.py` reads them in Ponder's numbering
  (`<ns>.ponder.<scene>.header`, `.text_<n>` from 1, in program order) and `tools/convert_assets.py` writes them into
  `en_us.json`. Ponder reads texts only from the language files outside its editing mode, so a missing key would show raw.
- **Preflight check P** checks the following:
  - storyboard name equals scene id, and `SCENE_COUNT` matches;
  - the method exists;
  - the schematic exists, matches the generator byte for byte and is used;
  - schematic blocks exist, and each property is one the block class declares, with a valid value (IntegerProperty ranges, booleans);
  - texts are single literals without `%`, with no loop or condition in a storyboard;
  - every text is in `en_us.json` word for word, and no ponder key is stale.
- **Pilot scene `forge_heating`** (stone forge, all from `ForgeBlock`/`ForgeBlockEntity`): fuel by right-click (each
  fuel has its own duration and temperature); lighting with flint and steel or tinderbox (blockstate `lit`, heat 1);
  heat steps 2–3 following the temperature; bar or hunk put in by right-click, heating while lit and cooling when
  out; tongs on the top face take hot metal out; using a lit forge without Blacksmith Attire sets the player on fire.

## 4. First build on the maintainer's machine
- `fetchPonderLibs` succeeded (5 jars). `compileJava` failed: ForgeGradle found no remapped
  `Ponder-Forge-1.20.1:1.0.92_mapped_official_1.20.1`. The published POM is clean (one runtime dependency, Flywheel
  1.0.0-215). The build differed from the working pattern (Mekanism: Ponders) in two ways: two separate remapped
  declarations of Ponder 1.0.92 (compile and runtime), and a third remapped copy of the same module at 1.0.65 for the
  floor check. Change: one remapped Ponder dependency (`implementation`, or `compileOnly` with `dev_ponder=false`),
  non-transitive; the floor check compiles against the published 1.0.65 jar as is.

- Second build: compilation and `checkPonderApiFloor` (Ponder 1.0.65) passed. `verifyReleaseJar` rejected an extra
  nested jar, `flywheel-forge-1.20.1-1.0.0-215.jar`: the `jarJar` entries were transitive, so Ponder's POM dependency
  was nested as well. Both entries are now non-transitive.

- Third build (2026-12-28): `BUILD SUCCESSFUL`. `checkPonderApiFloor`: compat.ponder compiles against Ponder 1.0.65;
  `licenseHeaderCheck` OK; `verifyReleaseJar` OK (the release jar bundles Ponder 1.0.92 and Flywheel 1.0.6, with exactly
  those two entries in `metadata.json`, the licences, and the `mods.toml` dependencies). **RP.1 is complete.**

## 5. Next
- RP.2: the P1 scenes (`integration/15_PONDER_COVERAGE_MATRIX.md`).
- Runtime checks (the scene plays, the `-Pbundle_ponder=false` build, a server without client classes, coexistence
  PC-1…12) belong to the RP.4 checkpoint run, as planned.

## 6. RP.2: the P1 scenes
Nine new storyboards, ten with the pilot (`integration/15_PONDER_COVERAGE_MATRIX.md`): `forge_metal`, `bellows`
(HeatingScenes), `stone_age` (PrimitiveScenes), `research_bench` (ResearchScenes), `anvil`, `quenching`
(SmithingScenes), `bloomery`, `crucible`, `blast_furnace` (SmeltingScenes). There are 68 scene texts, none longer
than about 160 characters.

**What the scenes claim (PF-7).** Every statement was taken from the gameplay code, not from 1.12.2 memory:
- **Forges:** `ForgeBlock`/`ForgeBlockEntity`: fuel capacity 6000/12000; the advanced forge lights only by redstone and goes out when unpowered; bellows cap at 1.5x/2x the fuel temperature with 0.9 to neighbours.
- **Bellows:** `BellowsBlock`/`BellowsBlockEntity`: placed facing away from the player; pumped by click or by landing on them; work through one solid block.
- **Stone age:** `StoneAgeEvents` (1–3 sharp rocks; sticks 1 in 5, vines 1 in 3); `TinderboxItem` (dry rocks catch 1 in 10, flint and steel always); `FirepitBlock`/`FirepitBlockEntity` (sticks or timber).
- **Research:** `ResearchBenchBlock`/`ResearchBenchBlockEntity`: a click counts less while the arm is still swinging; +10 percent per bookshelf within 8 blocks; artefact counts, skills and parent research; the lesser talisman is used up and the greater kept; free space above. The copper ingot is in `artefacts/smelt_bronze`.
- **Anvil:** `AnvilBlock`/`AnvilBlockEntity`.
- **Quenching:** `TroughBlock`/`TroughBlockEntity`, `TongsItem`, `HotItem`, `Quenching`, the `hardcoreQuench` default (true). A trough with tongs costs 1 water unit and no durability; a source block costs 25 and is used up; a cauldron costs 10; bare hands cost 50 or more.
- **Bloomery:** `BloomeryBlock`/`BloomeryBlockEntity`: exact carbon; `canSeeSky`; 15 s per ore; a hammer chance of efficiency in 10; nothing solid above.
- **Crucible:** `CrucibleBlock`/`CrucibleBlockEntity`: forge temperature, lava 50, fire 10; the bronze ratio 2:1; the mould with `hardcoreIngots` (default true); fireclay walled in firebrick.
- **Blast furnace:** `BlastFurnaceBlock`/`BlastFurnaceBlockEntity`: the heater and chamber checks; `MAX_PROGRESS` 1200 ticks; fuels and carbon from the data maps; fire bursts into empty sides; smoke over the maximum may explode.

**Tooling added.**
- Schematic blocks can carry block entity data (the trough's water and wood).
- Preflight check P resolves blocks registered through helper methods and knows horizontal `facing`.
- A wrong property value is reported; tested with `facing=up` on the bellows.

## 7. RP.3: the P2 and P3 scenes
13 new storyboards, 23 in all:
- `big_furnace`, `chimneys` (FurnaceScenes)
- `carpenter`, `tanning`, `repair_kit`, `salvage`, `crossbow_bench`, `bomb_bench` (WorkshopScenes)
- `cooking`, `kitchen_bench`, `quern` (FoodScenes)
- `storage` (StorageScenes)
- `cogwork` (CogworkScenes)

There are 137 scene texts, none longer than 160 characters. Every area of the matrix now has its scene, or a written reason
(tools, modular equipment). The plan's estimate was 25 to 35 scenes. Where one scene explains several blocks of the same
kind, it covers them together: the stove and oven; the kitchen bench with the food blocks; racks, piles and boxes.

**Sources (PF-7).**
- **Big furnace:** `BigFurnaceBlockEntity` (`structureExists`, four slots, no food, bellows to 1.5x on the heater).
- **Chimneys:** `ChimneyBlock`/`ChimneyBlockEntity`/`ChimneyPipeBlock` and `Smoke`. Capacities are 5, 10 and 15. Extractor absorption reaches one block beside or above the source. Smoke clouds count as sickness. An overfull chimney may explode.
- **Carpenter:** `CarpenterBlock`/`CarpenterBlockEntity`.
- **Tanning:** `TanningRackBlockEntity`. Tool and tier per recipe. The shabby rack breaks in 1 of 10 finishes. The lever gives a 100 stroke once a second.
- **Repair kits:** `RepairKitBlock` and its registrations. Mending: 0.25 / 1 / 1. Success: 0.05 / 0.2 / 0.25. Enchanted items: ornate only, 0.5.
- **Salvage:** `SalvageBlock`.
- **Crossbow bench and bomb bench:** `CrossbowBenchBlockEntity`; `BombBenchBlockEntity` and `BombPressBlockEntity`.
- **Cooking:**
  - Stove and oven: `RoastBlockEntity`, with recipe temperature windows and the `overheat` and `stoveCooksBasics` defaults.
  - Firepit heat: 100 to 200 degrees (`FirepitBlockEntity`).
  - Kitchen bench: `KitchenBenchBlockEntity`.
  - Food blocks: `FoodBlock` and its knife transformations.
  - Quern: `QuernBlock`/`QuernBlockEntity`; every quern recipe takes a clay pot.
- **Storage:** `RackBlockEntity`, `ComponentPlacement` and `StorageBoxBlock.Type`.
- **Cogwork:**
  - Frame holder: `FrameBlock.isStation` (three frames) and the pulley.
  - Suit: `CogworkBlock.tryBuild`.
  - Riding and plating: `CogworkEntity.interact` (refined fuel, 16 bolts, the spanner removes plating).

One claim was dropped while writing: sticky bombs from a held slime ball. The check reads the main hand, which holds the
spanner when striking, so the scene could not show it truthfully.

**Tooling.**
- Schematic block entity data now supports nested compounds and byte values (the iron bar pile).
- Preflight check P resolves `blockOnly`, fully qualified classes, helper chains (`cake` calls `foodBlock`), classes outside `block/`, and `PipeBlock` properties.

## 8. RP.4: regression checks in the verification script
`tools/verify/verify-mfr.ps1` gains the following P checks (mapping in `docs/TEST_MATRIX.md`):

| Check | How |
|---|---|
| P-floor | V1's build reports `checkPonderApiFloor` (compat.ponder compiled against Ponder 1.0.65) |
| P-unbundled | `gradlew -Pbundle_ponder=false jar verifyReleaseJar fetchPonderLibs` in the clone. The jar passes the release check "without bundled libraries" and is kept in `verification/<stamp>/unbundled/`. The same call fetches Create 6.0.8 |
| P-server-bundled | Server A's harness lists its mods (`[mfr-mods]` lines: version and jar) and must run the Ponder pinned in `gradle.properties` |
| P-scenes | The scripted client, in its singleplayer world (`HarnessPonder`), checks the items listed below this table |
| P-coexist | Server C: the release jar and Create 6.0.8. It must start without loading errors or exceptions and list Create, one Ponder and one Flywheel, each inside MineFantasy's range |
| P-server-noponder | Server D: the unbundled jar alone. No Ponder, no Flywheel, no errors |
| P-client-noponder | `runClient -PmfrHarnessMode=start -Pbundle_ponder=false -Pdev_ponder=false`. The client reaches the title screen, Ponder is not loaded and the integration reports itself inactive |

What P-scenes checks:
- MineFantasy's storyboards are registered, one schematic each, `SCENE_COUNT` in all.
- Every schematic is present and readable. Its palette blocks exist, with valid properties and values.
- Every scene compiles and plays to its end, ticked without the UI, without throwing.
- Every header and first text resolves from the language file.

Servers C and D use ports 25613 and 25614, checked free first. They run with the harness mod (mod list only), are stopped
after 20 seconds of running, and their logs are scanned like servers A and B.

Harness changes:
- `ServerHarness` logs the mod list at start.
- `ClientHarness` adds the `ponder-scenes` step in singleplayer and the `start` mode.
- New class `HarnessPonder`, client only, loaded only when Ponder is present.
- `build.gradle` passes `mfrHarnessMode` to the client run.

Then one checkpoint run; after it passes, the consolidated visual review (PF-5, PF-6, the look of all 23 scenes,
PC-6 with JEI).

## 9. RP checkpoint run 20261228-010800
HEAD `ef448342a5`. Every check passed:
- **Build and release:** V0, S-assets, S-integration, S-preflight, V1, R-release and R-repro.
- **Game:** V2 (84/84 GameTests), V3, V4 and V10 (47 checks, no server exceptions).
- **Ponder:** P-floor, P-unbundled, P-server-bundled, P-scenes, P-coexist, P-server-noponder, P-client-noponder and S-boundary.
- **One warning:** S-inventory warned that `port.csv` gained one line, the `[compat] ponder` config entry. The regenerated file was committed afterwards.

Facts from the run:

| Configuration | MineFantasy | Ponder | Flywheel | Create |
|---|---|---|---|---|
| Server A (release jar) | 1.0.0-beta.1 | 1.0.92, MineFantasy's | 1.0.6, MineFantasy's | — |
| Server C (release jar + Create 6.0.8) | 1.0.0-beta.1 | 1.0.92, MineFantasy's | **1.0.5, Create's** | 6.0.8 |
| Server D (jar built without Ponder) | 1.0.0-beta.1 | absent | absent | — |
| Development client | scenes: 23 storyboards, 72 item registrations, 23 played to the end | | | |
| Client built without Ponder | title screen reached, integration inactive | absent | absent | — |

The release-jar check confirmed: `bundles Ponder 1.0.92 and Flywheel 1.0.6`. Release jar sha256 `fbc3f43d…5a9c`.

**RP-01 (finding, no defect).** With Create 6.0.8, Forge's Jar-in-Jar selection kept Create's Flywheel 1.0.5, not
MineFantasy's newer 1.0.6, while it took MineFantasy's newer Ponder 1.0.92. Both choices are inside every mod's range, and
Ponder 1.0.92 itself declares Flywheel `[1.0.0,2.0)`. The server ran without errors, so the combination is a valid one.

The documents had said Forge loads "the highest version every mod allows". They now say it loads one copy inside every
range. P-coexist no longer expects the pinned versions, only versions inside MineFantasy's ranges (`Test-InRange`).
This only relaxes the expectation of a check that already passed, so no rerun is needed. The R7 run exercises it again.

The visual review includes MineFantasy's scenes with Create installed, so they are also seen rendering with Flywheel 1.0.5.

**After the run: the cogwork suit appears.** The `cogwork` scene used to remove the three suit blocks and show nothing in
their place. It now places a `CogworkEntity` where `CogworkBlock.tryBuild` would. No text changed. The scene compiles and
passes the offline checks; the visual review checks it in Ponder's UI, and P-scenes plays it again in the R7 run.
