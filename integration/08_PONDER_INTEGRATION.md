# Ponder integration

Status: **supported** (milestone RP closed 2026-12-28, D-RP-03). MineFantasy has a native integration, with Ponder
1.0.92 and its runtime dependency Flywheel 1.0.6 bundled through Forge's Jar-in-Jar (D-R2-01, D-R2-07, D-RP-01). There
are 23 scenes (`15_PONDER_COVERAGE_MATRIX.md`). It is verified by the RP checkpoint run 20261228-010800 and the
maintainer's visual review (`docs/audits/RP_AUDIT.md`, `docs/audits/RP_VISUAL_REVIEW.md`).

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
