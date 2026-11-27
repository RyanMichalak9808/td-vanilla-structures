# Changelog

All notable changes to this project are documented here.
The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project uses
[Semantic Versioning](https://semver.org/).

## [1.0.0] - 2026-11-27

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
