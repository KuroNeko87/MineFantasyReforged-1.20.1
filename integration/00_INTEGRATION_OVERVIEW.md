# Integration overview

Status: living document; updated every milestone

MineFantasy Reforged integrates with five optional mods (Epic Fight dropped in I6, see 06). **None of them is required**: MineFantasy runs on its own,
client and dedicated server, with any subset installed. JEI in particular is compiled against as an API only and
declared `mandatory=false` in `mods.toml`. (NEI never existed for 1.20.1; JEI is its successor.)

The plan, findings and approved decisions are in [`../INTEGRATION_ROADMAP.md`](../INTEGRATION_ROADMAP.md).

## Milestones

| # | Milestone | Status |
|---|---|---|
| I1 | Scaffolding: `compat` packages, `[compat]` config, optional `mods.toml` entries, Gradle repos, these docs | built and started with and without JEI (user, 2026-12-02) |
| I2 | JEI | built (user, 2026-12-02, after fix1/fix2) |
| I3 | Farmer's Delight | built and tested (user, 2026-12-02, after fix1/fix2) |
| I4 | Legendary Survival Overhaul | built; no crash reported after the version-range fix (user, 2026-12-02) |
| I5 | Better Combat | built and tested (user, 2026-12-02) |
| I6 | Epic Fight | dropped (2026-12-02): one combat mod, Better Combat; see 06 |
| I7 | Ponder | deferred (2026-12-02) until Create is in the pack; see 08 |
| M9 | Metallurgy 4: Reforged materials (data only) | delivered with M9a, needs a build |
| I8 | Progression audit, matrices, final audit | done (2026-12-02), see 19; `tools/audit_integration.py` |

## Approved decisions (roadmap section 11)

D1 JEI moves here; advancements, Metallurgy and repair kits become a separate M9. D2 order as above. D3 Ponder scenes
only when a `ponder` mod is present, never bundled. D4 JEI shows unknown-research recipes with a lock, hiding is a
client option. D5 one JEI stack per item plus a material subtype interpreter. D6 Farmer's Delight progression
enforcement built, off by default. D7 Git checkpoints per milestone (see below). D8 the forge gets a lit/heat
blockstate. D9 no extra survival temperature effect from carrying hot metal. D10 (void: I6 dropped). D11 these docs are filled in as milestones land.

## Layout in the code

- `minefantasy.mfr.compat.common`: `Compat` (which mods are installed and switched on), `CompatConfig`.
- `minefantasy.mfr.compat.<mod>`: everything that names another mod's classes. Nothing outside these packages may.
- Data for other mods lives in their own data folders (`capabilities/`, `weapon_attributes/`,
  `legendarysurvivaloverhaul/`) or behind `forge:mod_loaded` recipe conditions, so it is inert without them.

## Config

Common `[compat]`: `farmersDelight`, `farmersDelightProgression` (off), `epicFight`, `betterCombat`. (Legendary
Survival Overhaul support is data only and has no switch.) Client `[compat]`: `jei`, `jeiHideLockedRecipes` (off), `jeiRecipeTransfer`, `ponder`. All default on and only matter when that mod is installed. Changes need a restart.

## Git checkpoints (D7)

Once, in `C:\Modding\Minecraft\MFR`:

```
git init
git add .
git commit -m "MineFantasy Reforged 1.20.1 port up to M8e + I1"
```

After unzipping and building each milestone: `git add . && git commit -m "I2: JEI"` (and so on).
`.gitignore` already leaves out `build/`, `run/`, `.gradle/`, the JDK and the milestone zips.
