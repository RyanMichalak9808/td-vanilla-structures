package io.github.tdexpeditions;

import io.github.tdexpeditions.config.ExpeditionsConfig;
import io.github.tdexpeditions.loot.InjectWonderClueFunction;
import io.github.tdexpeditions.world.wonder.WonderPlans;
import io.github.tdexpeditions.world.ExpeditionFeatures;
import io.github.tdexpeditions.world.mega.ExpeditionMegaStructures;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Terrain Diffusion Expeditions: six procedural 3D surface structures that generate only in Terrain Diffusion worlds
 * (configurable). Built on td-core's StructurePlacer3D, shared with Terrain Diffusion Vast Structures.
 */
public final class TdExpeditions implements ModInitializer {
    public static final String MOD_ID = "td_expeditions";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ExpeditionsConfig.load();
        ExpeditionFeatures.register();
        ExpeditionMegaStructures.register();
        WonderPlans.register();
        InjectWonderClueFunction.register();
        LOGGER.info("Terrain Diffusion Expeditions initialized (onlyInTerrainDiffusion = {})",
                ExpeditionsConfig.get().onlyInTerrainDiffusion);
    }
}
