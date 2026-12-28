# Datapacks: recipes, data maps and materials

This is the reference for changing MineFantasy Reforged with datapacks. Everything here is tested: each recipe type
and data map is loaded by the GameTests, and the example datapack is installed on a dedicated server running the
release jar, with the results checked on the server and on a connected client.

Contents: [Basics](#basics) · [Shared formats](#shared-formats) · [Recipe types](#recipe-types) ·
[Data maps](#data-maps) · [Materials](#materials) · [Which definition wins](#which-definition-wins) ·
[Reload, sync and JEI](#reload-sync-and-jei) · [Example datapack](#the-example-datapack) ·
[Messages and troubleshooting](#messages-and-troubleshooting)

## Basics

A datapack is a folder or zip with a `pack.mcmeta` (`"pack_format": 15` for Minecraft 1.20.1) and a `data` folder.
Put it in `<world>/datapacks/`, or on a modpack in whatever folder your global-datapack mod uses, and run `/reload`
or restart. MineFantasy needs no other mod for any of this.

| What | Path |
|---|---|
| Recipes | `data/<namespace>/recipes/<any/path>.json` |
| Data maps | `data/<namespace>/minefantasyreforged/<map>/<any/path>.json` |
| Materials | `data/<namespace>/minefantasyreforged/materials/<any/path>.json` |
| Item tags you use | `data/<namespace>/tags/items/<path>.json` (Minecraft's own format) |

Use your own namespace for new things. Use `minefantasyreforged` only to replace or disable a built-in file (same
path as the built-in file).

**Conditions.** Every recipe, data-map file and material entry accepts Forge's top-level `"conditions"` list. If
they aren't met, the file is left out (logged at debug level only). Useful conditions:

| Condition | Meaning |
|---|---|
| `{"type": "forge:mod_loaded", "modid": "farmersdelight"}` | the mod is installed; use it for every file that names another mod's items |
| `{"type": "forge:not", "value": {...}}` | inverts another condition |
| `{"type": "forge:false"}` | never; a file with the id of a built-in file and only this condition disables it |
| `{"type": "minefantasyreforged:config", "option": "<option>"}` | a MineFantasy common config switch is on: `hardcore_ingots`, `allow_stone_age`, `prevent_furnace_food`, `prevent_furnace_ceramic`, `remove_books_craft`, `remove_talismans_craft`, `remove_craft_bread`, `remove_craft_pumpkin_pie`, `remove_craft_cake`, `remove_craft_flint_and_steel`, `remove_craft_bucket`, `easy_research`, `fd_progression`; unknown options count as off and log a warning |

Exception: `crafter_tools` and `damage_ratios` need no condition for absent mods; ids of mods that aren't installed
are skipped quietly.

## Shared formats

**Ingredient.** Anything Minecraft accepts: `{"item": "minecraft:copper_ingot"}`, `{"tag": "forge:ingots/copper"}`,
a list of those (any of them), Forge's `{"type": "forge:partial_nbt", "item": ..., "nbt": "..."}`, and MineFantasy's
material ingredient:

```json
{"type": "minefantasyreforged:material", "item": "minefantasyreforged:metal_hunk", "material_type": "metal_material",
 "excluded_materials": ["scrap_wood"]}
```

It matches the item made of any material of that type (`metal_material`, `wood_material`, `leather_material`), except
the excluded ones. In JEI it shows one stack per material.

**Result.** `{"item": "...", "count": 1, "nbt": "..."}` (`count` defaults to 1). A MineFantasy item of a given
material: `{"item": "minefantasyreforged:bar", "nbt": "{mf_custom_materials:{main_material:\"steel\"}}"}`;
tools and weapons also take `haft_material`.

**Tools** (`"tool"`): `hands`, `other`, `brush`, `hammer`, `heavy_hammer`, `needle`, `knife`, `mallet`, `shears`,
`saw`, `spanner`, `spoon`, `wash`. A **tool tier** is the tool's crafter tier (from its material; `-1` = any).

**Skills** (`"skill"`): `artisanry`, `construction`, `provisioning`, `engineering`, `combat`, or `none`. `skill_xp`
is skill XP per craft; `vanilla_xp` is experience, in levels' worth of orbs (fractions allowed).

**Research** (`"research"`): the name of a research book entry (for example `smelt_iron`, `carpenter`, `tanning`,
`craft_ornate`; see the research book or `assets/minefantasyreforged/knowledge/minefantasyreforged/entries.json` in
the jar). Empty or `none` = no research. **An unknown name counts as unlocked**, so check the spelling. On grid
recipes with `custom_material`, `"research": "tier"` means "the smelting research of the input metal"
(`smelt_<metal>`).

**Bench tiers.** Anvils: stone 0, bronze 1, iron 2, steel 3, black steel 4, blue and red steel 5. Crucibles: stone 0,
fireclay 1, auto 1, mythic 2, master 3. Carpenter and kitchen benches: 0. Big furnace: 0 (the only furnace).
`-1` = any.

## Recipe types

What each type supports. "—" means the feature doesn't exist for that station; there is nothing to configure.

| Type | Research | Tool and tool tier | Station tier | Skill/XP | Material outputs | Tags | JEI category |
|---|---|---|---|---|---|---|---|
| `anvil` | ✓ (`tier` = input metal) | ✓ | `anvil_tier` | ✓ | ✓ `custom_material`, `dynamic` | ✓ | Anvil |
| `carpenter` | ✓ | ✓ | `carpenter_tier` | ✓ | ✓ `custom_material`, `dynamic: timber` | ✓ | Carpenter |
| `kitchen_bench` | ✓ | ✓ | `kitchen_tier` | ✓ | ✓ `custom_material` | ✓ | Kitchen bench |
| `alloy` | ✓ | — | `crucible_tier` | ✓ | via NBT result | ✓ | Crucible |
| `bloomery` | ✓ | — | — | ✓ | via NBT result | ✓ | Bloomery |
| `big_furnace` | ✓ | — | `tier` | ✓ | via NBT result | ✓ | Big furnace |
| `blast_furnace` | ✓ | — | — | ✓ | via NBT result | ✓ | Blast furnace |
| `quern` | ✓ | — | — | ✓ | — | ✓ | Quern |
| `roast` | ✓ | — | stove or oven | ✓ | — | ✓ | Stove/oven |
| `salvage` | ✓ | — | — | ✓ | ✓ `material_type` outputs | ✓ | Salvage |
| `special` | ✓ | — (the anvil recipe's) | — | — | keeps the crafted item's materials | ✓ | Ornate/dragonforged designs |
| `tanner` | ✓ | ✓ | — | ✓ | — | ✓ | Tanning |
| `transformation` | ✓ | ✓ | — | ✓ | — | ✓ | Transformations |
| `timber`, `syringe` | — | — | — | — | (dynamic) | — | (crafting table) |

Every type can be added, overridden (same id) and disabled (same id, `forge:false`) as shown in
[Which definition wins](#which-definition-wins).

### Grid recipes: `anvil`, `carpenter`, `kitchen_bench`

Shaped recipes placed anywhere in the bench grid (anvil 6×4, carpenter and kitchen bench 4×4), also mirrored.

| Field | Required | Default | Meaning |
|---|---|---|---|
| `pattern` | yes | | rows of equal width; a space is an empty slot |
| `key` | yes | | one character → ingredient; every character used, none unused |
| `result` | yes | | the output |
| `tool` | | `hands` | tool needed |
| `tool_tier` | | `-1` | minimum tool tier |
| `anvil_tier` / `carpenter_tier` / `kitchen_tier` | | `-1` | minimum station tier |
| `time` | | `10` | work: each strike adds the tool's crafting efficiency (at least 0.2) |
| `mirror` | | `true` | also matches mirrored |
| `research`, `skill`, `skill_xp`, `vanilla_xp` | | none | see above |
| `custom_material` | | `false` | output takes the input materials (metal as main, wood as haft; wood alone as main); tool tier, station tier and time then come from the metal (`craft_tier`, anvil tier = min(craft tier, 4), time × `craft_time_modifier`) when left at `-1` |
| `tier_modify_output_count` | | `false` | with `custom_material`: output count × the material's tier |
| `hot_output` (anvil) | | `false` | the result comes out hot |
| `dynamic` (anvil) | | `none` | `to_bar`: hot ingot → bar of its metal; `to_ingot`: bar → ingot |
| `sound` (carpenter, kitchen) | | wood hit / wood step | sound per strike |
| `dirt` (kitchen) | | `0` | how much dirtier the bench gets per craft |
| `dynamic` (carpenter) | | | `timber`: timber of the plank's wood |

Heatable inputs (bars, ingots, hunks, anything in `heatables`) must be hot and workable on the anvil.

```json
{"type": "minefantasyreforged:anvil", "pattern": ["NNN"], "key": {"N": {"tag": "forge:nuggets/iron"}},
 "result": {"item": "minecraft:chain"}, "tool": "hammer", "anvil_tier": 1, "time": 6,
 "research": "smelt_iron", "skill": "artisanry", "skill_xp": 1, "vanilla_xp": 0.1}
```

### `alloy` (crucible)

Either a ratio (any whole multiple of it, each slot counting once whatever its stack size) or a shaped 3×3 pattern.

| Field | Required | Default | Meaning |
|---|---|---|---|
| `ratio` | one of `ratio` / `pattern` | | `[{"ingredient": ..., "count": n}]`, not empty |
| `repeat` | | `1` | how many multiples of the ratio a crucible takes at most |
| `pattern`, `key` | one of `ratio` / `pattern` | | as a shaped recipe, up to 3×3 |
| `result` | yes | | per multiple |
| `crucible_tier` | | `0` | minimum crucible tier |
| `research`, `skill`, `skill_xp`, `vanilla_xp` | | none | |

### `bloomery`, `big_furnace`, `blast_furnace`

One item in, one result out.

| Field | Required | Default | Meaning |
|---|---|---|---|
| `ingredient` | yes | | |
| `result` | yes | | per input item (the bloomery makes one bloom of all of them) |
| `tier` | | `0` | big furnace only: minimum furnace tier (only tier 0 exists) |
| `research`, `skill`, `skill_xp`, `vanilla_xp` | | none | |

The blast furnace uses one carbon use (see `carbon`) per result; the bloomery needs carbon and an open sky to light.

### `quern`

| Field | Required | Default | Meaning |
|---|---|---|---|
| `ingredient` | yes | | |
| `pot` | | none | container needed in the pot slot; none = no container |
| `consume_pot` | | `true` | the container is used up |
| `result` | yes | | |
| `research`, `skill`, `skill_xp`, `vanilla_xp` | | none | |

### `roast` (stove, oven)

Every second the item cooks by heat ÷ 100; it is done at `cook_time` once the heat is above `min_temperature`.

| Field | Required | Default | Meaning |
|---|---|---|---|
| `ingredient`, `result` | yes | | |
| `oven` | | `false` | oven only (else stove) |
| `min_temperature`, `max_temperature` | | `0`, `10000` | °C |
| `cook_time` | | `20` | cooking units (heat ÷ 100 per second) |
| `can_burn` | | `false` | burns above `max_temperature` or when left past `burn_time` (needs the common config `overheat`, on by default) |
| `burn_time` | | `0` | cooking units after which a cooked item burns; 0 = only by heat |
| `burnt` | | none | what a burnt item becomes |
| `research`, `skill`, `skill_xp`, `vanilla_xp` | | none | |

### `salvage`

| Field | Required | Default | Meaning |
|---|---|---|---|
| `ingredient` | yes | | the item salvaged |
| `outputs` | yes | | list of results; an output with `"material_type": "metal_material"` (or wood, leather) takes the salvaged item's material of that type (main first, else haft) |
| `research`, `skill`, `skill_xp`, `vanilla_xp` | | none | |

### `special` (ornate and dragonforged designs)

When the anvil makes something matching `ingredient` while its output slot holds the `catalyst`, it makes `result`
instead, keeping the crafted item's materials and quality. A new design needs an existing decorated result item.

| Field | Required | Default | Meaning |
|---|---|---|---|
| `design` | | `ornate` | `ornate` or `dragonforged` |
| `ingredient`, `catalyst`, `result` | yes | | |
| `research` | | none | |

### `tanner`

The result is multiplied by the size of the hung stack.

| Field | Required | Default | Meaning |
|---|---|---|---|
| `ingredient`, `result` | yes | | |
| `tool` | | `knife` | |
| `tool_tier` | | `-1` | |
| `time` | | `10` | work: each stroke adds the tool's efficiency |
| `research`, `skill`, `skill_xp`, `vanilla_xp` | | none | |

### `transformation`

Right-click a block with a crafting tool to turn it into another.

| Field | Required | Default | Meaning |
|---|---|---|---|
| `tool` | yes | | |
| `input` or `input_state` | one of them | | the block's item, or `{"block": ..., "properties": {...}}` |
| `result` or `result_state` | | | block id (same-named properties carry over), or a state; `minecraft:air` removes the block |
| `progressive` | | | `{"property": "bites", "increment": true}`: each use steps the property, the result comes at `max_progress` |
| `max_progress` | | `1` | uses needed |
| `consumables` | | none | `[{"item": ..., "count": n}]` taken from the inventory |
| `offhand` | | none | needed in the off-hand |
| `drop` | | none | item dropped when done (`drop_on_progress`: on every use) |
| `sound` | | none | |
| `research`, `skill`, `skill_xp`, `vanilla_xp` | | none | |

### `timber`, `syringe`

Dynamic crafting-table recipes (planks → timber of the plank's wood; syringe + potion). They have nothing to
configure; a datapack can only disable them (same id, `forge:false`).

## Data maps

All in `data/<namespace>/minefantasyreforged/<map>/`. Each file is one entry for the ingredient maps
(`forge_fuels`, `blast_fuels`, `carbon`, `heatables`, `random_drops`) or a list of entries (`armour_weights`,
`food_stats`). None of them has an "add to" or "remove from" field: you add files, replace files (same id) or disable
files (same id, `forge:false`).

### `armour_weights`

```json
{"entries": [{"item": "minecraft:turtle_helmet", "weight": 9.0, "class": "heavy", "slows": true}]}
```

| Field | Required | Default | Meaning |
|---|---|---|---|
| `item` | yes | | any armour piece; unknown ids are skipped |
| `weight` | yes | | kg for the piece |
| `class` | | `medium` | `light`, `medium`, `heavy` |
| `slows` | | `true` | counts for movement speed |

Armour without an entry counts as medium (12-18 kg a piece). MineFantasy's own armour has its own values. Built-in
file: `minefantasyreforged:vanilla` (vanilla armour). Synced to clients (tooltips, client-side movement).

### `food_stats`

```json
{"entries": [{"item": "minecraft:cooked_beef", "tier": 2, "sugar": 0.0, "carbs": 0.0, "fats": 1.0}]}
```

Stamina food stats for foods that aren't MineFantasy's (default: none, as in 1.12.2). `sugar`, `carbs`, `fats`
(default 0) are multiplied by `tier` (default 1): sugar restores stamina (×50) and regenerates it, carbs give a
stamina buff (×50) lasting carbs × 1 hour, fats delay eating and add body fat. Server-side only.

### `forge_fuels`

```json
{"ingredient": {"item": "minecraft:dried_kelp_block"}, "duration": 1600, "temperature": 600, "lights": false, "refined": false}
```

`duration` in forge fuel units (a stone forge holds 6000 and burns 4 a second), `temperature` in °C, `lights` sets the
forge alight, `refined` also runs a cogwork suit. Synced; shown in JEI's forge fuel category.

### `blast_fuels`

`{"ingredient": ..., "burn_time": 1200}`: furnace ticks (the heater burns a quarter of that per item). Synced.

### `carbon`

`{"ingredient": ..., "uses": 1}` (default 1): bloomery and blast furnace carbon; one item smelts that many. Synced.

### `heatables`

`{"ingredient": ..., "workable": 900, "unstable": 1600}` (°C), or `{"ingredient": ..., "from_material": true}` for
items whose NBT material decides (bars, hunks). Anything a metal material is made from is heatable anyway. Synced;
shown in JEI's heating category.

### `random_drops`

```json
{"tool": "trow", "block": "#minecraft:sand", "drop": {"item": "minecraft:gold_nugget"}, "chance": 1.0,
 "harvest_level": -1, "min_y": 40, "max_y": 100, "silk_disable": false, "research": "ores"}
```

`tool`: `handpick` or `trow`; `block`: block id or `#tag`; `chance` in percent (× 1 + fortune ÷ 2); `harvest_level`
the tool must reach (default -1); `min_y`/`max_y` (default any); `silk_disable` (default false); `research` (default
none). **Random drops add up**: every matching entry rolls. Server-side only.

### `crafter_tools`

```json
{"items": ["farmersdelight:iron_knife", "#forge:tools/knives"], "tool": "knife", "tier": 1, "efficiency": 1.5}
```

Other mods' items as crafting tools. `items`: ids or `#tags`; `tool`: any tool except `hands`/`other`; `tier` ≥ 0;
`efficiency` > 0 (work added per strike). MineFantasy's own tools keep their properties. Synced; JEI's tool lists
include them.

### `damage_ratios`

```json
{"items": ["minecraft:trident"], "entities": ["minecraft:trident"], "cutting": 0.0, "blunt": 1.0, "piercing": 3.0}
```

Damage types of other weapons (`items`), and of projectiles and unarmed creatures (`entities`, ids or `#tags`). The
three values are relative (not all 0). MineFantasy's weapons and arrows keep their own; an armed creature uses its
weapon. Synced.

## Materials

`data/<namespace>/minefantasyreforged/materials/*.json`, the same content as the built-in type files: one or more of
`metal_material`, `wood_material`, `leather_material`, each a list.

```json
{"metal_material": [{"name": "orichalcum", "materialIngredient": {"tag": "forge:ingots/orichalcum"},
  "properties": {"tier": 2, "durability": 2.5, "flexibility": 1.1, "sharpness": 2.0, "hardness": 2.6, "resistance": 40,
   "density": 2.8, "melting_point": 1300, "rarity": "UNCOMMON", "enchantability": 18, "craft_tier": 2,
   "craft_time_modifier": 6.0, "unbreakable": false},
  "armour_stats": {"cutting": 1.0, "blunt": 1.1, "piercing": 0.9}, "color": {"red": 214, "green": 158, "blue": 66}}]}
```

| Field | Required | Default | Meaning |
|---|---|---|---|
| `name` | yes | | lower case; items store this name |
| `materialIngredient` | | none | the raw item (ingot, plank, leather) this material is made from |
| `color` | yes | | `red`, `green`, `blue` 0-255: item tint |
| `properties.melting_point` | metals | | °C; heating stages are melting point, ×1.5 (unstable), ×2 |
| `properties.hardness`, `durability`, `sharpness`, `resistance`, `density` | | `0` | |
| `properties.flexibility` | | `1` | |
| `properties.tier` | | `0` | |
| `properties.craft_tier` | | = `tier` | tool tier for custom-material grid recipes |
| `properties.craft_time_modifier` | | `2` | craft time factor; woods × 4; fractions are kept (1.12.2 rounded down, D-R4-10) |
| `properties.rarity` | | `COMMON` | `POOR`, `COMMON`, `UNCOMMON`, `RARE`, `EPIC`, `UNIQUE` |
| `properties.enchantability` | | `0` | (not for woods) |
| `properties.unbreakable` | | `false` | |
| `armour_stats` | metals | 1, flexibility, 1/flexibility | cutting, blunt, piercing protection |
| `conditions` | | | per entry |

Order of sources, first definition of a name wins: the server's config folder
(`config/minefantasyreforged/custom/materials/<modid>/<type>.json`), then datapacks, then the
`assets/minefantasyreforged/materials/<modid>/` folders inside mod jars (the built-in set). Disabled materials (common
config `[materials] disabled`) are left out. Items of a removed material show as "Any".

A material's name in tooltips comes from the language key `material.<name>.name`, which a datapack can't provide:
ship a resource pack with it, or the key is shown. The material appears in the creative tabs and in JEI on every
client that joins.

## Which definition wins

1. **Same resource id: the higher datapack replaces the file** (Minecraft's own rule). This is the normal way to change
   or disable a built-in definition. Nothing is reported.
2. **Different resource ids, same entry: the higher datapack wins.** "Higher" is the order of `/datapack list`: packs
   enabled later win. All mods' built-in data sits in one pack (`mod_resources`; `main` in a development environment),
   below world datapacks, so a world datapack always beats a mod.
3. **Same datapack: the later full resource id wins**, compared as `namespace:path` text (`mymod:weights` beats
   `minefantasyreforged:vanilla`).
4. **`crafter_tools` and `damage_ratios` prefer an exact item or entity id over a tag** before 2 and 3. The other maps
   have no such rule.
5. **Random drops add up**; disable a built-in one by replacing its file.
6. **Materials**: config folder first, jars last; between datapack files, rules 2 and 3.
7. **Recipes** follow Minecraft: one recipe per id, the higher pack's file wins. Two recipes with different ids that
   both fit the same input are both loaded; the station uses the first that matches, so give new recipes inputs or
   patterns of their own.

Whenever different files compete for the same entry, the server log says so once per (re)load:

```
armour_weights: minecraft:turtle_helmet is defined by [minefantasyreforged:vanilla [mod_resources], mymod:armour [file/my_pack]];
mymod:armour [file/my_pack] wins: higher-priority datapack file/my_pack over mod_resources
```

**Change one built-in value** (rule 2): add a file with your own id listing only that entry.

```json
// data/mypack/minefantasyreforged/armour_weights/heavier_turtle.json
{"entries": [{"item": "minecraft:turtle_helmet", "weight": 9.0, "class": "heavy"}]}
```

**Replace a built-in file** (rule 1):

```json
// data/minefantasyreforged/minefantasyreforged/forge_fuels/charcoal.json
{"ingredient": {"item": "minecraft:charcoal"}, "duration": 1500, "temperature": 1800, "lights": false}
```

**Disable a built-in recipe or data file** (rule 1 with a condition):

```json
// data/minefantasyreforged/recipes/salvage/acacia_fence.json
{"conditions": [{"type": "forge:false"}]}
```

**A mod's defaults that modpacks can still override**: ship them in your mod's namespace; world datapacks win over
mods, and between mods the later id wins.

## Reload, sync and JEI

- `/reload` rebuilds every recipe, data map and the material table; nothing needs a restart except the materials'
  `disabled` config list.
- The server sends recipes, tags, armour weights, forge fuels, blast fuels, carbon, heatables, crafter tools, damage
  ratios and the material table to every client on joining and after each `/reload`. Food stats and random drops
  stay on the server. A client always shows the server's values and returns to its own materials when it leaves.
- JEI reads the client's recipes, so new and changed recipes appear in MineFantasy's categories (listed in the table
  above) after joining or `/reload`; heating and forge fuel categories follow the synced data. With the client config
  `jeiHideLockedRecipes`, recipes whose research isn't unlocked are hidden.

## The example datapack

`minefantasyreforged-<version>-example-datapack.zip` next to the jar in each release (source:
`examples/datapack/minefantasy_example`). It is **not** part of the mod: installing MineFantasy alone activates none
of it. Drop the zip into `<world>/datapacks/` and `/reload`. Optional-mod parts load only with that mod.

| Part | Files (`data/...`) |
|---|---|
| A new recipe for every configurable type | `mfr_example/recipes/<type>/...`: anvil (nuggets → chain; a material arrowhead recipe), carpenter (barrel from plank and slab tags), kitchen bench, alloy (orichalcum bars from copper and gold ingot tags), bloomery, big furnace, blast furnace, quern, roast, salvage, tanner, transformation |
| Optional-mod recipe | `mfr_example/recipes/carpenter/farmersdelight_cutting_board.json` (with `forge:mod_loaded`) |
| Overrides of built-in recipes | `minefantasyreforged/recipes/carpenter/research_bench.json` (time 5), `minefantasyreforged/recipes/special/ornate_knife.json` (catalyst from the pack's own tag `mfr_example:ornate_catalysts`, which adds amethyst shards) |
| Disabled built-in recipe | `minefantasyreforged/recipes/salvage/acacia_fence.json` |
| Every data map | `mfr_example/minefantasyreforged/<map>/...`: turtle helmet weight (beats the built-in entry), food stats (one file only with Farmer's Delight), forge fuels (one by tag), blast fuel for charcoal (beats the built-in `#coals` entry), carbon, heatable chain, a trow drop, Farmer's Delight knives as crafting tools (exact ids with a `#forge:tools/knives` fallback), vanilla shears as a crafting tool, trident and knife damage types |
| Custom material | `mfr_example/minefantasyreforged/materials/orichalcum.json` |
| Built-in data replaced / disabled | `minefantasyreforged/minefantasyreforged/forge_fuels/charcoal.json`, `minefantasyreforged/minefantasyreforged/random_drops/handpick_diamond_shards_stone.json` |

The pack changes those built-in definitions while it is installed; remove it to get them back.

## Messages and troubleshooting

Problems with a datapack file are reported in the server log (`logs/latest.log`) during loading and `/reload`:

| Message | Meaning |
|---|---|
| `Parsing error loading recipe <id>` + reason | a recipe file is invalid (Minecraft's message); e.g. `Unknown tool 'x' in <id>`, `Invalid pattern: each row must be the same width`, `Invalid key entry: ...`, `Pattern symbol 'x' isn't in the key of <id>`, `Empty ratio in alloy recipe <id>`, `Unknown anvil dynamic recipe 'x'`, `Unknown block <id>` |
| `Couldn't load armour weights <file>: ...` / `Couldn't load food stats <file>: ...` | the file is skipped |
| `Skipping forge_fuels <file>: ...` (also blast_fuels, carbon, heatables) | the file is skipped |
| `Skipping random drop <file>: ...` | the file is skipped |
| `Skipping crafter_tools file <file>: field "tool": unknown tool "x"` and similar (`"tier"`, `"efficiency"`, `"cutting"`...) | the file is skipped; the message names the field |
| `<file>: field "items": item <id> does not exist` | an id of an installed mod that doesn't exist; that id is skipped |
| `Skipping a material in <file>: ...` / `Material file <file>: "x" is not a material type list` | that entry / key is skipped |
| `Material <name> is disabled in the config` (at start-up) | the config list removes it |
| `<map>: <entry> is defined by [...]; <file> wins: <reason>` | a precedence conflict, resolved as described; not an error |
| `Unknown config option in recipe condition: x` | the `minefantasyreforged:config` option doesn't exist; counts as off |

- **A recipe doesn't appear**: look for its parsing error; check `conditions`; check that another recipe with a
  different id doesn't already take the same input (the first match wins at the station).
- **A requirement seems ignored**: a misspelt `research` counts as unlocked; an unknown `skill` gives no XP.
- **An override has no effect**: the file must have exactly the built-in path, or a later id / higher pack (see the
  conflict line in the log); `/datapack list` shows the order.
- **Another mod's item is missing**: add `forge:mod_loaded` so the file loads only with that mod.
- **A material shows a raw key as its name**: add `material.<name>.name` in a resource pack.
- **Clients see old values**: they update on joining and on `/reload`; a client with JEI open may need to reopen it.
