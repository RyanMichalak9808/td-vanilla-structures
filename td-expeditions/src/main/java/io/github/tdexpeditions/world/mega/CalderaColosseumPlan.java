package io.github.tdexpeditions.world.mega;

import io.github.tdexpeditions.Expedition;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;

import java.util.Optional;

/**
 * The Hollow Caldera / Crater Colosseum: a 50x50 circular arena on a highland basin or plateau (Y >= 80).
 *
 * <p>Local frame: origin at the arena centre, {@code y = 0} is the sand floor's walking level; the two gates run
 * along local x.
 * <ul>
 *   <li>Sand arena (r &lt; 12) behind a 3-high podium wall.</li>
 *   <li>Eight levels of stone-brick stair seating (r 13..24) on solid masonry down to the rock.</li>
 *   <li>An arched outer colonnade (r 25..26, 15 high) with a cornice and crumbling crenellations; its arches open
 *       onto an ambulatory, a ring corridor running inside the base of the stands.</li>
 *   <li>Two gate tunnels through the stands with raised portcullises.</li>
 *   <li>Underground (y -7..-4) beneath the sand: a cross of corridors lined with barred gladiator cells, an armory and
 *       the champion's vault, reached by a stair from the east gate. The whole complex sits in a cave-proof shell.</li>
 * </ul>
 */
public record CalderaColosseumPlan(Header header) implements StructurePlan {
    public static final Identifier TYPE = Megastructure.CALDERA_COLOSSEUM.identifier();

    static final int ARENA_R = 11, PODIUM_R = 12, SEAT_MIN = 13, SEAT_MAX = 24, OUTER = 25, LEVELS = 8;
    static final int UNDER_FLOOR = -8, UNDER_TOP = -4, MIN_Y = 80, MAX_SLOPE = 14, AMBULATORY_TOP = 4;

    private static final BlockPalette STONE = Palettes.WEATHERED_STONE_BRICKS;
    private static final BlockPalette SHELL_MASONRY = BlockPalette.builder()
            .add(Blocks.STONE_BRICKS, 60)
            .add(Blocks.CRACKED_STONE_BRICKS, 25)
            .add(Blocks.STONE, 15)
            .build();

    // ------------------------------------------------------------------------------------------------
    // Planning
    // ------------------------------------------------------------------------------------------------

    public static Optional<CalderaColosseumPlan> plan(TerrainSampler terrain, int centerX, int centerZ, long seed) {
        RandomSource random = RandomSource.create(seed);
        for (int[] offset : new int[][]{{0, 0}, {16, 0}, {-16, 0}, {0, 16}, {0, -16}}) {
            int cx = centerX + offset[0], cz = centerZ + offset[1];
            int cy = terrain.surfaceY(cx, cz);
            if (cy < terrain.altitude().y(MIN_Y) || terrain.isLiquid(cx, cz)) {
                continue;
            }
            int min = cy, max = cy;
            boolean dry = true;
            for (int i = 0; i < 16 && dry; i++) {
                double a = i * Math.PI / 8;
                for (int r : new int[]{13, 26}) {
                    int x = cx + (int) Math.round(Math.cos(a) * r), z = cz + (int) Math.round(Math.sin(a) * r);
                    int y = terrain.surfaceY(x, z);
                    min = Math.min(min, y);
                    max = Math.max(max, y);
                    dry &= !terrain.isLiquid(x, z);
                }
            }
            if (dry && max - min <= MAX_SLOPE) {
                Direction facing = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                return Optional.of(new CalderaColosseumPlan(new Header(new BlockPos(cx, cy, cz), facing, seed)));
            }
        }
        return Optional.empty();
    }

    public static CalderaColosseumPlan load(Header header, CompoundTag data) {
        return new CalderaColosseumPlan(header);
    }

    @Override
    public Identifier type() {
        return TYPE;
    }

    @Override
    public void save(CompoundTag data) {
    }

    // ------------------------------------------------------------------------------------------------
    // Building
    // ------------------------------------------------------------------------------------------------

    static double radius(int x, int z) {
        return Math.sqrt(x * x + z * z);
    }

    static boolean inGate(int x, int z) {
        return Math.abs(z) <= 1 && Math.abs(x) >= PODIUM_R - 1;
    }

    /** Seating level (0..7) at radius r, or -1 outside the stands. */
    static int seatLevel(double r) {
        int ri = (int) Math.round(r);
        if (ri < SEAT_MIN || ri > SEAT_MAX) {
            return -1;
        }
        return Math.min(LEVELS - 1, (ri - SEAT_MIN) * LEVELS / (SEAT_MAX - SEAT_MIN + 1));
    }

    @Override
    public void build(StructurePlacer3D p) {
        // Stands first: their foundations pour downward, so the underground is carved afterwards and stays open.
        buildArenaAndStands(p);
        buildUnderground(p);
        buildGates(p);
    }

    /** Corridors: a cross under the arena plus the stair corridor east under the gate. */
    static boolean inCorridor(int x, int y, int z) {
        if (y < UNDER_FLOOR + 1 || y > UNDER_TOP) {
            return false;
        }
        boolean eastWest = Math.abs(z) <= 1 && x >= -10 && x <= 21;
        boolean northSouth = Math.abs(x) <= 1 && z >= -12 && z <= 12;
        return eastWest || northSouth;
    }

    static boolean inCell(int x, int y, int z) {
        if (y < UNDER_FLOOR + 1 || y > UNDER_TOP - 1) {
            return false;
        }
        int ax = Math.abs(x);
        boolean cellX = (ax >= 3 && ax <= 5) || (ax >= 7 && ax <= 9);
        return cellX && Math.abs(z) >= 3 && Math.abs(z) <= 5;
    }

    static boolean inArmory(int x, int y, int z) {
        return y >= UNDER_FLOOR + 1 && y <= UNDER_TOP && Math.abs(x) <= 4 && z >= 13 && z <= 17;
    }

    static boolean inVault(int x, int y, int z) {
        return y >= UNDER_FLOOR + 1 && y <= UNDER_TOP && Math.abs(x) <= 3 && z >= -17 && z <= -13;
    }

    /** The access stair from the east gate tunnel (y 0) down to the corridor (y -7). */
    static boolean inStair(int x, int y, int z) {
        if (Math.abs(z) > 1 || x < 14 || x > 21) {
            return false;
        }
        int stepTop = 21 - x - 7; // walking level at this x: 0 at x = 14, -7 at x = 21
        return y >= stepTop && y <= stepTop + 3;
    }

    private void buildUnderground(StructurePlacer3D p) {
        StructurePlacer3D.Interior interior = (x, y, z) -> inCorridor(x, y, z) || inCell(x, y, z)
                || inArmory(x, y, z) || inVault(x, y, z) || inStair(x, y, z)
                || (Math.abs(z) == 2 && inCell(x, y, z + Integer.signum(z)) && y <= UNDER_TOP - 2); // cell doorways
        p.encaseAndCarve(-13, UNDER_FLOOR - 2, -20, 24, -2, 20, interior, Decor.SHELL_ROCK, SHELL_MASONRY);
        // Floors and lining.
        for (int x = -13; x <= 24; x++) {
            for (int z = -20; z <= 20; z++) {
                if (interior.contains(x, UNDER_FLOOR + 1, z) && !inStair(x, UNDER_FLOOR + 1, z)) {
                    p.place(x, UNDER_FLOOR, z, Blocks.POLISHED_ANDESITE);
                }
            }
        }
        // Stair steps down from the east gate.
        for (int x = 14; x <= 21; x++) {
            int stepTop = 21 - x - 7;
            for (int z = -1; z <= 1; z++) {
                p.place(x, stepTop - 1, z, Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
            }
        }
        // Gladiator cells: barred fronts, chains and cobwebs.
        for (int x : new int[]{-8, -4, 4, 8}) {
            for (int sign : new int[]{-1, 1}) {
                int front = 2 * sign;
                for (int dx = -1; dx <= 1; dx++) {
                    for (int y = UNDER_FLOOR + 1; y <= UNDER_TOP - 1; y++) {
                        p.place(x + dx, y, front, Blocks.IRON_BARS);
                    }
                }
                p.place(x, UNDER_TOP - 1, 4 * sign, Blocks.IRON_CHAIN);
                p.placeDecayed(x - 1, UNDER_TOP - 1, 5 * sign, BlockPalette.of(Blocks.COBWEB), 0.5F);
                p.placeDecayed(x + 1, UNDER_FLOOR + 1, 5 * sign, BlockPalette.of(Blocks.COBWEB), 0.6F);
            }
        }
        // Armory (north).
        for (int x = -3; x <= 3; x += 2) {
            Decor.weaponRack(p, x, UNDER_FLOOR + 1, 17);
        }
        p.place(-4, UNDER_FLOOR + 1, 14, Blocks.SMITHING_TABLE);
        p.place(4, UNDER_FLOOR + 1, 14, Blocks.GRINDSTONE);
        p.placeLootContainer(4, UNDER_FLOOR + 1, 16, Blocks.BARREL.defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.UP), Expedition.CANYON_BARRICADE.lootTable());
        // Champion's vault (south), behind a door.
        // Stone frame around the door (the corridor is 3 wide); the button mounts on it.
        for (int y = UNDER_FLOOR + 1; y <= UNDER_TOP; y++) {
            p.place(-1, y, -12, Blocks.STONE_BRICKS);
            p.place(1, y, -12, Blocks.STONE_BRICKS);
            if (y > UNDER_FLOOR + 2) {
                p.place(0, y, -12, Blocks.STONE_BRICKS);
            }
        }
        BlockState door = Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
        p.place(0, UNDER_FLOOR + 1, -12, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        p.place(0, UNDER_FLOOR + 2, -12, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        p.place(1, UNDER_FLOOR + 2, -11, Blocks.STONE_BUTTON.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)
                .setValue(BlockStateProperties.ATTACH_FACE, net.minecraft.world.level.block.state.properties.AttachFace.WALL));
        BlockState chest = Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        p.placeLootContainer(0, UNDER_FLOOR + 1, -17, chest, Megastructure.CALDERA_COLOSSEUM.lootTable());
        p.place(-2, UNDER_FLOOR + 1, -17, Blocks.GOLD_BLOCK);
        p.place(2, UNDER_FLOOR + 1, -17, Blocks.GOLD_BLOCK);
        // Lights along the corridors.
        for (int x = -8; x <= 20; x += 6) {
            p.place(x, UNDER_TOP, 0, Decor.hangingLantern());
        }
        for (int z = -9; z <= 9; z += 6) {
            p.place(0, UNDER_TOP, z, Decor.hangingLantern());
        }
        p.place(0, UNDER_TOP, -15, Decor.hangingLantern());
        p.place(0, UNDER_TOP, 15, Decor.hangingLantern());
    }

    private void buildArenaAndStands(StructurePlacer3D p) {
        for (int x = -OUTER - 1; x <= OUTER + 1; x++) {
            for (int z = -OUTER - 1; z <= OUTER + 1; z++) {
                double r = radius(x, z);
                if (r > OUTER + 1.5) {
                    continue;
                }
                if (r < PODIUM_R - 0.5) {
                    // Sand arena floor over the underground ceiling.
                    p.carveInteriorAir(x, 0, z, x, 20, z);
                    p.place(x, -1, z, Blocks.SAND);
                    p.place(x, -2, z, Blocks.SMOOTH_SANDSTONE);
                    p.fillFoundationDownward(x, -3, z, 4, Palettes.FOUNDATION);
                } else if (r < SEAT_MIN - 0.5) {
                    // Podium wall.
                    for (int y = -1; y <= 2; y++) {
                        p.place(x, y, z, STONE);
                    }
                    p.place(x, 3, z, Blocks.STONE_BRICK_SLAB);
                    p.fillFoundationDownward(x, -2, z, 64, Palettes.FOUNDATION);
                    p.carveInteriorAir(x, 4, z, x, 20, z);
                } else if (r <= SEAT_MAX + 0.5) {
                    int level = seatLevel(r);
                    int seatY = 3 + level;
                    for (int y = -1; y < seatY; y++) {
                        p.place(x, y, z, STONE);
                    }
                    p.fillFoundationDownward(x, -2, z, 64, Palettes.FOUNDATION);
                    // Seat: a stair whose back faces outward.
                    p.place(x, seatY, z, Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, outward(x, z)));
                    p.carveInteriorAir(x, seatY + 1, z, x, 20, z);
                    if (r > SEAT_MAX - 1.5) {
                        // Ambulatory: a ring corridor inside the base of the stands, behind the outer arches.
                        p.carveInteriorAir(x, 0, z, x, AMBULATORY_TOP, z);
                    }
                } else {
                    buildColonnade(p, x, z);
                }
            }
        }
        // Lanterns on the podium.
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + Math.PI / 8;
            p.place((int) Math.round(Math.cos(a) * PODIUM_R), 4, (int) Math.round(Math.sin(a) * PODIUM_R), Blocks.LANTERN);
        }
    }

    /** Outer wall: piers and arched openings around the ring, cornice and crumbling crenellations on top. */
    private static void buildColonnade(StructurePlacer3D p, int x, int z) {
        double angle = Math.atan2(z, x);
        int segment = (int) Math.floor((angle + Math.PI) / (2 * Math.PI) * 48);
        boolean opening = segment % 3 != 0;
        for (int y = -1; y <= 14; y++) {
            boolean arch = opening && y >= 0 && y <= AMBULATORY_TOP;
            if (arch) {
                p.place(x, y, z, Blocks.AIR);
            } else {
                p.place(x, y, z, STONE);
            }
        }
        if (opening) {
            p.place(x, AMBULATORY_TOP + 1, z, Blocks.STONE_BRICK_STAIRS.defaultBlockState()
                    .setValue(StairBlock.FACING, outward(x, z)).setValue(StairBlock.HALF, Half.TOP));
        }
        p.place(x, 15, z, Blocks.STONE_BRICK_SLAB);
        if ((segment & 1) == 0) {
            p.placeDecayed(x, 16, z, STONE, 0.15F);
        }
        p.fillFoundationDownward(x, -2, z, 64, Palettes.FOUNDATION);
    }

    /** Gate tunnels through the stands along local x, with raised portcullises at the arena end. */
    private static void buildGates(StructurePlacer3D p) {
        for (int sign : new int[]{-1, 1}) {
            for (int ax = PODIUM_R; ax <= OUTER + 1; ax++) {
                int x = ax * sign;
                boolean stairwell = sign > 0 && ax > 14 && ax <= 21; // open over the stair down to the cells
                p.carveInteriorAir(x, stairwell ? -1 : 0, -1, x, 3, 1);
                for (int z = -1; z <= 1; z++) {
                    if (!stairwell) {
                        p.place(x, -1, z, Blocks.POLISHED_ANDESITE);
                    }
                    p.place(x, 4, z, STONE);
                }
                p.place(x, 0, -2, STONE);
                p.place(x, 0, 2, STONE);
            }
            int arenaEnd = PODIUM_R * sign;
            for (int z = -1; z <= 1; z++) {
                p.place(arenaEnd, 3, z, Blocks.IRON_BARS); // raised portcullis
            }
            p.place((OUTER + 2) * sign, 4, -2, Blocks.LANTERN);
            p.place((OUTER + 2) * sign, 4, 2, Blocks.LANTERN);
        }
    }

    private static Direction outward(int x, int z) {
        if (Math.abs(x) >= Math.abs(z)) {
            return x > 0 ? Direction.EAST : Direction.WEST;
        }
        return z > 0 ? Direction.SOUTH : Direction.NORTH;
    }
}
