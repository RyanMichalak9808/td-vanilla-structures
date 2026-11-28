package io.github.tdmods.core.structure;

import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Terrain heights available while a structure is being <em>planned</em> (structure-start time, before any chunk
 * exists). The game implementation asks the chunk generator for noise heights, which works anywhere, so a plan can
 * look 100+ blocks away; tests supply a height function instead.
 */
public interface TerrainSampler {
    /** Columns cached per sampler before the cache is reset. */
    int CACHE_LIMIT = 65_536;

    /** World Y of the first free block above the surface (water surfaces count as surface). */
    int surfaceY(int x, int z);

    /** True if the column's surface is water or lava rather than solid ground. */
    boolean isLiquid(int x, int z);

    /** World Y of the first free block above the solid floor (below any water); equals {@link #surfaceY} on land. */
    default int floorY(int x, int z) {
        return surfaceY(x, z);
    }

    /** Samples the chunk generator's noise for a structure being planned. Results are cached per column. */
    static TerrainSampler of(Structure.GenerationContext context) {
        return of(context.chunkGenerator(), context.randomState(), context.heightAccessor());
    }

    /** Samples a chunk generator directly (e.g. to search the world for a one-per-world structure site). */
    static TerrainSampler of(ChunkGenerator generator, RandomState randomState, LevelHeightAccessor heightAccessor) {
        Map<Long, int[]> cache = new ConcurrentHashMap<>();
        return new TerrainSampler() {
            private int[] column(int x, int z) {
                if (cache.size() > CACHE_LIMIT) {
                    cache.clear(); // long site searches sample far more columns than are ever revisited
                }
                return cache.computeIfAbsent(((long) x << 32) ^ (z & 0xffffffffL), key -> new int[]{
                        generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, randomState),
                        generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, heightAccessor, randomState)});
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

            @Override
            public int floorY(int x, int z) {
                return column(x, z)[1];
            }
        };
    }
}
