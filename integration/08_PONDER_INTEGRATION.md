# Ponder integration

Status: **not supported yet.** Approved on 2026-12-27 as a native, optional integration inside MineFantasy (decision
D-R2-01), implemented in milestone RP before the first release candidate. Nothing ships yet and MineFantasy declares no
Ponder dependency.

Architecture (decided):
- MineFantasy works fully without Ponder, Flywheel or Create; Create never becomes a dependency.
- Compile-only dependency on the official Ponder library; optional runtime dependency entries; registration through
  Ponder's own plugin mechanism from client setup, only when the `ponder` mod is loaded.
- All Ponder code in the client-only package `compat.ponder`; the bytecode boundary check enforces it.
- No Ponder or Flywheel binaries inside MineFantasy; an installed Ponder (standalone, through Create or through another
  mod) is used as it is.

Distribution: there is no official standalone Ponder download for players; Ponder comes with Create or with mods that
embed it (issue R2-01). Details and the scene plan: [`../docs/audits/PONDER_FEASIBILITY.md`](../docs/audits/PONDER_FEASIBILITY.md).
JEI explains what a recipe requires; Ponder will demonstrate how to perform the process.
