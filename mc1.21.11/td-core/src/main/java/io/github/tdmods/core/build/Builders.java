package io.github.tdmods.core.build;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Reusable multi-block components shared by TD structures. */
public final class Builders {
    private Builders() {
    }

    /**
     * A vertical spruce waterwheel of radius 3 in the plane {@code x = wheelX}, hub at local {@code (wheelX, hubY,
     * hubZ)}: plank rim, fence spokes, a stripped-log hub and stair/slab paddles just outside the rim. The space inside
     * the rim is carved (above {@code y = clearFromY}) so terrain never fills the wheel. The axle is up to the caller.
     */
    public static void waterwheel(StructurePlacer3D p, int wheelX, int hubY, int hubZ, int clearFromY) {
        p.carveInteriorAir(wheelX - 1, Math.max(clearFromY, hubY - 2), hubZ - 4, wheelX + 1, hubY + 4, hubZ + 4);
        BlockState hub = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        p.place(wheelX, hubY, hubZ, hub);
        for (int dz = -4; dz <= 4; dz++) {
            for (int dy = -4; dy <= 4; dy++) {
                double d2 = dz * dz + dy * dy;
                if (StructurePlacer3D.onRing(dz, dy, 3)) {
                    p.place(wheelX, hubY + dy, hubZ + dz, Blocks.SPRUCE_PLANKS);
                } else if ((dz == 0 || dy == 0) && d2 > 0 && d2 < 6.25) {
                    p.place(wheelX, hubY + dy, hubZ + dz, Blocks.SPRUCE_FENCE);
                }
            }
        }
        p.place(wheelX, hubY + 4, hubZ, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
        p.place(wheelX, hubY - 4, hubZ, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
        p.place(wheelX, hubY, hubZ + 4, Blocks.SPRUCE_SLAB);
        p.place(wheelX, hubY, hubZ - 4, Blocks.SPRUCE_SLAB);
    }
}
