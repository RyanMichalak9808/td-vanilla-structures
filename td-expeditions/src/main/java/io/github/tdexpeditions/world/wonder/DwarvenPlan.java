package io.github.tdexpeditions.world.wonder;

import io.github.tdexpeditions.Wonder;
import io.github.tdexpeditions.config.ExpeditionsConfig;
import io.github.tdmods.core.build.BlockPalette;
import io.github.tdmods.core.build.StructurePlacer3D;
import io.github.tdmods.core.structure.LocalTerrain;
import io.github.tdmods.core.structure.StructurePlan;
import io.github.tdmods.core.structure.TerrainSampler;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.List;
import java.util.Optional;

/**
 * The Dwarven Kingdom of the Deep Mountain: a 35-wide, 28-tall gatehouse carved into a mountain face at Y 85-260,
 * flanked by two colossal dwarf-king statues, opening onto a 38 x 56 x 22 pillared hall with gilded capitals,
 * lava channels under iron grates and chain lanterns. A foundry side hall opens off the east wall; a throne dais
 * stands at the far end, before the iron doors of the King's Treasury with its mounds of gold, emerald and raw gold,
 * diamond veins and the {@code dwarven_treasury} chest. Thrain, Iron-Bound Vault Warden, four Royal Forge-Guards and a
 * Rune-Keeper evoker guard it from the hall, where there is room to back off; nobody stands inside.
 *
 * <p>Local frame: {@code +z} faces out of the mountain; {@code y = 0} is the walking level at the gate. Widths are
 * symmetric about {@code x = -0.5} (hall) or {@code x = 0} (facade).
 *
 * @param pathLength blocks the path from the forecourt runs before it meets the ground
 * @param pathDrop   how far it climbs over that length (negative when it goes down)
 * @param crag       whether the mountain is built up into a cliff around the gate; plans saved before that lack it
 */
public record DwarvenPlan(Header header, int pathLength, int pathDrop, boolean crag) implements StructurePlan {
    public static final Identifier TYPE = Wonder.DWARVEN_KINGDOM.identifier();
    static final int MIN_Y = 85, MAX_Y = 260;
    static final int FACADE_HALF = 17, FACADE_TOP = 27, GATE_HALF = 4, GATE_TOP = 13;
    static final int HALL_HALF = 19, HALL_FRONT = -3, HALL_BACK = -58, HALL_TOP = 21;
    static final int TREASURY_FRONT = -60, TREASURY_BACK = -74, TREASURY_HALF = 10, TREASURY_TOP = 9;
    static final int FOUNDRY_MIN_X = 20, FOUNDRY_MAX_X = 34, FOUNDRY_FRONT = -20, FOUNDRY_BACK = -40, FOUNDRY_TOP = 11;
    static final int[] PILLAR_X = {-11, 10};
    static final int[] PILLAR_Z = {-10, -18, -26, -34, -42, -50};
    static final int[] LAVA_X = {-6, 5};
    /**
     * Where the guardians stand (local x, y, z): Thrain and the Rune-Keeper on the throne dais before the treasury doors,
     * two guards at its foot and two halfway down the hall. The pairs are farther apart than a guard notices a player or
     * calls for help, so they can be fought one after the other.
     */
    static final int[] THRAIN_POST = {-1, 2, -52}, KEEPER_POST = {3, 2, -53};
    static final int[][] GUARD_POSTS = {{-4, 0, -24}, {3, 0, -24}, {-4, 0, -47}, {3, 0, -47}};

    static final BlockPalette DEEP = BlockPalette.builder()
            .add(Blocks.DEEPSLATE_BRICKS, 45).add(Blocks.POLISHED_DEEPSLATE, 20).add(Blocks.DEEPSLATE_TILES, 20)
            .add(Blocks.CRACKED_DEEPSLATE_BRICKS, 15).build();
    static final BlockPalette ANDESITE = BlockPalette.builder().add(Blocks.POLISHED_ANDESITE, 70).add(Blocks.ANDESITE, 30).build();
    static final BlockPalette CLIFF = BlockPalette.builder()
            .add(Blocks.STONE, 40).add(Blocks.DEEPSLATE, 20).add(Blocks.ANDESITE, 20).add(Blocks.TUFF, 20).build();
    static final BlockPalette GOLD = BlockPalette.of(Blocks.GOLD_BLOCK);
    static final BlockPalette COPPER = BlockPalette.of(Blocks.CUT_COPPER.weathering().unaffected());
    static final BlockPalette STATUE = BlockPalette.builder()
            .add(Blocks.STONE, 35).add(Blocks.POLISHED_ANDESITE, 25).add(Blocks.STONE_BRICKS, 20).add(Blocks.DEEPSLATE, 20).build();

    // ------------------------------------------------------------------------------------------------
    // Planning
    // ------------------------------------------------------------------------------------------------

    /** The path of plans saved before the path followed the ground. */
    private static final int OLD_PATH_LENGTH = 13, OLD_PATH_DROP = -12;
    private static final int PATH_START = 13, MAX_PATH_LENGTH = 44, MAX_PATH_RISE = 4;

    public static Optional<DwarvenPlan> plan(TerrainSampler terrain, int x, int z, long seed) {
        return CliffSite.find(terrain, x, z, terrain.altitude().y(MIN_Y), terrain.altitude().y(MAX_Y), DwarvenPlan::isGoodSite)
                .map(site -> {
                    Header header = new Header(site.origin(), site.facing(), seed);
                    // Down at most one block per step, until the ground comes up to meet the path.
                    for (int length = OLD_PATH_LENGTH; length <= MAX_PATH_LENGTH; length++) {
                        int ground = site.local().surface(0, PATH_START + length);
                        if (ground >= -length) {
                            return new DwarvenPlan(header, length, Math.min(MAX_PATH_RISE, ground), true);
                        }
                    }
                    return new DwarvenPlan(header, OLD_PATH_LENGTH, OLD_PATH_DROP, true);
                });
    }

    /** Every column of an area where this wonder fits; see {@link CliffSite#scan}. */
    static List<int[]> scan(TerrainSampler terrain, int minX, int minZ) {
        return CliffSite.scan(terrain, minX, minZ, terrain.altitude().y(MIN_Y), terrain.altitude().y(MAX_Y), DwarvenPlan::isGoodSite);
    }

    /** A mountainside to build into. Sites found under the older, stricter rule stay valid, so they are never lost. */
    static boolean isGoodSite(LocalTerrain t) {
        return isMountainside(t) || isSheerCliff(t);
    }

    /**
     * A slope of about 35 degrees or more that rises over the hall and stays that high for its whole depth. The ground
     * in front only has to be near the gate's level: {@link #buildForecourt} levels it, and {@link #buildCrag} raises
     * the slope into a cliff around the gate.
     */
    private static boolean isMountainside(LocalTerrain t) {
        // Cheapest, most selective checks first.
        if (t.surface(0, -12) < 8 || t.surface(0, -24) < 17 || t.surface(0, 6) > 4) {
            return false;
        }
        for (int z = 6; z <= 12; z += 6) {
            for (int x = -16; x <= 16; x += 16) {
                // Not lower than the forecourt's foundation reaches with ease.
                if (t.surface(x, z) > 6 || t.surface(x, z) < -24 || t.liquid(x, z)) {
                    return false;
                }
            }
        }
        if (t.surface(0, PATH_START + OLD_PATH_LENGTH) > MAX_PATH_RISE) {
            return false; // the path would run into a hillside
        }
        for (int z = -12; z >= -60; z -= 12) {
            int required = Math.min(HALL_TOP + 4, -z * 7 / 10);
            for (int x = -20; x <= 20; x += 20) {
                // The crag also fills in the flanks, so they may be a little lower.
                if (t.surface(x, z) < (x == 0 ? required : required - 8) || t.liquid(x, z)) {
                    return false;
                }
            }
        }
        return t.surface(0, TREASURY_BACK) >= TREASURY_TOP + 2 && t.surface(FOUNDRY_MAX_X, -30) >= 0
                && !t.liquid(FOUNDRY_MAX_X, -30);
    }

    /** The rule until 1.4.13: open air in front, a cliff over the gatehouse and at least 65 blocks of mountain behind it. */
    private static boolean isSheerCliff(LocalTerrain t) {
        // Cheapest, most selective checks first: a cliff right behind the facade and open ground right in front.
        if (t.surface(0, -12) < FACADE_TOP - 4 || t.surface(0, 6) > 2) {
            return false;
        }
        if (!CliffSite.openFront(t, 16, 12)) {
            return false;
        }
        if (t.surface(0, -24) < FACADE_TOP + 2 || t.surface(-15, -12) < 14 || t.surface(15, -12) < 14) {
            return false;
        }
        // At least 65 blocks of mountain over the hall behind the gatehouse; the treasury and foundry beyond need
        // less, since their 3-block shell seals any part that rises above a thinner ridge.
        return CliffSite.rockBehind(t, -HALL_HALF - 3, HALL_HALF + 2, -10, -65, HALL_TOP + 4)
                && CliffSite.rockBehind(t, -TREASURY_HALF, TREASURY_HALF, -66, TREASURY_BACK, TREASURY_TOP + 2)
                && CliffSite.rockBehind(t, FOUNDRY_MIN_X, FOUNDRY_MAX_X, FOUNDRY_FRONT, FOUNDRY_BACK, FOUNDRY_TOP / 2);
    }

    public static DwarvenPlan load(Header header, CompoundTag data) {
        return new DwarvenPlan(header, data.getIntOr("path_length", OLD_PATH_LENGTH), data.getIntOr("path_drop", OLD_PATH_DROP),
                data.getBooleanOr("crag", false));
    }

    @Override
    public Identifier type() {
        return TYPE;
    }

    @Override
    public void save(CompoundTag data) {
        data.putInt("path_length", pathLength);
        data.putInt("path_drop", pathDrop);
        data.putBoolean("crag", crag);
    }

    // ------------------------------------------------------------------------------------------------
    // Volumes
    // ------------------------------------------------------------------------------------------------

    static double hx(int x) {
        return Math.abs(x + 0.5);
    }

    static boolean inGate(int x, int y, int z) {
        if (z > 0 || z < HALL_FRONT + 1 || y < 0) {
            return false;
        }
        double dy = Math.max(0, y - (GATE_TOP - GATE_HALF));
        return x * x + dy * dy <= GATE_HALF * GATE_HALF + 2 && y <= GATE_TOP;
    }

    static boolean inHall(int x, int y, int z) {
        if (y < 0 || y > HALL_TOP || z > HALL_FRONT || z < HALL_BACK) {
            return false;
        }
        double hw = y <= 16 ? HALL_HALF : HALL_HALF - (y - 16) * 2.6;
        return hx(x) <= hw;
    }

    static boolean inTreasury(int x, int y, int z) {
        return y >= 0 && y <= TREASURY_TOP && z <= TREASURY_FRONT && z >= TREASURY_BACK && hx(x) <= TREASURY_HALF;
    }

    static boolean inFoundry(int x, int y, int z) {
        return y >= 0 && y <= FOUNDRY_TOP && x >= FOUNDRY_MIN_X && x <= FOUNDRY_MAX_X && z <= FOUNDRY_FRONT && z >= FOUNDRY_BACK;
    }

    static boolean inPassages(int x, int y, int z) {
        boolean foundryArch = x == HALL_HALF && z <= -27 && z >= -33 && y >= 0 && y <= 7;
        return foundryArch;
    }

    static boolean interior(int x, int y, int z) {
        return inHall(x, y, z) || inTreasury(x, y, z) || inFoundry(x, y, z) || inPassages(x, y, z) || (inGate(x, y, z) && z < 0);
    }

    // ------------------------------------------------------------------------------------------------
    // Building
    // ------------------------------------------------------------------------------------------------

    @Override
    public void build(StructurePlacer3D p) {
        if (crag) {
            buildCrag(p);
        }
        buildForecourt(p);
        p.encaseAndCarve(-HALL_HALF - 4, -4, TREASURY_BACK - 3, FOUNDRY_MAX_X + 4, HALL_TOP + 3, -1,
                DwarvenPlan::interior, CLIFF, DEEP);
        Sculpt.line(p, -HALL_HALF - 2, -1, TREASURY_BACK - 1, FOUNDRY_MAX_X + 1, HALL_TOP + 1, -1, DwarvenPlan::interior,
                (x, y, z) -> y == -1 ? ((x + z) % 2 == 0 ? BlockPalette.of(Blocks.DEEPSLATE_TILES) : ANDESITE) : DEEP);
        buildFacade(p);
        buildStatue(p, -12, 1);
        buildStatue(p, 12, -1);
        buildHall(p);
        buildFoundry(p);
        buildTreasury(p);
        populate(p);
    }

    /** Blocks the crag's sides fall per block outward, and its front (nearly sheer). */
    private static final double CRAG_SLOPE = 1.6, CRAG_FRONT_SLOPE = 7;

    /**
     * Raises the mountainside over the gate and halls wherever it is too low, so that the gate stands in a cliff and no
     * hall sticks out of a slope. It only adds rock on top of the ground; ground that is high enough stays as it is.
     */
    private void buildCrag(StructurePlacer3D p) {
        for (int x = -HALL_HALF - 24; x <= FOUNDRY_MAX_X + 16; x++) {
            for (int z = 5; z >= TREASURY_BACK - 14; z--) {
                if (!p.isColumnWritable(x, z)) {
                    continue;
                }
                int top = cragTop(x, z);
                if (p.isMeasuring()) {
                    p.place(x, top, z, CLIFF);
                    continue;
                }
                int ground = p.surfaceY(x, z);
                if (top <= ground) {
                    continue;
                }
                // Behind the face the crag keeps the ground's own cover (grass, snow, stone).
                BlockState cover = z <= -2 && p.isSolidTerrain(x, ground - 1, z) ? p.get(x, ground - 1, z) : null;
                p.fillFoundationDownward(x, ground - 1, z, 24, CLIFF); // through a tree or a pond
                for (int y = ground; y < top; y++) {
                    p.place(x, y, z, CLIFF);
                }
                if (cover != null) {
                    p.place(x, top - 1, z, cover);
                }
            }
        }
    }

    /** Local y of the first free block above the crag: highest over the hall, falling away on every side. */
    static int cragTop(int x, int z) {
        double top = Math.max(cragOver(x, z, -HALL_HALF - 4, HALL_HALF + 3, HALL_BACK - 3, FACADE_TOP + 6),
                Math.max(cragOver(x, z, FOUNDRY_MIN_X, FOUNDRY_MAX_X + 4, FOUNDRY_BACK - 4, FOUNDRY_TOP + 7),
                        cragOver(x, z, -TREASURY_HALF - 4, TREASURY_HALF + 3, TREASURY_BACK - 4, TREASURY_TOP + 7)));
        double rough = 1.6 * Math.sin(x * 0.37 + 1) + 1.4 * Math.sin(z * 0.43 + x * 0.19);
        return (int) Math.round(top + rough);
    }

    /** One room's part of {@link #cragTop}: {@code height} over its box, which reaches from {@code backZ} to the facade. */
    private static double cragOver(int x, int z, int minX, int maxX, int backZ, int height) {
        double dx = Math.max(0, Math.max(minX - x, x - maxX));
        double behind = Math.max(0, backZ - z);
        return height - CRAG_SLOPE * Math.hypot(dx, behind) - CRAG_FRONT_SLOPE * Math.max(0, z);
    }

    private void buildForecourt(StructurePlacer3D p) {
        for (int x = -HALL_HALF; x <= HALL_HALF; x++) {
            for (int z = 1; z <= 12; z++) {
                p.carveInteriorAir(x, 0, z, x, 34, z);
                p.place(x, -1, z, Math.abs(x) <= GATE_HALF ? ANDESITE : DEEP);
                p.fillFoundationDownward(x, -2, z, 40, CLIFF);
            }
        }
        p.walkway(0, 0, PATH_START, 0, pathDrop, PATH_START + pathLength, 2, Blocks.DEEPSLATE_BRICKS.defaultBlockState(), Blocks.DEEPSLATE_BRICK_STAIRS,
                Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState(), DEEP, Blocks.LANTERN.defaultBlockState(), 5);
    }

    private void buildFacade(StructurePlacer3D p) {
        for (int x = -FACADE_HALF; x <= FACADE_HALF; x++) {
            for (int y = 0; y <= FACADE_TOP; y++) {
                if (inGate(x, y, 0)) {
                    p.place(x, y, 0, Blocks.AIR);
                    continue;
                }
                boolean trim = inGate(x - 1, y, 0) || inGate(x + 1, y, 0) || inGate(x, y - 1, 0);
                if (trim) {
                    p.place(x, y, 0, (x + y) % 2 == 0 ? GOLD : COPPER);
                } else if (y == FACADE_TOP || y == FACADE_TOP - 1 || Math.abs(x) == FACADE_HALF) {
                    p.place(x, y, 0, Blocks.POLISHED_BLACKSTONE_BRICKS);
                } else if (y % 6 == 0) {
                    p.place(x, y, 0, Blocks.CHISELED_DEEPSLATE);
                } else {
                    p.place(x, y, 0, Math.abs(x) % 5 == 0 ? ANDESITE : DEEP);
                }
            }
        }
        // Gilded runes across the lintel.
        for (int x = -6; x <= 6; x += 2) {
            p.place(x, GATE_TOP + 3, 0, Blocks.GOLD_BLOCK);
        }
        // Magma-lit braziers before the gate and at the facade corners.
        for (int x : new int[]{-7, 7, -16, 16}) {
            p.place(x, 0, 2, Blocks.POLISHED_BLACKSTONE);
            p.place(x, 1, 2, Blocks.MAGMA_BLOCK);
            p.place(x, 2, 2, Decorations.brazier());
        }
        // Portcullis bars hanging at the top of the gate.
        for (int x = -3; x <= 3; x++) {
            p.place(x, GATE_TOP - 1, -1, Blocks.IRON_BARS);
            p.place(x, GATE_TOP - 2, -1, Blocks.IRON_BARS);
        }
    }

    /** A 24-block dwarf king: stout legs, barrel body, a great braided beard, a gold crown and a gold-headed war axe. */
    private void buildStatue(StructurePlacer3D p, int sx, int inward) {
        int sz = 5;
        for (int x = sx - 4; x <= sx + 4; x++) {
            for (int z = sz - 3; z <= sz + 3; z++) {
                for (int y = 0; y <= 2; y++) {
                    p.place(x, y, z, y == 2 ? Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState() : Blocks.DEEPSLATE_TILES.defaultBlockState());
                }
            }
        }
        Sculpt.Solid body = Sculpt.capsule(sx - 2, 3, sz, sx - 2, 9, sz, 1.8, 2)
                .or(Sculpt.capsule(sx + 2, 3, sz, sx + 2, 9, sz, 1.8, 2))
                .or(Sculpt.ellipsoid(sx, 13, sz, 4.5, 5, 3.5))
                .or(Sculpt.sphere(sx, 20, sz, 2.8))
                .or(Sculpt.capsule(sx - 4, 16, sz, sx - 5, 11, sz + 2, 1.5, 1.3))
                .or(Sculpt.capsule(sx + 4, 16, sz, sx + 5, 11, sz + 2, 1.5, 1.3));
        Sculpt.Solid beard = Sculpt.ellipsoid(sx, 15, sz + 2.5, 2.6, 4.5, 1.6).or(Sculpt.capsule(sx, 12, sz + 3, sx, 8, sz + 3, 1.2, 0.6));
        Sculpt.Solid crown = (x, y, z) -> y >= 22 && y <= 24 && Math.abs(Math.hypot(x - sx, z - sz) - 2.4) < 0.8
                && (y < 24 || ((int) (x + z) & 1) == 0);
        Sculpt.fill(p, sx - 7, 3, sz - 4, sx + 7, 25, sz + 6, body, STATUE);
        Sculpt.fill(p, sx - 4, 7, sz, sx + 4, 20, sz + 5, beard, BlockPalette.builder()
                .add(Blocks.DEEPSLATE_TILES, 50).add(Blocks.POLISHED_DEEPSLATE, 50).build());
        Sculpt.fill(p, sx - 4, 22, sz - 4, sx + 4, 24, sz + 4, crown, GOLD);
        p.place(sx - 1, 20, sz + 3, Blocks.GOLD_BLOCK); // eyes of gold
        p.place(sx + 1, 20, sz + 3, Blocks.GOLD_BLOCK);
        // The war axe planted before him, his hands resting on it.
        int ax = sx + inward * 3;
        for (int y = 3; y <= 13; y++) {
            p.place(ax, y, sz + 3, Blocks.STRIPPED_DARK_OAK_LOG);
        }
        for (int y = 9; y <= 13; y++) {
            for (int d = 1; d <= (y == 9 || y == 13 ? 1 : 2); d++) {
                p.place(ax - inward * d, y, sz + 3, GOLD);
            }
        }
    }

    private void buildHall(StructurePlacer3D p) {
        // Pillars: deepslate and polished andesite courses, gilded capitals.
        for (int px : PILLAR_X) {
            for (int pz : PILLAR_Z) {
                for (int y = 0; y <= HALL_TOP; y++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        for (int dz = -1; dz <= 1; dz++) {
                            if (!inHall(px + dx, y, pz + dz)) {
                                continue;
                            }
                            BlockPalette m = y == 0 ? BlockPalette.of(Blocks.CHISELED_DEEPSLATE)
                                    : y >= 14 && y <= 15 ? GOLD
                                    : y % 4 == 0 ? ANDESITE : DEEP;
                            p.place(px + dx, y, pz + dz, m);
                        }
                    }
                }
            }
        }
        // Lava channels beneath iron grates.
        for (int lx : LAVA_X) {
            for (int z = HALL_FRONT - 2; z >= HALL_BACK + 4; z--) {
                p.place(lx, -2, z, Blocks.LAVA);
                p.place(lx, -1, z, Blocks.IRON_BARS);
                p.place(lx - 1, -2, z, Blocks.POLISHED_BLACKSTONE);
                p.place(lx + 1, -2, z, Blocks.POLISHED_BLACKSTONE);
                p.place(lx, -3, z, Blocks.POLISHED_BLACKSTONE);
            }
            p.place(lx, -2, HALL_FRONT - 1, Blocks.POLISHED_BLACKSTONE);
            p.place(lx, -2, HALL_BACK + 3, Blocks.POLISHED_BLACKSTONE);
        }
        // Chain lanterns down the centre.
        for (int z = -6; z >= HALL_BACK + 4; z -= 8) {
            for (int y = 17; y <= HALL_TOP; y++) {
                p.place(-1, y, z, Blocks.IRON_CHAIN);
            }
            p.place(-1, 16, z, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        }
        // Ceiling ribs over each pillar row.
        for (int pz : PILLAR_Z) {
            for (int x = -HALL_HALF; x <= HALL_HALF - 1; x++) {
                for (int y = 16; y <= HALL_TOP; y++) {
                    if (inHall(x, y, pz) && !inHall(x, y + 1, pz)) {
                        p.place(x, y, pz, Blocks.POLISHED_DEEPSLATE);
                    }
                }
            }
        }
        // The throne dais.
        for (int x = -7; x <= 6; x++) {
            for (int z = -50; z >= -56; z--) {
                int step = Math.min(2, (-50 - z) / 2);
                for (int y = 0; y <= step; y++) {
                    p.place(x, y, z, y == step ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.DEEPSLATE_TILES);
                }
            }
        }
        for (int x = -2; x <= 1; x++) {
            p.place(x, 3, -55, Blocks.GOLD_BLOCK);
            p.place(x, 3, -56, Blocks.GOLD_BLOCK);
            p.place(x, 4, -56, Blocks.POLISHED_BLACKSTONE_BRICKS);
            p.place(x, 5, -56, Blocks.GOLD_BLOCK);
        }
        p.place(-1, 3, -54, BerkPlan.stair(Blocks.POLISHED_BLACKSTONE_STAIRS, Direction.NORTH));
        p.place(0, 3, -54, BerkPlan.stair(Blocks.POLISHED_BLACKSTONE_STAIRS, Direction.NORTH));
        // The treasury doors in the back wall, with a button on each side.
        BerkPlan.door(p, -1, 0, HALL_BACK - 1, Blocks.IRON_DOOR, Direction.SOUTH, false);
        BerkPlan.door(p, 0, 0, HALL_BACK - 1, Blocks.IRON_DOOR, Direction.SOUTH, true);
        p.place(-1, 2, HALL_BACK - 1, Blocks.GOLD_BLOCK);
        p.place(0, 2, HALL_BACK - 1, Blocks.GOLD_BLOCK);
        p.place(1, 1, HALL_BACK, Blocks.POLISHED_BLACKSTONE_BUTTON.defaultBlockState()
                .setValue(ButtonBlock.FACE, AttachFace.WALL).setValue(ButtonBlock.FACING, Direction.SOUTH));
        p.place(1, 1, HALL_BACK - 2, Blocks.POLISHED_BLACKSTONE_BUTTON.defaultBlockState()
                .setValue(ButtonBlock.FACE, AttachFace.WALL).setValue(ButtonBlock.FACING, Direction.NORTH));
    }

    private void buildFoundry(StructurePlacer3D p) {
        for (int z = -28; z >= -32; z--) {
            p.place(HALL_HALF, 8, z, GOLD);
        }
        for (int z = FOUNDRY_FRONT - 1; z >= FOUNDRY_BACK + 1; z -= 3) {
            p.place(FOUNDRY_MAX_X, 0, z, Blocks.BLAST_FURNACE.defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
            p.place(FOUNDRY_MAX_X, 1, z, Blocks.LAVA_CAULDRON);
            p.place(FOUNDRY_MAX_X - 1, 0, z + 1, Blocks.ANVIL.defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        }
        p.place(24, 0, FOUNDRY_FRONT, Blocks.SMITHING_TABLE);
        p.place(27, 0, FOUNDRY_FRONT, Blocks.GRINDSTONE.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)
                .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
        p.place(30, 0, FOUNDRY_FRONT, Blocks.SMITHING_TABLE);
        p.place(24, 0, FOUNDRY_BACK, Blocks.GRINDSTONE.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
        p.place(28, 0, FOUNDRY_BACK, Blocks.BLAST_FURNACE.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        // Great smelter: a lava basin under iron bars in the middle of the foundry.
        for (int x = 25; x <= 29; x++) {
            for (int z = -28; z >= -32; z--) {
                boolean rim = x == 25 || x == 29 || z == -28 || z == -32;
                p.place(x, 0, z, rim ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.LAVA);
                p.place(x, -1, z, Blocks.POLISHED_BLACKSTONE);
                if (rim) {
                    p.place(x, 1, z, Blocks.IRON_BARS);
                }
            }
        }
        for (int z = FOUNDRY_FRONT - 2; z >= FOUNDRY_BACK + 2; z -= 6) {
            for (int y = 8; y <= FOUNDRY_TOP; y++) {
                p.place(22, y, z, Blocks.IRON_CHAIN);
            }
            p.place(22, 7, z, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        }
    }

    private void buildTreasury(StructurePlacer3D p) {
        for (int x = -TREASURY_HALF; x <= TREASURY_HALF - 1; x++) {
            for (int z = TREASURY_FRONT; z >= TREASURY_BACK; z--) {
                p.place(x, -1, z, (x + z) % 3 == 0 ? Blocks.GOLD_BLOCK : Blocks.POLISHED_DEEPSLATE);
            }
        }
        // Mounds of treasure, half-sunk into the floor.
        mound(p, -7, -65, BlockPalette.builder().add(Blocks.GOLD_BLOCK, 80).add(Blocks.RAW_GOLD_BLOCK, 20).build());
        mound(p, 6, -65, BlockPalette.builder().add(Blocks.EMERALD_BLOCK, 70).add(Blocks.GOLD_BLOCK, 30).build());
        mound(p, -7, -71, BlockPalette.builder().add(Blocks.RAW_GOLD_BLOCK, 75).add(Blocks.GOLD_BLOCK, 25).build());
        mound(p, 6, -71, BlockPalette.builder().add(Blocks.GOLD_BLOCK, 60).add(Blocks.EMERALD_BLOCK, 20).add(Blocks.DIAMOND_BLOCK, 20).build());
        // Diamond veins running through the walls.
        for (int z = TREASURY_FRONT; z >= TREASURY_BACK; z--) {
            for (int y = 0; y <= TREASURY_TOP; y++) {
                for (int x : new int[]{-TREASURY_HALF - 1, TREASURY_HALF}) {
                    if (((z * 31 + y * 17 + x * 7) & 15) < 2 && Math.abs(Math.sin(z * 0.4 + y * 0.6)) > 0.8) {
                        p.place(x, y, z, Blocks.DIAMOND_BLOCK);
                    }
                }
            }
        }
        p.place(-1, 0, TREASURY_BACK, Blocks.GOLD_BLOCK);
        p.placeLootContainer(-1, 1, TREASURY_BACK, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH),
                Wonder.DWARVEN_KINGDOM.lootTable());
        for (int x : new int[]{-3, 1}) {
            p.place(x, 0, TREASURY_BACK, Blocks.EMERALD_BLOCK);
            p.place(x, 1, TREASURY_BACK, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 4).setValue(BlockStateProperties.LIT, true));
        }
        for (int z = TREASURY_FRONT - 2; z >= TREASURY_BACK + 2; z -= 6) {
            p.place(-1, TREASURY_TOP, z, Blocks.IRON_CHAIN);
            p.place(-1, TREASURY_TOP - 1, z, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        }
    }

    private static void mound(StructurePlacer3D p, int x, int z, BlockPalette treasure) {
        Sculpt.fill(p, x - 4, 0, z - 4, x + 4, 3, z + 4, Sculpt.ellipsoid(x, -1, z, 3.5, 3.5, 3.5), treasure);
    }

    private void populate(StructurePlacer3D p) {
        if (!ExpeditionsConfig.get().spawnMobs) {
            return;
        }
        String id = Wonder.DWARVEN_KINGDOM.id();
        p.spawnGuardianBoss(WonderGuardians.THRAIN, id, THRAIN_POST[0], THRAIN_POST[1], THRAIN_POST[2]);
        for (int[] g : GUARD_POSTS) {
            p.spawnEliteGuard(WonderGuardians.FORGE_GUARD, id, g[0], g[1], g[2]);
        }
        p.spawnEliteGuard(WonderGuardians.RUNE_EVOKER, id, KEEPER_POST[0], KEEPER_POST[1], KEEPER_POST[2]);
        var professions = java.util.List.of(VillagerProfession.TOOLSMITH, VillagerProfession.ARMORER, VillagerProfession.WEAPONSMITH);
        int[][] smiths = {{FOUNDRY_MAX_X - 2, -23}, {FOUNDRY_MAX_X - 2, -35}, {24, FOUNDRY_FRONT - 2}};
        for (int i = 0; i < smiths.length; i++) {
            var profession = professions.get(i);
            p.spawnEntity(EntityTypes.VILLAGER, smiths[i][0], 0, smiths[i][1], v -> {
                v.setPersistenceRequired();
                v.setVillagerData(v.getVillagerData().withProfession(v.level().registryAccess(), profession).withLevel(3));
            });
        }
    }

    /** Small shared decorations. */
    static final class Decorations {
        static net.minecraft.world.level.block.state.BlockState brazier() {
            return Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, true);
        }
    }
}
