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
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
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
import net.minecraft.resources.ResourceKey;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The Mountain Great Hall &amp; Cliffside Clan Village.
 *
 * <p>Local frame: {@code +z} points out of the mountain (downhill, toward the valley); the hall is dug into {@code -z}.
 * {@code y = 0} is the hall's walking level (floor blocks at {@code y = -1}).
 * <ul>
 *   <li><b>Grand hall</b> (interior x -10..10, z -33..-2, y 0..13: 21 x 32 x 14): vertical walls to y 7, then a timber
 *       barrel vault to y 13 with dark-oak arch ribs every 4 blocks on stripped-spruce pilasters. Inside: a 5x5 firepit
 *       whose 3x3 chimney is carved up to the mountain surface, two long banquet tables with benches, cakes, candles
 *       and lanterns, spear racks, villager workstations, a two-step throne dais and a treasure vault behind it.</li>
 *   <li><b>Cave-proofing</b>: the whole hall sits in a 3-block shell ({@link StructurePlacer3D#encaseAndCarve}) that
 *       seals caves, aquifers and ravines with stone/andesite/tuff/deepslate, plus a 3-layer floor pad (deepslate,
 *       cobblestone, polished andesite and spruce aisle). Planning rejects sites where the mountain is not at least 5
 *       blocks thicker than the vault over the whole rear half.</li>
 *   <li><b>Facade</b> (about 45 blocks wide with totems and horns): a stone-brick cliff face with pilasters, a 9-tall
 *       dark-oak/spruce portal jutting out of the cliff with hanging soul-fire braziers, two 23-block deepslate totem
 *       pillars with carved faces and bone ram horns crowned with braziers, and a cantilevered plank plaza on stilts.</li>
 *   <li><b>Clan village</b>: 6-10 longhouses, a smithy, a fish-drying rack platform and a livestock pen, each on its own
 *       log stilts at its own terrain height, linked to the plaza by auto-graded walkways and bridges.</li>
 * </ul>
 */
public record GreatHallPlan(Header header, int chimneyTop, int[] houses) implements StructurePlan {
    public static final Identifier TYPE = Megastructure.GREAT_HALL.identifier();

    // Hall geometry (local).
    static final int HALF_W = 10, FRONT_Z = -2, BACK_Z = -33, TOP_Y = 13, WALL_TOP = 7, SHELL = 3;
    static final int FIRE_Z = -17;
    static final int PLAZA_HALF_W = 12, PLAZA_MIN_Z = 5, PLAZA_MAX_Z = 14;
    static final int[] RIB_Z = {-5, -9, -13, -21, -25, -29};
    /** Candidate house centres (local x, z): beside and below the plaza, never uphill of the facade. */
    static final int[][] HOUSE_SLOTS = {{-24, 6}, {24, 6}, {-22, 22}, {22, 22}, {-38, 14}, {38, 14},
            {-8, 30}, {8, 30}, {-34, 32}, {34, 32}, {-20, 40}, {20, 40}};
    static final int LONGHOUSE = 0, SMITHY = 1, FISH_RACK = 2, PEN = 3;
    static final int HOUSE_FIELDS = 4;

    private static final BlockPalette HALL_WALL = Palettes.WEATHERED_STONE_BRICKS;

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
            int chimneyTop = local.surface(0, FIRE_Z);
            int[] houses = planHouses(local, random);
            return Optional.of(new GreatHallPlan(new Header(candidate, facing, seed), chimneyTop, houses));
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

    /** Cliff in front of the valley, mountain rising behind, and the anti-poke-through depth check. */
    static boolean isGoodSite(LocalTerrain t) {
        // Open ground in front of the facade (the plaza overlooks the valley).
        if (t.surface(0, 6) > 1 || t.surface(0, 12) > 1) {
            return false;
        }
        // The cliff rises quickly behind the facade.
        if (t.surface(0, -6) < 10) {
            return false;
        }
        // Minimum mountain depth: over the whole rear half the surface stays >= ceiling + 5 (no poke-through).
        int required = TOP_Y + 5;
        for (int x : new int[]{-HALF_W - SHELL, 0, HALF_W + SHELL}) {
            for (int z : new int[]{-17, -25, BACK_Z, BACK_Z - 5}) {
                if (t.liquid(x, z) || t.surface(x, z) < required) {
                    return false;
                }
            }
        }
        return true;
    }

    private static int[] planHouses(LocalTerrain t, RandomSource random) {
        int wanted = 6 + random.nextInt(5);
        List<int[]> chosen = new ArrayList<>();
        for (int[] slot : HOUSE_SLOTS) {
            if (chosen.size() >= wanted) {
                break;
            }
            int lx = slot[0], lz = slot[1];
            // A house spans 13 blocks along x (its own length) and 9 along z.
            int[][] corners = {{lx, lz}, {lx - 6, lz - 4}, {lx + 6, lz - 4}, {lx - 6, lz + 4}, {lx + 6, lz + 4}};
            if (t.anyLiquid(corners)) {
                continue;
            }
            int max = t.maxSurface(corners), min = t.minSurface(corners);
            int floorWalk = max + 1;
            int doorX = lx < 0 ? lx + 7 : lx - 7;
            int steps = Math.abs(targetX(doorX) - doorX) + Math.abs(targetZ(lz) - lz);
            if (max - min > 10 || floorWalk > 6 || floorWalk < -32 || Math.abs(floorWalk) > steps) {
                continue;
            }
            int variant = switch (chosen.size()) {
                case 0 -> SMITHY;
                case 1 -> FISH_RACK;
                case 2 -> PEN;
                default -> LONGHOUSE;
            };
            chosen.add(new int[]{lx, lz, floorWalk, variant});
        }
        int[] flat = new int[chosen.size() * HOUSE_FIELDS];
        for (int i = 0; i < chosen.size(); i++) {
            System.arraycopy(chosen.get(i), 0, flat, i * HOUSE_FIELDS, HOUSE_FIELDS);
        }
        return flat;
    }

    /** Walkways end on the plaza's edge. */
    static int targetX(int x) {
        return Math.max(-PLAZA_HALF_W, Math.min(PLAZA_HALF_W, x));
    }

    static int targetZ(int z) {
        return Math.max(PLAZA_MIN_Z, Math.min(PLAZA_MAX_Z, z));
    }

    // ------------------------------------------------------------------------------------------------
    // Persistence
    // ------------------------------------------------------------------------------------------------

    public static GreatHallPlan load(Header header, CompoundTag data) {
        return new GreatHallPlan(header, data.getIntOr("chimney_top", TOP_Y + 6), data.getIntArray("houses").orElse(new int[0]));
    }

    @Override
    public Identifier type() {
        return TYPE;
    }

    @Override
    public void save(CompoundTag data) {
        data.putInt("chimney_top", chimneyTop);
        data.putIntArray("houses", houses);
    }

    // ------------------------------------------------------------------------------------------------
    // Building (deterministic: no randomness beyond the placer's position-seeded palettes)
    // ------------------------------------------------------------------------------------------------

    @Override
    public void build(StructurePlacer3D p) {
        // Clear the cliff in front of the facade and above the plaza first, so later pieces are not buried.
        p.carveInteriorAir(-16, 0, 1, 16, 24, 4);
        p.carveInteriorAir(-PLAZA_HALF_W - 1, 0, PLAZA_MIN_Z, PLAZA_HALF_W + 1, 6, PLAZA_MAX_Z + 1);

        buildShellAndInterior(p);
        buildFloorPad(p);
        buildWallsAndVault(p);
        buildFirepitAndChimney(p);
        buildBanquet(p);
        buildThroneAndVault(p);
        buildFacade(p);
        buildPortal(p);
        buildTotem(p, -8);
        buildTotem(p, 8);
        buildPlaza(p);
        buildVillage(p);
        populate(p);
    }

    /** Half-width of the vaulted ceiling at height y (full width up to the wall top). */
    static int vaultHalfWidth(int y) {
        if (y <= WALL_TOP) {
            return HALF_W;
        }
        double t = (y - WALL_TOP) / 6.6;
        return (int) Math.floor(10.5 * Math.sqrt(Math.max(0, 1 - t * t)));
    }

    static boolean inHall(int x, int y, int z) {
        return z >= BACK_Z && z <= FRONT_Z && y >= 0 && y <= TOP_Y && Math.abs(x) <= vaultHalfWidth(y);
    }

    static boolean inVaultRoom(int x, int y, int z) {
        return x >= 3 && x <= 10 && z >= -38 && z <= -35 && y >= 0 && y <= 3;
    }

    static boolean inChimney(int x, int y, int z) {
        return y > TOP_Y && Math.abs(x) <= 1 && z >= FIRE_Z - 1 && z <= FIRE_Z + 1;
    }

    private void buildShellAndInterior(StructurePlacer3D p) {
        StructurePlacer3D.Interior interior = (x, y, z) -> inHall(x, y, z) || inVaultRoom(x, y, z) || inChimney(x, y, z)
                || (x == 7 && z == -34 && y >= 0 && y <= 1)                      // vault doorway
                || (Math.abs(x) <= 3 && y >= 0 && y <= 8 && z >= -1 && z <= 0);  // portal passage
        p.encaseAndCarve(-HALF_W - SHELL, -1 - SHELL, -41, HALF_W + SHELL, TOP_Y + SHELL, 0,
                interior, Decor.SHELL_ROCK, HALL_WALL);
    }

    private void buildFloorPad(StructurePlacer3D p) {
        for (int x = -HALF_W - 1; x <= HALF_W + 1; x++) {
            for (int z = -38; z <= 0; z++) {
                boolean hall = Math.abs(x) <= HALF_W && z >= BACK_Z && z <= FRONT_Z;
                boolean vault = x >= 3 && x <= 10 && z >= -38 && z <= -34;
                boolean passage = Math.abs(x) <= 3 && z >= -1;
                if (!hall && !vault && !passage) {
                    continue;
                }
                p.place(x, -3, z, Blocks.DEEPSLATE);
                p.place(x, -2, z, Blocks.COBBLESTONE);
                p.place(x, -1, z, Math.abs(x) <= 1 ? Blocks.SPRUCE_PLANKS.defaultBlockState()
                        : (Math.abs(x) == 2 ? Blocks.DARK_OAK_PLANKS.defaultBlockState() : Blocks.POLISHED_ANDESITE.defaultBlockState()));
            }
        }
    }

    private void buildWallsAndVault(StructurePlacer3D p) {
        // Inner wall faces: masonry, even where the shell kept natural rock.
        for (int z = BACK_Z; z <= FRONT_Z; z++) {
            for (int y = 0; y <= WALL_TOP; y++) {
                p.place(-HALF_W - 1, y, z, HALL_WALL);
                p.place(HALF_W + 1, y, z, HALL_WALL);
            }
        }
        for (int x = -HALF_W; x <= HALF_W; x++) {
            for (int y = 0; y <= TOP_Y; y++) {
                if (Math.abs(x) <= vaultHalfWidth(y)) {
                    if (!(x == 7 && y <= 1)) {
                        p.place(x, y, BACK_Z - 1, HALL_WALL);
                    }
                    if (!(Math.abs(x) <= 3 && y <= 8)) {
                        p.place(x, y, FRONT_Z + 1, HALL_WALL);
                    }
                }
            }
        }
        // Timber vault lining and dark-oak arch ribs on stripped-spruce pilasters.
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
            p.place(-6, topOfColumn(6) - 1, ribZ, Decor.hangingLantern());
            p.place(6, topOfColumn(6) - 1, ribZ, Decor.hangingLantern());
        }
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

    private void buildFirepitAndChimney(StructurePlacer3D p) {
        for (int x = -2; x <= 2; x++) {
            for (int z = FIRE_Z - 2; z <= FIRE_Z + 2; z++) {
                boolean rim = Math.abs(x) == 2 || Math.abs(z - FIRE_Z) == 2;
                p.place(x, 0, z, rim ? Blocks.STONE_BRICKS.defaultBlockState() : Decor.brazier(false));
            }
        }
        // 3x3 smoke shaft carved to the surface, lined with stone bricks, with a low rim on top.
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
    }

    private void buildBanquet(StructurePlacer3D p) {
        BlockState table = Blocks.DARK_OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        for (int side : new int[]{-1, 1}) {
            int tableX = 5 * side;
            for (int z = BACK_Z + 5; z <= FRONT_Z - 3; z++) {
                if (Math.abs(z - FIRE_Z) <= 3) {
                    continue; // leave room around the firepit
                }
                p.place(tableX, 0, z, table);
                // Benches: the stair's back faces away from the table.
                p.place(tableX - side, 0, z, Blocks.SPRUCE_STAIRS.defaultBlockState()
                        .setValue(StairBlock.FACING, side > 0 ? Direction.WEST : Direction.EAST));
                p.place(tableX + side, 0, z, Blocks.SPRUCE_STAIRS.defaultBlockState()
                        .setValue(StairBlock.FACING, side > 0 ? Direction.EAST : Direction.WEST));
                BlockState onTable = switch (Math.floorMod(z, 4)) {
                    case 0 -> Blocks.CAKE.defaultBlockState();
                    case 1 -> Blocks.LANTERN.defaultBlockState();
                    case 2 -> Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3).setValue(CandleBlock.LIT, true);
                    default -> Blocks.AIR.defaultBlockState();
                };
                p.place(tableX, 1, z, onTable);
            }
        }
        // Spear racks between the pilasters.
        for (int z : new int[]{-7, -11, -23, -27, -31}) {
            Decor.weaponRack(p, -HALF_W, 0, z);
            Decor.weaponRack(p, HALF_W, 0, z);
        }
    }

    private void buildThroneAndVault(StructurePlacer3D p) {
        // Two-step dais across the back of the hall.
        for (int x = -5; x <= 5; x++) {
            for (int z = BACK_Z; z <= BACK_Z + 4; z++) {
                p.place(x, 0, z, z == BACK_Z + 4
                        ? Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH)
                        : Blocks.POLISHED_ANDESITE.defaultBlockState());
            }
            for (int z = BACK_Z; z <= BACK_Z + 2; z++) {
                p.place(x, 1, z, z == BACK_Z + 2
                        ? Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH)
                        : Blocks.POLISHED_ANDESITE.defaultBlockState());
            }
        }
        // The Jarl's throne, gold behind it, soul braziers either side.
        p.place(0, 2, BACK_Z + 1, Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
        p.place(-1, 2, BACK_Z + 1, Blocks.DARK_OAK_FENCE);
        p.place(1, 2, BACK_Z + 1, Blocks.DARK_OAK_FENCE);
        for (int y = 2; y <= 4; y++) {
            p.place(0, y, BACK_Z, Blocks.GOLD_BLOCK);
        }
        p.place(-1, 2, BACK_Z, Blocks.GOLD_BLOCK);
        p.place(1, 2, BACK_Z, Blocks.GOLD_BLOCK);
        for (int x : new int[]{-3, 3}) {
            p.place(x, 2, BACK_Z + 1, Blocks.STONE_BRICK_WALL);
            p.place(x, 3, BACK_Z + 1, Decor.brazier(true));
        }
        // Treasure vault behind the back wall, through a door at x = 7.
        BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH);
        p.place(7, 0, BACK_Z - 1, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        p.place(7, 1, BACK_Z - 1, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        BlockState chest = Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        p.placeLootContainer(4, 0, -38, chest, Megastructure.GREAT_HALL.lootTable());
        p.placeLootContainer(9, 0, -38, chest, Megastructure.GREAT_HALL.lootTable());
        for (int x = 5; x <= 8; x++) {
            p.place(x, 0, -38, x % 2 == 0 ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.RAW_GOLD_BLOCK.defaultBlockState());
        }
        p.place(6, 1, -38, Blocks.LANTERN);
    }

    private void buildFacade(StructurePlacer3D p) {
        for (int x = -14; x <= 14; x++) {
            for (int y = -1; y <= 17; y++) {
                if (!(Math.abs(x) <= 3 && y >= 0 && y <= 8)) {
                    p.place(x, y, 0, HALL_WALL);
                }
            }
            p.fillFoundationDownward(x, -2, 0, 24, Palettes.FOUNDATION);
        }
        // Relief pilasters and a stair cornice.
        for (int x : new int[]{-12, -6, 6, 12}) {
            for (int y = -1; y <= 14; y++) {
                p.place(x, y, 1, Blocks.STONE_BRICKS);
            }
            p.fillFoundationDownward(x, -2, 1, 24, Palettes.FOUNDATION);
            p.place(x, 15, 1, Blocks.CHISELED_STONE_BRICKS);
        }
        p.stairTrim(-14, 1, 14, 1, 16, Blocks.STONE_BRICK_STAIRS, Direction.NORTH, true);
    }

    private void buildPortal(StructurePlacer3D p) {
        BlockState postY = Blocks.DARK_OAK_LOG.defaultBlockState();
        BlockState beamX = Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        for (int z = 1; z <= 4; z++) {
            for (int x = -4; x <= 4; x++) {
                p.place(x, -1, z, Math.abs(x) <= 3 ? Blocks.SPRUCE_PLANKS.defaultBlockState() : Blocks.DARK_OAK_PLANKS.defaultBlockState());
                p.fillFoundationDownward(x, -2, z, 32, Palettes.FOUNDATION);
            }
            boolean frame = z == 1 || z == 4;
            for (int y = 0; y <= 8; y++) {
                p.place(-4, y, z, frame ? postY : Blocks.SPRUCE_PLANKS.defaultBlockState());
                p.place(4, y, z, frame ? postY : Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
            for (int x = -4; x <= 4; x++) {
                p.place(x, 9, z, frame ? beamX : Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
            // Gabled roof.
            for (int x = -5; x <= 5; x++) {
                int y = 10 + (5 - Math.abs(x)) / 2;
                p.place(x, y, z, x == 0 ? Blocks.DARK_OAK_PLANKS.defaultBlockState()
                        : Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, x < 0 ? Direction.EAST : Direction.WEST));
                for (int fill = 10; fill < y; fill++) {
                    p.place(x, fill, z, Blocks.SPRUCE_PLANKS);
                }
            }
        }
        // Hanging braziers: soul campfires on chains from the outer lintel.
        for (int x : new int[]{-3, 3}) {
            p.place(x, 8, 4, Blocks.IRON_CHAIN);
            p.place(x, 7, 4, Decor.brazier(true));
        }
    }

    private void buildTotem(StructurePlacer3D p, int cx) {
        int s = Integer.signum(cx);
        for (int x = cx - 1; x <= cx + 1; x++) {
            for (int z = 1; z <= 3; z++) {
                for (int y = -1; y <= 21; y++) {
                    p.place(x, y, z, Decor.DEEPSLATE_MASONRY);
                }
                p.fillFoundationDownward(x, -2, z, 32, Decor.DEEPSLATE_MASONRY);
            }
        }
        // Carved face on the valley side: brow, glowing eyes, snarling mouth.
        p.place(cx - 1, 18, 4, Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
        p.place(cx + 1, 18, 4, Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
        p.place(cx - 1, 17, 4, Blocks.SHROOMLIGHT);
        p.place(cx + 1, 17, 4, Blocks.SHROOMLIGHT);
        for (int x = cx - 1; x <= cx + 1; x++) {
            p.place(x, 15, 4, Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState()
                    .setValue(StairBlock.FACING, Direction.NORTH).setValue(StairBlock.HALF, Half.TOP));
        }
        // Bone ram horns curling outward, and a spike between them.
        int[][] horn = {{2, 20}, {3, 21}, {4, 21}, {5, 20}, {5, 19}, {4, 18}};
        for (int[] h : horn) {
            p.place(cx + s * h[0], h[1], 2, Blocks.BONE_BLOCK);
        }
        p.place(cx - s * 2, 21, 2, Blocks.BONE_BLOCK);
        p.place(cx - s * 2, 22, 2, Blocks.CALCITE);
        p.place(cx, 22, 2, Decor.brazier(true));
    }

    private void buildPlaza(StructurePlacer3D p) {
        List<int[]> gaps = walkwayEnds();
        for (int x = -PLAZA_HALF_W; x <= PLAZA_HALF_W; x++) {
            for (int z = PLAZA_MIN_Z; z <= PLAZA_MAX_Z; z++) {
                boolean edge = Math.abs(x) == PLAZA_HALF_W || z == PLAZA_MAX_Z;
                p.place(x, -1, z, edge ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS);
                if (edge && !nearAny(gaps, x, z, 2)) {
                    p.place(x, 0, z, Blocks.SPRUCE_FENCE);
                }
                boolean stilt = (x % 6 == 0) && (z == PLAZA_MIN_Z || z == 10 || z == PLAZA_MAX_Z);
                if (stilt) {
                    p.fillFoundationDownward(x, -2, z, 64, Decor.SPRUCE_STILTS);
                }
            }
        }
        for (int[] corner : new int[][]{{-PLAZA_HALF_W, PLAZA_MAX_Z}, {PLAZA_HALF_W, PLAZA_MAX_Z}}) {
            p.place(corner[0], 1, corner[1], Blocks.LANTERN);
        }
    }

    private List<int[]> walkwayEnds() {
        List<int[]> ends = new ArrayList<>();
        for (int i = 0; i + HOUSE_FIELDS <= houses.length; i += HOUSE_FIELDS) {
            int lx = houses[i], lz = houses[i + 1];
            int doorX = lx < 0 ? lx + 7 : lx - 7;
            ends.add(new int[]{targetX(doorX), targetZ(lz)});
        }
        return ends;
    }

    private static boolean nearAny(List<int[]> points, int x, int z, int distance) {
        for (int[] point : points) {
            if (Math.abs(point[0] - x) <= distance && Math.abs(point[1] - z) <= distance) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------------------------------------
    // Village
    // ------------------------------------------------------------------------------------------------

    private void buildVillage(StructurePlacer3D p) {
        for (int i = 0; i + HOUSE_FIELDS <= houses.length; i += HOUSE_FIELDS) {
            int lx = houses[i], lz = houses[i + 1], floorWalk = houses[i + 2], variant = houses[i + 3];
            Direction houseFacing = lx < 0 ? Direction.EAST : Direction.WEST; // doors face the plaza
            StructurePlacer3D house = p.child(lx, floorWalk, lz, houseFacing);
            buildHouse(house, variant);
            // Walkway from the doorstep (house-local z = 7, just past the floor edge) to the plaza edge.
            int doorX = lx < 0 ? lx + 7 : lx - 7;
            p.walkway(doorX, floorWalk, lz, targetX(doorX), 0, targetZ(lz), 1,
                    Blocks.SPRUCE_PLANKS.defaultBlockState(), Blocks.SPRUCE_STAIRS,
                    Blocks.SPRUCE_FENCE.defaultBlockState(), Decor.SPRUCE_STILTS);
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
        // Steep A-frame dark-oak roof with gable ends and crossed "dragon head" ridge ends.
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
        // Open platform with two long drying racks and a rough shelter roof over the back.
        for (int x : new int[]{-2, 2}) {
            for (int z = -5; z <= 4; z++) {
                h.place(x, 0, z, Blocks.SPRUCE_FENCE);
                h.place(x, 1, z, Blocks.SPRUCE_FENCE);
                h.place(x, 2, z, Blocks.SPRUCE_SLAB);
            }
        }
        for (int x = -4; x <= 4; x++) {
            for (int z = -6; z <= 6; z++) {
                if ((Math.abs(x) == 4 || z == -6) && !(z == 6)) {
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
        // Job sites along the walls so each villager keeps (and works at) its profession.
        p.place(-HALF_W, 0, -3, Blocks.BLAST_FURNACE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        p.place(HALF_W, 0, -3, Blocks.GRINDSTONE);
        p.place(-HALF_W, 0, -15, Blocks.SMOKER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        p.place(HALF_W, 0, -15, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        p.place(-HALF_W, 0, -19, Blocks.CARTOGRAPHY_TABLE);
        if (!ExpeditionsConfig.get().spawnMobs) {
            return;
        }
        List<ResourceKey<VillagerProfession>> professions = List.of(VillagerProfession.ARMORER,
                VillagerProfession.WEAPONSMITH, VillagerProfession.BUTCHER, VillagerProfession.FISHERMAN,
                VillagerProfession.CARTOGRAPHER);
        int[][] spots = {{-2, -4}, {2, -4}, {-2, -12}, {2, -12}, {0, -24}};
        for (int i = 0; i < professions.size(); i++) {
            ResourceKey<VillagerProfession> profession = professions.get(i);
            p.spawnEntity(EntityTypes.VILLAGER, spots[i][0], 0, spots[i][1], villager -> {
                villager.setVillagerData(villager.getVillagerData()
                        .withProfession(villager.level().registryAccess(), profession).withLevel(2));
                villager.setVillagerXp(10); // experienced villagers never lose their profession
                villager.setPersistenceRequired();
            });
        }
        p.spawnEntity(EntityTypes.IRON_GOLEM, -2, 0, -8, golem -> golem.setPersistenceRequired());
        p.spawnEntity(EntityTypes.IRON_GOLEM, 2, 0, -27, golem -> golem.setPersistenceRequired());
        p.spawnEntity(EntityTypes.IRON_GOLEM, 0, 0, 10, golem -> golem.setPersistenceRequired());
    }
}
