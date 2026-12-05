package io.github.tdmods.core.world;

import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;

/**
 * Maps a height written for the default Terrain Diffusion world (scale 2) to the same terrain in the current world.
 *
 * <p>Terrain Diffusion stretches every height above sea level by the world scale: the same ridge rises three times as
 * far above sea level at scale 6 as at scale 2. Below sea level nothing moves. Structure rules such as "a cliff
 * between Y 135 and 230" were tuned at scale 2, so they are rescaled here to keep picking the same kind of terrain at
 * every scale. Worlds without Terrain Diffusion use the heights as written.
 */
public record TdAltitude(int scale) {
    public static final int SEA_LEVEL = 63;
    /** The scale the TD mods' height rules were written for (Terrain Diffusion's default). */
    public static final int BASELINE_SCALE = 2;
    /** Heights as written: vanilla worlds, scale-2 Terrain Diffusion worlds and tests. */
    public static final TdAltitude AS_WRITTEN = new TdAltitude(BASELINE_SCALE);

    public static TdAltitude of(ChunkGenerator generator, LevelHeightAccessor level) {
        if (!TerrainDiffusionDetector.isTerrainDiffusion(generator)) {
            return AS_WRITTEN;
        }
        int scale = TerrainDiffusionCompat.worldScale(level);
        return scale == BASELINE_SCALE ? AS_WRITTEN : new TdAltitude(scale);
    }

    /** The world Y of {@code y}, a height written for a scale-2 world. */
    public int y(int y) {
        if (scale == BASELINE_SCALE || y <= SEA_LEVEL) {
            return y;
        }
        return SEA_LEVEL + (int) Math.round((y - SEA_LEVEL) * (double) scale / BASELINE_SCALE);
    }

    /** A vertical distance (relief, margin) written for a scale-2 world. */
    public int span(int blocks) {
        return scale == BASELINE_SCALE ? blocks : (int) Math.round(blocks * (double) scale / BASELINE_SCALE);
    }
}
