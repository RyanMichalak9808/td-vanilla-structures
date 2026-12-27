package io.github.tdvaststructures;

import io.github.tdvaststructures.world.ModFeatures;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Terrain Diffusion Vast Structures.
 *
 * <p>Two halves:
 * <ul>
 *   <li>A built-in, always-enabled datapack ({@code resourcepacks/vast_structures}) that overrides vanilla
 *       structure biome tags, structure terrain adaptation and ancient city depth so vanilla structures
 *       generate reliably across Terrain Diffusion's very large, steep landscapes.</li>
 *   <li>A small "explorer camp" surface feature with its own loot table, injected into every Overworld biome.</li>
 * </ul>
 */
public final class TDVastStructures implements ModInitializer {
    public static final String MOD_ID = "td_vast_structures";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /** Id of the built-in datapack; its files live at {@code resourcepacks/vast_structures/} inside the jar. */
    public static final Identifier BUILTIN_PACK_ID = id("vast_structures");
    private static final String BUILTIN_PACK_META = "resourcepacks/vast_structures/pack.mcmeta";

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModFeatures.register();
        registerBuiltinDatapack();
        LOGGER.info("Terrain Diffusion Vast Structures initialized");
    }

    private static void registerBuiltinDatapack() {
        ModContainer container = FabricLoader.getInstance().getModContainer(MOD_ID)
                .orElseThrow(() -> new IllegalStateException("Mod container for " + MOD_ID + " not found"));
        // The jar for several Minecraft versions keeps each version's copy of the pack in a nested mod, and only
        // the one for the running version is loaded (tools/merge_versions.py).
        if (container.findPath(BUILTIN_PACK_META).isEmpty()) {
            container = container.getContainedMods().stream()
                    .filter(mod -> mod.findPath(BUILTIN_PACK_META).isPresent())
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException(BUILTIN_PACK_META + " not found in " + MOD_ID));
        }

        // Fabric API 26.3's successor to ResourceManagerHelper.registerBuiltinResourcePack(...,
        // ResourcePackActivationType.ALWAYS_ENABLED); the v0 helper is deprecated and simply delegates here.
        // ALWAYS_ENABLED: active on every world (new and existing) and cannot be switched off in the pack screen.
        boolean registered = ResourceLoader.registerBuiltinPack(
                BUILTIN_PACK_ID,
                container,
                Component.translatable("pack.td_vast_structures.vast_structures"),
                PackActivationType.ALWAYS_ENABLED);

        if (!registered) {
            LOGGER.error("Failed to register built-in datapack {}; vanilla structure overrides will not apply", BUILTIN_PACK_ID);
        }
    }
}
