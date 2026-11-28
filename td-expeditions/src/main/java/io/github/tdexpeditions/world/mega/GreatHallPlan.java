package io.github.tdexpeditions.world.mega;

import io.github.tdexpeditions.Expedition;
import io.github.tdexpeditions.Megastructure;
import io.github.tdexpeditions.config.ExpeditionsConfig;
import io.github.tdmods.core.build.BlockPalette;
import io.github.tdmods.core.build.Palettes;
import io.github.tdmods.core.build.StructurePlacer3D;
import io.github.tdmods.core.structure.LocalTerrain;
import io.github.tdmods.core.structure.StructurePlan;
import io.github.tdmods.core.structure.TerrainSampler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The Mountain Great Hall &amp; Cliffside Clan Village: a colossal chieftain's hall carved deep into a steep mountain,
 * high above a separate village at the mountain's foot.
 *
 * <p>Local frame: {@code +z} points out of the mountain (downhill, toward the village); the hall is dug into
 * {@code -z}. {@code y = 0} is the hall's walking level at the doors.
 *
 * <h2>Exterior</h2>
 * <ul>
 *   <li>The cliff itself is the facade: a 15-wide recessed archway is cut into the rock, framed by carved columns with
 *       copper bands and a carved lintel.</li>
 *   <li>Doors far taller than a person: a 9-wide, 15-tall arched pair of banded dark-oak doors, each leaf with a
 *       normal-size wicket door to walk through.</li>
 *   <li>Two colossal statues (about 31 blocks with their rock pedestals) flank the doors: a horned, bearded warrior
 *       riding a crouched dragon, raising a sword and holding a burning fire bowl.</li>
 *   <li>Fire-bowl braziers on a stone landing, from which a long lantern-lit stone staircase descends to the
 *       village.</li>
 * </ul>
 * <h2>Hall</h2>
 * <p>Interior x -12..12, z -46..-3, y 0..25 (25 wide, 44 deep, 26 high): straight walls to y 12, then a timber barrel
 * vault with dark-oak arch ribs to y 25. A dirt floor, eight 3x3 dark-oak pillars with copper bands, a round table
 * around the central fire pit (its chimney carved to the mountain surface) with a golden dragon impaled on a sword
 * hanging above it on chains, long tables and benches, ancestor statues inside the doors, wool battle tapestries, a row
 * of chiefs' banners, wall torches, a raised back floor and speaker's dais before a carved wall, and a treasure vault
 * behind it. Villagers work at their job blocks and iron golems stand guard.
 *
 * <h2>Cave-proofing</h2>
 * The hall and vault sit in a 3-block shell ({@link StructurePlacer3D#encaseAndCarve}) that seals caves, aquifers and
 * ravines with natural rock, and exposed shell reads as rough cliff rock. A 3-layer floor pad lies under the hall.
 * Planning requires the mountain to stand at least 5 blocks above the vault over the whole rear half.
 *
 * <h2>Village</h2>
 * Down the slope, 30-60 blocks out and at least 15 blocks below the doors: a square with a well and bell, and 6-10
 * longhouses (one a smithy), a fish-drying platform and a livestock pen, each on its own stilts, linked to the square
 * by auto-graded walkways.
 */
public record GreatHallPlan(Header header, int chimneyTop, int squareZ, int squareY, int[] houses) implements StructurePlan {
    public static final Identifier TYPE = Megastructure.GREAT_HALL.identifier();

    // Hall geometry (local).
    static final int HALF_W = 12, FRONT_Z = -3, BACK_Z = -46, TOP_Y = 25, WALL_TOP = 12, SHELL = 3;
    static final int FIRE_Z = -24, RAISED_Z = -38, DAIS_Z = -42;
    static final int DOOR_HALF_W = 4, DOOR_TOP = 14, NICHE_HALF_W = 7, NICHE_TOP = 17;
    static final int[] RIB_Z = {-6, -12, -18, -30, -36, -42};
    static final int[] PILLAR_Z = {-9, -17, -31, -39};
    static final int[] TAPESTRY_Z = {-14, -21, -27, -34};
    // Exterior.
    static final int LANDING_FRONT = 9, STATUE_X = 12, SQUARE_HALF = 7;
    /** Candidate house centres relative to the village square (dx, dz). */
    static final int[][] HOUSE_SLOTS = {{-20, -4}, {20, -4}, {-20, 12}, {20, 12}, {-8, 22}, {8, 22},
            {-33, 4}, {33, 4}, {-31, 22}, {31, 22}};
    static final int LONGHOUSE = 0, SMITHY = 1, FISH_RACK = 2, PEN = 3;
    static final int HOUSE_FIELDS = 5; // x, z, floor walking y, facing (2D data value), variant

    private static final BlockPalette HALL_WALL = Palettes.WEATHERED_STONE_BRICKS;
    /** Rough rock: the cliff face around the archway and any shell that pokes out of the mountain. */
    static final BlockPalette CLIFF = BlockPalette.builder()
            .add(Blocks.STONE, 40)
            .add(Blocks.ANDESITE, 20)
            .add(Blocks.COBBLESTONE, 15)
            .add(Blocks.TUFF, 10)
            .add(Blocks.MOSSY_COBBLESTONE, 15)
            .build();
    private static final BlockPalette STATUE_STONE = BlockPalette.builder()
            .add(Blocks.STONE, 40)
            .add(Blocks.ANDESITE, 30)
            .add(Blocks.POLISHED_ANDESITE, 15)
            .add(Blocks.MOSSY_COBBLESTONE, 10)
            .add(Blocks.COBBLESTONE, 5)
            .build();
    private static final BlockPalette DIRT_FLOOR = BlockPalette.builder()
            .add(Blocks.COARSE_DIRT, 35)
            .add(Blocks.PACKED_MUD, 25)
            .add(Blocks.DIRT, 20)
            .add(Blocks.GRAVEL, 10)
            .add(Blocks.STONE, 10)
            .build();
    private static final BlockPalette SQUARE = BlockPalette.builder()
            .add(Blocks.COBBLESTONE, 35)
            .add(Blocks.MOSSY_COBBLESTONE, 20)
            .add(Blocks.GRAVEL, 15)
            .add(Blocks.COARSE_DIRT, 15)
            .add(Blocks.PACKED_MUD, 15)
            .build();
    private static final BlockPalette GOLD = BlockPalette.of(Blocks.GOLD_BLOCK);
    private static final BlockPalette HELMET = BlockPalette.builder()
            .add(Blocks.POLISHED_DEEPSLATE, 60).add(Blocks.DEEPSLATE_TILES, 40).build();
    private static final BlockPalette HORN = BlockPalette.builder()
            .add(Blocks.BONE_BLOCK, 70).add(Blocks.CALCITE, 30).build();

    // ------------------------------------------------------------------------------------------------
    // Planning
    // ------------------------------------------------------------------------------------------------

    public static Optional<GreatHallPlan> plan(TerrainSampler terrain, int centerX, int centerZ, long seed) {
        RandomSource random = RandomSource.create(seed);
        int[][] offsets = {{0, 0}, {16, 0}, {-16, 0}, {0, 16}, {0, -16}};
        for (int[] offset : offsets) {
            int x = centerX + offset[0], z = centerZ + offset[1];
            if (terrain.isLiquid(x, z)) {
                continue;
            }
            BlockPos candidate = new BlockPos(x, terrain.surfaceY(x, z), z);
            Direction facing = downhill(terrain, candidate, 12);
            LocalTerrain local = new LocalTerrain(terrain, candidate, facing);
            if (!isGoodSite(local)) {
                continue;
            }
            Optional<int[]> square = findSquare(local);
            if (square.isEmpty()) {
                continue;
            }
            int squareZ = square.get()[0], squareY = square.get()[1];
            int chimneyTop = local.surface(0, FIRE_Z);
            int[] houses = planHouses(local, random, squareZ, squareY);
            return Optional.of(new GreatHallPlan(new Header(candidate, facing, seed), chimneyTop, squareZ, squareY, houses));
        }
        return Optional.empty();
    }

    private static Direction downhill(TerrainSampler terrain, BlockPos center, int distance) {
        Direction best = Direction.NORTH;
        int bestY = Integer.MAX_VALUE;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int y = terrain.surfaceY(center.getX() + d.getStepX() * distance, center.getZ() + d.getStepZ() * distance);
            if (y < bestY) {
                bestY = y;
                best = d;
            }
        }
        return best;
    }

    /** A steep cliff face, open ground in front, and the anti-poke-through mountain depth check. */
    static boolean isGoodSite(LocalTerrain t) {
        if (t.surface(0, 6) > 1 || t.surface(0, 12) > 1) {
            return false; // the landing and statues need open ground
        }
        if (t.surface(0, -6) < NICHE_TOP + 5 || t.surface(-10, -6) < 15 || t.surface(10, -6) < 15) {
            return false; // the cliff must tower over the archway
        }
        if (t.liquid(-STATUE_X, 5) || t.liquid(STATUE_X, 5)) {
            return false;
        }
        int required = TOP_Y + 5;
        for (int x : new int[]{-HALF_W - SHELL, 0, HALF_W + SHELL}) {
            for (int z : new int[]{FIRE_Z, -32, -40, BACK_Z - 2, -55}) {
                if (t.liquid(x, z) || t.surface(x, z) < required) {
                    return false;
                }
            }
        }
        return true;
    }

    /** The village square: on the way down the slope, 30-60 blocks out and at least 15 blocks below the doors. */
    static Optional<int[]> findSquare(LocalTerrain t) {
        for (int d = 30; d <= 60; d += 2) {
            if (t.surface(0, d) > -15) {
                continue;
            }
            int sz = d + 10;
            int[][] corners = {{0, sz}, {-SQUARE_HALF, sz - SQUARE_HALF}, {SQUARE_HALF, sz - SQUARE_HALF},
                    {-SQUARE_HALF, sz + SQUARE_HALF}, {SQUARE_HALF, sz + SQUARE_HALF}};
            int sy = t.surface(0, sz);
            int stairSteps = (sz - SQUARE_HALF - 1) - (LANDING_FRONT + 1);
            if (!t.anyLiquid(corners) && t.maxSurface(corners) - t.minSurface(corners) <= 8 && Math.abs(sy) <= stairSteps) {
                return Optional.of(new int[]{sz, sy});
            }
        }
        return Optional.empty();
    }

    private static int[] planHouses(LocalTerrain t, RandomSource random, int squareZ, int squareY) {
        int wanted = 6 + random.nextInt(5);
        List<int[]> chosen = new ArrayList<>();
        for (int[] slot : HOUSE_SLOTS) {
            if (chosen.size() >= wanted) {
                break;
            }
            int hx = slot[0], hz = squareZ + slot[1];
            Direction facing = facingSquare(slot[0], slot[1]);
            boolean alongX = facing.getAxis() == Direction.Axis.X;
            int halfLen = 6, halfWid = 4; // 13 along the facing axis, 9 across
            int ex = alongX ? halfLen : halfWid, ez = alongX ? halfWid : halfLen;
            int[][] corners = {{hx, hz}, {hx - ex, hz - ez}, {hx + ex, hz - ez}, {hx - ex, hz + ez}, {hx + ex, hz + ez}};
            if (t.anyLiquid(corners)) {
                continue;
            }
            int max = t.maxSurface(corners), min = t.minSurface(corners);
            int floorWalk = max + 1;
            int[] door = doorstep(hx, hz, facing);
            int steps = Math.abs(squareEdgeX(door[0]) - door[0]) + Math.abs(squareEdgeZ(door[1], squareZ) - door[1]);
            if (max - min > 10 || floorWalk - squareY > 10 || floorWalk - squareY < -24
                    || Math.abs(floorWalk - squareY) > steps) {
                continue;
            }
            int variant = switch (chosen.size()) {
                case 0 -> SMITHY;
                case 1 -> FISH_RACK;
                case 2 -> PEN;
                default -> LONGHOUSE;
            };
            chosen.add(new int[]{hx, hz, floorWalk, facing.get2DDataValue(), variant});
        }
        int[] flat = new int[chosen.size() * HOUSE_FIELDS];
        for (int i = 0; i < chosen.size(); i++) {
            System.arraycopy(chosen.get(i), 0, flat, i * HOUSE_FIELDS, HOUSE_FIELDS);
        }
        return flat;
    }

    /** Houses face the square. */
    static Direction facingSquare(int dx, int dz) {
        if (Math.abs(dx) >= Math.abs(dz)) {
            return dx < 0 ? Direction.EAST : Direction.WEST;
        }
        return dz > 0 ? Direction.NORTH : Direction.SOUTH;
    }

    /** The walking position just past a house's front floor edge. */
    static int[] doorstep(int hx, int hz, Direction facing) {
        return new int[]{hx + facing.getStepX() * 7, hz + facing.getStepZ() * 7};
    }

    static int squareEdgeX(int x) {
        return Math.max(-SQUARE_HALF, Math.min(SQUARE_HALF, x));
    }

    static int squareEdgeZ(int z, int squareZ) {
        return Math.max(squareZ - SQUARE_HALF, Math.min(squareZ + SQUARE_HALF, z));
    }

    // ------------------------------------------------------------------------------------------------
    // Persistence
    // ------------------------------------------------------------------------------------------------

    public static GreatHallPlan load(Header header, CompoundTag data) {
        return new GreatHallPlan(header, data.getIntOr("chimney_top", TOP_Y + 6), data.getIntOr("square_z", 40),
                data.getIntOr("square_y", -20), data.getIntArray("houses").orElse(new int[0]));
    }

    @Override
    public Identifier type() {
        return TYPE;
    }

    @Override
    public void save(CompoundTag data) {
        data.putInt("chimney_top", chimneyTop);
        data.putInt("square_z", squareZ);
        data.putInt("square_y", squareY);
        data.putIntArray("houses", houses);
    }

    // ------------------------------------------------------------------------------------------------
    // Building (deterministic: no randomness beyond the placer's position-seeded palettes)
    // ------------------------------------------------------------------------------------------------

    @Override
    public void build(StructurePlacer3D p) {
        // Clear the slope in front of the cliff for the landing and the statues.
        p.carveInteriorAir(-STATUE_X - 5, 0, 1, STATUE_X + 5, 32, LANDING_FRONT + 2);

        buildShellAndInterior(p);
        buildFloor(p);
        buildWallsAndVault(p);
        buildPillars(p);
        buildFirepitAndDragon(p);
        buildTables(p);
        buildWallDecor(p);
        buildDaisAndVault(p);
        buildArchwayAndDoors(p);
        buildLanding(p);
        buildStatue(p.child(STATUE_X, 5, 5, Direction.SOUTH), 1.0, 1, true);
        buildStatue(p.child(-STATUE_X, 5, 5, Direction.SOUTH), 1.0, -1, true);
        buildStatue(p.child(8, 0, -5, Direction.WEST), 0.55, 1, false);   // ancestors inside the doors
        buildStatue(p.child(-8, 0, -5, Direction.EAST), 0.55, -1, false);
        buildVillage(p);
        populate(p);
    }

    /** Half-width of the vaulted ceiling at height y (full width up to the wall top). */
    static int vaultHalfWidth(int y) {
        if (y <= WALL_TOP) {
            return HALF_W;
        }
        double t = (y - WALL_TOP) / 13.6;
        return (int) Math.floor(12.5 * Math.sqrt(Math.max(0, 1 - t * t)));
    }

    static boolean inHall(int x, int y, int z) {
        return z >= BACK_Z && z <= FRONT_Z && y >= 0 && y <= TOP_Y && Math.abs(x) <= vaultHalfWidth(y);
    }

    static boolean inVaultRoom(int x, int y, int z) {
        return x >= 5 && x <= 12 && z >= -53 && z <= -50 && y >= 0 && y <= 4;
    }

    static boolean inChimney(int x, int y, int z) {
        return y > TOP_Y && Math.abs(x) <= 1 && Math.abs(z - FIRE_Z) <= 1;
    }

    /** Highest interior (air) y in hall column x. */
    static int topOfColumn(int x) {
        int top = 0;
        for (int y = 0; y <= TOP_Y; y++) {
            if (Math.abs(x) <= vaultHalfWidth(y)) {
                top = y;
            }
        }
        return top;
    }

    private void buildShellAndInterior(StructurePlacer3D p) {
        StructurePlacer3D.Interior interior = (x, y, z) -> inHall(x, y, z) || inVaultRoom(x, y, z) || inChimney(x, y, z)
                || (x == 9 && z >= -49 && z <= -47 && y >= 1 && y <= 2); // vault doorway
        p.encaseAndCarve(-HALF_W - SHELL, -1 - SHELL, -56, HALF_W + SHELL, TOP_Y + SHELL, 0, interior, Decor.SHELL_ROCK, CLIFF);
    }

    private void buildFloor(StructurePlacer3D p) {
        for (int x = -HALF_W; x <= HALF_W; x++) {
            for (int z = -53; z <= FRONT_Z; z++) {
                boolean hall = z >= BACK_Z;
                boolean vault = x >= 5 && x <= 12 && z >= -53 && z <= -47;
                if (!hall && !vault) {
                    continue;
                }
                p.place(x, -3, z, Blocks.DEEPSLATE);
                p.place(x, -2, z, Blocks.COBBLESTONE);
                p.place(x, -1, z, DIRT_FLOOR);
                if (z <= RAISED_Z || vault) {
                    // The back of the hall (and the vault) is one step up, as the hall follows the uneven rock.
                    if (z == RAISED_Z && hall) {
                        p.place(x, 0, z, Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
                    } else {
                        p.place(x, 0, z, DIRT_FLOOR);
                    }
                }
            }
        }
    }

    private void buildWallsAndVault(StructurePlacer3D p) {
        for (int z = BACK_Z; z <= FRONT_Z; z++) {
            for (int y = 0; y <= WALL_TOP; y++) {
                p.place(-HALF_W - 1, y, z, HALL_WALL);
                p.place(HALF_W + 1, y, z, HALL_WALL);
            }
        }
        for (int x = -HALF_W; x <= HALF_W; x++) {
            for (int y = 0; y <= TOP_Y; y++) {
                if (Math.abs(x) <= vaultHalfWidth(y)) {
                    if (!(x == 9 && y >= 1 && y <= 2)) {
                        p.place(x, y, BACK_Z - 1, HALL_WALL);
                    }
                    if (!(Math.abs(x) <= DOOR_HALF_W && y <= DOOR_TOP)) {
                        p.place(x, y, FRONT_Z + 1, HALL_WALL);
                    }
                }
            }
        }
        // Timber vault lining, dark-oak ribs on stripped-spruce wall pilasters, lanterns hung from the ribs.
        for (int x = -HALF_W; x <= HALF_W; x++) {
            int top = topOfColumn(x);
            for (int z = BACK_Z; z <= FRONT_Z; z++) {
                if (!(Math.abs(x) <= 1 && Math.abs(z - FIRE_Z) <= 1)) {
                    p.place(x, top + 1, z, Blocks.SPRUCE_PLANKS);
                }
            }
            for (int ribZ : RIB_Z) {
                Direction.Axis axis = Math.abs(x) >= HALF_W - 1 ? Direction.Axis.Y : Direction.Axis.X;
                p.place(x, top, ribZ, Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis));
            }
        }
        for (int ribZ : RIB_Z) {
            for (int y = 0; y < topOfColumn(HALF_W); y++) {
                p.place(-HALF_W, y, ribZ, Blocks.STRIPPED_SPRUCE_LOG);
                p.place(HALF_W, y, ribZ, Blocks.STRIPPED_SPRUCE_LOG);
            }
            for (int x : new int[]{-4, 4}) {
                p.place(x, topOfColumn(x) - 1, ribZ, Decor.hangingLantern());
            }
        }
    }

    /** Eight 3x3 dark-oak pillars with exposed-copper bands, rising into the vault. */
    private void buildPillars(StructurePlacer3D p) {
        BlockState band = Blocks.CUT_COPPER.weathering().exposed().defaultBlockState();
        for (int cx : new int[]{-7, 7}) {
            for (int cz : PILLAR_Z) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        int x = cx + dx, z = cz + dz;
                        int top = topOfColumn(x);
                        boolean ring = dx != 0 || dz != 0;
                        for (int y = cz <= RAISED_Z ? 1 : 0; y <= top; y++) {
                            boolean isBand = ring && y % 5 == 3;
                            p.place(x, y, z, isBand ? band : Blocks.DARK_OAK_LOG.defaultBlockState());
                        }
                    }
                }
            }
        }
    }

    /** The round table around the fire pit, and the golden dragon impaled on a sword hanging above it. */
    private void buildFirepitAndDragon(StructurePlacer3D p) {
        BlockState table = Blocks.DARK_OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        for (int x = -7; x <= 7; x++) {
            for (int z = FIRE_Z - 7; z <= FIRE_Z + 7; z++) {
                double r = Math.sqrt(x * x + (z - FIRE_Z) * (z - FIRE_Z));
                if (r <= 2.5) {
                    p.place(x, 0, z, Decor.brazier(false));
                } else if (r <= 3.5) {
                    p.place(x, 0, z, Blocks.STONE_BRICKS);
                } else if (r <= 5.5) {
                    p.place(x, 0, z, table);
                } else if (r <= 6.5) {
                    p.place(x, 0, z, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, outward(x, z - FIRE_Z)));
                }
            }
        }
        // Chimney: a 3x3 shaft from the vault to the mountain surface, lined with stone bricks.
        int top = Math.max(TOP_Y + 2, chimneyTop);
        p.carveInteriorAir(-1, TOP_Y + 1, FIRE_Z - 1, 1, top, FIRE_Z + 1);
        for (int y = TOP_Y + 1; y <= top + 1; y++) {
            for (int x = -2; x <= 2; x++) {
                for (int z = FIRE_Z - 2; z <= FIRE_Z + 2; z++) {
                    if (Math.abs(x) == 2 || Math.abs(z - FIRE_Z) == 2) {
                        p.place(x, y, z, y > top ? Blocks.STONE_BRICK_WALL.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState());
                    }
                }
            }
        }
        // Golden dragon (head toward the doors) run through by a great sword, on chains from the vault.
        double y = 16, z = FIRE_Z;
        p.capsule(0, y, z - 3, 0, y, z + 3, 1.2, 1.0, GOLD);
        p.capsule(0, y, z + 3, 0, y + 1.5, z + 5, 0.9, 0.8, GOLD);
        p.ellipsoid(0, y + 2, z + 6, 0.9, 0.9, 1.4, GOLD);
        p.capsule(0, y, z - 3, 0, y - 1, z - 6, 0.9, 0.5, GOLD);
        p.ellipsoid(-2.6, y + 0.8, z, 2.2, 0.5, 1.6, GOLD);
        p.ellipsoid(2.6, y + 0.8, z, 2.2, 0.5, 1.6, GOLD);
        for (int by = 11; by <= 15; by++) {
            p.place(0, by, FIRE_Z, Blocks.IRON_BARS);
        }
        for (int gx = -1; gx <= 1; gx++) {
            p.place(gx, 18, FIRE_Z, Blocks.GOLD_BLOCK);
        }
        p.place(0, 19, FIRE_Z, Blocks.STRIPPED_DARK_OAK_LOG);
        p.place(0, 20, FIRE_Z, Blocks.RAW_GOLD_BLOCK);
        for (int cx : new int[]{-4, 4}) {
            for (int cy = 17; cy <= topOfColumn(cx); cy++) {
                p.place(cx, cy, FIRE_Z, Blocks.IRON_CHAIN);
            }
        }
    }

    private void buildTables(StructurePlacer3D p) {
        BlockState table = Blocks.DARK_OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        // Long tables: two along the sides, two short ones in the aisle near the doors.
        int[][] runs = {{-10, -36, -9}, {10, -36, -9}, {-3, -14, -6}, {3, -14, -6}};
        for (int[] run : runs) {
            int tx = run[0];
            for (int z = run[1]; z <= run[2]; z++) {
                p.place(tx, 0, z, table);
                p.place(tx - 1, 0, z, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
                p.place(tx + 1, 0, z, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
                BlockState onTable = switch (Math.floorMod(z, 4)) {
                    case 0 -> Blocks.CAKE.defaultBlockState();
                    case 1 -> Blocks.LANTERN.defaultBlockState();
                    case 2 -> Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3).setValue(CandleBlock.LIT, true);
                    default -> Blocks.AIR.defaultBlockState();
                };
                p.place(tx, 1, z, onTable);
            }
        }
    }

    /** Battle tapestries, a row of chiefs' banners, and wall torches along both side walls. */
    private void buildWallDecor(StructurePlacer3D p) {
        for (int side : new int[]{-1, 1}) {
            int wx = side * HALF_W;
            Direction inward = side > 0 ? Direction.WEST : Direction.EAST;
            for (int tz : TAPESTRY_Z) {
                for (int dz = -1; dz <= 1; dz++) {
                    for (int y = 4; y <= 12; y++) {
                        boolean border = Math.abs(dz) == 1 || y == 4 || y == 12;
                        boolean emblem = dz == 0 && (y == 7 || y == 8 || y == 9);
                        p.place(wx, y, tz + dz, border ? Blocks.WOOL.yellow() : emblem ? Blocks.WOOL.black() : Blocks.WOOL.red());
                    }
                }
            }
            Block[] colours = {Blocks.WALL_BANNER.red(), Blocks.WALL_BANNER.blue(), Blocks.WALL_BANNER.yellow(), Blocks.WALL_BANNER.green()};
            int i = 0;
            for (int z = -37; z <= -7; z += 3) {
                if (isTapestry(z) || isRib(z)) {
                    continue;
                }
                p.place(wx, 3, z, colours[i++ % colours.length].defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, inward));
            }
            for (int z : new int[]{-5, -17, -31, -41}) {
                p.place(wx, 7, z, Blocks.WALL_TORCH.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, inward));
            }
        }
    }

    private static boolean isTapestry(int z) {
        for (int tz : TAPESTRY_Z) {
            if (Math.abs(z - tz) <= 1) {
                return true;
            }
        }
        return false;
    }

    private static boolean isRib(int z) {
        for (int rz : RIB_Z) {
            if (rz == z) {
                return true;
            }
        }
        return false;
    }

    /** The speaker's dais and chief's seat before a carved back wall, and the vault behind it. */
    private void buildDaisAndVault(StructurePlacer3D p) {
        for (int x = -7; x <= 7; x++) {
            for (int z = BACK_Z; z <= DAIS_Z; z++) {
                p.place(x, 1, z, z == DAIS_Z
                        ? Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH)
                        : Blocks.POLISHED_ANDESITE.defaultBlockState());
            }
        }
        p.place(0, 2, BACK_Z + 1, Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
        p.place(-1, 2, BACK_Z + 1, Blocks.DARK_OAK_FENCE);
        p.place(1, 2, BACK_Z + 1, Blocks.DARK_OAK_FENCE);
        for (int x : new int[]{-5, 5}) {
            p.place(x, 2, BACK_Z + 1, Blocks.STONE_BRICK_WALL);
            p.place(x, 3, BACK_Z + 1, Decor.brazier(true));
        }
        // Carved back wall: a great ring knot of blackstone around a gold boss, chiseled stone spokes.
        int cy = 9, wz = BACK_Z - 1;
        for (int x = -7; x <= 7; x++) {
            for (int y = 2; y <= 16; y++) {
                double r = Math.sqrt(x * x + (y - cy) * (y - cy));
                if (r >= 5.5 && r <= 6.5) {
                    p.place(x, y, wz, Blocks.POLISHED_BLACKSTONE);
                } else if (r < 5.5 && (x == 0 || y == cy || Math.abs(x) == Math.abs(y - cy))) {
                    p.place(x, y, wz, Blocks.CHISELED_STONE_BRICKS);
                }
            }
        }
        p.place(0, cy, wz, Blocks.GOLD_BLOCK);
        // Treasure vault behind the back wall, through a door at x = 9.
        BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH);
        p.place(9, 1, BACK_Z - 1, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        p.place(9, 2, BACK_Z - 1, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        BlockState chest = Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        p.placeLootContainer(6, 1, -53, chest, Megastructure.GREAT_HALL.lootTable());
        p.placeLootContainer(11, 1, -53, chest, Megastructure.GREAT_HALL.lootTable());
        for (int x = 7; x <= 10; x++) {
            p.place(x, 1, -53, x % 2 == 0 ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.RAW_GOLD_BLOCK.defaultBlockState());
        }
        p.place(8, 2, -53, Blocks.LANTERN);
    }

    /** Arch height of the doorway at column x. */
    static int doorTop(int x) {
        int ax = Math.abs(x);
        return ax <= 2 ? DOOR_TOP : DOOR_TOP - (ax - 2);
    }

    /** The recessed archway cut into the cliff, its carved columns, and the giant banded doors with wicket doors. */
    private void buildArchwayAndDoors(StructurePlacer3D p) {
        p.carveInteriorAir(-NICHE_HALF_W, 0, -1, NICHE_HALF_W, NICHE_TOP, 1);
        for (int x = -NICHE_HALF_W; x <= NICHE_HALF_W; x++) {
            for (int z = -1; z <= 1; z++) {
                p.place(x, -1, z, Blocks.STONE_BRICKS);
                p.fillFoundationDownward(x, -2, z, 24, CLIFF);
            }
            // Carved back panel of the recess around the doors.
            for (int y = 0; y <= NICHE_TOP; y++) {
                boolean opening = Math.abs(x) <= DOOR_HALF_W && y <= doorTop(x);
                if (!opening) {
                    p.place(x, y, -2, (x + y) % 3 == 0 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState()
                            : Blocks.POLISHED_ANDESITE.defaultBlockState());
                }
            }
        }
        // Columns flanking the doors, banded with copper, carrying a carved lintel.
        BlockState band = Blocks.CUT_COPPER.weathering().exposed().defaultBlockState();
        for (int side : new int[]{-1, 1}) {
            for (int cx : new int[]{side * 5, side * 6}) {
                for (int y = 0; y <= 15; y++) {
                    p.place(cx, y, -1, y % 4 == 3 ? band : Blocks.STONE_BRICKS.defaultBlockState());
                }
            }
        }
        for (int x = -6; x <= 6; x++) {
            p.place(x, 16, -1, Blocks.CHISELED_STONE_BRICKS);
            p.place(x, 17, -1, Blocks.STONE_BRICK_STAIRS.defaultBlockState()
                    .setValue(StairBlock.FACING, Direction.NORTH).setValue(StairBlock.HALF, Half.TOP));
        }
        // The doors: dark-oak leaves with stripped-wood stiles, blackstone bands and a gold boss on each leaf.
        for (int x = -DOOR_HALF_W; x <= DOOR_HALF_W; x++) {
            for (int y = 0; y <= doorTop(x); y++) {
                boolean stile = Math.abs(x) == DOOR_HALF_W || x == 0 || y == doorTop(x);
                boolean bandRow = y == 4 || y == 9;
                BlockState leaf = stile ? Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState()
                        : bandRow ? Blocks.POLISHED_BLACKSTONE.defaultBlockState() : Blocks.DARK_OAK_PLANKS.defaultBlockState();
                p.place(x, y, -2, leaf);
            }
        }
        p.place(-2, 7, -2, Blocks.GOLD_BLOCK);
        p.place(2, 7, -2, Blocks.GOLD_BLOCK);
        // Normal-size wicket doors in each leaf.
        BlockState wicket = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH);
        for (int x : new int[]{-2, 2}) {
            p.place(x, 0, -2, wicket.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
            p.place(x, 1, -2, wicket.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        }
    }

    /** The stone landing, its fire-bowl braziers and the statues' rock pedestals. */
    private void buildLanding(StructurePlacer3D p) {
        for (int x = -NICHE_HALF_W; x <= NICHE_HALF_W; x++) {
            for (int z = 2; z <= LANDING_FRONT; z++) {
                p.place(x, -1, z, Blocks.STONE_BRICKS);
                p.fillFoundationDownward(x, -2, z, 48, CLIFF);
            }
        }
        for (int x : new int[]{-5, 5}) {
            p.place(x, 0, 5, Blocks.POLISHED_ANDESITE);
            p.place(x, 1, 5, Blocks.POLISHED_ANDESITE);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    p.place(x + dx, 2, 5 + dz, dx == 0 && dz == 0 ? Blocks.POLISHED_ANDESITE.defaultBlockState()
                            : Blocks.POLISHED_ANDESITE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
                }
            }
            p.place(x, 3, 5, Decor.brazier(false));
        }
        for (int side : new int[]{-1, 1}) {
            for (int x = side * STATUE_X - 4; x <= side * STATUE_X + 4; x++) {
                for (int z = 1; z <= LANDING_FRONT; z++) {
                    for (int y = -1; y <= 4; y++) {
                        p.place(x, y, z, CLIFF);
                    }
                    p.fillFoundationDownward(x, -2, z, 48, CLIFF);
                }
            }
        }
    }

    /**
     * A warrior statue in the statue's own frame (+z = the way it faces, y = 0 on its plinth): a horned, bearded
     * warrior raising a sword in the {@code mirror} hand and holding a burning fire bowl in the other. With
     * {@code dragon} he rides a crouched dragon; without one he stands on a low plinth. {@code s} scales everything.
     */
    static void buildStatue(StructurePlacer3D p, double s, int mirror, boolean dragon) {
        double base = 0;
        if (dragon) {
            p.ellipsoid(0, 3 * s, 0, 3 * s, 2.5 * s, 5 * s, STATUE_STONE);                         // body
            p.capsule(0, 4 * s, 4 * s, 0, 7 * s, 7 * s, 1.6 * s, 1.3 * s, STATUE_STONE);           // neck
            p.ellipsoid(0, 7.5 * s, 8.5 * s, 1.6 * s, 1.5 * s, 2.3 * s, STATUE_STONE);             // head
            p.place(1, (int) Math.round(8 * s), (int) Math.round(9.5 * s), Blocks.SHROOMLIGHT);    // eyes
            p.place(-1, (int) Math.round(8 * s), (int) Math.round(9.5 * s), Blocks.SHROOMLIGHT);
            for (int side : new int[]{-1, 1}) {
                p.capsule(side * 1.0 * s, 9 * s, 7.5 * s, side * 1.6 * s, 10.5 * s, 6.5 * s, 0.6 * s, 0.4 * s, HORN);
                p.capsule(side * 2.5 * s, 3 * s, 3 * s, side * 2.7 * s, 0, 4.5 * s, 1.0 * s, 0.9 * s, STATUE_STONE);   // front leg
                p.capsule(side * 3 * s, 3 * s, -3 * s, side * 3 * s, 0, -2 * s, 1.1 * s, 0.9 * s, STATUE_STONE);       // hind leg
                p.ellipsoid(side * 3.6 * s, 5.5 * s, -1 * s, 0.6 * s, 2.2 * s, 4 * s, STATUE_STONE);                   // folded wing
            }
            p.capsule(0, 3 * s, -5 * s, 0, 1 * s, -8 * s, 1.4 * s, 1.0 * s, STATUE_STONE);         // tail
            p.capsule(0, 1 * s, -8 * s, 2 * mirror * s, 0, -10 * s, 1.0 * s, 0.6 * s, STATUE_STONE);
            base = 5.5 * s;
        } else {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    p.place(x, 0, z, Blocks.POLISHED_ANDESITE);
                }
            }
            base = 1;
        }
        double w = s;
        // Legs, armoured torso and belt, bearded head, horned helmet.
        p.capsule(1.2 * w, base, -0.5 * w, 1.2 * w, base + 5 * w, -0.5 * w, 1.0 * w, 1.0 * w, STATUE_STONE);
        p.capsule(-1.2 * w, base, -0.5 * w, -1.2 * w, base + 5 * w, -0.5 * w, 1.0 * w, 1.0 * w, STATUE_STONE);
        p.ellipsoid(0, base + 8 * w, -0.5 * w, 2.4 * w, 3.2 * w, 1.8 * w, STATUE_STONE);
        p.ellipsoid(0, base + 5.2 * w, -0.5 * w, 2.3 * w, 0.6 * w, 1.7 * w, BlockPalette.of(Blocks.POLISHED_BLACKSTONE));
        p.ellipsoid(0, base + 12 * w, -0.5 * w, 1.5 * w, 1.5 * w, 1.5 * w, STATUE_STONE);
        p.ellipsoid(0, base + 10.6 * w, 0.8 * w, 1.1 * w, 1.4 * w, 0.7 * w, BlockPalette.of(Blocks.ANDESITE));
        p.ellipsoid(0, base + 12.8 * w, -0.5 * w, 1.8 * w, 1.1 * w, 1.8 * w, HELMET);
        for (int side : new int[]{-1, 1}) {
            p.capsule(side * 1.8 * w, base + 12.8 * w, -0.5 * w, side * 3.2 * w, base + 13.8 * w, -0.5 * w, 0.7 * w, 0.6 * w, HORN);
            p.capsule(side * 3.2 * w, base + 13.8 * w, -0.5 * w, side * 3.5 * w, base + 16 * w, -0.5 * w, 0.6 * w, 0.4 * w, HORN);
        }
        // Sword arm raised (outward side), fire-bowl arm forward (inner side).
        int m = mirror;
        p.capsule(m * 2.6 * w, base + 10 * w, -0.5 * w, m * 3.2 * w, base + 14 * w, -0.5 * w, 0.8 * w, 0.8 * w, STATUE_STONE);
        int hx = (int) Math.round(m * 3.2 * w), hz = (int) Math.round(-0.5 * w);
        int hy = (int) Math.round(base + 14.5 * w);
        for (int x = hx - 1; x <= hx + 1; x++) {
            p.place(x, hy, hz, Blocks.STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP)); // crossguard
        }
        for (int y = hy + 1; y <= hy + (int) Math.round(6 * w); y++) {
            p.place(hx, y, hz, Blocks.ANDESITE_WALL); // blade
        }
        p.capsule(-m * 2.6 * w, base + 10 * w, -0.5 * w, -m * 3 * w, base + 10 * w, 2.5 * w, 0.8 * w, 0.8 * w, STATUE_STONE);
        int bx = (int) Math.round(-m * 3 * w), by = (int) Math.round(base + 10.5 * w), bz = (int) Math.round(3.8 * w);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                p.place(bx + dx, by, bz + dz, Blocks.POLISHED_ANDESITE);
                if (dx != 0 || dz != 0) {
                    p.place(bx + dx, by + 1, bz + dz, Blocks.POLISHED_ANDESITE_SLAB);
                }
            }
        }
        p.place(bx, by + 1, bz, Decor.brazier(false)); // the statue's torch, burning day and night
    }

    private static Direction outward(int x, int z) {
        if (Math.abs(x) >= Math.abs(z)) {
            return x > 0 ? Direction.EAST : Direction.WEST;
        }
        return z > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    // ------------------------------------------------------------------------------------------------
    // Village at the mountain's foot
    // ------------------------------------------------------------------------------------------------

    private void buildVillage(StructurePlacer3D p) {
        // The long stone staircase from the landing down to the square, lined with lanterns.
        p.walkway(0, 0, LANDING_FRONT + 1, 0, squareY, squareZ - SQUARE_HALF - 1, 2,
                Blocks.STONE_BRICKS.defaultBlockState(), Blocks.STONE_BRICK_STAIRS,
                Blocks.STONE_BRICK_WALL.defaultBlockState(), Palettes.FOUNDATION, Blocks.LANTERN.defaultBlockState(), 6);
        buildSquare(p);
        for (int i = 0; i + HOUSE_FIELDS <= houses.length; i += HOUSE_FIELDS) {
            int hx = houses[i], hz = houses[i + 1], floorWalk = houses[i + 2], variant = houses[i + 4];
            Direction facing = Direction.from2DDataValue(houses[i + 3]);
            buildHouse(p.child(hx, floorWalk, hz, facing), variant);
            int[] door = doorstep(hx, hz, facing);
            p.walkway(door[0], floorWalk, door[1], squareEdgeX(door[0]), squareY, squareEdgeZ(door[1], squareZ), 1,
                    Blocks.SPRUCE_PLANKS.defaultBlockState(), Blocks.SPRUCE_STAIRS,
                    Blocks.SPRUCE_FENCE.defaultBlockState(), Decor.SPRUCE_STILTS);
        }
    }

    private void buildSquare(StructurePlacer3D p) {
        int y = squareY;
        for (int x = -SQUARE_HALF; x <= SQUARE_HALF; x++) {
            for (int z = squareZ - SQUARE_HALF; z <= squareZ + SQUARE_HALF; z++) {
                p.carveInteriorAir(x, y, z, x, y + 4, z);
                p.place(x, y - 1, z, SQUARE);
                p.fillFoundationDownward(x, y - 2, z, 12, Palettes.FOUNDATION);
            }
        }
        // Well.
        for (int x = -2; x <= 2; x++) {
            for (int z = squareZ - 2; z <= squareZ + 2; z++) {
                boolean rim = Math.abs(x) == 2 || Math.abs(z - squareZ) == 2;
                if (rim) {
                    p.place(x, y, z, Blocks.COBBLESTONE_WALL);
                } else {
                    p.place(x, y - 1, z, Blocks.WATER);
                    p.place(x, y - 2, z, Blocks.WATER);
                    p.place(x, y - 3, z, Blocks.COBBLESTONE);
                }
            }
        }
        // Village bell on a post, lanterns at the corners.
        p.place(5, y, squareZ + 5, Blocks.STRIPPED_SPRUCE_LOG);
        p.place(5, y + 1, squareZ + 5, Blocks.BELL);
        for (int[] c : new int[][]{{-SQUARE_HALF, squareZ - SQUARE_HALF}, {SQUARE_HALF, squareZ - SQUARE_HALF},
                {-SQUARE_HALF, squareZ + SQUARE_HALF}, {SQUARE_HALF, squareZ + SQUARE_HALF}}) {
            p.place(c[0], y, c[1], Blocks.SPRUCE_FENCE);
            p.place(c[0], y + 1, c[1], Blocks.LANTERN);
        }
    }

    /** One village building in its own frame: door on +z, floor walking level y = 0. */
    private static void buildHouse(StructurePlacer3D h, int variant) {
        h.carveInteriorAir(-5, 0, -7, 5, 9, 7);
        for (int x = -4; x <= 4; x++) {
            for (int z = -6; z <= 6; z++) {
                h.place(x, -1, z, Blocks.SPRUCE_PLANKS);
            }
        }
        for (int x : new int[]{-4, 0, 4}) {
            for (int z : new int[]{-6, 0, 6}) {
                if (x != 0 || z != 0) {
                    h.fillFoundationDownward(x, -2, z, 64, Decor.SPRUCE_STILTS);
                }
            }
        }
        switch (variant) {
            case FISH_RACK -> buildFishRack(h);
            case PEN -> buildPen(h);
            default -> buildLonghouse(h, variant == SMITHY);
        }
    }

    private static void buildLonghouse(StructurePlacer3D h, boolean smithy) {
        h.framedBox(-4, -6, 4, 6, 0, 2, BlockPalette.of(Blocks.STRIPPED_SPRUCE_LOG), BlockPalette.of(Blocks.SPRUCE_PLANKS), 0);
        BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH);
        h.place(0, 0, 5, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        h.place(0, 1, 5, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        h.place(-3, 1, 0, Blocks.GLASS_PANE);
        h.place(3, 1, 0, Blocks.GLASS_PANE);
        for (int z = -7; z <= 7; z++) {
            for (int ax = 1; ax <= 5; ax++) {
                int y = 8 - ax;
                h.place(-ax, y, z, Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
                h.place(ax, y, z, Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
            }
            h.place(0, 7, z, Blocks.DARK_OAK_PLANKS);
            h.place(0, 8, z, Blocks.DARK_OAK_SLAB);
        }
        for (int z : new int[]{-5, 5}) {
            for (int y = 3; y <= 6; y++) {
                for (int x = -(7 - y); x <= 7 - y; x++) {
                    h.place(x, y, z, Blocks.SPRUCE_PLANKS);
                }
            }
        }
        for (int z : new int[]{-7, 7}) {
            h.place(0, 9, z, Blocks.DARK_OAK_FENCE);
            h.place(-1, 9, z, Blocks.DARK_OAK_FENCE);
            h.place(1, 9, z, Blocks.DARK_OAK_FENCE);
        }
        if (smithy) {
            h.place(-2, 0, -4, Blocks.BLAST_FURNACE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
            h.place(-2, 0, -2, Blocks.ANVIL);
            h.place(2, 0, -4, Blocks.SMITHING_TABLE);
            h.place(2, 0, -2, Blocks.GRINDSTONE);
            h.placeLootContainer(2, 0, 0, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP),
                    Expedition.CLIFF_MINE_ENTRANCE.lootTable());
        } else {
            BlockState bed = Blocks.BED.red().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
            h.place(-2, 0, -3, bed.setValue(BlockStateProperties.BED_PART, BedPart.FOOT));
            h.place(-2, 0, -4, bed.setValue(BlockStateProperties.BED_PART, BedPart.HEAD));
            h.place(2, 0, -3, Blocks.CRAFTING_TABLE);
            h.placeLootContainer(2, 0, -4, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP),
                    Expedition.HIGHLAND_CAIRN.lootTable());
        }
        h.place(2, 1, -4, Blocks.LANTERN);
    }

    private static void buildFishRack(StructurePlacer3D h) {
        for (int x : new int[]{-2, 2}) {
            for (int z = -5; z <= 4; z++) {
                h.place(x, 0, z, Blocks.SPRUCE_FENCE);
                h.place(x, 1, z, Blocks.SPRUCE_FENCE);
                h.place(x, 2, z, Blocks.SPRUCE_SLAB);
            }
        }
        for (int x = -4; x <= 4; x++) {
            for (int z = -6; z <= 5; z++) {
                if (Math.abs(x) == 4 || z == -6) {
                    h.place(x, 0, z, Blocks.SPRUCE_FENCE);
                }
            }
        }
        h.placeLootContainer(0, 0, -5, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP),
                Expedition.HIGHLAND_CAIRN.lootTable());
        h.place(0, 0, -4, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        h.place(0, 1, -5, Blocks.LANTERN);
    }

    private static void buildPen(StructurePlacer3D h) {
        for (int x = -4; x <= 4; x++) {
            for (int z = -6; z <= 6; z++) {
                if (Math.abs(x) == 4 || Math.abs(z) == 6) {
                    h.place(x, 0, z, x == 0 && z == 6
                            ? Blocks.SPRUCE_FENCE_GATE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)
                            : Blocks.SPRUCE_FENCE.defaultBlockState());
                }
            }
        }
        h.place(-3, 0, -5, Blocks.HAY_BLOCK);
        h.place(-2, 0, -5, Blocks.HAY_BLOCK);
        h.place(-3, 1, -5, Blocks.HAY_BLOCK);
        h.place(3, 0, -5, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        h.place(-4, 1, -6, Blocks.LANTERN);
        if (ExpeditionsConfig.get().spawnMobs) {
            h.spawnEntity(EntityTypes.SHEEP, -1, 0, 0, sheep -> { });
            h.spawnEntity(EntityTypes.SHEEP, 1, 0, 2, sheep -> { });
            h.spawnEntity(EntityTypes.COW, 0, 0, -2, cow -> { });
        }
    }

    // ------------------------------------------------------------------------------------------------
    // Villagers and golems
    // ------------------------------------------------------------------------------------------------

    private void populate(StructurePlacer3D p) {
        // Job sites by the doors so each villager keeps (and works at) its profession.
        p.place(-HALF_W, 0, -4, Blocks.BLAST_FURNACE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        p.place(-HALF_W, 0, -7, Blocks.SMOKER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        p.place(-HALF_W, 0, -10, Blocks.CARTOGRAPHY_TABLE);
        p.place(HALF_W, 0, -4, Blocks.GRINDSTONE);
        p.place(HALF_W, 0, -7, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        if (!ExpeditionsConfig.get().spawnMobs) {
            return;
        }
        List<ResourceKey<VillagerProfession>> professions = List.of(VillagerProfession.ARMORER,
                VillagerProfession.WEAPONSMITH, VillagerProfession.BUTCHER, VillagerProfession.FISHERMAN,
                VillagerProfession.CARTOGRAPHER);
        int[][] spots = {{-1, -8}, {1, -8}, {-1, -16}, {1, -16}, {0, -34}};
        for (int i = 0; i < professions.size(); i++) {
            ResourceKey<VillagerProfession> profession = professions.get(i);
            p.spawnEntity(EntityTypes.VILLAGER, spots[i][0], 0, spots[i][1], villager -> {
                villager.setVillagerData(villager.getVillagerData()
                        .withProfession(villager.level().registryAccess(), profession).withLevel(2));
                villager.setVillagerXp(10); // experienced villagers never lose their profession
                villager.setPersistenceRequired();
            });
        }
        p.spawnEntity(EntityTypes.IRON_GOLEM, -4, 0, -6, golem -> golem.setPersistenceRequired());
        p.spawnEntity(EntityTypes.IRON_GOLEM, 4, 0, -6, golem -> golem.setPersistenceRequired());
        p.spawnEntity(EntityTypes.IRON_GOLEM, 0, 0, 6, golem -> golem.setPersistenceRequired());
    }
}
