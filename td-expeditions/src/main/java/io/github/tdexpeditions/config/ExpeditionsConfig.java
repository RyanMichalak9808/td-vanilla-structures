package io.github.tdexpeditions.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import io.github.tdexpeditions.Expedition;
import io.github.tdexpeditions.Megastructure;
import io.github.tdexpeditions.TdExpeditions;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * {@code config/td_expeditions.json}. Loaded once at startup; missing entries are filled with defaults and the file is
 * rewritten, so new structures appear in existing configs automatically.
 *
 * <pre>{@code
 * {
 *   "onlyInTerrainDiffusion": true,   // false = also generate in Default/Superflat/Large Biomes/Amplified worlds
 *   "spawnMobs": true,                // barricade illagers; Great Hall villagers, golems and livestock
 *   "trapsEnabled": true,             // canyon barricade tripwire + TNT
 *   "globalSpacingMultiplier": 1.0,   // scales every feature structure's spacing
 *   "structures": {
 *     "sky_watcher_observatory": { "enabled": true, "spacingMultiplier": 1.0, "rarityMultiplier": 1.0 },
 *     ...
 *   },
 *   "megastructures": {
 *     "great_hall": { "enabled": true, "rarityMultiplier": 1.0 },
 *     ...
 *   }
 * }
 * }</pre>
 * {@code spacingMultiplier} scales the grid cell (2.0 = cells twice as wide, about a quarter as many structures);
 * {@code rarityMultiplier} keeps each cell's attempt with probability {@code 1 / rarityMultiplier}.
 */
public final class ExpeditionsConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static volatile ExpeditionsConfig instance = new ExpeditionsConfig();

    public boolean onlyInTerrainDiffusion = true;
    public boolean spawnMobs = true;
    public boolean trapsEnabled = true;
    public double globalSpacingMultiplier = 1.0;
    public Map<String, StructureSettings> structures = new LinkedHashMap<>();
    public Map<String, MegastructureSettings> megastructures = new LinkedHashMap<>();

    public static final class StructureSettings {
        public boolean enabled = true;
        public double spacingMultiplier = 1.0;
        public double rarityMultiplier = 1.0;
    }

    /**
     * Megastructures are real structures placed by vanilla structure sets, so their spacing lives in
     * {@code data/td_expeditions/worldgen/structure_set/*.json} (data-pack editable) rather than here.
     */
    public static final class MegastructureSettings {
        public boolean enabled = true;
        public double rarityMultiplier = 1.0;
    }

    public static ExpeditionsConfig get() {
        return instance;
    }

    public MegastructureSettings settings(Megastructure megastructure) {
        return megastructures.computeIfAbsent(megastructure.id(), id -> new MegastructureSettings());
    }

    public boolean isEnabled(Megastructure megastructure) {
        return settings(megastructure).enabled;
    }

    public double rarityMultiplier(Megastructure megastructure) {
        return clamp(settings(megastructure).rarityMultiplier, 1.0, 1000.0);
    }

    public StructureSettings settings(Expedition expedition) {
        return structures.computeIfAbsent(expedition.id(), id -> new StructureSettings());
    }

    public boolean isEnabled(Expedition expedition) {
        return settings(expedition).enabled;
    }

    /** Effective grid spacing multiplier for one structure (global x per-structure, clamped to 0.1..20). */
    public double spacingMultiplier(Expedition expedition) {
        return clamp(globalSpacingMultiplier * settings(expedition).spacingMultiplier, 0.1, 20.0);
    }

    public double rarityMultiplier(Expedition expedition) {
        return clamp(settings(expedition).rarityMultiplier, 1.0, 1000.0);
    }

    public static void load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve(TdExpeditions.MOD_ID + ".json");
        ExpeditionsConfig config = null;
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path)) {
                config = GSON.fromJson(reader, ExpeditionsConfig.class);
            } catch (IOException | JsonParseException e) {
                TdExpeditions.LOGGER.error("Could not read {}; using defaults (the file is left untouched)", path, e);
                instance = withDefaults(new ExpeditionsConfig());
                return;
            }
        }
        config = withDefaults(config == null ? new ExpeditionsConfig() : config);
        instance = config;

        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path)) {
                GSON.toJson(config, writer);
            }
        } catch (IOException e) {
            TdExpeditions.LOGGER.warn("Could not write {}", path, e);
        }
    }

    private static ExpeditionsConfig withDefaults(ExpeditionsConfig config) {
        if (config.structures == null) {
            config.structures = new LinkedHashMap<>();
        }
        // Keep the documented order and drop nothing the user wrote (unknown keys are simply ignored).
        Map<String, StructureSettings> ordered = new LinkedHashMap<>();
        for (Expedition expedition : Expedition.values()) {
            StructureSettings settings = config.structures.get(expedition.id());
            ordered.put(expedition.id(), settings == null ? new StructureSettings() : settings);
        }
        config.structures.forEach(ordered::putIfAbsent);
        config.structures = ordered;

        if (config.megastructures == null) {
            config.megastructures = new LinkedHashMap<>();
        }
        Map<String, MegastructureSettings> megas = new LinkedHashMap<>();
        for (Megastructure megastructure : Megastructure.values()) {
            MegastructureSettings settings = config.megastructures.get(megastructure.id());
            megas.put(megastructure.id(), settings == null ? new MegastructureSettings() : settings);
        }
        config.megastructures.forEach(megas::putIfAbsent);
        config.megastructures = megas;
        return config;
    }

    private static double clamp(double value, double min, double max) {
        return Double.isNaN(value) ? min : Math.max(min, Math.min(max, value));
    }
}
