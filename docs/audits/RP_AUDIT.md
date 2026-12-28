# RP audit: Ponder, bundled through Jar-in-Jar

Date: 2026-12-27. Status: **RP.1 started.** Architecture and requirements: D-R2-07, D-R2-09,
`PONDER_FEASIBILITY.md` §5 and §7; open finding R2-04 (coexistence ranges).

## RP.1 step 1: libraries
The current builds are not reachable from the offline workspace, so a development-only Gradle task,
`fetchPonderLibs`, downloads them on the maintainer's machine into `build/ponder-libs` (git-ignored, never released):
Ponder-Forge-1.20.1 and flywheel-forge(-api)-1.20.1 (latest 1.0.x from maven.createmod.net), Create 6.0.8 and
Mekanism: Ponders 1.0.4 (Modrinth maven) for their embedded metadata. Overgeared: Ponder is published on CurseForge
only; its ranges are read only if a copy is supplied.

From these jars: the runtime dependency set (their `mods.toml`, nested jars), the jar-in-jar ranges of the embedding
mods (R2-04), the licence files, and the API used by the scenes. Results follow below.
