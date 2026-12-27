package io.github.tdexpeditions.world;

import io.github.tdexpeditions.Expedition;
import io.github.tdexpeditions.TdExpeditions;
import io.github.tdexpeditions.world.structure.AbandonedLumberMillFeature;
import io.github.tdexpeditions.world.structure.CanyonBarricadeFeature;
import io.github.tdexpeditions.world.structure.CliffMineEntranceFeature;
import io.github.tdexpeditions.world.structure.HighlandCairnFeature;
import io.github.tdexpeditions.world.structure.LeviathanRibcageFeature;
import io.github.tdexpeditions.world.structure.SkyWatcherObservatoryFeature;
import io.github.tdmods.core.mc.McFeature;
import io.github.tdmods.core.mc.McPlacementModifier;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.world.level.levelgen.GenerationStep;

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
    private static final Map<Expedition, ExpeditionFeature> FEATURES = new EnumMap<>(Map.of(
            Expedition.SKY_WATCHER_OBSERVATORY, new SkyWatcherObservatoryFeature(),
            Expedition.CLIFF_MINE_ENTRANCE, new CliffMineEntranceFeature(),
            Expedition.ABANDONED_LUMBER_MILL, new AbandonedLumberMillFeature(),
            Expedition.CANYON_BARRICADE, new CanyonBarricadeFeature(),
            Expedition.HIGHLAND_CAIRN, new HighlandCairnFeature(),
            Expedition.LEVIATHAN_RIBCAGE, new LeviathanRibcageFeature()));

    private ExpeditionFeatures() {
    }

    public static void register() {
        McPlacementModifier.register(TdExpeditions.id("expedition_placement"), ExpeditionPlacement.CODEC);

        for (Expedition expedition : Expedition.values()) {
            McFeature.register(expedition.identifier(), FEATURES.get(expedition));
            BiomeModifications.addFeature(BiomeSelectors.tag(expedition.biomeTag()),
                    GenerationStep.Decoration.SURFACE_STRUCTURES, expedition.placedFeature());
        }
    }
}
