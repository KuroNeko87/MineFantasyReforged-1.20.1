# Ponder integration

Status: **not supported**. Deferred since 2026-12-02; nothing ships and MineFantasy declares no Ponder dependency.

The deferral assumed that Ponder for 1.20.1 only exists inside Create 6. That is not the case: Ponder is a standalone
MIT-licensed library mod (it needs Flywheel on the client, not Create). The R1 investigation, with the integration
options, the client and dedicated-server behaviour and a proposed scene coverage matrix, is in
[`../docs/audits/PONDER_FEASIBILITY.md`](../docs/audits/PONDER_FEASIBILITY.md). Implementation waits for the
maintainer's decision.

The unused client `[compat] ponder` switch and the optional `ponder` entry in `mods.toml` were removed in R1 so that
nothing suggests support before it exists.

A Patchouli book was considered as a replacement and not taken up: MineFantasy's research book already explains its
crafting in game.
