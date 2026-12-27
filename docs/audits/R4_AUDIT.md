# R4 audit: automated regression testing

Date: 2026-12-27. Status: **in progress**: infrastructure confirmed by the first device run; test defects from that run
fixed; remaining suites being written. No gameplay code changed.

## 1. Infrastructure (D-R4-05, D-R4-06)
| Part | What |
|---|---|
| `src/gametest` | GameTests, generated 1.12.2 reference data and fixtures; part of the development mod only (Forge runs), never in the release jar (`verifyReleaseJar` checks it) |
| `tools/gametest/gen_structures.py` | writes the empty structure templates (`empty` 5×5×5, `empty_large` 9×9×9) deterministically |
| `tools/gametest/gen_upstream_reference.py` | generates `reference/UpstreamMaterials.java` from the pinned 1.12.2 material files, applying the 1.12.2 factory rules |
| `Gt` helper | `[mfr-gt]` log markers; `pending()` for `r5_*` regression tests (optional, "R5-PENDING" until fixed, "R5-PENDING-PASSES" afterwards) |
| `gradlew runGameTestServer` | dedicated test server, namespace `minefantasyreforged`; exit code = failed required tests |
| Verification script, check V2 | runs the GameTest server in the clean clone, classifies: required failures and optional failures other than R5-PENDING are unexpected (FAIL); R5-PENDING failures are expected; an `r5_` test that passes is flagged (WARN: make it required) |
| Offline pre-check | compiles `src/gametest` against the same jars as `src/main` |

## 2. First suites (written; see the test matrix for the list)
Round trips (all MineFantasy recipes through their network serializers; all MineFantasy block entities through save and
load), material parity (64 metals and woods, every property and the derived values), heating thresholds (every metal
bar), config defaults (77 options), skills (XP curve for levels 1-100, weapon modifier, persistence through death and
dimension change), and regression tests for R3-01 (two), R3-02, R3-03 and R4-01.

Offline pre-validation of the expectations (so the first run does not ask for avoidable repeats): the port's material
files run through a simulation of the port's loader match the 1.12.2 reference in all 64 materials; the 77 config
defaults match statically. The block-entity round trip and the recipe round trip can only be judged by running them.

### First run (verification 20261227-152845)
The infrastructure works: templates load, the namespace runs, the log markers and the classification work (the
classifier correctly called three failures unexpected). 13 tests: 6 passed (recipe round trip over 983 recipes,
block-entity round trip over 46 block entities, heating thresholds of 20 metal bars, 77 config defaults, XP curve,
weapon modifier); the 4 finding tests failed as expected, each with its own message. The 3 unexpected failures were
test defects, now fixed:
1. `upstreamMaterialProperties` expected Metallurgy's 33 materials without Metallurgy installed. 1.12.2 loads another
   mod's materials only while that mod is loaded (`CustomMaterialRegistry`: `Loader.isModLoaded`), and so does the port;
   the test now expects them only with the mod and checks that they are absent otherwise.
2. `persistenceThroughCloning` used `makeMockPlayer` players; the clone handlers sync to the new player, which must be
   a server player.
3. `r5_addXpOneLevelPerCall` used `makeMockServerPlayerInLevel`, whose connection has no channel; Forge's network code
   touches the channel when the player joins and when packets are sent. `Gt.serverPlayer` builds a server player whose
   connection runs on an embedded channel, places it in the world and removes it afterwards.

## 3. Finding R4-01: skill XP carries over several levels
1.12.2 `Skill.addXP` (constants/Skill.java): when XP reaches the bar's maximum, the skill gains **one** level and keeps
the surplus in the bar; when XP drops below zero it loses **one** level and keeps the remainder (which can stay
negative); at level 1 a negative bar stays negative; at level 100 the call does nothing, so the surplus of the last
level-up stays in the bar. The port's `SkillProgress.add` loops over as many levels as the XP covers, clamps the bar at
0 and empties it at level 100. (Correction to the first description: at level 100 both ignore XP; the difference there
is only the emptied bar.) Over many gains the progression is similar; a single large grant (high-XP crafts, large
rewards) levels much faster in the port. Skill books cannot show it: their random amount never covers two bars.

Approved for R5 (D-R4-07): restore the 1.12.2 rule exactly. Reference: `reference/UpstreamSkill.java`, a line-for-line
model of 1.12.2 `addXP`. Regression tests (expected to fail until R5, each named): several levels in one grant,
repeated large grants, large negative grants, the level-1 boundary, 99→100 and XP at 100 after it, a high-XP craft,
save/load and the sync packet with surplus XP. An offline simulation of both versions confirms all 7 differ today and
that the four required cases (below the bar, exactly the bar, XP at 100 with an empty bar, skill books) already agree.

## 4. Material synchronization investigation (MFR-025, D-R4-03)
**What the client uses.** 23 files read materials; the client-side uses are: item colours (tints), item names and
tooltips (material name, tier, weight, protection, sharpness), rarity colour, the durability bar (maximum damage is
computed from the head and haft materials), attack damage and speed shown in tooltips, armour ratings and weights in
tooltips, heat stages and colours, block-entity renderers (storage, components, cogwork), the research book's recipe
pages, JEI's material subtypes and heating category, and the creative tab's per-material entries. So the client needs
every defining property; nothing material-related is server-only, and the ingredient (`materialIngredient`) is needed
too (it identifies raw materials such as ingots in tooltips and JEI).

**How it would sync.** As the smithing data already does: the server reads the materials (reload listener), and on
`OnDatapackSyncEvent` (login and `/reload`) sends one packet with all materials; the client replaces its table. When the
client leaves a server it restores the built-in set (`ClientPlayerNetworkEvent.LoggingOut`). In single player the client
and the integrated server share the table; the packet then sets equal values (as with smithing data).

**Registry and saves.** Materials are not registry entries: items keep the material's name in their NBT and look it up.
So no registry change, no save-format change; existing items pick up changed definitions immediately, and a removed
material falls back to the "none" material as it does today. Materials are only loaded at mod construction today;
nothing in registration depends on them, so moving the load to a reload listener changes no registration.

**Points R5 must handle.**
1. The creative tab and JEI's material subtypes are built from the material table; the sync must arrive before JEI
   reloads (the smithing-data packet already meets that order) and the creative tab contents must be rebuilt after a
   sync.
2. The config-folder source (`config/minefantasyreforged/custom/materials`) and `materials.disabled` stay as extra
   sources on the server for existing setups.
3. Packet handling on the main thread (the smithing-data handler currently assigns its lists on the network thread:
   finding R4-02 below; fixed together).

**Verdict:** an extension of the existing sync architecture, no persistence risk: included in R5 (D-R4-03). Tests:
GameTests for the server side (datapack material added, overridden, removed, `/reload`); the scripted multiplayer check
(V10) for the client side (tooltip and colour of a server-defined material, restore after disconnect).

## 5. Other observations
| ID | Class | Severity | Observation | Plan |
|---|---|---|---|---|
| R4-02 | defensive | Low | `SmithingData.SyncPacket.handle` replaces the client's lists on the network thread instead of the client thread (`enqueueWork`). | R5, with the material sync (part of R4-03) |
| R4-03 | defect | High | All 8 packet handlers run their work on the Netty thread instead of the game thread (`enqueueWork`): server-side inventory changes (off-hand removal), research purchases and dodges race with the tick on dedicated servers (lost updates, concurrent-modification crashes, possible duplication); client data is swapped while rendering reads it. Found while writing the sync tests. | R5 (bug fix, no gameplay change); static regression check: preflight N, pending R4-03 per handler |
| — | intentional difference | — | Wood craft time: 1.12.2 read `craft_time_modifier` as an integer before multiplying by 4; the port reads a float. Equal for every shipped wood (all whole numbers); a datapack wood with a fraction keeps it (D-R4-10). | documented in the datapack docs (R6) |

## 6. Network packet audit and multiplayer harness (D-R4-13, D-R4-14)

The checkpoint review made R4-03 a release blocker and asked for a full audit of the 8 packets. Result
(`R4_NETWORK_AUDIT.md`): no authority or validation defect (the client never chooses an item, slot, quantity, price or
skill value; direction and decoding are enforced by Forge); R4-03 confirmed along each handler's whole path and
extended by the client-side ordering defect (login, respawn and dimension-change syncs can be lost) and the missing
disconnect check for queued work; new parity finding R4-04 (dodge cost rounding).

Tests written: `NetworkTests` (GameTests; packets delivered through a player's real connection from another thread),
`RegressionTests` (MFR-001, -002, -012, config changes, datapack addition, MFR-024, optional isolation),
`WorkstationTests.tanningFlow`, and the harness for V3/V4/V10 (release-jar servers, scripted client). None has run
yet; results come with the consolidated R4 run.

Test-integrity notes: the GameTest world's default game mode is creative, which the stamina system skips, so test
players are now switched to survival; test players are not ticked by a connection, so tests that need inventory ticks
run vanilla's `Inventory.tick` themselves.

## 7. Remaining suites and findings R4-05…R4-09

Written against the 1.12.2 tile entities: carpenter, crucible, bloomery, big furnace, blast furnace, anvil result
quality, armour reduction by damage type, stamina regeneration and hit costs (test matrix). Reading 1.12.2 for them
confirmed that the carpenter, crucible, bloomery, big-furnace heater and smelting order, blast-furnace progress and
refuelling, anvil quality and the armour formula match, and that 1.12.2 never called its anvil threshold method (the
fixed 10% stays, D-R4-18). It also found five differences, registered as R4-05…R4-09 for a decision: plate armour no
longer softens falls, mythic armour no longer resists magic, blast-furnace results without a crucible are dropped
instead of lost, a big furnace without its heater stops losing heat at 0, and hoes cost the digging-tool stamina per hit.

## 8. Combined R4 run 1 (verification 20261227-170748), classified

Build and release checks, V3 (release jar on two Forge 47.3.0 dedicated servers) and S-boundary passed. V2 reported 17
required failures; V4/V10 never started the client.

| Class | Items |
|---|---|
| Passed (38 marked) | round trips, materials, heating thresholds, config defaults, skill curve/modifier/books/threshold cases, persistence, all MFR-001/002/012 regressions, config changes, datapack fuel, optional isolation, tanning, forge fuels and heating steps, crucible, big furnace, blast furnace, damage ratios, regeneration, hit costs, login and reload syncs, research rejections, malformed and wrong-direction packets, off-hand removal (legitimate, full inventory, repeated), heavy-armour dodge and clamping |
| Expected failures awaiting R5 (each with its own message) | R3-01 (crafter tools, damage ratios), R3-02, R3-03, R4-01 (7 cases), MFR-024, R4-04 (cost matrix, exact stamina, repeated), R4-03 off-hand after disconnect |
| New implementation defects | none established |
| Test defects (fixed) | 7 `r5_*` tests in NetworkTests, DodgeTests and RegressionTests lacked `required = false` (counted as required failures; preflight check T now enforces the rule); `researchPurchase*` and the research thread/disconnect tests assumed an easy entry without skill requirements (every one needs skills: the player now gets the levels); `carpenterWork` compared `getProgress()`, which is a fraction (now the raw progress); `anvilWork`/`anvilResultQuality` laid out cold bars, but anvil inputs must be hot and workable (now heated to mid-range); `armourReductionByType` looked plate up by object identity (now by design name and chestplate type); `offhandRemovalRejected` counted the research book handed out on login (test players' inventories are now cleared) |
| Harness defects (fixed) | Off-thread delivery: the embedded channel only queued the packet, which then ran on the server thread during a later flush. So the thread tests could not see the defect (`offhand-thread` and `dodge-thread` falsely reported "now passes"), and queued dodges ran inside another test while its dodge multiplier was 0.7 (`dodgeLegitimate`, `dodgeRepeated`: charged 0.7×). The delivering thread now runs the queued read itself, and every thread test first sends a test-only probe packet and fails as a harness problem unless it is handled on the delivering thread. The dodge matrix restores the multiplier before spawning entities. `bloomeryRun`: no ignition; the test now opens the column above the bloomery (the test enclosure can roof it over) and reports recipe, sky and ignition separately |
| Infrastructure (fixed) | V4/V10: `build.gradle` looked up `runClient` during configuration, before ForgeGradle creates it, so the client build failed at once; now matched lazily |

Not established yet: whether the bloomery failure was only the missing sky; the rerun's diagnostics will show it.

## 9. Combined R4 run 2 (verification 20261227-173108), classified

All build, release, V3 and V4 checks passed; V2 had 2 required failures, V10 6 failed checks.

| Class | Items |
|---|---|
| Passed | 44 GameTests (incl. carpenter, anvil work and quality, dodge legitimate/repeated now that the harness delivers off-thread); V10: client start, joins to both servers, `/reload` (fuel removed and restored), item kept once across a disconnect during a flood, no stale research on server B, singleplayer defaults restored, stamina consistent after the flood |
| Expected failures awaiting R5 | R3-01 ×2, R3-02, R3-03 (GameTest and V10 ×2), R4-01 ×7, MFR-024, R4-04 ×3, R4-03 off-hand after disconnect, MFR-025 server A and B material sets (steel hardness, disabled bronze, 153 bronze items in the creative tabs) |
| "R5 test now passes" (WARN), root cause established | the GameTest thread tests (research, off-hand, dodge, research after disconnect) and the V10 client probes and sync checks (9): the handlers are registered with `consumerMainThread`, so they never ran off-thread. **R4-03's thread part and R4-02 were false findings** (D-R4-19); these tests are now required |
| New implementation defects | none |
| Test defects (fixed) | `armourReductionByType`: 1.12.2 and the port build plate armour on the field plate design; the test looked for the unused plate design. `bloomeryRun`: still no sky after clearing the column above it, probably because sky light updates after the change; the test now waits 40 ticks and reports the light level. V10 flood: no research entry the client could buy (all need skills); the server's reset now grants the chosen entry's skill levels, and the flood steps skip cleanly if none was found |
| Infrastructure | none |

Also withdrawn after re-reading 1.12.2: R4-05 (plate-and-fall rule targeted a design no item used).

## 10. Combined R4 run 3 (verification 20261227-174417), classified

All build, release, V3 and V4 checks passed. V2: 2 required failures; V10: 1 failed check.

| Class | Items |
|---|---|
| Passed | 48 GameTests, including the now-required thread tests; V10: every check except one (joins, login/respawn/dimension syncs, all 5 client thread probes, `/reload`, the research and stamina flood checks on the server, the sword kept once across a mid-flood disconnect, no stale data on server B, singleplayer defaults) |
| Expected failures awaiting R5 | as in run 2 (each with its own message) |
| New implementation defect (candidate, root cause being confirmed) | **R4-10**: after the flood of off-hand removals interleaved with vanilla hand swaps, the server holds exactly one sword (check passed) but the client shows two. See §11 |
| Test defects (fixed) | `anvilResultQuality`, balance 0.12: the model used the decimal target, while the anvil ends on (0.12 + leftHit) − leftHit in float arithmetic, a hair under 0.12, which moves 1.12.2's integer step down by one (damage 2 instead of 4). The model now takes the balance the anvil really ends on |
| Environment | `bloomeryRun`: sky light 0 at the test position after the 74 blocks above it were removed and 40 ticks passed, so the GameTest world gives these positions no sky light at all; an asynchronous light delay would have cleared within that time. Not an implementation defect: the bloomery's sky condition is the same as 1.12.2's (`canSeeSky` at ignition and every tick). The test now records what was above, checks carbon, time per ore and smelting directly, and states in its summary that ignition under sky isn't exercised in the GameTest world |

## 11. Findings R4-06…R4-10 in detail

| | R4-06 mythic armour vs magic | R4-07 blast furnace without crucible | R4-08 big furnace without heater | R4-09 hoe hit cost | R4-10 client ghost item (new) |
|---|---|---|---|---|---|
| 1.12.2 | `getMagicArmorClass` keeps the full armour class against magic damage > 1 when `material.isMythic` | result not taken by a crucible: dropped only if "Hardcore Ingots" is on and 1 in 3; otherwise lost | heat −4 per tick with no floor; progress keeps adding the (negative) heat | `ItemTool` (pickaxe, axe, shovel) 10, sword 5, other items 2; `ItemHoe` is not an `ItemTool`, so 2 | n/a (found by the V10 flood) |
| 1.20.1 port | armour gives 0 against magic | same with the option on (the default); with it off, everything is dropped | heat stops at 0 | every `DiggerItem` 10, and in 1.20.1 `HoeItem` is a `DiggerItem` | server inventory right; client shows an extra copy of the item |
| Root cause | `isMythic` is only ever set from `BaseMaterial.isMythic`, which defaults to false and is never set: no 1.12.2 armour had it | port rewrite of the output path | port added `Math.max(0, …)` | 1.20.1 class hierarchy | suspected: `Inventory.placeItemBackInInventory(stack)` sends its own slot packet, outside the menu's change tracking. If a hand swap moves the item again before the next menu sync, the menu believes the client is already up to date and never corrects it. Next run logs both sides' slots and a full resend to confirm |
| In play | none (never active) | none with default settings; with the option off, 1.12.2 destroyed all output | only while a loaded furnace lacks its heater: in 1.12.2 progress sinks further the longer that lasts, so a reconnected furnace stalls for a long time | a hoe hit costs 5× the stamina | visual only, until the client's inventory is resent (relog, dimension change); can mislead or confuse clicks |
| Original behaviour was | unused code | probably unintended (losing everything when the option that "reduces" ingots is off) | an active defect | incidental to the class hierarchy, but real and active | — |
| Recommendation | no change; withdraw like R4-05 | keep the port; document as an intended difference (defaults identical) | keep the port; document as an intended difference (defect fix) | restore 1.12.2: exclude hoes from the digging-tool cost | fix in R5 once confirmed: put the item back without the raw packet and let the menu sync it |
| Effort | none | docs only | docs only | ~15 min plus one case in `StaminaTests.hitCosts` | ~30 min; regression: V10 flood check and the off-hand GameTests |

## 12. R4 closed (run 20261227-185948)

V2: all 66 required GameTests passed; 16 expected failures awaiting R5, each with its own message. V3, V4 passed.
V10: one failure, R4-10, now confirmed by the diagnostics: after the flood the client listed `0=iron_sword
40=iron_sword`, the server `40=iron_sword`, and after a full inventory resend the client agreed. Bloomery: the
GameTest world is ordinary terrain; the test position lay under 98 blocks (y −32 to 75, stone, deepslate, water...)
and still had no sky light 40 ticks after the column was cleared, so ignition under sky is verified in the release
candidate instead (unobstructed and obstructed). Decisions: D-R4-21.

## 13. Next: R5
Mechanics suites (heating, anvil, stations, crucible/alloys, furnaces and multiblocks, tanning, combat and damage types,
stamina), interruption and boundary cases, duplication regressions, config changes, datapack additions/overrides,
MFR-024, optional-dependency isolation, multiplayer sync (V10), the production-jar dedicated server (V3) and client
start (V4).
