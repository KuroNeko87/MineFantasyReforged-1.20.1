# Ponder integration

Status: deferred (2026-12-02). Not started; nothing ships.

Ponder for 1.20.1 is normally only available inside Create 6 (it needs Flywheel on the client), and the pack this port
is built for has no Create yet. The plan stands for when it does (roadmap 6.4, decision D3): scenes register only
when `ponder` is loaded, it is never bundled, and the `mods.toml` entry stays optional. The client `[compat] ponder`
switch exists already and does nothing until then.

A Patchouli book was considered as a replacement and not taken up: MineFantasy's research book already explains its
crafting in game.
