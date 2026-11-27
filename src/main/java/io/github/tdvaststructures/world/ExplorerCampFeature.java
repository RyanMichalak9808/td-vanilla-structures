package io.github.tdvaststructures.world;

import com.mojang.serialization.MapCodec;
import io.github.tdvaststructures.TDVastStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * A small abandoned explorer campsite: a campfire on a trampled dirt/gravel patch, a crumbling
 * cobblestone/mossy cobblestone ruin wall, a lantern on a wall post, a log bench and a loot barrel.
 *
 * <p>Layout (local coordinates, {@code F} = forward/facing, {@code R} = right of facing, campfire at 0,0):
 * <pre>
 *   F=+3   L W W W W      L = lantern post, W = ruin wall (random height 1-2, occasional gaps)
 *   F=+2         B        B = loot barrel facing the fire
 *   F= 0       C          C = campfire on a coarse dirt / gravel patch
 *   F=-2     = =          = = log bench
 *        R: -2 . . . +2
 * </pre>
 *
 * <p>The camp only generates on dry, sturdy ground whose 7x7 footprint varies by at most
 * {@value #MAX_HEIGHT_VARIATION} blocks, so it never hangs off the steep slopes Terrain Diffusion produces.
 *
 * <p>In Minecraft 26.3 a {@link Feature} is a self-contained record (the old configured feature + config split was
 * merged); this one has no configuration, so its codec is a unit codec.
 */
public record ExplorerCampFeature() implements Feature {
    public static final MapCodec<ExplorerCampFeature> CODEC = MapCodec.unit(ExplorerCampFeature::new);

    public static final ResourceKey<LootTable> LOOT_TABLE =
            ResourceKey.create(Registries.LOOT_TABLE, TDVastStructures.id("chests/explorer_camp"));

    /** Half-width of the footprint that must be (roughly) flat. */
    private static final int FOOTPRINT_RADIUS = 3;
    /** Maximum allowed surface height difference between the centre and any footprint column. */
    private static final int MAX_HEIGHT_VARIATION = 2;
    /** Worldgen flag: notify clients, but do not trigger neighbour updates (standard for features). */
    private static final int FLAGS = Block.UPDATE_CLIENTS;

    @Override
    public MapCodec<ExplorerCampFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        // The heightmap placement modifier hands us the first free block above the surface.
        int centerY = surfaceY(level, origin.getX(), origin.getZ());
        BlockPos center = new BlockPos(origin.getX(), centerY, origin.getZ());

        if (!isValidSite(level, center)) {
            return false;
        }

        Direction facing = Direction.Plane.HORIZONTAL.getRandomDirection(random);

        placeFirePatch(level, random, center, facing);
        placeRuinWall(level, random, center, facing);
        placeLanternPost(level, center, facing);
        placeBarrel(level, random, center, facing);
        placeBench(level, center, facing);
        return true;
    }

    // ------------------------------------------------------------------------------------------------
    // Site validation
    // ------------------------------------------------------------------------------------------------

    private static boolean isValidSite(WorldGenLevel level, BlockPos center) {
        if (level.isOutsideBuildHeight(center.getY()) || level.isOutsideBuildHeight(center.getY() + 3)) {
            return false;
        }
        if (!isCampableGround(level, center.below()) || !isReplaceable(level.getBlockState(center))) {
            return false;
        }

        for (int dx = -FOOTPRINT_RADIUS; dx <= FOOTPRINT_RADIUS; dx++) {
            for (int dz = -FOOTPRINT_RADIUS; dz <= FOOTPRINT_RADIUS; dz++) {
                int x = center.getX() + dx;
                int z = center.getZ() + dz;
                int y = surfaceY(level, x, z);
                if (Math.abs(y - center.getY()) > MAX_HEIGHT_VARIATION) {
                    return false; // too steep: would look like a floating or buried camp
                }
                if (!level.getBlockState(new BlockPos(x, y - 1, z)).getFluidState().isEmpty()) {
                    return false; // shoreline / pond inside the footprint
                }
            }
        }
        return true;
    }

    private static boolean isCampableGround(WorldGenLevel level, BlockPos groundPos) {
        BlockState ground = level.getBlockState(groundPos);
        return ground.getFluidState().isEmpty()
                && !ground.is(BlockTags.LEAVES)
                && !ground.is(BlockTags.LOGS)
                && !ground.is(BlockTags.ICE)
                && ground.isFaceSturdy(level, groundPos, Direction.UP);
    }

    private static boolean isReplaceable(BlockState state) {
        return (state.isAir() || state.canBeReplaced()) && state.getFluidState().isEmpty();
    }

    // ------------------------------------------------------------------------------------------------
    // Camp pieces
    // ------------------------------------------------------------------------------------------------

    private static void placeFirePatch(WorldGenLevel level, RandomSource random, BlockPos center, Direction facing) {
        // Trampled ground around the fire.
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                boolean isCenter = dx == 0 && dz == 0;
                if (!isCenter && random.nextFloat() < 0.35F) {
                    continue;
                }
                BlockPos ground = groundAt(level, center.getX() + dx, center.getZ() + dz);
                if (level.getBlockState(ground).is(BlockTags.DIRT)) {
                    BlockState patch = random.nextFloat() < 0.6F
                            ? Blocks.COARSE_DIRT.defaultBlockState()
                            : Blocks.GRAVEL.defaultBlockState();
                    level.setBlock(ground, patch, FLAGS);
                }
            }
        }

        // Most camps were abandoned recently enough that the fire still smoulders - a handy beacon at night.
        BlockState campfire = Blocks.CAMPFIRE.defaultBlockState()
                .setValue(CampfireBlock.FACING, facing.getOpposite())
                .setValue(CampfireBlock.LIT, random.nextFloat() < 0.7F)
                .setValue(CampfireBlock.SIGNAL_FIRE, false);
        level.setBlock(center, campfire, FLAGS);
    }

    private static void placeRuinWall(WorldGenLevel level, RandomSource random, BlockPos center, Direction facing) {
        // Right-hand offsets -1..+2; the -2 slot is reserved for the lantern post.
        for (int right = -1; right <= 2; right++) {
            if (random.nextFloat() < 0.25F) {
                continue; // collapsed gap in the wall
            }
            BlockPos base = surfaceAt(level, local(center, facing, right, 3));
            int height = random.nextFloat() < 0.45F ? 2 : 1;
            for (int dy = 0; dy < height; dy++) {
                BlockPos pos = base.above(dy);
                if (isReplaceable(level.getBlockState(pos))) {
                    level.setBlock(pos, ruinBlock(random), FLAGS);
                }
            }
        }
    }

    private static void placeLanternPost(WorldGenLevel level, BlockPos center, Direction facing) {
        BlockPos base = surfaceAt(level, local(center, facing, -2, 3));
        if (!isReplaceable(level.getBlockState(base))
                || !isReplaceable(level.getBlockState(base.above()))
                || !isReplaceable(level.getBlockState(base.above(2)))) {
            return;
        }
        level.setBlock(base, Blocks.MOSSY_COBBLESTONE.defaultBlockState(), FLAGS);
        level.setBlock(base.above(), Blocks.MOSSY_COBBLESTONE_WALL.defaultBlockState(), FLAGS);
        level.setBlock(base.above(2), Blocks.LANTERN.defaultBlockState(), FLAGS);
    }

    private static void placeBarrel(WorldGenLevel level, RandomSource random, BlockPos center, Direction facing) {
        BlockPos pos = surfaceAt(level, local(center, facing, 1, 2));
        if (!isReplaceable(level.getBlockState(pos))) {
            return;
        }
        BlockState barrel = Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, facing.getOpposite());
        level.setBlock(pos, barrel, FLAGS);
        RandomizableContainer.setBlockEntityLootTable(level, random, pos, LOOT_TABLE);
    }

    private static void placeBench(WorldGenLevel level, BlockPos center, Direction facing) {
        BlockState log = Blocks.SPRUCE_LOG.defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, facing.getClockWise().getAxis());
        for (int right = -1; right <= 0; right++) {
            BlockPos pos = surfaceAt(level, local(center, facing, right, -2));
            if (isReplaceable(level.getBlockState(pos))) {
                level.setBlock(pos, log, FLAGS);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------------------------------------

    private static BlockState ruinBlock(RandomSource random) {
        float roll = random.nextFloat();
        if (roll < 0.5F) {
            return Blocks.MOSSY_COBBLESTONE.defaultBlockState();
        }
        if (roll < 0.85F) {
            return Blocks.COBBLESTONE.defaultBlockState();
        }
        return Blocks.MOSSY_COBBLESTONE_SLAB.defaultBlockState();
    }

    /** Rotates a (right, forward) offset around the camp centre according to {@code facing}. */
    private static BlockPos local(BlockPos center, Direction facing, int right, int forward) {
        return center.relative(facing, forward).relative(facing.getClockWise(), right);
    }

    /** First free (air/replaceable) block above the surface of the column containing {@code pos}. */
    private static BlockPos surfaceAt(WorldGenLevel level, BlockPos pos) {
        return new BlockPos(pos.getX(), surfaceY(level, pos.getX(), pos.getZ()), pos.getZ());
    }

    /** The surface block itself (one below {@link #surfaceAt}). */
    private static BlockPos groundAt(WorldGenLevel level, int x, int z) {
        return new BlockPos(x, surfaceY(level, x, z) - 1, z);
    }

    private static int surfaceY(WorldGenLevel level, int x, int z) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }
}
