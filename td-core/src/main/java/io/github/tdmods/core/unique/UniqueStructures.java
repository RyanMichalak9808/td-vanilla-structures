package io.github.tdmods.core.unique;

import io.github.tdmods.core.structure.TerrainSampler;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.RandomState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.IntSupplier;
import java.util.function.Predicate;

/**
 * Resolves and remembers the single site of every one-per-world structure.
 *
 * <p>When the Overworld loads, each registered structure that is active in that world gets its site: read from
 * {@link UniqueWonderRegistry} if this world already resolved it, otherwise found by {@link SpiralSearch} on a
 * dedicated background thread (sampling the chunk generator's noise heights) and then saved. Chunk generation and
 * {@code /locate} wait for that result the same way vanilla waits for stronghold rings, but chunks closer than the
 * minimum distance never wait.
 */
public final class UniqueStructures {
    private static final Logger LOGGER = LoggerFactory.getLogger("td_core");

    /**
     * A one-per-world structure.
     *
     * @param id          the structure's id; also the key in the saved registry
     * @param active      whether the structure may exist in this world (config toggles, Terrain Diffusion check)
     * @param minDistance minimum distance of the site from (0, 0), read when the world loads
     * @param rule        the terrain test each spiral candidate must pass
     */
    public record Definition(Identifier id, Predicate<ServerLevel> active, IntSupplier minDistance,
                             SpiralSearch.SiteRule rule) {
    }

    /** One world's resolution state, keyed by the Overworld's {@link RandomState} (shared by its structure state). */
    private record WorldState(UniqueWonderRegistry registry, Map<Identifier, CompletableFuture<Optional<BlockPos>>> sites,
                              Map<Identifier, Integer> minDistances, Map<Identifier, Double> frontier) {
    }

    /**
     * How far a site rule may move its site from the spiral candidate it was given (cliff wonders look a few dozen
     * blocks around it), plus a chunk of slack. Chunks closer than the search frontier less this can never hold it.
     */
    public static final int RULE_REACH = 96;

    private static final Map<Identifier, Definition> DEFINITIONS = Collections.synchronizedMap(new LinkedHashMap<>());
    private static final Map<RandomState, WorldState> WORLDS = Collections.synchronizedMap(new IdentityHashMap<>());
    private static ExecutorService executor;
    private static boolean hooked;

    private UniqueStructures() {
    }

    public static synchronized void register(Definition definition) {
        DEFINITIONS.put(definition.id(), definition);
        if (!hooked) {
            hooked = true;
            ServerLevelEvents.LOAD.register((server, level) -> {
                if (level.dimension() == Level.OVERWORLD) {
                    load(level);
                }
            });
            ServerLifecycleEvents.SERVER_STOPPED.register(server -> shutdown());
        }
    }

    public static Map<Identifier, Definition> definitions() {
        return Map.copyOf(DEFINITIONS);
    }

    private static synchronized void load(ServerLevel level) {
        RandomState randomState = level.getChunkSource().randomState();
        UniqueWonderRegistry registry = level.getServer().getDataStorage().computeIfAbsent(UniqueWonderRegistry.TYPE);
        TerrainSampler terrain = TerrainSampler.of(level.getChunkSource().getGenerator(), randomState, level);
        long seed = level.getSeed();
        Map<Identifier, CompletableFuture<Optional<BlockPos>>> sites = new LinkedHashMap<>();
        Map<Identifier, Integer> minDistances = new LinkedHashMap<>();
        Map<Identifier, Double> frontier = new java.util.concurrent.ConcurrentHashMap<>();
        if (executor == null) {
            executor = Executors.newFixedThreadPool(2, r -> {
                Thread t = new Thread(r, "TD Core wonder site search");
                t.setDaemon(true);
                return t;
            });
        }
        for (Definition def : DEFINITIONS.values()) {
            String key = def.id().toString();
            Optional<UniqueWonderRegistry.Entry> saved = registry.get(key);
            if (saved.isPresent()) {
                // A recorded site is final; it is honoured even if the structure was disabled later, so it never moves.
                sites.put(def.id(), CompletableFuture.completedFuture(saved.get().site()));
                LOGGER.info("{} site loaded from save: {}", key, saved.get().site().map(BlockPos::toShortString).orElse("none"));
                minDistances.put(def.id(), 0);
                continue;
            }
            if (!def.active().test(level)) {
                continue;
            }
            int minDistance = Math.max(0, def.minDistance().getAsInt());
            minDistances.put(def.id(), minDistance);
            sites.put(def.id(), CompletableFuture.supplyAsync(() -> {
                long started = System.nanoTime();
                Optional<BlockPos> site = SpiralSearch.search(seed, def.id().getPath(), minDistance, terrain, def.rule(),
                        r -> frontier.put(def.id(), r));
                registry.resolve(key, site);
                LOGGER.info("{} site resolved in {} ms: {}", key, (System.nanoTime() - started) / 1_000_000,
                        site.map(BlockPos::toShortString).orElse("no valid site within the search radius"));
                return site;
            }, executor).exceptionally(e -> {
                LOGGER.error("{} site search failed; the structure will not generate this session", key, e);
                return Optional.empty();
            }));
        }
        WORLDS.put(randomState, new WorldState(registry, sites, minDistances, frontier));
    }

    private static synchronized void shutdown() {
        WORLDS.clear();
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
    }

    /** Cheap pre-check that never waits: false if the structure cannot start in this chunk. */
    static boolean couldBeAt(RandomState randomState, Identifier id, int chunkX, int chunkZ) {
        WorldState world = WORLDS.get(randomState);
        if (world == null || !world.sites().containsKey(id)) {
            return false;
        }
        CompletableFuture<Optional<BlockPos>> site = world.sites().get(id);
        if (site.isDone()) {
            return true;
        }
        // Still searching: only chunks beyond the search's frontier (less the rule's reach) could hold the site, so
        // nearer chunks never wait for it. The frontier only grows, so this answer never changes later.
        double searched = Math.max(world.minDistances().getOrDefault(id, 0), world.frontier().getOrDefault(id, 0.0));
        double safe = Math.max(0, searched - RULE_REACH);
        double distance = Math.hypot(chunkX * 16.0 + 8, chunkZ * 16.0 + 8);
        return distance >= safe;
    }

    /** The resolved site, waiting for the search if it is still running. Empty outside the Overworld. */
    public static Optional<BlockPos> resolvedSite(RandomState randomState, Identifier id) {
        WorldState world = WORLDS.get(randomState);
        if (world == null) {
            return Optional.empty();
        }
        CompletableFuture<Optional<BlockPos>> site = world.sites().get(id);
        return site == null ? Optional.empty() : site.join();
    }

    /** The resolved site if the search has finished, without waiting (for loot, commands and other game-thread use). */
    public static Optional<BlockPos> siteIfReady(RandomState randomState, Identifier id) {
        WorldState world = WORLDS.get(randomState);
        CompletableFuture<Optional<BlockPos>> site = world == null ? null : world.sites().get(id);
        return site != null && site.isDone() && !site.isCompletedExceptionally() ? site.join() : Optional.empty();
    }

    public static Optional<ChunkPos> resolvedChunk(RandomState randomState, Identifier id) {
        return resolvedSite(randomState, id).map(ChunkPos::containing);
    }

    /**
     * Records that the structure's start was created at {@code site}. Returns false if the registry says it was
     * already generated somewhere else, in which case the caller must not create another start.
     */
    public static boolean markGenerated(RandomState randomState, Identifier id, BlockPos site) {
        WorldState world = WORLDS.get(randomState);
        return world == null || world.registry().markGenerated(id.toString(), site);
    }
}
