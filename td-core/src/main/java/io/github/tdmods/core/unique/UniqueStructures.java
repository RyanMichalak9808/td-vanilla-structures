package io.github.tdmods.core.unique;

import io.github.tdmods.core.structure.NearbyStructureSets;
import io.github.tdmods.core.structure.TerrainSampler;
import io.github.tdmods.core.world.TerrainDiffusionCompat;
import io.github.tdmods.core.world.TerrainDiffusionDetector;
import net.fabricmc.fabric.api.event.Event;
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
import java.util.List;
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
                             SpiralSearch.SiteRule rule, List<Identifier> keepClearOf) {
        public Definition(Identifier id, Predicate<ServerLevel> active, IntSupplier minDistance, SpiralSearch.SiteRule rule) {
            this(id, active, minDistance, rule, List.of());
        }
    }

    /**
     * Sites are kept at least this many chunks from any potential start of a {@link Definition#keepClearOf} structure
     * set (for example Turbocharged Terrain Diffusion's Overboost mega-structures).
     */
    public static final int KEEP_CLEAR_CHUNKS = 8;

    /**
     * Listeners run in this phase, after the default one, so the terrain mod has bound the loaded world (its seed and
     * world scale) before a site search samples any terrain.
     */
    private static final Identifier AFTER_TERRAIN = Identifier.fromNamespaceAndPath("td_core", "after_terrain");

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
            ServerLevelEvents.LOAD.addPhaseOrdering(Event.DEFAULT_PHASE, AFTER_TERRAIN);
            ServerLevelEvents.LOAD.register(AFTER_TERRAIN, (server, level) -> {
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
        var generator = level.getChunkSource().getGenerator();
        TerrainSampler terrain = TerrainSampler.of(generator, randomState, level);
        // Turbocharged Terrain Diffusion: screen the thousands of far candidates on its coarse map, and only build real
        // terrain for the few that could fit. Without it every candidate is tested on the exact terrain, as before.
        TerrainSampler coarse = TerrainDiffusionCompat.hasFarLookup() && TerrainDiffusionDetector.isTerrainDiffusion(generator)
                ? TerrainSampler.coarse(generator, randomState, level) : null;
        var registryAccess = level.registryAccess();
        // No distance cap beyond the minimum: the search may go as far as the world border reaches from (0, 0).
        var border = level.getWorldBorder();
        int maxRadius = (int) Math.min(SpiralSearch.WORLD_LIMIT, Math.hypot(Math.abs(border.getCenterX()) + border.getSize() / 2,
                Math.abs(border.getCenterZ()) + border.getSize() / 2));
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
                SpiralSearch.SiteRule rule = keepClear(def, registryAccess, seed);
                Optional<BlockPos> site = SpiralSearch.search(seed, def.id().getPath(), minDistance, coarse, terrain, rule,
                        r -> frontier.put(def.id(), r), maxRadius);
                registry.resolve(key, site);
                LOGGER.info("{} site resolved in {} ms: {}", key, (System.nanoTime() - started) / 1_000_000,
                        site.map(BlockPos::toShortString).orElse("no valid site inside the world border"));
                return site;
            }, executor).exceptionally(e -> {
                if (e instanceof java.util.concurrent.CancellationException
                        || e.getCause() instanceof java.util.concurrent.CancellationException) {
                    LOGGER.info("{} site search stopped with the server; it resumes on the next start", key);
                } else {
                    LOGGER.error("{} site search failed; the structure will not generate this session", key, e);
                }
                return Optional.empty();
            }));
        }
        WORLDS.put(randomState, new WorldState(registry, sites, minDistances, frontier));
    }

    /** The definition's rule, also rejecting sites next to a potential start of any {@code keepClearOf} set. */
    private static SpiralSearch.SiteRule keepClear(Definition def, net.minecraft.core.RegistryAccess access, long seed) {
        SpiralSearch.SiteRule rule = def.rule();
        if (def.keepClearOf().isEmpty()) {
            return rule;
        }
        return new SpiralSearch.SiteRule() {
            @Override
            public Optional<BlockPos> test(TerrainSampler terrain, int x, int z) {
                if (NearbyStructureSets.nearPotentialStart(access, seed, def.keepClearOf(), x, z, KEEP_CLEAR_CHUNKS)) {
                    return Optional.empty();
                }
                return rule.test(terrain, x, z).filter(site -> !NearbyStructureSets.nearPotentialStart(access, seed,
                        def.keepClearOf(), site.getX(), site.getZ(), KEEP_CLEAR_CHUNKS));
            }

            @Override
            public boolean screen(TerrainSampler coarse, int x, int z) {
                return rule.screen(coarse, x, z);
            }
        };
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

    /**
     * Where a one-per-world structure's site search stands, for maps and other read-only tools.
     *
     * @param done           whether the search has finished (a saved site counts as finished)
     * @param site           the site, when the search finished and found one
     * @param searchedRadius how far from (0, 0) the search has looked so far (0 once finished from a save)
     * @param generated      whether the structure's start has been created in the world
     */
    public record SiteStatus(boolean done, Optional<BlockPos> site, double searchedRadius, boolean generated) {
    }

    /**
     * The structure's search state in the world using {@code randomState}, without waiting. Empty when the world is
     * not loaded or the structure is not active (disabled, or not a Terrain Diffusion world) and has no saved site.
     */
    public static Optional<SiteStatus> status(RandomState randomState, Identifier id) {
        WorldState world = WORLDS.get(randomState);
        CompletableFuture<Optional<BlockPos>> site = world == null ? null : world.sites().get(id);
        if (site == null) {
            return Optional.empty();
        }
        boolean generated = world.registry().get(id.toString()).map(UniqueWonderRegistry.Entry::generated).orElse(false);
        boolean done = site.isDone();
        Optional<BlockPos> found = done && !site.isCompletedExceptionally() ? site.join() : Optional.empty();
        double searched = Math.max(world.minDistances().getOrDefault(id, 0), world.frontier().getOrDefault(id, 0.0));
        return Optional.of(new SiteStatus(done, found, searched, generated));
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
