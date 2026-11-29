package io.github.tdmods.core.structure;

import io.github.tdmods.core.build.StructurePlacer3D;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** A {@link TerrainSampler} viewed through a structure's rotated local frame, for use while planning. */
public record LocalTerrain(TerrainSampler terrain, BlockPos origin, Direction facing) {
    /** Local y (relative to the origin) of the first free block above the surface at local column {@code (x, z)}. */
    public int surface(int x, int z) {
        BlockPos w = StructurePlacer3D.toWorld(origin, facing, x, 0, z);
        return terrain.surfaceY(w.getX(), w.getZ()) - origin.getY();
    }

    public boolean liquid(int x, int z) {
        BlockPos w = StructurePlacer3D.toWorld(origin, facing, x, 0, z);
        return terrain.isLiquid(w.getX(), w.getZ());
    }

    /** Lowest local surface among the given local columns ({x, z} pairs). */
    public int minSurface(int[]... columns) {
        int min = Integer.MAX_VALUE;
        for (int[] c : columns) {
            min = Math.min(min, surface(c[0], c[1]));
        }
        return min;
    }

    public int maxSurface(int[]... columns) {
        int max = Integer.MIN_VALUE;
        for (int[] c : columns) {
            max = Math.max(max, surface(c[0], c[1]));
        }
        return max;
    }

    public boolean anyLiquid(int[]... columns) {
        for (int[] c : columns) {
            if (liquid(c[0], c[1])) {
                return true;
            }
        }
        return false;
    }
}
