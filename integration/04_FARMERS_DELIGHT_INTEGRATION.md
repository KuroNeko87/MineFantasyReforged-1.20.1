# Farmer's Delight integration

Status: I3 built and checked in a dev client (2026-12-02, see 17). Release verification: docs/TEST_MATRIX.md

Checked against Farmer's Delight `1.20` @ `e854d56` (1.3.4 for MC 1.20.1). MineFantasy uses **no Farmer's Delight
classes**: its knife hooks are a Forge tool action and tag ids, so nothing can fail without it.

## 1. Native interoperability (on by default)

### Knives
MineFantasy's `stone_knife`, `standard_knife`, `ornate_knife` and `dragonforged_knife` (no new knife items):

| What | How | Source of the rule in FD |
|---|---|---|
| Cutting board | tag `forge:tools/knives` | `CuttingBoardBlockEntity` accepts that tag; every FD cutting recipe's tool is `knife_dig` or that tag |
| Straw from grass, cake slicing and other knife uses | tag `farmersdelight:tools/knives` | `straw_harvesters` includes it; `ItemUtils.isKnife` checks it |
| Mining FD's knife blocks at tool speed, with drops | `CrafterToolItem` for `farmersdelight:mineable/knife` (switch `farmersDelight`) | FD's own knives use that tag |
| FD's knife tool actions (`knife_dig`, `knife_harvest`) | `CrafterToolItem.canPerformAction` (switch `farmersDelight`) | `KnifeItem.KNIFE_ACTIONS` |

Durability: FD wears the tool itself on the cutting board; knife-block mining wears a MineFantasy knife by 1 per
block. Stats and materials are unchanged.

### Food
Only where the items are the same thing:
- `forge:raw_meat` += raw horse meat, raw wolf chop, raw generic meat (FD: dog food).
- `forge:dough`, `forge:dough/wheat` += MineFantasy dough (FD: raw pasta on the cutting board, dumplings).
- `forge:berries`, `forge:fruits` += berries, juicy berries (FD: 3 recipes; other Delight add-ons use `forge:fruits`).
- `forge:milk` += milk jug (FD cooking pot gives the jug back, as it does buckets and bottles).
- `forge:flour`, `forge:flour/wheat` += flour; `forge:salt`, `forge:dusts/salt` += salt (in their clay pots, which
  come back as the craft remainder). FD doesn't use these, but Delight add-ons and other mods do.
- `forge:cheese` += cheese; `forge:bread` += bread roll (FD: sandwiches, burgers).
Not tagged on purpose: oats (a bowl of porridge, not grain), bread slices (a slice in place of a loaf would halve
FD's bread cost), meat strips/chunks/mince (already processed), sugar and cocoa (pots, no matching FD use).
No metal tags were touched: MineFantasy already tags its own ingots (`forge:ingots/steel` and so on) and turns
bars into vanilla iron and gold ingots 1:1, which is what FD's recipes ask for.

### Looked at and left alone
- FD cutting recipes for MineFantasy food: MineFantasy's knife work happens at the kitchen bench and on placed
  cakes/pies/cheese. A cutting-board shortcut would make the kitchen bench pointless, which the brief rules out.
- MineFantasy kitchen recipes accepting FD ingredients through tags: they use specific items; changing that is a
  MineFantasy balance change, not interoperability. Candidate for later.
- FD's stove and MineFantasy's stove share a name only.

## 2. Optional progression enforcement (off by default)

Common config `[compat] farmersDelightProgression` (default `false`). When on, these FD items are made on the anvil
from **hot** bars, using FD's own shapes with ingots replaced by bars, and FD's crafting-table recipe for the same
item is removed:

| Item | Anvil recipe | Replaces | Research |
|---|---|---|---|
| `farmersdelight:skillet` | ` ##`/` ##`/`/  `: iron bars, brick | `farmersdelight:skillet` | smelt_iron |
| `farmersdelight:stove` | `iii`/`B B`/`BCB`: iron bars, bricks, campfire | `farmersdelight:stove` | smelt_iron |
| `farmersdelight:cooking_pot` | `bSb`/`iWi`/`iii`: bricks, wooden shovel, water bucket, iron bars (the empty bucket stays in the grid) | `farmersdelight:cooking_pot` | smelt_iron |
| `farmersdelight:iron_knife` | iron bar over stick | `farmersdelight:cooking_pot` | `bSb`/`iWi`/`iii`: bricks, wooden shovel, water bucket, iron bars (the empty bucket stays in the grid) | `farmersdelight:cooking_pot` | smelt_iron |
| `farmersdelight:iron_knife` | smelt_iron |
| `farmersdelight:golden_knife` | gold bar over stick | `farmersdelight:golden_knife` | none |

Not included, and why: flint and diamond knives (no metal work), the netherite knife (smithing table upgrade).

How it works: the replacements live at `data/minefantasyreforged/recipes/compat/farmersdelight/<x>.json`, each
conditioned on FD being loaded and the option. After the server starts and after every `/reload`, any loaded
recipe `minefantasyreforged:compat/farmersdelight/<x>` removes `farmersdelight:<x>`. FD's files are never touched;
with the option off nothing of FD changes. Packs can add their own replacement by putting a recipe in that folder.

## 3. Balance and exploits

- No recipe creates food or metal: the tags only let FD accept MineFantasy items it already accepts from vanilla.
- The enforcement recipes cost the same material as FD's (bars convert 1:1 with ingots) plus anvil work and heat.
- Salvage: MineFantasy has no salvage recipes for FD items, so no recycling loop.
