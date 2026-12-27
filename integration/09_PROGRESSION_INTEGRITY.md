# Progression integrity

Status: audited in I8 (2026-12-02) against the generated data and the code. In-game confirmation is in 17.

The rules (roadmap section 9) and what each integration does against them. "Checked" means checked in the data or
code by `tools/audit_integration.py` or by reading it; nothing here was run in Minecraft unless 17 says so.

## Rules

| Rule | Result | How it was checked |
|---|---|---|
| No integration recipe makes a MineFantasy item more cheaply than MineFantasy's own route | holds: integrations add no recipe with a MineFantasy result | audit check 8; the only integration recipes are the 5 in `recipes/compat/farmersdelight`, all with FD results |
| No other mod's station crafts something that needs a MineFantasy station, tier, research or heat | holds: no MineFantasy item was added to another mod's recipes | FD, LSO, Better Combat data read in full |
| JEI transfer never completes a craft; JEI never unlocks research | holds | `MFRJeiPlugin`: transfer is JEI's basic slot transfer for the carpenter and kitchen bench only; no research call in `compat/jei` |
| FD cutting recipes for MineFantasy items give no more than MineFantasy's own route | holds: none added (rejected in I3) | `recipes/compat` |
| Salvage of integration-made items returns less than went in | holds: integration items have no salvage recipes (salvage is explicit data only, no derived recipes) | `SalvageBlock` reads only `salvage` recipes; none name another mod |
| FD recipes are never removed silently | holds: only with `farmersDelightProgression` (off by default), by id, documented in 04 and 16 | `FarmersDelightCompat` |
| Integration data disappears with its mod | holds: compat recipes carry `forge:mod_loaded`; other mods' folders are ignored without them; no tag requires another mod's item | audit checks 7 and 9 |

## Per integration

### Farmer's Delight (I3)

| Check | Result |
|---|---|
| Alternative recipes bypassing MineFantasy stations | none added; the cutting-board shortcut for MineFantasy food was rejected |
| Progression recipes (option on) vs FD's own | same material counts as FD's crafting recipes (skillet 4 iron + brick, stove 3 iron + 5 bricks + campfire, cooking pot 5 iron + 2 brick + shovel + water, knives 1 bar + stick), but hot bars at the anvil with smelting research | compared with FD 1.20.1 source |
| Knives | stone knife joins `farmersdelight:tools/knives`: matches FD's own flint knife, so no earlier access |
| Shared food tags | `forge:dough`: MineFantasy dough is 1 wheat (via quern + clay pot), FD's is 1 wheat: equal. `forge:bread`: the bread roll is 1 wheat against bread's 3, but costs a clay pot, water jug, quern and oven: **accepted**, noted here. Berries, milk (jug returned), flour, salt, cheese: no cheaper route found |
| Lower-tier material alternatives | none: no metal tags changed |
| Resource duplication | none: tags only |
| Enforcement | optional, off by default (`farmersDelightProgression`) |

### Legendary Survival Overhaul (I4)

Data only (temperatures, insulation, thirst, body parts): no recipes, no items, nothing to bypass.

### Better Combat (I5)

Data only (`weapon_attributes`): reach is folded into Better Combat's range rather than added on top, so weapons don't
gain reach. `SwingGuard` makes per-swing costs once per swing, so sweeps don't multiply stamina use.

### JEI (I2)

Display only. Locked recipes are marked or, with `jeiHideLockedRecipes`, hidden.

## Found and fixed in the audit

- The four `scale_leather_*` armour pieces had no LSO insulation (the I4 generator's list missed the design). Added
  (cold 1.5, heat 0.25 for the chest, LSO slot proportions), and the audit now fails if any armour piece lacks it.
