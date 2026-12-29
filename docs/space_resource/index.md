# Space resources

Use `industrialupgrade:colony_resource_add` to define colony resources for a named `body`. Each entry specifies the resource kind, ID, amount and colony level.

Use `industrialupgrade:body_resource` for expedition resources. Match the `body` and `roverType` to your target. Keep `chance`, `maxChance` and `percent` as separate fields. Use the corresponding built-in file as a starting point for a given rover or probe.

## Colony example

`data/industrialupgrade/recipe/colony/planets/venus.json`

Same JSON on both branches.

```json
{
  "type": "industrialupgrade:colony_resource_add",
  "body": "venus",
  "inputs": [
    {
      "type": "item",
      "amount": 1,
      "id": "industrialupgrade:blockspace4/venus_diamond_ore",
      "level": 15
    },
    {
      "type": "fluid",
      "amount": 1,
      "id": "industrialupgrade:iufluidhydrogensulfide",
      "level": 10
    }
  ]
}
```

[26.1 source](https://github.com/ZelGimi/industrialupgrade/blob/26.1/src/generated/resources/data/industrialupgrade/recipe/colony/planets/venus.json) · [1.21.1 source](https://github.com/ZelGimi/industrialupgrade/blob/1.21.1-dev/src/generated/resources/data/industrialupgrade/recipe/colony/planets/venus.json)

## Expedition example

`data/industrialupgrade/recipe/space_body_resource/asteroids/asteroid/fluid_iufluidnitrogen.json`

Same JSON on both branches.

```json
{
  "type": "industrialupgrade:body_resource",
  "body": "asteroid",
  "chance": 40,
  "inputs": [
    {
      "type": "fluid",
      "amount": 500,
      "id": "industrialupgrade:iufluidnitrogen"
    }
  ],
  "maxChance": 100,
  "percent": 40,
  "roverType": "probe"
}
```

[26.1 source](https://github.com/ZelGimi/industrialupgrade/blob/26.1/src/generated/resources/data/industrialupgrade/recipe/space_body_resource/asteroids/asteroid/fluid_iufluidnitrogen.json) · [1.21.1 source](https://github.com/ZelGimi/industrialupgrade/blob/1.21.1-dev/src/generated/resources/data/industrialupgrade/recipe/space_body_resource/asteroids/asteroid/fluid_iufluidnitrogen.json)
