package io.github.tdexpeditions.world.mega;

import io.github.tdexpeditions.Megastructure;
import io.github.tdmods.core.build.BlockPalette;
import io.github.tdmods.core.build.Palettes;
import io.github.tdmods.core.build.StructurePlacer3D;
import io.github.tdmods.core.structure.StructurePlan;
import io.github.tdmods.core.structure.TerrainSampler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;

import java.util.Optional;

/**
 * The Titan's Stairway &amp; Sky-Citadel: a weathered 9-wide stone-brick grand staircase climbing 60-80 blocks up a
 * mountain to a ruined 28x28 citadel on a summit above Y 150.
 *
 * <p>Local frame: origin at the foot of the stair, {@code +z} = uphill toward the summit. The stair climbs in flights
 * of 10 blocks with 3-deep landings; successive flights jog 3 blocks left or right, so each landing is a 15-wide
 * switchback turn. Every landing carries a pair of guardian statues, and every 20 vertical blocks a gatehouse (two
 * crenellated towers and an arch with a raised portcullis) spans the stair. Stairs and landings sit on masonry
 * foundations down to the rock and have headroom carved out of the slope.
 */
public record TitansStairwayPlan(Header header, int rise) implements StructurePlan {
    public static final Identifier TYPE = Megastructure.TITANS_STAIRWAY.identifier();

    static final int FLIGHT = 10, LANDING = 3, HALF_W = 4, JOG = 3, CITADEL = 28, MIN_RISE = 60, MAX_RISE = 80;
    static final int MIN_SUMMIT_Y = 151;

    private static final BlockPalette STONE = Palettes.WEATHERED_STONE_BRICKS;
    private static final BlockPalette COURTYARD = BlockPalette.builder()
            .add(Blocks.COBBLESTONE, 30)
            .add(Blocks.MOSSY_COBBLESTONE, 25)
            .add(Blocks.STONE_BRICKS, 25)
            .add(Blocks.MOSS_BLOCK, 10)
            .add(Blocks.GRAVEL, 10)
            .build();

    // ------------------------------------------------------------------------------------------------
    // Planning
    // ------------------------------------------------------------------------------------------------

    public static Optional<TitansStairwayPlan> plan(TerrainSampler terrain, int centerX, int centerZ, long seed) {
        // 1. The highest dry point near the start chunk is the summit.
        int sx = 0, sz = 0, sy = Integer.MIN_VALUE;
        for (int dx = -48; dx <= 48; dx += 8) {
            for (int dz = -48; dz <= 48; dz += 8) {
                int x = centerX + dx, z = centerZ + dz;
                int y = terrain.surfaceY(x, z);
                if (y > sy && !terrain.isLiquid(x, z)) {
                    sx = x;
                    sz = z;
                    sy = y;
                }
            }
        }
        if (sy < terrain.altitude().y(MIN_SUMMIT_Y)) {
            return Optional.empty();
        }
        // 2. Walk down each side until the drop reaches 60; keep the side whose slope matches the stair's length and
        //    whose foot lies toward the start chunk (so the whole structure stays within reference range).
        Optional<TitansStairwayPlan> best = Optional.empty();
        double bestScore = Double.MAX_VALUE;
        for (Direction down : Direction.Plane.HORIZONTAL) {
            for (int k = 16; k <= 112; k += 2) {
                int x = sx + down.getStepX() * k, z = sz + down.getStepZ() * k;
                int drop = sy - terrain.surfaceY(x, z);
                if (drop < MIN_RISE) {
                    continue;
                }
                int rise = Math.min(drop, MAX_RISE);
                int run = runLength(rise);
                if (Math.abs(run + CITADEL / 2 - k) > 30 || terrain.isLiquid(x, z)) {
                    break;
                }
                double towardCenter = (centerX - sx) * down.getStepX() + (centerZ - sz) * down.getStepZ();
                double score = Math.abs(run + CITADEL / 2.0 - k) - towardCenter * 0.5;
                if (score < bestScore) {
                    bestScore = score;
                    BlockPos foot = new BlockPos(x, sy - rise, z);
                    best = Optional.of(new TitansStairwayPlan(new Header(foot, down.getOpposite(), seed), rise));
                }
                break;
            }
        }
        return best;
    }

    /** Horizontal length of all flights and landings for a given rise. */
    static int runLength(int rise) {
        int flights = (rise + FLIGHT - 1) / FLIGHT;
        return rise + (flights - 1) * LANDING;
    }

    static int offset(int flight) {
        return flight % 2 == 0 ? -JOG : JOG;
    }

    // ------------------------------------------------------------------------------------------------
    // Persistence
    // ------------------------------------------------------------------------------------------------

    public static TitansStairwayPlan load(Header header, CompoundTag data) {
        return new TitansStairwayPlan(header, data.getIntOr("rise", MIN_RISE));
    }

    @Override
    public Identifier type() {
        return TYPE;
    }

    @Override
    public void save(CompoundTag data) {
        data.putInt("rise", rise);
    }

    // ------------------------------------------------------------------------------------------------
    // Building
    // ------------------------------------------------------------------------------------------------

    @Override
    public void build(StructurePlacer3D p) {
        int flights = (rise + FLIGHT - 1) / FLIGHT;
        int h = 0, z = 0;
        BlockState step = Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH);
        for (int i = 0; i < flights; i++) {
            int off = offset(i);
            int run = Math.min(FLIGHT, rise - h);
            for (int j = 0; j < run; j++) {
                int y = h + j;
                for (int x = off - HALF_W - 1; x <= off + HALF_W + 1; x++) {
                    p.carveInteriorAir(x, y + 1, z + j, x, y + 6, z + j);
                    boolean balustrade = Math.abs(x - off) == HALF_W + 1;
                    if (balustrade) {
                        p.place(x, y, z + j, STONE);
                    } else {
                        p.place(x, y, z + j, step);
                    }
                    if (balustrade) {
                        p.placeDecayed(x, y + 1, z + j, BlockPalette.of(Blocks.STONE_BRICK_WALL), 0.12F);
                    }
                    p.fillFoundationDownward(x, y - 1, z + j, 64, Palettes.FOUNDATION);
                }
            }
            h += run;
            z += run;
            if (i == flights - 1) {
                break;
            }
            // Switchback landing spanning this flight and the next one.
            int next = offset(i + 1);
            int minX = Math.min(off, next) - HALF_W, maxX = Math.max(off, next) + HALF_W;
            for (int lz = z; lz < z + LANDING; lz++) {
                for (int x = minX - 1; x <= maxX + 1; x++) {
                    p.carveInteriorAir(x, h, lz, x, h + 6, lz);
                    p.place(x, h - 1, lz, STONE);
                    p.fillFoundationDownward(x, h - 2, lz, 64, Palettes.FOUNDATION);
                    if (x == minX - 1 || x == maxX + 1) {
                        p.placeDecayed(x, h, lz, BlockPalette.of(Blocks.STONE_BRICK_WALL), 0.12F);
                    }
                }
            }
            if (h % 20 == 0) {
                buildGatehouse(p, minX, maxX, h, z);
            } else {
                buildStatue(p, minX - 4, h, z + 1);
                buildStatue(p, maxX + 4, h, z + 1);
            }
            z += LANDING;
        }
        buildCitadel(p, z, rise);
    }

    private static void buildGatehouse(StructurePlacer3D p, int minX, int maxX, int h, int z) {
        for (int[] tower : new int[][]{{minX - 7, minX - 2}, {maxX + 2, maxX + 7}}) {
            for (int x = tower[0]; x <= tower[1]; x++) {
                for (int tz = z - 1; tz <= z + 3; tz++) {
                    boolean wall = x == tower[0] || x == tower[1] || tz == z - 1 || tz == z + 3;
                    p.place(x, h - 1, tz, STONE);
                    p.fillFoundationDownward(x, h - 2, tz, 64, Palettes.FOUNDATION);
                    for (int y = h; y <= h + 9; y++) {
                        if (wall) {
                            p.place(x, y, tz, STONE);
                        } else {
                            p.place(x, y, tz, Blocks.AIR.defaultBlockState());
                        }
                    }
                    if (wall && (x + tz) % 2 == 0) {
                        p.placeDecayed(x, h + 10, tz, STONE, 0.15F); // crenellations
                    }
                }
            }
        }
        // Arch over the landing with a raised portcullis.
        for (int x = minX - 2; x <= maxX + 2; x++) {
            for (int tz = z; tz <= z + 2; tz++) {
                p.place(x, h + 6, tz, STONE);
                p.place(x, h + 7, tz, STONE);
                p.placeDecayed(x, h + 8, tz, STONE, 0.25F);
            }
            p.place(x, h + 5, z, Blocks.STONE_BRICK_STAIRS.defaultBlockState()
                    .setValue(StairBlock.FACING, Direction.SOUTH).setValue(StairBlock.HALF, Half.TOP));
            p.place(x, h + 5, z + 1, Blocks.IRON_BARS);
        }
    }

    /** A guardian: pedestal, legs, armoured body, arms, an upright sword and a helmeted head. */
    private static void buildStatue(StructurePlacer3D p, int x, int h, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                p.place(x + dx, h - 1, z + dz, Blocks.POLISHED_ANDESITE);
                p.place(x + dx, h, z + dz, Blocks.POLISHED_ANDESITE);
                p.fillFoundationDownward(x + dx, h - 2, z + dz, 64, Palettes.FOUNDATION);
            }
        }
        p.place(x, h + 1, z, Blocks.STONE_BRICK_WALL);
        p.place(x, h + 2, z, Blocks.STONE_BRICK_WALL);
        for (int y = h + 3; y <= h + 5; y++) {
            p.place(x, y, z, STONE);
        }
        p.place(x - 1, h + 4, z, Blocks.ANDESITE_WALL);
        p.place(x + 1, h + 4, z, Blocks.ANDESITE_WALL);
        for (int y = h + 5; y <= h + 7; y++) {
            p.place(x + 1, y, z, Blocks.IRON_BARS);
        }
        p.place(x, h + 6, z, Blocks.CHISELED_STONE_BRICKS);
        p.place(x, h + 7, z, Blocks.STONE_BRICK_SLAB);
    }

    private static void buildCitadel(StructurePlacer3D p, int z0, int floor) {
        int minX = -CITADEL / 2, maxX = CITADEL / 2 - 1, z1 = z0 + CITADEL - 1;
        p.carveInteriorAir(minX - 1, floor, z0 - 1, maxX + 1, floor + 15, z1 + 1);
        for (int x = minX; x <= maxX; x++) {
            for (int z = z0; z <= z1; z++) {
                p.place(x, floor - 1, z, COURTYARD);
                p.fillFoundationDownward(x, floor - 2, z, 96, Palettes.FOUNDATION);
            }
        }
        // Ruined curtain wall with buttress pillars; the top courses crumble.
        p.framedBox(minX, z0, maxX, z1, floor, floor + 5, BlockPalette.of(Blocks.STONE_BRICKS), STONE, 7);
        for (int x = minX; x <= maxX; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean wall = x <= minX + 1 || x >= maxX - 1 || z <= z0 + 1 || z >= z1 - 1;
                if (wall) {
                    p.decay(x, floor + 5, z, 0.3F);
                    p.decay(x, floor + 4, z, 0.12F);
                }
            }
        }
        // Gate where the stair arrives.
        p.carveInteriorAir(-4, floor, z0, 4, floor + 3, z0 + 1);
        for (int x = -4; x <= 4; x++) {
            p.place(x, floor + 4, z0 + 1, Blocks.STONE_BRICK_STAIRS.defaultBlockState()
                    .setValue(StairBlock.FACING, Direction.SOUTH).setValue(StairBlock.HALF, Half.TOP));
        }
        // Corner towers.
        for (int[] c : new int[][]{{minX, z0}, {maxX - 5, z0}, {minX, z1 - 5}, {maxX - 5, z1 - 5}}) {
            p.framedBox(c[0], c[1], c[0] + 5, c[1] + 5, floor, floor + 10, BlockPalette.of(Blocks.STONE_BRICKS), STONE, 0);
            for (int x = c[0]; x <= c[0] + 5; x++) {
                for (int z = c[1]; z <= c[1] + 5; z++) {
                    p.decay(x, floor + 10, z, 0.35F);
                    p.decay(x, floor + 9, z, 0.15F);
                }
            }
        }
        buildKeep(p, z1, floor);
        // Courtyard well and rubble.
        int wz = z0 + 9;
        for (int x = -2; x <= 2; x++) {
            for (int z = wz - 2; z <= wz + 2; z++) {
                boolean rim = Math.abs(x) == 2 || Math.abs(z - wz) == 2;
                if (rim) {
                    p.place(x, floor, z, Blocks.STONE_BRICK_WALL);
                } else {
                    p.place(x, floor - 1, z, Blocks.WATER);
                    p.place(x, floor - 2, z, Blocks.WATER);
                    p.place(x, floor - 3, z, Blocks.STONE_BRICKS);
                }
            }
        }
        for (int x = minX + 3; x <= maxX - 3; x += 5) {
            p.placeDecayed(x, floor, z0 + 15, Palettes.RUBBLE, 0.5F);
        }
        p.place(0, floor, z0 + 4, Blocks.LANTERN);
    }

    private static void buildKeep(StructurePlacer3D p, int z1, int floor) {
        int kz0 = z1 - 11, kz1 = z1 - 1;
        p.framedBox(-6, kz0, 6, kz1, floor, floor + 13, BlockPalette.of(Blocks.CHISELED_STONE_BRICKS), STONE, 4);
        for (int x = -6; x <= 6; x++) {
            for (int z = kz0; z <= kz1; z++) {
                p.decay(x, floor + 13, z, 0.4F);
                p.decay(x, floor + 12, z, 0.25F);
                p.decay(x, floor + 11, z, 0.1F);
            }
        }
        // Two upper floors, a ladder through holes on the west side, and a door on the courtyard side.
        for (int level : new int[]{floor + 5, floor + 10}) {
            for (int x = -4; x <= 4; x++) {
                for (int z = kz0 + 2; z <= kz1 - 2; z++) {
                    if (!(x == -4 && z == kz0 + 2)) {
                        p.place(x, level, z, Blocks.SPRUCE_PLANKS);
                    }
                }
            }
        }
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST);
        for (int y = floor; y <= floor + 11; y++) {
            p.place(-4, y, kz0 + 2, ladder);
        }
        BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
        p.place(0, floor, kz0 + 1, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        p.place(0, floor + 1, kz0 + 1, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        BlockState chest = Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        p.placeLootContainer(3, floor, kz1 - 2, chest, Megastructure.TITANS_STAIRWAY.lootTable());
        p.placeLootContainer(-3, floor + 11, kz1 - 2, chest, Megastructure.TITANS_STAIRWAY.lootTable());
        p.place(2, floor, kz1 - 2, Blocks.LANTERN);
        p.place(-2, floor + 6, kz1 - 2, Blocks.LANTERN);
    }
}
