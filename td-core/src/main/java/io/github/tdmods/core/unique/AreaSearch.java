package io.github.tdmods.core.unique;

import io.github.tdmods.core.structure.TerrainSampler;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CancellationException;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Deterministic outward search that looks at every column, for sites as rare as a sheer cliff.
 *
 * <p>The world is divided into areas of {@link #SIZE} x {@link #SIZE} blocks, the size of one Turbocharged Terrain
 * Diffusion tile. Building a tile is the slow part and reading it is nearly free, so once an area's tile exists the
 * whole of it is searched. Areas are visited in rings around (0, 0), each {@link #SIZE} blocks wide: ring {@code n}
 * holds the areas whose centre is between {@code n * SIZE} and {@code (n + 1) * SIZE} blocks away. Every area is in
 * exactly one ring, so nothing is skipped, and the rings only move outward.
 */
public final class AreaSearch {
    /** Edge length of one area in blocks. Areas are aligned to multiples of this. */
    public static final int SIZE = 256;
    /**
     * A site in ring {@code n} is at least {@code n * SIZE} less half an area's diagonal (181 blocks) from (0, 0); this
     * adds a chunk of slack. Chunks closer than the search's radius less this can never hold the site.
     */
    public static final int REACH = 208;

    private AreaSearch() {
    }

    /** Finds promising columns in one area. */
    public interface AreaRule {
        /** Goes up when the rule changes: an unfinished search then starts over with the new rule. */
        default int version() {
            return 1;
        }

        /** Cheap pre-test on approximate terrain: false only if no column of the area can fit. */
        boolean screen(TerrainSampler coarse, int minX, int minZ);

        /** Columns ({x, z}, inside the area) that fit on {@code surface}, best first. */
        List<int[]> candidates(TerrainSampler surface, int minX, int minZ);
    }

    /** The next area to search: ring number and position in {@link #ring}'s order. */
    public record Position(int ring, int index) {
        public double radius() {
            return (double) ring * SIZE;
        }
    }

    /** Where a new search begins: the ring that holds the structure's seeded starting radius. */
    public static Position start(SpiralSearch.Start start) {
        return new Position((int) (start.radius() / SIZE), 0);
    }

    /** The areas of one ring as {areaX, areaZ}, ordered by angle from {@code theta}. */
    static List<int[]> ring(int ring, double theta) {
        List<int[]> areas = new ArrayList<>();
        double inner = (double) ring * ring, outer = (ring + 1.0) * (ring + 1.0);
        for (int ax = -ring - 2; ax <= ring + 1; ax++) {
            double cx = ax + 0.5, left = outer - cx * cx;
            if (left <= 0) {
                continue;
            }
            int far = (int) Math.ceil(Math.sqrt(left)) + 1;
            int near = Math.max(0, (int) Math.sqrt(Math.max(0, inner - cx * cx)) - 1);
            for (int n = near; n <= far; n++) {
                double cz = n + 0.5, d = cx * cx + cz * cz;
                if (d >= inner && d < outer) {
                    areas.add(new int[]{ax, n});
                    areas.add(new int[]{ax, -n - 1}); // its mirror image, centred on -cz
                }
            }
        }
        double turn = Math.PI * 2;
        areas.sort(Comparator.<int[]>comparingDouble(a -> {
            double angle = (Math.atan2(a[1] + 0.5, a[0] + 0.5) - theta) % turn;
            return angle < 0 ? angle + turn : angle;
        }).thenComparingInt(a -> a[0]).thenComparingInt(a -> a[1]));
        return areas;
    }

    /**
     * Runs the search from {@code from} until a column passes, or the rings leave {@code maxRadius}.
     *
     * @param surface  fast, near-exact heights: every column of a screened area is read from it
     * @param exact    the terrain the structure will be planned on; it has the last word on every candidate
     * @param rule     the site rule; a candidate counts only if the rule accepts exactly that column
     * @param skipArea areas (minX, minZ) that need no look at all
     * @param allowed  whether a site may be used (distance, other structures, chunks that already exist)
     * @param progress called with each position before it is searched
     */
    static Optional<BlockPos> search(Position from, double theta, TerrainSampler coarse, TerrainSampler surface, TerrainSampler exact,
                                     AreaRule area, SpiralSearch.SiteRule rule, SpiralSearch.ColumnTest skipArea,
                                     Predicate<BlockPos> allowed, Consumer<Position> progress, int maxRadius) {
        int index = from.index();
        for (int ring = from.ring(); (long) ring * SIZE <= maxRadius; ring++, index = 0) {
            List<int[]> areas = ring(ring, theta);
            for (; index < areas.size(); index++) {
                progress.accept(new Position(ring, index));
                if (Thread.currentThread().isInterrupted()) {
                    throw new CancellationException("site search interrupted");
                }
                int minX = areas.get(index)[0] * SIZE, minZ = areas.get(index)[1] * SIZE;
                if (skipArea.test(minX, minZ) || !area.screen(coarse, minX, minZ)) {
                    continue;
                }
                for (int[] c : area.candidates(surface, minX, minZ)) {
                    Optional<BlockPos> site = Optional.of(new BlockPos(c[0], surface.surfaceY(c[0], c[1]), c[1])).filter(allowed)
                            .flatMap(p -> rule.test(exact, p.getX(), p.getZ()))
                            // The structure is planned again at this column later and must find the same site.
                            .filter(p -> p.getX() == c[0] && p.getZ() == c[1]);
                    if (site.isPresent()) {
                        return site;
                    }
                }
            }
        }
        return Optional.empty();
    }
}
