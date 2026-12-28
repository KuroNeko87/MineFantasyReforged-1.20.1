# Modpack author guide

Status: completed in I8 (2026-12-02)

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

## Metallurgy 4: Reforged

Data only: `assets/minefantasyreforged/materials/metallurgy/metal_types.json` (read when `metallurgy` is loaded). To
change a metal's stats, put a file with the same name under `config/minefantasyreforged/custom/materials/metallurgy/`
or override it in a resource pack.

## Better Combat

Data under `data/minefantasyreforged/weapon_attributes/<item>.json` (one per weapon, see 07 and 11); override any of
them with a datapack. `[compat] betterCombat` (common) switches MineFantasy's once-per-swing stamina rule. Better
Combat's own id guesses still apply to MineFantasy's `*_axe` and `*_scythe` digging tools; add a file at the same path
to change them.

## Epic Fight

Not supported (06). It loads and doesn't crash; MineFantasy ships no data for it.

## Ponder

Built in (08): Ponder and Flywheel come inside MineFantasy's jar, so there is nothing to install. Client config
`[compat] ponder` (on) shows or hides MineFantasy's scenes; nothing else changes. A pack that already contains Create
or another Ponder mod needs nothing extra: Forge loads one Ponder and one Flywheel that every mod accepts.

## Scripting (KubeJS, CraftTweaker)

Every MineFantasy recipe type is JSON with a registered serializer, so `event.custom({...})` (KubeJS) and
`addJsonRecipe` (CraftTweaker) should work, and removal by id works as for any recipe. The scripting mods themselves
are not tested; the JSON they would pass is (datapacks, R6). Every recipe format, data map and material field is
documented in `docs/DATAPACKS.md`, with a tested example datapack in each release.

## Checking a change

From the source tree: `python3 tools/convert_assets.py <1.12.2 source>`, `python3 tools/check_assets.py` (every
reference resolves) and `python3 tools/audit_integration.py` (isolation, optional dependencies, data coverage).
