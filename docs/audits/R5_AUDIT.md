# R5 audit: approved remediation

Date: 2026-12-27. Status: **closed** (D-R5-07). Every mandatory check passed: run 20261227-203245 (all checks except one
test defect) and the GameTest rerun after its fix (all 82 required tests).

## 1. Corrections
| Finding | Change | Regression tests |
|---|---|---|
| R4-01 skill XP | `SkillProgress.add` follows 1.12.2 `Skill.addXP` line for line: at most one level per grant, surplus kept, negative bar allowed (also at level 1), no change at level 100; `set` no longer clamps; a zero grant still runs (it can level a bar that holds a surplus) | `SkillTests` (7, now required) |
| R4-03 disconnect | the three server-bound handlers skip players with `hasDisconnected()`; no extra scheduling (handlers already run on the game thread, D-R4-19/20) | `offhandAfterDisconnect`, `researchAfterDisconnect` |
| R4-04 dodge cost | integer cost and order of operations as 1.12.2; `ArmourCalculator.getTotalBulk` returns 5 in a cogwork suit and is used where 1.12.2 used it (dodge, can-dodge, parry modifier and cooldown) | `DodgeTests` (3, now required) |
| R4-09 hoe hit cost | hoes excluded from the digging-tool hit cost (combat calculation only) | `StaminaTests.hitCosts` (hoes, tilling) |
| R4-10 phantom off-hand item | `placeItemBackInInventory(stack, false)`: no separate slot packet, the menu sync updates the client (D-R5-04) | `offhandNoRawSlotPacket`, `offhandPartialInventoryKeepsData`, `offhandRemovalFullInventory`, `offhandRemovalRepeated`; harness slot comparisons |
| MFR-024 player data | the capability provider recreates and invalidates its optional; the fallback is logged once | `playerDataInvalidated` |
| R3-01 data maps | `crafter_tools`, `damage_ratios` with resolution, diagnostics and client sync (D-R5-02) | `ExternalToolsTests` (4), `externalCrafterTool`, `externalDamageRatio` |
| R3-02 salvage | flint and steel salvage recipe with the config condition (D-R5-03) | `flintAndSteelSalvage` |
| R3-03 armour weights | sent on login and `/reload` (packet 8) | `armourWeightsSynced`; harness `armour-weights-initial`, `-reload` |
| R3-04 saved arrows | failed lookup logged once | (log only) |
| MFR-025 materials | server table from config, datapacks and jars; sync on login and `/reload` (packet 10); client restore on leaving; creative tabs and JEI tool lists refreshed (D-R5-01) | `MaterialSyncTests` (3), `dataStableAcrossReload`; harness `materials-server-a`, `-b`, `singleplayer-defaults` |

Network protocol version 3 → 4 (three new client-bound messages, all `consumerMainThread`).

## 2. Intentional differences (no code change, tests added)
R4-07 blast furnace output without a crucible (`blastFurnaceOutputWithoutCrucible`, both Hardcore Ingots states) and
R4-08 big furnace heat floor (`bigFurnaceHeaterRemovedAndRestored`); documented in `PORTING.md`.

## 3. Test integrity after R5 (D-R5-05)
Every GameTest is required; preflight check T rejects optional tests, `r5_` names and pending helpers in GameTests and
the harness. The verification script reports any optional or pending result as a failure, and every exception in the
test servers' logs as unexpected (the R4-03 race classification left with the withdrawn finding). The forced inventory
resend is gone from the harness flow: client and server must agree through normal sync.

## 5. Consolidated run 20261227-195426 (HEAD a1bb3c6973)
Passed: V0, S-assets, S-integration, S-preflight, V1, R-release, R-repro, V3, V4, S-boundary. V2: 76 of 77 required
GameTests passed. V10: every check passed except the two armour-weight checks; no server exceptions.

| Failure | Classification | Root cause | Correction |
|---|---|---|---|
| V2 `externalToolAtWorkstation`: "no carpenter recipe for a mallet of tier 2 or less" | test defect | MineFantasy has no carpenter recipes that use a mallet; the test picked the fixture's mallet mapping | fixture `gt_echo_shard_hammer` (hammer, tier 2, efficiency 3) and a hammer recipe |
| V10 `armour-weights-initial`, `armour-weights-reload` | test defect (exposes R5-01) | the harness datapack mapped the turtle helmet, which the mod's own `armour_weights/vanilla.json` also lists; the loader walks files in hash order, so `minefantasyreforged:vanilla` (bucket 7) overwrote `mfr_harness:turtle` (bucket 3) on the server, and the client faithfully showed the server's medium entry | fixture moved to leather horse armour (listed by no other file); the client check now waits for the packet and the server reports its own entry, so a sync failure and a server-side value can be told apart; a disable check was added |
| S-inventory WARN | test tooling | `port.csv` was not regenerated after R5 (salvage recipe count +1); the inventory also missed nested packet classes | inventory counts nested messages (11 packets); `port.csv` regenerated |

Every R5 correction's tests passed on the device: R4-01 (7), R4-04 (3), R4-09, MFR-024, R3-02, R3-03 GameTest, R4-03,
R4-10 (GameTests, and in V10 client/server slot agreement after the flood, partial and full inventories and reconnect,
without a resend), R4-07, R4-08, R3-01 resolution and reload, MFR-025 (GameTests; V10 server A, server B with bronze
disabled and no carry-over, singleplayer defaults).

New finding **R5-01** (issue register): overlapping data-map entries resolve in hash order. Approved for R5 with a
defined override policy (D-R5-06); see §6.

## 6. R5-01: datapack override policy (D-R5-06)
**API investigation.** The resource manager given to reload listeners lists its packs lowest first (`listPacks`), and
every resource names its pack (`Resource.sourcePackId`); Minecraft already resolves same-id replacement (each id comes
from the highest pack that has it). So the full policy is implementable without architectural change; the fallback
(resource-id order only) was not needed. Limitation: Forge puts all mods' data into one pack (`mod_resources`), so
between mods only the resource id decides.

**Implementation.** `data/DataPrecedence`: `Source` (id, pack, rank; ascending order = rank, then full id text),
`read` (files with sources, lowest first), a `Listener` base for reload listeners, `Keyed` maps (later file wins;
within one file a later entry, as before), `best`, and one conflict-report format. Used by armour weights, food stats,
the four smithing maps (entries kept in descending precedence, so the first-match lookups need no change; conflicts
reported once tags are bound after a server load), random drops (additive, ordered), crafter_tools/damage_ratios
(exact id beats tag, then the policy; lookup-time warnings removed, report after load; sources sent to clients so
they resolve identically) and datapack materials (the D-R5-01 "first file wins" order replaced). No shipped files
overlap; `builtInDefinitionsUnchanged` checks every built-in entry is in effect as shipped.

**Documentation.** `docs/DATAPACKS.md` (start of the R6 datapack documentation): folders, combination rules,
precedence, diagnostics, examples.

## 7. Consolidated run 20261227-203245 (HEAD c74c603493)
All checks pass except one GameTest: V0, S-*, V1, R-release, R-repro, V3, V4, V10 (40 checks: every R5 correction,
R5-01 with a real datapack — different-id override, same-id replacement, disable and enable, on client and server —
and the turtle-helmet conflict diagnostic in server A's log; no server exceptions), S-boundary; V2 81 of 82.

| Failure | Classification | Root cause | Correction |
|---|---|---|---|
| `externalToolAtWorkstation`: "added 0.0 progress" | test defect | The click was refused, which the carpenter does only for a wrong tool, unknown research or a tier shortfall. The mapped item resolves to a tier-2 hammer (the R3-01 tests pass), so the refusal came from the recipe choice: the test took recipes in recipe-manager order and only added the recipe's research, but a pre-unlocked research entry counts only once its parent is known (`ResearchLogic.hasUnlocked`), and the bench matches the first recipe that fits the grid, which need not be the one the test picked. | recipes without research first; the bench's matched recipe must be the chosen one; the bench's own research is added and `knowsCraft` must hold before the click; failure messages name the recipe, the tool type and the output |

The R5-01 diagnostics also appear as designed on the GameTest server for the deliberate fixture conflicts (one line per
entry per load). In the development environment Forge names the mods' shared pack `main`; in production it is
`mod_resources` (seen in V10).

## 8. Closure
GameTest rerun (2026-12-27 20:47, only test code changed since run 20261227-203245): all 82 required tests passed,
`externalToolAtWorkstation` on `carpenter/bellows`. No expected failures, no optional tests, no server exceptions in V10.
R5 is closed; next is R6.

## 4. Open after R5
Bloomery ignition under open sky (unobstructed and obstructed) stays an RC verification item; the Forge version range
is decided with the production jar and bundled Ponder (R7).
