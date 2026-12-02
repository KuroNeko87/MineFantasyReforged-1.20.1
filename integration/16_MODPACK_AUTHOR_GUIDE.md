# Modpack author guide

Status: grows with each milestone; completed in I8

## Turning integrations off

`config/minefantasyreforged-common.toml` and `-client.toml`, section `[compat]`: one switch per mod. Restart after
changing one.

## JEI

Client config `[compat]`: `jei` (on), `jeiHideLockedRecipes` (off: locked recipes show marked; on: hidden until
researched), `jeiRecipeTransfer` (on). JEI pages come from the loaded recipes and smithing data, so datapack and
KubeJS changes to MineFantasy recipes show up after `/reload` like any other recipe.

## Farmer's Delight

- `[compat] farmersDelight`: knife mining speed and knife tool actions. The tags `forge:tools/knives`,
  `farmersdelight:tools/knives`, `forge:raw_meat`, `forge:dough(/wheat)` are data and stay regardless; override them in
  a datapack to change them.
- `[compat] farmersDelightProgression` (off): FD's skillet, cooking pot, stove and iron/golden knives move to the anvil. To add
  your own: put an MFR recipe at `data/minefantasyreforged/recipes/compat/farmersdelight/<fd recipe path>.json` with
  the same conditions; it replaces `farmersdelight:<path>` when loaded.

## Legendary Survival Overhaul

Data only, in LSO's formats under `data/minefantasyreforged/legendarysurvivaloverhaul/` (temperature/blocks,
temperature/items, temperature/consumables, thirst/consumables, body_damage/damage_sources). Override a file with a
datapack at the same path. The forge's `heat` blockstate (0-3) is there for any mod that reads block states.
