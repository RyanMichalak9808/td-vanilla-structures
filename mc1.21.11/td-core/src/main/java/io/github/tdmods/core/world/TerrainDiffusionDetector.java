package io.github.tdmods.core.world;

import net.minecraft.resources.Identifier;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Detects whether a chunk generator belongs to a Terrain Diffusion world.
 *
 * <p>Terrain Diffusion (terrain-diffusion-mc / terrain-diffusion-mc_deforce) does not ship its own chunk generator
 * class: its world preset uses the vanilla {@code minecraft:noise} generator with Terrain Diffusion noise settings
 * ({@code terrain-diffusion-mc:terrain_diffusion}) and a Terrain Diffusion biome source
 * ({@code com.github.xandergos.terraindiffusionmc.world.TerrainDiffusionBiomeSource}). This detector therefore checks,
 * in order:
 * <ol>
 *   <li>the noise-settings key of a {@link NoiseBasedChunkGenerator} (the primary signal),</li>
 *   <li>the chunk generator's class name (future-proofs a dedicated Terrain Diffusion generator), and</li>
 *   <li>the biome source's class name.</li>
 * </ol>
 * {@code ChunkGenerator.codec()} and {@code BiomeSource.codec()} are protected in 26.3, so codec registry ids cannot
 * be queried from outside; the checks above cover the same ground. Results are cached per generator instance.
 */
public final class TerrainDiffusionDetector {
    private static final Logger LOGGER = LoggerFactory.getLogger("td_core");
    private static final Map<ChunkGenerator, Boolean> CACHE = Collections.synchronizedMap(new WeakHashMap<>());

    private TerrainDiffusionDetector() {
    }

    public static boolean isTerrainDiffusion(ChunkGenerator generator) {
        if (generator == null) {
            return false;
        }
        Boolean cached = CACHE.get(generator);
        if (cached != null) {
            return cached;
        }
        boolean result = detect(generator);
        CACHE.put(generator, result);
        LOGGER.info("Chunk generator {} ({}) is {}a Terrain Diffusion world", generator.getClass().getSimpleName(),
                describe(generator), result ? "" : "not ");
        return result;
    }

    private static boolean detect(ChunkGenerator generator) {
        if (generator instanceof NoiseBasedChunkGenerator noise) {
            boolean settingsMatch = noise.generatorSettings().unwrapKey()
                    .map(key -> isTerrainDiffusionId(key.identifier()))
                    .orElse(false);
            if (settingsMatch) {
                return true;
            }
        }
        if (isTerrainDiffusionClass(generator.getClass())) {
            return true;
        }
        BiomeSource biomeSource = generator.getBiomeSource();
        return biomeSource != null && isTerrainDiffusionClass(biomeSource.getClass());
    }

    /** {@code terrain-diffusion-mc:*}, {@code terrain_diffusion:*}, or any {@code *:terrain_diffusion*} id. */
    public static boolean isTerrainDiffusionId(Identifier id) {
        String namespace = id.getNamespace();
        return namespace.startsWith("terrain-diffusion")
                || namespace.startsWith("terrain_diffusion")
                || id.getPath().startsWith("terrain_diffusion");
    }

    private static boolean isTerrainDiffusionClass(Class<?> type) {
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            String name = c.getName().toLowerCase(Locale.ROOT);
            if (name.contains("terraindiffusion") || name.contains("terrain_diffusion")) {
                return true;
            }
        }
        return false;
    }

    private static String describe(ChunkGenerator generator) {
        if (generator instanceof NoiseBasedChunkGenerator noise) {
            return noise.generatorSettings().unwrapKey().map(key -> key.identifier().toString()).orElse("inline settings");
        }
        return generator.getBiomeSource().getClass().getName();
    }
}
