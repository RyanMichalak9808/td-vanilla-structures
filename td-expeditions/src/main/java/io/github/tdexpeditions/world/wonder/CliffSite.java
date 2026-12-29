package io.github.tdexpeditions.world.wonder;

import io.github.tdmods.core.structure.LocalTerrain;
import io.github.tdmods.core.structure.TerrainSampler;
import io.github.tdmods.core.unique.AreaSearch;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/** Finds a cliff face near a candidate column for the wonders carved into mountains. */
final class CliffSite {
    private CliffSite() {
    }

    record Site(BlockPos origin, Direction facing, LocalTerrain local) {
    }

    static final int RELIEF_REACH = 40, MIN_RELIEF = 25;
    private static final int[][] OFFSETS = {{0, 0}, {32, 0}, {-32, 0}, {0, 32}, {0, -32}};

    /**
     * Tries the candidate and a few columns around it: each must have its surface within {@code [minY, maxY]}, face
     * downhill (the direction whose surface 12 blocks out is lowest) and pass {@code good} in its local frame.
     */
    static Optional<Site> find(TerrainSampler terrain, int x, int z, int minY, int maxY, Predicate<LocalTerrain> good) {
        int y0 = terrain.surfaceY(x, z);
        if (y0 < minY - terrain.altitude().span(40) || y0 > maxY + terrain.altitude().span(150)) {
            return Optional.empty(); // quick reject: nowhere near the right elevation
        }
        // Quick reject: a cliff needs real relief nearby.
        int lo = y0, hi = y0;
        for (int[] d : new int[][]{{RELIEF_REACH, 0}, {-RELIEF_REACH, 0}, {0, RELIEF_REACH}, {0, -RELIEF_REACH}}) {
            int y = terrain.surfaceY(x + d[0], z + d[1]);
            lo = Math.min(lo, y);
            hi = Math.max(hi, y);
        }
        if (hi - lo < MIN_RELIEF) {
            return Optional.empty();
        }
        for (int[] o : OFFSETS) {
            Optional<Site> site = at(terrain, x + o[0], z + o[1], minY, maxY, good);
            if (site.isPresent()) {
                return site;
            }
        }
        return Optional.empty();
    }

    /** The site at exactly this column, if it fits. */
    private static Optional<Site> at(TerrainSampler terrain, int x, int z, int minY, int maxY, Predicate<LocalTerrain> good) {
        int y = terrain.surfaceY(x, z);
        if (y < minY || y > maxY || terrain.isLiquid(x, z)) {
            return Optional.empty();
        }
        BlockPos origin = new BlockPos(x, y, z);
        Direction facing = downhill(terrain, origin, DOWNHILL_REACH);
        LocalTerrain local = new LocalTerrain(terrain, origin, facing);
        return good.test(local) ? Optional.of(new Site(origin, facing, local)) : Optional.empty();
    }

    private static final int DOWNHILL_REACH = 12;
    /** Candidates handed on per area, and how far apart they are: columns next to each other mostly share their fate. */
    private static final int MAX_CANDIDATES = 24, CANDIDATE_SPACING = 8;

    /**
     * Every column of an {@link AreaSearch} area that fits, steepest cliff first (at most {@link #MAX_CANDIDATES},
     * spread out). Columns near the edge also need the ground of neighbouring areas. That ground may still have to be
     * generated, so it is only read for columns that pass on everything this area can tell about them.
     */
    static List<int[]> scan(TerrainSampler terrain, int minX, int minZ, int minY, int maxY, Predicate<LocalTerrain> good) {
        AreaView area = new AreaView(terrain, minX, minZ);
        List<int[]> found = new ArrayList<>(); // x, z, height of the cliff behind the facade
        for (int x = minX; x < minX + AreaSearch.SIZE; x++) {
            for (int z = minZ; z < minZ + AreaSearch.SIZE; z++) {
                int y = area.height(x, z);
                if (y < minY || y > maxY || area.isLiquid(x, z)) {
                    continue;
                }
                BlockPos origin = new BlockPos(x, y, z);
                boolean fits;
                if (area.contains(x - DOWNHILL_REACH, z - DOWNHILL_REACH) && area.contains(x + DOWNHILL_REACH, z + DOWNHILL_REACH)) {
                    fits = area.mayFit(origin, downhill(area, origin, DOWNHILL_REACH), good);
                } else {
                    fits = false;
                    for (Direction facing : Direction.Plane.HORIZONTAL) {
                        fits |= area.mayFit(origin, facing, good);
                    }
                }
                if (fits) {
                    at(terrain, x, z, minY, maxY, good).ifPresent(site ->
                            found.add(new int[]{site.origin().getX(), site.origin().getZ(), site.local().surface(0, -DOWNHILL_REACH)}));
                }
            }
        }
        found.sort(Comparator.<int[]>comparingInt(c -> -c[2]).thenComparingInt(c -> c[0]).thenComparingInt(c -> c[1]));
        List<int[]> spread = new ArrayList<>();
        for (int[] c : found) {
            if (spread.size() < MAX_CANDIDATES && spread.stream().noneMatch(o ->
                    Math.abs(o[0] - c[0]) < CANDIDATE_SPACING && Math.abs(o[1] - c[1]) < CANDIDATE_SPACING)) {
                spread.add(c);
            }
        }
        return spread;
    }

    /**
     * One area's heights. Ground outside it counts as whatever suits the column being tested: level with it in front of
     * the facade, high behind it. That passes every check of the site rules, so a column that fails here fails for real.
     */
    private static final class AreaView implements TerrainSampler {
        private static final int FAR = 10_000;
        private final int minX, minZ;
        private final int[] heights = new int[AreaSearch.SIZE * AreaSearch.SIZE];
        private final boolean[] liquid = new boolean[heights.length];
        private BlockPos origin = BlockPos.ZERO;
        private Direction facing = Direction.NORTH;

        AreaView(TerrainSampler terrain, int minX, int minZ) {
            this.minX = minX;
            this.minZ = minZ;
            for (int i = 0; i < heights.length; i++) {
                int x = minX + i / AreaSearch.SIZE, z = minZ + i % AreaSearch.SIZE;
                heights[i] = terrain.surfaceY(x, z);
                liquid[i] = terrain.isLiquid(x, z);
            }
        }

        boolean contains(int x, int z) {
            return x >= minX && x < minX + AreaSearch.SIZE && z >= minZ && z < minZ + AreaSearch.SIZE;
        }

        private int index(int x, int z) {
            return (x - minX) * AreaSearch.SIZE + z - minZ;
        }

        int height(int x, int z) {
            return heights[index(x, z)];
        }

        boolean mayFit(BlockPos origin, Direction facing, Predicate<LocalTerrain> good) {
            this.origin = origin;
            this.facing = facing;
            return good.test(new LocalTerrain(this, origin, facing));
        }

        @Override
        public int surfaceY(int x, int z) {
            if (contains(x, z)) {
                return height(x, z);
            }
            int front = (x - origin.getX()) * facing.getStepX() + (z - origin.getZ()) * facing.getStepZ();
            return front > 0 ? origin.getY() : FAR;
        }

        @Override
        public boolean isLiquid(int x, int z) {
            return contains(x, z) && liquid[index(x, z)];
        }
    }

    static Direction downhill(TerrainSampler terrain, BlockPos center, int distance) {
        Direction best = Direction.NORTH;
        int bestY = Integer.MAX_VALUE;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int y = terrain.surfaceY(center.getX() + d.getStepX() * distance, center.getZ() + d.getStepZ() * distance);
            if (y < bestY) {
                bestY = y;
                best = d;
            }
        }
        return best;
    }

    /** Open air in front: the ground out to {@code reach} blocks lies no higher than the facade floor. */
    static boolean openFront(LocalTerrain t, int halfWidth, int reach) {
        for (int z = 6; z <= reach; z += 6) {
            for (int x = -halfWidth; x <= halfWidth; x += halfWidth) {
                if (t.surface(x, z) > 2 || t.liquid(x, z)) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Mountain behind: across the given box (sampled), the surface stands above the floor by at least
     * {@code min(height, 8 + depth / 2)}, so the mountain may start as a steep slope at the facade and must reach the
     * full {@code height} further in.
     */
    static boolean rockBehind(LocalTerrain t, int minX, int maxX, int nearZ, int farZ, int height) {
        for (int z = nearZ; z >= farZ; z -= Math.max(1, (nearZ - farZ) / 5)) {
            int required = Math.min(height, 8 + Math.abs(z) / 2);
            for (int x = minX; x <= maxX; x += Math.max(1, (maxX - minX) / 2)) {
                if (t.liquid(x, z) || t.surface(x, z) < required) {
                    return false;
                }
            }
        }
        return !t.liquid(0, farZ) && t.surface(0, farZ) >= Math.min(height, 8 + Math.abs(farZ) / 2);
    }
}
