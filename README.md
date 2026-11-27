# td-vanilla-structures

Fabric mods for **Minecraft 26.3** that make the vast, realistic landscapes of
[Terrain Diffusion](https://github.com/deforcy/terrain-diffusion-mc_deforce) worth exploring.

| Mod | Jar | What it does |
|---|---|---|
| **Terrain Diffusion Vast Structures** (`td_vast_structures`) | [`releases/td-vast-structures-1.0.1+26.3.jar`](releases/td-vast-structures-1.0.1+26.3.jar) | Vanilla structures in many more biomes, foundations on steep terrain, denser spacing, plus explorer camps. Works in **every** world. |
| **Terrain Diffusion Expeditions** (`td_expeditions`) | [`releases/td-expeditions-1.0.0+26.3.jar`](releases/td-expeditions-1.0.0+26.3.jar) | Six new procedural 3D structures. Generates **only in Terrain Diffusion worlds** (configurable). |

Install either mod or both. They share a small library, **TD Core** (`td_core`), which is nested inside each jar, so
you never install it separately. With both mods installed, Fabric loads one copy.

## Requirements

| | Version |
|---|---|
| Minecraft | 26.3 |
| Fabric Loader | 0.20.1 or newer |
| Fabric API | 0.167.0+26.3 or newer |
| Java | 25 |
| Terrain Diffusion | required for Expeditions to generate anything; optional for Vast Structures |

## Installation

1. Install Fabric Loader for Minecraft 26.3 and put **Fabric API** in your `mods` folder.
2. Download the jar(s) you want from [`releases/`](releases/) and drop them into `mods`. Each file is a complete,
   ready-to-use mod.
3. Create a world with the Terrain Diffusion world preset.

Changes only apply to chunks generated after installing.

---

## Terrain Diffusion Expeditions

Six hand-designed procedural structures, each built in 3D with weathered block palettes, recessed walls behind
structural pillars, stair and slab trim, foundations down to solid ground, and air carved out of hillsides. Each one
rotates to any of the four cardinal directions.

| Structure | Where | Rarity | Loot |
|---|---|---|---|
| **Sky-Watcher Observatory** | Peaks and ridges at surface Y ≥ 125 in mountain, hill, grove and snowy-slope biomes | 1 per 48×48 chunks | Spyglasses, clocks, compasses, maps, enchanted books, amethyst, emeralds |
| **Dwarven Cliffside Mine Entrance** | Steep slopes (≥ 6 blocks of rise over 7×7), Y 70–160, all inland biomes | 1 per 28×28 chunks | Pickaxes (rare diamond), torches, rails, raw iron, copper and gold, coal, TNT, Blast Protection books |
| **Abandoned River Lumber Mill** | Flat ground (slope ≤ 2), Y 60–95, forests, taigas and rivers | 1 per 32×32 chunks | Axes, logs, planks, apples, leather, honeycomb, iron |
| **Canyon Ambush Barricade** | Valley floors and passes (slope ≤ 3), Y 62–115, badlands, savannas, hills and forests | 1 per 30×30 chunks | Crossbows, arrows, shields, iron gear, ominous bottles, emeralds, golden carrots |
| **Highland Cairn & Traveler's Bunker** | Plains, meadows, windswept hills and saddles, Y 85–140 | 1 per 16×16 chunks | Food, torches, coal, wool, boots, compasses, Healing potions |
| **Leviathan Ribcage Excavation** | Deserts, badlands, plains and stony shores (slope ≤ 4) | 1 per 52×52 chunks | Brushes, pottery sherds, bone blocks, gold, enchanted books, name tags |

<table>
<tr>
<td><img src="docs/previews/sky_watcher_observatory.png" alt="Sky-Watcher Observatory" width="300"></td>
<td><img src="docs/previews/cliff_mine_entrance.png" alt="Cliff Mine Entrance" width="300"></td>
<td><img src="docs/previews/abandoned_lumber_mill.png" alt="Abandoned Lumber Mill" width="300"></td>
</tr>
<tr>
<td><img src="docs/previews/canyon_barricade.png" alt="Canyon Barricade" width="300"></td>
<td><img src="docs/previews/highland_cairn.png" alt="Highland Cairn" width="300"></td>
<td><img src="docs/previews/leviathan_ribcage.png" alt="Leviathan Ribcage" width="300"></td>
</tr>
</table>

*Previews are rendered from the structures the automated test generates. They show only the blocks the structure
places, not the surrounding terrain, so buried parts such as ore veins and TNT appear exposed.*

### Structure details
- **Observatory:** round stone-brick base on a foundation skirt; an 8-tall mossy-brick tower framed by 8 stripped
  spruce pillars, with arrow slits, a door and a spiral staircase; an overhanging oxidized-copper deck with a grate
  railing; and an open-slit copper and tinted-glass dome with a telescope (lectern and copper rods) and a loot chest.
- **Cliff mine:** faces downhill out of the cliff. A 5×4 dark-oak/spruce portal with stone-brick buttresses and
  hanging lanterns leads into a 3×3 tunnel 14–18 blocks long. The tunnel has timber arches every 4 blocks, exposed
  raw iron, raw copper and coal veins, broken rails, 1–2 chest minecarts, and a supply barrel at the end. Outside is
  a loading platform on log stilts.
- **Lumber mill:** an 11×9 open-sided timber workshop on stone-brick pilings with a steep spruce and mossy-cobblestone
  roof. It has a vertical spruce waterwheel that turns toward nearby water if there is any, a stonecutter saw table on
  a rail track, two supply barrels, and log piles.
- **Canyon barricade:** a 9-wide spiked log palisade, gravel and coarse-dirt sandbags, an archer platform with a
  ladder, and a tattered wool tent with the loot chest. The gate hides a **tripwire with TNT** buried under the gate
  posts, and **2–3 persistent pillagers or vindicators** guard it.
- **Highland cairn:** a 5-tall boulder cairn topped by a signal campfire (its tall smoke column is visible from far
  away) or a sheltered soul lantern. Beside it is a sunken 5×5 mossy-stone shelter with a pitched slab roof, bed,
  crafting table, furnace and barrel.
- **Leviathan ribcage:** a half-buried bone spine with 5–6 curved ribs 6–9 blocks tall, made of bone, calcite and
  smooth quartz. It has fossil coal and diamond ore buried beneath it, oak scaffolding with a ladder, and an
  archaeologist's tent.

### Terrain Diffusion only
By default Expeditions never touches a non-Terrain Diffusion world (Default, Superflat, Large Biomes, Amplified,
...). Two independent checks enforce this:

1. The placement modifier `td_expeditions:expedition_placement` emits no positions unless the chunk generator belongs
   to Terrain Diffusion.
2. Every structure's `place()` repeats the check and returns `false` before placing a single block.

Terrain Diffusion has no chunk generator class of its own. Its world preset uses the vanilla `minecraft:noise`
generator with Terrain Diffusion noise settings (`terrain-diffusion-mc:terrain_diffusion`) and a Terrain Diffusion
biome source. So the detector (`td_core`'s `TerrainDiffusionDetector`) checks the generator's noise-settings key, then
the generator and biome-source class names, and caches the result.

### Configuration: `config/td_expeditions.json`
Created on first launch.

```json
{
  "onlyInTerrainDiffusion": true,
  "spawnMobs": true,
  "trapsEnabled": true,
  "globalSpacingMultiplier": 1.0,
  "structures": {
    "sky_watcher_observatory": { "enabled": true, "spacingMultiplier": 1.0, "rarityMultiplier": 1.0 },
    "cliff_mine_entrance":     { "enabled": true, "spacingMultiplier": 1.0, "rarityMultiplier": 1.0 },
    "abandoned_lumber_mill":   { "enabled": true, "spacingMultiplier": 1.0, "rarityMultiplier": 1.0 },
    "canyon_barricade":        { "enabled": true, "spacingMultiplier": 1.0, "rarityMultiplier": 1.0 },
    "highland_cairn":          { "enabled": true, "spacingMultiplier": 1.0, "rarityMultiplier": 1.0 },
    "leviathan_ribcage":       { "enabled": true, "spacingMultiplier": 1.0, "rarityMultiplier": 1.0 }
  }
}
```

- `onlyInTerrainDiffusion`: set to `false` to also generate in other worlds. This is also needed to test with
  `/place feature` in a normal world.
- `spawnMobs` / `trapsEnabled`: turn off the canyon barricade's illagers or its TNT trap.
- `spacingMultiplier` (combined with `globalSpacingMultiplier`): scales the spacing grid. For example, 2.0 makes grid
  cells twice as wide, which gives about a quarter as many structures.
- `rarityMultiplier`: keeps each grid cell's attempt with probability 1 ÷ multiplier. For example, 2.0 halves the
  number of structures.

Spacing works like vanilla structure sets. The world is divided into cells of *spacing × spacing* chunks, and one
seed-chosen chunk per cell gets an attempt. That chunk then searches nearby for a site that meets the structure's
terrain rules, so real frequency is lower than the grid rate where terrain doesn't qualify.

Biomes come from the tags `#td_expeditions:has_expedition/<structure>`, and a data pack can edit them.

### Testing in game
```
/place feature td_expeditions:sky_watcher_observatory
/place feature td_expeditions:canyon_barricade
/loot give @s loot td_expeditions:chests/excavation
```
The site rules still apply. For example, the observatory needs a surface at Y ≥ 125, so stand somewhere suitable.

---

## Terrain Diffusion Vast Structures

Works in every world. A built-in, always-enabled datapack tunes vanilla structures for vast terrain:

- **More biomes:** villages, pillager outposts, ruined portals, trail ruins, igloos, swamp huts, desert pyramids and
  jungle temples are allowed in many more compatible biomes, including Terrain Diffusion's custom ones.
- **Foundations:** `beard_thin` for villages and the standard ruined portal; `beard_box` for outposts, desert pyramids
  and jungle temples.
- **Denser spacing:** about 30% lower spacing and separation (for example villages 34/8 → 24/6, ruined portals 40/15 →
  28/10, shipwrecks 24/4 → 17/3).
- **Explorer camps:** about 1 in 80 chunks on flat, dry ground. Each has a campfire, a ruin wall, a lantern post, a
  log bench and a supply barrel (`td_vast_structures:chests/explorer_camp`).

```
/place feature td_vast_structures:explorer_camp
/loot give @s loot td_vast_structures:chests/explorer_camp
```

---

## Building from source

Requires JDK 25. One Gradle build covers all modules.

```bash
./gradlew build
```

| Output | Path |
|---|---|
| Vast Structures | `td-vast-structures/build/libs/td-vast-structures-<version>+26.3.jar` |
| Expeditions | `td-expeditions/build/libs/td-expeditions-<version>+26.3.jar` |
| TD Core (library, already nested in both) | `td-core/build/libs/td-core-<version>+26.3.jar` |

To refresh `releases/` with the current drop-in jars:

```bash
./gradlew collectReleases
```

`./gradlew build` also runs headless worldgen tests. They boot Minecraft's registries with no game or server, then
generate every Expedition structure in a fake world across several seeds. They check for runtime errors, check that
every write stays inside the area a feature is allowed to modify, and check Terrain Diffusion id detection.

To dump the generated structures for review:

```bash
./gradlew :td-expeditions:test -Ptd.dumpDir=/tmp/td-dumps
```

To run a dev server (accept the Minecraft EULA in `run/eula.txt` on first launch):

```bash
./gradlew :td-expeditions:runServer
```

## Project layout

```
td-core/              Shared library (nested into both mods)
  build/StructurePlacer3D   rotated local frame, foundations, air carving, framed walls, trim, loot, mobs
  build/BlockPalette        weighted random block sets; build/Palettes: shared weathered palettes
  build/SiteSurvey          footprint height and slope sampling, downhill direction, site search
  world/TerrainDiffusionDetector, world/TdBiomeTags (#td_core:overworld_land, overworld_inland, terrain_diffusion)
td-vast-structures/   Vanilla structure tuning (built-in datapack) and explorer camps
td-expeditions/       The six Expedition structures, config, placement modifier, tests
releases/             Ready-to-use mod jars
build.gradle          Shared build logic for every module; gradle.properties holds all versions
```

### Minecraft 26.3 notes
- `worldgen/configured_feature` became `worldgen/feature`. A feature is a record implementing `Feature` with a
  `MapCodec` registered in `BuiltInRegistries.FEATURE_TYPE`; placement modifiers are registered the same way in
  `PLACEMENT_MODIFIER_TYPE`.
- Loot entries use `"modifier"` instead of `"functions"`.
- Entity types live in `EntityTypes`. Colored and weathering blocks are collections, for example
  `Blocks.WOOL.white()` and `Blocks.CUT_COPPER.weathering().oxidized()`.
- Data pack format: 121.

## License

[MIT](LICENSE)
