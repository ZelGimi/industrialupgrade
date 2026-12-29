# Smeltery recipes

Use `industrialupgrade:smeltery` for the main smeltery table, `industrialupgrade:smeltery_mix` for mixing, and `industrialupgrade:smeltery_separate` for separation. Copy the structure from the corresponding shipped file. Keep the entry-level flags that identify the item and fluid variants in the main table.

## Main smeltery table

`data/industrialupgrade/recipe/smeltery/aluminium_ingot_iufluidaluminium.json`

Same JSON on both branches.

```json
{
  "type": "industrialupgrade:smeltery",
  "inputs": [
    {
      "type": "tag",
      "amount": 1,
      "id": "c:ingots/aluminium",
      "toFluidRecipe": false
    },
    {
      "type": "tag",
      "amount": 1,
      "id": "c:ingots/aluminium",
      "toFluidRecipe": true
    }
  ],
  "isFluidRecipe": true,
  "outputs": [
    {
      "type": "item",
      "amount": 1,
      "id": "industrialupgrade:itemingots/aluminium_ingot",
      "toFluidRecipe": false
    },
    {
      "type": "fluid",
      "amount": 90,
      "id": "industrialupgrade:iufluidaluminium",
      "toFluidRecipe": true
    }
  ]
}
```

[26.1 source](https://github.com/ZelGimi/industrialupgrade/blob/26.1/src/generated/resources/data/industrialupgrade/recipe/smeltery/aluminium_ingot_iufluidaluminium.json) · [1.21.1 source](https://github.com/ZelGimi/industrialupgrade/blob/1.21.1-dev/src/generated/resources/data/industrialupgrade/recipe/smeltery/aluminium_ingot_iufluidaluminium.json)

## Mixing

`data/industrialupgrade/recipe/smeltery_mix/iufluidaluminiumbronze.json`

Same JSON on both branches.

```json
{
  "type": "industrialupgrade:smeltery_mix",
  "inputs": [
    {
      "type": "fluid",
      "amount": 180,
      "id": "industrialupgrade:iufluidaluminium",
      "toFluidRecipe": true
    },
    {
      "type": "fluid",
      "amount": 90,
      "id": "industrialupgrade:iufluidbronze",
      "toFluidRecipe": true
    }
  ],
  "isFluidRecipe": true,
  "outputs": [
    {
      "type": "fluid",
      "amount": 90,
      "id": "industrialupgrade:iufluidaluminiumbronze",
      "toFluidRecipe": true
    }
  ]
}
```

[26.1 source](https://github.com/ZelGimi/industrialupgrade/blob/26.1/src/generated/resources/data/industrialupgrade/recipe/smeltery_mix/iufluidaluminiumbronze.json) · [1.21.1 source](https://github.com/ZelGimi/industrialupgrade/blob/1.21.1-dev/src/generated/resources/data/industrialupgrade/recipe/smeltery_mix/iufluidaluminiumbronze.json)

## Separation

`data/industrialupgrade/recipe/smeltery_separate/iufluidarsenicum_iufluidgallium.json`

Same JSON on both branches.

```json
{
  "type": "industrialupgrade:smeltery_separate",
  "inputs": [
    {
      "type": "fluid",
      "amount": 90,
      "id": "industrialupgrade:iufluidarsenicum_gallium",
      "toFluidRecipe": true
    }
  ],
  "isFluidRecipe": true,
  "outputs": [
    {
      "type": "fluid",
      "amount": 180,
      "id": "industrialupgrade:iufluidarsenicum",
      "toFluidRecipe": true
    },
    {
      "type": "fluid",
      "amount": 90,
      "id": "industrialupgrade:iufluidgallium",
      "toFluidRecipe": true
    }
  ]
}
```

[26.1 source](https://github.com/ZelGimi/industrialupgrade/blob/26.1/src/generated/resources/data/industrialupgrade/recipe/smeltery_separate/iufluidarsenicum_iufluidgallium.json) · [1.21.1 source](https://github.com/ZelGimi/industrialupgrade/blob/1.21.1-dev/src/generated/resources/data/industrialupgrade/recipe/smeltery_separate/iufluidarsenicum_iufluidgallium.json)
