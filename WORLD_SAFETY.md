# Worlds must survive updates

An update of these mods must never break land that already exists, or leave a half-generated structure torn at its edge.

- **Big structures** (wonders and megastructures) are saved as a few numbers and built chunk by chunk by the current code.
  A released plan class must keep building the same blocks forever. To change a structure, keep the released class as
  `<Name>PlanV<n>` (see `AtlasPlanV1`), save a version number with new plans, and let `load` hand older plans to the old
  class. The same goes for shared helpers such as `StructurePlacer3D`, `BlockPalette` and `Sculpt`.
- `ReleasedPlansTest` checks this on every build: it rebuilds the plans in `released-plans.txt` and compares every block.
  Add lines for new versions (`./gradlew :td-expeditions:test --tests '*ReleasedPlansTest*' -Ptd.recordPlans=true` prints
  them); never change or remove one.
- **Names stay registered**: structure, feature, piece, loot table and saved-data ids, and the config keys.
- **Wonder sites** are saved in the world. A changed site rule only moves wonders that have no site yet; raise
  `AreaRule.version()` when a rule changes. New sites keep away from land that exists (`ExistingChunks`).
- New structures that would reach into older land are held back by Terrain Diffusion (3.26.8 and later).
