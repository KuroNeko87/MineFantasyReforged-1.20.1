# Epic Fight

Status: **not supported**. I6 was dropped on 2026-12-02: MineFantasy supports one combat mod, Better Combat (see 07).

## Why

Epic Fight replaces much of what MineFantasy's combat is made of: its own stamina, guarding, armour weight and stun,
and its own hit handling. Integrating it meant deciding, mechanic by mechanic, which mod wins (roadmap section 8 and
decision D10), for the largest milestone of the plan. Better Combat changes only animations, combos and hit
detection, and leaves stamina, parries, dodges, armour, injuries and balance to MineFantasy. The two combat mods
can't be used together anyway, so a pack picks one.

## What happens if it is installed anyway

Nothing crashes and MineFantasy ships no Epic Fight data:

- Epic Fight's default config gives weapons capabilities by id pattern, so some MineFantasy weapons get its movesets
  (`*_sword`, `*_greatsword`, `*_dagger`, `*_spear`, `*_katana`, and the `*_axe` digging tools). Waraxes, battleaxes,
  maces, warhammers, halbeards and lances match nothing and swing like vanilla. Armour gets Epic Fight's defaults.
- Both mods' stamina run side by side; MineFantasy's parry and Epic Fight's guard both exist.
- MineFantasy detects Epic Fight in one place: `weapon/SwingGuard`, so a sweep through several targets charges
  MineFantasy's swing stamina and balance once, as with Better Combat.

A modpack author can still add Epic Fight capability files for MineFantasy items in a datapack
(`data/minefantasyreforged/capabilities/weapons/<item>.json`); the roadmap's section 6.5 and weapon table hold the
research for that.
