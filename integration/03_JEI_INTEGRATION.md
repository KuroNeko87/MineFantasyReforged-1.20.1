# JEI integration

Status: I2 built and checked in a dev client (2026-12-02, see 17). Release verification: docs/TEST_MATRIX.md

JEI is optional: MineFantasy compiles against its API only and declares it `mandatory=false`. The plugin
(`compat/jei/MFRJeiPlugin`, found by JEI through `@JeiPlugin`) is the only class that names JEI, and it does nothing
when the client `[compat] jei` switch is off. The 1.12.2 `integration/jei` categories were rebuilt on the 1.20.1 API
(JEI 15.20, checked against its source at the 15.20.0 line).

## Categories

| Category | MineFantasy recipe type | Slots | Text under the slots | Catalysts |
|---|---|---|---|---|
| Anvil | `anvil` | full 6x4 grid, hammer type (catalyst), result | tool + tier, anvil tier, hammer work, comes off hot, takes material from bars, research, skill + XP; grid items that must be hot say so with their workable temperature | 7 anvils |
| Ornate & Dragonforged | `special` | item, catalyst, design | how, keeps materials/quality, ritual heat (config), research | 7 anvils |
| Carpenter Bench | `carpenter` | full 4x4 grid, tool, result | tool + tier, bench tier, work, research, skill | carpenter bench |
| Kitchen Bench | `kitchen_bench` | full 4x4 grid, tool, result | tool, work, dirt added, research, skill | 3 kitchen benches |
| Forge Heating | `heatables` data | item | workable / unstable temperature (per metal when the entry depends on it) | forges, bellows |
| Forge Fuel | `forge_fuels` data | fuel | max temperature, fuel value, lights the forge, refined | forges |
| Bloomery | `bloomery` | ore, bars | tier, research, skill | bloomery |
| Crucible | `alloy` | one slot per ratio part (they count by slots) or the 3x3 pattern, result | crucible tier, ratio repeats, research, skill | 5 crucibles |
| Big Furnace | `big_furnace` | input, result | tier, research, skill | furnace, heater |
| Blast Furnace | `blast_furnace` | input, carbon, result | tier, research, skill; carbon tooltip says how far one piece goes | chamber, heater |
| Stove & Oven | `roast` | input, result, burnt result | stove or oven, temperature window, cooking needed, when it burns, research, skill | stove, oven |
| Quern | `quern` | input, pot, result | pot used up or given back, research, skill | quern |
| Tanning Rack | `tanner` | hide, tool, result | tool + tier, work, research, skill | 3 tanning racks |
| Salvage | `salvage` | item, up to 12 parts | how; parts made of the salvaged item's material are marked; research, skill | salvage station |
| Tool on Block | `transformation` | block, tool, consumables, off-hand item, result (+ drop) | how, number of uses, research, skill | (the tool slot) |

Tools appear as catalyst slots listing every registered item of that tool type, so "uses" of a saw shows every
saw recipe.

## Research (decision D4)

The research line shows the knowledge entry's name, in red with "(not unlocked)" when the local player hasn't got
it (creative players have everything). Client option `[compat] jeiHideLockedRecipes` (off by default) hides those
recipes instead; they reappear as soon as the research syncs. JEI never unlocks anything. Recipes with
`"research": "tier"` need the smelting research of whichever metal is used, so they are never hidden.

## Materials (decision D5)

Material parts that stack (bars, hunks, timber...) get a JEI subtype per material, so each metal has its own entry
and its recipes. Equipment (weapons, tools, armour) stays one entry per item, because its recipes take any
material: a steel sword in your inventory still finds the sword recipe.

## Recipe transfer

The carpenter bench and kitchen bench get JEI's move-items button (client option `jeiRecipeTransfer`). It only
fills the grid; tools, tiers, research and work all still apply. The anvil gets none: its metal has to be hot, and
moving cold bars in would only look helpful.

## Smithing data on clients

Heating, forge fuel, bloomery carbon and blast fuel data used to exist only on the server, so on a dedicated server
the client knew nothing about it (hot item tooltips included). The server now sends it on join and after `/reload`
(`SmithingData.SyncPacket`), and JEI updates its heating and fuel pages when it arrives.

## Information pages

Forge, bellows, trough, tongs, anvils, carpenter bench, kitchen benches, research bench and book, crossbow bench,
bomb bench and press, crucibles, big furnace, blast furnace, chimneys, bloomery, tanning racks, quern, stove and
oven, firepit, salvage station, dry rocks and tinderbox, paint brush, dragon heart. Each text was checked against
what the port actually does.

## Not covered and why

- Crossbow bench, bomb bench: no recipe type (assembly from parts); information pages instead.
- Ordinary furnace smelting done by the big furnace and stove: those are vanilla recipes, already in JEI's furnace
  category; the information pages say the stations accept them.
- Recipe click areas exist for the anvil, carpenter and kitchen bench screens only.
