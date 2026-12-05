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
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;
import io.github.tdmods.core.world.TdAltitude;

/**
 * Dwarven Cliffside Mine Entrance, on a steep slope (>= 6 blocks of height difference across a 7x7 footprint) between
 * Y 70 and 160. Local {@code +z} points downhill (out of the mountain), {@code -z} into it.
 *
 * <pre>
 *   z = -L..-1  3x3 tunnel (14-18 long) with timber arches every 4 blocks, ore veins in the walls, rails, minecarts
 *   z =  0..2   5-wide x 4-tall dark-oak/spruce portal jutting out of the cliff, stone-brick buttresses, lanterns
 *   z =  3..5   wooden loading platform on log stilts, broken rails running off it
 * </pre>
 */
public record CliffMineEntranceFeature() implements ExpeditionFeature {
    public static final MapCodec<CliffMineEntranceFeature> CODEC = MapCodec.unit(CliffMineEntranceFeature::new);

    private static final BlockPalette ORE_VEIN = BlockPalette.builder()
            .add(Blocks.RAW_IRON_BLOCK, 30)
            .add(Blocks.RAW_COPPER_BLOCK, 30)
            .add(Blocks.COAL_ORE, 40)
            .build();
    private static final BlockPalette TUNNEL_FLOOR = BlockPalette.builder()
            .add(Blocks.GRAVEL, 30)
            .add(Blocks.COBBLESTONE, 40)
            .add(Blocks.STONE, 30)
            .build();
    private static final BlockPalette ROCK = BlockPalette.builder()
            .add(Blocks.STONE, 60)
            .add(Blocks.COBBLESTONE, 25)
            .add(Blocks.ANDESITE, 15)
            .build();
    private static final BlockPalette TIMBER_POST = BlockPalette.of(Blocks.DARK_OAK_LOG);
    private static final BlockPalette STILT = BlockPalette.of(Blocks.SPRUCE_LOG);

    @Override
    public Expedition expedition() {
        return Expedition.CLIFF_MINE_ENTRANCE;
    }

    @Override
    public MapCodec<CliffMineEntranceFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean generate(WorldGenLevel level, RandomSource random, BlockPos origin, TdAltitude altitude) {
        Optional<StructurePlacer3D> site = SiteSurvey.findSite(level, random, origin, 4, 16, center -> {
            if (center.getY() < altitude.y(70) || center.getY() > altitude.y(160)) {
                return Optional.empty();
            }
            StructurePlacer3D placer = new StructurePlacer3D(level, random, center, SiteSurvey.downhill(level, center, 3));
            SiteSurvey survey = placer.surveyGrid(-3, -3, 3, 3);
            if (survey.hasLiquidSurface() || survey.heightDiff() < 6) {
                return Optional.empty();
            }
            // Solid mountain behind (rock above the tunnel ceiling) and open air in front of the portal.
            boolean mountainBehind = placer.surfaceY(0, -4) >= 4 && placer.surfaceY(0, -8) >= 4;
            boolean openFront = placer.surfaceY(0, 4) <= 1;
            return mountainBehind && openFront ? Optional.of(placer) : Optional.empty();
        });
        site.ifPresent(this::build);
        return site.isPresent();
    }

    private void build(StructurePlacer3D p) {
        RandomSource random = p.random();
        int length = 14 + random.nextInt(5);

        // Air envelopes: tunnel, portal and the platform's headroom (clears the hillside around the entrance).
        p.carveInteriorAir(-1, 0, -length, 1, 2, -1);
        p.carveInteriorAir(-2, 0, 0, 2, 3, 2);
        p.carveInteriorAir(-3, 0, 3, 3, 3, 5);

        buildTunnel(p, length);
        buildPortal(p);
        buildPlatform(p);
        buildRailsAndCarts(p, length);
    }

    private static void buildTunnel(StructurePlacer3D p, int length) {
        RandomSource random = p.random();
        for (int z = -length - 1; z <= -1; z++) {
            for (int x = -2; x <= 2; x++) {
                for (int y = -1; y <= 3; y++) {
                    boolean shell = x == -2 || x == 2 || y == -1 || y == 3 || z == -length - 1;
                    if (!shell) {
                        continue;
                    }
                    if (!p.isSolidTerrain(x, y, z)) {
                        p.place(x, y, z, ROCK); // seal caves and cliff faces the tunnel breaks into
                    } else if ((x == -2 || x == 2 || y == 3) && random.nextFloat() < 0.18F) {
                        p.place(x, y, z, ORE_VEIN); // exposed veins
                    }
                }
            }
            for (int x = -1; x <= 1; x++) {
                p.place(x, -1, z, TUNNEL_FLOOR);
            }
        }

        // Timber support arches every 4 blocks: fence legs and a dark-oak beam, 2 blocks of headroom in the middle.
        BlockState beam = Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        for (int z = -4; z > -length; z -= 4) {
            for (int y = 0; y <= 1; y++) {
                p.place(-1, y, z, Blocks.SPRUCE_FENCE);
                p.place(1, y, z, Blocks.SPRUCE_FENCE);
            }
            for (int x = -1; x <= 1; x++) {
                p.place(x, 2, z, beam);
            }
        }

        // A supply barrel and a lantern at the dead end.
        p.placeLootContainer(-1, 0, -length,
                Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP),
                Expedition.CLIFF_MINE_ENTRANCE.lootTable());
        p.place(-1, 1, -length, Blocks.LANTERN);
    }

    private static void buildPortal(StructurePlacer3D p) {
        BlockState lintel = Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        for (int z = 0; z <= 2; z++) {
            // Floor and foundation under the whole portal.
            for (int x = -3; x <= 3; x++) {
                if (Math.abs(x) <= 1) {
                    p.place(x, -1, z, Blocks.SPRUCE_PLANKS);
                }
                p.fillFoundationDownward(x, Math.abs(x) <= 1 ? -2 : -1, z, 16, Palettes.FOUNDATION);
            }
            boolean frame = z == 0 || z == 2;
            for (int y = 0; y <= 2; y++) {
                p.place(-2, y, z, frame ? TIMBER_POST : BlockPalette.of(Blocks.SPRUCE_PLANKS));
                p.place(2, y, z, frame ? TIMBER_POST : BlockPalette.of(Blocks.SPRUCE_PLANKS));
            }
            for (int x = -2; x <= 2; x++) {
                p.place(x, 3, z, frame ? lintel : Blocks.SPRUCE_PLANKS.defaultBlockState());
                p.place(x, 4, z, Blocks.SPRUCE_SLAB);
            }
        }

        // Eave trim around the roof and stone-brick buttresses either side of the portal.
        p.stairTrim(-3, 3, 3, 3, 4, Blocks.SPRUCE_STAIRS, Direction.NORTH, false);
        p.stairTrim(-3, 0, -3, 2, 4, Blocks.SPRUCE_STAIRS, Direction.EAST, false);
        p.stairTrim(3, 0, 3, 2, 4, Blocks.SPRUCE_STAIRS, Direction.WEST, false);
        for (int side : new int[]{-3, 3}) {
            Direction out = side > 0 ? Direction.WEST : Direction.EAST; // stair back toward the portal
            for (int z : new int[]{0, 2}) {
                p.place(side, 0, z, Palettes.WEATHERED_STONE_BRICKS);
                p.place(side, 1, z, Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, out));
            }
            p.place(side, 0, 1, Blocks.STONE_BRICK_WALL);
        }

        // Hanging lanterns in the corners of the front frame.
        BlockState hanging = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        p.place(-1, 2, 2, hanging);
        p.place(1, 2, 2, hanging);
    }

    private static void buildPlatform(StructurePlacer3D p) {
        RandomSource random = p.random();
        for (int z = 3; z <= 5; z++) {
            for (int x = -2; x <= 2; x++) {
                p.place(x, -1, z, Blocks.SPRUCE_PLANKS);
            }
        }
        for (int x : new int[]{-2, 2}) {
            for (int z : new int[]{3, 5}) {
                p.fillFoundationDownward(x, -2, z, 24, STILT); // log stilts down the slope
            }
        }
        // Broken railing.
        for (int z = 3; z <= 5; z++) {
            for (int x = -2; x <= 2; x++) {
                boolean edge = x == -2 || x == 2 || z == 5;
                if (edge && x != 0 && random.nextFloat() >= 0.15F) {
                    p.place(x, 0, z, Blocks.SPRUCE_FENCE);
                }
            }
        }
    }

    private static void buildRailsAndCarts(StructurePlacer3D p, int length) {
        RandomSource random = p.random();
        BlockState rail = Blocks.RAIL.defaultBlockState(); // north-south, rotated with the structure
        for (int z = -length + 1; z <= 4; z++) {
            if (random.nextFloat() >= 0.2F) {
                p.place(0, 0, z, rail); // "broken" track: about one rail in five is missing
            }
        }
        int carts = 1 + random.nextInt(2);
        for (int i = 0; i < carts; i++) {
            int z = -2 - random.nextInt(Math.max(1, length - 4));
            p.place(0, 0, z, rail);
            p.spawnChestMinecart(EntityTypes.CHEST_MINECART, 0, 0, z, Expedition.CLIFF_MINE_ENTRANCE.lootTable());
        }
    }
}
