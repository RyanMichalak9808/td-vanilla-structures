package io.github.tdvaststructures.world;

import io.github.tdvaststructures.TDVastStructures;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import io.github.tdmods.core.world.TdBiomeTags;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

import java.util.function.Predicate;

/** Registers the explorer camp feature type and injects its placed feature into Overworld biomes. */
public final class ModFeatures {
    /**
     * Placed feature defined in {@code data/td_vast_structures/worldgen/placed_feature/explorer_camp.json}, which
     * points at the configured feature {@code data/td_vast_structures/worldgen/configured_feature/explorer_camp.json}.
     */
    public static final ResourceKey<PlacedFeature> EXPLORER_CAMP_PLACED =
            ResourceKey.create(Registries.PLACED_FEATURE, TDVastStructures.id("explorer_camp"));

    private ModFeatures() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.FEATURE, TDVastStructures.id("explorer_camp"), new ExplorerCampFeature());

        // All Overworld land (td-core's shared #td_core:overworld_land tag), plus any non-water biome the active
        // Overworld biome source can produce (catches Terrain Diffusion's custom biomes even if a pack edits tags).
        Predicate<BiomeSelectionContext> overworldLand = BiomeSelectors.tag(TdBiomeTags.OVERWORLD_LAND)
                .or(BiomeSelectors.foundInOverworld()
                        .and(BiomeSelectors.tag(BiomeTags.IS_OCEAN).negate())
                        .and(BiomeSelectors.tag(BiomeTags.IS_RIVER).negate()));

        BiomeModifications.addFeature(overworldLand, GenerationStep.Decoration.SURFACE_STRUCTURES, EXPLORER_CAMP_PLACED);
    }
}
