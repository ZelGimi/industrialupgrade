# Quantum Quarry

Each processing list has its own serializer and recipe directory. Match `type` to the list you want to change.

| Processing list | Serializer and directory suffix |
| --- | --- |
| Default | `quantum_quarry` |
| Furnace | `quantum_quarry_furnace` |
| Macerator | `quantum_quarry_macerator` |
| Combined macerator | `quantum_quarry_comb_macerator` |
| Polisher | `quantum_quarry_polisher` |
| Separator | `quantum_quarry_separator` |

Use [machine recipe format](../kubejs/index.md) and copy an entry from the target list. The examples use ordinary recipes with inputs and outputs. Add entries with a new recipe ID or replace an existing entry with the same ID in a higher-priority datapack.

## Default list example

`data/industrialupgrade/recipe/quantum_quarry/coal.json`

Same JSON on both branches.

```json
{
  "type": "industrialupgrade:quantum_quarry",
  "inputs": [
    {
      "type": "item",
      "amount": 1,
      "id": "minecraft:coal",
      "toFluidRecipe": false
    }
  ],
  "isFluidRecipe": false,
  "outputs": [
    {
      "type": "item",
      "amount": 1,
      "id": "minecraft:coal",
      "toFluidRecipe": false
    }
  ]
}
```

[26.1 source](https://github.com/ZelGimi/industrialupgrade/blob/26.1/src/generated/resources/data/industrialupgrade/recipe/quantum_quarry/coal.json) · [1.21.1 source](https://github.com/ZelGimi/industrialupgrade/blob/1.21.1-dev/src/generated/resources/data/industrialupgrade/recipe/quantum_quarry/coal.json)
