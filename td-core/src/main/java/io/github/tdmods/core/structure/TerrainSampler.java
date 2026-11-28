package io.github.tdmods.core.structure;

import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.HashMap;
import java.util.Map;

/**
 * Terrain heights available while a structure is being <em>planned</em> (structure-start time, before any chunk
 * exists). The game implementation asks the chunk generator for noise heights, which works anywhere, so a plan can
 * look 100+ blocks away; tests supply a height function instead.
 */
public interface TerrainSampler {
    /** World Y of the first free block above the surface (water surfaces count as surface). */
    int surfaceY(int x, int z);

    /** True if the column's surface is water or lava rather than solid ground. */
    boolean isLiquid(int x, int z);

    /** Samples the chunk generator's noise for a structure being planned. Results are cached per column. */
    static TerrainSampler of(Structure.GenerationContext context) {
        Map<Long, int[]> cache = new HashMap<>();
        return new TerrainSampler() {
            private int[] column(int x, int z) {
                return cache.computeIfAbsent(((long) x << 32) ^ (z & 0xffffffffL), key -> new int[]{
                        context.chunkGenerator().getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG,
                                context.heightAccessor(), context.randomState()),
                        context.chunkGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG,
                                context.heightAccessor(), context.randomState())});
            }

            @Override
            public int surfaceY(int x, int z) {
                return column(x, z)[0];
            }

            @Override
            public boolean isLiquid(int x, int z) {
                int[] c = column(x, z);
                return c[0] != c[1];
            }
        };
    }
}
