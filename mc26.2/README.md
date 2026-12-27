# Minecraft 26.2 build

`./gradlew build -Pmc=26.2` builds the same mods, with the same version numbers, for Minecraft 26.2. Without `-Pmc` the build targets 26.3.
Jars for 26.2 end up in each module's `build/mc26.2/libs/`, so the two builds do not overwrite each other.

- `gradle.properties`: the Minecraft and Fabric API versions for 26.2.
- `td-core/java`: 26.2 copies of the package `io.github.tdmods.core.mc`, the only classes that touch parts of Minecraft
  that differ between the two versions (features, placement modifiers and structure placements). Keep both copies in step.
- `../gradle/mc-26.2.gradle`: swaps those classes in and rewrites the data files from the 26.3 format to the 26.2 one
  (loot tables, features, spawn lists, tags with biomes that 26.2 does not have, and the data pack format).
