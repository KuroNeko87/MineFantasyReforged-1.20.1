# R6 plan: datapack support (D-R1-13)

Status: **started 2026-12-27** after R5 closed (D-R5-07). The override policy and the start of `docs/DATAPACKS.md`
came with R5-01 (D-R5-06).

## Scope
1. **Recipe types under external datapacks.** For each of the 13 MineFantasy recipe types (alloy, anvil, big_furnace,
   blast_furnace, bloomery, carpenter, kitchen_bench, quern, roast, salvage, special, tanner, transformation) and the
   serializer-only syringe and timber recipes: a new recipe, an override of a built-in recipe (same id), a removal
   (Forge's `forge:false` condition / empty replacement), ingredients from another mod and Forge tags, requirements
   (research, skill, tool and tier, bench tier), dynamic equipment outputs (custom materials), `/reload`, JEI and
   client sync, dedicated server.
2. **Data maps** (`DATAPACKS.md` reference): the schema of each folder (armour_weights, food_stats, forge_fuels,
   blast_fuels, carbon, heatables, random_drops, crafter_tools, damage_ratios, materials), with validation messages.
3. **Example datapack** (`examples/datapack/`): one file per recipe type and data map, including Farmer's Delight
   knives as crafting tools, an external weapon's damage type, a material, and the override examples; tested against
   the production jar on a dedicated server (V3/V10 style).
4. **Documentation**: `DATAPACKS.md` completed (schemas, examples, the precedence policy, the fractional wood
   craft-time note D-R4-10, which data is datapack-driven: closes R1-07).

## Verification
GameTests per recipe type (external pack loaded from the gametest data, same-id override, removal, tags, foreign
ingredients, requirements, material outputs, reload); V10 extended with the example datapack on a release-jar server
(client sync, JEI-relevant data); offline checks validate every example file against the loaders. Runtime tests at
the R6 checkpoint only.
