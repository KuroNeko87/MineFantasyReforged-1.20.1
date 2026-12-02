# Material compatibility matrix

Status: completed in I8 (2026-12-02), from the generated tags

## Metals and ores (Forge common tags)

These are how other mods see MineFantasy's materials. Iron, gold and copper are vanilla's own items; MineFantasy's
`bar` (one item, material in its data) can't be in a per-metal tag, so it converts 1:1 to and from ingots instead.

| Metal | `forge:ingots/` | `forge:storage_blocks/` | `forge:ores/` | `forge:raw_materials/` |
|---|---|---|---|---|
| adamantium | `adamantium_ingot` | `adamantium_block` | — | — |
| black_steel | `black_steel_ingot` | `black_steel_block` | — | — |
| blue_steel | `blue_steel_ingot` | `blue_steel_block` | — | — |
| bronze | `bronze_ingot` | `bronze_block` | — | — |
| coal | — | — | `coal_rich_ore` | — |
| composite_alloy | `composite_alloy_ingot` | — | — | — |
| encrusted | `encrusted_ingot` | — | — | — |
| ender | `ender_ingot` | `enderforge_block` | — | — |
| ignotumite | `ignotumite_ingot` | `ignotumite_block` | — | — |
| mithium | `mithium_ingot` | `mithium_block` | — | — |
| mithril | `mithril_ingot` | `mithril_block` | — | — |
| obsidian | `obsidian_ingot` | — | — | — |
| pig_iron | `pig_iron_ingot` | `pig_iron_block` | — | — |
| red_steel | `red_steel_ingot` | `red_steel_block` | — | — |
| saltpeter | — | — | `nitre_ore` | — |
| silver | `silver_ingot` | `silver_block` | `silver_ore` | `raw_silver` |
| steel | `steel_ingot` | `steel_block` | — | — |
| sulfur | — | — | `sulfur_ore` | — |
| tin | `tin_ingot` | `tin_block` | `tin_ore` | `raw_tin` |
| tungsten | `tungsten_ingot` | — | `tungsten_ore` | `raw_tungsten` |

Also: `forge:ores` holds the six above plus borax, clay, kaolinite and mythic ore (no per-type tag: no common name).
`forge:dusts/` coal (coal_dust), salt, saltpeter (nitre), sulfur; `forge:gems/diamond_shards`; `forge:coal_coke`.

Other integrations: LSO, Better Combat and JEI read no material tags.

## Farmer's Delight (I3)

| MineFantasy item | Shared tag | FD uses it in | Notes |
|---|---|---|---|
| bar (iron), bar (gold) | via 1:1 crafting to `minecraft:iron_ingot` / `gold_ingot` | all FD iron/gold recipes | existing MineFantasy behaviour |
| tin, bronze, steel, ... ingots | `forge:ingots/<metal>` | nothing in FD | existing |
| horse_raw, wolf_raw, generic_meat_uncooked | `forge:raw_meat` | dog food | added I3 |
| dough | `forge:dough`, `forge:dough/wheat` | raw pasta, dumplings | added I3 |
| berries, berries_juicy | `forge:berries`, `forge:fruits` | 3 FD recipes; Delight add-ons | added I3-fix2 |
| jug_milk | `forge:milk` | FD milk recipes (jug returned) | added I3-fix2 |
| flour | `forge:flour`, `forge:flour/wheat` | (other mods) | added I3-fix2 |
| salt | `forge:salt`, `forge:dusts/salt` | (other mods) | added I3-fix2 |
| cheese_slice | `forge:cheese` | (Delight add-ons) | added I3-fix2 |
| breadroll | `forge:bread` | sandwiches, burgers | added I3-fix2 |
| knives (4) | `forge:tools/knives`, `farmersdelight:tools/knives` | cutting board, straw, slicing | added I3 |
