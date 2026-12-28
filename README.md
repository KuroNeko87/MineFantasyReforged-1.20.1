# MineFantasy Reforged: unofficial 1.20.1 port

A port of [MineFantasy Reforged](https://github.com/TeamMFR/MineFantasyReforged) (Minecraft 1.12.2, version 0.3.9) to
**Minecraft 1.20.1 Forge**. MineFantasy Reforged is a medieval-fantasy soft total conversion about blacksmithing and
medieval combat: research, heated metal and the anvil, carpentry, cooking, armour by weight and construction, injuries,
stamina, dragons and minotaurs.

**This port is not made, endorsed or supported by TeamMFR.** Please report problems with it here, not to TeamMFR.

Status: `1.20.1-1.0.0`, the first stable release of the port. Back up your worlds before adding it to an existing one.

## Installation
- Minecraft 1.20.1, Forge 47.1.32 or newer (built with 47.3.0; tested on 47.1.32, 47.3.0 and 47.4.32), Java 17.
- Download the jar from the [Releases](https://github.com/KuroNeko87/MineFantasyReforged-1.20.1/releases) page and put
  it into the `mods` folder of the client **and** of the server. Each release includes `SHA256SUMS` and `SHA512SUMS`
  files to check the download.
- No other mod is required. Ponder and its library Flywheel, which show the in-game scenes, come inside the jar.

## Optional integrations
Each one activates only when its mod is installed; details and limitations are in [integration/](integration/).

| Mod | Support |
|---|---|
| JEI | recipe categories for MineFantasy's stations (client) |
| Farmer's Delight | knives, food tags, optional progression enforcement (off by default) |
| Legendary Survival Overhaul | temperature data for MineFantasy blocks, armour and food |
| Better Combat | weapon animations and ranges for MineFantasy weapons |
| Epic Fight | **not supported** (what happens if it is installed: [integration/06](integration/06_EPIC_FIGHT_INTEGRATION.md)) |
| Ponder | built in: 23 animated scenes for MineFantasy's stations and processes. Hold W over an item to watch them. Ponder comes inside MineFantasy's jar, so nothing extra is needed, and it works next to Create and other Ponder mods. Client setting `[compat] ponder` ([integration/08](integration/08_PONDER_INTEGRATION.md)) |

Known limitations of the port and its integrations: [integration/18](integration/18_KNOWN_LIMITATIONS.md).

## Datapacks
Recipes, smithing data, armour weights, crafting tools, damage types and materials can all be added, changed or
disabled with datapacks: [docs/DATAPACKS.md](docs/DATAPACKS.md). Each release includes an example datapack
(`...-example-datapack.zip`), which is not active unless you install it.

## Reporting problems
Please report problems with this port in this repository's [issues](https://github.com/KuroNeko87/MineFantasyReforged-1.20.1/issues),
not to TeamMFR. How to report and how to build and test: [CONTRIBUTING.md](CONTRIBUTING.md); security problems:
[SECURITY.md](SECURITY.md).

## Credits
- MineFantasy and MineFantasy 2 by AnonymousProductions.
- MineFantasy Reforged (1.12.2) by ThatPolishKid99, WinDanesz and TeamMFR, with credits to AnonymousProductions, Sirse,
  P3pp3rF1y, Electroblob and Fuzss.
- Metallurgy material stats by thepigemperor2.
- 1.20.1 port by KuroNeko87.

Textures, sounds, translations, recipe data and design are the original MineFantasy Reforged team's. The Java code was
rewritten for 1.20.1 from the original's code. Details in [NOTICE.txt](NOTICE.txt).

Development of this unofficial port was assisted by Claude AI.

## License
GNU General Public License v3.0 only, like the original ([LICENSE](LICENSE)). If you share a built jar, share this
source with it (or a link to it).

The release jar includes two libraries as separate nested jars (Forge Jar-in-Jar), each under its own MIT License:
[Ponder](https://github.com/Creators-of-Create/Ponder) (Copyright (c) 2022 The Create Team) and
[Flywheel](https://github.com/Engine-Room/Flywheel) (Copyright (c) 2021-2024 Jozufozu). Their licence texts are in
[licenses/](licenses/) and in the jar's `META-INF/licenses/`; see [NOTICE.txt](NOTICE.txt).

## Building
JDK 17. Gradle uses the JDK in `JAVA_HOME` (no other JDK is detected or downloaded), so point `JAVA_HOME` at a JDK 17
first. `gradlew build` puts the jar in `build/libs/`; `gradlew runClient` starts a development client.

Assets and data are generated from a 1.12.2 checkout: `python tools/convert_assets.py <path to the 1.12.2 source>`,
then `python tools/check_assets.py` and `python tools/audit_integration.py`. `PORTING.md` documents every porting
decision, `CHANGELOG.md` the releases, `integration/` the optional mod support and `docs/` the project records
(status, decisions, issues, tests and audits).
