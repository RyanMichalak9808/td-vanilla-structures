package io.github.tdmods.core.structure;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

import java.util.Collection;

/**
 * Keeps large structures clear of another mod's structures without a hard dependency: a structure set that is not
 * installed simply never blocks anything. Works on the placement grid alone (no terrain, no structure starts), so it
 * is cheap and gives the same answer during {@code /locate} and generation. A grid cell's potential start may still
 * be rejected by its own structure later; this errs on the side of keeping clear.
 */
public final class NearbyStructureSets {
    private NearbyStructureSets() {
    }

    /** True if any of {@code sets} may start a structure within {@code radiusChunks} chunks of the block column. */
    public static boolean nearPotentialStart(RegistryAccess access, long seed, Collection<Identifier> sets,
                                             int blockX, int blockZ, int radiusChunks) {
        if (sets.isEmpty()) {
            return false;
        }
        var registry = access.lookup(Registries.STRUCTURE_SET).orElse(null);
        if (registry == null) {
            return false;
        }
        for (Identifier id : sets) {
            StructureSet set = registry.getValue(id);
            if (set != null && set.placement() instanceof RandomSpreadStructurePlacement spread
                    && nearPotentialStart(spread, seed, blockX, blockZ, radiusChunks)) {
                return true;
            }
        }
        return false;
    }

    /** True if {@code placement} may start a structure within {@code radius} chunks of the block column. */
    public static boolean nearPotentialStart(RandomSpreadStructurePlacement placement, long seed, int blockX, int blockZ,
                                             int radius) {
        int cx = blockX >> 4, cz = blockZ >> 4;
        int spacing = placement.spacing();
        for (int gx = Math.floorDiv(cx - radius, spacing); gx <= Math.floorDiv(cx + radius, spacing); gx++) {
            for (int gz = Math.floorDiv(cz - radius, spacing); gz <= Math.floorDiv(cz + radius, spacing); gz++) {
                ChunkPos start = placement.getPotentialStructureChunk(seed, gx * spacing, gz * spacing);
                int dx = start.x() - cx, dz = start.z() - cz;
                if (dx * dx + dz * dz <= radius * radius) {
                    return true;
                }
            }
        }
        return false;
    }
}
