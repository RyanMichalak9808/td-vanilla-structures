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
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.Optional;
import io.github.tdmods.core.world.TdAltitude;

/**
 * Highland Cairn &amp; Traveler's Bunker on rolling plains, meadows, windswept hills and mountain saddles (Y 85..140).
 *
 * <ul>
 *   <li>At the origin: a 5-block-tall cairn of stacked andesite / cobblestone / mossy cobblestone / tuff, topped
 *       either by a lit signal campfire (its tall smoke column is visible from far away) or by a soul lantern on a tuff
 *       wall under an andesite slab shelter.</li>
 *   <li>Behind it (z -9..-3): a snug 5x5 mossy-stone shelter sunk two blocks into the ground, with stripped spruce
 *       corner pillars, a pitched slab roof, a door with a step down, and a bed, crafting table, furnace and barrel.</li>
 * </ul>
 */
public record HighlandCairnFeature() implements ExpeditionFeature {
    public static final MapCodec<HighlandCairnFeature> CODEC = MapCodec.unit(HighlandCairnFeature::new);

    private static final BlockPalette PILLAR = BlockPalette.of(Blocks.STRIPPED_SPRUCE_LOG);
    private static final BlockPalette ROOF_BOTTOM = slabs(SlabType.BOTTOM);
    private static final BlockPalette ROOF_TOP = slabs(SlabType.TOP);

    @Override
    public Expedition expedition() {
        return Expedition.HIGHLAND_CAIRN;
    }

    @Override
    public MapCodec<HighlandCairnFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean generate(WorldGenLevel level, RandomSource random, BlockPos origin, TdAltitude altitude) {
        Optional<StructurePlacer3D> site = SiteSurvey.findSite(level, random, origin, 6, 10, center -> {
            if (center.getY() < altitude.y(85) || center.getY() > altitude.y(140)) {
                return Optional.empty();
            }
            StructurePlacer3D placer = new StructurePlacer3D(level, random, center,
                    Direction.Plane.HORIZONTAL.getRandomDirection(random));
            SiteSurvey survey = placer.surveyCorners(-4, -10, 4, 2);
            return survey.isGentleAndDry(4) ? Optional.of(placer) : Optional.empty();
        });
        site.ifPresent(this::build);
        return site.isPresent();
    }

    private void build(StructurePlacer3D p) {
        buildCairn(p);
        buildBunker(p);
    }

    private static void buildCairn(StructurePlacer3D p) {
        RandomSource random = p.random();
        BlockPalette stones = Palettes.BOULDERS;
        p.carveInteriorAir(-1, 0, -1, 1, 6, 1);
        // y=0: 3x3 with some corners missing; every placed boulder gets a foundation.
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                boolean corner = x != 0 && z != 0;
                if (!corner || random.nextBoolean()) {
                    p.place(x, 0, z, stones);
                    p.fillFoundationDownward(x, -1, z, 8, Palettes.FOUNDATION);
                }
            }
        }
        // y=1: plus shape, y=2: centre and two arms, y=3: centre.
        p.place(0, 1, 0, stones);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (random.nextFloat() < 0.8F) {
                p.place(d.getStepX(), 1, d.getStepZ(), stones);
            }
        }
        p.place(0, 2, 0, stones);
        Direction arm = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        p.place(arm.getStepX(), 2, arm.getStepZ(), stones);
        p.place(-arm.getStepX(), 2, -arm.getStepZ(), stones);
        p.place(0, 3, 0, stones);

        if (random.nextBoolean()) {
            // Signal campfire: the signal-fire smoke column rises far higher than normal smoke.
            p.place(0, 4, 0, Blocks.MOSSY_COBBLESTONE);
            p.place(0, 5, 0, Blocks.CAMPFIRE.defaultBlockState()
                    .setValue(CampfireBlock.LIT, true).setValue(CampfireBlock.SIGNAL_FIRE, true));
        } else {
            // Sheltered soul lantern.
            p.place(0, 4, 0, Blocks.TUFF_WALL);
            p.place(0, 5, 0, Blocks.SOUL_LANTERN);
            p.place(0, 6, 0, Blocks.ANDESITE_SLAB);
        }
    }

    private static void buildBunker(StructurePlacer3D p) {
        // Outer frame x -3..3, z -9..-3; walls on x -2..2, z -8..-4; interior x -1..1, z -7..-5; floor at y = -2.
        int minZ = -9, maxZ = -3;
        p.carveInteriorAir(-1, -1, -7, 1, 2, -5);
        for (int x = -1; x <= 1; x++) {
            for (int z = -7; z <= -5; z++) {
                p.place(x, -2, z, Palettes.MOSSY_STONE);
                p.fillFoundationDownward(x, -3, z, 6, Palettes.FOUNDATION);
            }
        }
        p.framedBox(-3, minZ, 3, maxZ, -2, 1, PILLAR, Palettes.MOSSY_STONE, 0);
        // Foundation under everything framedBox placed: the 5x5 wall ring and the four 2x2 corner pillars.
        for (int x = -3; x <= 3; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                boolean wallRing = Math.abs(x) <= 2 && z >= -8 && z <= -4 && (Math.abs(x) == 2 || z == -8 || z == -4);
                boolean cornerPillar = Math.abs(x) >= 2 && (z <= minZ + 1 || z >= maxZ - 1);
                if (wallRing || cornerPillar) {
                    p.fillFoundationDownward(x, -3, z, 8, Palettes.FOUNDATION);
                }
            }
        }

        buildRoof(p, minZ, maxZ);
        buildDoor(p);
        buildFurnishings(p);
    }

    private static void buildRoof(StructurePlacer3D p, int minZ, int maxZ) {
        for (int z = minZ; z <= maxZ; z++) {
            p.place(-3, 2, z, ROOF_BOTTOM);
            p.place(3, 2, z, ROOF_BOTTOM);
            p.place(-2, 2, z, ROOF_TOP);
            p.place(2, 2, z, ROOF_TOP);
            p.place(-1, 3, z, ROOF_BOTTOM);
            p.place(1, 3, z, ROOF_BOTTOM);
            p.place(0, 3, z, ROOF_TOP);
        }
        // Gable infill under the ridge at both end walls.
        for (int z : new int[]{-8, -4}) {
            for (int x = -1; x <= 1; x++) {
                p.place(x, 2, z, Palettes.MOSSY_STONE);
            }
        }
    }

    private static void buildDoor(StructurePlacer3D p) {
        BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH);
        p.place(0, -1, -4, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        p.place(0, 0, -4, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        // Step down from the surrounding ground to the sunken floor.
        p.carveInteriorAir(0, 0, -3, 0, 1, -3);
        p.place(0, -1, -3, Blocks.MOSSY_COBBLESTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
        p.fillFoundationDownward(0, -2, -3, 6, Palettes.FOUNDATION);
    }

    private static void buildFurnishings(StructurePlacer3D p) {
        BlockState bed = Blocks.BED.red().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        p.place(-1, -1, -5, bed.setValue(BlockStateProperties.BED_PART, BedPart.FOOT));
        p.place(-1, -1, -6, bed.setValue(BlockStateProperties.BED_PART, BedPart.HEAD));
        p.place(1, -1, -7, Blocks.CRAFTING_TABLE);
        p.place(1, -1, -6, Blocks.FURNACE.defaultBlockState().setValue(AbstractFurnaceBlock.FACING, Direction.WEST));
        p.placeLootContainer(1, -1, -5, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.WEST),
                Expedition.HIGHLAND_CAIRN.lootTable());
        p.place(1, 0, -7, Blocks.LANTERN); // standing on the crafting table
    }

    private static BlockPalette slabs(SlabType type) {
        return BlockPalette.builder()
                .add(Blocks.MOSSY_COBBLESTONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, type), 50)
                .add(Blocks.STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, type), 30)
                .add(Blocks.MOSSY_STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, type), 20)
                .build();
    }
}
