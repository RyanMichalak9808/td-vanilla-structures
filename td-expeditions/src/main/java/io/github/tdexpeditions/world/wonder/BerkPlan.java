package io.github.tdexpeditions.world.wonder;

import io.github.tdexpeditions.Wonder;
import io.github.tdexpeditions.config.ExpeditionsConfig;
import io.github.tdmods.core.build.BlockPalette;
import io.github.tdmods.core.build.StructurePlacer3D;
import io.github.tdmods.core.structure.StructurePlan;
import io.github.tdmods.core.structure.TerrainSampler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;

import java.util.Optional;

/**
 * The Isle of Berk: a 110-block island raised from the deep ocean floor, with twin crags at Y 135, a harbour pier at
 * sea level, longhouses on stilts around its slopes and a Great Hall carved into the saddle between the crags.
 *
 * <p>Local frame: {@code y = 0} is the sea surface (the first air block above the water); {@code +z} is the harbour
 * side. The island's shape is an analytic height field ({@link #height}), so every chunk computes the same coastline.
 * The Chieftain's vault behind the hall holds the {@code berk_chieftain_vault} loot; the hall is held by Draugr Jarl
 * Skallagrim and five Berserker Draugr.
 */
public record BerkPlan(Header header, double phase, long noiseSalt) implements StructurePlan {
    public static final Identifier TYPE = Wonder.ISLE_OF_BERK.identifier();
    static final int HALF = 55;             // 110 x 110 footprint
    static final int MIN_DEPTH = 22;
    static final int PEAK_Y = 72;           // sea level 63 + 72 = Y 135
    static final double[][] PEAKS = {{-16, -27}, {15, -32}};
    static final int PLATEAU = 11;
    static final int HALL_FLOOR = 12, HALL_TOP = 27, HALL_HALF_W = 9, HALL_FRONT = -21, HALL_BACK = -44;
    static final int VAULT_FRONT = -46, VAULT_BACK = -51, VAULT_HALF_W = 3, VAULT_TOP = 17;
    static final int PIER_END = 54;

    static final BlockPalette ROCK = BlockPalette.builder()
            .add(Blocks.STONE, 30).add(Blocks.DEEPSLATE, 20).add(Blocks.BASALT, 20).add(Blocks.ANDESITE, 15)
            .add(Blocks.TUFF, 10).add(Blocks.COBBLED_DEEPSLATE, 5).build();
    static final BlockPalette DEEP_ROCK = BlockPalette.builder()
            .add(Blocks.DEEPSLATE, 40).add(Blocks.BASALT, 30).add(Blocks.BLACKSTONE, 10).add(Blocks.TUFF, 20).build();
    static final BlockPalette CRAG = BlockPalette.builder()
            .add(Blocks.STONE, 45).add(Blocks.ANDESITE, 20).add(Blocks.COBBLESTONE, 10).add(Blocks.TUFF, 10)
            .add(Blocks.BASALT, 15).build();
    static final BlockPalette MASONRY = BlockPalette.builder()
            .add(Blocks.STONE_BRICKS, 40).add(Blocks.MOSSY_STONE_BRICKS, 20).add(Blocks.CRACKED_STONE_BRICKS, 15)
            .add(Blocks.DEEPSLATE_BRICKS, 25).build();
    static final BlockPalette SPRUCE_LOG = BlockPalette.of(Blocks.SPRUCE_LOG);
    static final BlockPalette PLANKS = BlockPalette.of(Blocks.SPRUCE_PLANKS);
    static final BlockPalette DARK_PLANKS = BlockPalette.of(Blocks.DARK_OAK_PLANKS);

    // ------------------------------------------------------------------------------------------------
    // Planning
    // ------------------------------------------------------------------------------------------------

    /** Deep ocean: every sampled point of the 110x110 footprint is water at least 22 blocks deep. */
    public static Optional<BerkPlan> plan(TerrainSampler terrain, int x, int z, long seed) {
        if (!deep(terrain, x, z)) {
            return Optional.empty();
        }
        int[] corners = {-HALF, HALF};
        for (int dx : corners) {
            for (int dz : corners) {
                if (!deep(terrain, x + dx, z + dz)) {
                    return Optional.empty();
                }
            }
        }
        for (int dx = -HALF; dx <= HALF; dx += 11) {
            for (int dz = -HALF; dz <= HALF; dz += 11) {
                if (!deep(terrain, x + dx, z + dz)) {
                    return Optional.empty();
                }
            }
        }
        RandomSource random = RandomSource.create(seed);
        Direction facing = Direction.from2DDataValue(random.nextInt(4));
        double phase = random.nextDouble() * Math.PI * 2;
        BlockPos origin = new BlockPos(x, terrain.surfaceY(x, z), z);
        return Optional.of(new BerkPlan(new Header(origin, facing, seed), phase, random.nextLong()));
    }

    private static boolean deep(TerrainSampler terrain, int x, int z) {
        return terrain.isLiquid(x, z) && terrain.surfaceY(x, z) - terrain.floorY(x, z) >= MIN_DEPTH;
    }

    public static BerkPlan load(Header header, CompoundTag data) {
        return new BerkPlan(header, data.getDoubleOr("phase", 0), data.getLongOr("noise", 0L));
    }

    @Override
    public Identifier type() {
        return TYPE;
    }

    @Override
    public void save(CompoundTag data) {
        data.putDouble("phase", phase);
        data.putLong("noise", noiseSalt);
    }

    // ------------------------------------------------------------------------------------------------
    // Shape
    // ------------------------------------------------------------------------------------------------

    double coastRadius(double angle) {
        return 44 + 5 * Math.sin(3 * angle + phase) + 3 * Math.sin(5 * angle + 2 * phase);
    }

    /** Local height of the island's top block at column (x, z); negative values are under water. */
    int height(int x, int z) {
        double r = Math.hypot(x, z);
        double coast = coastRadius(Math.atan2(z, x));
        double h;
        if (r < coast) {
            double t = Math.min(1, (coast - r) / 16.0);
            h = 1 + (PLATEAU - 1) * t * t * (3 - 2 * t);
        } else {
            h = -1 - (r - coast) * 2.6;
        }
        double crag = Sculpt.noise(x, z, 6, noiseSalt) * 6 - 3;
        for (double[] peak : PEAKS) {
            double d = Math.hypot(x - peak[0], z - peak[1]);
            h = Math.max(h, PEAK_Y - d * 2.1 + (d > 3 ? crag : 0));
        }
        // The harbour cove: a sheltered inlet on the +z side.
        if (z > 22 && Math.abs(x) < 8 + (z - 22) * 0.3) {
            h = Math.min(h, -5);
        }
        // The cut leading to the hall doors.
        if (z >= HALL_FRONT + 1 && z <= -8 && Math.abs(x) <= 12) {
            h = Math.min(h, HALL_FLOOR - 1);
        }
        return (int) Math.floor(h);
    }

    private boolean steep(int x, int z, int h) {
        return Math.abs(height(x + 2, z) - h) > 3 || Math.abs(height(x, z + 2) - h) > 3
                || Math.abs(height(x - 2, z) - h) > 3 || Math.abs(height(x, z - 2) - h) > 3;
    }

    // ------------------------------------------------------------------------------------------------
    // Building
    // ------------------------------------------------------------------------------------------------

    @Override
    public void build(StructurePlacer3D p) {
        buildIsland(p);
        buildHall(p);
        buildVault(p);
        buildPier(p);
        buildTotems(p);
        buildLonghouses(p);
        populate(p);
    }

    private void buildIsland(StructurePlacer3D p) {
        for (int x = -HALF - 2; x <= HALF + 2; x++) {
            for (int z = -HALF - 2; z <= HALF + 2; z++) {
                if (!p.isColumnWritable(x, z)) {
                    continue;
                }
                int h = height(x, z);
                if (h < -45) {
                    continue;
                }
                boolean steep = steep(x, z, h);
                for (int y = Math.max(h - 4, -45); y <= h; y++) {
                    int depth = h - y;
                    BlockPalette palette;
                    if (h < 0) {
                        palette = depth == 0 ? (((x + z) & 3) == 0 ? BlockPalette.of(Blocks.GRAVEL) : BlockPalette.of(Blocks.SAND)) : ROCK;
                    } else if (h >= 54) {
                        palette = depth == 0 ? BlockPalette.of(Blocks.SNOW_BLOCK) : CRAG;
                    } else if (steep) {
                        palette = CRAG;
                    } else if (h <= 2) {
                        palette = depth < 3 ? BlockPalette.of(Blocks.SAND) : ROCK;
                    } else {
                        palette = depth == 0 ? BlockPalette.of(Blocks.GRASS_BLOCK)
                                : depth < 3 ? BlockPalette.of(Blocks.DIRT) : ROCK;
                    }
                    p.place(x, y, z, palette);
                }
                // Solid rock below to the ocean floor: no air pockets under the island.
                p.fillFoundationDownward(x, Math.max(h - 4, -45) - 1, z, 160, DEEP_ROCK);
            }
        }
    }

    static boolean inHall(int x, int y, int z) {
        if (y < HALL_FLOOR || z > HALL_FRONT || z < HALL_BACK) {
            return false;
        }
        // Straight walls to y 21, then a steep timber roof-vault up to y 27.
        int halfWidth = y <= 21 ? HALL_HALF_W : HALL_HALF_W - (y - 21) * 3 / 2;
        return Math.abs(x) <= halfWidth && y <= HALL_TOP;
    }

    static boolean inVault(int x, int y, int z) {
        return y >= HALL_FLOOR && y <= VAULT_TOP && Math.abs(x) <= VAULT_HALF_W && z <= VAULT_FRONT && z >= VAULT_BACK;
    }

    static boolean inVaultPassage(int x, int y, int z) {
        return y >= HALL_FLOOR && y <= HALL_FLOOR + 2 && x == 0 && z < HALL_BACK && z > VAULT_FRONT;
    }

    private void buildHall(StructurePlacer3D p) {
        StructurePlacer3D.Interior interior = (x, y, z) -> inHall(x, y, z) || inVault(x, y, z) || inVaultPassage(x, y, z);
        p.encaseAndCarve(-HALL_HALF_W - 3, HALL_FLOOR - 3, VAULT_BACK - 3, HALL_HALF_W + 3, HALL_TOP + 3, HALL_FRONT,
                interior, ROCK, MASONRY);
        // Floor: spruce planks with a stone hearth aisle.
        for (int x = -HALL_HALF_W; x <= HALL_HALF_W; x++) {
            for (int z = HALL_BACK; z <= HALL_FRONT; z++) {
                p.place(x, HALL_FLOOR - 1, z, Math.abs(x) <= 2 ? MASONRY : PLANKS);
            }
        }
        // Walls lined with stone bricks to y 21, dark oak rafters every 5 blocks.
        for (int z = HALL_BACK; z <= HALL_FRONT; z++) {
            for (int y = HALL_FLOOR; y <= HALL_TOP; y++) {
                int hw = y <= 21 ? HALL_HALF_W : HALL_HALF_W - (y - 21) * 3 / 2;
                p.place(-hw - 1, y, z, MASONRY);
                p.place(hw + 1, y, z, MASONRY);
                if ((z - HALL_BACK) % 5 == 0 && y > 21) {
                    for (int x = -hw; x <= hw; x++) {
                        if (Math.abs(x) >= hw - 1) {
                            p.place(x, y, z, Blocks.DARK_OAK_PLANKS);
                        }
                    }
                }
            }
            if ((z - HALL_BACK) % 5 == 0) {
                for (int x = -HALL_HALF_W; x <= HALL_HALF_W; x++) {
                    p.place(x, 22, z, log(Blocks.DARK_OAK_LOG, Direction.Axis.X));
                }
            }
        }
        for (int x = -HALL_HALF_W - 1; x <= HALL_HALF_W + 1; x++) {
            for (int y = HALL_FLOOR; y <= HALL_TOP; y++) {
                p.place(x, y, HALL_BACK - 1, MASONRY);
                p.place(x, y, HALL_FRONT + 1, MASONRY);
            }
        }
        // Two rows of carved spruce pillars.
        for (int z = HALL_BACK + 3; z <= HALL_FRONT - 3; z += 5) {
            for (int sx : new int[]{-5, 5}) {
                for (int y = HALL_FLOOR; y <= 21; y++) {
                    p.place(sx, y, z, log(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Y));
                }
                p.place(sx, 13, z + 1, Blocks.SPRUCE_TRAPDOOR.defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)
                        .setValue(BlockStateProperties.OPEN, true));
                p.place(sx, 17, z + 1, Blocks.WALL_TORCH.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
            }
        }
        // Central fire pit and hanging braziers.
        int fireZ = (HALL_BACK + HALL_FRONT) / 2;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 || Math.abs(dz) == 2) {
                    p.place(dx, HALL_FLOOR, fireZ + dz, Blocks.COBBLESTONE_SLAB);
                } else {
                    p.place(dx, HALL_FLOOR - 1, fireZ + dz, Blocks.NETHERRACK);
                    p.place(dx, HALL_FLOOR, fireZ + dz, Blocks.FIRE);
                }
            }
        }
        for (int dz : new int[]{-8, 8}) {
            for (int y = 23; y <= HALL_TOP - 1; y++) {
                p.place(0, y, fireZ + dz, Blocks.IRON_CHAIN.defaultBlockState());
            }
            p.place(0, 22, fireZ + dz, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        }
        // Long tables with benches along both sides.
        for (int sx : new int[]{-3, 3}) {
            for (int z = HALL_BACK + 4; z <= HALL_FRONT - 4; z++) {
                if (Math.abs(z - fireZ) <= 3) {
                    continue;
                }
                p.place(sx, HALL_FLOOR, z, Blocks.SPRUCE_FENCE);
                p.place(sx, HALL_FLOOR + 1, z, Blocks.SPRUCE_PRESSURE_PLATE);
                p.place(sx + Integer.signum(sx), HALL_FLOOR, z, stair(Blocks.SPRUCE_STAIRS, sx < 0 ? Direction.WEST : Direction.EAST));
            }
        }
        // Shields and banners on the walls: blue and red banners between the pillars.
        for (int z = HALL_BACK + 5; z <= HALL_FRONT - 5; z += 5) {
            p.place(-HALL_HALF_W, 19, z, Blocks.WALL_BANNER.blue().defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
            p.place(HALL_HALF_W, 19, z, Blocks.WALL_BANNER.red().defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        }
        // The Chieftain's dais and throne.
        for (int x = -4; x <= 4; x++) {
            for (int z = HALL_BACK; z <= HALL_BACK + 3; z++) {
                p.place(x, HALL_FLOOR, z, Blocks.POLISHED_DEEPSLATE);
            }
            p.place(x, HALL_FLOOR, HALL_BACK + 4, stair(Blocks.POLISHED_DEEPSLATE_STAIRS, Direction.NORTH));
        }
        p.place(0, HALL_FLOOR + 1, HALL_BACK + 1, stair(Blocks.DARK_OAK_STAIRS, Direction.NORTH));
        p.place(-1, HALL_FLOOR + 1, HALL_BACK + 1, Blocks.DARK_OAK_PLANKS);
        p.place(1, HALL_FLOOR + 1, HALL_BACK + 1, Blocks.DARK_OAK_PLANKS);
        // Front doors: a 3-wide, 7-tall carved doorway with a pair of spruce doors.
        for (int x = -1; x <= 1; x++) {
            for (int y = HALL_FLOOR; y <= HALL_FLOOR + 6; y++) {
                p.place(x, y, HALL_FRONT + 1, Blocks.AIR);
            }
        }
        for (int y = HALL_FLOOR; y <= HALL_FLOOR + 7; y++) {
            p.place(-2, y, HALL_FRONT + 1, log(Blocks.DARK_OAK_LOG, Direction.Axis.Y));
            p.place(2, y, HALL_FRONT + 1, log(Blocks.DARK_OAK_LOG, Direction.Axis.Y));
        }
        for (int x = -2; x <= 2; x++) {
            p.place(x, HALL_FLOOR + 7, HALL_FRONT + 1, log(Blocks.DARK_OAK_LOG, Direction.Axis.X));
        }
        door(p, -1, HALL_FLOOR, HALL_FRONT + 1, Blocks.SPRUCE_DOOR, Direction.SOUTH, false);
        door(p, 1, HALL_FLOOR, HALL_FRONT + 1, Blocks.SPRUCE_DOOR, Direction.SOUTH, true);
        p.place(0, HALL_FLOOR, HALL_FRONT + 1, log(Blocks.DARK_OAK_LOG, Direction.Axis.Y));
        p.place(0, HALL_FLOOR + 1, HALL_FRONT + 1, log(Blocks.DARK_OAK_LOG, Direction.Axis.Y));
    }

    private void buildVault(StructurePlacer3D p) {
        for (int x = -VAULT_HALF_W; x <= VAULT_HALF_W; x++) {
            for (int z = VAULT_BACK; z <= VAULT_FRONT; z++) {
                p.place(x, HALL_FLOOR - 1, z, Blocks.POLISHED_DEEPSLATE);
            }
        }
        p.place(0, HALL_FLOOR - 1, HALL_BACK - 1, Blocks.POLISHED_DEEPSLATE);
        p.place(0, HALL_FLOOR, HALL_BACK - 1, Blocks.AIR);
        p.place(0, HALL_FLOOR + 1, HALL_BACK - 1, Blocks.AIR);
        p.place(0, HALL_FLOOR + 2, HALL_BACK - 1, Blocks.AIR);
        p.placeLootContainer(0, HALL_FLOOR, VAULT_BACK, Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.SOUTH), Wonder.ISLE_OF_BERK.lootTable());
        for (int x : new int[]{-VAULT_HALF_W, VAULT_HALF_W}) {
            p.place(x, HALL_FLOOR, VAULT_BACK, Blocks.GOLD_BLOCK);
            p.place(x, HALL_FLOOR, VAULT_BACK + 1, Blocks.EMERALD_BLOCK);
            p.place(x, HALL_FLOOR + 1, VAULT_BACK, Blocks.CANDLE.defaultBlockState()
                    .setValue(BlockStateProperties.CANDLES, 3).setValue(BlockStateProperties.LIT, true));
        }
        p.place(-2, HALL_FLOOR, VAULT_BACK, Blocks.BARREL);
        p.place(2, HALL_FLOOR, VAULT_BACK, Blocks.BARREL);
        p.place(0, VAULT_TOP, (VAULT_BACK + VAULT_FRONT) / 2, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
    }

    private void buildPier(StructurePlacer3D p) {
        // Pier deck at sea level (Y 63), three wide, with a T-head and mooring posts.
        for (int z = 22; z <= PIER_END; z++) {
            for (int x = -1; x <= 1; x++) {
                p.place(x, 0, z, PLANKS);
                p.carveInteriorAir(x, 1, z, x, 3, z);
            }
            if (z % 4 == 2) {
                for (int x : new int[]{-2, 2}) {
                    p.place(x, 0, z, SPRUCE_LOG);
                    p.place(x, 1, z, Blocks.SPRUCE_FENCE);
                    p.fillFoundationDownward(x, -1, z, 60, SPRUCE_LOG);
                }
            }
        }
        for (int x = -7; x <= 7; x++) {
            for (int z = PIER_END - 2; z <= PIER_END; z++) {
                p.place(x, 0, z, PLANKS);
            }
            if (x % 3 == 0) {
                p.place(x, 1, PIER_END + 1, Blocks.SPRUCE_FENCE);
                p.place(x, 0, PIER_END + 1, SPRUCE_LOG);
                p.fillFoundationDownward(x, -1, PIER_END + 1, 60, SPRUCE_LOG);
            }
        }
        p.place(-7, 2, PIER_END + 1, Blocks.LANTERN);
        p.place(7, 2, PIER_END + 1, Blocks.LANTERN);
        // Stairs from the pier up through the plateau to the hall cut.
        p.walkway(0, 1, 23, 0, HALL_FLOOR, -8, 1, Blocks.SPRUCE_PLANKS.defaultBlockState(), Blocks.SPRUCE_STAIRS,
                Blocks.SPRUCE_FENCE.defaultBlockState(), SPRUCE_LOG, Blocks.LANTERN.defaultBlockState(), 6);
        // Open the stair cutting through the plateau.
        for (int z = 20; z >= -7; z--) {
            int deck = 1 + Math.round((HALL_FLOOR - 1) * (23 - z) / 31.0F);
            p.carveInteriorAir(-2, deck + 3, z, 2, 24, z);
        }
        // Paved forecourt in the cut before the doors.
        for (int x = -12; x <= 12; x++) {
            for (int z = HALL_FRONT + 2; z <= -8; z++) {
                p.place(x, HALL_FLOOR - 1, z, MASONRY);
                p.carveInteriorAir(x, HALL_FLOOR, z, x, HALL_FLOOR + 3, z);
            }
        }
    }

    private void buildTotems(StructurePlacer3D p) {
        // Dragon totems flank the hall doors; ram totems stand at the top of the harbour stairs.
        for (int sx : new int[]{-9, 9}) {
            dragonTotem(p, sx, HALL_FLOOR, HALL_FRONT + 4, sx < 0 ? 1 : -1);
            ramTotem(p, sx / 3, PLATEAU + 1, 4);
        }
    }

    private void dragonTotem(StructurePlacer3D p, int x, int y, int z, int inward) {
        for (int dy = 0; dy <= 10; dy++) {
            p.place(x, y + dy, z, dy % 4 == 3 ? Blocks.CHISELED_DEEPSLATE : Blocks.POLISHED_DEEPSLATE);
            p.place(x, y + dy, z + 1, Blocks.DEEPSLATE_BRICKS);
        }
        BlockPalette scale = BlockPalette.builder().add(Blocks.DEEPSLATE_TILES, 60).add(Blocks.POLISHED_BLACKSTONE, 40).build();
        Sculpt.Solid head = Sculpt.capsule(x, y + 11, z + 1, x, y + 14, z + 4, 1.6, 1.2)
                .or(Sculpt.capsule(x, y + 14, z + 4, x, y + 13, z + 7, 1.4, 0.9));
        Sculpt.fill(p, x - 3, y + 9, z - 2, x + 3, y + 17, z + 9, head, scale);
        p.place(x - 1, y + 15, z + 3, Blocks.BONE_BLOCK);
        p.place(x + 1, y + 15, z + 3, Blocks.BONE_BLOCK);
        p.place(x - 1, y + 16, z + 2, Blocks.BONE_BLOCK);
        p.place(x + 1, y + 16, z + 2, Blocks.BONE_BLOCK);
        p.place(x, y + 14, z + 7, Blocks.MAGMA_BLOCK);
        p.place(x + inward, y + 11, z + 1, Blocks.WALL_TORCH.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, inward > 0 ? Direction.EAST : Direction.WEST));
    }

    private void ramTotem(StructurePlacer3D p, int x, int y, int z) {
        for (int dy = 0; dy <= 5; dy++) {
            p.place(x, y + dy, z, log(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.Y));
        }
        p.place(x, y + 6, z, Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        for (int side : new int[]{-1, 1}) {
            p.place(x + side, y + 7, z, Blocks.BONE_BLOCK);
            p.place(x + side * 2, y + 7, z, Blocks.BONE_BLOCK);
            p.place(x + side * 2, y + 6, z + 1, Blocks.BONE_BLOCK);
            p.place(x + side * 2, y + 5, z, Blocks.BONE_BLOCK);
        }
    }

    /** House slots around the island's slopes: angle (radians from +x) and radius. */
    static final double[][] HOUSES = {{0.95, 35}, {2.19, 35}, {0.35, 36}, {2.79, 36}, {-0.15, 34}, {3.29, 34}};

    private void buildLonghouses(StructurePlacer3D p) {
        for (double[] slot : HOUSES) {
            int hx = (int) Math.round(Math.cos(slot[0]) * slot[1]);
            int hz = (int) Math.round(Math.sin(slot[0]) * slot[1]);
            // Face outward toward the sea, snapped to a cardinal direction.
            Direction facing = Math.abs(hx) > Math.abs(hz) ? (hx > 0 ? Direction.EAST : Direction.WEST)
                    : (hz > 0 ? Direction.SOUTH : Direction.NORTH);
            int floor = Integer.MIN_VALUE;
            for (int dx = -5; dx <= 5; dx += 5) {
                for (int dz = -5; dz <= 5; dz += 5) {
                    floor = Math.max(floor, height(hx + dx, hz + dz));
                }
            }
            floor = Math.max(floor, 2) + 2;
            longhouse(p.child(hx, floor, hz, facing));
        }
    }

    /** A 9x11 longhouse on stilts; local +z is its front door. */
    private static void longhouse(StructurePlacer3D h) {
        for (int x = -4; x <= 4; x++) {
            for (int z = -5; z <= 5; z++) {
                h.place(x, -1, z, PLANKS);
                if ((Math.abs(x) == 4 || x == 0) && (Math.abs(z) == 5 || z == 0)) {
                    h.fillFoundationDownward(x, -2, z, 40, SPRUCE_LOG);
                }
            }
        }
        h.carveInteriorAir(-3, 0, -4, 3, 5, 4);
        for (int y = 0; y <= 3; y++) {
            for (int x = -4; x <= 4; x++) {
                for (int z : new int[]{-5, 5}) {
                    h.place(x, y, z, Math.abs(x) == 4 ? SPRUCE_LOG : PLANKS);
                }
            }
            for (int z = -4; z <= 4; z++) {
                for (int x : new int[]{-4, 4}) {
                    h.place(x, y, z, z % 3 == 0 ? SPRUCE_LOG : BlockPalette.of(Blocks.STRIPPED_SPRUCE_LOG));
                }
            }
        }
        // Steep roof of dark oak stairs, overhanging both sides.
        for (int level = 0; level <= 5; level++) {
            int x = 5 - level;
            for (int z = -6; z <= 6; z++) {
                h.place(-x, 4 + level, z, stair(Blocks.DARK_OAK_STAIRS, Direction.EAST));
                h.place(x, 4 + level, z, stair(Blocks.DARK_OAK_STAIRS, Direction.WEST));
                if (x > 1) {
                    for (int ix = -x + 1; ix <= x - 1; ix++) {
                        if (z == -5 || z == 5) {
                            h.place(ix, 4 + level, z, PLANKS);
                        }
                    }
                }
            }
        }
        for (int z = -6; z <= 6; z++) {
            h.place(0, 9, z, Blocks.DARK_OAK_SLAB);
        }
        // Dragon-head gable ends.
        h.place(0, 10, 6, Blocks.DARK_OAK_FENCE);
        h.place(0, 10, -6, Blocks.DARK_OAK_FENCE);
        door(h, 0, 0, 5, Blocks.SPRUCE_DOOR, Direction.SOUTH, false);
        h.place(-2, 1, 5, Blocks.GLASS_PANE);
        h.place(2, 1, 5, Blocks.GLASS_PANE);
        h.place(-3, 0, -4, Blocks.CRAFTING_TABLE);
        h.place(3, 0, -4, Blocks.BARREL);
        h.place(0, 0, -4, Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, false));
        h.place(-3, 0, 2, Blocks.BED.red().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(BlockStateProperties.BED_PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
        h.place(-3, 0, 3, Blocks.BED.red().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(BlockStateProperties.BED_PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT));
        h.place(3, 2, 0, Blocks.WALL_TORCH.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        h.place(0, 0, 6, stair(Blocks.SPRUCE_STAIRS, Direction.NORTH));
        h.fillFoundationDownward(0, -1, 7, 40, SPRUCE_LOG);
    }

    private void populate(StructurePlacer3D p) {
        ExpeditionsConfig config = ExpeditionsConfig.get();
        if (!config.spawnMobs) {
            return;
        }
        String id = Wonder.ISLE_OF_BERK.id();
        p.spawnGuardianBoss(WonderGuardians.SKALLAGRIM, id, 0, HALL_FLOOR + 1, HALL_BACK + 2);
        int[][] guards = {{-6, -25}, {6, -25}, {-6, -40}, {6, -40}, {0, -26}};
        for (int i = 0; i < guards.length; i++) {
            p.spawnEliteGuard(i % 2 == 0 ? WonderGuardians.BERSERKER_SWORD : WonderGuardians.BERSERKER_TRIDENT, id,
                    guards[i][0], HALL_FLOOR, guards[i][1]);
        }
        // Villagers and golems around the longhouses, on the harbour side.
        var professions = new java.util.ArrayList<net.minecraft.resources.ResourceKey<VillagerProfession>>(java.util.List.of(
                VillagerProfession.FISHERMAN, VillagerProfession.FARMER, VillagerProfession.ARMORER,
                VillagerProfession.SHEPHERD, VillagerProfession.LEATHERWORKER, VillagerProfession.WEAPONSMITH));
        for (int i = 0; i < HOUSES.length; i++) {
            double[] slot = HOUSES[i];
            int hx = (int) Math.round(Math.cos(slot[0]) * (slot[1] - 8));
            int hz = (int) Math.round(Math.sin(slot[0]) * (slot[1] - 8));
            var profession = professions.get(i);
            p.spawnEntity(EntityTypes.VILLAGER, hx, Math.max(height(hx, hz), 1) + 1, hz, v -> {
                v.setPersistenceRequired();
                v.setVillagerData(v.getVillagerData().withProfession(v.level().registryAccess(), profession));
            });
        }
        for (int sx : new int[]{-14, 14}) {
            p.spawnEntity(EntityTypes.IRON_GOLEM, sx, Math.max(height(sx, 12), 1) + 1, 12, g -> g.setPersistenceRequired());
        }
    }

    // ------------------------------------------------------------------------------------------------
    // Small helpers
    // ------------------------------------------------------------------------------------------------

    static BlockState log(Block block, Direction.Axis axis) {
        return block.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    static BlockState stair(Block block, Direction facing) {
        return block.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, Half.BOTTOM);
    }

    /** A door at local (x, y, z) facing {@code facing} (its outside); {@code rightHinge} pairs double doors. */
    static void door(StructurePlacer3D p, int x, int y, int z, Block door, Direction facing, boolean rightHinge) {
        BlockState base = door.defaultBlockState().setValue(DoorBlock.FACING, facing.getOpposite())
                .setValue(DoorBlock.HINGE, rightHinge ? net.minecraft.world.level.block.state.properties.DoorHingeSide.RIGHT
                        : net.minecraft.world.level.block.state.properties.DoorHingeSide.LEFT);
        p.place(x, y, z, base.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        p.place(x, y + 1, z, base.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }
}
