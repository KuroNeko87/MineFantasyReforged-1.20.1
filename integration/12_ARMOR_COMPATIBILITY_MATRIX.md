# Armour compatibility matrix

Status: completed in I8 (2026-12-02), from the generated LSO data (all 72 armour pieces covered; checked by
`tools/audit_integration.py`)

Insulation follows how the armour is built, not its metal. Chestplate values below; helmet and leggings take 2/3,
boots 1/3 (LSO's proportions). The smith's apron (`leather_apron`) has heat 1.0 on its own.

| Design | Variants | LSO cold (chest) | LSO heat (chest) | Better Combat |
|---|---|---|---|---|
| hide | — | 2.0 | 0.0 | n/a |
| rough_leather | — | 1.5 | 0.0 | n/a |
| strong_leather | — | 1.5 | 0.0 | n/a |
| stud_leather | — | 1.5 | 0.0 | n/a |
| scale_leather | — | 1.5 | 0.25 | n/a |
| padded | — | 2.0 | 0.0 | n/a |
| chain | standard, ornate, dragonforged | 0.5 | 0.25 | n/a |
| scale | standard, ornate, dragonforged | 0.5 | 0.5 | n/a |
| splint | standard, ornate, dragonforged | 0.5 | 0.75 | n/a |
| plate | standard, ornate, dragonforged | 0.5 | 1.0 | n/a |

Weight, protection by damage type, and armour stamina cost stay MineFantasy's in every setup. Better Combat doesn't
touch armour. Epic Fight is not supported (06).
