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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Atlas Holding the World: a kneeling stone titan, 185 blocks from its plinth to the treetops of the floating island
 * on the world-sphere he carries. The 48-block sphere is wrapped in seas and continents, girdled by gilded meridian
 * bands, and streaked with glass-sealed waterfalls running down from a lake on its crown.
 *
 * <p>He kneels hunched far forward under the weight, head bowed low before his chest, the sphere resting across his
 * upper back and steadied by both raised hands.
 *
 * <p>Inside, a staircase climbs from a door in the kneeling knee: a spiral up the thigh, through a chamber in the
 * pelvis, a spiral leaning forward with the spine up the bent torso to the shoulders, a ramp along the right upper arm, a ladder up the forearm, and a
 * tunnel through the palm into the Celestial Core Vault at the sphere's heart, where Aethelon, Warden of the Sphere,
 * keeps the {@code celestial_vault} chest.
 *
 * <p>Local frame: {@code +z} is the titan's front; {@code y = 0} is the base of the plinth (whose top is at
 * {@code y = 4}).
 */
public record AtlasPlan(Header header, long noiseSalt, int pose) implements StructurePlan {
    public static final Identifier TYPE = Wonder.ATLAS_MONOLITH.identifier();
    static final int HALF = 37;             // 75 x 75 footprint
    static final int MAX_SLOPE = 5;
    static final int MIN_Y = 62, MAX_Y = 95;
    static final int PLINTH_X = 30, PLINTH_BACK = -38, PLINTH_FRONT = 37, PLINTH_TOP = 4;
    static final double SX = 0, SY = 150, SZ = 12, SR = 24; // the world-sphere, resting on his upper back
    static final int CORE_R = 10, CORE_FLOOR = 146;
    static final int TOP = 185;

    static final BlockPalette BODY = BlockPalette.builder()
            .add(Blocks.STONE_BRICKS, 35).add(Blocks.TUFF_BRICKS, 20).add(Blocks.POLISHED_TUFF, 15)
            .add(Blocks.CRACKED_STONE_BRICKS, 10).add(Blocks.MOSSY_STONE_BRICKS, 10).add(Blocks.POLISHED_ANDESITE, 10)
            .build();
    static final BlockPalette COPPER = BlockPalette.builder()
            .add(Blocks.CUT_COPPER.weathering().oxidized(), 70).add(Blocks.COPPER_BLOCK.weathering().oxidized(), 30).build();
    static final BlockPalette PLINTH = BlockPalette.builder()
            .add(Blocks.STONE_BRICKS, 40).add(Blocks.POLISHED_ANDESITE, 25).add(Blocks.TUFF_BRICKS, 20)
            .add(Blocks.CRACKED_STONE_BRICKS, 15).build();
    static final BlockPalette CORE = BlockPalette.builder().add(Blocks.TUFF, 50).add(Blocks.STONE, 30).add(Blocks.DEEPSLATE, 20).build();
    static final BlockPalette SEA = BlockPalette.builder()
            .add(Blocks.WARPED_WART_BLOCK, 10).add(Blocks.LAPIS_BLOCK, 25).add(Blocks.DYED_TERRACOTTA.blue(), 35)
            .add(Blocks.DYED_TERRACOTTA.cyan(), 15).add(Blocks.DARK_PRISMARINE, 15).build();
    static final BlockPalette LAND = BlockPalette.builder()
            .add(Blocks.MOSS_BLOCK, 35).add(Blocks.DYED_TERRACOTTA.green(), 25).add(Blocks.DYED_TERRACOTTA.lime(), 10)
            .add(Blocks.MOSSY_COBBLESTONE, 15).add(Blocks.GRASS_BLOCK, 15).build();
    static final BlockPalette DESERT = BlockPalette.builder()
            .add(Blocks.SMOOTH_SANDSTONE, 50).add(Blocks.DYED_TERRACOTTA.yellow(), 30).add(Blocks.SANDSTONE, 20).build();
    static final BlockPalette ICE = BlockPalette.builder().add(Blocks.PACKED_ICE, 50).add(Blocks.SNOW_BLOCK, 50).build();
    static final BlockPalette GOLD = BlockPalette.of(Blocks.GOLD_BLOCK);
    static final BlockPalette AIR = BlockPalette.of(Blocks.AIR);

    // ------------------------------------------------------------------------------------------------
    // Planning
    // ------------------------------------------------------------------------------------------------

    /** A level 75x75 basin or plateau with its surface at Y 62-95 (in a scale-2 world; see TdAltitude) and at most 5 blocks of relief. */
    public static Optional<AtlasPlan> plan(TerrainSampler terrain, int x, int z, long seed) {
        int center = terrain.surfaceY(x, z);
        if (center < terrain.altitude().y(MIN_Y) || center > terrain.altitude().y(MAX_Y)) {
            return Optional.empty();
        }
        int min = center, max = center;
        for (int dx = -HALF; dx <= HALF; dx += HALF) {
            for (int dz = -HALF; dz <= HALF; dz += HALF) {
                int y = terrain.surfaceY(x + dx, z + dz);
                min = Math.min(min, y);
                max = Math.max(max, y);
                if (max - min > MAX_SLOPE) {
                    return Optional.empty();
                }
            }
        }
        for (int dx = -HALF; dx <= HALF; dx += 12) {
            for (int dz = -HALF; dz <= HALF; dz += 12) {
                int y = terrain.surfaceY(x + dx, z + dz);
                min = Math.min(min, y);
                max = Math.max(max, y);
                if (max - min > MAX_SLOPE) {
                    return Optional.empty();
                }
                // A basin may be flooded, but shallow enough for the plinth's foundations.
                if (terrain.isLiquid(x + dx, z + dz) && y - terrain.floorY(x + dx, z + dz) > 20) {
                    return Optional.empty();
                }
            }
        }
        RandomSource random = RandomSource.create(seed);
        Direction facing = Direction.from2DDataValue(random.nextInt(4));
        return Optional.of(new AtlasPlan(new Header(new BlockPos(x, max, z), facing, seed), random.nextLong(), POSE));
    }

    /**
     * Current pose version, saved with every new plan: 1 = upright ({@link AtlasPlanV1}), 2 = hunched with a round
     * hump on the back (Expeditions 1.3.3), 3 = hunched with broad shoulders across the back.
     */
    static final int POSE = 3;

    /**
     * Loads a saved plan. Plans saved before the hunched pose (no {@code pose} key) keep building the upright pose
     * they started with ({@link AtlasPlanV1}), so a partly generated Atlas never tears at chunk borders.
     */
    public static StructurePlan load(Header header, CompoundTag data) {
        int pose = data.getIntOr("pose", 1);
        if (pose < 2) {
            return AtlasPlanV1.load(header, data);
        }
        return new AtlasPlan(header, data.getLongOr("noise", 0L), Math.min(pose, POSE));
    }

    @Override
    public Identifier type() {
        return TYPE;
    }

    @Override
    public void save(CompoundTag data) {
        data.putLong("noise", noiseSalt);
        data.putInt("pose", pose);
    }

    // ------------------------------------------------------------------------------------------------
    // The titan
    // ------------------------------------------------------------------------------------------------

    // The pose: kneeling on his left knee, right foot planted forward, torso bent far forward (about 30 degrees from
    // upright) so the world rests across his upper back, head bowed low in front of his chest, both arms reaching up
    // and back to steady the sphere.
    static final double[] PELVIS = {0, 56, -6}, SHOULDERS = {0, 104, 22};

    static final Sculpt.Solid LEFT_LEG = Sculpt.capsule(-10, 54, -6, -10, 10, -4, 9, 7)         // kneeling thigh
            .or(Sculpt.capsule(-10, 9, -4, -10, 9, -30, 7, 5))                                  // shin along the ground
            .or(Sculpt.ellipsoid(-10, 8, -34, 4.5, 3.5, 5));                                    // foot
    static final Sculpt.Solid RIGHT_LEG = Sculpt.capsule(10, 54, -6, 11, 58, 24, 9, 7.5)        // raised thigh
            .or(Sculpt.capsule(11, 58, 24, 11, 9, 27, 7.5, 5.5))                                // shin
            .or(Sculpt.ellipsoid(11, 7, 31, 5.5, 3.5, 6.5));                                    // foot
    static final Sculpt.Solid TORSO = Sculpt.ellipsoid(0, 54, -6, 17, 9, 12)                   // pelvis
            .or(Sculpt.capsule(0, 56, -6, 0, 82, 9, 13.5, 15))                                  // abdomen, leaning
            .or(Sculpt.capsule(0, 82, 9, 0, 102, 21, 15.5, 15))                                 // chest, leaning further
            .or(Sculpt.sphere(-17, 106, 17, 8.5)).or(Sculpt.sphere(17, 106, 17, 8.5))           // shoulders
            .or(Sculpt.capsule(0, 106, 24, 0, 100, 33, 6.5, 5.5))                               // neck, bowed forward
            .or(Sculpt.ellipsoid(0, 96, 38, 7, 8.5, 7.5));                                      // head, hanging low
    static final Sculpt.Solid ARMS = Sculpt.capsule(-17, 106, 18, -28, 116, 16, 7, 6)          // upper arms, raised
            .or(Sculpt.capsule(17, 106, 18, 28, 116, 16, 7, 6))
            .or(Sculpt.capsule(-28, 116, 16, -26, 144, 13, 6, 5)).or(Sculpt.capsule(28, 116, 16, 26, 144, 13, 6, 5))
            .or(Sculpt.ellipsoid(-26, 147, 13, 5, 4.5, 5.5)).or(Sculpt.ellipsoid(26, 147, 13, 5, 4.5, 5.5));
    /**
     * The upper back the world rests on: a broad, flattened mass of shoulders and trapezius, wider than the chest and
     * low across it, with the shoulder blades standing out beneath, so it reads as muscle under load.
     */
    static final Sculpt.Solid BROAD_BACK = Sculpt.capsule(0, 100, 19, 0, 116, 12, 14, 10.5)      // spine curving up under the world
            .or(Sculpt.ellipsoid(0, 111, 16, 19, 6, 9))                                        // broad, flat shoulders
            .or(Sculpt.ellipsoid(-8, 107, 8, 7, 7, 4.5)).or(Sculpt.ellipsoid(8, 107, 8, 7, 7, 4.5)); // shoulder blades
    /** Pose 2's back (1.3.3): a round hump, kept so Atlases begun in 1.3.3 finish the same. */
    static final Sculpt.Solid HUMP_BACK = Sculpt.sphere(0, 112, 12, 14);
    static final Sculpt.Solid TITAN = LEFT_LEG.or(RIGHT_LEG).or(TORSO).or(ARMS).or(BROAD_BACK);
    static final Sculpt.Solid TITAN_POSE_2 = LEFT_LEG.or(RIGHT_LEG).or(TORSO).or(ARMS).or(HUMP_BACK);

    /** Oxidized copper bands: belt, headband, wristbands, anklets and the loincloth panel. */
    static boolean copperBand(int x, int y, int z) {
        return (y >= 59 && y <= 61 && Math.abs(x) <= 16 && z <= 8)
                || (y == 99 && z >= 32 && Math.abs(x) <= 8)
                || (y >= 137 && y <= 139 && Math.abs(x) >= 21)
                || (Math.abs(z + 27) <= 1 && y <= 16 && x < 0)
                || (y >= 13 && y <= 15 && x > 0 && z >= 23)
                || (z >= 4 && z <= 7 && y >= 44 && y <= 58 && x >= -7 && x <= 1);
    }

    // ------------------------------------------------------------------------------------------------
    // Building
    // ------------------------------------------------------------------------------------------------

    @Override
    public void build(StructurePlacer3D p) {
        buildPlinth(p);
        Sculpt.fill(p, -37, PLINTH_TOP - 3, PLINTH_BACK, 37, 152, PLINTH_FRONT + 10, pose == 2 ? TITAN_POSE_2 : TITAN,
                (x, y, z) -> copperBand(x, y, z) ? COPPER : BODY);
        buildSphere(p);
        buildCrownIsland(p);
        buildInterior(p);
        buildVault(p);
        populate(p);
    }

    private void buildPlinth(StructurePlacer3D p) {
        for (int x = -PLINTH_X - 3; x <= PLINTH_X + 3; x++) {
            for (int z = PLINTH_BACK - 3; z <= PLINTH_FRONT + 3; z++) {
                if (!p.isColumnWritable(x, z)) {
                    continue;
                }
                int inset = Math.max(Math.max(Math.abs(x) - PLINTH_X, z - PLINTH_FRONT), PLINTH_BACK - z);
                // Three steps around the plinth, then the 5-high drum.
                int top = inset <= 0 ? PLINTH_TOP : PLINTH_TOP - inset - 1;
                if (top < 0) {
                    continue;
                }
                for (int y = 0; y <= top; y++) {
                    p.place(x, y, z, y == top && inset <= 0 && ((x + z) & 7) == 0 ? BlockPalette.of(Blocks.CHISELED_STONE_BRICKS) : PLINTH);
                }
                p.carveInteriorAir(x, top + 1, z, x, top + 12, z);
                p.fillFoundationDownward(x, -1, z, 40, PLINTH);
            }
        }
        // Gilded inlay ring and four Sky-Pillars at the corners, crowned with braziers.
        for (int x = -PLINTH_X; x <= PLINTH_X; x++) {
            for (int z = PLINTH_BACK; z <= PLINTH_FRONT; z++) {
                int edge = Math.min(Math.min(PLINTH_X - Math.abs(x), PLINTH_FRONT - z), z - PLINTH_BACK);
                if (edge == 2) {
                    p.place(x, PLINTH_TOP, z, Blocks.GOLD_BLOCK);
                }
            }
        }
        for (int sx : new int[]{-PLINTH_X + 3, PLINTH_X - 3}) {
            for (int sz : new int[]{PLINTH_BACK + 3, PLINTH_FRONT - 3}) {
                for (int y = PLINTH_TOP + 1; y <= PLINTH_TOP + 20; y++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        for (int dz = -1; dz <= 1; dz++) {
                            boolean corner = Math.abs(dx) + Math.abs(dz) == 2;
                            if (!corner || y % 5 == 0) {
                                p.place(sx + dx, y, sz + dz, y % 5 == 0 ? COPPER : BlockPalette.of(Blocks.CHISELED_TUFF));
                            }
                        }
                    }
                }
                p.place(sx, PLINTH_TOP + 21, sz, Blocks.GOLD_BLOCK);
                p.place(sx, PLINTH_TOP + 22, sz, Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
            }
        }
    }

    /** Distance from the sphere's centre. */
    static double sphereDistance(double x, double y, double z) {
        return Math.sqrt((x - SX) * (x - SX) + (y - SY) * (y - SY) + (z - SZ) * (z - SZ));
    }

    static boolean onBand(int x, int y, int z) {
        return y == (int) SY || x == (int) SX || z == (int) SZ;
    }

    private BlockPalette surfaceMaterial(int x, int y, int z) {
        double lat = (y - SY) / SR;
        if (Math.abs(lat) > 0.86) {
            return ICE;
        }
        double n = Sculpt.noise(x * 0.8 + z * 0.6, y * 1.1 - x * 0.3, 7, noiseSalt)
                + Sculpt.noise(z * 0.9 - x * 0.4, y + z * 0.2, 13, noiseSalt ^ 0x55);
        if (n < 1.0) {
            return SEA;
        }
        return Math.abs(lat) < 0.25 && n > 1.35 ? DESERT : LAND;
    }

    private void buildSphere(StructurePlacer3D p) {
        int r = (int) SR + 1;
        for (int x = (int) SX - r; x <= SX + r; x++) {
            for (int z = (int) SZ - r; z <= SZ + r; z++) {
                if (!p.isColumnWritable(x, z)) {
                    continue;
                }
                for (int y = (int) SY - r; y <= SY + r; y++) {
                    double d = sphereDistance(x, y, z);
                    if (d <= SR - 2.5) {
                        p.place(x, y, z, CORE);
                    } else if (d <= SR) {
                        p.place(x, y, z, onBand(x, y, z) ? GOLD : surfaceMaterial(x, y, z));
                    } else if (d <= SR + 1 && onBand(x, y, z)) {
                        p.place(x, y, z, GOLD); // the bands stand proud of the surface
                    }
                }
            }
        }
        // Waterfalls: four streams from the crown down to the equator, in glass-sealed channels.
        Set<BlockPos> water = new HashSet<>();
        for (double longitude : new double[]{Math.PI / 4, 3 * Math.PI / 4, 5 * Math.PI / 4, 7 * Math.PI / 4}) {
            for (double polar = 0.5; polar <= Math.PI / 2 - 0.05; polar += 0.01) {
                double rr = SR - 0.6;
                int x = (int) Math.round(SX + Math.sin(polar) * Math.cos(longitude) * rr);
                int z = (int) Math.round(SZ + Math.sin(polar) * Math.sin(longitude) * rr);
                int y = (int) Math.round(SY + Math.cos(polar) * rr);
                if (y > SY) {
                    water.add(new BlockPos(x, y, z));
                }
            }
        }
        BlockState glass = Blocks.STAINED_GLASS.lightBlue().defaultBlockState();
        for (BlockPos w : water) {
            p.place(w.getX(), w.getY(), w.getZ(), Blocks.WATER);
            for (Direction d : Direction.values()) {
                BlockPos n = w.relative(d);
                if (!water.contains(n) && sphereDistance(n.getX(), n.getY(), n.getZ()) > SR - 2.5
                        && sphereDistance(n.getX(), n.getY(), n.getZ()) > sphereDistance(w.getX(), w.getY(), w.getZ()) - 0.3) {
                    p.place(n.getX(), n.getY(), n.getZ(), glass);
                }
            }
        }
    }

    /** A small floating island on the sphere's crown: a lake, meadow and three spruces reaching y 185. */
    private void buildCrownIsland(StructurePlacer3D p) {
        int cx = (int) SX, cz = (int) SZ;
        for (int dx = -15; dx <= 15; dx++) {
            for (int dz = -15; dz <= 15; dz++) {
                if (!p.isColumnWritable(cx + dx, cz + dz)) {
                    continue;
                }
                double r = Math.hypot(dx, dz) + Sculpt.noise(dx, dz, 4, noiseSalt ^ 0x77) * 2;
                if (r > 14) {
                    continue;
                }
                int top = 176 - (r > 11 ? 1 : 0);
                int bottom = 166 + (int) Math.round(r * 0.6);
                for (int y = bottom; y <= top; y++) {
                    BlockPalette m = y == top ? BlockPalette.of(Blocks.GRASS_BLOCK) : y >= top - 2 ? BlockPalette.of(Blocks.DIRT) : CORE;
                    p.place(cx + dx, y, cz + dz, m);
                }
                if (Math.hypot(dx - 3, dz - 2) <= 4) {
                    p.place(cx + dx, 176, cz + dz, Blocks.WATER);
                    p.place(cx + dx, 175, cz + dz, Blocks.CLAY);
                }
            }
        }
        int[][] trees = {{-7, -3}, {6, -8}, {-2, 8}};
        for (int[] t : trees) {
            spruce(p, cx + t[0], 177, cz + t[1]);
        }
    }

    private static void spruce(StructurePlacer3D p, int x, int y, int z) {
        BlockState leaves = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int dy = 0; dy < 7; dy++) {
            p.place(x, y + dy, z, Blocks.SPRUCE_LOG);
        }
        for (int dy = 2; dy <= 8; dy++) {
            int radius = dy == 8 ? 0 : (8 - dy) / 2 + (dy % 2);
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if ((dx != 0 || dz != 0 || dy >= 7) && Math.abs(dx) + Math.abs(dz) <= radius + 1) {
                        p.placeIfReplaceable(x + dx, y + dy, z + dz, leaves);
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------------------
    // The climb
    // ------------------------------------------------------------------------------------------------

    static final int THIGH_X = -10, THIGH_Z = -5, WALK = PLINTH_TOP + 1;
    static final int PELVIS_FLOOR = 52, LANDING = 103, ELBOW_X = 28, ELBOW_Y = 116, HAND_FLOOR = 146;
    static final int ARM_Z = 17, SHAFT_X = 27, SHAFT_Z = 14, TUNNEL_Z = (int) SZ;

    private void buildInterior(StructurePlacer3D p) {
        BlockPalette newel = BlockPalette.of(Blocks.CHISELED_TUFF);
        // Door in the front of the kneeling knee, then the thigh spiral.
        Sculpt.carve(p, THIGH_X - 1, WALK, THIGH_Z, THIGH_X + 1, WALK + 3, 7, (x, y, z) -> true);
        for (int y = WALK; y <= WALK + 3; y++) {
            p.place(THIGH_X - 2, y, 6, COPPER);
            p.place(THIGH_X + 2, y, 6, COPPER);
        }
        for (int x = THIGH_X - 2; x <= THIGH_X + 2; x++) {
            p.place(x, WALK + 4, 6, COPPER);
        }
        Sculpt.carve(p, THIGH_X - 4, WALK, THIGH_Z - 4, THIGH_X + 4, PELVIS_FLOOR + 1, THIGH_Z + 4,
                (x, y, z) -> Math.hypot(x - THIGH_X, z - THIGH_Z) <= 3.5);
        Sculpt.spiralStair(p, THIGH_X, THIGH_Z, WALK, PELVIS_FLOOR, 3, Blocks.STONE_BRICK_STAIRS, newel);
        // Pelvis chamber.
        Sculpt.Solid pelvisRoom = Sculpt.ellipsoid(0, PELVIS_FLOOR + 1, -6, 12.5, 5, 7.5);
        Sculpt.carve(p, -13, PELVIS_FLOOR, -14, 13, PELVIS_FLOOR + 5, 2, pelvisRoom);
        for (int x = -12; x <= 12; x++) {
            for (int z = -13; z <= 1; z++) {
                if (pelvisRoom.contains(x, PELVIS_FLOOR, z)) {
                    p.place(x, PELVIS_FLOOR - 1, z, Blocks.POLISHED_TUFF);
                }
            }
        }
        // A spiral leaning forward with the spine, up through the bent torso to the shoulder landing.
        Sculpt.leaningSpiralStair(p, 0, -7, PELVIS_FLOOR, 0, 20, LANDING, 4, Blocks.STONE_BRICK_STAIRS, newel);
        Sculpt.Solid landing = Sculpt.ellipsoid(0, LANDING + 1, 19, 9, 3.5, 5.5);
        Sculpt.carve(p, -10, LANDING, 12, 10, LANDING + 4, 26, landing);
        for (int x = -9; x <= 9; x++) {
            for (int z = 13; z <= 25; z++) {
                if (landing.contains(x, LANDING, z) && Math.hypot(x, z - 20) > 4.6) {
                    p.place(x, LANDING - 1, z, Blocks.POLISHED_TUFF);
                }
            }
        }
        // Ramp along the right upper arm, rising toward the raised elbow.
        for (int x = 6; x <= ELBOW_X; x++) {
            int y = LANDING + Math.round((ELBOW_Y - LANDING) * (x - 6) / (float) (ELBOW_X - 6));
            int prev = LANDING + Math.round((ELBOW_Y - LANDING) * (x - 7) / (float) (ELBOW_X - 6));
            for (int dz = -1; dz <= 1; dz++) {
                p.carveInteriorAir(x, y, ARM_Z + dz, x, y + 2, ARM_Z + dz);
                p.place(x, y - 1, ARM_Z + dz, y > prev && x > 6 ? BerkPlan.stair(Blocks.STONE_BRICK_STAIRS, Direction.EAST)
                        : Blocks.POLISHED_TUFF.defaultBlockState());
            }
            if (x % 6 == 0) {
                p.place(x, y + 2, ARM_Z, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
            }
        }
        // Elbow chamber, then a ladder shaft up the raised forearm into the palm.
        Sculpt.carve(p, SHAFT_X - 1, ELBOW_Y, SHAFT_Z - 1, ELBOW_X + 1, ELBOW_Y + 3, ARM_Z + 1, (x, y, z) -> true);
        Sculpt.carve(p, SHAFT_X - 1, ELBOW_Y, SHAFT_Z - 1, SHAFT_X + 1, HAND_FLOOR, SHAFT_Z + 1, (x, y, z) -> true);
        Sculpt.ladder(p, SHAFT_X - 1, SHAFT_Z, ELBOW_Y, HAND_FLOOR - 1, Direction.EAST);
        Sculpt.Solid palm = Sculpt.ellipsoid(26, HAND_FLOOR + 1, TUNNEL_Z + 1, 3.5, 2.5, 3);
        Sculpt.carve(p, 22, HAND_FLOOR, TUNNEL_Z - 3, 30, HAND_FLOOR + 3, TUNNEL_Z + 5, palm);
        for (int x = 22; x <= 30; x++) {
            for (int z = TUNNEL_Z - 3; z <= TUNNEL_Z + 5; z++) {
                if (palm.contains(x, HAND_FLOOR, z) && !(Math.abs(x - SHAFT_X) <= 1 && Math.abs(z - SHAFT_Z) <= 1)) {
                    p.place(x, HAND_FLOOR - 1, z, Blocks.POLISHED_TUFF);
                }
            }
        }
        // Tunnel through the palm and the sphere's shell into the core.
        for (int x = 9; x <= 24; x++) {
            for (int dz = -1; dz <= 1; dz++) {
                p.carveInteriorAir(x, HAND_FLOOR, TUNNEL_Z + dz, x, HAND_FLOOR + 2, TUNNEL_Z + dz);
                p.place(x, HAND_FLOOR - 1, TUNNEL_Z + dz, x % 4 == 0 ? Blocks.GOLD_BLOCK : Blocks.POLISHED_TUFF);
            }
        }
    }

    static boolean inCore(int x, int y, int z) {
        return y >= CORE_FLOOR && sphereDistance(x, y, z) <= CORE_R;
    }

    private void buildVault(StructurePlacer3D p) {
        int r = CORE_R + 1;
        for (int x = (int) SX - r; x <= SX + r; x++) {
            for (int z = (int) SZ - r; z <= SZ + r; z++) {
                if (!p.isColumnWritable(x, z)) {
                    continue;
                }
                for (int y = CORE_FLOOR - 1; y <= SY + r; y++) {
                    if (inCore(x, y, z)) {
                        p.place(x, y, z, Blocks.AIR);
                    } else if (sphereDistance(x, y, z) <= CORE_R + 1 && y >= CORE_FLOOR) {
                        // Inner shell: a starfield of end rods set in polished blackstone.
                        p.place(x, y, z, ((x * 7 + y * 13 + z * 5) & 15) == 0 ? Blocks.SEA_LANTERN : Blocks.POLISHED_BLACKSTONE);
                    } else if (y == CORE_FLOOR - 1 && sphereDistance(x, CORE_FLOOR, z) <= CORE_R) {
                        double rr = Math.hypot(x - SX, z - SZ);
                        p.place(x, y, z, Math.abs(rr - 5) < 0.6 || Math.abs(rr - 8) < 0.6 ? Blocks.GOLD_BLOCK : Blocks.POLISHED_DEEPSLATE);
                    }
                }
            }
        }
        // Re-open the tunnel mouth through the inner shell.
        for (int x = 9; x <= 11; x++) {
            for (int dz = -1; dz <= 1; dz++) {
                p.carveInteriorAir(x, CORE_FLOOR, TUNNEL_Z + dz, x, CORE_FLOOR + 2, TUNNEL_Z + dz);
            }
        }
        int cx = (int) SX, cz = (int) SZ;
        p.place(cx, CORE_FLOOR, cz, Blocks.LODESTONE);
        p.place(cx, CORE_FLOOR + 1, cz, Blocks.END_ROD);
        for (int y = CORE_FLOOR + 6; y <= SY + CORE_R; y++) {
            p.place(cx, y, cz, Blocks.IRON_CHAIN);
        }
        p.place(cx, CORE_FLOOR + 5, cz, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        p.placeLootContainer(cx - 6, CORE_FLOOR, cz, Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.EAST), Wonder.ATLAS_MONOLITH.lootTable());
        p.place(cx - 6, CORE_FLOOR, cz - 1, Blocks.GOLD_BLOCK);
        p.place(cx - 6, CORE_FLOOR, cz + 1, Blocks.GOLD_BLOCK);
        p.place(cx - 6, CORE_FLOOR + 1, cz - 1, Blocks.CANDLE.defaultBlockState()
                .setValue(BlockStateProperties.CANDLES, 4).setValue(BlockStateProperties.LIT, true));
        p.place(cx - 6, CORE_FLOOR + 1, cz + 1, Blocks.CANDLE.defaultBlockState()
                .setValue(BlockStateProperties.CANDLES, 4).setValue(BlockStateProperties.LIT, true));
    }

    private void populate(StructurePlacer3D p) {
        if (!ExpeditionsConfig.get().spawnMobs) {
            return;
        }
        String id = Wonder.ATLAS_MONOLITH.id();
        p.spawnGuardianBoss(WonderGuardians.AETHELON, id, (int) SX + 3, CORE_FLOOR, (int) SZ);
        p.spawnEliteGuard(WonderGuardians.SENTINEL_STRAY, id, -PLINTH_X + 6, WALK, PLINTH_FRONT - 4);
        p.spawnEliteGuard(WonderGuardians.SENTINEL_STRAY, id, PLINTH_X - 6, WALK, PLINTH_FRONT - 4);
        p.spawnEliteGuard(WonderGuardians.SENTINEL_BREEZE, id, -6, PELVIS_FLOOR, -6);
        p.spawnEliteGuard(WonderGuardians.SENTINEL_BREEZE, id, -6, LANDING, 19);
    }
}
