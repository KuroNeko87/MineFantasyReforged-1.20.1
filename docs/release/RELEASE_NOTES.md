# MineFantasy Reforged 1.20.1-1.0.0-rc.1 (release notes draft)

The first release candidate of the unofficial port of MineFantasy Reforged (1.12.2, version 0.3.9) to Minecraft 1.20.1
Forge. It is published for testing before the first stable release. **Back up your worlds**; 1.12.2 worlds cannot be
converted. This port is not made, endorsed or supported by TeamMFR.

## Installation
- Minecraft 1.20.1 and Forge 47.1.32 or newer, on Java 17. It is built with Forge 47.3.0 and tested on 47.1.32, 47.3.0 and 47.4.32.
- Put `minefantasyreforged-1.20.1-1.0.0-rc.1.jar` into the `mods` folder of the client and of the server.
- No other mod is required. The optional integrations (JEI, Farmer's Delight, Legendary Survival Overhaul, Better
  Combat) switch on when those mods are installed. See the README.

## Files

| File | What it is |
|---|---|
| `minefantasyreforged-1.20.1-1.0.0-rc.1.jar` | the mod, with Ponder and Flywheel inside |
| `minefantasyreforged-1.20.1-1.0.0-rc.1-sources.jar` | its source code (GPL-3.0) |
| `minefantasyreforged-1.20.1-1.0.0-rc.1-example-datapack.zip` | an example datapack. It is not active unless you install it (`docs/DATAPACKS.md`) |
| `SHA256SUMS`, `SHA512SUMS` | checksums of the files above |

SHA-256 of the jar: `1b037d4c5d18d9d229890ed803e0790b7d9b7aef31767772f3299106fdc886be`.

This candidate passed the full verification run 20261228-121008 (build, GameTests, dedicated servers, clients, datapacks, reproducible artifacts), the Forge 47.1.32 and 47.4.32 server checks, and a manual check in a clean client.

## Bundled libraries
The jar carries two libraries as separate nested jars through Forge's Jar-in-Jar. They are unmodified and not merged
into MineFantasy's code. They show MineFantasy's 23 Ponder scenes (hold W over an item).

| Library | Bundled | Accepted when another mod brings its own | Licence |
|---|---|---|---|
| [Ponder](https://github.com/Creators-of-Create/Ponder) | 1.0.92 | `[1.0.65,2.0)` | MIT, Copyright (c) 2022 The Create Team |
| [Flywheel](https://github.com/Engine-Room/Flywheel) | 1.0.6 | `[1.0.0,2.0)` | MIT, Copyright (c) 2021-2024 Jozufozu |

The licence texts are in the jar's `META-INF/licenses/` and in the repository's `licenses/`; see also `NOTICE.txt`.
When another mod brings its own copy, Forge loads one copy that every mod's range allows.

## Ponder compatibility
Results of verification run 20261228-010800:

| Configuration | Result |
|---|---|
| MineFantasy alone, client and dedicated server | scenes registered and played; servers load the bundled Ponder 1.0.92 |
| MineFantasy + Create 6.0.8 | one Ponder (MineFantasy's 1.0.92) and one Flywheel (Create's 1.0.5); no errors; scenes of both mods shown (manual check) |
| MineFantasy + JEI | recipes and scenes both work (manual check) |
| Client setting `[compat] ponder = false` | no MineFantasy scenes; nothing else changes |
| Build without the bundled libraries (`-Pbundle_ponder=false`, not published) | runs without Ponder on client and server |
| Mekanism: Ponders 1.0.4, Overgeared: Ponder 1.0.0 | their Ponder and Flywheel ranges overlap with MineFantasy's (read from their jars); not run together |

## What's new since 1.0.0-beta.1
See `CHANGELOG.md`. The main changes:
- Ponder scenes.
- Datapack data maps and materials, Forge conditions, and a defined override order.
- Server-authoritative materials and armour weights.
- Fixes to skill XP, dodge stamina, off-hand sync and salvaging.
- The Forge requirement is now 47.1.32 or newer.

## Known limitations
- Epic Fight is not supported. What happens if it is installed: `integration/06_EPIC_FIGHT_INTEGRATION.md`.
- Integrations with mods that are not on 1.20.1 (Thaumcraft, Astral Sorcery, ...) are not ported.
- Some 1.12.2 behaviour differs on purpose or by necessity: see `PORTING.md`.
