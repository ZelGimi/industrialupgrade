# Bees

Create a definition in `data/<namespace>/bee/<name>.json`. Use unique lowercase `name` values with letters, digits or underscores.

| Fields | Meaning |
| --- | --- |
| `flower` | Namespaced [crop definition](../crops/index.md) used by the bee |
| `incompatible` | Namespaced bee definitions |
| `biome_groups`, `biomes` | Built-in biome groups and optional explicit biome IDs |
| `sun`, `night`, `weather_resistance` | Environment settings |
| `max_swarm` | Maximum swarm size (1–100,000) |
| `birth_ticks`, `lifecycle_ticks` | Birth timing and total lifespan in ticks. Birth time must be positive and below the lifespan. |
| `offspring`, `chance` | Offspring count (1–127) and chance setting (0–100) |
| `mortality_rate` | Fraction from 0 to 1 |
| `territory` | Six relative bounds `[minX, minY, minZ, maxX, maxY, maxZ]` with each minimum below its maximum |
| `item_texture` | Optional texture ID. Supply custom artwork through a resource pack. |

See [species IDs and reloads](../json/index.md#species-ids-and-reloads) before changing an existing world's definitions.

## Built-in example

`data/industrialupgrade/bee/forest.json`

Same JSON on both branches.

```json
{
  "biome_groups": [
    "biome"
  ],
  "biomes": [],
  "birth_ticks": 450,
  "chance": 10,
  "flower": "industrialupgrade:poppy",
  "incompatible": [
    "industrialupgrade:plains",
    "industrialupgrade:swamp"
  ],
  "item_texture": "industrialupgrade:item/forest_bee",
  "lifecycle_ticks": 8593,
  "max_swarm": 120,
  "mortality_rate": 0.03,
  "name": "forest",
  "night": false,
  "offspring": 3,
  "sun": true,
  "territory": [
    -8.0,
    -4.0,
    -8.0,
    8.0,
    4.0,
    8.0
  ],
  "weather_resistance": 0
}
```

[26.1 source](https://github.com/ZelGimi/industrialupgrade/blob/26.1/src/generated/resources/data/industrialupgrade/bee/forest.json) · [1.21.1 source](https://github.com/ZelGimi/industrialupgrade/blob/1.21.1-dev/src/generated/resources/data/industrialupgrade/bee/forest.json)
