# Contributing

Thank you for helping with the unofficial 1.20.1 port of MineFantasy Reforged. This port is not made or supported by
TeamMFR: please report problems with it here, not to TeamMFR.

## Reporting a problem
Open an issue with the bug report form. Include:
- the MineFantasy Reforged version (the jar name), the Forge version, and singleplayer or dedicated server;
- the other mods installed, or a link to the modpack;
- what you did, what happened and what you expected;
- `logs/latest.log` (and a crash report if there is one) as a link to a paste site or an attached file.

A difference from MineFantasy Reforged 1.12.2 is welcome too (the "Difference from 1.12.2" form). Many differences
are deliberate and listed in [PORTING.md](PORTING.md), and known limitations are in
[integration/18_KNOWN_LIMITATIONS.md](integration/18_KNOWN_LIMITATIONS.md); please check those first.

Security problems: see [SECURITY.md](SECURITY.md) instead of opening a public issue.

## Building and testing
- JDK 17. Gradle uses the JDK in `JAVA_HOME` and does not detect or download another one.
- `gradlew build` builds the jar into `build/libs/` and runs the build checks: release jar contents
  (`verifyReleaseJar`), licence headers (`licenseHeaderCheck`) and the Ponder API floor (`checkPonderApiFloor`).
- `gradlew runClient` starts a development client with JEI, Farmer's Delight, Legendary Survival Overhaul and Better
  Combat (versions in `gradle.properties`, `dev_*`; leave one empty to start without it).
- `gradlew runGameTestServer` runs the GameTests in `src/gametest` and exits with the number of failed tests.
- Data checks (Python 3): `python tools/check_assets.py`, `python tools/audit_integration.py` and
  `python tools/preflight.py`; after a change to registrations, `python tools/inventory.py` and commit
  `audit/inventory/port.csv`.
- `gradlew releaseArtifacts` builds the release files (jar, sources jar, example datapack, checksums) into
  `build/release/`. Releases are built and verified by the maintainer with `tools/verify/verify-mfr.ps1` (Windows),
  which also starts dedicated servers and a scripted client.

## Code
- Every Java source file starts with the attribution header (see any file in `src/main/java`); `licenseHeaderCheck`
  enforces it.
- Classes of another mod are only named in `minefantasy.mfr.compat.<mod>`, and only reached once
  `Compat.Mod.<MOD>.isActive()` says so; `tools/audit_classes.py` checks the compiled classes. Every integration must
  keep MineFantasy working without that mod.
- Recipes and data are datapack formats documented in [docs/DATAPACKS.md](docs/DATAPACKS.md). A change to a format
  needs that document, the example datapack in `examples/datapack` and the checks in `tools/preflight.py` updated
  with it.
- Gameplay should match MineFantasy Reforged 1.12.2 (version 0.3.9) unless a difference is documented in
  `PORTING.md`. Tests that check a 1.12.2 rule name the 1.12.2 class they follow.

## Licence
MineFantasy Reforged is licensed under the GNU General Public License v3.0 only ([LICENSE](LICENSE)). By
contributing you agree that your contribution is licensed under the same terms. Textures, sounds and translations
come from the original MineFantasy Reforged; see [NOTICE.txt](NOTICE.txt).
