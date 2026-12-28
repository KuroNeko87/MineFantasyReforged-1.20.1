# R6 audit: datapack support

Date: 2026-12-27. Status: **closed** (D-R6-02): checkpoint run 20261227-210916 passed every check. Plan:
`R6_PLAN.md`.

## 1. What a datapack can do (per recipe type and data map)
Documented in `docs/DATAPACKS.md`, with the applicability table per recipe type: research, tool and tool tier, station
tier, skill/XP, material-dependent outputs, tags, JEI category. `timber` and `syringe` are dynamic crafting recipes
with nothing to configure (disable only). Nothing was added to make the types uniform.

| Capability | Mechanism | Where shown |
|---|---|---|
| Add | a file in your namespace | example pack: a recipe per configurable type, every data map, a material |
| Override | same resource id (higher pack replaces); or a different id with higher priority / later id for data maps (D-R5-06) | research bench recipe, ornate knife design, charcoal forge fuel (same id); turtle helmet weight, charcoal blast fuel (different id) |
| Remove / disable | same id with `"conditions": [{"type": "forge:false"}]`; recipes natively, data maps and materials since R6 | acacia fence salvage recipe, diamond shards random drop |
| Vanilla and other mods' ingredients | ingredients, item ids; `forge:mod_loaded` for files naming another mod | vanilla items throughout; Farmer's Delight recipe, food stats, knives |
| Forge tags | `#tag` / `{"tag": ...}`; the pack's own tags | plank/slab, ingot, nugget, raw-material and sand tags; `mfr_example:ornate_catalysts` |
| Requirements | research, tool, tool tier, station tier | per recipe |
| Material outputs | `custom_material`, NBT results, `material_type` salvage outputs, the material ingredient | arrowhead recipe from hunks, orichalcum bars |
| Priority and conflicts | D-R5-06, conflict report in the log | see above |
| Reload | `/reload` rebuilds everything | V10 server B |
| Sync | recipes, tags, synced data maps, materials | V10 client checks |
| JEI | reads the client's recipes and synced data | categories per type |

## 2. Code changes
- `DataPrecedence.read` honours top-level `conditions` (Forge's mechanism) for every data map and material file; the
  listeners take the reload's condition context.
- The materials config comment no longer claims client and server must match (MFR-025 made the server's table win).
- `RandomDrops.Entry.matches` public (harness check).

## 3. Example datapack
`examples/datapack/minefantasy_example` (37 files + README), released as `...-example-datapack.zip` with the checksums
(`exampleDatapackZip`, part of `releaseArtifacts`), never part of the mod's resources.

## 4. Verification
- Offline: preflight check D (fields, values, item ids, override targets, optional-mod conditions).
- GameTests `ExamplePackTests` (loaders, round trips, override targets) over the packaged copy.
- V10 on server B with the release zip: server and client after joining and after `/reload`; R-release requires
  the zip and its checksum.

## 5. Checkpoint run 20261227-210916 (HEAD b8ec7e3b8c)
All checks pass. R-release lists the example datapack zip and its checksum; R-repro covers it. V2: 84 of 84,
including `exampleRecipesLoad` (16 recipes parsed and round-tripped, 1 left out by its condition) and
`exampleDataMapsLoad` (18 files, every map). V10: 46 checks, among them the example pack on server B checked on the
server and the client after joining and after `/reload`, with identical example recipe sets on both sides.
