# Space objects

Space object definitions are recipes. Each definition uses a kind-specific `type`. References such as `system`, `star`, and `planet` use the names defined by the corresponding objects. Keep names consistent with the definitions you reference.

Body definitions feed the space catalog. To supply a playable world, also check the matching dimension, dimension type, biome and terrain resources for your version. The [JSON index](../json/index.md) lists the relevant directories.

## System

`data/industrialupgrade/recipe/space/systems/solarsystem.json`

Same JSON on both branches.

```json
{
  "type": "industrialupgrade:system_add",
  "distance": 0,
  "name": "solarsystem"
}
```

[26.1 source](https://github.com/ZelGimi/industrialupgrade/blob/26.1/src/generated/resources/data/industrialupgrade/recipe/space/systems/solarsystem.json) · [1.21.1 source](https://github.com/ZelGimi/industrialupgrade/blob/1.21.1-dev/src/generated/resources/data/industrialupgrade/recipe/space/systems/solarsystem.json)

## Star

`data/industrialupgrade/recipe/space/stars/sun.json`

Same JSON on both branches.

```json
{
  "type": "industrialupgrade:star_add",
  "angle": 7,
  "name": "sun",
  "size": 0.5,
  "system": "solarsystem",
  "texture": "industrialupgrade:textures/planet/sun.png"
}
```

[26.1 source](https://github.com/ZelGimi/industrialupgrade/blob/26.1/src/generated/resources/data/industrialupgrade/recipe/space/stars/sun.json) · [1.21.1 source](https://github.com/ZelGimi/industrialupgrade/blob/1.21.1-dev/src/generated/resources/data/industrialupgrade/recipe/space/stars/sun.json)

## Planet

`data/industrialupgrade/recipe/space/planets/venus.json`

Same JSON on both branches.

```json
{
  "type": "industrialupgrade:planet_add",
  "angle": 177,
  "colonies": true,
  "distance": 0.7,
  "level": "first",
  "name": "venus",
  "oxygen": false,
  "pressure": true,
  "rotation": 5.5,
  "size": 0.075,
  "star": "sun",
  "system": "solarsystem",
  "temperature": 464,
  "texture": "industrialupgrade:textures/planet/venus.png",
  "time": 0.75,
  "type_body": "dangerous"
}
```

[26.1 source](https://github.com/ZelGimi/industrialupgrade/blob/26.1/src/generated/resources/data/industrialupgrade/recipe/space/planets/venus.json) · [1.21.1 source](https://github.com/ZelGimi/industrialupgrade/blob/1.21.1-dev/src/generated/resources/data/industrialupgrade/recipe/space/planets/venus.json)

## Satellite

`data/industrialupgrade/recipe/space/satellites/moon.json`

Same JSON on both branches.

```json
{
  "type": "industrialupgrade:satellite_add",
  "angle": 0,
  "colonies": true,
  "distance": 0.12,
  "level": "first",
  "name": "moon",
  "oxygen": false,
  "planet": "earth",
  "pressure": false,
  "rotation": 1.1,
  "size": 0.035,
  "system": "solarsystem",
  "temperature": -20,
  "texture": "industrialupgrade:textures/planet/moon.png",
  "time": 1.5,
  "type_body": "neutral"
}
```

[26.1 source](https://github.com/ZelGimi/industrialupgrade/blob/26.1/src/generated/resources/data/industrialupgrade/recipe/space/satellites/moon.json) · [1.21.1 source](https://github.com/ZelGimi/industrialupgrade/blob/1.21.1-dev/src/generated/resources/data/industrialupgrade/recipe/space/satellites/moon.json)

## Asteroid field

`data/industrialupgrade/recipe/space/asteroids/asteroid.json`

Same JSON on both branches.

```json
{
  "type": "industrialupgrade:asteroid_add",
  "amount": 500,
  "angle": 0,
  "colonies": false,
  "distance": 0.0,
  "level": "second",
  "maxLocation": 2.0,
  "minLocation": 1.8,
  "name": "asteroid",
  "rotation": 1.0,
  "size": 1.0,
  "star": "sun",
  "system": "solarsystem",
  "temperature": -108,
  "texture": "industrialupgrade:textures/planet/asteroid.png",
  "time": 0.5,
  "type_body": "neutral"
}
```

[26.1 source](https://github.com/ZelGimi/industrialupgrade/blob/26.1/src/generated/resources/data/industrialupgrade/recipe/space/asteroids/asteroid.json) · [1.21.1 source](https://github.com/ZelGimi/industrialupgrade/blob/1.21.1-dev/src/generated/resources/data/industrialupgrade/recipe/space/asteroids/asteroid.json)
