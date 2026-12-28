# Ponder integration

Status: **not supported yet.** Approved on 2026-12-27 as a native integration inside MineFantasy, with Ponder and its
runtime dependency Flywheel bundled through Forge's Jar-in-Jar (decisions D-R2-01, D-R2-07), implemented in milestone
RP before the first release candidate. In progress: the build bundles Ponder and Flywheel and the first scene exists
(RP.1, `docs/audits/RP_AUDIT.md`). Ponder is listed as supported once the RP checkpoint has passed.

Architecture (decided):
- Every player gets the scenes, without Create or any other mod. Create itself is never bundled or required.
- Ponder and Flywheel travel as separate nested jars (Forge Jar-in-Jar), never merged into MineFantasy's classes. When
  Create or another mod brings its own copy, Forge loads one copy that every mod's range allows (not necessarily the
  newest: with Create 6.0.8 it keeps Create's Flywheel 1.0.5, which works, RP-01).
- Registration through Ponder's own plugin mechanism from client setup; all Ponder code in the client-only package
  `compat.ponder`. Crafting, research, equipment, combat and progression never depend on Ponder.
- A build without the bundled libraries stays possible (`-Pbundle_ponder=false`).
- Licences: Ponder and Flywheel are MIT; their licence texts and notices ship with MineFantasy.

Details, the packaging plan and the scene plan: [`../docs/audits/PONDER_FEASIBILITY.md`](../docs/audits/PONDER_FEASIBILITY.md).
JEI explains what a recipe requires; Ponder will demonstrate how to perform the process.
