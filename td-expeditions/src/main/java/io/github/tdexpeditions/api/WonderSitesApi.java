package io.github.tdexpeditions.api;

import io.github.tdexpeditions.TdExpeditions;
import io.github.tdexpeditions.Wonder;
import io.github.tdexpeditions.world.wonder.WonderPlans;
import io.github.tdmods.core.structure.PlannedPiece;
import io.github.tdmods.core.structure.TerrainSampler;
import io.github.tdmods.core.unique.SpiralSearch;
import io.github.tdmods.core.unique.UniqueStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Read-only view of where this world's One-Per-World Wonders are, for map mods.
 *
 * <p>Meant to be called by reflection, so a caller needs no compile-time dependency on Expeditions: everything is a
 * static method taking and returning plain Java types ({@link List}, {@link Map}, {@link String}, {@link Number},
 * {@link Boolean}). Turbocharged Terrain Diffusion's {@code /td-explore-bonus} map layer uses it. Nothing here changes
 * the world or the saved sites.
 */
public final class WonderSitesApi {
    /** Bumped when the shape of {@link #snapshot} changes incompatibly. */
    public static final int API_VERSION = 1;

    /** Footprints (block bounding boxes) of found sites, planned once per world, site and wonder in the background. */
    private static final Map<String, CompletableFuture<Optional<BoundingBox>>> FOOTPRINTS = new ConcurrentHashMap<>();
    private static volatile ExecutorService executor;

    private WonderSitesApi() {
    }

    public static int apiVersion() {
        return API_VERSION;
    }

    /**
     * One entry per wonder, in a fixed order. Keys of each map:
     * <ul>
     *   <li>{@code id} (e.g. {@code td_expeditions:isle_of_berk}), {@code name}, {@code terrain}: strings</li>
     *   <li>{@code status}: {@code "found"}, {@code "searching"}, {@code "none"} (no valid site inside the world
     *       border) or {@code "disabled"} (off in the config, or not a Terrain Diffusion world)</li>
     *   <li>{@code generated}: whether its structure has been built in the world yet</li>
     *   <li>{@code searched_radius}: blocks from (0, 0) searched so far, while {@code "searching"}</li>
     *   <li>when {@code "found"}: {@code x}, {@code y}, {@code z} (the site) and {@code chunk_x}, {@code chunk_z};
     *       {@code min_chunk_x}, {@code min_chunk_z}, {@code max_chunk_x}, {@code max_chunk_z} (every chunk the
     *       structure covers, inclusive); {@code footprint_exact}, false while the footprint is still being worked
     *       out (the range is then only the site's chunk)</li>
     * </ul>
     * Never waits on terrain: a footprint that is not ready yet is worked out in the background for a later call.
     */
    public static List<Map<String, Object>> snapshot(MinecraftServer server) {
        List<Map<String, Object>> out = new ArrayList<>();
        ServerLevel overworld = server == null ? null : server.overworld();
        if (overworld == null) {
            return out;
        }
        var randomState = overworld.getChunkSource().randomState();
        for (Wonder wonder : Wonder.values()) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("id", wonder.identifier().toString());
            entry.put("name", wonder.displayName());
            entry.put("terrain", wonder.terrainDescription());
            Optional<UniqueStructures.SiteStatus> status = UniqueStructures.status(randomState, wonder.identifier());
            if (status.isEmpty()) {
                entry.put("status", "disabled");
                entry.put("generated", false);
                out.add(entry);
                continue;
            }
            UniqueStructures.SiteStatus s = status.get();
            entry.put("generated", s.generated());
            if (!s.done()) {
                entry.put("status", "searching");
                entry.put("searched_radius", (int) Math.round(s.searchedRadius()));
            } else if (s.site().isEmpty()) {
                entry.put("status", "none");
            } else {
                BlockPos site = s.site().get();
                entry.put("status", "found");
                entry.put("x", site.getX());
                entry.put("y", site.getY());
                entry.put("z", site.getZ());
                entry.put("chunk_x", site.getX() >> 4);
                entry.put("chunk_z", site.getZ() >> 4);
                Optional<BoundingBox> box = footprint(overworld, wonder, site);
                entry.put("footprint_exact", box.isPresent());
                entry.put("min_chunk_x", box.map(b -> b.minX() >> 4).orElse(site.getX() >> 4));
                entry.put("min_chunk_z", box.map(b -> b.minZ() >> 4).orElse(site.getZ() >> 4));
                entry.put("max_chunk_x", box.map(b -> b.maxX() >> 4).orElse(site.getX() >> 4));
                entry.put("max_chunk_z", box.map(b -> b.maxZ() >> 4).orElse(site.getZ() >> 4));
            }
            out.add(entry);
        }
        return out;
    }

    /** The wonder's planned bounding box if it is ready; otherwise starts working it out and returns empty. */
    private static Optional<BoundingBox> footprint(ServerLevel level, Wonder wonder, BlockPos site) {
        long seed = level.getSeed();
        String key = seed + "/" + wonder.id() + "/" + site.asLong();
        CompletableFuture<Optional<BoundingBox>> future = FOOTPRINTS.computeIfAbsent(key, k -> {
            var generator = level.getChunkSource().getGenerator();
            var randomState = level.getChunkSource().randomState();
            return CompletableFuture.supplyAsync(() -> {
                // The same exact terrain and plan seed the structure start uses, so the box matches what is built.
                TerrainSampler terrain = TerrainSampler.of(generator, randomState, level);
                return WonderPlans.planAt(wonder, terrain, site.getX(), site.getZ(), SpiralSearch.salt(seed, wonder.id()))
                        .map(PlannedPiece::measure);
            }, executor()).exceptionally(e -> {
                TdExpeditions.LOGGER.warn("Could not work out the {} footprint for the map", wonder.id(), e);
                return Optional.empty();
            });
        });
        return future.isDone() ? future.join() : Optional.empty();
    }

    private static ExecutorService executor() {
        ExecutorService e = executor;
        if (e == null) {
            synchronized (WonderSitesApi.class) {
                if (executor == null) {
                    executor = Executors.newSingleThreadExecutor(r -> {
                        Thread t = new Thread(r, "TD Expeditions wonder footprint");
                        t.setDaemon(true);
                        t.setPriority(Thread.MIN_PRIORITY);
                        return t;
                    });
                }
                e = executor;
            }
        }
        return e;
    }
}
