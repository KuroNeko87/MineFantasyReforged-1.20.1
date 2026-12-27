# Changelog

## Unreleased (towards 1.20.1-1.0.0-rc.1)

### Changed
- The build uses the JDK 17 in `JAVA_HOME` and no longer points at a machine-specific JDK folder.
- Ponder is listed as not supported: the unused client `[compat] ponder` switch and the optional `ponder` entry in
  `mods.toml` are gone (no scenes ever existed).
- Build: reproducible jars, a sources jar, a release-jar check, a licence-header check and checksummed release
  files (`gradlew releaseArtifacts`).
- Project records moved under `docs/` (post-port audit, integration roadmap; new status, decision log, issue register
  and test matrix).

## 1.0.0-beta.1 (Minecraft 1.20.1, Forge 47.3+)

First beta of the unofficial 1.20.1 port of MineFantasy Reforged (port of 1.12.2 version 0.3.9). **Back up your
worlds.** Worlds from 1.12.2 can't be converted.

### Content (ported from 1.12.2)
- Research and skills: the research book, five skills, research benches, artefacts, perks.
- Smithing: forges, anvils from stone to mythic, hot metal, quenching, tool and weapon materials, ornate and
  dragonforged designs.
- Smelting: bloomery, crucibles and alloys, the big furnace, blast furnace, coke; workstations (carpenter, tanner,
  quern, salvage bench, research bench, kitchen bench).
- Tools, weapons and armour by construction (padded, leather, mail, scale, splint, plate), with weight, stamina,
  balance, parries and injuries.
- Food and cooking: stove, oven, firepit, pies, cakes, jugs, food fat and saturation.
- Storage: racks, boxes, crates, component piles (with the persistent component flag).
- Archery (bows, crossbows, arrows and bolts), bombs and mines, gadgets, cogwork armour.
- Mobs (dragons, minotaurs, hounds) and structures. Mobs can spawn with MineFantasy gear.
- Repair kits, the stone age start (sharp rocks, vines), the full 1.12.2 config.

### New in the port
- A MineFantasy advancement tab (28 advancements) that follows the progression.
- Optional integrations, none required:
  - **JEI**: categories for every MineFantasy recipe type, locked research shown or hidden, recipe transfer.
  - **Farmer's Delight**: shared tags, MineFantasy knives work as FD knives, optional anvil recipes for FD's metal
    tools (off by default).
  - **Legendary Survival Overhaul**: forges and furnaces give off heat, armour insulation by construction.
  - **Better Combat**: animations and reach for every MineFantasy weapon.
  - **Metallurgy 4: Reforged** (1.20.1 port): 33 Metallurgy metals as MineFantasy materials.
  - Connected framed glass with Athena or CTM.

### Differences from 1.12.2
See `PORTING.md` for the full list. Highlights:
- Vanilla copper and raw ores replace MineFantasy's own copper and ore items.
- Recipes are datapack recipe types; worldgen is data driven; config is Forge TOML.
- Minotaurs use their own idle and hurt sounds; dragons play their bite sound.
- Saved arrows now actually drop from the creatures they hit.
- Several 1.12.2 bugs are fixed and documented (see PORTING.md, "Upstream issues").
- Not ported: Epic Fight support, integrations with mods that aren't on 1.20.1 (Thaumcraft, Astral Sorcery...).
  Ponder is not supported.
