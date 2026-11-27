package io.github.tdmods.core.world;

import io.github.tdmods.core.TdCore;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;

/**
 * Biome tags shipped by td-core ({@code data/td_core/tags/worldgen/biome/}) so every TD mod shares one definition
 * of "land" instead of each re-listing every Overworld biome. All Terrain Diffusion biome entries are optional.
 */
public final class TdBiomeTags {
    /** Terrain Diffusion's custom biomes ({@code forest_sparse}, {@code taiga_sparse}, {@code snowy_taiga_sparse}). */
    public static final TagKey<Biome> TERRAIN_DIFFUSION = create("terrain_diffusion");
    /** Overworld land away from the coast: no oceans, rivers, beaches, stony shores or mushroom fields. */
    public static final TagKey<Biome> OVERWORLD_INLAND = create("overworld_inland");
    /** All Overworld land: {@link #OVERWORLD_INLAND} plus beaches, stony shores and mushroom fields. */
    public static final TagKey<Biome> OVERWORLD_LAND = create("overworld_land");

    private TdBiomeTags() {
    }

    private static TagKey<Biome> create(String path) {
        return TagKey.create(Registries.BIOME, TdCore.id(path));
    }
}
