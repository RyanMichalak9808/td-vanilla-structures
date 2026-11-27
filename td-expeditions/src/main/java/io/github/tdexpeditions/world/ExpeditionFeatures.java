package io.github.tdexpeditions.world;

import com.mojang.serialization.MapCodec;
import io.github.tdexpeditions.Expedition;
import io.github.tdexpeditions.TdExpeditions;
import io.github.tdexpeditions.world.structure.AbandonedLumberMillFeature;
import io.github.tdexpeditions.world.structure.CanyonBarricadeFeature;
import io.github.tdexpeditions.world.structure.CliffMineEntranceFeature;
import io.github.tdexpeditions.world.structure.HighlandCairnFeature;
import io.github.tdexpeditions.world.structure.LeviathanRibcageFeature;
import io.github.tdexpeditions.world.structure.SkyWatcherObservatoryFeature;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.Feature;

import java.util.EnumMap;
import java.util.Map;

/**
 * Registers the six feature types and the {@code td_expeditions:expedition_placement} modifier, and injects each
 * placed feature into the biomes of its {@code #td_expeditions:has_expedition/<id>} tag at SURFACE_STRUCTURES.
 *
 * <p>Biome injection happens in every world, but in non-Terrain Diffusion worlds the placement modifier emits no
 * positions and the feature refuses to run, so no block is ever touched there.
 */
public final class ExpeditionFeatures {
    private static final Map<Expedition, MapCodec<? extends Feature>> TYPES = new EnumMap<>(Map.of(
            Expedition.SKY_WATCHER_OBSERVATORY, SkyWatcherObservatoryFeature.CODEC,
            Expedition.CLIFF_MINE_ENTRANCE, CliffMineEntranceFeature.CODEC,
            Expedition.ABANDONED_LUMBER_MILL, AbandonedLumberMillFeature.CODEC,
            Expedition.CANYON_BARRICADE, CanyonBarricadeFeature.CODEC,
            Expedition.HIGHLAND_CAIRN, HighlandCairnFeature.CODEC,
            Expedition.LEVIATHAN_RIBCAGE, LeviathanRibcageFeature.CODEC));

    private ExpeditionFeatures() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.PLACEMENT_MODIFIER_TYPE, TdExpeditions.id("expedition_placement"),
                ExpeditionPlacement.CODEC);

        for (Expedition expedition : Expedition.values()) {
            Registry.register(BuiltInRegistries.FEATURE_TYPE, expedition.identifier(), TYPES.get(expedition));
            BiomeModifications.addFeature(BiomeSelectors.tag(expedition.biomeTag()),
                    GenerationStep.Decoration.SURFACE_STRUCTURES, expedition.placedFeature());
        }
    }
}
