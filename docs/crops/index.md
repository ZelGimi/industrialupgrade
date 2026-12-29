# Crops

Create a definition in `data/<namespace>/crop/<name>.json`. References to this species use `namespace:name`. Use a unique lowercase `name` with letters, digits or underscores.

| Fields | Meaning |
| --- | --- |
| `growth_ticks`, `growth_speed` | Base growth time in ticks and a positive speed factor |
| `soil`, `ignore_soil`, `water_requirement` | Soil and water requirements. Copy a soil name from a built-in crop. |
| `sun`, `night`, `light` | Day and night flags and the light setting (0–15) |
| `biome_groups`, `biomes` | Built-in biome groups and optional explicit biome IDs |
| `combine`, `bee_combine`, `chance`, `parents`, `incompatible` | Breeding flags, chance and crop references |
| `yield`, `seed_count`, `drops`, `planting_items` | Harvest and planting data. Use registered item IDs. |
| `weather_resistance`, `pest_resistance`, `weed_chance` | Environment and weed settings |
| `render`, `texture_base`, `stage_count`, `stages` | Rendering and growth-stage data |

Provide one stage entry for each stage (1–127). A stage entry uses `model` (0–2) and `texture`. Model 2 also needs `top_texture`. Supply matching textures through a resource pack for custom artwork. See [species IDs and reloads](../json/index.md#species-ids-and-reloads) for saved-world constraints.

## Built-in example

`data/industrialupgrade/crop/aluminum_plutonka.json`

Same JSON on both branches.

```json
{
  "bee_combine": false,
  "biome_groups": [
    "biome"
  ],
  "chance": 4,
  "combine": true,
  "drops": [
    {
      "count": 1,
      "item": "industrialupgrade:smalldust/aluminium"
    }
  ],
  "growth_speed": 1.0,
  "growth_ticks": 5000,
  "ignore_soil": false,
  "incompatible": [],
  "light": 10,
  "name": "aluminum_plutonka",
  "night": false,
  "parents": [
    "industrialupgrade:tulip_pink",
    "industrialupgrade:red_fury",
    "industrialupgrade:iron_crimson"
  ],
  "pest_resistance": 60,
  "planting_items": [],
  "render": 1,
  "seed_count": 1,
  "soil": "aluminum",
  "stage_count": 4,
  "stages": [
    {
      "model": 1,
      "texture": "industrialupgrade:block/crop/aluminum_plutonka_0"
    },
    {
      "model": 1,
      "texture": "industrialupgrade:block/crop/aluminum_plutonka_1"
    },
    {
      "model": 1,
      "texture": "industrialupgrade:block/crop/aluminum_plutonka_2"
    },
    {
      "model": 1,
      "texture": "industrialupgrade:block/crop/aluminum_plutonka_3"
    }
  ],
  "sun": true,
  "texture_base": "industrialupgrade:blocks/crop/aluminum_plutonka",
  "water_requirement": 1,
  "weather_resistance": 0,
  "weed_chance": 50,
  "yield": 1
}
```

[26.1 source](https://github.com/ZelGimi/industrialupgrade/blob/26.1/src/generated/resources/data/industrialupgrade/crop/aluminum_plutonka.json) · [1.21.1 source](https://github.com/ZelGimi/industrialupgrade/blob/1.21.1-dev/src/generated/resources/data/industrialupgrade/crop/aluminum_plutonka.json)
