# Changelog

## 1.20.1-1.0.0 (Minecraft 1.20.1, Forge 47.1.32+)

First stable release of the port. It is the verified release candidate `1.20.1-1.0.0-rc.1` (not published) with only
its version changed. Versions now carry the Minecraft version; the jar is named `minefantasyreforged-1.20.1-1.0.0.jar`.
**Back up your worlds.**

### Fixed
- Skill XP follows 1.12.2 again: at most one level per grant, the rest stays in the bar (also below zero), and
  nothing changes at level 100.
- Dodge stamina cost is calculated in whole points as in 1.12.2; a cogwork suit counts as full bulk (no dodge, and
  its parry modifiers as in 1.12.2).
- Hitting with a hoe costs the stamina of an ordinary item again (2), not that of a digging tool.
- Removing an off-hand item no longer shows a phantom copy on the client after quick hand swaps.
- Requests that arrive just before a player disconnects no longer touch the departed player.
- Armour weights from datapacks now reach clients (weight class shown for vanilla and other mods' armour).
- Material definitions now come from the server: clients show the server's materials and return to their own when
  leaving; the creative tabs follow.
- Flint and steel can be salvaged again.
- Missing player data and an unavailable saved-arrows lookup are logged instead of failing silently.

### Added
- Datapack data maps `minefantasyreforged/crafter_tools` (other mods' items as crafting tools) and
  `minefantasyreforged/damage_ratios` (damage types of other weapons, projectiles and creatures).
- Materials can be added or changed by datapacks (`minefantasyreforged/materials`).
- Data-map and material files accept Forge `conditions` (disable a built-in file, or load a file only with
  another mod).
- An example datapack in each release (`...-example-datapack.zip`; not active unless installed) and full datapack
  documentation (`docs/DATAPACKS.md`).
- A defined datapack override order for all MineFantasy data: higher datapacks win, then the later resource id;
  competing definitions are reported in the server log (`docs/DATAPACKS.md`).
- **Ponder scenes**: 23 animated scenes explain MineFantasy's stations and processes. Hold W over an item to watch them.
  Ponder 1.0.92 and its library Flywheel 1.0.6 come inside the jar (Forge Jar-in-Jar, both MIT licensed), so no
  extra download is needed. They work next to Create and other mods that bring their own copy. Client setting
  `[compat] ponder` turns the scenes off.

### Changed
- The build uses the JDK 17 in `JAVA_HOME` and no longer points at a machine-specific JDK folder.
- Forge 47.1.32 or newer is required (was: any Forge 47). It is the oldest build with every Forge API the mod
  uses; the jar is tested on 47.1.32, 47.3.0 and 47.4.32.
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
