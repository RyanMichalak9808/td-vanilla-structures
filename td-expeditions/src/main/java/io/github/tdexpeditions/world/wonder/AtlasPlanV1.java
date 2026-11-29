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
 * <b>Legacy pose (Expeditions 1.3.0-1.3.2), kept unchanged:</b> plans saved before the hunched pose was introduced
 * (they have no {@code pose} key) load as this class, so an Atlas that was partly generated finishes in the pose it
 * started in instead of tearing at chunk borders. New Atlases use {@link AtlasPlan}.
 *
 * <p>Atlas Holding the World: a kneeling stone titan, 185 blocks from its plinth to the treetops of the floating island
 * on the world-sphere he carries. The 48-block sphere is wrapped in seas and continents, girdled by gilded meridian
 * bands, and streaked with glass-sealed waterfalls running down from a lake on its crown.
 *
 * <p>Inside, a staircase climbs from a door in the kneeling knee: a spiral up the thigh, through a chamber in the
 * pelvis, a spiral up the torso to the shoulders, a ramp along the right upper arm, a ladder up the forearm, and a
 * tunnel through the palm into the Celestial Core Vault at the sphere's heart, where Aethelon, Warden of the Sphere,
 * keeps the {@code celestial_vault} chest.
 *
 * <p>Local frame: {@code +z} is the titan's front; {@code y = 0} is the base of the plinth (whose top is at
 * {@code y = 4}).
 */
public record AtlasPlanV1(Header header, long noiseSalt) implements StructurePlan {
    public static final Identifier TYPE = Wonder.ATLAS_MONOLITH.identifier();
    static final int HALF = 37;             // 75 x 75 footprint
    static final int MAX_SLOPE = 5;
    static final int MIN_Y = 62, MAX_Y = 95;
    static final int PLINTH_X = 30, PLINTH_BACK = -38, PLINTH_FRONT = 37, PLINTH_TOP = 4;
    static final double SX = 0, SY = 150, SZ = -5, SR = 24; // the world-sphere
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

    /** A level 75x75 basin or plateau with its surface at Y 62-95 and at most 5 blocks of relief. */
    static Optional<AtlasPlanV1> plan(TerrainSampler terrain, int x, int z, long seed) {
        int center = terrain.surfaceY(x, z);
        if (center < MIN_Y || center > MAX_Y) {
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
        return Optional.of(new AtlasPlanV1(new Header(new BlockPos(x, max, z), facing, seed), random.nextLong()));
    }

    static AtlasPlanV1 load(Header header, CompoundTag data) {
        return new AtlasPlanV1(header, data.getLongOr("noise", 0L));
    }

    @Override
    public Identifier type() {
        return TYPE;
    }

    @Override
    public void save(CompoundTag data) {
        data.putLong("noise", noiseSalt);
    }

    // ------------------------------------------------------------------------------------------------
    // The titan
    // ------------------------------------------------------------------------------------------------

    static final Sculpt.Solid LEFT_LEG = Sculpt.capsule(-10, 48, -4, -10, 10, -2, 9, 7)          // kneeling thigh
            .or(Sculpt.capsule(-10, 9, -2, -10, 9, -28, 7, 5))                                  // shin along the ground
            .or(Sculpt.ellipsoid(-10, 8, -33, 4.5, 3.5, 5));                                    // foot
    static final Sculpt.Solid RIGHT_LEG = Sculpt.capsule(10, 48, -4, 11, 52, 24, 9, 7.5)        // raised thigh
            .or(Sculpt.capsule(11, 52, 24, 11, 9, 26, 7.5, 5.5))                                // shin
            .or(Sculpt.ellipsoid(11, 7, 30, 5.5, 3.5, 7));                                      // foot
    static final Sculpt.Solid TORSO = Sculpt.ellipsoid(0, 50, -4, 17, 9, 11)                   // pelvis
            .or(Sculpt.capsule(0, 52, -4, 0, 80, -4, 13, 14))                                   // abdomen
            .or(Sculpt.ellipsoid(0, 92, -5, 18, 17, 12))                                        // chest
            .or(Sculpt.sphere(-18, 104, -5, 8)).or(Sculpt.sphere(18, 104, -5, 8))               // shoulders
            .or(Sculpt.capsule(0, 104, -3, 0, 112, 0, 6.5, 5.5))                                // neck
            .or(Sculpt.ellipsoid(0, 117, 2, 7, 8.5, 7.5));                                      // bowed head
    static final Sculpt.Solid ARMS = Sculpt.capsule(-18, 104, -5, -30, 110, -5, 7, 6)
            .or(Sculpt.capsule(18, 104, -5, 30, 110, -5, 7, 6))
            .or(Sculpt.capsule(-30, 110, -5, -27, 144, -5, 6, 5)).or(Sculpt.capsule(30, 110, -5, 27, 144, -5, 6, 5))
            .or(Sculpt.ellipsoid(-26, 147, -5, 5, 4.5, 5.5)).or(Sculpt.ellipsoid(26, 147, -5, 5, 4.5, 5.5));
    static final Sculpt.Solid TITAN = LEFT_LEG.or(RIGHT_LEG).or(TORSO).or(ARMS);

    /** Oxidized copper bands: belt, headband, wristbands, anklets and the loincloth panel. */
    static boolean copperBand(int x, int y, int z) {
        return (y >= 55 && y <= 57 && Math.abs(x) <= 15)
                || (y == 120 && Math.abs(x) <= 8)
                || (y >= 137 && y <= 139 && Math.abs(x) >= 22)
                || (Math.abs(z + 25) <= 1 && y <= 16 && x < 0)
                || (y >= 13 && y <= 15 && x > 0 && z >= 22)
                || (z >= 5 && z <= 8 && y >= 42 && y <= 54 && x >= -6 && x <= 1);
    }

    // ------------------------------------------------------------------------------------------------
    // Building
    // ------------------------------------------------------------------------------------------------

    @Override
    public void build(StructurePlacer3D p) {
        buildPlinth(p);
        Sculpt.fill(p, -37, PLINTH_TOP - 3, PLINTH_BACK, 37, 152, PLINTH_FRONT, TITAN,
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

    static final int THIGH_X = -10, THIGH_Z = -3, WALK = PLINTH_TOP + 1;
    static final int PELVIS_FLOOR = 48, LANDING = 103, ELBOW_X = 29, ELBOW_Y = 110, HAND_FLOOR = 146;
    static final int ARM_Z = -5, SHAFT_X = 28;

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
        Sculpt.carve(p, -13, PELVIS_FLOOR, -12, 13, PELVIS_FLOOR + 5, 4,
                Sculpt.ellipsoid(0, PELVIS_FLOOR + 1, -4, 12.5, 5, 7.5).or((x, y, z) -> false));
        for (int x = -12; x <= 12; x++) {
            for (int z = -11; z <= 3; z++) {
                if (Sculpt.ellipsoid(0, PELVIS_FLOOR + 1, -4, 12.5, 5, 7.5).contains(x, PELVIS_FLOOR, z)) {
                    p.place(x, PELVIS_FLOOR - 1, z, Blocks.POLISHED_TUFF);
                }
            }
        }
        // Torso spiral up to the shoulder landing.
        Sculpt.carve(p, -5, PELVIS_FLOOR, -9, 5, LANDING + 1, 1, (x, y, z) -> Math.hypot(x, z + 4) <= 4.5);
        Sculpt.spiralStair(p, 0, -4, PELVIS_FLOOR, LANDING, 4, Blocks.STONE_BRICK_STAIRS, newel);
        Sculpt.carve(p, -9, LANDING, -11, 9, LANDING + 4, 1, Sculpt.ellipsoid(0, LANDING + 1, -5, 8.5, 3.5, 5.5));
        for (int x = -8; x <= 8; x++) {
            for (int z = -10; z <= 0; z++) {
                if (Sculpt.ellipsoid(0, LANDING + 1, -5, 8.5, 3.5, 5.5).contains(x, LANDING, z) && (x != 0 || z != -4)) {
                    p.place(x, LANDING - 1, z, Blocks.POLISHED_TUFF);
                }
            }
        }
        // Ramp along the right upper arm to the elbow.
        for (int x = 6; x <= ELBOW_X; x++) {
            int y = LANDING + Math.round((ELBOW_Y - LANDING) * (x - 6) / (float) (ELBOW_X - 6));
            int prev = LANDING + Math.round((ELBOW_Y - LANDING) * (x - 7) / (float) (ELBOW_X - 6));
            for (int dz = -1; dz <= 1; dz++) {
                p.carveInteriorAir(x, y, ARM_Z + dz, x, y + 2, ARM_Z + dz);
                p.place(x, y - 1, ARM_Z + dz, y > prev && x > 6 ? BerkPlan.stair(Blocks.STONE_BRICK_STAIRS, Direction.EAST)
                        : Blocks.POLISHED_TUFF.defaultBlockState());
            }
            if (y > prev && x > 6) {
                for (int dz = -1; dz <= 1; dz++) {
                    p.place(x, y - 1, ARM_Z + dz, Blocks.POLISHED_TUFF);
                    p.place(x, y - 1, ARM_Z + dz, BerkPlan.stair(Blocks.STONE_BRICK_STAIRS, Direction.EAST));
                }
            }
            if (x % 6 == 0) {
                p.place(x, y + 2, ARM_Z, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
            }
        }
        // Ladder shaft up the forearm into the palm.
        Sculpt.carve(p, SHAFT_X - 1, ELBOW_Y, ARM_Z - 1, SHAFT_X + 1, HAND_FLOOR, ARM_Z + 1, (x, y, z) -> true);
        Sculpt.ladder(p, SHAFT_X - 1, ARM_Z, ELBOW_Y, HAND_FLOOR - 1, Direction.EAST);
        Sculpt.carve(p, 22, HAND_FLOOR, ARM_Z - 3, 30, HAND_FLOOR + 3, ARM_Z + 3,
                Sculpt.ellipsoid(26, HAND_FLOOR + 1, ARM_Z, 3.5, 2.5, 3));
        for (int x = 22; x <= 30; x++) {
            for (int z = ARM_Z - 3; z <= ARM_Z + 3; z++) {
                if (Sculpt.ellipsoid(26, HAND_FLOOR + 1, ARM_Z, 3.5, 2.5, 3).contains(x, HAND_FLOOR, z)
                        && !(Math.abs(x - SHAFT_X) <= 1 && Math.abs(z - ARM_Z) <= 1)) {
                    p.place(x, HAND_FLOOR - 1, z, Blocks.POLISHED_TUFF);
                }
            }
        }
        // Tunnel through the palm and the sphere's shell into the core.
        for (int x = 9; x <= 24; x++) {
            for (int dz = -1; dz <= 1; dz++) {
                p.carveInteriorAir(x, HAND_FLOOR, ARM_Z + dz, x, HAND_FLOOR + 2, ARM_Z + dz);
                p.place(x, HAND_FLOOR - 1, ARM_Z + dz, x % 4 == 0 ? Blocks.GOLD_BLOCK : Blocks.POLISHED_TUFF);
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
                p.carveInteriorAir(x, CORE_FLOOR, ARM_Z + dz, x, CORE_FLOOR + 2, ARM_Z + dz);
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
        p.spawnEliteGuard(WonderGuardians.SENTINEL_BREEZE, id, -5, PELVIS_FLOOR, -4);
        p.spawnEliteGuard(WonderGuardians.SENTINEL_BREEZE, id, 5, LANDING, -5);
    }
}
