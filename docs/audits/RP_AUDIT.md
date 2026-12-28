# RP audit: Ponder, bundled through Jar-in-Jar

Date: 2026-12-27. Status: **RP.1 implemented, awaiting its build on the maintainer's machine** (§4). Architecture and requirements: D-R2-07, D-R2-09,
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
| Create 6.0.8 | 1.0.91 (fixed version, so `[1.0.91,)`) | 1.0.6-beta-266, strictly `[1.0,2.0)` | build script; `mods.toml`: ponder `[0.8,)` both sides, flywheel `[1.0.0,2.0)` client. Jar metadata to be read (§4) |
| Mekanism: Ponders 1.0.4 | 1.0.92, `[1.0.65,)` | 1.0.6-278, `[1.0.0,2.0)` | build script and `gradle.properties`. Jar metadata to be read (§4) |

Every range intersects with MineFantasy's (§2), and in each case Forge selects Ponder 1.0.92 and Flywheel 1.0.6 or
newer. Create's bundled Flywheel (beta-266) is older than MineFantasy's (1.0.6), and Forge takes the newer one, which Create accepts.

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

## 4. Open in RP.1
- Build on the maintainer's machine (not a verification run): `gradlew.bat --no-daemon --continue fetchPonderLibs build`
  to resolve the pinned and floor versions, compile against 1.0.65 (`checkPonderApiFloor`) and run
  `verifyReleaseJar` on the bundled jar. Then read Create's and Mekanism: Ponders' jar metadata from
  `build/ponder-libs`, which closes R2-04.
- Runtime checks (scene plays, `-Pbundle_ponder=false`, server without client classes, coexistence PC-1…12) belong to
  the RP.4 checkpoint run, as planned.
