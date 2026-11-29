# Minecraft 1.21.11 port

A separate build of all three mods for **Minecraft 1.21.11** (Fabric). It has the same content as the 26.3 releases,
wonders included.

| | Version |
|---|---|
| Minecraft | 1.21.11 |
| Fabric Loader | 0.20.1 or newer |
| Fabric API | 0.141.6+1.21.11 or newer |
| Java | 21 or newer |

Ready-to-use jars: [`../releases/1.21.11/`](../releases/1.21.11/).

| Jar | Same content as |
|---|---|
| `td-expeditions-1.3.4+1.21.11.jar` | Expeditions 1.3.4 for 26.3 |
| `td-vast-structures-1.0.4+1.21.11.jar` | Vast Structures 1.0.4 for 26.3 |

TD Core 1.3.0 is nested inside both. **Do not mix them with the 26.3 jars.**

## What differs from the 26.3 code
Gameplay is identical: the headless tests build every structure and wonder block-for-block the same as the 26.3
version. The source differs only where 1.21.11's APIs and data formats do.

**Code:**
- **Mappings:** 1.21.11 is obfuscated, so the build uses Loom's remap plugin with Mojang's official mappings and
  produces remapped jars.
- **Blocks and entities:** blocks use flat names (`Blocks.OXIDIZED_CUT_COPPER`, `Blocks.RED_BED`) instead of 26.3's
  block collections, and entity types live in `EntityType`.
- **Features:** a feature is a `Feature<NoneFeatureConfiguration>` class. Each Expeditions structure is wrapped by
  `ExpeditionFeatureType`.
- **Placement and loot:** placement modifiers are classes with a `PlacementModifierType`, and the clue loot function
  registers a `LootItemFunctionType`.
- **One-per-world placement:** it registers a `StructurePlacementType`.
- **Wonder registry:** the saved file is `data/td_core_unique_wonders.dat` in the world's Overworld folder.
- **Fabric API names:** `ServerWorldEvents.LOAD` and `ServerTickEvents.END_WORLD_TICK`.

**Data:**
- `worldgen/configured_feature` instead of `worldgen/feature`.
- Loot tables use `functions` lists with `function` keys instead of `modifier`.
- Data pack format 94.1.
- Two biome ids that only exist in 26.3 (`minecraft:dappled_forest`, `minecraft:sulfur_caves`) are left out of the
  biome tags.
- Vast Structures' vanilla structure overrides start from the 1.21.11 vanilla files.

## Building
Loom needs JDK 25 to run, while the mods target Java 21.

```bash
cd mc1.21.11
JAVA_HOME=/path/to/jdk-25 ./gradlew build collectReleases
```

`collectReleases` writes the remapped jars to `../releases/1.21.11/`.
