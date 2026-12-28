# Final integration audit

Status: I8, 2026-12-02; Ponder rows updated after RP (2026-12-28). Re-run `python3 tools/audit_integration.py` after any
change. Release verification of every integration: `docs/TEST_MATRIX.md`.

## Outcome

| Mod | Level | Status | Tested in game (17) |
|---|---|---|---|
| JEI | native (plugin, 15 categories) | done (I2) | yes, user, dev client |
| Farmer's Delight | native (tags, knife actions, optional progression) | done (I3) | yes, user, dev client |
| Legendary Survival Overhaul | data (LSO formats) + forge heat blockstate | done (I4) | started, no crash; values not tuned in play |
| Better Combat | data (weapon attributes) + once-per-swing guard | done (I5) | yes, user, dev client |
| Epic Fight | none | dropped (one combat mod) | — |
| Ponder | native (scenes), Ponder and Flywheel bundled | done (RP, 2026-12-28) | yes: RP checkpoint run and visual review (08) |

## Requirements from the brief

| Requirement | Result | Evidence |
|---|---|---|
| Every integration optional; MineFantasy runs alone | met | all `mods.toml` entries `mandatory=false` (audit 3); MineFantasy alone started in I1 with `dev_jei=false` |
| JEI never required | met | API `compileOnly`; plugin reached only by JEI (audit 2) |
| No bundled third-party jars | met, one approved exception | only `compileOnly`/dev `runtimeOnly` (audit 4); since RP Ponder and Flywheel travel inside the jar as separate nested jars with their licences (D-R2-07) |
| Foreign classes isolated in `compat.<mod>` | met | audit 1; FD and LSO need no foreign classes at all |
| Integration data inert without its mod | met | audit 7 and 9; other mods' data folders are ignored without them |
| No silent recipe removal | met | only FD's 5 recipes, only with the off-by-default option, documented |
| Progression kept | met, one accepted exception | 09 (bread roll counts as bread) |
| Config switches | met | `[compat]` common: farmersDelight, farmersDelightProgression, betterCombat; client: jei, jeiHideLockedRecipes, jeiRecipeTransfer, ponder (since RP) |
| No fabricated test results | met | 17 lists only the user's runs |
| Git checkpoints | met | user commits per milestone (I3, I5 confirmed) |
| Documentation 00-19 | met | this folder; 08 and 15 document the Ponder scenes (RP) |

## Found in this audit

- Fixed: `scale_leather` armour had no LSO insulation (09).
- Corrected earlier: Better Combat's fallback doesn't reach crafting tools (07); the forge already had a lit state
  (roadmap, I4).
- Accepted: MineFantasy's `*_axe` and `*_scythe` digging tools take Better Combat's guessed axe/scythe (07).

## Not verified (needs Minecraft)

- LSO values in play (are forges too hot, armour too warm).
- Better Combat ranges by feel, dual wield with the off-hand penalty, sweep stamina in numbers.
- JEI click-area positions on the anvil, carpenter and kitchen bench screens.
- A dedicated server with all four mods (R8: release-jar servers V5, `docs/TEST_MATRIX.md`).
- KubeJS / CraftTweaker with MineFantasy recipe types.

## Left for later

- Ponder (I7): done in milestone RP (08).
- M9: advancements, Metallurgy materials, repair kits, remaining config, sounds.
