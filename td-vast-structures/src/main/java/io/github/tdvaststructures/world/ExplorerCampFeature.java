package io.github.tdvaststructures.world;

import com.mojang.serialization.MapCodec;
import io.github.tdmods.core.build.Palettes;
import io.github.tdmods.core.build.SiteSurvey;
import io.github.tdmods.core.build.StructurePlacer3D;
import io.github.tdvaststructures.TDVastStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * A small abandoned explorer campsite: a campfire on a trampled dirt/gravel patch, a crumbling
 * cobblestone/mossy cobblestone ruin wall, a lantern on a wall post, a log bench and a loot barrel.
 *
 * <p>Built with td-core's {@link StructurePlacer3D} in its local frame ({@code +z} = facing, {@code +x} = left):
 * <pre>
 *   z=+3   W W W W L      L = lantern post, W = ruin wall (random height 1-2, occasional gaps)
 *   z=+2     B            B = loot barrel facing the fire
 *   z= 0       C          C = campfire on a coarse dirt / gravel patch
 *   z=-2       = =        = = log bench
 *        x: -2 . . . +2
 * </pre>
 *
 * <p>The camp only generates on dry, sturdy ground whose 7x7 footprint varies by at most
 * {@value #MAX_HEIGHT_VARIATION} blocks, so it never hangs off the steep slopes Terrain Diffusion produces.
 */
public record ExplorerCampFeature() implements Feature {
    public static final MapCodec<ExplorerCampFeature> CODEC = MapCodec.unit(ExplorerCampFeature::new);

    public static final ResourceKey<LootTable> LOOT_TABLE =
            ResourceKey.create(Registries.LOOT_TABLE, TDVastStructures.id("chests/explorer_camp"));

    /** Half-width of the footprint that must be (roughly) flat. */
    private static final int FOOTPRINT_RADIUS = 3;
    /** Maximum allowed surface height difference between the centre and any footprint column. */
    private static final int MAX_HEIGHT_VARIATION = 2;

    @Override
    public MapCodec<ExplorerCampFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        return tryPlace(level, random, origin.getX(), origin.getZ());
    }

    /**
     * Soft hook for Terrain Diffusion's Overboost trails (looked up by reflection, signature must not change):
     * puts one camp just past the end of a fortress trail at {@code (hx, hz)}, which runs in direction
     * {@code (dx, dz)}. Tries a few spots 6-10 blocks from the trailhead, forward first, and returns false if none
     * is flat and dry. Only ever reads the 7x7 footprint, so it is cheap and never searches.
     */
    public static boolean placeAtTrailhead(WorldGenLevel level, RandomSource random, int hx, int hz, float dx, float dz) {
        double heading = Math.atan2(dz, dx);
        double[] turns = {0, 0.8, -0.8, 1.6, -1.6, 2.4, -2.4};
        if (random.nextBoolean()) { // vary which side is tried first, so camps are not always on the same hand
            for (int i = 1; i < turns.length; i += 2) { double t = turns[i]; turns[i] = turns[i + 1]; turns[i + 1] = t; }
        }
        for (int dist = 7; dist <= 10; dist += 3) {
            for (double turn : turns) {
                int x = hx + (int) Math.round(Math.cos(heading + turn) * dist);
                int z = hz + (int) Math.round(Math.sin(heading + turn) * dist);
                if (!level.ensureCanWrite(new BlockPos(x - 4, 0, z - 4)) || !level.ensureCanWrite(new BlockPos(x + 4, 0, z + 4))) {
                    continue; // footprint would leave the chunks this step may write
                }
                if (tryPlace(level, random, x, z)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean tryPlace(WorldGenLevel level, RandomSource random, int x, int z) {
        // The heightmap placement modifier hands us the first free block above the surface.
        BlockPos center = SiteSurvey.surface(level, x, z);
        Direction facing = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        StructurePlacer3D placer = new StructurePlacer3D(level, random, center, facing);

        if (!isValidSite(placer)) {
            return false;
        }

        placeFirePatch(placer);
        placeRuinWall(placer);
        placeLanternPost(placer);
        placeBarrel(placer);
        placeBench(placer);
        return true;
    }

    private static boolean isValidSite(StructurePlacer3D placer) {
        if (placer.level().isOutsideBuildHeight(placer.origin().getY() + 3)) {
            return false;
        }
        if (!isCampableGround(placer) || !placer.isReplaceable(0, 0, 0)) {
            return false;
        }
        int r = FOOTPRINT_RADIUS;
        return placer.surveyGrid(-r, -r, r, r).isFlatDryAround(MAX_HEIGHT_VARIATION);
    }

    private static boolean isCampableGround(StructurePlacer3D placer) {
        BlockState ground = placer.get(0, -1, 0);
        BlockPos groundPos = placer.toWorld(0, -1, 0);
        return ground.getFluidState().isEmpty()
                && !ground.is(BlockTags.LEAVES)
                && !ground.is(BlockTags.LOGS)
                && !ground.is(BlockTags.ICE)
                && ground.isFaceSturdy(placer.level(), groundPos, Direction.UP);
    }

    private static void placeFirePatch(StructurePlacer3D placer) {
        RandomSource random = placer.random();
        // Trampled ground around the fire.
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                boolean isCenter = x == 0 && z == 0;
                if (!isCenter && random.nextFloat() < 0.35F) {
                    continue;
                }
                int groundY = placer.surfaceY(x, z) - 1;
                if (placer.get(x, groundY, z).is(BlockTags.DIRT)) {
                    placer.place(x, groundY, z, random.nextFloat() < 0.6F ? Blocks.COARSE_DIRT : Blocks.GRAVEL);
                }
            }
        }

        // Most camps were abandoned recently enough that the fire still smoulders - a handy beacon at night.
        placer.place(0, 0, 0, Blocks.CAMPFIRE.defaultBlockState()
                .setValue(CampfireBlock.FACING, Direction.NORTH)
                .setValue(CampfireBlock.LIT, random.nextFloat() < 0.7F)
                .setValue(CampfireBlock.SIGNAL_FIRE, false));
    }

    private static void placeRuinWall(StructurePlacer3D placer) {
        RandomSource random = placer.random();
        for (int x = -2; x <= 1; x++) { // the +2 slot is reserved for the lantern post
            if (random.nextFloat() < 0.25F) {
                continue; // collapsed gap in the wall
            }
            int baseY = placer.surfaceY(x, 3);
            int height = random.nextFloat() < 0.45F ? 2 : 1;
            for (int dy = 0; dy < height; dy++) {
                placer.placeIfReplaceable(x, baseY + dy, 3, Palettes.RUBBLE);
            }
        }
    }

    private static void placeLanternPost(StructurePlacer3D placer) {
        int y = placer.surfaceY(2, 3);
        if (!placer.isReplaceable(2, y, 3) || !placer.isReplaceable(2, y + 1, 3) || !placer.isReplaceable(2, y + 2, 3)) {
            return;
        }
        placer.place(2, y, 3, Blocks.MOSSY_COBBLESTONE);
        placer.place(2, y + 1, 3, Blocks.MOSSY_COBBLESTONE_WALL);
        placer.place(2, y + 2, 3, Blocks.LANTERN);
    }

    private static void placeBarrel(StructurePlacer3D placer) {
        int y = placer.surfaceY(-1, 2);
        if (placer.isReplaceable(-1, y, 2)) {
            placer.placeLootContainer(-1, y, 2,
                    Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.NORTH), LOOT_TABLE);
        }
    }

    private static void placeBench(StructurePlacer3D placer) {
        BlockState log = Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        for (int x = 0; x <= 1; x++) {
            int y = placer.surfaceY(x, -2);
            placer.placeIfReplaceable(x, y, -2, log);
        }
    }
}
