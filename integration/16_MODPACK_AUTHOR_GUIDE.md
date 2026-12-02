# Modpack author guide

Status: grows with each milestone; completed in I8

## Turning integrations off

`config/minefantasyreforged-common.toml` and `-client.toml`, section `[compat]`: one switch per mod. Restart after
changing one.

## JEI

Client config `[compat]`: `jei` (on), `jeiHideLockedRecipes` (off: locked recipes show marked; on: hidden until
researched), `jeiRecipeTransfer` (on). JEI pages come from the loaded recipes and smithing data, so datapack and
KubeJS changes to MineFantasy recipes show up after `/reload` like any other recipe.
