package io.github.tdmods.core.build;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Optional;
import java.util.function.Function;

/**
 * Surface heights sampled over a structure footprint, used to validate a site before anything is placed.
 *
 * <p>All heights are world Y of the <em>first free block above the surface</em> on the
 * {@code MOTION_BLOCKING_NO_LEAVES} heightmap (so tree canopies are ignored but water surfaces are not).
 * {@link #hasLiquidSurface()} is true if any sampled column's top block is water or lava.
 */
public record SiteSurvey(int centerY, int minY, int maxY, boolean hasLiquidSurface, int samples) {
    public static final Heightmap.Types HEIGHTMAP = Heightmap.Types.MOTION_BLOCKING_NO_LEAVES;

    /** Height difference between the highest and lowest sampled column. */
    public int heightDiff() {
        return maxY - minY;
    }

    /** No sampled column deviates from the centre by more than {@code maxDeviation} blocks, and none is liquid. */
    public boolean isFlatDryAround(int maxDeviation) {
        return !hasLiquidSurface && maxY - centerY <= maxDeviation && centerY - minY <= maxDeviation;
    }

    /** Overall slope ({@link #heightDiff()}) is at most {@code maxDiff}, and no column is liquid. */
    public boolean isGentleAndDry(int maxDiff) {
        return !hasLiquidSurface && heightDiff() <= maxDiff;
    }

    public boolean centerBetween(int minInclusive, int maxInclusive) {
        return centerY >= minInclusive && centerY <= maxInclusive;
    }

    // ------------------------------------------------------------------------------------------------
    // Sampling (world-axis rectangles; StructurePlacer3D offers the same in rotated local coordinates)
    // ------------------------------------------------------------------------------------------------

    /** Samples the four corners, four edge midpoints and the centre of a {@code (2*halfX+1) x (2*halfZ+1)} area. */
    public static SiteSurvey cornersAndCenter(WorldGenLevel level, BlockPos center, int halfX, int halfZ) {
        Accumulator acc = new Accumulator(level, center);
        for (int dx : new int[]{-halfX, 0, halfX}) {
            for (int dz : new int[]{-halfZ, 0, halfZ}) {
                acc.sample(center.getX() + dx, center.getZ() + dz);
            }
        }
        return acc.result();
    }

    /** Samples every column of a {@code (2*halfX+1) x (2*halfZ+1)} area. */
    public static SiteSurvey fullGrid(WorldGenLevel level, BlockPos center, int halfX, int halfZ) {
        Accumulator acc = new Accumulator(level, center);
        for (int dx = -halfX; dx <= halfX; dx++) {
            for (int dz = -halfZ; dz <= halfZ; dz++) {
                acc.sample(center.getX() + dx, center.getZ() + dz);
            }
        }
        return acc.result();
    }

    public static int surfaceY(WorldGenLevel level, int x, int z) {
        return level.getHeight(HEIGHTMAP, x, z);
    }

    public static BlockPos surface(WorldGenLevel level, int x, int z) {
        return new BlockPos(x, surfaceY(level, x, z), z);
    }

    /** The horizontal direction whose surface, {@code distance} blocks away from {@code center}, is lowest. */
    public static Direction downhill(WorldGenLevel level, BlockPos center, int distance) {
        Direction best = Direction.NORTH;
        int bestY = Integer.MAX_VALUE;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos probe = center.relative(direction, distance);
            int y = surfaceY(level, probe.getX(), probe.getZ());
            if (y < bestY) {
                bestY = y;
                best = direction;
            }
        }
        return best;
    }

    /**
     * Tries up to {@code tries} surface positions within {@code spread} blocks of {@code center} (the first try is the
     * centre itself) and returns the first result {@code attempt} accepts. The attempt usually picks a facing, builds a
     * {@link StructurePlacer3D}, surveys the footprint and returns the placer if the site is good. Keep the spread small
     * enough that the structure stays inside the 3x3-chunk area a feature may write to (about 23 blocks from the
     * chunk centre).
     */
    public static <T> Optional<T> findSite(WorldGenLevel level, RandomSource random, BlockPos center,
                                           int spread, int tries, Function<BlockPos, Optional<T>> attempt) {
        for (int i = 0; i < tries; i++) {
            int x = center.getX() + (i == 0 ? 0 : random.nextInt(spread * 2 + 1) - spread);
            int z = center.getZ() + (i == 0 ? 0 : random.nextInt(spread * 2 + 1) - spread);
            BlockPos candidate = surface(level, x, z);
            if (level.isOutsideBuildHeight(candidate.getY())) {
                continue;
            }
            Optional<T> result = attempt.apply(candidate);
            if (result.isPresent()) {
                return result;
            }
        }
        return Optional.empty();
    }

    /** Builds a survey incrementally from arbitrary sample columns. */
    public static final class Accumulator {
        private final WorldGenLevel level;
        private final int centerY;
        private int min = Integer.MAX_VALUE;
        private int max = Integer.MIN_VALUE;
        private boolean liquid;
        private int count;

        public Accumulator(WorldGenLevel level, BlockPos center) {
            this.level = level;
            this.centerY = surfaceY(level, center.getX(), center.getZ());
        }

        public void sample(int x, int z) {
            int y = surfaceY(level, x, z);
            min = Math.min(min, y);
            max = Math.max(max, y);
            if (!level.getBlockState(new BlockPos(x, y - 1, z)).getFluidState().isEmpty()) {
                liquid = true;
            }
            count++;
        }

        public SiteSurvey result() {
            if (count == 0) {
                return new SiteSurvey(centerY, centerY, centerY, false, 0);
            }
            return new SiteSurvey(centerY, min, max, liquid, count);
        }
    }
}
