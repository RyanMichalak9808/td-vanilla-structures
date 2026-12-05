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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.Optional;
import io.github.tdmods.core.world.TdAltitude;

/**
 * Sky-Watcher Observatory: a stone-brick tower on a high peak or ridge (surface Y >= 125).
 *
 * <ul>
 *   <li>y=0: round stone-brick base (r=5) on a full downward foundation skirt.</li>
 *   <li>y=1..8: recessed stone/mossy-brick cylinder (r=4) framed by 8 stripped spruce pillars, arrow slits (iron bars
 *       over inverted stone-brick stair sills), a door, and an interior spiral staircase around a central post.</li>
 *   <li>y=9: overhanging observation deck (r=5) of oxidized cut copper, with oxidized cut copper slab and copper grate
 *       rim, carried on inverted-stair corbels, with a grate railing at y=10.</li>
 *   <li>y=10..12: open-slit hemispherical dome of oxidized copper and tinted glass, housing a telescope (lectern +
 *       copper lightning rods angled out of the slit) and the loot chest.</li>
 * </ul>
 */
public record SkyWatcherObservatoryFeature() implements ExpeditionFeature {
    public static final MapCodec<SkyWatcherObservatoryFeature> CODEC = MapCodec.unit(SkyWatcherObservatoryFeature::new);

    private static final int MIN_Y = 125;
    /** Steep summits are fine: the foundation skirt (up to 32 deep) props up the low side. */
    private static final int MAX_SLOPE = 18;
    private static final int TOWER_TOP = 8;
    private static final int DECK_Y = 9;
    private static final int[][] PILLARS = {{5, 0}, {-5, 0}, {0, 5}, {0, -5}, {4, 3}, {-3, 4}, {-4, -3}, {3, -4}};
    /** Spiral staircase steps (radius 1 around the central post), one block higher per step. */
    private static final int[][] SPIRAL = {{1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}, {0, -1}, {1, -1}};

    private static final BlockPalette DOME = BlockPalette.builder()
            .add(Blocks.COPPER_BLOCK.weathering().oxidized(), 55)
            .add(Blocks.CUT_COPPER.weathering().oxidized(), 20)
            .add(Blocks.TINTED_GLASS, 25)
            .build();

    @Override
    public Expedition expedition() {
        return Expedition.SKY_WATCHER_OBSERVATORY;
    }

    @Override
    public MapCodec<SkyWatcherObservatoryFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean generate(WorldGenLevel level, RandomSource random, BlockPos origin, TdAltitude altitude) {
        Optional<StructurePlacer3D> site = SiteSurvey.findSite(level, random, origin, 6, 12, center -> {
            if (center.getY() < altitude.y(MIN_Y)) {
                return Optional.empty();
            }
            StructurePlacer3D placer = new StructurePlacer3D(level, random, center,
                    Direction.Plane.HORIZONTAL.getRandomDirection(random));
            SiteSurvey survey = placer.surveyCorners(-5, -5, 5, 5);
            return survey.hasLiquidSurface() || survey.heightDiff() > MAX_SLOPE
                    ? Optional.empty() : Optional.of(placer);
        });
        site.ifPresent(this::build);
        return site.isPresent();
    }

    private void build(StructurePlacer3D p) {
        // Air envelope for the whole tower so a ridge never clips into it.
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                if (StructurePlacer3D.inDisc(x, z, 5)) {
                    p.carveInteriorAir(x, 1, z, x, 13, z);
                }
            }
        }

        // Base disc + foundation skirt down to solid rock.
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                if (StructurePlacer3D.inDisc(x, z, 5)) {
                    boolean interior = x * x + z * z < 12.25;
                    p.place(x, 0, z, interior ? Blocks.SPRUCE_PLANKS.defaultBlockState() : Palettes.WEATHERED_STONE_BRICKS.pick(p.random()));
                    p.fillFoundationDownward(x, -1, z, 32, Palettes.FOUNDATION);
                }
            }
        }

        buildTowerWall(p);
        buildPillars(p);
        buildDoorAndSlits(p);
        buildSpiral(p);
        buildDeck(p);
        buildDome(p);
    }

    private static void buildTowerWall(StructurePlacer3D p) {
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                if (StructurePlacer3D.onRing(x, z, 4)) {
                    for (int y = 1; y <= TOWER_TOP; y++) {
                        p.place(x, y, z, Palettes.MOSSY_STONE);
                    }
                }
            }
        }
    }

    private static void buildPillars(StructurePlacer3D p) {
        BlockState log = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
        for (int[] pillar : PILLARS) {
            boolean overDoor = pillar[0] == 0 && pillar[1] == 5;
            for (int y = overDoor ? 3 : 1; y <= TOWER_TOP; y++) {
                p.place(pillar[0], y, pillar[1], log);
            }
        }
    }

    private static void buildDoorAndSlits(StructurePlacer3D p) {
        // Door on the front (+z) of the ring, under the shortened front pillar.
        BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH);
        p.place(0, 1, 4, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        p.place(0, 2, 4, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        p.place(0, 1, 5, Blocks.AIR.defaultBlockState());
        p.place(0, 2, 5, Blocks.AIR.defaultBlockState());

        // Arrow slits on the four diagonals: iron bars over an inverted stair sill.
        for (int[] slit : new int[][]{{3, 3}, {-3, 3}, {3, -3}, {-3, -3}}) {
            Direction out = slit[1] > 0 ? Direction.SOUTH : Direction.NORTH;
            p.place(slit[0], 3, slit[1], Blocks.STONE_BRICK_STAIRS.defaultBlockState()
                    .setValue(StairBlock.FACING, out.getOpposite()).setValue(StairBlock.HALF, Half.TOP));
            p.place(slit[0], 4, slit[1], Blocks.IRON_BARS);
            p.place(slit[0], 5, slit[1], Blocks.IRON_BARS);
        }
    }

    private static void buildSpiral(StructurePlacer3D p) {
        BlockState post = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
        for (int y = 1; y <= TOWER_TOP; y++) {
            p.place(0, y, 0, post);
        }
        for (int step = 0; step < SPIRAL.length; step++) {
            int[] here = SPIRAL[step];
            int[] next = SPIRAL[(step + 1) % SPIRAL.length];
            Direction up = directionBetween(here, next);
            p.place(here[0], step + 1, here[1], Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, up));
        }
        // A lantern hanging under the deck lights the stairwell.
        p.place(2, TOWER_TOP, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    private static void buildDeck(StructurePlacer3D p) {
        BlockState deck = Blocks.CUT_COPPER.weathering().oxidized().defaultBlockState();
        BlockState rimSlab = Blocks.CUT_COPPER_SLAB.weathering().oxidized().defaultBlockState()
                .setValue(SlabBlock.TYPE, SlabType.TOP);
        BlockState grate = Blocks.COPPER_GRATE.weathering().oxidized().defaultBlockState();

        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                if (!StructurePlacer3D.inDisc(x, z, 5)) {
                    continue;
                }
                boolean rim = x * x + z * z > 20.25;
                if (rim) {
                    p.place(x, DECK_Y, z, (x + z) % 2 == 0 ? grate : rimSlab);
                    // Railing (with a little ruin decay) and corbels under the overhang.
                    if (p.random().nextFloat() >= 0.12F) {
                        p.place(x, DECK_Y + 1, z, grate);
                    }
                    if (!isPillar(x, z)) {
                        p.place(x, TOWER_TOP, z, Blocks.STONE_BRICK_STAIRS.defaultBlockState()
                                .setValue(StairBlock.FACING, inward(x, z)).setValue(StairBlock.HALF, Half.TOP));
                    }
                } else {
                    p.place(x, DECK_Y, z, deck);
                }
            }
        }
        // Stairwell opening above the last two spiral steps.
        p.place(0, DECK_Y, -1, Blocks.AIR.defaultBlockState());
        p.place(1, DECK_Y, -1, Blocks.AIR.defaultBlockState());
        // Deck lanterns.
        p.place(4, DECK_Y + 1, 0, Blocks.LANTERN);
        p.place(-4, DECK_Y + 1, 0, Blocks.LANTERN);
    }

    private static void buildDome(StructurePlacer3D p) {
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                for (int y = DECK_Y + 1; y <= DECK_Y + 3; y++) {
                    double d = Math.sqrt(x * x + (y - DECK_Y) * (double) (y - DECK_Y) + z * z);
                    boolean slit = x == 0 && z > 0;
                    if (d >= 2.5 && d < 3.5 && !slit) {
                        p.place(x, y, z, DOME);
                    }
                }
            }
        }
        // Telescope: lectern with two copper lightning rods angled out through the open slit.
        p.place(0, DECK_Y + 1, 0, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, Direction.NORTH));
        BlockState tube = Blocks.LIGHTNING_ROD.weathering().unaffected().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.SOUTH);
        p.place(0, DECK_Y + 2, 0, tube);
        p.place(0, DECK_Y + 2, 1, tube);
        p.placeLootContainer(-2, DECK_Y + 1, 0,
                Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.EAST),
                Expedition.SKY_WATCHER_OBSERVATORY.lootTable());
    }

    private static boolean isPillar(int x, int z) {
        for (int[] pillar : PILLARS) {
            if (pillar[0] == x && pillar[1] == z) {
                return true;
            }
        }
        return false;
    }

    /** The stair facing that points from a rim cell back toward the tower axis. */
    private static Direction inward(int x, int z) {
        if (Math.abs(x) >= Math.abs(z)) {
            return x > 0 ? Direction.WEST : Direction.EAST;
        }
        return z > 0 ? Direction.NORTH : Direction.SOUTH;
    }

    private static Direction directionBetween(int[] from, int[] to) {
        int dx = to[0] - from[0], dz = to[1] - from[1];
        if (dx > 0) return Direction.EAST;
        if (dx < 0) return Direction.WEST;
        return dz > 0 ? Direction.SOUTH : Direction.NORTH;
    }
}
