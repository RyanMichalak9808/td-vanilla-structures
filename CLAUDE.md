# Vast Structures, Expeditions and TD Core

Fabric mods for Minecraft 26.2 and 26.3, Java 25, no mappings. Versions are in `gradle.properties`. `mc1.21.11/` is a separate older port.

## Build and test
- 26.3: `./gradlew build`. 26.2: `./gradlew build -Pmc=26.2` (copies in `mc26.2/`).
- Release: `python3 tools/package-release.py`, then `tools/check-merged-jar.py`. Each bundle gets a row in CHANGELOG.md's "Which version is which" table.
- `tools/merge_versions.py` is the same file as in the TTD repo; keep them in step.

## Where things are
Read `CODE_MAP.md` first: which files to open for which change, key couplings, and what not to reread.

## Traps
- `ReleasedPlansTest` compares every released structure plan block by block. To change a plan, keep the old class as `<Name>PlanV<n>`; see `WORLD_SAFETY.md`.
- Site rule changed: raise `AreaRule.version()`. Boss numbers changed (`WonderGuardians`): raise `GuardianBossController.SPEC_TAG`.
- Heights in Expeditions are written for TTD world scale 2; `TdAltitude` converts them.
- Don't read chunks in bulk: with Intercooler each read loads a whole region into memory.
- Built-in packs sit in a nested mod: look in `ModContainer.getContainedMods()` too.
