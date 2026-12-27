# Legendary Survival Overhaul integration

Status: I4 built; a dev client started without a crash (2026-12-02, see 17); the values are not yet checked in play.
Release verification: docs/TEST_MATRIX.md

Checked against Legendary Survival Overhaul `1.20.1` @ `165960e` (2.4.7). Everything is LSO's own datapack
format, shipped in MineFantasy's jar under `data/minefantasyreforged/legendarysurvivaloverhaul/`. LSO only reads
files whose namespace mod is loaded, and without LSO nobody reads them. There is no Java dependency and no config
switch: override any file with a datapack at the same path to change it.

## Heat sources (only while working)

LSO's own scale for reference: lit furnace 6, campfire 10, fire 7, lava 12.5.

| Block | State used | Temperature |
|---|---|---|
| forge_stone, forge_metal | new `heat` blockstate: 0 out, 1 lit and under 500°, 2 under 1500°, 3 hotter | 0 / 3 / 6 / 9 |
| furnace_heater (big furnace) | `burning` | 6 |
| furnace_stone (big furnace top) | `burning` | 4 |
| blast_heater | `burning` | 8 |
| blast_chamber | `burning` | 4 |
| firepit | `burning` | 7.5 |
| crucibles (all five) | `active` | 3 (the forge, lava or fire under them counts on its own) |

The forge already had a `lit` state (decision D8 assumed it didn't); the new `heat` state lets a smouldering forge
feel different from a roaring one. It changes at most once a second while the temperature crosses a step and
isn't used by MineFantasy's models. No block scanning of our own: LSO's block modifier does that.

Not covered: the bloomery (no lit state; its heat is short), stove and oven (they take heat from the block under
them, which already counts), the anvil's `lit` (it means hot metal on it, not fire).

## Armour (by construction, not by metal)

Values per chestplate, scaled like LSO's vanilla entries (helmet and leggings 2/3, boots 1/3). LSO's vanilla scale:
leather chestplate cold 1.5, iron chestplate heat 1.0.

| Design (items) | Cold resistance | Heat resistance | Why |
|---|---|---|---|
| hide | 2.0 | 0 | untanned hide with fur |
| rough / strong / studded leather | 1.5 | 0 | as vanilla leather |
| padded | 2.0 | 0 | quilted gambeson, the warmest layer |
| chain (standard, ornate, dragonforged) | 0.5 | 0.25 | mail over padding |
| scale | 0.5 | 0.5 | |
| splint | 0.5 | 0.75 | |
| plate (field plate) | 0.5 | 1.0 | as vanilla iron: shields radiant heat |
| leather apron | 0 | 1.0 | the smith's apron, which MineFantasy already lets stop forge burns |

Material makes no difference (steel plate and bronze plate are the same here): LSO's item data is per item, and
MineFantasy's material lives in NBT. Cogwork armour is left out (a powered frame).

## Food and drink

| Item | Thirst | Temperature |
|---|---|---|
| stew | hydration 4, saturation 2 | warming, level 2 for 2 minutes |
| oats (porridge) | — | warming, level 1 for 1 minute |
| jug of water | hydration 3, 75% chance of Thirst (unboiled, like a water bottle) | — |
| jug of milk | hydration 5 | — |
| berries / juicy berries | hydration 2 / 3 | — |

No thirst or nutrition system of our own.

## Hot items (decision D9)

MineFantasy already burns players holding hot metal (`hotBurn`). Hot items get no LSO entry, so there is one
penalty for one event. The forge's environmental heat is separate and intended.

## Body damage

LSO picks body parts by damage message id. Entries for MineFantasy's area damage: bombs and the four dragon
breaths hit everywhere, the dragon's stomp the legs and feet. Minotaur and other melee hits use LSO's own hit
location from the attacker's position.
