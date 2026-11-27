# td-vanilla-structures

**Terrain Diffusion Vast Structures** (mod ID `td_vast_structures`) is a Fabric mod for **Minecraft 26.3**.
It adds more vanilla structures to [Terrain Diffusion](https://github.com/deforcy/terrain-diffusion-mc_deforce)
biomes, plus extra resources to find while exploring, so huge, realistic landscapes are worth crossing.

It also works without Terrain Diffusion. Every reference to Terrain Diffusion is optional, so on a normal world
you simply get broader, denser vanilla structures and explorer camps.

## Requirements

| | Version |
|---|---|
| Minecraft | 26.3 |
| Fabric Loader | 0.20.1 or newer |
| Fabric API | 0.167.0+26.3 or newer |
| Java | 25 |
| Terrain Diffusion | optional (recommended) |

## Installation

1. Install Fabric Loader for Minecraft 26.3 and put Fabric API in your `mods` folder.
2. Download the jar from the [`releases/`](releases/) folder (for example
   [`td-vast-structures-1.0.0+26.3.jar`](releases/td-vast-structures-1.0.0+26.3.jar)) and drop it into `mods`.
3. Create a world (ideally with the Terrain Diffusion world preset).

No datapack install is needed. The mod ships a built-in datapack that is **always enabled** on every world.
Structure changes only apply to chunks generated after you install the mod.

## Features

### Structures in more biomes
Terrain Diffusion produces huge biomes and broad elevation changes, and vanilla's narrow biome lists left
structures missing from most of them. The mod widens the `#minecraft:has_structure/*` tags:

| Structure | Added biomes |
|---|---|
| Plains village | sunflower plains, windswept hills, light forests (forest, flower, birch, dappled, TD sparse forest), cherry grove |
| Taiga village | all taigas, windswept forest, TD sparse taiga |
| Savanna village | savanna plateau, windswept savanna, wooded badlands |
| Desert village | all badlands |
| Snowy village | ice spikes, snowy taiga, grove, snowy slopes, TD sparse snowy taiga |
| Pillager outpost | all Overworld land except mushroom fields (no oceans or rivers) |
| Ruined portal (standard and mountain) | all Overworld land (no oceans or rivers) |
| Trail ruins | forests, taigas, jungles, hills, rivers |
| Igloo | grove, ice spikes, snowy beach, TD sparse snowy taiga |
| Swamp hut | mangrove swamp |
| Desert pyramid | badlands, eroded badlands |
| Jungle temple | all jungles (adds sparse jungle) |

Terrain Diffusion's custom biomes (`forest_sparse`, `taiga_sparse`, `snowy_taiga_sparse`) are also added to
`#minecraft:is_overworld`, `#minecraft:is_forest` and `#minecraft:is_taiga`. Vanilla structures that use those
tags, such as mineshafts and strongholds, can then appear there too.

### Foundations on steep terrain
Structures get a `terrain_adaptation` so Minecraft builds stone and dirt foundations instead of leaving them
floating on hillsides:

- `beard_thin`: all five villages, and the standard ruined portal
- `beard_box`: pillager outpost, desert pyramid, and jungle temple

### Denser structure spacing
Structure spacing and separation are about 30% lower, so vast terrain has steady points of interest:

| Structure set | Spacing | Separation |
|---|---|---|
| Villages | 34 → 24 | 8 → 6 |
| Pillager outposts | 32 → 22 | 8 → 6 |
| Ruined portals | 40 → 28 | 15 → 10 |
| Trail ruins | 34 → 24 | 8 → 6 |
| Desert pyramids, jungle temples, igloos, swamp huts | 32 → 22 | 8 → 6 |
| Shipwrecks | 24 → 17 | 4 → 3 |

### Explorer camps
A new surface feature, `td_vast_structures:explorer_camp`, appears in roughly one of every 80 chunks across
Overworld land. It only generates on dry, solid, fairly flat ground (within 2 blocks over a 7×7 area). Each camp
has:

- a campfire (lit 70% of the time, so camps are visible at night) on a patch of coarse dirt and gravel
- a crumbling cobblestone and mossy cobblestone ruin wall
- a lantern on a mossy cobblestone wall post
- a spruce log bench
- a **supply barrel** with the loot table `td_vast_structures:chests/explorer_camp`:
  - **Food:** bread, cooked beef, porkchop, mutton, chicken, baked potatoes
  - **Supplies:** torches, coal, copper and iron ingots, arrows, leather
  - **Gear:** a compass, an empty map, or worn leather or iron boots
  - **Rare:** emeralds or a golden apple

## Building from source

Requires JDK 25.

```bash
./gradlew build
```

The jar is written to `build/libs/td-vast-structures-<version>+26.3.jar`.

## Testing in game

```bash
./gradlew runServer
```

On first launch, read and accept the Minecraft EULA in `run/eula.txt`. Then useful commands are:

```
/datapack list enabled
/place feature td_vast_structures:explorer_camp
/loot give @s loot td_vast_structures:chests/explorer_camp
/locate structure minecraft:pillager_outpost
/locate structure #minecraft:village
```

## Project layout

```
src/main/java/io/github/tdvaststructures/
  TDVastStructures.java            mod entrypoint; registers the built-in datapack
  world/ModFeatures.java           registers the camp feature; injects it into Overworld biomes
  world/ExplorerCampFeature.java   camp generation logic
src/main/resources/
  data/td_vast_structures/         camp feature, placed feature, loot table
  resourcepacks/vast_structures/   built-in datapack: vanilla tag, structure and structure_set overrides
```

### Minecraft 26.3 notes
- In 26.3, `worldgen/configured_feature` was replaced by `worldgen/feature`, and a feature type is now a
  `MapCodec` in the `FEATURE_TYPE` registry.
- Loot table entries use `"modifier"` instead of `"functions"`.
- The built-in pack uses Fabric's `ResourceLoader.registerBuiltinPack(..., PackActivationType.ALWAYS_ENABLED)`.
  The older `ResourceManagerHelper.registerBuiltinResourcePack` is deprecated and forwards to it.
- Data pack format: 121.

## License

[MIT](LICENSE)
