# Veins and ore placement

Vein definitions and ordinary ore placement have separate loaders and paths.

- `vein` defines Industrial Upgrade veins. `type` selects the vein kind. `inputs` identifies ores and their chances. The built-in format also includes fields such as `meta`, `deposit_meta`, `heavy_ore`, `colors` and `enabled`. Copy a file for the same vein kind when editing an existing vein.
- `orespawn` controls ordinary ore placement. It identifies the replacement block, the ore block, height bounds, size bounds, per-chunk vein count bounds and chance. Test world-generation changes in newly generated chunks.

## Vein example

`data/industrialupgrade/vein/alfildit.json`

Same JSON on both branches.

```json
{
  "type": "small",
  "colors": [],
  "deposit_meta": 9,
  "enabled": true,
  "heavy_ore": {
    "id": "industrialupgrade:heavyore/alfildit",
    "meta": 9
  },
  "inputs": [
    {
      "chance": 50,
      "id": "industrialupgrade:baseore/cobalt",
      "meta": 4
    },
    {
      "chance": 50,
      "id": "industrialupgrade:baseore/nickel",
      "meta": 6
    }
  ],
  "meta": 9
}
```

[26.1 source](https://github.com/ZelGimi/industrialupgrade/blob/26.1/src/generated/resources/data/industrialupgrade/vein/alfildit.json) · [1.21.1 source](https://github.com/ZelGimi/industrialupgrade/blob/1.21.1-dev/src/generated/resources/data/industrialupgrade/vein/alfildit.json)

## Ore placement example

`data/industrialupgrade/orespawn/aluminium.json`

Same JSON on both branches.

```json
{
  "replace_block": "minecraft:stone",
  "min_height": 0,
  "max_height": 56,
  "min_vein_size": 3,
  "max_vein_size": 7,
  "min_veins_per_chunk": 10,
  "max_veins_per_chunk": 20,
  "chance": 0.8,
  "ore_block": "industrialupgrade:baseore/aluminium"
}
```

[26.1 source](https://github.com/ZelGimi/industrialupgrade/blob/26.1/src/main/resources/data/industrialupgrade/orespawn/aluminium.json) · [1.21.1 source](https://github.com/ZelGimi/industrialupgrade/blob/1.21.1-dev/src/main/resources/data/industrialupgrade/orespawn/aluminium.json)
