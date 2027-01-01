# Code map: Vast Structures, Expeditions, TD Core

Where things are and what to read for which change. Correct the lines your update touched; leave the rest alone.
Checked against bundle 1.4.16.

## Modules
- `td-core/`: shared library, nested in both mods.
- `td-vast-structures/`: changes to the game's own structures (a built-in data pack in `src/main/resources/resourcepacks/vast_structures/`) and the explorer camp.
- `td-expeditions/`: 4 wonders, 4 megastructures, 6 small structures, clue books.
- `td-bundle/`: packs both mods in one jar, no code.

Expeditions code: `td-expeditions/src/main/java/io/github/tdexpeditions/`. Core code: `td-core/src/main/java/io/github/tdmods/core/`.

## Read this for that change

| Change | Read first | Then, if needed |
|---|---|---|
| How a wonder looks | `world/wonder/` `BerkPlan`, `AtlasPlan`, `ArchivePlan` or `DwarvenPlan` | `world/wonder/Sculpt`; `WORLD_SAFETY.md`: released plans stay as they are |
| Where a wonder may stand | `world/wonder/WonderPlans`, `CliffSite` | core `unique/AreaSearch`, `SpiralSearch` |
| Worlds loading slowly, chunks waiting | core `unique/SearchPause`, `unique/UniqueStructures` | core `unique/SpawnChunks`, `ExistingChunks` |
| Boss and guard strength | `world/wonder/WonderGuardians` | core `guardian/GuardianBossController`, `GuardianSpec`; `world/wonder/GuardianUpdate` for existing worlds |
| Megastructures | `world/mega/` `GreatHallPlan`, `TitansStairwayPlan`, `ValleyAqueductPlan`, `CalderaColosseumPlan` | |
| Small structures | `world/structure/`, one file each | |
| Clue books, loot | `loot/WonderClueGenerator`, `data/td_expeditions/loot_table/` | |
| Settings | `config/ExpeditionsConfig` | |
| Explorer camp | `td-vast-structures/.../world/ExplorerCampFeature` | TTD's `overboost/TrailheadCamps` calls it |
| Villages, cities and other game structures | `resourcepacks/vast_structures/data/minecraft/` | |
| Working with TTD | core `world/TerrainDiffusionCompat`, `world/TdAltitude` | `api/WonderSitesApi` (read by TTD's explorer map) |
| Placing blocks, rotation | core `build/StructurePlacer3D` | |

## Key couplings
Only follow one of these if the signature, contract, config key or data format on the left changes.
- **Calls into TTD, by name:** `TerrainDiffusionCompat` -> `LocalTerrainProvider`, `TerrainColumns`, `WorldScaleManager`. Signatures must match exactly; a mismatch only logs a warning.
- **Called by TTD, by name:** `ExplorerCampFeature.placeAtTrailhead` and `WonderSitesApi.snapshot` (its map keys too; raise `apiVersion` if they change incompatibly).
- **Shared drawing code:** `StructurePlacer3D`, `BlockPalette`, `Sculpt`. A change alters released structures; run `ReleasedPlansTest`.
- **World generation threads:** `UniquePlacement` -> `UniqueStructures.startsAt` can make a chunk wait for a search. The search must never wait for that chunk in return.
- **Search threads:** `SpiralSearch`, `AreaSearch`, `CliffSite`, site rules. They need `SearchPause` and a clean stop in `SERVER_STOPPING`.
- **`WonderGuardians` -> `GuardianSpec` -> `GuardianUpdate`:** new numbers reach old worlds only with a new `SPEC_TAG`.

## Two Minecraft versions
Only the package `core.mc` differs: 26.2 copies in `mc26.2/td-core/java`. Data files are written in 26.3 form and converted by `gradle/mc-26.2.gradle`.

## Tests (`td-expeditions/src/test/`)
`ReleasedPlansTest` (released structures unchanged), `WonderTest` (boss strength), `MegastructureTest`, `StructureGenerationTest`, `SearchPauseTest`, `SpawnGateTest`, `TtdCompatTest`, `WonderSitesApiTest`.

## No need to reread
- `mc1.21.11/`: separate older port, not part of a normal update.
- `world/wonder/AtlasPlanV1`: frozen for old worlds.
- `releases/`, `docs/previews/`.
