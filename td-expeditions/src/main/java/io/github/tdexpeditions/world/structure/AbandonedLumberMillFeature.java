package io.github.tdexpeditions.world.structure;

import com.mojang.serialization.MapCodec;
import io.github.tdexpeditions.Expedition;
import io.github.tdexpeditions.world.ExpeditionFeature;
import io.github.tdmods.core.build.BlockPalette;
import io.github.tdmods.core.build.Palettes;
import io.github.tdmods.core.build.SiteSurvey;
import io.github.tdmods.core.build.StructurePlacer3D;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StonecutterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.Optional;

/**
 * Abandoned River Lumber Mill on a flat riverbank or forest clearing (slope <= 2, Y 60..95).
 *
 * <ul>
 *   <li>11x9 open-sided timber workshop (x -5..5, z -4..4) on stone-brick pilings, with a recessed plank back wall,
 *       fence railings and a steep pitched roof of spruce and mossy-cobblestone stairs (with a little ruin decay).</li>
 *   <li>A vertical spruce waterwheel (r=3: planks, stairs, fences) on an axle off the {@code +x} side; if water is
 *       nearby the mill turns so the wheel overhangs it.</li>
 *   <li>Inside: a saw table (stonecutter on a rail track with stripped logs) and two supply barrels. Outside: log piles.</li>
 * </ul>
 */
public record AbandonedLumberMillFeature() implements ExpeditionFeature {
    public static final MapCodec<AbandonedLumberMillFeature> CODEC = MapCodec.unit(AbandonedLumberMillFeature::new);

    private static final int[][] POSTS = {{-5, -4}, {-5, 0}, {-5, 4}, {5, -4}, {5, 0}, {5, 4}, {0, -4}, {0, 4}};
    private static final int POST_TOP = 3;
    private static final BlockPalette PILING = Palettes.WEATHERED_STONE_BRICKS;
    private static final BlockPalette LOGS = BlockPalette.builder()
            .add(Blocks.OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X), 40)
            .add(Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X), 40)
            .add(Blocks.STRIPPED_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X), 20)
            .build();

    @Override
    public Expedition expedition() {
        return Expedition.ABANDONED_LUMBER_MILL;
    }

    @Override
    public MapCodec<AbandonedLumberMillFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean generate(WorldGenLevel level, RandomSource random, BlockPos origin) {
        Optional<StructurePlacer3D> site = SiteSurvey.findSite(level, random, origin, 6, 14, center -> {
            if (center.getY() < 60 || center.getY() > 95) {
                return Optional.empty();
            }
            // Local +x is facing.getCounterClockWise(); point it (and the waterwheel) at water when there is some.
            Direction wheelSide = findWater(level, center).orElseGet(() -> Direction.Plane.HORIZONTAL.getRandomDirection(random));
            StructurePlacer3D placer = new StructurePlacer3D(level, random, center, wheelSide.getClockWise());
            SiteSurvey survey = placer.surveyGrid(-5, -4, 5, 4);
            return survey.isGentleAndDry(2) ? Optional.of(placer) : Optional.empty();
        });
        site.ifPresent(this::build);
        return site.isPresent();
    }

    private static Optional<Direction> findWater(WorldGenLevel level, BlockPos center) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            for (int distance = 7; distance <= 10; distance++) {
                BlockPos probe = SiteSurvey.surface(level, center.relative(direction, distance).getX(),
                        center.relative(direction, distance).getZ());
                if (!level.getBlockState(probe.below()).getFluidState().isEmpty()) {
                    return Optional.of(direction);
                }
            }
        }
        return Optional.empty();
    }

    private void build(StructurePlacer3D p) {
        p.carveInteriorAir(-6, 0, -5, 6, 10, 5);
        buildFloorAndFrame(p);
        buildRoof(p);
        buildInterior(p);
        buildWaterwheel(p);
        buildLogPiles(p);
    }

    private static void buildFloorAndFrame(StructurePlacer3D p) {
        // Plank floor on the ground, stone-brick pilings under every post.
        for (int x = -5; x <= 5; x++) {
            for (int z = -4; z <= 4; z++) {
                p.place(x, 0, z, Blocks.SPRUCE_PLANKS);
                p.fillFoundationDownward(x, -1, z, 6, isPost(x, z) ? PILING : Palettes.FOUNDATION);
            }
        }
        BlockState post = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
        for (int[] pos : POSTS) {
            p.place(pos[0], 0, pos[1], PILING);
            for (int y = 1; y <= POST_TOP; y++) {
                p.place(pos[0], y, pos[1], post);
            }
        }
        // Tie beams along the long sides.
        BlockState beamX = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        for (int x = -5; x <= 5; x++) {
            p.place(x, POST_TOP + 1, -4, beamX);
            p.place(x, POST_TOP + 1, 4, beamX);
        }
        // Back wall recessed one block behind the posts.
        for (int x = -4; x <= 4; x++) {
            for (int y = 1; y <= POST_TOP; y++) {
                p.place(x, y, -3, Blocks.SPRUCE_PLANKS);
            }
        }
        // Open sides with fence railings, open front with a 3-wide gap.
        for (int z = -3; z <= 3; z++) {
            if (z != 0) {
                p.place(-5, 1, z, Blocks.SPRUCE_FENCE);
                p.place(5, 1, z, Blocks.SPRUCE_FENCE);
            }
        }
        for (int x = -4; x <= 4; x++) {
            if (Math.abs(x) >= 2) {
                p.place(x, 1, 4, Blocks.SPRUCE_FENCE);
            }
        }
    }

    private static void buildRoof(StructurePlacer3D p) {
        RandomSource random = p.random();
        // 1:1 gable running along x: eaves at |z| = 5 (y = 4) up to the ridge at z = 0 (y = 9).
        for (int x = -6; x <= 6; x++) {
            for (int dz = 5; dz >= 1; dz--) {
                int y = 9 - dz;
                for (int side : new int[]{-1, 1}) {
                    if (random.nextFloat() < 0.08F) {
                        continue; // a few missing shingles
                    }
                    Block stairs = random.nextFloat() < 0.3F ? Blocks.MOSSY_COBBLESTONE_STAIRS : Blocks.SPRUCE_STAIRS;
                    p.place(x, y, dz * side, stairs.defaultBlockState()
                            .setValue(StairBlock.FACING, side < 0 ? Direction.SOUTH : Direction.NORTH));
                }
            }
            p.place(x, 8, 0, Blocks.SPRUCE_PLANKS);
            p.place(x, 9, 0, Blocks.MOSSY_COBBLESTONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        }
        // Gable ends, recessed one block inside the corner posts.
        for (int gx : new int[]{-4, 4}) {
            for (int y = POST_TOP + 1; y <= 8; y++) {
                int half = 8 - y;
                for (int z = -half; z <= half; z++) {
                    p.place(gx, y, z, Blocks.SPRUCE_PLANKS);
                }
            }
        }
    }

    private static void buildInterior(StructurePlacer3D p) {
        // Saw table: stonecutter in a rail track, logs waiting beside it.
        p.place(0, 1, 0, Blocks.STONECUTTER.defaultBlockState().setValue(StonecutterBlock.FACING, Direction.SOUTH));
        BlockState rail = Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.EAST_WEST);
        for (int x = -3; x <= 3; x++) {
            if (x != 0) {
                p.place(x, 1, 0, rail);
            }
        }
        BlockState strippedOak = Blocks.STRIPPED_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        BlockState strippedSpruce = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        p.place(-3, 1, 1, strippedOak);
        p.place(-2, 1, 1, strippedOak);
        p.place(2, 1, 1, strippedSpruce);

        BlockState barrel = Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.SOUTH);
        p.placeLootContainer(-4, 1, -2, barrel, Expedition.ABANDONED_LUMBER_MILL.lootTable());
        p.placeLootContainer(-3, 1, -2, barrel, Expedition.ABANDONED_LUMBER_MILL.lootTable());
        p.place(0, 7, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    private static void buildWaterwheel(StructurePlacer3D p) {
        int wheelX = 8, hubY = 2;
        p.carveInteriorAir(7, 0, -4, 9, 6, 4);
        BlockState axle = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        p.place(6, hubY, 0, axle);
        p.place(7, hubY, 0, axle);
        p.place(wheelX, hubY, 0, axle);
        for (int dz = -4; dz <= 4; dz++) {
            for (int dy = -4; dy <= 4; dy++) {
                double d2 = dz * dz + dy * dy;
                if (StructurePlacer3D.onRing(dz, dy, 3)) {
                    p.place(wheelX, hubY + dy, dz, Blocks.SPRUCE_PLANKS);
                } else if ((dz == 0 || dy == 0) && d2 > 0 && d2 < 6.25) {
                    p.place(wheelX, hubY + dy, dz, Blocks.SPRUCE_FENCE); // spokes
                }
            }
        }
        // Paddles at the four cardinal points just outside the rim.
        p.place(wheelX, hubY + 4, 0, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
        p.place(wheelX, hubY - 4, 0, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
        p.place(wheelX, hubY, 4, Blocks.SPRUCE_SLAB);
        p.place(wheelX, hubY, -4, Blocks.SPRUCE_SLAB);
    }

    private static void buildLogPiles(StructurePlacer3D p) {
        RandomSource random = p.random();
        for (int x = -4; x <= -1; x++) {
            for (int z = 6; z <= 7; z++) {
                int y = p.surfaceY(x, z);
                p.placeIfReplaceable(x, y, z, LOGS);
                if (z == 6 && x > -4 && random.nextFloat() < 0.8F) {
                    p.placeIfReplaceable(x, y + 1, z, LOGS);
                }
            }
        }
    }

    private static boolean isPost(int x, int z) {
        for (int[] pos : POSTS) {
            if (pos[0] == x && pos[1] == z) {
                return true;
            }
        }
        return false;
    }
}
