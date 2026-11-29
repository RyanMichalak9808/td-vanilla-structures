package io.github.tdexpeditions.world.wonder;

import io.github.tdmods.core.build.BlockPalette;
import io.github.tdmods.core.build.StructurePlacer3D;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Volume sculpting for the wonders: each shape is a predicate over local cells, filled in one pass over its box,
 * skipping columns outside the current chunk, so colossal statues stay cheap to build chunk by chunk.
 */
final class Sculpt {
    private Sculpt() {
    }

    /** A solid region of local space. */
    @FunctionalInterface
    interface Solid {
        boolean contains(double x, double y, double z);

        default Solid or(Solid other) {
            return (x, y, z) -> contains(x, y, z) || other.contains(x, y, z);
        }
    }

    /** Picks the block for a filled cell (e.g. bands of copper across a stone body). */
    @FunctionalInterface
    interface Material {
        BlockPalette at(int x, int y, int z);
    }

    static Solid ellipsoid(double cx, double cy, double cz, double rx, double ry, double rz) {
        return (x, y, z) -> {
            double dx = (x - cx) / rx, dy = (y - cy) / ry, dz = (z - cz) / rz;
            return dx * dx + dy * dy + dz * dz <= 1.0;
        };
    }

    static Solid sphere(double cx, double cy, double cz, double r) {
        return ellipsoid(cx, cy, cz, r, r, r);
    }

    /** A rod from a to b whose radius tapers from r0 to r1, with rounded ends. */
    static Solid capsule(double ax, double ay, double az, double bx, double by, double bz, double r0, double r1) {
        double vx = bx - ax, vy = by - ay, vz = bz - az;
        double len2 = vx * vx + vy * vy + vz * vz;
        return (x, y, z) -> {
            double t = len2 == 0 ? 0 : ((x - ax) * vx + (y - ay) * vy + (z - az) * vz) / len2;
            t = Math.max(0, Math.min(1, t));
            double px = ax + vx * t - x, py = ay + vy * t - y, pz = az + vz * t - z;
            double r = r0 + (r1 - r0) * t;
            return px * px + py * py + pz * pz <= r * r;
        };
    }

    /** Fills every cell of the local box inside {@code solid}. */
    static void fill(StructurePlacer3D p, int minX, int minY, int minZ, int maxX, int maxY, int maxZ, Solid solid, Material material) {
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (!p.isColumnWritable(x, z)) {
                    continue;
                }
                for (int y = minY; y <= maxY; y++) {
                    if (solid.contains(x, y, z)) {
                        p.place(x, y, z, material.at(x, y, z));
                    }
                }
            }
        }
    }

    static void fill(StructurePlacer3D p, int minX, int minY, int minZ, int maxX, int maxY, int maxZ, Solid solid, BlockPalette palette) {
        fill(p, minX, minY, minZ, maxX, maxY, maxZ, solid, (x, y, z) -> palette);
    }

    /** Carves every cell of the local box inside {@code solid} to air. */
    static void carve(StructurePlacer3D p, int minX, int minY, int minZ, int maxX, int maxY, int maxZ, Solid solid) {
        BlockPalette air = BlockPalette.of(Blocks.AIR);
        fill(p, minX, minY, minZ, maxX, maxY, maxZ, solid, air);
    }

    /**
     * A spiral staircase in a cylindrical shaft centred on local column {@code (cx, cz)}: a central newel post and
     * stair treads rising one block every sixteenth of a turn from {@code y0} to {@code y1} (walking levels), within
     * {@code radius}. The shaft itself must already be carved.
     */
    static void spiralStair(StructurePlacer3D p, int cx, int cz, int y0, int y1, int radius, Block stairs, BlockPalette newel) {
        for (int y = y0 - 1; y <= y1; y++) {
            p.place(cx, y, cz, newel);
        }
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if ((dx == 0 && dz == 0) || dx * dx + dz * dz > radius * radius + radius) {
                    continue;
                }
                double angle = Math.atan2(dz, dx);
                if (angle < 0) {
                    angle += Math.PI * 2;
                }
                int sector = (int) Math.floor(angle / (Math.PI * 2) * 16) & 15;
                // Climbing direction: counter-clockwise tangent (-sin, cos), snapped to a cardinal.
                double tx = -Math.sin(angle), tz = Math.cos(angle);
                Direction up = Math.abs(tx) > Math.abs(tz) ? (tx > 0 ? Direction.EAST : Direction.WEST)
                        : (tz > 0 ? Direction.SOUTH : Direction.NORTH);
                BlockState tread = stairs.defaultBlockState().setValue(StairBlock.FACING, up);
                for (int y = y0 - 1 + sector; y < y1; y += 16) {
                    p.place(cx + dx, y, cz + dz, tread);
                }
            }
        }
    }

    /**
     * A spiral staircase whose axis leans: it climbs from walking level {@code y0} around centre {@code (x0, z0)} to
     * walking level {@code y1} around {@code (x1, z1)}, the centre sliding linearly with height, so it can follow a
     * leaning body. Carves its own shaft of {@code radius + 0.5}, then places a newel and one tread per block of rise
     * (16 per turn), each wedge laid around the centre at its own height.
     */
    static void leaningSpiralStair(StructurePlacer3D p, double x0, double z0, int y0, double x1, double z1, int y1,
                                   int radius, Block stairs, BlockPalette newel) {
        int minX = (int) Math.floor(Math.min(x0, x1)) - radius - 2, maxX = (int) Math.ceil(Math.max(x0, x1)) + radius + 2;
        int minZ = (int) Math.floor(Math.min(z0, z1)) - radius - 2, maxZ = (int) Math.ceil(Math.max(z0, z1)) + radius + 2;
        java.util.function.IntToDoubleFunction cx = y -> x0 + (x1 - x0) * (y - y0) / (double) (y1 - y0);
        java.util.function.IntToDoubleFunction cz = y -> z0 + (z1 - z0) * (y - y0) / (double) (y1 - y0);
        carve(p, minX, y0, minZ, maxX, y1 + 2, maxZ, (x, y, z) -> {
            int yy = (int) Math.max(y0, Math.min(y1, y));
            return Math.hypot(x - cx.applyAsDouble(yy), z - cz.applyAsDouble(yy)) <= radius + 0.5;
        });
        for (int y = y0 - 1; y <= y1; y++) {
            int yy = Math.max(y0, y);
            p.place((int) Math.round(cx.applyAsDouble(yy)), y, (int) Math.round(cz.applyAsDouble(yy)), newel);
        }
        for (int t = y0 - 1; t < y1; t++) {
            int sector = (t - (y0 - 1)) & 15;
            int yy = Math.max(y0, t);
            double ccx = cx.applyAsDouble(yy), ccz = cz.applyAsDouble(yy);
            int ncx = (int) Math.round(ccx), ncz = (int) Math.round(ccz);
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if ((dx == 0 && dz == 0) || dx * dx + dz * dz > radius * radius + radius) {
                        continue;
                    }
                    double angle = Math.atan2(dz, dx);
                    if (angle < 0) {
                        angle += Math.PI * 2;
                    }
                    if (((int) Math.floor(angle / (Math.PI * 2) * 16) & 15) != sector) {
                        continue;
                    }
                    double tx = -Math.sin(angle), tz = Math.cos(angle);
                    Direction up = Math.abs(tx) > Math.abs(tz) ? (tx > 0 ? Direction.EAST : Direction.WEST)
                            : (tz > 0 ? Direction.SOUTH : Direction.NORTH);
                    p.place(ncx + dx, t, ncz + dz, stairs.defaultBlockState().setValue(StairBlock.FACING, up));
                }
            }
        }
    }

    /** A ladder on the face of the block at {@code (x, y, z)} toward {@code facing}, from y0 to y1 inclusive. */
    static void ladder(StructurePlacer3D p, int x, int z, int y0, int y1, Direction facing) {
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, facing);
        for (int y = y0; y <= y1; y++) {
            p.place(x, y, z, ladder);
        }
    }

    /**
     * Lines an encased interior: every cell of the box that is not interior but touches the interior on a face gets
     * {@code material}, so carved halls get finished walls, floor and ceiling.
     */
    static void line(StructurePlacer3D p, int minX, int minY, int minZ, int maxX, int maxY, int maxZ,
                     StructurePlacer3D.Interior interior, Material material) {
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (!p.isColumnWritable(x, z)) {
                    continue;
                }
                for (int y = minY; y <= maxY; y++) {
                    if (!interior.contains(x, y, z) && (interior.contains(x + 1, y, z) || interior.contains(x - 1, y, z)
                            || interior.contains(x, y + 1, z) || interior.contains(x, y - 1, z)
                            || interior.contains(x, y, z + 1) || interior.contains(x, y, z - 1))) {
                        p.place(x, y, z, material.at(x, y, z));
                    }
                }
            }
        }
    }

    /** Deterministic 2D value noise in [0, 1) on a lattice of {@code scale} blocks. */
    static double noise(double x, double z, double scale, long salt) {
        double fx = x / scale, fz = z / scale;
        int ix = (int) Math.floor(fx), iz = (int) Math.floor(fz);
        double tx = fx - ix, tz = fz - iz;
        tx = tx * tx * (3 - 2 * tx);
        tz = tz * tz * (3 - 2 * tz);
        double a = lattice(ix, iz, salt), b = lattice(ix + 1, iz, salt);
        double c = lattice(ix, iz + 1, salt), d = lattice(ix + 1, iz + 1, salt);
        return (a + (b - a) * tx) + ((c + (d - c) * tx) - (a + (b - a) * tx)) * tz;
    }

    private static double lattice(int x, int z, long salt) {
        long h = x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL ^ salt;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 11) * 0x1.0p-53;
    }
}
