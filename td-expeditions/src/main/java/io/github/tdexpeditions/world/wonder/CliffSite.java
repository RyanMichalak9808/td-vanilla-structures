package io.github.tdexpeditions.world.wonder;

import io.github.tdmods.core.structure.LocalTerrain;
import io.github.tdmods.core.structure.TerrainSampler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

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
            int cx = x + o[0], cz = z + o[1];
            int y = terrain.surfaceY(cx, cz);
            if (y < minY || y > maxY || terrain.isLiquid(cx, cz)) {
                continue;
            }
            BlockPos origin = new BlockPos(cx, y, cz);
            Direction facing = downhill(terrain, origin, 12);
            LocalTerrain local = new LocalTerrain(terrain, origin, facing);
            if (good.test(local)) {
                return Optional.of(new Site(origin, facing, local));
            }
        }
        return Optional.empty();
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
