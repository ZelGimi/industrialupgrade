# Machine recipes

Add a recipe under `data/<namespace>/recipe/<machine>/<name>.json`. Use the machine-specific serializer in `type`. Use the same namespace and full path as a built-in recipe to replace it with a higher-priority datapack. Use your own namespace to add a separate recipe.

- `inputs` and `outputs` describe the recipe. Use `item`, `tag`, or `fluid` for the applicable entries. Use namespaced item and fluid IDs and tag IDs such as `c:ingots/aluminium`.
- `amount` is a stack count for items and millibuckets for fluids. Use an actual item or fluid in outputs.
- `isFluidRecipe` and the entry-level `toFluidRecipe` distinguish the item and fluid variants in serializers that support both. Copy the flag arrangement from an existing recipe for the same machine.
- Match the serializer and parameter structure to the target machine. Start with an existing recipe for that machine and change the ingredients, quantities, and supported parameters.

## Macerator example

`data/industrialupgrade/recipe/macerator/blaze_powder.json`

Same JSON on both branches.

```json
{
  "type": "industrialupgrade:macerator",
  "inputs": [
    {
      "type": "item",
      "amount": 1,
      "id": "minecraft:blaze_rod",
      "toFluidRecipe": false
    }
  ],
  "isFluidRecipe": false,
  "outputs": [
    {
      "type": "item",
      "amount": 5,
      "id": "minecraft:blaze_powder",
      "toFluidRecipe": false
    }
  ]
}
```

[26.1 source](https://github.com/ZelGimi/industrialupgrade/blob/26.1/src/generated/resources/data/industrialupgrade/recipe/macerator/blaze_powder.json) · [1.21.1 source](https://github.com/ZelGimi/industrialupgrade/blob/1.21.1-dev/src/generated/resources/data/industrialupgrade/recipe/macerator/blaze_powder.json)

[Machine recipe directory on 26.1](https://github.com/ZelGimi/industrialupgrade/tree/26.1/src/generated/resources/data/industrialupgrade/recipe)

[Historical universal recipe guide](https://github.com/ZelGimi/industrialupgrade/blob/fc6797d4d72729953cdd9921af2495bf8ad7541e/docs/kubejs/index.md)
