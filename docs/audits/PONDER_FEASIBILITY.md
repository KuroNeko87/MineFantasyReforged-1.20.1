# Ponder feasibility study (R1)

Status: investigation complete, 2026-12-27. **No implementation.** Ponder stays "not supported" until the
maintainer approves an architecture (decision log D-R1-08). Epic Fight stays deferred and is out of scope here.

Rule for the two tools, if Ponder is approved: **JEI explains what is required; Ponder demonstrates how to perform the
process.**

## 1. Findings

### 1.1 Standalone Ponder for 1.20.1 Forge exists
| Fact | Evidence |
|---|---|
| Ponder is a separate library mod since Create 6.0 (Create bundles it in its jar) | Create 6.0.0 changelog; Create `mc1.20.1/dev` `build.gradle` (`jarJar(modImplementation("net.createmod.ponder:Ponder-Forge-${minecraft_version}:${ponder_version}"))`) |
| Licence MIT; mod id `ponder`; authors simibubi, Pepper, zelophed | Ponder repository, branch `mc1.20.1/dev` @ `09e008a` (2025-11-03) |
| Published artifact `net.createmod.ponder:Ponder-Forge-1.20.1`, 89 versions, latest **1.0.92** | `maven.createmod.net` metadata; Ponder also needs `https://raw.githubusercontent.com/Fuzss/modresources/main/maven/` at build time |
| Built against Forge 47.2.6; works on Forge 47.3.0 (Create 6.0.8 uses 47.1.33, Mekanism: Ponders 47.x) | Ponder `gradle.properties` |
| **Create is not required.** Ponder's `mods.toml` depends only on Forge, Minecraft and **Flywheel `[1.0.0,2.0)`, mandatory, `side="CLIENT"`, ordering AFTER** | Ponder `Forge/src/main/resources/META-INF/mods.toml` |
| Flywheel: MIT, `dev.engine-room.flywheel:flywheel-forge-1.20.1`, latest 1.0.6 (Create 6.0.8 bundles 1.0.6-beta-266) | `maven.createmod.net` metadata; Flywheel `LICENSE.md` |
| **No official player-facing standalone download.** Players get Ponder inside Create or inside a mod that embeds it (Mekanism: Ponders, Warium Ponder & JEI). Modrinth lists no official Ponder project; "Create Ponder [Frozen]" is an unrelated fork that is incompatible with Create | Modrinth search (Forge 1.20.1); CurseForge/Modrinth project pages |

### 1.2 Behaviour that decides the architecture
- **Client isolation.** Ponder's own client code runs through `DistExecutor` and `Dist.CLIENT` subscribers; Create
  ships it to dedicated servers, so the jar is server-safe. Scenes are client-only: a plugin registers in
  `FMLClientSetupEvent` through `PonderIndex.addPlugin(PonderPlugin)`.
- **API.** `net.createmod.ponder.api.registration.PonderPlugin`: `getModId`, `registerScenes`, `registerTags`,
  `registerSharedText`, `onPonderLevelRestore`, `indexExclusions`. Schematics are structure NBT files at
  `assets/<namespace>/ponder/<path>.nbt`.
- **Network channel.** Ponder registers a channel whose server side accepts only clients with the same Ponder network
  version, while its client side also accepts a server without Ponder. So a client with Ponder can join a server
  without it, but a server with Ponder refuses clients without it.
- **Coexistence with Create.** Forge's Jar-in-Jar picks one copy (the highest version inside every declared range)
  when Create and another mod both embed Ponder and Flywheel. Wide ranges are required: Mekanism: Ponders uses Ponder
  `[1.0.65,)` and Flywheel `[1.0.0,2.0)`.
- **MineFantasy rendering.** None of MineFantasy's 13 block-entity renderers reads the client level directly (static
  check), so they should draw inside Ponder's virtual level without the renderer mixins Mekanism: Ponders needs.
  Multiblock validation and heat run in server ticks, so scenes must show those states through scripted block
  states, not by simulating them. Both points need a runtime check before scenes are written.

### 1.3 Reference implementations
| Project | Licence | How it integrates | Use here |
|---|---|---|---|
| Mekanism: Ponders 1.0.4 (branch `1.20.1`) | LGPL-3.0-only | Companion mod. Compiles against Ponder 1.0.92; Jar-in-Jar Ponder `[1.0.65,)` and Flywheel `[1.0.0,2.0)`; mandatory Flywheel (client) and Mekanism dependencies; plugin from client setup; 15 schematics; mixins to make Mekanism renderers work in the Ponder level | Technical reference for build setup and registration. No code copied |
| Overgeared: Ponder 1.0.0 (Forge 1.20.1, 1.4 MB) | All Rights Reserved, no source | Companion mod; lists only Overgeared as a dependency, so it probably embeds Ponder and Flywheel (jar not inspected) | **Functional reference only** (which topics a smithing mod covers: knapping, anvils, heating, grinding, casting, blueprints). Nothing copied, no assets |
| Ponder `mc1.20.1/dev` | MIT | The library itself | API and behaviour reference |

## 2. Options

| | 1. Native, optional (compile-only) | 2. Native, Ponder and Flywheel packaged (Jar-in-Jar) | 3. Separate companion mod | 4. Create-dependent fallback |
|---|---|---|---|---|
| Code location | MineFantasy, isolated `compat.ponder` package | same as 1 | second project and jar | same as 1 |
| Player installs | Ponder must come from Create or another carrier | nothing extra | the companion | Create |
| Who sees scenes | only packs with Create (or a carrier) | every MineFantasy player | players who add the companion | only packs with Create |
| New dependencies | none | two embedded MIT libraries, loaded on clients **and dedicated servers** | companion embeds them; MineFantasy has none | Create (large, gameplay-changing) |
| Dedicated server | unchanged | Ponder and Flywheel load (harmless, as in every Create server); server then requires Ponder on clients, which all have it through MineFantasy | unchanged; companion is client-only | unchanged |
| Client isolation | plugin classes loaded only when `ponder` is present, from client setup | same; Ponder always present | same | same |
| Existing Ponder installs / Create | uses theirs | Jar-in-Jar deduplicates; needs a startup test with Create 6.0.8 | same as 2 | uses Create's |
| Distribution | one jar | one jar (larger by the two libraries) | two jars, two release pipelines | one jar |
| Maintenance | lowest | version ranges to watch | highest (second project, versions kept in step) | low |
| Licensing | none to add | MIT notices for Ponder and Flywheel in NOTICE | same as 2, in the companion | none |
| Effort | infrastructure ~1 session + scenes | + ~0.5 session for packaging and coexistence tests | + a project setup and its release work | same as 1 |

Approach 4 is approach 1 with a recommendation to install Create, so it adds nothing. Approach 3 keeps MineFantasy
dependency-free but adds a second product; per the brief it is not chosen by default.

## 3. Recommendation

**Native integration inside MineFantasy, built as approach 1 and shipped as approach 2.**

- Code (identical for 1 and 2): `minefantasy.mfr.compat.ponder` only, compile-only against
  `Ponder-Forge-1.20.1` (pinned build version, range as wide as the API used allows), registered from
  `FMLClientSetupEvent` only when `ModList` has `ponder` and a client `[compat] ponder` switch (re-added with the integration) is on. Nothing outside
  the package names Ponder classes; the bytecode boundary check from R2 enforces it. Schematics under
  `assets/minefantasyreforged/ponder/`, generated by a script from block lists where possible, so the maintainer does
  not have to build them in game.
- Distribution: Jar-in-Jar Ponder `[1.0.65,2.0)` and Flywheel `[1.0.0,2.0)` (final lower bounds set by the API
  actually used), with matching `mods.toml` entries on the client side, as Ponder itself declares for Flywheel. Without packaging, players without Create would see
  nothing, because there is no official standalone Ponder download.
- Approval needed: packaging adds two embedded runtime libraries (an approval gate: new mandatory dependencies).
  If the maintainer prefers MineFantasy without embedded libraries, ship approach 1 with the same code; switching
  later is a build and `mods.toml` change.

## 4. Proposed scene coverage matrix

Priority: P1 core progression, P2 supporting, P3 optional. "JEI" says what JEI already covers; the scene adds the
physical process.

| Area | Scene(s) | Blocks / items | JEI covers | Priority |
|---|---|---|---|---|
| Primitive crafting | stone-age start: sharp rocks, stone anvil, first tools, dry rocks lighting a firepit | sharp rock, dry rocks, `anvil_stone`, `firepit` | recipes | P1 |
| Research | research bench: placing the book, researching, unlocking | `research_bench` | research requirements (lock marks) | P1 |
| Heating | forge: fuel, lighting, heat steps (blockstate `heat` 0–3), placing metal, tongs | `forge_stone`, `forge_metal`, tongs | fuels | P1 |
| Bellows | bellows facing the forge, raising heat | `bellows` | — | P1 |
| Anvil, hammering, forging | anvil tiers, plan selection, hot metal, hammer strikes, quality | `anvil_*`, hammer | anvil recipes, tiers | P1 |
| Quenching | trough, quenching hot items | `trough_wood` | — | P1 |
| Blacksmithing loop | ore → bloomery → bar → heat → anvil → quench (overview) | `bloomery`, forge, anvil, trough | each step's recipe | P1 |
| Crucible and alloys | crucible on a heat source, ratios, pouring | `crucible_*` | alloy ratios | P1 |
| Furnaces | big furnace: heater under furnace, fuel, smelting | `furnace_heater`, `furnace_stone` | big-furnace recipes | P2 |
| Blast furnace | chamber stack, heater, chimney, carbon and fuel | `blast_chamber`, `blast_heater`, chimneys | blast recipes | P1 |
| Multiblocks and smoke | chimney shapes and smoke extraction | `chimney_*` | — | P2 |
| Carpentry | carpenter bench, tool and tier needs | `carpenter_bench` | carpenter recipes | P2 |
| Leatherworking and tanning | hide on the tanning rack (three tiers), tool use | `tanner`, `tanner_metal`, `tanner_refined` | tanning recipes | P2 |
| Cooking | stove, oven, firepit, kitchen bench, quern; placed cakes and pies | `stove`, `oven`, `kitchen_bench_*`, `quern` | food recipes | P2 |
| Repair | repair kits on damaged gear | `repair_kit_*` | — | P2 |
| Workstations | salvage bench, crossbow bench, bomb bench and press | `salvage_basic`, `crossbow_bench`, `bomb_bench`, `bomb_press` | their recipes | P3 |
| Storage | racks, component piles and the persistent flag | `rack_wood`, component piles | — | P3 |
| Cogwork armour | holder, assembly, fuel | `cogwork_holder` | recipes | P3 |
| Tools | — (written reason: tool use is shown inside the anvil, carpentry and tanning scenes) | — | — | — |
| Modular equipment | — (written reason: material composition is an item property; JEI's material subtypes and tooltips show it, a 3D scene adds nothing) | — | material subtypes | — |

About 18 scene groups, 25–35 scenes; P1 is 9 groups.

## 5. Proposed milestone (if approved)

**RP Ponder integration**, after R6 (datapacks) and before R7 (release candidate):
1. RP.1 infrastructure: dependency (approach 1 or 2), `compat.ponder` plugin, client switch, boundary check,
   schematic generator, one pilot scene (forge heating), dev runtime with and without Ponder.
2. RP.2 P1 scenes; RP.3 P2/P3 scenes and lang entries.
3. RP.4 regression, folded into the verification script: client and dedicated server start with and without Ponder,
   with Create 6.0.8 present (one Ponder and one Flywheel loaded), all scenes registered and every schematic loads
   (log markers), no Ponder classes outside `compat.ponder` (bytecode), then one consolidated visual review session.

The coverage matrix moves to `integration/15_PONDER_COVERAGE_MATRIX.md` and the README lists Ponder as supported
only after RP.4 passes.

## Sources
- Ponder: `github.com/Creators-of-Create/Ponder` (branch `mc1.20.1/dev`), `maven.createmod.net`
- Create: `github.com/Creators-of-Create/Create` (branch `mc1.20.1/dev`: `build.gradle`, `gradle.properties`)
- Flywheel: `github.com/Engine-Room/Flywheel` (branch `1.20.1/dev`, `LICENSE.md`)
- Mekanism: Ponders: `github.com/a1qs/mekanism_ponders` (branch `1.20.1`)
- Overgeared: Ponder: CurseForge project page (description, dependencies, files)
