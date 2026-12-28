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
| S-preflight | `tools/preflight.py` (since R6 also check D: the example datapack's files against the loaders' required fields and valid values, item ids, override targets, optional-mod conditions): recipe types, grid patterns and keys, tool/skill/dynamic names, research names (a typo would count as unlocked), tag references; lang format specifiers and keys used in Java, advancements, death messages, entities, subtitles; sound files; worldgen chain; loot modifiers; Ponder schematics (check P, active once `compat/ponder` exists) | Pyrotech `preflight.py` | ✅ |
| S-inventory | `tools/inventory.py`: `audit/inventory/port.csv` (everything registered or shipped), `parity_registry.csv` (all 1.12.2 registry names → port) and `parity_review.csv` (every unmatched name classified) | Pyrotech/Athenaeum `audit/*.csv` | ✅ (R3: 0 open parity rows) |
| S-boundary | `tools/audit_classes.py`: other mods' classes (JEI, FD, LSO, Better Combat, Ponder, Flywheel, Create, Epic Fight) only in `compat/<mod>/`; client classes in common code only in `@OnlyIn(CLIENT)` members or reviewed allowlist entries | Athenaeum V13 | ✅ |

### Build and release (device, verification script)
| ID | Check | Reference | Status |
|---|---|---|---|
| V0-jdk | the script's JDK is a JDK 17; no `org.gradle.java.home` in committed files | Athenaeum V0-jdk | ✅ (R1 script); repeated in R4 |
| V1 | `gradlew clean build` from a **clean checkout** (fresh clone outside the working folder) | Athenaeum V1 | ✅ (verification script, every checkpoint) |
| R-jar | `verifyReleaseJar`: own classes only, no test code, no nested jars (from RP: exactly the bundled Ponder and Flywheel, with valid jar-in-jar metadata and their licence files), resource namespaces, expanded `mods.toml` and `pack.mcmeta`, LICENSE and NOTICE, no mandatory dependency but Forge/Minecraft (from RP: plus the bundled ones), SRG names | Athenaeum/Pyrotech `verifyReleaseJar` | ✅ (2026-12-27, after the R2-03 fix) |
| R-release | `releaseArtifacts`: jar, sources jar, example datapack zip (R6), SHA256SUMS and SHA512SUMS | Athenaeum R-release | ✅ |
| R-repro | two clean builds give identical SHA-256 sums (reproducible archives) | Athenaeum D-A59 | ✅ |
| S-license | `licenseHeaderCheck`: every main source carries the attribution header | Athenaeum licence check | ✅ |
| F-version | final jar differs from the last candidate only in version strings (`-CandidateJar`) | Athenaeum F-version/F-diff | ✅ run 20261228-130715 (5140 entries, version only) |
| F-publish | published jar downloaded again; checksum equals the validated artifact | D-R1-15 | ✅ 2026-12-28: the published jar's SHA-256 equals run 20261228-130715's |

### Runtime (device, verification script, R4 unless noted)
| ID | Check | Reference | Status |
|---|---|---|---|
| V2 | GameTests (`src/gametest`, never in the jar) | Pyrotech 279 GameTests | ✅ 84 of 84 (run 20261228-121008; after RC-02 in a clean clone of 6140aa0, 2026-12-28) |
| V3 | the **release jar** on two Forge dedicated servers (installed from maven.minecraftforge.net into `verification\cache`, `-ForgeVersion` selectable for the Forge range), with the verification harness mod; start without mod-loading errors | Athenaeum V3 | ✅ run 20261228-121008 |
| V4 | development client reaches the title screen (harness check `client-start`); joining worlds is covered by V10 | Athenaeum V4 | ✅ run 20261228-121008 |
| V5 | each optional mod alone and all together, server and client (JEI, Farmer's Delight, LSO, Better Combat + libraries; Epic Fight installed: no crash) | Athenaeum CS-optional | ✅ run 20261228-130715 (five servers: each mod alone and all together) |
| V10 | scripted client (`src/harness`, mod `mfr_testharness`, never released) against both release-jar servers, then a new singleplayer world: login/respawn/dimension syncs; thread probes for the 5 client-bound packets; `/reload` through `/datapack disable/enable` (forge fuel, armour weight); packet floods (off-hand removal with vanilla hand swaps, research, dodges) and a disconnect during one, checked by item counts, stamina, research and server-log exceptions; two server material sets (steel 7.25 / 3.5, bronze disabled on B) and the client's own set afterwards; since R5 (R4-10) client and server slots compared with item data, without a resend, after the flood, after single removals with a partly filled and a full inventory, and after reconnecting; every check required, every server exception unexpected; R5-01 with a real datapack: an override of a built-in armour weight from a different file id, a same-id replacement of the coal forge fuel, both gone after `/datapack disable` and back after enable, checked on client and server, plus the conflict diagnostic in server A's log; R6: the release's example datapack zip on server B, checked on server and client after joining and after `/reload` (a recipe per type, same-id recipe override and removal, the data maps, the material; client and server example recipes compared). Details: `audits/R4_NETWORK_AUDIT.md` §5 | Athenaeum V10 | ✅ run 20261228-121008 (48 checks) |
| V11 | screenshots of every MineFantasy screen and the JEI categories | Athenaeum V11, Pyrotech J-jei | not automated (R8-02): screens checked by hand during development, in the CS-install client check and the RP visual review |
| J-jei | JEI categories registered with expected recipe counts; locked-research display | Pyrotech J-jei | ✅ run 20261228-130715 (15 categories, 998 recipes) |
| CS-install | production jar on a clean server from the official Forge installer (V3), and in a clean client instance (short manual check after the release-candidate run, `audits/R7_AUDIT.md` §4) | Athenaeum CS-install / production client check | ✅ R7 (V3 in run 20261228-121008; client check 2026-12-28) |
| R-bloomery | server A, ordinary overworld: a bloomery under open sky lights and smelts, one with a block above refuses, one covered while burning goes out (`HarnessBloomery`) | RC item (D-R4-21) | ✅ run 20261228-121008 (RC-01 fixed) |
| R-forge-* | the release jar on Forge 47.1.32 and 47.4.32 dedicated servers (starts, no errors, Ponder and Flywheel in range) and refused on 47.1.30 (`-ExtraForgeVersions`) | D-R4-04, D-R4-11 | ✅ run 20261228-095104 |
| P-perf | tick-time baseline on a test world (optional, informational) | Athenaeum P-perf | optional, not planned for 1.0.0 |

### GameTests by MineFantasy system (R4)
`src/gametest`, run by `gradlew runGameTestServer` (V2). Expected values from the 1.12.2 source (D-R4-05). Since R5
every test is required; the former `r5_*` regression tests carry their plain names (D-R5-05).

| Suite (class) | Test | 1.12.2 reference | Status |
|---|---|---|---|
| RoundTripTests | `recipeNetworkRoundTrip` (983 recipes) | (port mechanism; R3 static check) | ✅ 2026-12-27 |
| RoundTripTests | `blockEntitySaveLoad` (46 block entities) | (port mechanism; R3 static check) | ✅ 2026-12-27 |
| MaterialParityTests | `upstreamMaterialProperties`: the 31 MFR metals and woods, plus Metallurgy's 33 only while Metallurgy is installed (absent otherwise, as in 1.12.2) | metal/wood_types.json + CustomMaterialFactory, MetalMaterial, WoodMaterial, CustomMaterialRegistry | ❌ first run: test defect (expected Metallurgy's materials without the mod), fixed; rerun pending |
| MaterialParityTests | `upstreamHeatingThresholds` (20 metal bars) | CustomMaterial.getHeatableStats | ✅ 2026-12-27 |
| ConfigParityTests | `upstreamConfigDefaults` (77 options) | Config* classes, RPGElements | ✅ 2026-12-27 |
| SkillTests | `levelXpCurve`, `weaponModifier` | Skill.getLvlXP, RPGElements.getWeaponModifier | ✅ 2026-12-27 |
| SkillTests | `persistenceThroughCloning` | PlayerData persistence, MFR-009 | ❌ first run: test defect (mock players are not server players), fixed with real server players; rerun pending |
| SkillTests | `xpBelowThreshold`, `xpExactlyThreshold`, `xpAtMaximumLevel`, `skillBookUses` (required; both versions agree) | Skill.addXP, ItemSkillBook | ⏳ new |
| SkillTests | R4-01 (fixed in R5): `xpForSeveralLevels`, `repeatedLargeGrants`, `largeNegativeGrants`, `minimumLevelBoundary`, `maximumLevelBoundary`, `highXpCraft`, `surplusXpSaveAndSync` | Skill.addXP (line-for-line model `reference/UpstreamSkill.java`) | ✅ 2026-12-27 (R5) |
| FindingTests | R3-01 `externalCrafterTool`, `externalDamageRatio`; R3-02 `flintAndSteelSalvage`; R3-03 `armourWeightsSynced` (handler, registration, packet round trip) | Item_Registry, salvage recipes | ✅ 2026-12-27 (R5) (failed as expected before R5) |

| NetworkTests | `researchPurchaseLegitimate`, `researchPurchaseRejected` (unknown, needs artefacts, skills missing, parent locked, pre-unlocked), `researchPurchaseRepeated` (20×), `researchPurchaseMalformed` (5000-character name: sender disconnected), `wrongDirectionRejected` (client-sent sync packets), `offhandRemovalLegitimate`, `offhandRemovalRejected` (stackable, empty), `offhandRemovalFullInventory` (dropped once), `offhandRemovalRepeated` (20×), `dodgeLegitimate`, `dodgeRejectedAndClamped` (heavy armour, directions ±100), `dodgeRepeated` (until stamina runs short), `loginSyncSent` (after the login packet), `reloadSyncSent` | ResearchRequestPacket + InformationBase.onPurchase, RemoveOffhandPacket, CombatMechanics.initDodge, StaminaBar.isStaminaAvailable | ⏳ new |
| NetworkTests | `researchOnServerThread`, `offhandOnServerThread`, `dodgeOnServerThread` (packet fed through the player's channel from another thread, calibrated with a probe packet), `researchAfterDisconnect`; R4-03 `offhandAfterDisconnect` (departed player untouched and saved intact, a connected player's request in the same tick applied); R4-10 `offhandNoRawSlotPacket`, `offhandPartialInventoryKeepsData` (slot, damage, name, enchantment kept) | as above | ✅ 2026-12-27 (thread tests D-R4-19; R4-03/R4-10 in R5) |
| DodgeTests | R4-04 (fixed in R5): `dodgeCostMatrix` (15 armour combinations incl. mixed and bulk > 1 × 3 directions × shield × multipliers 1.0/1.5/0.7, bulk and can-dodge, cogwork suit), `dodgeExactStamina` (exactly enough, 0.01 short), `dodgeRepeatedFractional` | CombatMechanics.initDodge, ArmourCalculator.getTotalBulk, ItemWeaponMFR.tryPerformAbility, StaminaBar.isStaminaAvailable (model `reference/UpstreamDodge`) | ✅ 2026-12-27 (R5) |
| RegressionTests | `mfr001_offhandCoolsInPlace` (real `Inventory.tick`), `mfr002_pileTakesOnlyWhatFits`, `mfr012_tanningRackTakesOnce`, `configChangesApply` (dodge cost multiplier, easy research; restored), `datapackAddsForgeFuel`, `optionalModsIsolated`; MFR-024 `playerDataInvalidated` (fixed in R5) | POST_PORT_AUDIT validation steps; TileEntityTanningRack | ⏳ new |
| WorkstationTests | `tanningFlow`: wrong tool, strokes = ⌈time / efficiency⌉, tool wear, save/reload mid-work, result | TileEntityTanningRack.interact | ⏳ new |
| WorkstationTests | `forgeFuelParity` (10 fuels), `forgeHeatingSteps` (4 temperature × stack-size cases step by step, temperature drop, cooling back to the cold item) | MineFantasyItems fuel registrations; TileEntityForge.modifyItem (model `reference/UpstreamForge`) | ⏳ new |
| WorkstationTests | `anvilWork`: non-hammer, left/right blow progress and quality balance, save/reload mid-work, upset, ruin (ingredients consumed, work reset), completion | TileEntityAnvil.tryCraft, upset, ruinCraft | ⏳ new |
| WorkstationTests | `anvilResultQuality`: final balances 0.02-0.95 → perfect (quality 200), plain, durability damage, inferior with quality from the damage | TileEntityAnvil.isPerfectItem, getItemDamage, damageItem (model `reference/UpstreamAnvil`, fixed 10% window, D-R4-18) | ⏳ new |
| StationTests | `carpenterWork` (missing research, other tool type, strokes, tool wear, save/reload, result), `crucibleAlloy` (no heat, max(1, round(T/600)) per tick to 400, one of each input used), `bloomeryRun` (exact carbon, 300 ticks per ore, bloom size, hammering conserves bars), `bigFurnaceRun` (structure incl. missing top, heater heat +1/tick, fuel use, smelting tick at 100000), `blastFurnaceRun` (structure, refuel ticks, blast at 1200, result into the crucible) | TileEntityCarpenter, TileEntityCrucible, TileEntityBloomery, TileEntityBigFurnace, TileEntityBlastHeater/Chamber | ⏳ new |
| StationTests | R4-07 `blastFurnaceOutputWithoutCrucible` (Hardcore Ingots on: 1 in 3 dropped over 300 results; off: all dropped); R4-08 `bigFurnaceHeaterRemovedAndRestored` (heat floor 0, progress exactly the falling heat, restored heat applies next tick, exactly one item) | TileEntityBlastHeater output, TileEntityBigFurnace heat (intentional differences, D-R4-21) | ✅ 2026-12-27 (R5) |
| ExternalToolsTests | R3-01 `crafterToolResolution` (exact over tag, equal-precedence tie → last file, absent mod/item skipped, malformed files skipped, MineFantasy tools unchanged), `damageRatioResolution` (entity id, entity tag, projectile hit, all-zero file skipped), `externalToolAtWorkstation` (mapped item works a carpenter recipe with its efficiency), `dataStableAcrossReload` (tool maps and material table identical after `/reload`) | Item_Registry crafter registry, custom damage ratios | ✅ 2026-12-27 (R5) |
| DataPrecedenceTests | R5-01 `sharedRule` (higher pack, later full id, keyed maps), `readsPackPriority` (real resource manager: ranks, order, one pack for built-ins), `allMapsFollowPolicy` (armour_weights, food_stats, forge/blast fuels, carbon, heatables, random drops additive, materials, crafter_tools exact-over-tag: higher pack and equal priority), `loadedFixturesResolve` (real loading of a_/z_ fixtures), `builtInDefinitionsUnchanged` (every built-in entry in effect as shipped) | (port mechanism, D-R5-06) | ✅ 2026-12-27 (R5) |
| ExamplePackTests | R6 `exampleRecipesLoad` (every recipe file of the example pack through its serializer and the network round trip; overrides target existing built-in recipes; only absent-mod and disabling files left out), `exampleDataMapsLoad` (every data-map file through the map loaders, every map covered, tags valid, built-in files it replaces exist) | (port mechanism, D-R6-01) | ✅ 2026-12-27 (R6: 16 recipes, 18 data-map files) |
| MaterialSyncTests | MFR-025 `datapackMaterial` (datapack material, R5-01 precedence: later id wins, built-in set kept), `materialPacketRoundTrip` (every material, every field, ingredient), `receivedTableReplaces` (changed value on existing items, removed material falls back to none without errors, table restored) | CustomMaterialRegistry (port mechanism) | ✅ 2026-12-27 (R5) |
| CombatTests | `armourReductionByType`: plate vs sword, mace and spear blows, plain/inferior/superior/half worn | ItemArmourBaseMFR.getProperties, ArmourCalculator.getArmourValueMod, modifyArmorClassForType | ⏳ new |
| StaminaTests | `regenerationTick` (plain, sneaking, low health, pause), `hitCosts` (empty, other item, sword, digging tools, hoes = 2 (R4-09), MineFantasy weapon; a hoe still tills) | StaminaMechanics.getStaminaRegen, StaminaBar.getBaseRegenModifier, getWeaponModifier | ⏳ new |
| CombatTests | `damageRatios`: every weapon item against its 1.12.2 class ratio; hammers and saws | ItemWeaponMFR ratio arrays, ItemHammer, ItemSaw | ⏳ new |

Preflight check N reads the channel registrations: `consumerMainThread`, or a network-thread consumer whose handler
queues its work (all 11 registrations, since R5; corrected 2026-12-27, D-R4-19). Check T: every GameTest required, no
`r5_` names, no pending helpers in GameTests or the harness (D-R5-05).

All R4 suites are written. Not covered by tests yet, pending the maintainer's decision on findings R4-05…R4-09:
fall damage on plate, magic damage on mythic armour, blast-furnace results without a crucible, a big furnace without its
heater, hoe hit costs. (Offline check: the 11 armour designs' protection, weight, bulk and cutting/blunt/piercing
factors equal 1.12.2's ArmourDesign table.) Datapack overrides of built-in files need a pack above the mod's own data: covered by V10's
`/datapack` switch and by R6 (example datapack against the release jar).

### Ponder compatibility (mandatory once RP is done, D-R2-02, D-R2-07)
Production jar (with its bundled Ponder and Flywheel) unless noted. Each configuration is checked from the logs and
the loaded-mod list: which Ponder and Flywheel version (and from which jar) was selected, no duplicate mod ids, no
duplicate classes, no duplicate Ponder registrations, no class-loading errors, no missing scenes, no server crash.

| ID | Configuration | Expected |
|---|---|---|
| PC-1 | MineFantasy alone (bundled Ponder + Flywheel, no Create) | scenes registered and shown; Ponder and Flywheel loaded from MineFantasy's jar |
| PC-2 | MineFantasy + Create 6.0.x | one Ponder and one Flywheel, each inside every mod's range; MineFantasy and Create scenes both shown |
| PC-3 | MineFantasy + Mekanism: Ponders (+ Mekanism) | one Ponder, one Flywheel; both mods' scenes |
| PC-4 | MineFantasy + Overgeared: Ponder (+ Overgeared) | one Ponder, one Flywheel; both mods' scenes |
| PC-5 | MineFantasy + several Ponder-carrying mods together (Create, Mekanism: Ponders, Overgeared: Ponder) | as PC-2; no conflicts |
| PC-6 | MineFantasy + JEI | JEI recipes and Ponder scenes for the same blocks |
| PC-7 | clean dedicated server with the production jar | starts and runs; Flywheel's client-only parts not loaded; no client classes loaded |
| PC-8 | multiplayer: production client against the PC-7 server, join, play, reconnect | no channel or registry mismatch |
| PC-9 | representative large modpack (the maintainer's Hearth & Kingdom pack) with MineFantasy | starts; resolution as above |
| PC-10 | compatible version difference (another mod bundles an older or newer Ponder inside MineFantasy's range) | the higher compatible version is selected; scenes work |
| PC-11 | incompatible version (a test jar requiring a Ponder outside MineFantasy's range) | Forge stops with a clear dependency message naming both mods; documented in the known limitations |
| PC-12 | `-Pbundle_ponder=false` build, alone | MineFantasy works without Ponder; no scenes; no errors (the isolation still holds) |

Automated by `tools/verify/verify-mfr.ps1` since RP.4 (with `-AcceptMinecraftEula`):
- **PC-1 and PC-7:** `P-server-bundled`. Server A's mod list shows the pinned Ponder from MineFantasy's jar. The V3 servers run the production jar.
- **PC-1 on the client:** `P-scenes`.
- **PC-2 and PC-10:** `P-coexist`. A server with Create 6.0.8 and the production jar loads one Ponder and one Flywheel, each inside MineFantasy's range. Run 20261228-010800: MineFantasy's Ponder 1.0.92 (over Create's 1.0.91) and Create's Flywheel 1.0.5 (over MineFantasy's 1.0.6), RP-01.
- **PC-8:** V10. The scripted development client joins the production-jar servers.
- **PC-12:** `P-unbundled` (build and jar check), `P-server-noponder` (dedicated server) and `P-client-noponder` (client).
- **Isolation:** `S-boundary` (no Ponder, Catnip or Flywheel class outside `compat/ponder`).

Done in the manual visual session or by range analysis (`audits/RP_AUDIT.md` §1):
- PC-3 to PC-5 need the other mods' own dependencies. Their Jar-in-Jar ranges are verified to intersect.
- PC-6, PC-9 and PC-11.

### Ponder scene function (RP, D-R2-09)
Automated where possible (GameTest or client log markers), visual checks in one consolidated manual session.

| ID | Check |
|---|---|
| PF-1 | every scene in the coverage matrix is registered and plays to the end without errors |
| PF-2 | schematics match the real blocks and multiblock layouts (structure compared with the blocks' current states and the multiblock checks after R5) |
| PF-3 | block animations and state changes shown in scenes are ones the block really has (heat steps, lit states, fill levels) |
| PF-4 | every scene text has an en_us entry; no raw keys; other languages fall back cleanly |
| PF-5 | navigation: scene tags, previous/next, linked scenes, opening from the item (hold key) |
| PF-6 | resource reload (F3+T) keeps scenes and texts working |
| PF-7 | every scene's steps agree with the final mechanics (tools, tiers, research, heat), reviewed against R3/R5 results |

Automated since RP.4:
- **PF-1:** `P-scenes`. In the scripted client's singleplayer world every storyboard is registered and compiled, and is played tick by tick to its end.
- **PF-2 and PF-3:** offline preflight check P (layouts generated from `tools/ponder_schematics.py`, blocks and properties checked against the block classes), and at run time in `P-scenes` (every palette block exists, every property and value is valid).
- **PF-4:** preflight check P (every text in `en_us.json` word for word) and `P-scenes` (header and first text resolve).
- **PF-7:** sources recorded per scene in `audits/RP_AUDIT.md` §6–7.
- **Visual session:** PF-5, PF-6 and the look of every scene.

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
| C-integrations | README and `integration/` statements for JEI, Farmer's Delight, LSO, Better Combat | ✅ V5, J-jei (run 20261228-130715) |
| C-ctm | connected framed glass with Athena or CTM (R1-01) | labelled untested (`integration/18`, R8) |
| C-scripting | KubeJS/CraftTweaker through recipe JSON (R1-01) | labelled untested (`integration/18`, `integration/16`; the recipe JSON is tested through datapacks, R6) |
| C-ponder | until RP: Ponder not supported and nothing advertises it; after RP: every scene in the coverage matrix exists, the bundled libraries and their licences are documented | ✅ RP: 23 scenes, bundled libraries and licences documented (D-RP-03) |

## Results log
| Date | Milestone | Environment | Check | Result | Evidence |
|---|---|---|---|---|---|
| 2026-12-02 | I1–I5 | maintainer's dev client | manual integration starts (history; see integration/17) | passed as recorded there | integration/17 |
| 2026-12-27 | R1 | offline workspace, OpenJDK `--release 17`, Forge 47.3.0 and JEI 15.20.0.130 jars from the maintainer's Gradle cache | S-compile (355 files), S-assets, S-integration | **pass** (`FINAL: OK`) | R1_AUDIT §3 |
| 2026-12-27 | R1 | maintainer's machine, Windows PowerShell, Temurin 17.0.21.1 | backup verified; S-privacy (4,975 files, private terms applied); V0-jdk; V1 clean-checkout `gradlew clean build` (1 m 29 s); jar inspection | **pass**; jar `minefantasyreforged-1.20.1-1.0.0-beta.1.jar` sha256 `8effa389bc17a2f036ea6318f2b43293c766bf2d3456f2e0de8d4ec0daf79acc` | local run report |
| 2026-12-27 | R1 | offline workspace, fresh clone from GitHub after the push | published repository: 1 commit, KuroNeko87 noreply author and committer, no tags; S-privacy 0 findings; S-compile pass | **pass** | R1_AUDIT §6 |
| 2026-12-27 | R2 | offline workspace | S-compile, S-assets, S-integration, S-preflight (1,180 recipes), S-boundary (504 classes, 12 allowlisted), S-license (355 files), S-inventory | **pass** (`FINAL: OK`); negative tests: preflight flagged 5/5 injected faults, boundary check 2/2 | R2_AUDIT §3 |
| 2026-12-27 | R2 | maintainer's machine, Temurin 17.0.21.1 | V0-jdk, S-assets, S-integration, S-preflight, S-inventory pass; V1 **fail**: `verifyReleaseJar` false positive (R2-03); `licenseHeaderCheck` OK (355 files) | partial; rerun pending | verification run 20261227-144339 |
| 2026-12-27 | R1 | offline workspace, fresh clone after the repository was recreated | 2 commits (KuroNeko87 noreply), no tags, S-privacy 0 findings; fetching the old head `0500b96` refused ("not our ref") | **pass** | R1_AUDIT §6 |
| 2026-12-27 | R4 combined | maintainer's machine, verification 20261227-170748 (HEAD 9203b4b2f0) | V0, S-*, V1, R-release, R-repro, V3, S-boundary pass; V2 17 required failures; V4/V10 client never started | **fail, classified** (R4_AUDIT §8): no new implementation defect established; all required failures traced to test or harness defects (fixed, rerun pending); expected R5 failures each identified | `verification\20261227-170748` |
| 2026-12-27 | R4 combined | maintainer's machine, verification 20261227-173108 (HEAD fcf6bd9e61) | V0, S-*, V1, R-*, V3, V4, S-boundary pass; V2 2 required failures; V10 6 failed checks | **fail, classified** (R4_AUDIT §9): no implementation defect; 2 test defects and the V10 flood setup fixed; R4-03 thread part and R4-02 withdrawn (handlers already on the game thread); expected R5 failures each identified | `verification\\20261227-173108` |
| 2026-12-27 | R4 combined | maintainer's machine, verification 20261227-174417 (HEAD 133fbae90f) | V0, S-*, V1, R-*, V3, V4, S-boundary pass; V2 2 required failures; V10 1 failed check | **fail, classified** (R4_AUDIT §10): test defect (anvil model float), environment (no sky light in the GameTest world), new candidate R4-10 (client ghost item); expected R5 failures each identified | `verification\\20261227-174417` |
| 2026-12-27 | R4 combined | maintainer's machine, verification 20261227-185948 (HEAD 0eeeeb5d9c) | all checks pass except V10 `flood-client-view` (R4-10, confirmed by the slot diagnostics) | **R4 baseline complete** (R4_AUDIT §12): V2 66 required passed, 16 expected failures awaiting R5; bloomery ignition under sky moved to RC verification | `verification\\20261227-185948` |
| 2026-12-27 | R5 consolidated | maintainer's machine, verification 20261227-195426 (HEAD a1bb3c6973) | V0, S-assets/integration/preflight, V1, R-release, R-repro, V3, V4, S-boundary pass; S-inventory WARN (port.csv not regenerated: salvage count, nested packets not counted); V2 1 required failure; V10 2 failed checks | **fail, classified** (R5_AUDIT §5): all three are test defects (no mallet carpenter recipe exists; the harness armour fixture competed with the built-in turtle-helmet entry); every R5 correction's tests passed, including R4-10 slot agreement, R4-03, MFR-025 on both servers and singleplayer; new finding R5-01 (data-map overlap order) | `verification\\20261227-195426` |
| 2026-12-27 | R5 consolidated (2) | maintainer's machine, verification 20261227-203245 (HEAD c74c603493) | every check passes (V10: 40 checks incl. all R5-01 real-datapack checks on client and server and the conflict diagnostic) except V2 1 required failure | **classified** (R5_AUDIT §7): test defect in `externalToolAtWorkstation` (recipe selection could pick a recipe whose research the test player could not hold); 81 of 82 GameTests passed; targeted GameTest rerun requested | `verification\\20261227-203245` |
| 2026-12-27 | R5 GameTest rerun | maintainer's machine, `gradlew runGameTestServer` after the `externalToolAtWorkstation` fix (only test code changed since run 20261227-203245) | V2: all 82 required tests passed | **R5 closed**: every mandatory check passes across run 20261227-203245 (all checks but that test) and this rerun | console output |
| 2026-12-27 | R6 checkpoint | maintainer's machine, verification 20261227-210916 (HEAD b8ec7e3b8c) | every check passes: V1, R-release (with the example datapack zip), R-repro, V2 84 of 84, V3, V4, V10 46 checks (example datapack from the release zip on server B, server and client, after joining and after `/reload`) | **R6 closed** (D-R6-02) | `verification\\20261227-210916` |
| 2026-12-28 | RP checkpoint | maintainer's machine, verification 20261228-010800 | every check passes, with P-floor, P-unbundled, P-server-bundled, P-scenes (23 played), P-coexist (Create 6.0.8), P-server-noponder, P-client-noponder; S-inventory WARN (port.csv, committed after) | **pass**; visual review all OK | RP_AUDIT, RP_VISUAL_REVIEW |
| 2026-12-28 | R7 candidate | maintainer's machine, verification 20261228-095104 (HEAD c70f1ad2df) | every check passes except R-bloomery and V10 (RC-01, harness defect); R-forge-47.1.30 refused, R-forge-47.1.32 and 47.4.32 clean | **fail, classified** (RC-01) | R7_AUDIT §5 |
| 2026-12-28 | R7 candidate | maintainer's machine, verification 20261228-121008 (HEAD 5d24fd8b07) | every check passes (V10 48 checks, R-bloomery) | **pass** | R7_AUDIT §5 |
| 2026-12-28 | R7 candidate | maintainer, clean Forge 47.3.0 client instance with only the rc.1 jar | CS-install client half: new world, research book, stone forge lit, its Ponder scene, rejoin | **pass** | R7_AUDIT §5 |
| 2026-12-28 | R8/R9 consolidated | maintainer's machine, verification 20261228-130715 (HEAD c91741afdd, version 1.20.1-1.0.0) | every check passes (F-version, V5-* five servers, J-jei, V10 55 checks, P-*) except V2: 1 GameTest (RC-02, config file watcher race in the test) | **fail, classified** (RC-02) | R8_AUDIT §6 |
| 2026-12-28 | RC-02 targeted | clean clone of 6140aa0 | GameTests 84 of 84 (watch removed, no config reload); `releaseArtifacts` SHA256SUMS identical to run 20261228-130715 | **pass** | R8_AUDIT §6 |
| 2026-12-28 | R9 publication | GitHub release v1.20.1-1.0.0 | public audit 0 findings before the tag; published jar downloaded, SHA-256 `aafbcc2c…78a5c` equals the validated artifact | **pass** | DECISION_LOG D-R9-01 |
