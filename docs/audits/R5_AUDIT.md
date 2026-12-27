# R5 audit: approved remediation

Date: 2026-12-27. Status: **implemented, offline checks pass; the consolidated post-remediation verification run is
pending.** Nothing below is marked as verified at runtime until that run.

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

## 4. Open after the run
Bloomery ignition under open sky (unobstructed and obstructed) stays an RC verification item; the Forge version range
is decided with the production jar and bundled Ponder (R7).
