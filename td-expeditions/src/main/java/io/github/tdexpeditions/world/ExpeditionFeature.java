package io.github.tdexpeditions.world;

import io.github.tdexpeditions.Expedition;
import io.github.tdexpeditions.config.ExpeditionsConfig;
import io.github.tdmods.core.world.TdAltitude;
import io.github.tdmods.core.world.TerrainDiffusionDetector;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Base for every expedition structure. {@link #place} re-checks the Terrain Diffusion and config gates (so
 * {@code /place feature} and any other caller are covered too) and returns {@code false} immediately in non-Terrain
 * Diffusion worlds, before touching a single block.
 */
public interface ExpeditionFeature extends Feature {
    Expedition expedition();

    /**
     * Finds a site near {@code origin} and builds the structure; returns whether anything was placed. Height rules are
     * written for a scale-2 Terrain Diffusion world and go through {@code altitude} to fit the world's scale.
     */
    boolean generate(WorldGenLevel level, RandomSource random, BlockPos origin, TdAltitude altitude);

    /** As above with the heights as written (vanilla worlds, scale-2 Terrain Diffusion worlds, tests). */
    default boolean generate(WorldGenLevel level, RandomSource random, BlockPos origin) {
        return generate(level, random, origin, TdAltitude.AS_WRITTEN);
    }

    @Override
    default boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        ExpeditionsConfig config = ExpeditionsConfig.get();
        if (!config.isEnabled(expedition())) {
            return false;
        }
        if (config.onlyInTerrainDiffusion && !TerrainDiffusionDetector.isTerrainDiffusion(generator)) {
            return false;
        }
        return generate(level, random, origin, TdAltitude.of(generator, level));
    }
}
