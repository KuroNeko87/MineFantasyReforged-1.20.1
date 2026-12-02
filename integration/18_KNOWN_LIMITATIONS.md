# Known limitations

Status: grows with each milestone

- Ponder for 1.20.1 is normally only available inside Create 6 (it needs Flywheel on the client). MineFantasy's
  scenes appear only when a `ponder` mod is installed; it is never bundled.
- Epic Fight is not supported (I6 dropped): no MineFantasy data for it; what happens if it is installed is in 06.
- JEI: no move-items button for the anvil (its metal must be hot). Recipe click areas only on the anvil, carpenter
  and kitchen bench screens, and their positions are estimates until checked in game.
- JEI: "tier" research (the smelting research of whichever metal is used) can't be checked before the metal is
  chosen, so those recipes are never hidden or marked locked.
- Farmer's Delight progression: after `/reload`, a client may keep showing the old FD crafting-table recipe until it
  rejoins (the server already refuses it). Forge has no recipe-removal API, so the removal uses the vanilla
  `RecipeManager.replaceRecipes`.
- Farmer's Delight tags can't follow the config switch (Forge tags have no conditions in 1.20.1).
- Legendary Survival Overhaul: armour insulation follows the design, not the metal (LSO's item data is per item).
  The bloomery gives no heat (it has no lit state).
- Better Combat: ranges are MineFantasy reach squeezed into Better Combat's scale (2.5 + half the reach bonus), a
  judgement call; tune with a datapack. MineFantasy's `*_axe` and `*_scythe` digging tools take Better Combat's
  axe/scythe guesses.
- Better Combat dual wield: MineFantasy's off-hand penalty applies per main-hand swing, not per off-hand swing.
