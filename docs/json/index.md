# JSON datapack reference

The examples in this Wiki are checked against the Industrial Upgrade 1.21.1 and 26.1 source branches. Follow the matching source link when the files differ. For a different mod build, compare the examples with the resources bundled in its JAR.

## File layout

Put `pack.mcmeta` at the datapack root and use metadata compatible with your Minecraft version. Place data files under `data/<namespace>/`. The singular directory `recipe` is used in both documented versions. Use valid JSON with double-quoted keys and no trailing commas.

Use a namespace you control for new entries. To override an existing entry, use its exact namespace and path in a higher-priority pack. Paths in the examples identify shipped files. For instance, `data/industrialupgrade/crop/poppy.json` defines `industrialupgrade:poppy`.

| Content | Path under `data/<namespace>/` | Reference |
| --- | --- | --- |
| Mechanisms, smeltery and Quantum Quarry | `recipe/<machine>/<name>.json` | [Machine recipes](../kubejs/index.md), [Smeltery](../smeltery/index.md), [Quantum Quarry](../quantum_quarry/index.md) |
| Space systems and bodies | `recipe/space/<kind>/<name>.json` | [Space objects](../space/index.md) |
| Colony and expedition resources | `recipe/colony/`, `recipe/space_body_resource/` | [Space resources](../space_resource/index.md) |
| Veins and ordinary ore placement | `vein/<name>.json`, `orespawn/<name>.json` | [Veins and ore placement](../vein/index.md) |
| Crops and bees | `crop/<name>.json`, `bee/<name>.json` | [Crops](../crops/index.md), [Bees](../bees/index.md) |
| Dimensions and terrain | `dimension/`, `dimension_type/`, `worldgen/`, `timeline/` where supported | [26.1 generated resources](https://github.com/ZelGimi/industrialupgrade/tree/26.1/src/generated/resources/data/industrialupgrade) |
| Tags, loot tables, loot modifiers, advancements, damage types and painting variants | `tags/`, `loot_table/`, `loot_modifiers/`, `advancement/`, `damage_type/`, `painting_variant/` | [1.21.1 generated resources](https://github.com/ZelGimi/industrialupgrade/tree/1.21.1-dev/src/generated/resources/data/industrialupgrade) |

Textures, models, sounds and translations belong in the matching resource pack under `assets/<namespace>/`. Species textures referenced by a datapack also need to be available on the client.

## Species IDs and reloads

The filename and namespace determine the species key. Use namespaced strings in cross-references. Industrial Upgrade assigns the numeric IDs and stores them in the world's `data/industrialupgrade_species_ids.json`. Back up that file with the world.

Preserve the keys of registered species. A pack that removes a previously registered key fails species validation. Built-in names must also remain stable. Crop `parents` and `incompatible` refer to crops. Bee `incompatible` refers to bees, and `flower` refers to a crop. Install packs that provide those dependencies together.

After editing reloadable data, run `/reload` and inspect the server log for missing IDs or validation errors. For world generation and dimension changes, restart the server and test on a disposable world. Ore placement changes affect newly generated chunks.

## Source directories

- [1.21.1 generated data](https://github.com/ZelGimi/industrialupgrade/tree/1.21.1-dev/src/generated/resources/data/industrialupgrade) and [hand-authored data](https://github.com/ZelGimi/industrialupgrade/tree/1.21.1-dev/src/main/resources/data/industrialupgrade)
- [26.1 generated data](https://github.com/ZelGimi/industrialupgrade/tree/26.1/src/generated/resources/data/industrialupgrade) and [hand-authored data](https://github.com/ZelGimi/industrialupgrade/tree/26.1/src/main/resources/data/industrialupgrade)
