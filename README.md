# td-vanilla-structures

Fabric mods for **Minecraft 26.3** that make the vast, realistic landscapes of
[Terrain Diffusion](https://github.com/deforcy/terrain-diffusion-mc_deforce) worth exploring.

| Mod | Jar | What it does |
|---|---|---|
| **Terrain Diffusion Vast Structures** (`td_vast_structures`) | [`releases/td-vast-structures-1.0.2+26.3.jar`](releases/td-vast-structures-1.0.2+26.3.jar) | Vanilla structures in many more biomes, foundations on steep terrain, denser spacing, plus explorer camps. Works in **every** world. |
| **Terrain Diffusion Expeditions** (`td_expeditions`) | [`releases/td-expeditions-1.1.0+26.3.jar`](releases/td-expeditions-1.1.0+26.3.jar) | Six procedural 3D structures and four multi-chunk megastructures. Generates **only in Terrain Diffusion worlds** (configurable). |

Install either mod or both. They share a library, **TD Core** (`td_core`), which is nested inside each jar, so you
never install it separately. With both mods installed, Fabric loads one copy (the newest).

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

### Megastructures

Four multi-chunk structures, generated chunk by chunk like villages and woodland mansions.

| Megastructure | Where | Spacing | Loot |
|---|---|---|---|
| **Mountain Great Hall & Cliffside Clan Village** | A mountainside with a cliff facing a valley; the mountain must be at least 5 blocks thicker than the vault over the whole rear of the hall | 1 per 64×64 chunks | Vault: gold, emeralds, diamonds, goat horns, enchanted axes and books, golden apples |
| **Titan's Stairway & Sky-Citadel** | A summit above Y 150 with a slope that drops 60–80 blocks | 1 per 56×56 chunks | Enchanted books and iron armor, diamonds, emeralds, experience bottles, spyglass |
| **Great Valley Aqueduct & Sunken Reservoir Fortress** | A valley 60–120 blocks wide whose sides climb at least 22 blocks | 1 per 60×60 chunks | Barracks: provisions, arrows, iron weapons, shields, crossbows; armory: canyon-barricade gear |
| **Hollow Caldera Colosseum** | A plateau or highland basin at Y ≥ 80 that is flat to within 14 blocks across 52 | 1 per 56×56 chunks | Champion's vault: enchanted diamond sword and armor, netherite scrap, totem of undying, (enchanted) golden apples |

<table>
<tr>
<td><img src="docs/previews/great_hall.png" alt="Great Hall" width="420"></td>
<td><img src="docs/previews/titans_stairway.png" alt="Titan's Stairway" width="420"></td>
</tr>
<tr>
<td><img src="docs/previews/valley_aqueduct.png" alt="Valley Aqueduct" width="420"></td>
<td><img src="docs/previews/caldera_colosseum.png" alt="Caldera Colosseum" width="420"></td>
</tr>
</table>

*Previews show only the blocks each structure places, on synthetic test terrain, with natural rock and foundation
fill hidden.*

- **Great Hall:** a grand hall carved into the mountain. Its interior is 21 wide, 32 deep and 14 tall: straight walls
  rise to y 7, then a timber barrel vault with dark-oak arch ribs on stripped-spruce pilasters reaches y 13. Inside:
  - a 5×5 campfire hearth whose 3×3 chimney is carved up to the mountain surface;
  - two long banquet tables with benches, cakes, candles and lanterns, and spear racks along the walls;
  - a two-step throne dais with gold and soul braziers, and a treasure vault behind the back wall;
  - an armorer, weaponsmith, butcher, fisherman and cartographer working at their job blocks, plus iron golems.

  Outside, a 9-tall timber portal juts from a stone facade with hanging soul braziers. Two 23-block deepslate totems
  with carved glowing-eyed faces and bone ram horns flank it, in front of a cantilevered plaza on stilts. The village
  has 6–10 buildings (longhouses, a smithy, a fish-drying platform and a livestock pen), each on its own log stilts,
  linked to the plaza by auto-graded walkways and bridges.
- **Titan's Stairway:** a 9-wide weathered stone-brick staircase climbing 60–80 blocks in 10-block flights. Each
  15-wide landing is a switchback turn guarded by statues, and every 20 blocks of height a crenellated gatehouse with a
  raised portcullis spans the stair. At the top is a 28×28 ruined citadel: crumbling curtain walls and corner towers,
  a well, and a three-storey keep with loot.
- **Valley Aqueduct:** two tiers of Roman arches (15-tall lower arches) carry a water channel across the valley. A
  30×25 fortified bastion on the far cliff takes in the water through a water-gate. It holds a sunken reservoir
  courtyard, three-storey barracks with bunks, an armory, and a waterwheel room.
- **Caldera Colosseum:** a 50×50 amphitheatre with a sand arena and eight tiers of stone seating. An arched outer
  colonnade opens onto an ambulatory corridor, and two gates have raised portcullises. Beneath the arena are barred
  gladiator cells, an armory and the champion's vault behind an iron door.

#### Cave-proofing for interiors dug into terrain
Cave carvers and aquifers run before structures are placed, so a large hall dug into a mountain could open into caves.
The hall and the colosseum's underground complex prevent that:
1. **Structural shell:** the interior plus a 3-block margin is sealed before carving. Below the surface, every cave,
   aquifer pocket or ravine cell becomes stone, andesite, tuff or deepslate, while natural rock is kept. Above the
   surface (a thin peak or the cliff face) the shell is stone-brick masonry, so the interior is always fully enclosed.
2. **Solid floor pad:** three layers under the whole footprint (deepslate, cobblestone, then polished andesite with a
   spruce aisle).
3. **Minimum mountain depth:** before placing the Great Hall, terrain at the back and back corners must be at least 5
   blocks above the vault ceiling.
4. **Slope-stepping village:** each building samples its own terrain height and stands on log stilts down to the rock,
   instead of a flattened shelf.

### Feature structures

Six smaller structures, each built in 3D with weathered block palettes, recessed walls behind structural pillars,
stair and slab trim, foundations down to solid ground, and air carved out of hillsides.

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
<td><img src="docs/previews/sky_watcher_observatory.png" alt="Sky-Watcher Observatory" width="280"></td>
<td><img src="docs/previews/cliff_mine_entrance.png" alt="Cliff Mine Entrance" width="280"></td>
<td><img src="docs/previews/abandoned_lumber_mill.png" alt="Abandoned Lumber Mill" width="280"></td>
</tr>
<tr>
<td><img src="docs/previews/canyon_barricade.png" alt="Canyon Barricade" width="280"></td>
<td><img src="docs/previews/highland_cairn.png" alt="Highland Cairn" width="280"></td>
<td><img src="docs/previews/leviathan_ribcage.png" alt="Leviathan Ribcage" width="280"></td>
</tr>
</table>

The canyon barricade hides a **tripwire with TNT** under its gate posts and is guarded by **2–3 persistent pillagers or
vindicators**.

### Terrain Diffusion only
By default Expeditions never touches a non-Terrain Diffusion world (Default, Superflat, Large Biomes, Amplified,
...):

- **Feature structures:** the placement modifier emits no positions there, and each structure's `place()` repeats the
  check before placing a single block.
- **Megastructures:** planning stops before any terrain is even sampled, so `/locate` can't find them there.

Terrain Diffusion has no chunk generator class of its own. Its world preset uses the vanilla `minecraft:noise`
generator with Terrain Diffusion noise settings (`terrain-diffusion-mc:terrain_diffusion`) and a Terrain Diffusion
biome source. TD Core's `TerrainDiffusionDetector` checks the noise-settings key, then the generator and biome-source
class names, and caches the result.

### Configuration: `config/td_expeditions.json`
Created on first launch; new entries are added automatically on upgrade.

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
  },
  "megastructures": {
    "great_hall":        { "enabled": true, "rarityMultiplier": 1.0 },
    "titans_stairway":   { "enabled": true, "rarityMultiplier": 1.0 },
    "valley_aqueduct":   { "enabled": true, "rarityMultiplier": 1.0 },
    "caldera_colosseum": { "enabled": true, "rarityMultiplier": 1.0 }
  }
}
```

- `onlyInTerrainDiffusion`: set to `false` to also generate in other worlds. You also need this to test with
  `/place` or `/locate` in a normal world.
- `spawnMobs`: the barricade's illagers, and the Great Hall's villagers, iron golems and livestock.
- `trapsEnabled`: the barricade's TNT trap.
- `spacingMultiplier` (feature structures, combined with `globalSpacingMultiplier`): scales the spacing grid. For
  example, 2.0 makes cells twice as wide, which gives about a quarter as many structures.
- `rarityMultiplier`: keeps each attempt with probability 1 ÷ multiplier. For example, 2.0 halves the count.
- Megastructure spacing is set by vanilla structure sets in `data/td_expeditions/worldgen/structure_set/`, which a data
  pack can override. That keeps `/locate structure` working for them.

Feature structures use a spacing grid like vanilla structure sets: one seed-chosen chunk per *spacing × spacing*
cell gets an attempt, then searches nearby for a site that meets the structure's terrain rules. Real frequency is
lower wherever the terrain doesn't qualify. Biomes come from data-pack-editable tags:
`#td_expeditions:has_expedition/<structure>` and `#td_expeditions:has_megastructure/<structure>`.

### Testing in game
```
/locate structure td_expeditions:valley_aqueduct
/place structure td_expeditions:caldera_colosseum
/place feature td_expeditions:sky_watcher_observatory
/loot give @s loot td_expeditions:chests/colosseum_vault
```
Site rules still apply. A megastructure only generates where its planner finds suitable terrain near the given
chunk.

---

## Terrain Diffusion Vast Structures

Works in every world. A built-in, always-enabled datapack tunes vanilla structures for vast terrain:

- **More biomes:** villages, pillager outposts, ruined portals, trail ruins, igloos, swamp huts, desert pyramids and
  jungle temples are allowed in many more compatible biomes, including Terrain Diffusion's custom ones.
- **Foundations:** `beard_thin` for villages and the standard ruined portal; `beard_box` for outposts, desert pyramids
  and jungle temples.
- **Denser spacing:** about 30% lower spacing and separation (for example villages 34/8 → 24/6).
- **Explorer camps:** about 1 in 80 chunks on flat, dry ground. Each has a campfire, a ruin wall, a lantern post, a
  log bench and a supply barrel.

---

## TD Core (shared library)

Everything structural is shared rather than duplicated:

- **`StructurePlacer3D`:**
  - a rotated local frame (4-way rotation of positions and block states);
  - foundations (`fillFoundationDownward`), air carving (`carveInteriorAir`) and cave-proof shells
    (`encaseAndCarve`);
  - framed walls with recessed infill (`framedBox`), stair trim, ruin decay, auto-graded walkways and bridges
    (`walkway`), loot containers and entity spawning;
  - three modes: *feature*, *clipped* (one chunk at a time) and *measuring* (computes bounds without a world).
- **Position-seeded randomness:** palette picks, decay and loot seeds come from each block's position, so a structure
  built chunk by chunk is identical to one built in a single pass.
- **`PlannedStructure`, `PlannedPiece`, `StructurePlan`:** a multi-chunk structure is planned once from terrain noise
  (`TerrainSampler`), saved with the world, and rebuilt per chunk. Plans reaching beyond Minecraft's 8-chunk
  structure-reference range are rejected, so no part of a structure can silently go missing.
- **Other shared pieces:**
  - `BlockPalette` and the shared weathered `Palettes`;
  - `SiteSurvey` for slope and liquid checks, downhill direction and site search;
  - `Builders` (the waterwheel shared by the lumber mill and the aqueduct);
  - `TerrainDiffusionDetector`, and the shared land biome tags `#td_core:overworld_land`,
    `#td_core:overworld_inland` and `#td_core:terrain_diffusion`.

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

`./gradlew build` also runs headless worldgen tests that boot Minecraft's registries with no game or server:
- Every feature structure is generated across several seeds, checking for runtime errors and that writes stay inside
  the feature area.
- Every megastructure is planned on synthetic terrain. The test checks that a single-pass build matches the union of
  per-chunk builds block for block, that all writes stay inside the measured bounds and the reference range, that the
  plan survives a save/load round trip, and that flat lowland is rejected.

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
  build/              StructurePlacer3D, BlockPalette, Palettes, SiteSurvey, Builders
  structure/          PlannedStructure, PlannedPiece, StructurePlan(s), TerrainSampler, LocalTerrain
  world/              TerrainDiffusionDetector, TdBiomeTags
td-vast-structures/   Vanilla structure tuning (built-in datapack) and explorer camps
td-expeditions/       Expeditions: feature structures (world/structure), megastructures (world/mega), config, tests
releases/             Ready-to-use mod jars
build.gradle          Shared build logic for every module; gradle.properties holds all versions
```

### Minecraft 26.3 notes
- `worldgen/configured_feature` became `worldgen/feature`. A feature is a record implementing `Feature` with a
  `MapCodec` registered in `BuiltInRegistries.FEATURE_TYPE`; placement modifiers are registered the same way.
- Loot entries use `"modifier"` instead of `"functions"`.
- Entity types live in `EntityTypes`. Colored and weathering blocks are collections, for example
  `Blocks.WOOL.white()`, `Blocks.BED.red()` and `Blocks.CUT_COPPER.weathering().oxidized()`.
- Data pack format: 121.

## License

[MIT](LICENSE)
