# MineFantasy Reforged: unofficial 1.20.1 port

A port of [MineFantasy Reforged](https://github.com/TeamMFR/MineFantasyReforged) (Minecraft 1.12.2, version 0.3.9) to
Minecraft 1.20.1 and Forge 47. MineFantasy Reforged is a medieval-fantasy soft total conversion about blacksmithing and
medieval combat.

**This port is not made, endorsed or supported by TeamMFR.** Please report problems with it here, not to TeamMFR.

## Credits
- MineFantasy and MineFantasy 2 by AnonymousProductions.
- MineFantasy Reforged (1.12.2) by ThatPolishKid99, WinDanesz and TeamMFR, with credits to AnonymousProductions, Sirse,
  P3pp3rF1y, Electroblob and Fuzss.
- Metallurgy material stats by thepigemperor2.
- 1.20.1 port by KuroNeko87.

The 1.20.1 code was written with AI assistance (Anthropic's Claude), directed and play-tested by KuroNeko87. Textures, sounds
and design are the original MineFantasy Reforged team's.

Textures, sounds, translations and recipe data are the original mod's. The Java code was rewritten for 1.20.1 from the
original's code. Details in [NOTICE.txt](NOTICE.txt).

## License
GNU General Public License v3.0 only, like the original ([LICENSE](LICENSE)). If you share a built jar, share this
source with it (or a link to it).

## Building
Java 17. `gradlew build` puts the jar in `build/libs/`; `gradlew runClient` starts a dev client.
`gradle.properties` points `org.gradle.java.home` at a local JDK: delete that line to use your own.

Assets and data are generated from a 1.12.2 checkout: `python tools/convert_assets.py <path to the 1.12.2 source>`,
then `python tools/check_assets.py` and `python tools/audit_integration.py`. `PORTING.md` documents every decision,
`CHANGELOG.md` the releases, `integration/` the optional mod support.
