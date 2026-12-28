# Datapacks: data maps and override rules

Status: **started in R5** (override policy, R5-01); the full reference for every data folder, the schema of each file
and the example datapack follow in R6.

MineFantasy reads these folders from every datapack and every mod (`<namespace>` is any namespace):

| Folder (`data/<namespace>/minefantasyreforged/…`) | What it defines | How several files combine |
|---|---|---|
| `armour_weights/` | weight and weight class of any armour piece | one value per item |
| `food_stats/` | stamina food stats of any food | one value per item |
| `forge_fuels/` | forge fuels | one value per item |
| `blast_fuels/` | blast furnace heater fuels | one value per item |
| `carbon/` | bloomery carbon | one value per item |
| `heatables/` | items that heat in a forge | one value per item |
| `random_drops/` | handpick and trow finds | **additive**: every entry rolls |
| `crafter_tools/` | other mods' items as crafting tools | one value per item; exact id beats tag |
| `damage_ratios/` | damage types of other weapons, projectiles and creatures | one value per item or entity; exact id beats tag |
| `materials/` | metals, woods and leathers | one definition per material name |

## Which definition wins (D-R5-06)

1. **Same resource id: the higher datapack replaces the file.** This is Minecraft's own rule. A file
   `data/minefantasyreforged/minefantasyreforged/forge_fuels/coal.json` in your datapack replaces MineFantasy's
   `coal.json` completely. Nothing is reported; this is the normal way to change a built-in definition.
2. **Different resource ids, same entry: the higher datapack wins.** "Higher" is the order of `/datapack list`: packs
   enabled later (listed further down) win. All mods' built-in data sits in one pack (Forge's `mod_resources`),
   below world datapacks, so a world datapack always beats a mod.
3. **Same datapack: the later full resource id wins.** Ids are compared as `namespace:path` text, so
   `mymod:weights` beats `minefantasyreforged:vanilla`, and `minefantasyreforged:z_extra` beats
   `minefantasyreforged:vanilla`. Between two mods (both in `mod_resources`) this rule decides.
4. **`crafter_tools` and `damage_ratios` first prefer an exact item or entity id over a tag**, then apply 2 and 3.
   The other maps have no such rule: a tag entry in a higher pack beats an item entry in a lower one.
5. **Random drops add up.** Every matching entry rolls, so files don't compete. To remove a built-in drop, replace
   its file (rule 1) with one whose `"chance"` is `0`.
6. **Materials**: the server's config folder (`config/minefantasyreforged/custom/materials`) comes before all
   datapacks, and the mods' `assets/minefantasyreforged/materials/` folders come after them; between datapack files
   rules 2 and 3 apply.

Whenever different files compete for the same entry, the server log says so once per (re)load, for example:

```
armour_weights: minecraft:turtle_helmet is defined by [minefantasyreforged:vanilla [mod_resources], mymod:armour [file/my_pack]];
mymod:armour [file/my_pack] wins: higher-priority datapack file/my_pack over mod_resources
```

The server sends the result to every client, so clients always show the server's values.

## Examples

**Change one built-in value without touching the others** (rule 2): add a file with your own id; only the listed
entries change.

```json
// data/mypack/minefantasyreforged/armour_weights/heavier_turtle.json
{"entries": [{"item": "minecraft:turtle_helmet", "weight": 9.0, "class": "heavy"}]}
```

**Replace a built-in file entirely** (rule 1): use the built-in file's id.

```json
// data/minefantasyreforged/minefantasyreforged/forge_fuels/coal.json
{"ingredient": {"item": "minecraft:coal"}, "duration": 1200, "temperature": 1600, "lights": false}
```

**Turn off a built-in random drop** (rules 1 and 5):

```json
// data/minefantasyreforged/minefantasyreforged/random_drops/handpick_coal_stone.json
{"tool": "handpick", "block": "#forge:stone", "drop": {"item": "minecraft:coal"}, "chance": 0}
```

**A mod shipping defaults that a modpack can still override**: ship them in your mod's own namespace; a world
datapack wins over every mod (rule 2), and between mods the later id wins (rule 3).

Limitation: the priority of a datapack is the position the resource manager reports. All mods share one pack
(`mod_resources`; `main` in a development environment), so between mods only the resource id decides.
