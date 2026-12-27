# Issue register

Every open finding of the release-preparation phase, with its source. Classes: **defect** (confirmed implementation
defect) · **test** (test defect) · **env** (environmental) · **defensive** (defensive improvement) · **limitation**
(known limitation) · **claim** (documented behaviour not yet backed by a test) · **hygiene** (repository, build or
documentation). Severity: High / Medium / Low / Info. Status: open · fixed (milestone) · accepted (documented
limitation) · planned (milestone).

Findings MFR-001…023 of the post-port audit were fixed in M8c–M8e (`PORTING.md`); MFR-024…028 were revalidated in R1
against the current source.

| ID | Class | Severity | Finding | Status |
|---|---|---|---|---|
| R0-01 | hygiene | High | Public history: all 18 commits name the maintainer's personal name, 17 a personal e-mail. | fixed (R1, 2026-12-27): history consolidated into one commit by KuroNeko87 (noreply) and pushed after approval; backup kept privately. The old commits were then removed from GitHub as well (R1-08) |
| R0-02 | hygiene | High | `gradle.properties` hard-coded a JDK path of the old workspace (= MFR-027). | fixed (R1, D-R1-09) |
| R0-03 | test | Medium | No automated tests (no GameTests, no harness). | planned (R4) |
| R0-04 | hygiene | Medium | Machine paths in public documents (roadmap, post-port audit, integration overview). | fixed (R1) |
| R0-05 | hygiene | Low | Compiled Python caches (`tools/__pycache__`) committed. | fixed (R1; ignored) |
| R0-06 | hygiene | Low | AI-assistance acknowledgement worded differently and also in NOTICE. | fixed (R1, D-R1-03) |
| R0-07 | hygiene | Low | No repository-local commit identity. | fixed by the R1 preparation script (repository config only) |
| R0-08 | hygiene | Info | Post-port audit items left open. | revalidated: rows MFR-024…028 |
| R0-09 | hygiene | Info | No local maintainer rules, exclude entries or commit-message workflow. | fixed (R1) |
| R0-10 | — | Info | Epic Fight and Ponder decisions. | decided: D-R1-01, D-R1-08 |
| MFR-024 | defensive | Low | `PlayerData.get` returns a new, unattached `PlayerData` when the capability is missing, and the provider never invalidates its `LazyOptional`. Revalidated: unchanged (`knowledge/PlayerData.java`). | revalidated in R3; fix planned R5 (invalidate on capability invalidation, log the fallback once); GameTest in R4 |
| MFR-025 | limitation | Medium | Material definitions are read on each side from the jar and the config folder (`config/minefantasyreforged/custom/materials`, `materials.disabled`), not synced from the server and not datapack-driven. A client with different files shows wrong tints and tooltip stats; server behaviour is correct. Revalidated: no material packet among the 8 packets. | planned R5 (D-R4-03): materials as datapack data, synced to clients on login and `/reload`, built-in set restored on disconnect |
| MFR-026 | hygiene | Info | `PORTING.md` showed stale "written, needs a build" statuses; design text about Mixins. Revalidated: the Mixin text was already corrected; statuses fixed in R1. | fixed (R1) |
| MFR-027 | hygiene | Info | = R0-02. | fixed (R1) |
| MFR-028 | hygiene | Info | `SmokeEntity` promised gas masks; `src/test` empty. Revalidated: the comment is gone; tests → R0-03. | fixed (comment); tests planned (R4) |
| R1-01 | claim | Medium | Integration behaviour documented but never run: connected framed glass with Athena or CTM (`PORTING.md`, `CHANGELOG.md`), Legendary Survival Overhaul values in play, KubeJS/CraftTweaker recipe JSON ("should work"), a dedicated server with every optional mod. | planned: R4 (boot and data checks), R6 (scripting via datapack JSON), otherwise documented as untested |
| R1-02 | claim | Medium | Ponder looked supported while deferred: client `[compat] ponder` switch, optional `mods.toml` entry, docs saying Ponder exists only inside Create. | fixed (R1, D-R1-08) |
| R1-03 | hygiene | Low | Integration overview listed a common `epicFight` switch that does not exist; integration docs showed stale "needs a build" statuses. | fixed (R1) |
| R1-04 | claim | Low | `mods.toml` accepts Forge `[47,)` while the mod is built and tested only on 47.3.0; earlier 47.x builds are unverified. README now says 47.3.0 or newer. | open (D-R4-04): lower bound from the Forge APIs used and the dependencies' minimums; verified at release on the minimum, 47.3.0 and a newer 47.x |
| R1-05 | hygiene | Low | With the D-R1-04 version scheme the jar name would repeat the Minecraft version (`archivesName` contains it). | planned (R7) |
| R1-06 | claim | Medium | Dedicated server never started with the port (POST_PORT_AUDIT §11, integration/17). | planned (R4: V3, V5) |
| R1-08 | hygiene | Medium | After the force push GitHub still answers requests for the old commit hashes (unreferenced commits stay cached until GitHub support removes them). | fixed (2026-12-27): the empty repository (no forks, stars, issues or releases) was deleted and recreated, then the consolidated history pushed; GitHub no longer serves the old commit hashes |
| R2-01 | limitation | High | **No practical standalone Ponder for players.** Official Ponder has no GitHub releases and no official CurseForge or Modrinth project; it reaches players only inside Create or inside mods that embed it. Flywheel's standalone Modrinth project ("Flywheel (Legacy)") stops at 1.19.2; Flywheel 1.0 for 1.20.1 also ships inside Create. "Create Ponder [Frozen]" is an unrelated fork, incompatible with Create. Without bundling, MineFantasy's scenes appear only where Create (or a Ponder-embedding mod) is installed. | resolved by decision D-R2-07: Ponder and Flywheel are bundled through Jar-in-Jar (milestone RP) |
| R2-03 | test | Medium | `verifyReleaseJar` flagged `getRecipeManager` as an unremapped Minecraft name; the reference is JEI's API method, which keeps its name. | fixed (R2, D-R2-08) |
| R2-04 | defensive | Medium | Bundled Ponder/Flywheel coexistence: Forge's Jar-in-Jar picks one version within every embedding mod's range and fails at start-up when the ranges do not intersect; Create declares Ponder `[0.8,)` and Flywheel `[1.0.0,2.0)` in its `mods.toml`, but the ranges inside its jar-in-jar metadata, and those of Overgeared: Ponder, are not yet read. | open → RP (read the embedded metadata of Create 6.0.x, Mekanism: Ponders and Overgeared: Ponder on the device; set MineFantasy's ranges to the verified API range) |
| R2-02 | test | Low | `audit/inventory/parity_registry.csv` covers only literal 1.12.2 registry names (items and blocks generated from materials in loops are not listed, and some constructor arguments are picked up as names). | fixed (R3): names now come from the 1.12.2 assets (all 742, generated ones included); every unmatched row classified in `audit/inventory/parity_review.csv`, 0 open |
| R3-01 | limitation | Medium | 1.12.2 `Item_Registry` extension points (other mods' items as crafting tools; damage-type ratios for other weapons and projectiles; hoe values; stone-pick overrides) have no port equivalent; only armour weights and food stats do. | planned R5: data maps `crafter_tools` and `damage_ratios` (no default files, no behaviour change); hoe values and stone-pick overrides covered by vanilla tiers and tags (documented) |
| R3-02 | defect | Low | Flint and steel cannot be salvaged (two conditioned 1.12.2 salvage recipes skipped by the converter). | planned R5: two recipes with the `minefantasyreforged:config` condition |
| R3-03 | defect | Low | Armour weights are not synced: dedicated-server clients show no weight class for vanilla and other mods' armour. Server-side movement and stamina are correct. | planned R5: sync on datapack sync |
| R3-04 | defensive | Low | Saved arrows turn off silently if the reflective `getPickupItem` lookup fails. | planned R5: log once |
| R4-01 | defect (parity) | Medium | Skill XP: 1.12.2 `Skill.addXP` gains or loses at most one level per call (surplus XP stays in the bar) and ignores XP at the maximum level; the port carries over as many levels as the XP covers and lets negative XP lower a level-100 skill. Total progression is the same over time; a single large grant (skill books, high-XP crafts) levels faster in the port. Found while writing the skill GameTests (`r5_addXpOneLevelPerCall`). | open → R5 (restore the 1.12.2 rule; see R4_AUDIT §3) |
| R4-02 | defensive | Low | `SmithingData.SyncPacket.handle` replaces the client's lists on the network thread, not the client thread. | planned R5 (with the material sync) |
| R1-07 | limitation | Info | Recipe data and data maps (`armour_weights`, `blast_fuels`, `carbon`, `forge_fuels`, `heatables`, `random_drops`) are datapack-driven; materials are not (MFR-025). The datapack documentation must state which is which. | planned (R6) |
