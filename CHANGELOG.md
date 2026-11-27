# Changelog

All notable changes to this project are documented here.
The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and each mod uses
[Semantic Versioning](https://semver.org/). All releases target Minecraft 26.3 (Fabric Loader 0.20.1, Fabric API
0.167.0+26.3, Java 25).

## 2026-11-27: Terrain Diffusion Expeditions 1.0.0, Vast Structures 1.0.1, TD Core 1.0.0

### Added
- **Terrain Diffusion Expeditions 1.0.0** (`td_expeditions`), a new mod with six procedural 3D structures that
  generate only in Terrain Diffusion worlds by default:
  - Sky-Watcher Observatory, on peaks at Y ≥ 125, about 1 per 48×48 chunks.
  - Dwarven Cliffside Mine Entrance, on steep slopes at Y 70–160, about 1 per 28×28 chunks.
  - Abandoned River Lumber Mill, on flat forest, taiga and river land at Y 60–95, about 1 per 32×32 chunks.
  - Canyon Ambush Barricade, in valleys and passes at Y 62–115, about 1 per 30×30 chunks. It has a tripwire TNT trap
    and persistent illager guards.
  - Highland Cairn & Traveler's Bunker, on plains, meadows and hills at Y 85–140, about 1 per 16×16 chunks.
  - Leviathan Ribcage Excavation, in deserts, badlands, plains and stony shores, about 1 per 52×52 chunks.
  - A loot table for each structure: `td_expeditions:chests/observatory`, `cliff_mine`, `lumber_mill`,
    `canyon_barricade`, `traveler_bunker` and `excavation`.
  - `config/td_expeditions.json` with `onlyInTerrainDiffusion`, `spawnMobs`, `trapsEnabled`, a global spacing
    multiplier, and per-structure `enabled`, `spacingMultiplier` and `rarityMultiplier`.
  - Biome tags `#td_expeditions:has_expedition/<structure>`, which data packs can customize.
  - Headless worldgen tests that run as part of `./gradlew build`.
- **TD Core 1.0.0** (`td_core`), a shared library nested inside both mods:
  - `StructurePlacer3D`: 4-way rotation of positions and block states, a downward foundation skirt, an air-carving
    envelope, framed walls with recessed infill, stair trim, ruin decay, and loot container and mob helpers.
  - `BlockPalette`, shared weathered `Palettes`, and `SiteSurvey` (footprint heights, slope, liquid detection, downhill
    direction, site search).
  - `TerrainDiffusionDetector`, and shared biome tags `#td_core:overworld_land`, `#td_core:overworld_inland` and
    `#td_core:terrain_diffusion`.
- `releases/` now contains the Expeditions jar.

### Changed
- **Vast Structures 1.0.1**: the explorer camp now uses TD Core's shared structure engine. The camp design and its
  placement rules are unchanged; random layout details in newly generated chunks may differ from 1.0.0.
- Vast Structures' all-land biome tags for pillager outposts and ruined portals now reference the shared
  `#td_core:overworld_inland` and `#td_core:overworld_land` tags. They cover the same biomes as before.
- The repository is now a multi-project Gradle build (`td-core`, `td-vast-structures`, `td-expeditions`) with one
  shared toolchain and version file.
- `releases/td-vast-structures-1.0.0+26.3.jar` has been replaced by 1.0.1, so the folder never holds two versions of
  the same mod.

## [1.0.0] - 2026-11-27: Terrain Diffusion Vast Structures

First release, for Minecraft 26.3 (Fabric Loader 0.20.1, Fabric API 0.167.0+26.3, Java 25).

### Added
- Built-in datapack `td_vast_structures:vast_structures`, always enabled on every world, with no manual
  datapack install.
- Broader vanilla structure biome tags (`has_structure/*`) for all five villages, pillager outposts, standard
  and mountain ruined portals, trail ruins, igloos, swamp huts, desert pyramids, and jungle temples.
- Terrain Diffusion's `forest_sparse`, `taiga_sparse`, and `snowy_taiga_sparse` biomes added to
  `#minecraft:is_overworld`, `#minecraft:is_forest`, and `#minecraft:is_taiga` (optional, so worlds without
  Terrain Diffusion still load).
- Terrain adaptation for steep terrain: `beard_thin` for villages and the standard ruined portal, and
  `beard_box` for the pillager outpost, desert pyramid, and jungle temple.
- About 30% denser spacing for villages, pillager outposts, ruined portals, trail ruins, desert pyramids,
  jungle temples, igloos, swamp huts, and shipwrecks.
- Explorer camp surface feature (`td_vast_structures:explorer_camp`): a campfire, ruin wall, lantern post,
  log bench, and supply barrel. Placed in about 1 in 80 chunks of Overworld land, only on dry and fairly
  flat ground.
- Explorer camp loot table (`td_vast_structures:chests/explorer_camp`) with food, torches, coal, copper and
  iron ingots, compasses, empty maps, worn boots, and rare emeralds and golden apples.

[1.0.0]: https://github.com/RyanMichalak9808/td-vanilla-structures/releases/tag/v1.0.0
