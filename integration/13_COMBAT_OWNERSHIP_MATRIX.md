# Combat ownership matrix

Status: Better Combat column confirmed in I5; Epic Fight not supported (see 06)

| Concern | MineFantasy alone | With Better Combat |
|---|---|---|
| Swing animation, combo, hit detection, sweep | vanilla | Better Combat |
| Attack range | MFR reach attribute | Better Combat `attack_range` (set from MFR reach, see 07) |
| Damage amount, attack speed | MFR (stack attributes per material) | MFR (Better Combat reads them) |
| Damage types, armour reduction, injuries, specials | MFR | MFR, per target |
| Parry, dodge | MFR | MFR |
| Stamina for a swing / landed hit | MFR, per hit | MFR, once per swing (`SwingGuard`) |
| Balance (aim throw) | MFR | MFR, once per swing |
| Two-handedness | MFR penalty | MFR penalty + Better Combat `two_handed` (same weapons) |
| Off-hand attacks | none | Better Combat (MFR penalty still applies) |
