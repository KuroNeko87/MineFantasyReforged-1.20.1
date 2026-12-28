# Integration overview

Status: living document; updated every milestone

MineFantasy Reforged integrates with four optional mods: JEI, Farmer's Delight, Legendary Survival Overhaul and Better
Combat (Epic Fight dropped in I6, see 06). Ponder scenes are built in: Ponder and Flywheel come inside MineFantasy's jar
(milestone RP, see 08). **None of the four is required**: MineFantasy runs on its own,
client and dedicated server, with any subset installed. JEI in particular is compiled against as an API only and
declared `mandatory=false` in `mods.toml`. (NEI never existed for 1.20.1; JEI is its successor.)

The plan, findings and approved decisions are in [`../docs/INTEGRATION_ROADMAP.md`](../docs/INTEGRATION_ROADMAP.md).

## Milestones

| # | Milestone | Status |
|---|---|---|
| I1 | Scaffolding: `compat` packages, `[compat]` config, optional `mods.toml` entries, Gradle repos, these docs | built and started with and without JEI (user, 2026-12-02) |
| I2 | JEI | built (user, 2026-12-02, after fix1/fix2) |
| I3 | Farmer's Delight | built and tested (user, 2026-12-02, after fix1/fix2) |
| I4 | Legendary Survival Overhaul | built; no crash reported after the version-range fix (user, 2026-12-02) |
| I5 | Better Combat | built and tested (user, 2026-12-02) |
| I6 | Epic Fight | dropped (2026-12-02): one combat mod, Better Combat; see 06 |
| I7 | Ponder | supported: native integration, Ponder and Flywheel bundled through Jar-in-Jar (D-R2-07); milestone RP closed 2026-12-28 (D-RP-03, see 08) |
| M9 | Metallurgy 4: Reforged materials (data only) | built (M9a–M9c) |
| I8 | Progression audit, matrices, final audit | done (2026-12-02), see 19; `tools/audit_integration.py` |

## Approved decisions (roadmap section 11)

D1 JEI moves here; advancements, Metallurgy and repair kits become a separate M9. D2 order as above. D3 Ponder scenes
only when a `ponder` mod is present, never bundled (replaced by D-R2-07: Ponder is bundled, see 08). D4 JEI shows unknown-research recipes with a lock, hiding is a
client option. D5 one JEI stack per item plus a material subtype interpreter. D6 Farmer's Delight progression
enforcement built, off by default. D7 Git checkpoints per milestone (see below). D8 the forge gets a lit/heat
blockstate. D9 no extra survival temperature effect from carrying hot metal. D10 (void: I6 dropped). D11 these docs are filled in as milestones land.

## Layout in the code

- `minefantasy.mfr.compat.common`: `Compat` (which mods are installed and switched on), `CompatConfig`.
- `minefantasy.mfr.compat.<mod>`: everything that names another mod's classes. Nothing outside these packages may.
- Data for other mods lives in their own data folders (`capabilities/`, `weapon_attributes/`,
  `legendarysurvivaloverhaul/`) or behind `forge:mod_loaded` recipe conditions, so it is inert without them.

## Config

Common `[compat]`: `farmersDelight`, `farmersDelightProgression` (off), `betterCombat`. (Legendary
Survival Overhaul support is data only and has no switch.) Client `[compat]`: `jei`, `jeiHideLockedRecipes` (off), `jeiRecipeTransfer`, `ponder` (MineFantasy's scenes; Ponder
comes with MineFantasy). All default on except where marked and only matter when that mod is installed. Changes need a restart.

Release verification of the integrations (the release jar with each mod and with all of them, and JEI's recipe
counts) is in `docs/TEST_MATRIX.md` (V5, J-jei).

## Git checkpoints (D7)

Done: the project is a Git repository. Release work is recorded in `docs/` (status, decisions, issues, tests).
