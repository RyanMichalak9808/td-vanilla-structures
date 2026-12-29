package io.github.tdmods.core.unique;

import io.github.tdmods.core.structure.TerrainSampler;
import net.minecraft.core.BlockPos;

import java.util.Optional;
import java.util.Random;

/**
 * Deterministic outward search for a one-per-world site.
 *
 * <p>The start is fixed by {@code worldSeed ^ id.hashCode()}: a starting angle θ₀ and a starting radius
 * R₀ ≥ {@code minDistance}. The search then walks an Archimedean spiral r(θ) = R₀ + pitch·(θ−θ₀)/2π, so the radius
 * strictly increases, sampling a candidate every {@link #ARC_STEP} blocks of arc until a site passes the rule or the
 * spiral passes {@code maxRadius}. The first site found is therefore also the nearest the spiral reaches, which keeps
 * wonders as close to the minimum distance as the terrain allows.
 */
public final class SpiralSearch {
    /** Distance between successive turns of the spiral. */
    public static final int PITCH = 320;
    /** Distance between successive candidates along the spiral. */
    public static final int ARC_STEP = 192;
    /** Extra spread added to the minimum distance for the starting radius, so wonders do not share one ring. */
    public static final int START_SPREAD = 1500;
    /**
     * No distance cap: a search only stops at Minecraft's largest possible world border (or the caller's own limit,
     * see {@link UniqueStructures}), so a wonder can be anywhere beyond its minimum distance.
     */
    public static final int WORLD_LIMIT = 29_999_984;

    private SpiralSearch() {
    }

    /** A site rule: given a candidate column, either accept it (returning the exact site) or reject it. */
    @FunctionalInterface
    public interface SiteRule {
        Optional<BlockPos> test(TerrainSampler terrain, int x, int z);

        /**
         * Cheap pre-test on approximate terrain ({@link TerrainSampler#coarse}): false only if the candidate clearly
         * cannot pass {@link #test}. Coarse terrain is smooth, so screens must only test broad things such as
         * elevation or open water, never local relief. The default lets every candidate through.
         */
        default boolean screen(TerrainSampler coarse, int x, int z) {
            return true;
        }
    }

    /** A yes/no question about a column or area. */
    @FunctionalInterface
    public interface ColumnTest {
        boolean test(int x, int z);
    }

    /** A point on one structure's spiral: its seeded start, or where a search got to. */
    public record Start(double theta, double radius) {
    }

    public static long salt(long worldSeed, String id) {
        return worldSeed ^ id.hashCode();
    }

    /** splitmix64 finalizer: decorrelates seeds that differ in only a few bits before they seed a generator. */
    public static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    public static Start start(long worldSeed, String id, int minDistance) {
        Random random = new Random(mix(salt(worldSeed, id)));
        double theta = random.nextDouble() * Math.PI * 2;
        double radius = Math.max(0, minDistance) + random.nextInt(START_SPREAD);
        return new Start(theta, radius);
    }

    /** The default limit: none short of the largest world border. */
    public static int maxRadius(Start start) {
        return WORLD_LIMIT;
    }

    /** Runs the search. Pure and deterministic: the same seed, id, rule and terrain always give the same site. */
    public static Optional<BlockPos> search(long worldSeed, String id, int minDistance, TerrainSampler terrain, SiteRule rule) {
        return search(worldSeed, id, minDistance, terrain, rule, r -> {
        });
    }

    /**
     * As {@link #search(long, String, int, TerrainSampler, SiteRule)}, reporting the radius about to be sampled before
     * each candidate, so callers know every site closer than that (less the rule's own reach) has been ruled out.
     */
    public static Optional<BlockPos> search(long worldSeed, String id, int minDistance, TerrainSampler terrain, SiteRule rule,
                                            java.util.function.DoubleConsumer progress) {
        return search(worldSeed, id, minDistance, null, terrain, rule, progress);
    }

    /**
     * As above, but each candidate first has to pass {@link SiteRule#screen} on {@code coarse} terrain (if given)
     * before {@link SiteRule#test} runs on the exact {@code terrain}. Used in Terrain Diffusion worlds, where every
     * exact probe of far, ungenerated terrain costs an AI tile build.
     */
    public static Optional<BlockPos> search(long worldSeed, String id, int minDistance, TerrainSampler coarse,
                                            TerrainSampler terrain, SiteRule rule, java.util.function.DoubleConsumer progress) {
        return search(worldSeed, id, minDistance, coarse, terrain, rule, progress, maxRadius(start(worldSeed, id, minDistance)));
    }

    /**
     * As above, stopping once the spiral passes {@code maxRadius} blocks from (0, 0). Throws
     * {@link java.util.concurrent.CancellationException} if the thread is interrupted (server shutdown), so an
     * unfinished search is never recorded as "no site".
     */
    public static Optional<BlockPos> search(long worldSeed, String id, int minDistance, TerrainSampler coarse,
                                            TerrainSampler terrain, SiteRule rule, java.util.function.DoubleConsumer progress,
                                            int maxRadius) {
        return search(id, start(worldSeed, id, minDistance), coarse, terrain, rule, at -> progress.accept(at.radius()), maxRadius);
    }

    /** As above, carrying on from any point {@code progress} reported earlier. */
    public static Optional<BlockPos> search(String id, Start start, TerrainSampler coarse, TerrainSampler terrain, SiteRule rule,
                                            java.util.function.Consumer<Start> progress, int maxRadius) {
        double b = PITCH / (Math.PI * 2);
        double theta = start.theta();
        double r = start.radius();
        while (r <= maxRadius) {
            int x = (int) Math.round(Math.cos(theta) * r);
            int z = (int) Math.round(Math.sin(theta) * r);
            progress.accept(new Start(theta, r));
            if (Thread.currentThread().isInterrupted()) {
                throw new java.util.concurrent.CancellationException("site search for " + id + " interrupted");
            }
            if (coarse == null || rule.screen(coarse, x, z)) {
                Optional<BlockPos> site = rule.test(terrain, x, z);
                if (site.isPresent()) {
                    return site;
                }
            }
            // Advance by roughly ARC_STEP blocks of arc; r grows by b·dθ > 0 every step.
            double dTheta = ARC_STEP / Math.max(r, ARC_STEP);
            theta += dTheta;
            r += b * dTheta;
        }
        return Optional.empty();
    }
}
