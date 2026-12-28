# R7 audit: release candidate 1.20.1-1.0.0-rc.1

Status: **prepared, awaiting the release-candidate run** (§4).

## 1. Version and file names (D-R1-04, R1-05)
- `mod_version` is `1.20.1-1.0.0-rc.1`. `archivesName` is the mod id, so the jar is
  `minefantasyreforged-1.20.1-1.0.0-rc.1.jar` and does not repeat the Minecraft version.
- The sources jar, the example datapack zip and the checksum files follow the same scheme.
- Further candidates count up (`rc.2`, ...). The final release is `1.20.1-1.0.0` (R9, needs approval).

## 2. Forge range (R1-04, D-R4-04, D-R4-11)
The lower bound is the highest of three values (D-R4-04).

**The oldest Forge build with every Forge API MineFantasy uses.** `tools/forge_floor.py` reads the compiled main classes
and collects every reference to a `net/minecraftforge/` class, method or field: 389 in all. It checks them against the
API jars Forge publishes for each build (universal, fmlcore, javafmllanguage, fmlloader).
- 21 references are left out. They name the shared libraries (eventbus `IEventBus`, forgespi `IModFile`, `Dist`), or
  are inherited methods (`Event.setCanceled`, `Slot` members of `SlotItemHandler`). Their APIs did not change within
  Forge 47.
- Results:
  - 47.0.0 to 47.1.30: three missing, `PlayerInteractEvent.LeftClickBlock.Action` (its class, `START` and `getAction()`). `BenchClickEvents` uses it.
  - 47.1.32: everything present. 47.1.31 was never published.
  - Every later build checked has everything: 47.1.33 to 47.1.47, 47.2.0, 47.2.1, 47.2.17, 47.2.36, 47.3.10, 47.3.39, 47.4.0, 47.4.10, 47.4.20 and 47.4.30, plus 47.4.32, the newest at the time of writing.

**The dependencies.** All of them accept any Forge 47, so none raises the floor:

| Dependency | Forge range it declares |
|---|---|
| Ponder 1.0.92 | `[47,)` |
| Flywheel 1.0.6 | `[47.0.0,)` |
| JEI 15.20.0.130 (compile-only API, optional) | `[47.0,)` |

The same API check, run on the bundled Ponder and Flywheel jars and on the harness, finds nothing missing on 47.1.32.

**The floor is therefore 47.1.32**, and `forge_version_range` is `[47.1.32,)`. The range has no upper bound: Forge 47 is the
only Forge line for Minecraft 1.20.1, and `minecraft_version_range` limits the game version.

**Verification at run time (D-R4-11).** The release-candidate run tests the production jar with the bundled Ponder and
Flywheel on these servers:
- Forge 47.3.0: V3, V10 and the P checks.
- Forge 47.1.32 and 47.4.32: `R-forge-*`, the server A setup with the harness mod and no client.
- Forge 47.1.30: just below the floor, so Forge must refuse the jar with its dependency check.

The range goes into `mods.toml` in this same candidate. Nothing is published before that run passes, which is what
D-R4-04 ("mods.toml changes only after those runs") protects (D-R7-01).

## 3. Bloomery under open sky (RC item, D-R4-21)
The GameTest world gives its test positions no sky light, so the bloomery's sky rule had never been run. Server A of
the verification run now tests it in its ordinary overworld (`HarnessBloomery`, result `R-bloomery`, also counted in
V10). High above spawn, three bloomeries hold raw iron, one coal and the Iron Smithing research:
- the one under open sky must light and hold a bloom after 15 seconds;
- the one with a stone block above must refuse to light;
- the one covered one second after lighting must go out without a bloom.

The first candidate run (20261228-095104) failed this check while everything else passed (RC-01). The bloomery under
open sky lit but had no bloom. The probe starts before any player joins, and Minecraft stops ticking block entities in
a level that has had no players and no forced chunks for 300 ticks. The bloomery needs 300 ticks of burning from
tick 40, so it stopped at about tick 300. The probe now forces its chunks while it runs and releases them afterwards.
The mod itself is unchanged.

## 4. The release-candidate run
```
powershell -ExecutionPolicy Bypass -File tools\verify\verify-mfr.ps1 -AcceptMinecraftEula -ExtraForgeVersions 47.1.30,47.1.32,47.4.32
```
Everything must pass: the full suite (V0 to S-boundary, with the P checks and R-bloomery) and the four R-forge checks.
After the run come the steps below.

**The short manual production-client check (CS-install, client half).** The server half is V3: the jar on servers
installed with the official Forge installer.
- Use a clean instance (Forge 47.3.0) with only the candidate jar from `build/release` of the run.
- Create a new survival world and open the research book.
- Place and light a stone forge, open the Ponder scene of the forge, and look at an anvil recipe in JEI if it is installed.
- Leave and re-enter the world.

**The candidate files.** They are archived from the run's `build/release`: the jar, the sources jar, the example datapack
zip and both checksum files. Publishing them needs the maintainer's approval.

## 5. Results (R7 closed, D-R7-02)
- Run 20261228-095104 (commit c70f1ad2df): everything passed except `R-bloomery` and V10 (one failure, RC-01, a harness defect). `R-forge-47.1.30` refused as required; `R-forge-47.1.32` and `R-forge-47.4.32` started cleanly with Ponder 1.0.92 and Flywheel 1.0.6.
- Run 20261228-121008 (commit 5d24fd8b07, harness fix only): every check passed, V10 48 checks with no server exceptions, `R-bloomery` passed, R-repro byte-identical. The Forge-range checks were not repeated: the fix touches only server A's probe, which they do not run.
- Manual client check (CS-install, 2026-12-28): clean Forge 47.3.0 instance with only the candidate jar; new world, research book, stone forge lit, its Ponder scene, rejoin: all passed.

Correction (R8, 2026-12-28): the release checklist's line "every mandatory acceptance criterion of R0 met" was ticked
at closure in error. Criteria 4 and 5 (optional mods) were not yet verified; R8 adds those checks (R8-01, D-R8-01).

SHA-256 of the candidate files (run 20261228-121008):
```
1b037d4c5d18d9d229890ed803e0790b7d9b7aef31767772f3299106fdc886be  minefantasyreforged-1.20.1-1.0.0-rc.1.jar
5a6b5d2e1428125412b63dba29316dfb55ac0941687c4a5503410211ecddfe55  minefantasyreforged-1.20.1-1.0.0-rc.1-sources.jar
3ad35d4d85e02770ad61d9d23b7e8c3309a7ab0cd86d41bf18abe29ccc9d99f8  minefantasyreforged-1.20.1-1.0.0-rc.1-example-datapack.zip
```
