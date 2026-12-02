# Recipe coverage matrix

Status: completed in I8 (2026-12-02): every MineFantasy recipe type has a JEI category (counts from the converted data)

| Recipe type | Recipes in data | JEI category | Transfer | Research shown | Verified in game |
|---|---|---|---|---|---|
| anvil | 127 | Anvil | no (hot inputs) | yes | not yet |
| special | 94 | Ornate & Dragonforged | no | yes | not yet |
| carpenter | 141 | Carpenter Bench | yes | yes | not yet |
| kitchen_bench | 41 | Kitchen Bench | yes | yes | not yet |
| bloomery | 5 | Bloomery | no | yes | not yet |
| alloy | 13 | Crucible | no | yes | not yet |
| big_furnace | 5 | Big Furnace | no | yes | not yet |
| blast_furnace | 4 | Blast Furnace | no | yes | not yet |
| roast | 30 | Stove & Oven | no | yes | not yet |
| quern | 10 | Quern | no | yes | not yet |
| tanner | 4 | Tanning Rack | no | yes | not yet |
| salvage | 454 | Salvage | no | yes | not yet |
| transformation | 47 | Tool on Block | no | yes | not yet |
| heatables (data) | 3 files | Forge Heating | n/a | n/a | not yet |
| forge_fuels (data) | 10 files | Forge Fuel | n/a | n/a | not yet |
| vanilla crafting / smelting | — | JEI's own | JEI's own | — | — |
| bar / storage (vanilla crafting, smelting, blasting) | 44 + 13 | JEI's own | JEI's own | — | — |

"Verified in game": the user checked JEI in general during I2 (including the rack, box and crate recipes after
I2-fix2); individual categories haven't been ticked off
one by one.

## Integration recipes

| Recipe | Type | Present when | Replaces |
|---|---|---|---|
| `compat/farmersdelight/skillet`, `stove`, `cooking_pot`, `iron_knife`, `golden_knife` | anvil | FD loaded and `farmersDelightProgression` on | `farmersdelight:<same>` (by id) |

## Scripting

All MineFantasy recipe types are datapack JSON with registered serializers, so KubeJS (`event.custom({...})`) and
CraftTweaker (`addJsonRecipe`) should be able to add them and remove them by id. **Not tested**: neither mod has been
run with this port.
